"""Copies the model drawing code of this mod into Valier Magic, under its own name: python -I tools/sync_art.py <Valier Magic's folder>"""
import sys
from pathlib import Path

here = Path(__file__).resolve().parent.parent
to = Path(sys.argv[1]).resolve()
text = (here / "src/main/java/com/valier/tweaks/client/art/ArtModel.java").read_text(encoding="utf-8")
text = text.replace("package com.valier.tweaks.client.art;", "package com.valier.magic.client.art;").replace('MOD = "valiertweaks"', 'MOD = "valiermagic"')
out = to / "src/main/java/com/valier/magic/client/art/ArtModel.java"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(text, encoding="utf-8", newline="\n")
(to / "tools/pack_art.py").write_bytes((here / "tools/pack_art.py").read_bytes())
print(out)
