# SCI-FI / native 32x32

Nine production PNGs, each exactly **32x32 RGBA**. Same Valier crate construction,
with newly drawn one-pixel bevels, slotted fasteners, finer boards, continuous
split-V braces and detailed controller centres. These are native renders, not
enlarged 16px PNGs. No filtering or anti-aliasing is used on the artwork.

## Palette

| Role | Hex |
|---|---|
| ink | `#172029` |
| strip | `#0E151C` |
| base | `#3C4850` |
| shade | `#333E46` |
| grain | `#435058` |
| edge | `#4C5C65` |
| metal | `#7E9199` |
| shine | `#AFBEC2` |
| rune | `#338F98` |
| glow | `#8DD5CF` |
| violet | `#566B75` |
| wood | `#3F5059` |

Frame greys: `#242424`, `#303030`, `#3C3C3C`, `#4C4C4C`, `#5C5C5C`, `#6C6C6C`.
Twelve theme colours plus six neutral frame greys. Controller frames have their
finished theme colours. Preview-only tier tints are in `composite`.

## Faces

- `barrel_front`: Large quiet cargo display with narrow reinforced rails and one cyan status slit.
- `barrel_side`: Solid cargo crate: wide split-V struts, bolted joins and a cyan identity tab.
- `barrel_top`: Three simple cargo-lid slabs with end rails, two recessed joints and a cyan latch.
- `controller_front`: Four miniature cargo displays around a square cyan sorting lamp.
- `controller_side`: Reinforced V-strut cargo side with a small cyan routing indicator.
- `controller_top`: Three-slab controller lid with a compact illuminated routing socket.

## Pixel layout

The original 16px layout scales proportionally by two. The four-pixel outer
ring is the frame: x=0..3 or 28..31, or y=0..3 or 28..31. All those pixels are
transparent in each barrel body PNG and opaque neutral greys in its frame PNG.
The remaining body interior is opaque; the frame interior is transparent.

- Barrel item overlay: x=6..25, y=4..21. Only calm base/shade/grain colours.
- Count and lock/void overlay band: x=4..27, y=22..27. Uniform dark strip.
- Controller fronts instead have four independent 8x8 mini-barrels around a
  crystal, lamp or gauge. They intentionally do not use the item/count layout.
- Each source pixel is opaque or fully transparent; no intermediate alpha.

## Exact provenance and reproduction

All pixels are original coordinate placements in [`../make_textures.py`](../make_textures.py).
No image model, prompt, external images, textures, fonts, screenshots, noise
textures or asset packs are read by this generator. The user's earlier images
informed only the broad crate construction. Pixel geometry, joinery, split-V
signature and motifs are newly drawn. `palette.json` contains our theme colours;
`label_font.py` contains our own small preview-label alphabet.

Run `python art-incoming/codex/32x32/make_textures.py` from the workspace, or run
`python make_textures.py` inside an extracted copy of this set. Pillow is required.
All drawing primitives land on the native 32px grid. Native microdetails are
one pixel wide; larger structural dimensions keep the original UV proportions.

`preview.png` presents all six faces side by side at 8x nearest-neighbour with
steel sample frames, cube views and a tiled wall. `../overview.png` compares
the four themes at 4x using sample theme-coloured tiers. Previews intentionally
exceed 32x32. All PNGs, including previews, are RGBA.

See [`../validation.json`](../validation.json) for dimensions, palette/mask checks,
count-strip luminance, PNG hashes and optional native-detail comparison to the
previous 16px set. No game files were installed or modified.
