import fs from "node:fs";
import path from "node:path";
import puppeteer from "puppeteer-core";
import chromium from "@sparticuz/chromium";

const outDir = path.resolve("shots/360x800/screens");
fs.mkdirSync(outDir, { recursive: true });
const browser = await puppeteer.launch({
  executablePath: process.env.PUPPETEER_EXECUTABLE_PATH || (await chromium.executablePath()),
  args: [...chromium.args, "--no-sandbox"],
  headless: "shell",
  defaultViewport: { width: 1280, height: 1100, deviceScaleFactor: 2 },
});
const page = await browser.newPage();
const errors = [];
page.on("pageerror", (e) => errors.push(e.message));
await page.goto("file://" + path.resolve("compact.html"), { waitUntil: "networkidle0" });
await page.evaluateHandle("document.fonts.ready");
await new Promise((r) => setTimeout(r, 500));

const phones = await page.$$(".phone");
const labels = await page.$$eval(".item .label .t", (els) => els.map((e) => e.textContent.trim()));
for (let i = 0; i < phones.length; i++) {
  const name = (labels[i] || `frame-${i + 1}`)
    .toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "");
  const prefix = i >= 12 ? "a11y-" : "";
  const file = path.join(outDir, `${prefix}${String((i % 12) + 1).padStart(2, "0")}-${name}.png`);
  await phones[i].screenshot({ path: file });
  console.log("shot", path.relative(process.cwd(), file));
}
await browser.close();
if (errors.length) { console.error(errors.join("\n")); process.exit(1); }
