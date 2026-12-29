"""2.22.0: writes machine/GrandLayouts.java, how the large machines are built, from the layouts in their models:

    python -I tools/grand_layouts.py [the art's folder]

Layers from the ground up with | between, rows from the front back with / between, places across from left (seen from behind the
front) to right: B casing, F brass frame, G sight frame, K spindle housing, C the controller, H a service casing or any hatch.
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
ART = Path(sys.argv[1] if len(sys.argv) > 1 else 'C:/Minecraft/ValierMagic/Art/Codex/out') / 'multiblocks'
out = []
for d in sorted(p for p in ART.iterdir() if (p / 'model.json').exists()):
    m = json.load(open(d / 'model.json', encoding='utf-8'))
    w, h, l = m['size']
    layers = m['layers']
    assert len(layers) == h and all(len(y) == l and all(len(r) == w for r in y) for y in layers), d.name
    c = [(x, y, z) for y in range(h) for z in range(l) for x in range(w) if layers[y][z][x] == 'C']
    assert c == [tuple(m['controller'])] and c[0][1:] == (0, 0), (d.name, c)
    while all(set(r) == {'.'} for r in layers[-1]):
        layers.pop()
    text = '|'.join('/'.join(y) for y in layers)
    assert set(text) <= set('BFGKCH.|/'), d.name
    out.append((d.name, text))
java = ['package com.valier.tweaks.machine;', '', '/** Written by tools/grand_layouts.py: how the large machines are built (see there for the letters). */', 'final class GrandLayouts {', '',
        '    private GrandLayouts() {}', '', '    static String of(String id) {', '        switch (id) {']
for i, t in out:
    java += ['            case "%s":' % i, '                return "%s";' % t]
java += ['            default:', '                throw new IllegalArgumentException(id);', '        }', '    }', '}', '']
(HERE / 'src/main/java/com/valier/tweaks/machine/GrandLayouts.java').write_text('\n'.join(java), encoding='utf-8', newline='\n')
for i, t in out:
    print(i, {k: t.count(k) for k in 'BFGKH'}, len(t.split('|')), 'layers')
