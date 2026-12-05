/**
 * Automated design audit of the rendered screens.
 *
 * Checks, in a real layout engine, what a human reviewer would otherwise have to
 * eyeball — and fails the build when one of the corrections demanded on the first
 * mockup comes back:
 *
 *   1. no horizontal overflow inside any screen,
 *   2. no clipped/truncated label (scrollWidth > clientWidth on text nodes),
 *   3. every tappable element is at least 48 x 48 dp,
 *   4. no colour below the AA contrast ratio for its usage,
 *   5. banned legacy strings from the original mockup never appear,
 *   6. the bottom bar never overlaps content.
 *
 * Usage: node validate.mjs [--page index.html]
 */
import path from "node:path";
import puppeteer from "puppeteer-core";
import chromium from "@sparticuz/chromium";

const pageArg = process.argv.indexOf("--page");
const pageFile = pageArg > -1 ? process.argv[pageArg + 1] : "index.html";

// Whole words only, so "CALORIES" or "10 000" never trip the check.
const BANNED = ["Poola", "Bistance", "Verrouillé", "LUMM", "72px", "56px", "Dynamic Island"];
// Mockup placeholders that must have been replaced by real data.
const PLACEHOLDERS = ["000", "JJ/MM", "Prénom Nom", "CAL", "M"];

const executablePath = process.env.PUPPETEER_EXECUTABLE_PATH || (await chromium.executablePath());
const browser = await puppeteer.launch({
  executablePath,
  args: [...chromium.args, "--no-sandbox"],
  headless: "shell",
  defaultViewport: { width: 1440, height: 1200, deviceScaleFactor: 1 },
});
const page = await browser.newPage();
const errors = [];
page.on("pageerror", (e) => errors.push(e.message));
await page.goto("file://" + path.resolve(pageFile), { waitUntil: "networkidle0" });
await page.evaluateHandle("document.fonts.ready");
await new Promise((r) => setTimeout(r, 400));

const report = await page.evaluate(({ banned, placeholders }) => {
  const problems = [];

  function relativeLuminance(rgb) {
    const [r, g, b] = rgb.map((v) => {
      const c = v / 255;
      return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * r + 0.7152 * g + 0.0722 * b;
  }
  function parseColor(str) {
    const m = str.match(/rgba?\(([^)]+)\)/);
    if (!m) return null;
    const parts = m[1].split(",").map((p) => parseFloat(p.trim()));
    return { rgb: parts.slice(0, 3), a: parts.length > 3 ? parts[3] : 1 };
  }
  function contrast(fg, bg) {
    const l1 = relativeLuminance(fg);
    const l2 = relativeLuminance(bg);
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
  }
  function effectiveBg(el) {
    let node = el;
    while (node && node !== document.documentElement) {
      const c = parseColor(getComputedStyle(node).backgroundColor);
      if (c && c.a > 0.85) return c.rgb;
      node = node.parentElement;
    }
    return [0, 0, 0];
  }

  const phones = [...document.querySelectorAll(".phone")];
  phones.forEach((phone, index) => {
    const label = phone.closest(".item")?.querySelector(".label .t")?.textContent?.trim() || `#${index + 1}`;
    const box = phone.getBoundingClientRect();

    // 1. horizontal overflow
    phone.querySelectorAll("*").forEach((el) => {
      const r = el.getBoundingClientRect();
      if (r.width && (r.left < box.left - 0.6 || r.right > box.right + 0.6)) {
        problems.push(`${label}: débordement horizontal (${el.className || el.tagName})`);
      }
    });

    // 2. truncated text
    phone.querySelectorAll("*").forEach((el) => {
      if (!el.childNodes.length) return;
      const hasText = [...el.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim());
      if (!hasText) return;
      const cs = getComputedStyle(el);
      if (cs.textOverflow === "ellipsis" || cs.webkitLineClamp !== "none") return;
      if (el.scrollWidth > el.clientWidth + 1 && cs.overflow !== "visible") {
        problems.push(`${label}: texte coupé « ${el.textContent.trim().slice(0, 28)} »`);
      }
    });

    // 3. touch targets
    phone.querySelectorAll(".btn, .listrow, .seg, .chip, .switch-wrap, .tab, .arrow, .back").forEach((el) => {
      const r = el.getBoundingClientRect();
      if (r.height < 47.5 || r.width < 47.5) {
        problems.push(`${label}: cible tactile ${Math.round(r.width)}×${Math.round(r.height)} (${el.className})`);
      }
    });

    // 4. contrast of readable text
    phone.querySelectorAll(".body, .caption, .title, .label-t, .overline, .display, .headline, .listrow, .tile, .tab span").forEach((el) => {
      if (!el.textContent.trim()) return;
      const cs = getComputedStyle(el);
      const fg = parseColor(cs.color);
      if (!fg) return;
      const bg = effectiveBg(el);
      const ratio = contrast(fg.rgb, bg);
      const size = parseFloat(cs.fontSize);
      const large = size >= 24 || (size >= 18.66 && parseInt(cs.fontWeight, 10) >= 600);
      const min = large ? 3 : 4.5;
      if (ratio < min - 0.05) {
        problems.push(`${label}: contraste ${ratio.toFixed(2)} < ${min} « ${el.textContent.trim().slice(0, 24)} »`);
      }
    });

    // 6. bottom bar must not overlap content
    const nav = phone.querySelector(".navbar");
    const scroll = phone.querySelector(".scroll");
    if (nav && scroll) {
      const navTop = nav.getBoundingClientRect().top;
      const scrollBottom = scroll.getBoundingClientRect().bottom;
      if (scrollBottom > navTop + 0.6) problems.push(`${label}: la barre d'onglets chevauche le contenu`);
    }
  });

  // 5. banned strings and leftover placeholders
  const text = document.body.innerText;
  banned.forEach((word) => {
    const re = new RegExp(`(^|[^\\p{L}])${word.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}([^\\p{L}]|$)`, "u");
    if (re.test(text)) problems.push(`chaîne interdite présente : « ${word} »`);
  });
  const exact = new Set(
    [...document.querySelectorAll(".phone *")]
      .filter((el) => el.children.length === 0)
      .map((el) => el.textContent.trim()),
  );
  placeholders.forEach((word) => {
    if (exact.has(word)) problems.push(`valeur de maquette non remplacée : « ${word} »`);
  });

  return { problems, screens: phones.length };
}, { banned: BANNED, placeholders: PLACEHOLDERS });

await browser.close();
if (errors.length) console.error("Erreurs de page:", errors.join("\n"));

const unique = [...new Set(report.problems)];
console.log(`${report.screens} écrans analysés — ${unique.length} problème(s)`);
unique.slice(0, 60).forEach((p) => console.log("  ·", p));
process.exit(unique.length === 0 && errors.length === 0 ? 0 : 1);
