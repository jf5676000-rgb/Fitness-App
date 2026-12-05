/**
 * Tiny static builder: every page lives in src as an .html template plus the
 * shared layout partial, and is emitted to public/ with minified-ish output.
 * No framework, no build chain to keep the Vercel deploy instant and auditable.
 */
import fs from "node:fs";
import path from "node:path";

const root = path.resolve(".");
const out = path.join(root, "public");
const layout = fs.readFileSync(path.join(root, "src/layout.html"), "utf8");

const pages = [
  { file: "index.html", title: "PulseFit — le suivi d'activité qui reste lisible" },
  { file: "privacy.html", title: "PulseFit — Politique de confidentialité" },
  { file: "delete-account.html", title: "PulseFit — Supprimer son compte" },
];

for (const page of pages) {
  const body = fs.readFileSync(path.join(root, "src", page.file), "utf8");
  const html = layout
    .replace("{{title}}", page.title)
    .replace("{{body}}", body)
    .replace("{{year}}", String(new Date().getFullYear()));
  const target = path.join(out, page.file === "index.html" ? "index.html" : page.file);
  fs.writeFileSync(target, html);
  console.log("built", path.relative(root, target), `${(html.length / 1024).toFixed(1)} kB`);
}
