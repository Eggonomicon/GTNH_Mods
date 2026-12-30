---
item_ids:
  - valiertweaks:grand_machine_7:11
navigation:
  title: "Aether Orrery"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:11
  position: 149
---

# Aether Orrery

<FloatingImage src="/pictures/aether_orrery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:11" />
</GameScene>

## Choose a physical scan

Use the Scanner to record an element on a data orb. The Arcane Copier handles a single scan. The Orrery keeps a bank of sixteen selectable positions. The two machines share the same replication recipe and UU-Matter cost. Keep the Copier for carving.

## Fit the repository

Upgrade one Elemental Duplicator and one Data Orb Repository with a Runic Brass Core. In the same assembler add 24 each of Particle Containment Casings, Matter Fabricator Casings, Matter Generation Coils and Resonance Chambers III, plus 20 High Voltage Current Capacitors and 16 Modulators III. Allow 60 seconds at 491,520 EU per tick.

Project the nine by nine face six blocks deep. Use a UV or better [Voltage Core](voltage_cores.md). Keep exactly 60 Elemental Confinement Shells in the last square of each input tray.

## Address a scan

Read each tray from left to right, top to bottom. The first eight left positions respond to circuits 1 through 8. The first eight on the right respond to 9 through 16. Set circuit 9 and place one iron Elemental Scan orb in the top left square of the right tray. Check the iron recipe in NEI. Supply exactly its listed amount of UU-Matter from a Matter Fabricator. The selected orb stays in the tray.

Use an unused address for empty cells if a different recipe requires them. A cell is a container, never a scan. Reserve space for both items and fluids before supplying bulk matter. The machine can plan eight parallel operations per core tier.

## Resume a stopped order

Restore the original circuit, recorded orb, two stacks of shells and core grade. An empty address or unknown element cannot select another scan. Cyan memory points light during work. Violet arcs indicate extra progress purchased with magic.

## Structure

9 wide, 6 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 103 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 86 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 200 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 94 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBHBBBHBB
- Floor 2 · BFFBBBFFB / FGGGGGGGF / FGKKKKKGF / FGKKKKKGF / FGGGGGGGF / BFFBBBFFB
- Floors 3 through 7 · FGGGGGGGF / GFKGGGKFG / GGKKKKKGG / GGKKKKKGG / GFKGGGKFG / FGGGGGGGF
- Floor 8 · BFFBBBFFB / FGGGGGGGF / FGKKKKKGF / FGKKKKKGF / FGGGGGGGF / BFFBBBFFB
- Floor 9 · BBBBBBBBB / BFFBBBFFB / BKGFFFGKB / BKGFFFGKB / BFFBBBFFB / BBBBBBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:11" />
