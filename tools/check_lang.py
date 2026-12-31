"""Lists English menu texts without a German translation."""
import json, pathlib, re
R = pathlib.Path(__file__).parent.parent / "src/client/java/de/voidvisuals/client"
lang = {}
for name in ("Lang", "LangNew"):
    for l in (R / f"{name}.java").read_text().split('"""')[1].split("\n"):
        q = l.strip().split(" = ")
        if len(q) >= 2 and len(q) % 2 == 0:
            k = " = ".join(q[:len(q) // 2])
            if k in lang: print("twice:", repr(k))
            lang[k] = 1
        elif l.strip(): print("not a pair:", repr(l.strip()))
S = r'"((?:[^"\\]|\\.)*)"'
used = set()
for p in R.rglob("*.java"):
    if p.stem in ("Lang", "LangNew") or p.parent.name == "mixin": continue
    t = re.sub(r"LOGGER\.\w+\(.*", "", p.read_text())
    if p.stem == "Modules": used |= {s for s in re.findall(S, t) if re.search(r"[A-Z]", s) and not re.fullmatch(r"[A-Z_]+", s)}
    else: used |= {s for s in re.findall(S, t) if re.search(r"^[A-Z][a-z]", s) or re.search(r"[a-z] [a-z]", s)}
used |= {i["name"] for i in json.loads((R.parent.parent.parent.parent / "resources/assets/voidvisuals/cosmetics/index.json").read_text())}
skip = {"Deutsch", "English", "Void Visuals", "HUD Editor", "Name", "VOIDED"}
for s in sorted(used - set(lang) - skip): print(repr(s))
