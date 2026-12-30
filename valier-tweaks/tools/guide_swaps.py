"""2.24.0: the parts list under "Structure" becomes the table every older page has, with what may replace each block.

    python tools/guide_swaps.py
"""
import glob
import re

LINE = r'- \*\*([A-Z0-9])\*\* ([0-9,]+) <ItemLink id="(valiertweaks:grand_part:(\d+))"/>[^\n]*\n'
HEAD = '| Block | Letter | How many | What may replace it |\n| --- | --- | --- | --- |\n'


def table(m):
    s = HEAD
    for letter, n, item, meta in re.findall(LINE, m.group(0)):
        swap = 'Nothing' if meta != '4' else 'An energy [hatch](grand_hatches.md), no other' if any(k in f for k in ONLY_ENERGY) else 'Any [hatch](grand_hatches.md)'
        s += '| <ItemImage id="%s"/> <ItemLink id="%s"/> | **%s** | %s | %s |\n' % (item, item, letter, n, swap)
    return s


ONLY_ENERGY = ('aether_switchyard', 'runic_step_tower')  # as GrandShape.fits has it
done = 0
for f in glob.glob('src/main/resources/assets/valiertweaks/guidenh/_en_us/*.md'):
    s = open(f, encoding='utf8').read()
    t, n = re.subn(r'(?:' + LINE.replace('(', '(?:').replace('(?:?:', '(?:') + r')+', table, s) if 'What may replace it' not in s else (s, 0)
    if n:
        open(f, 'w', encoding='utf8', newline='\n').write(t)
        done += 1
print(done, 'pages')
