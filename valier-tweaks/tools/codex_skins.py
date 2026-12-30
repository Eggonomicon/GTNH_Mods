"""Makes the in-game textures of the 32x32 barrel skins Codex drew (2.4.4: Sci-fi) from their layers in
art/codex-32/ (see its README). It never runs Codex's own script; it only reads its PNGs.

    python -I tools/codex_skins.py            # writes src/main/resources/assets/valiertweaks/textures/blocks/

Each theme gives barrel_<theme>_<face>_<tier>.png for the 15 tiers: the body layer as drawn, with the frame layer's
greys turned into the tier's metal (the same metals as gen_textures.py's barrels; Creative in its diagonal bands).
The controller's three faces are copied as drawn (it has no tiers).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_textures as g  # noqa: E402
from PIL import Image  # noqa: E402

THEMES = {'SCI-FI': 'scifi'}  # Codex's folder: the skin's texture key (BarrelSkin.KEYS)
SRC = os.path.join(g.ROOT, 'art', 'codex-32')
GREY_LO, GREY_HI = 36, 108  # the frame greys Codex used, darkest to lightest


def metal(tier, x, y, grey):
    """A frame grey (lit from the top left) in a tier's metal: darkest grey -> the metal's shadow, lightest -> its shine."""
    lo, hi = g.CREATIVE_BANDS[((x + y) // 6) % 3] if tier == 7 else g.BARREL_METAL[tier]
    t = max(0.0, min(1.0, (grey - GREY_LO) / float(GREY_HI - GREY_LO)))
    return g.mix(g.shade(lo, 0.7), g.shade(hi, 1.1), t) + (255,)


def main(src):
    out = os.path.join(g.OUT, 'blocks')
    for folder, key in THEMES.items():
        d = os.path.join(src, folder)
        for face in ('front', 'side', 'top'):
            body = Image.open(os.path.join(d, 'barrel_%s_body.png' % face)).convert('RGBA')
            frame = Image.open(os.path.join(d, 'barrel_%s_frame.png' % face)).convert('RGBA')
            for tier in range(15):
                img = body.copy()
                fp, ip = frame.load(), img.load()
                for y in range(img.size[1]):
                    for x in range(img.size[0]):
                        c = fp[x, y]
                        if c[3]:
                            ip[x, y] = metal(tier, x, y, c[0])
                img.save(os.path.join(out, 'barrel_%s_%s_%d.png' % (key, face, tier)))
            Image.open(os.path.join(d, 'controller_%s.png' % face)).convert('RGBA').save(
                os.path.join(out, 'barrel_controller_%s_%s.png' % (key, face)))
        print('wrote', key)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else SRC)
