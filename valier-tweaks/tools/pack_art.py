"""Packs the art's model.json files (Codex's output folder, read only) into a mod's resources for client.art.ArtModel.

python -I tools/pack_art.py tweaks <resources folder>
python -I tools/pack_art.py magic  <resources folder>
python -I tools/pack_art.py network <resources folder>   (2.25.0: only adds the Arcane Dimensional Network)

A model becomes assets/<mod>/art/<id>.json: {"n": skins, "p": [body, mover, mover2, hot, boost], "m": [their motions], size...}. A shape is one flat
list: [type, skin, light or -1, numbers..., turn...]. Skins go to textures/blocks/art, each drawn in a light of its own also as
<skin>_lit: grey, so that the light gives the colour, as the art's own preview draws it.
"""
import json
import sys
from pathlib import Path

from PIL import Image

ART = Path(r"C:\Minecraft\ValierMagic\Art\Codex")
OUT = ART / "out"
SOLO = ART / "reference/textures/solo"
FACES = ["north", "south", "west", "east", "up"]
AXES = "xyz"


OURS = ("arcane_envoy", "astral_bridge", "astral_sentinel", "astral_gate", "astral_larder",
        "grid_plug", "grid_point", "grid_cell", "grid_cell_lit_0", "grid_cell_lit_1", "grid_cell_lit_2", "grid_cell_lit_3", "grid_controller",  # 2.28.0, tools/arcane_blocks.py
        "loot_spawner", "xp_crafter", "arcane_chest", "arcane_chest_lid",
        "satchel_dock")  # 2.30.0
LIGHTS = {"tier": 1 << 25, "net": 1 << 26}  # ArtModel puts the block's own colour there


