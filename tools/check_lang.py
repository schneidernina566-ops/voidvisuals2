"""Lists English menu texts without a German translation."""
import re, pathlib
R = pathlib.Path(__file__).parent.parent / "src/client/java/de/voidvisuals/client"
lang = set()
for l in (R / "Lang.java").read_text().split('"""')[1].split("\n"):
    q = l.strip().split(" = ")
    if len(q) >= 2 and len(q) % 2 == 0: lang.add(" = ".join(q[:len(q) // 2]))
used = set()
S = r'"((?:[^"\\]|\\.)*)"'
m = (R / "Modules.java").read_text()
used |= {s for s in re.findall(S, m) if re.search(r"[A-Z]", s) and not re.fullmatch(r"[A-Z_]+", s)}
g = (R / "gui/VoidScreen.java").read_text() + (R / "gui/ColorPicker.java").read_text() + (R / "hud/HudEditorScreen.java").read_text() + (R / "hud/HudLayout.java").read_text() + (R / "hud/HudRenderer.java").read_text() + "".join(p.read_text() for p in (R / "features").glob("*.java")) + (R / "VoidVisualsClient.java").read_text() + (R / "resourcepacks/ResourcepackMixer.java").read_text()
used |= {s for s in re.findall(S, g) if re.search(r"[A-Z][a-z]", s) or re.search(r"[a-z] [a-z]", s)}
import json
C = R / "cosmetics"
c = "".join((C / f"{n}.java").read_text() for n in ("Opt", "Slot", "HatBuilder", "Importer", "ModelData", "CapeImage", "Creations", "CapeArt", "Auras", "Doll", "Catalog")) + (R / "gui/CosmeticsScreen.java").read_text() + (R / "gui/Creator.java").read_text() + (R / "gui/Window.java").read_text()
c = re.sub(r"LOGGER\.\w+\(.*", "", c)
used |= {s for s in re.findall(S, c) if re.search(r"^[A-Z][a-z]", s) or re.search(r"[a-z] [a-z]", s)}
used |= {i["name"] for i in json.loads((R.parent.parent.parent.parent / "resources/assets/voidvisuals/cosmetics/index.json").read_text())}
skip = {"Deutsch", "English", "Void Visuals", "HUD Editor", "Name", "VOIDED"}
for s in sorted(used - lang - skip): print(repr(s))
