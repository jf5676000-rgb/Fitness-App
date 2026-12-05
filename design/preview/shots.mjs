/**
 * Renders the design reference to PNG files used by the Play Store listing,
 * the Figma hand-off and the final report.
 *
 *   node shots.mjs              # 412x915 screens + states
 *   node shots.mjs --compact    # 360x800 pass
 *
 * Uses a locally provided Chromium (PUPPETEER_EXECUTABLE_PATH) so it also runs
 * in CI containers; no network access is required once fonts are on disk.
 */
import fs from "node:fs";
import path from "node:path";
import puppeteer from "puppeteer-core";
import chromium from "@sparticuz/chromium";

const compact = process.argv.includes("--compact");
const page_ = compact ? "compact.html" : "index.html";
const scale = 2;
const outDir = path.resolve("shots", compact ? "compact" : "412x915");
fs.mkdirSync(outDir, { recursive: true });

const executablePath = process.env.PUPPETEER_EXECUTABLE_PATH || (await chromium.executablePath());
const browser = await puppeteer.launch({
  executablePath,
  args: [...chromium.args, "--no-sandbox", "--font-render-hinting=none"],
  headless: "shell",
  defaultViewport: { width: 1440, height: 1200, deviceScaleFactor: scale },
});

const page = await browser.newPage();
const failures = [];
page.on("pageerror", (e) => failures.push(e.message));
await page.goto("file://" + path.resolve(page_), { waitUntil: "networkidle0" });
await page.evaluateHandle("document.fonts.ready");
await new Promise((r) => setTimeout(r, 600));

const phones = await page.$$(".phone");
fs.mkdirSync(path.join(outDir, "screens"), { recursive: true });

for (let i = 0; i < phones.length; i++) {
  const label = await page.$$eval(".item .label .t", (els) => els.map((e) => e.textContent.trim()));
  const name = (label[i] || `screen-${i + 1}`)
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/(^-|-$)/g, "");
  const file = path.join(outDir, "screens", `${String(i + 1).padStart(2, "0")}-${name}.png`);
  await phones[i].screenshot({ path: file });
  console.log("shot", path.relative(process.cwd(), file));
}

await browser.close();
if (failures.length) {
  console.error("Page errors:", failures.join("\n"));
  process.exit(1);
}