def r(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


def shape(s, skins, used):
    lit = "light" in s
    name = s.get("skin", "glow")
    used.add((name, lit))
    if name not in skins:
        skins.append(name)
    head = [None, skins.index(name), (LIGHTS.get(s["light"]) or int(s["light"][1:], 16)) if lit else -1]
    if "box" in s:
        body = [0] + head[1:] + [r(v) for v in s["box"]]
    elif "crystal" in s:
        body = [1] + head[1:] + [r(v) for v in s["crystal"]]
    elif "picture" in s:
        body = [2] + head[1:] + [FACES.index(s["picture"])] + [r(v) for v in s["rect"]] + [r(s["at"])]
    else:
        axis = s.get("tube") or s["ring"]
        body = [3] + head[1:] + [AXES.index(axis)] + [r(v) for v in s["centre"]] + [r(s["from"]), r(s["to"]), r(s.get("h0", 0)), r(s.get("h1", 0)),
                                                                                    r(s["r0"]), r(s["r1"]), int(s["sides"])]
    if "turn" in s:
        a, x, y, z, g = s["turn"]
        body += [AXES.index(a), r(x), r(y), r(z), r(g)]
    return body


def motion(text):
    """"spin y 8 0 8 speed 3" -> [0 spin or 1 slide, axis, x, y, z, how much]"""
    if not text:
        return []
    kind, axis, x, y, z, _, k = text.split()
    return [["spin", "slide"].index(kind), AXES.index(axis), r(x), r(y), r(z), r(k)]


def pack(path, name, to, used, glyphs, change=None):
    m = json.loads(path.read_text(encoding="utf-8"))
    if change:
        m = change(m, name)
    skins, parts = [], []
    oc = m.get("overclock") or {}
    for g in ("body", "mover", "mover2", "hot"):
        parts.append([shape(s, skins, used) for s in m["parts"].get(g, [])])
    parts.append([shape(s, skins, used) for s in oc.get("shapes", [])])
    mo = m.get("motion") or {}
    out = {"n": skins, "m": [motion(mo.get(g)) for g in ("body", "mover", "mover2", "hot")] + [motion(oc.get("motion"))], "p": parts}
    if "size" in m:
        out["size"] = m["size"]
        out["at"] = m["controller"]
    if m.get("authored_axis"):
        out["axis"] = m["authored_axis"]
    (to / "art").mkdir(parents=True, exist_ok=True)
    (to / "art" / f"{name}.json").write_text(json.dumps(out, separators=(",", ":")), encoding="utf-8", newline="\n")
    glyphs[name] = path.parent / "glyph.png"
    return sum(map(len, parts))


def network(to, used, glyphs):
    """2.25.0: the Arcane Dimensional Network. A Vault's eight folios are models of their own, with their light on them, so
    that a Vault shows the ones it holds."""
    names, n = [], 0
    src = OUT / "arcane-dimensional-art"

    def coloured(m, name):
        for part in list(m["parts"].values()) + [(m.get("overclock") or {}).get("shapes", [])]:
            for s in part:
                if s.get("skin") == "glyph" and "light" not in s:
                    s["skin"] = "plate_" + name
        return m

    for name in ("astral_loom", "folio_vault", "scrying_glass") + OURS:
        path = (Path(__file__).resolve().parent / "art" if name in OURS else src) / name / "model.json"  # ours: tools/envoy_model.py, bridge_model.py
        if name != "folio_vault":
            n += pack(path, name, to, used, glyphs, coloured)
            names.append(name)
            continue
        m = coloured(json.loads(path.read_text(encoding="utf-8")), name)
        body, hot, gone, lights = m["parts"]["body"], m["parts"]["hot"], set(), set()
        glyph = path.parent / "glyph.png"
        for s in json.loads((src / name / "states.json").read_text(encoding="utf-8"))["slots"]:
            a, b = s["body"]
            gone.update(range(a, b))
            lights.add(s["activity"])
            skins = []
            shapes = [shape(q, skins, used) for q in body[a:b] + [hot[s["activity"]]]]
            each = f"folio_socket_{s['slot']}"
            (to / "art" / f"{each}.json").write_text(json.dumps({"n": skins, "m": [[]] * 5, "p": [shapes, [], [], [], []]}, separators=(",", ":")),
                                                     encoding="utf-8", newline="\n")
            glyphs[each] = glyph
            names.append(each)
            n += len(shapes)
        m["parts"]["body"] = [q for i, q in enumerate(body) if i not in gone]
        m["parts"]["hot"] = [q for i, q in enumerate(hot) if i not in lights]
        skins, oc, mo = [], m.get("overclock") or {}, m.get("motion") or {}
        parts = [[shape(q, skins, used) for q in m["parts"].get(g, [])] for g in ("body", "mover", "mover2", "hot")]
        parts.append([shape(q, skins, used) for q in oc.get("shapes", [])])
        out = {"n": skins, "m": [motion(mo.get(g)) for g in ("body", "mover", "mover2", "hot")] + [motion(oc.get("motion"))], "p": parts}
        (to / "art" / f"{name}.json").write_text(json.dumps(out, separators=(",", ":")), encoding="utf-8", newline="\n")
        glyphs[name] = glyph
        names.append(name)
        n += sum(map(len, parts))
    return names, n


def textures(to, used, glyphs):
    d = to / "textures/blocks/art"
    (d / "glyph").mkdir(parents=True, exist_ok=True)

    def lit(img):
        img = img.convert("RGBA")
        img.putdata([(v, v, v, a) for v, a in ((int(255 * (.48 + .52 * max(p[:3]) / 255)), p[3]) for p in img.getdata())])
        return img

    names = []
    for name, light in sorted(used):
        if name == "glyph":
            continue
        src = OUT / "skins" / f"{name}.png"
        if name.startswith("plate_"):  # a picture in its own colours: that model's glyph
            src = OUT / "arcane-dimensional-art" / name[6:] / "glyph.png"
            if name[6:] in OURS:
                src = Path(__file__).resolve().parent / "art" / name[6:] / "glyph.png"
        if not src.is_file():
            src = SOLO / f"{name}.png"
        img = Image.open(src).convert("RGBA")
        n = name + ("_lit" if light else "")
        (lit(img) if light else img).save(d / f"{n}.png", optimize=True)
        names.append(n)
    for name, src in glyphs.items():
        lit(Image.open(src)).save(d / "glyph" / f"{name}.png", optimize=True)
    if ("glyph", False) in used:
        raise SystemExit("a glyph with no light of its own")
    return names


def main():
    mod, res = sys.argv[1], Path(sys.argv[2])
    to = res / ("assets/valiertweaks" if mod == "tweaks" else "assets/valiermagic")
    used, glyphs, shapes = set(), {}, 0
    if mod == "network":  # only adds to what is there
        to = res / "assets/valiertweaks"
        more, shapes = network(to, used, glyphs)
        path = to / "art" / "index.json"
        index = json.loads(path.read_text(encoding="utf-8"))
        for key, now in (("skins", textures(to, used, glyphs)), ("models", more)):
            index[key] += [n for n in now if n not in index[key]]
        path.write_text(json.dumps(index, separators=(",", ":")), encoding="utf-8", newline="\n")
        print(len(more), "models,", shapes, "shapes")
        return
    if mod == "tweaks":
        folders = ["multiblocks", "components"]
        models = [(p, p.parent.name) for f in folders for p in sorted((OUT / f).glob("*/model.json"))]
    else:
        models = [(OUT / e["model"], e["id"]) for e in json.loads((OUT / "valier-magic.json").read_text(encoding="utf-8"))]
    for p, name in models:
        shapes += pack(p, name, to, used, glyphs)
    names = textures(to, used, glyphs)
    index = {"skins": names, "models": [n for _, n in models]}
    (to / "art" / "index.json").write_text(json.dumps(index, separators=(",", ":")), encoding="utf-8", newline="\n")
    print(len(models), "models,", shapes, "shapes,", len(names), "skins,", len(glyphs), "glyphs")


if __name__ == "__main__":
    main()
