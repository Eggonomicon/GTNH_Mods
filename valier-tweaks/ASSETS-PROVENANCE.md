# Where Valier Tweaks' art comes from

Every texture in `src/main/resources/assets/valiertweaks/textures/` is drawn by `tools/gen_textures.py` (the Moon blocks', 2.6.0, by `tools/gen_moon_textures.py`), from code: no
image is used as input, and nothing is copied or traced from vanilla Minecraft, GregTech, EnderIO, Create or any other
mod. Run `python tools/gen_textures.py --preview` to draw them again; `docs/textures-preview.png` shows them side by
side. The one exception is the Sci-fi barrel skin (2.4.4, below): Codex drew it, also from code, and
`tools/codex_skins.py` makes the game textures from its layers in `art/codex-32/`.

| Texture | What it is |
|---|---|
| `blocks/moon/mare_regolith.png` (2.6.0) | Dark charcoal regolith with soft mottling and small lit-edged pits: the Mare's top layer. Drawn by `tools/gen_moon_textures.py` (as every Moon texture below), from code |
| `blocks/moon/mare_regolith_light.png` (2.6.0) | The same regolith in light grey: the underside of Lunar Moss |
| `blocks/moon/lunar_moss_top.png`, `lunar_moss_side.png` (2.6.0) | Pale sage-teal moss clumps over grey regolith; the side is regolith with a ragged moss fringe along the top |
| `blocks/moon/impact_glass.png` (2.6.0) | Dark green-black glass, partly see-through, with lighter flow lines, a few bubbles and a lit top-left edge |
| `blocks/moon/starglass.png` (2.6.0) | Pale cyan see-through crystal in diagonal facets with white sparkles and a bright rim |
| `blocks/moon/moonbloom.png` (2.6.0) | Three pale lavender mushroom caps on thin stalks with glowing white and mint spots, small buttons at the base, on a clear background |
| `blocks/loot_spawner.png` | A dark steel cage frame with a gold inner frame, gold bar tips and corner rivets; open between the bars |
| `blocks/xp_crafter_side.png` | Machine casing with a round gold-rimmed window onto glowing green liquid XP |
| `blocks/xp_crafter_top.png` | Casing with a funnel grate, green glowing through its slots |
| `blocks/xp_crafter_bottom.png` | Plain bevelled casing with corner rivets |
| `blocks/item_pipe_0..6.png` | Banded pipe metal in each tier's colour (bronze, steel, blue aluminium, ender violet, emerald, crimson; creative in diagonal pink, cyan and gold bands) with a dark middle seam |
| `blocks/fluid_pipe_0..6.png` | The same metals with a glass stripe showing water |
| `items/pipe_configurator.png` | A wooden clipboard with a steel clip; on its paper, a short blue pipe and two lines of notes |
| `blocks/pipe_plate.png` | A light grey bevelled plate with a dark centre, tinted at run time by the face's mode |
| `blocks/barrel_side_7.png`, `barrel_front_7.png`, `barrel_top_7.png` (2.3.1) | The Creative barrel: the same staves, rim and lid, with the metal in the diagonal magenta, cyan and gold bands of the Creative Satchel and Flask |
| `blocks/barrel_side_0..6.png`, `barrel_front_0..6.png`, `barrel_top_0..6.png` (2.3.0) | Wooden staves held by two metal bands and a rim in each tier's GregTech hull metal (iron, steel, aluminium, stainless steel, titanium, tungstensteel, chrome); the front with a recessed label panel; the lid with planks across and a small metal plate |
| `items/barrel_upgrade_1..6.png` (2.3.0) | A band of the tier's metal around a green up arrow |
| `blocks/barrel_controller_side.png`, `barrel_controller_front.png`, `barrel_controller_top.png` (2.4.0) | The Barrel Controller: a 2 px stone frame around barrel staves with an iron band (sides), four small barrel heads around a red lamp (front), and smooth stone with a set diamond (top) |
| `blocks/barrel_dark_side_0..7.png`, `barrel_dark_front_0..7.png`, `barrel_dark_top_0..7.png` (2.4.4) | The Dark oak barrel skin: the same barrel shapes (rim, bands and lid plate in each tier's metal) with near-black staves and a darker label panel |
| `blocks/barrel_hull_side_0..7.png`, `barrel_hull_front_0..7.png`, `barrel_hull_top_0..7.png` (2.4.4) | The Machine hull barrel skin: grey steel plates with a middle seam and rivets in place of staves (the lid in four riveted plates), a dark steel label panel; rim and bands in each tier's metal |
| `blocks/barrel_gilded_side_0..7.png`, `barrel_gilded_front_0..7.png`, `barrel_gilded_top_0..7.png` (2.4.4) | The Gilded barrel skin: mahogany staves with gold corner flourishes, gold studs, gold rivets, a gold label frame and a gold lid plate; rim and bands in each tier's metal |
| `blocks/barrel_controller_dark_*.png`, `barrel_controller_hull_*.png`, `barrel_controller_gilded_*.png` (side, front, top; 2.4.4) | The Barrel Controller's skins: its frame in dark basalt, riveted steel or gold around that skin's barrel body; the band, lamp cross and diamond ring in the skin's metal |
| `blocks/barrel_scifi_side_0..7.png`, `barrel_scifi_front_0..7.png`, `barrel_scifi_top_0..7.png` (32x32, 2.4.4) | The Sci-fi barrel skin: blue-grey chamfered panels with cyan lights, a dark display on the front with a darker count strip; a 4 px frame in each tier's metal. Drawn by OpenAI Codex at the user's request on 30 Nov 2026 with its own script (`art/codex-32/make_textures.py`: every pixel placed in code; no image model, images, fonts or asset packs read; see `art/codex-32/SCI-FI/NOTES.md` and `validation.json`). `tools/codex_skins.py` takes its body layers as drawn and recolours its grey frame layers into the tiers' metals (the same metals as the other barrels) |
| `blocks/barrel_controller_scifi_side.png`, `_front.png`, `_top.png` (32x32, 2.4.4) | The Barrel Controller's Sci-fi skin: steel panels and four small framed panels round a cyan core; from the same Codex script, copied as drawn |
| `items/satchel_0..6.png` (2.3.0) | A leather satchel with a strap loop, a flap edged in the tier's metal and a clasp (Creative: rainbow bands) |
| `items/flask_0..6.png` (2.3.0) | A round glass flask of blue fluid with a neck band and cap in the tier's metal |
| `items/satchel_upgrade_1..5.png`, `flask_upgrade_1..5.png` (2.3.0) | The barrel upgrade's band around a small satchel or a blue drop |
| `blocks/satchel_dock_*.png` (2.3.0) | A steel casing with corner rivets and a green status strip; the top a recessed tray, showing the satchel or flask when one is docked |
| `blocks/grid_plug_0..7.png`, `grid_point_0..7.png`, `grid_cell_0..7.png`, `grid_controller.png` (2.3.0) | A dark casing with a bevelled rim and rivets; in the tier's GregTech voltage colour a socket with two prongs (plug), a dot with four rays (point), charge bars (cell), a ring around a dot (controller) |
| `blocks/grid_light.png` (2.3.0) | A one-pixel ring just inside a Grid block's rim, white and brighter on the top and left; the game tints it in the network's colour |
| `blocks/grid_arm_0..7.png` (2.3.1) | A Grid Plug's or Point's arm and plate: dark casing with a cross of the tier's colour through the middle and dark edges beside it |
| `gui/pipe_icons.png` | The pipe menu's icons, from `tools/gui_icons.py` (also code only): mode arrows, sheets, crates, a book, an eye, a camera, a tag, a black hole (void) and three bins (the spread settings); `docs/pipe-icons-preview.png` |

Rule: a new texture goes into the script. A hand-drawn one must be logged here, with who drew it.
