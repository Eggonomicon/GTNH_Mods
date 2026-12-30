"""The finished machine's picture on each multiblock's guide page (2.25.0): run last, after the other guide tools.

python tools/guide_pictures.py            puts the pictures there are on their pages
python tools/guide_pictures.py <folder>   first makes them from screenshots: <folder>/<page>.png, 1280 x 720
"""
import glob
import os
import re
import sys

G = 'src/main/resources/assets/valiertweaks/guidenh/_en_us/'
P = 'src/main/resources/assets/valiertweaks/guidenh/pictures/'
W, H = 320, 180
SCENE = '<GameScene '
NOTE = 'Finished. Below are the blocks it is built from: place the last one and it turns into this.'

if len(sys.argv) > 1:
    from PIL import Image
    os.makedirs(P, exist_ok=True)
    for f in glob.glob(os.path.join(sys.argv[1], '*.png')):
        a = Image.open(f).convert('RGB').resize((W, H), Image.LANCZOS)
        a.quantize(64, dither=Image.Dither.NONE).save(P + os.path.basename(f), optimize=True)

n, missing = 0, []
for f in sorted(os.listdir(G)):
    s = old = open(G + f, encoding='utf8').read()
    s = re.sub(r'<FloatingImage src="/pictures/[^\n]*\n\n[^\n]*\n\n', '', s)
    if f.endswith('.md') and '<ImportStructureLib' in s:
        if os.path.exists(P + f[:-3] + '.png'):
            s = s.replace(SCENE, '<FloatingImage src="/pictures/%s.png" displayWidth="300" wrap="inline" alt="Finished" />\n\n%s\n\n%s' % (f[:-3], NOTE, SCENE), 1)
            n += 1
        else: missing.append(f)
    if s != old: open(G + f, 'w', encoding='utf8', newline='\n').write(s)
print(n, 'pictures; without one:', missing)
