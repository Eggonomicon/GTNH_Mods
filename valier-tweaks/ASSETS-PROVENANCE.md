# Where Valier Tweaks' art comes from

Every texture in `src/main/resources/assets/valiertweaks/textures/` is drawn by `tools/gen_textures.py` (the Moon blocks', 2.6.0, by `tools/gen_moon_textures.py`; the space infusions', 2.7.0, by `tools/gen_space_textures.py`), from code: no
image is used as input, and nothing is copied or traced from vanilla Minecraft, GregTech, EnderIO, Create or any other
mod. Run `python tools/gen_textures.py --preview` to draw them again; `docs/textures-preview.png` shows them side by
side. The one exception is the Sci-fi barrel skin (2.4.4, below): Codex drew it, also from code, and
`tools/codex_skins.py` makes the game textures from its layers in `art/codex-32/`.

| Texture | What it is |
|---|---|
| `blocks/moon/mare_soil.png` (2.6.0) | Dark charcoal soil with soft mottling and small lit-edged pits: the Mare Lakes' ground. Drawn by `tools/gen_moon_textures.py` (as every Moon texture below), from code |
| `blocks/moon/moon_dirt.png` (2.6.0) | The same in light grey: the underside of Lunar Moss and Alien Grass |
| `blocks/moon/lunar_moss_top.png`, `lunar_moss_side.png` (2.6.0) | Pale sage-teal moss clumps over grey regolith; the side is regolith with a ragged moss fringe along the top |
| `blocks/moon/alien_grass_top.png`, `alien_grass_side.png` (2.6.0) | Blue-teal grass with lighter blade tips and a few cyan glints; the side is grey moon dirt with a ragged grass fringe |
| `blocks/moon/impact_glass.png` (2.6.0) | Dark green-black glass, partly see-through, with lighter flow lines, a few bubbles and a lit top-left edge |
| `blocks/moon/starglass.png` (2.6.0) | Pale cyan see-through crystal in diagonal facets with white sparkles and a bright rim |
| `blocks/moon/silverwood_log.png`, `silverwood_log_top.png` (2.6.0) | Pale silver bark in vertical streaks with a few dark marks; the end grain is pale rings inside a bark rim |
| `blocks/moon/silverwood_planks.png` (2.6.0) | Pale silver-blue boards, four to a block, with dark seams and board ends |
| `blocks/moon/silverwood_leaves.png` (2.6.0) | Glowing blue leaves with see-through gaps and white-blue points |
| `blocks/moon/silverwood_sapling.png` (2.6.0) | A pale stem with three round blue leaf clusters, on a clear background |
| `blocks/moon/glowcap_stem.png`, `glowcap_stem_top.png` (2.6.0) | Lilac-white fibrous stem; the top is pale rings |
| `blocks/moon/glowcap_cap.png`, `glowcap_cap_top.png`, `glowcap_cap_gills.png` (2.6.0) | Violet cap with pale spots; the underside is dark purple with glowing mint gills in a star |
| `blocks/moon/starbloom.png` (2.6.0) | Three pale gold star flowers with cyan centres on teal stalks, on a clear background |
| `blocks/moon/alien_fern.png`, `frost_fern.png` (2.6.0) | Four arching fronds with leaflets, teal (alien) or white-blue (frost), on a clear background |
| `blocks/moon/moon_reeds.png` (2.6.0) | Five grey-green reed stalks with pale tips, on a clear background |
| `blocks/moon/glow_vine.png` (2.6.0) | Three hanging teal vine strands with glowing mint bulbs, on a clear background |
| `blocks/moon/floating_pad.png` (2.6.0) | A round pale teal pad with a notch and lighter veins, seen from above, on a clear background |
| `blocks/loot_spawner.png` | A dark steel cage frame with a gold inner frame, gold bar tips and corner rivets; open between the bars |
| `blocks/xp_crafter_side.png` | Machine casing with a round gold-rimmed window onto glowing green liquid XP |
| `blocks/xp_crafter_top.png` | Casing with a funnel grate, green glowing through its slots |
| `blocks/xp_crafter_bottom.png` | Plain bevelled casing with corner rivets |
| `blocks/item_pipe_0..6.png` | Banded pipe metal in each tier's colour (bronze, steel, blue aluminium, ender violet, emerald, crimson; creative in diagonal pink, cyan and gold bands) with a dark middle seam |
| `blocks/fluid_pipe_0..6.png` | The same metals with a glass stripe showing water |
| `blocks/essentia_pipe_0..6.png` (2.8.0) | Our own fluid pipe tiers redrawn by `tools/gen_thaum_textures.py`: the stripe glowing violet to magenta with pale motes, the rim darkened like thaumium |
| `items/aspect_prism.png` (2.8.0) | A faceted gem in rainbow bands with a white glint, drawn by `tools/gen_thaum_textures.py` |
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
| `blocks/fluid_barrel_*front_0..6.png`, `essentia_barrel_*front_0..6.png` (every skin; 2.14.0) | The Valier Fluid and Essentia Barrels' fronts: each skin's own barrel front (above) with its label panel recoloured into tinted glass, blue for fluid and violet for essentia, with a small glint in its top left corner (`tools/tank_barrel_fronts.py`: reads only these barrel fronts and recolours their pixels in code). Their sides and lids are the item barrels' own |
| `blocks/fluid_controller_*front.png`, `essentia_controller_*front.png` (every skin; 2.15.0) | The Valier Fluid and Essentia Controllers' fronts: each skin's own Barrel Controller front with its four little barrel windows recoloured into tinted glass and its core tinted (16px skins), or its cyan screen and lines shifted to the tint (Sci-fi), blue for fluid and violet for essentia (`tools/tank_controller_fronts.py`: reads only the Barrel Controller fronts and recolours their pixels in code). Their sides and tops are the Barrel Controller's own |
| `blocks/conduit_0.png` .. `conduit_5.png`, `conduit_tube.png`, `conduit_glow.png` (+ `.mcmeta`), `conduit_glow_still.png`, `conduit_plate.png`, `conduit_ring.png`, `conduit_icon_0.png` .. `conduit_icon_3.png` (2.16.1) | Valier Conduits and the Universal Pipe, drawn in code by `tools/conduit_textures.py` after the user's own reference picture (dark gunmetal tubes with dashed glowing strips): tubes, glow strip (animated as a pulse), cores with tier colours from our item pipe textures, plate, ring and lane icons. Our art; nothing copied from another mod |
| `blocks/barrel_controller_scifi_side.png`, `_front.png`, `_top.png` (32x32, 2.4.4) | The Barrel Controller's Sci-fi skin: steel panels and four small framed panels round a cyan core; from the same Codex script, copied as drawn |
| `items/satchel_0..6.png` (2.3.0) | A leather satchel with a strap loop, a flap edged in the tier's metal and a clasp (Creative: rainbow bands) |
| `items/flask_0..6.png` (2.3.0) | A round glass flask of blue fluid with a neck band and cap in the tier's metal |
| `items/satchel_upgrade_1..5.png`, `flask_upgrade_1..5.png` (2.3.0) | The barrel upgrade's band around a small satchel or a blue drop |
| `blocks/satchel_dock_*.png` (2.3.0) | A steel casing with corner rivets and a green status strip; the top a recessed tray, showing the satchel or flask when one is docked |
| `blocks/grid_plug_0..7.png`, `grid_point_0..7.png`, `grid_cell_0..7.png`, `grid_controller.png` (2.3.0) | A dark casing with a bevelled rim and rivets; in the tier's GregTech voltage colour a socket with two prongs (plug), a dot with four rays (point), charge bars (cell), a ring around a dot (controller) |
| `blocks/grid_light.png` (2.3.0) | A one-pixel ring just inside a Grid block's rim, white and brighter on the top and left; the game tints it in the network's colour |
| `blocks/grid_arm_0..7.png` (2.3.1) | A Grid Plug's or Point's arm and plate: dark casing with a cross of the tier's colour through the middle and dark edges beside it |
| `gui/pipe_icons.png` | The pipe menu's icons, from `tools/gui_icons.py` (also code only): mode arrows, sheets, crates, a book, an eye, a camera, a tag, a black hole (void) and three bins (the spread settings); `docs/pipe-icons-preview.png` |
| `research/voidLungs.png` (2.7.0) | Two violet lungs with a windpipe on a dark round backdrop, white star points inside: Self: Void Lungs. Drawn by `tools/gen_space_textures.py` (as every space infusion texture below), from code |
| `research/thermalHide.png` (2.7.0) | Rows of round scales shading from fire orange to ice blue: Self: Thermal Hide |
| `research/starSkin.png` (2.7.0) | An eight-point golden star over a lead-grey plate: Self: Star Skin |
| `gui/space_infusions.png` (2.7.0) | The three icons at 16x16 with one to three tier dots, for Thaumic Horizons' Vat menu |
| `blocks/planet/*.png` (2.9.0) | Mars', Phobos' and Deimos' 53 block textures: turf, soils, crust, frost, bark, rings, planks, leaves, saplings, plants, fungi, glass, bricks, glyph stones, fossils and thatch. Drawn by `tools/gen_planet_textures.py` from code, reusing `gen_moon_textures.py`'s helpers; tinted ones in light neutral tones. Preview: `docs/planet-textures-preview.png` |
| `entity/verdani.png`, `entity/kobold.png`, `entity/goblin.png` (2.9.0) | The three peoples' 64x64 skins, our own designs (the Verdani are not any franchise's aliens), drawn pixel by pixel from code by `tools/gen_people_skins.py`. Preview: `docs/people-skins-preview.png` |

Rule: a new texture goes into the script. A hand-drawn one must be logged here, with who drew it.
