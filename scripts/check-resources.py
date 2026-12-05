#!/usr/bin/env python3
"""Static consistency check for a project that cannot be compiled in this sandbox.

Verifies, without a JDK:
  1. every `R.string.name` used in a module exists in one of its own res/values files
     (or in :core:designsystem, whose resources are merged into consumers),
  2. every default-locale string has an English counterpart for the modules that
     ship a values-en folder, and no translated key is orphaned,
  3. no obvious hardcoded French literal is passed straight to `Text(`,
  4. every `import io.pulsefit.*` resolves to a declaration in the repo.

Exit code 1 on any problem so CI can gate on it.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
problems: list[str] = []


def module_of(path: Path) -> str:
    rel = path.relative_to(ROOT)
    return str(rel.parent.parent.parent) if len(rel.parts) > 3 else str(rel.parent)


def string_keys(xml: Path) -> set[str]:
    text = xml.read_text(encoding="utf-8")
    return set(re.findall(r'<string name="([^"]+)"', text))


# ---------------------------------------------------------------- 1 + 2. strings
res_files = {}


def module_root(path: Path) -> Path | None:
    """The Gradle module directory that owns this source file (the child of `src`)."""
    for parent in path.parents:
        if (parent / "src" / "main").is_dir():
            return parent
    return None


for values in ROOT.rglob("src/main/res/values/strings.xml"):
    owner = module_root(values)
    if owner is None:
        continue
    res_files.setdefault(owner, set()).update(string_keys(values))
    res_files[owner] |= string_keys(values)

merged = set()
for keys in res_files.values():
    merged |= keys
design = ROOT / "core/designsystem/src/main/res/values/strings.xml"
design_keys = string_keys(design) if design.exists() else set()

for kt in ROOT.rglob("src/main/kotlin/**/*.kt"):
    if "build" in kt.parts:
        continue
    text = kt.read_text(encoding="utf-8")
    owner = module_root(kt)
    own_keys = res_files.get(owner, set()) if owner else set()
    for used in re.findall(r"\bR\.string\.([A-Za-z0-9_]+)", text):
        if used not in own_keys and used not in design_keys:
            problems.append(f"{kt.relative_to(ROOT)}: R.string.{used} introuvable")

# values-en parity for modules that have one
for en in ROOT.rglob("src/main/res/values-en/strings.xml"):
    base = en.parent.parent / "values" / "strings.xml"
    if not base.exists():
        problems.append(f"{en.relative_to(ROOT)}: pas de fichier par défaut")
        continue
    en_keys, base_keys = string_keys(en), string_keys(base)
    for missing in sorted(base_keys - en_keys):
        problems.append(f"{en.relative_to(ROOT)}: traduction manquante pour « {missing} »")
    for extra in sorted(en_keys - base_keys):
        problems.append(f"{en.relative_to(ROOT)}: clé orpheline « {extra} »")

# ------------------------------------------------------- 3. hardcoded French text
FRENCH = re.compile(r'Text\(\s*text\s*=\s*"([^"]{3,})"|Text\(\s*"([^"]{3,})"')
for kt in ROOT.rglob("src/main/kotlin/**/*.kt"):
    if "build" in kt.parts:
        continue
    text = kt.read_text(encoding="utf-8")
    if "Preview" in text and "ui.tooling.preview" in text:
        # previews are allowed to hardcode copy
        pass
    for match in FRENCH.finditer(text):
        literal = match.group(1) or match.group(2)
        if re.search(r"[a-zà-ÿ]{3,}\s", literal) and not literal.startswith("$"):
            line = text[: match.start()].count("\n") + 1
            problems.append(f"{kt.relative_to(ROOT)}:{line}: littéral en dur « {literal[:40]} »")

# --------------------------------------------------------------- 4. imports
declared: set[str] = set()
DECL = re.compile(
    r"^[ \t]*(?:@[\w.]+(?:\([^)\n]*\))?[ \t]*)*"
    r"(?:public |internal |private |protected )?"
    r"(?:open |data |sealed |abstract |value |inner |enum |annotation )*"
    r"(?:fun|class|object|interface|val|var|typealias|annotation)\s+"
    r"(?:<[^>\n]+>\s*)?(?:[\w.]+\.)?([A-Za-z0-9_]+)",
    re.M,
)
for kt in ROOT.rglob("src/main/kotlin/**/*.kt"):
    if "build" in kt.parts:
        continue
    declared |= {m for m in DECL.findall(kt.read_text(encoding="utf-8")) if m != "class"}

for kt in ROOT.rglob("src/**/*.kt"):
    if "build" in kt.parts:
        continue
    text = kt.read_text(encoding="utf-8")
    for imp in re.findall(r"^import (io\.pulsefit\.[A-Za-z0-9_.]+)", text, re.M):
        symbol = imp.rsplit(".", 1)[-1]
        if symbol in {"*", "R"}:
            continue
        if symbol not in declared:
            problems.append(f"{kt.relative_to(ROOT)}: import non résolu {imp}")

if problems:
    print(f"{len(problems)} problème(s) :")
    for p in sorted(set(problems)):
        print("  ·", p)
    sys.exit(1)
print("Ressources, traductions, littéraux et imports : cohérents.")
