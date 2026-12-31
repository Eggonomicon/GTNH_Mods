"""The nine folios (2.25.0): a clasped book, its cover and rune in its tier's colours. python -I tools/folio_textures.py"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/valiertweaks/textures/items"
# cover, rune, clasp
TIERS = {
    "linen": ("#B9A27C", "#6A4E2E", "#8A8F98"), "silverleaf": ("#7F93A8", "#E8F4FF", "#D8E0E8"), "runed": ("#3E4A78", "#8FB4FF", "#D9A83C"),
    "astral": ("#33285E", "#C79BFF", "#E7C35A"), "celestial": ("#1F5C78", "#8AF2FF", "#F2E2A0"), "cosmic": ("#561F63", "#FF8AE6", "#F0B24A"),
    "infinite": ("#8A2C22", "#FFC04A", "#F4E7C4"), "transcendent": ("#16614A", "#7DFFB8", "#F0D070"), "eternal": ("#1B1B2A", "#FFFFFF", "#7CF0FF"),
}
SHAPE = """
................
...oooooooooo...
..oCCCCCCCCCCo..
..oCLLLLLLLLDgg.
..oCLcccccccDpgo
..oCLccrrccccDpo
..oCLcrccrccDppo
..oCLcrrrrccDgg.
..oCLcrccrccDggo
..oCLccrrcccDpgo
..oCLcccrcccDppo
..oCLcccccccDppo
..oCDDDDDDDDDppo
..oppppppppppppo
...oooooooooooo.
................
""".split()


def rgb(h, f=1.0):
    return tuple(min(255, int(int(h[i:i + 2], 16) * f)) for i in (1, 3, 5)) + (255,)


for name, (cover, rune, clasp) in TIERS.items():
    img = Image.new("RGBA", (16, 16))
    key = {"o": rgb(cover, .38), "C": rgb(cover, .72), "L": rgb(cover, 1.25), "c": rgb(cover), "D": rgb(cover, .62), "r": rgb(rune), "g": rgb(clasp),
           "p": (226, 214, 184, 255)}
    for y, row in enumerate(SHAPE):
        for x, k in enumerate(row):
            if k in key:
                img.putpixel((x, y), key[k])
    img.save(OUT / f"folio_{name}.png")
