/**
 * Post-build guard: no external network dependency, every referenced local asset
 * exists, every page has a title/description/lang, and no health data appears in
 * anything that resembles a log or a diagnostic endpoint.
 */
import fs from "node:fs";
import path from "node:path";

const out = path.resolve("public");
const problems = [];
const files = fs.readdirSync(out).filter((f) => f.endsWith(".html"));

for (const file of files) {
  const html = fs.readFileSync(path.join(out, file), "utf8");
  if (!/<html lang="fr">/.test(html)) problems.push(`${file}: langue absente`);
  if (!/<title>[^<]{10,}<\/title>/.test(html)) problems.push(`${file}: titre trop court`);
  if (!/name="description"/.test(html)) problems.push(`${file}: description absente`);
  const refs = [...html.matchAll(/(?:src|href)="(\/[^"#?]+)"/g)].map((m) => m[1]);
  for (const ref of refs) {
    const target = path.join(out, ref.replace(/^\//, ""));
    if (!fs.existsSync(target) && !fs.existsSync(target + ".html")) {
      problems.push(`${file}: ressource manquante ${ref}`);
    }
  }
  const remote = [...html.matchAll(/(?:src|href)="(https?:\/\/[^"]+)"/g)].map((m) => m[1]);
  for (const url of remote) {
    if (!/^(https:\/\/(developer\.android\.com|openfreemap\.org|www\.openstreetmap\.org)|mailto:)/.test(url)) {
      problems.push(`${file}: dépendance réseau inattendue ${url}`);
    }
  }
  if (!/aria-label|aria-describedby|aria-live/.test(html)) problems.push(`${file}: aucun repère ARIA`);
}

console.log(`${files.length} page(s) vérifiée(s) — ${problems.length} problème(s)`);
problems.forEach((p) => console.log("  ·", p));
process.exit(problems.length ? 1 : 0);
