---
item_ids:
  - valiertweaks:grand_machine_7:13
navigation:
  title: "Aether Cracking Cathedral"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:13
  position: 151
---

# Aether Cracking Cathedral

<FloatingImage src="/pictures/aether_cracking_cathedral.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:13" />
</GameScene>

## Upgrade the cracking line

Use the original Mega Oil Cracker and its assembly-line research. In a LuV assembler combine it with three LuV energy hatches, a maintenance hatch, one LuV input bus, two LuV fluid input hatches, one LuV fluid output hatch and a Runic Brass Core. Allow 60 seconds at 30,720 EU per tick.

Build the projection thirteen wide and nine deep, eight high. Install the eight service points and leave the openings clear. Start with a LuV [Voltage Core](voltage_cores.md).

## Fill the first tray

- In positions 1 through 3 put reinforced Naquadah distillation casings in stacks of 64, 64 and 23.
- In 4 and 5 put 64 and 20 clean stainless steel casings.
- In 6 through 8 put a single matching glass grade in stacks of 64, 64 and 34. Its rating must cover the core. Leave 9 clear.

## Fill the second tray

Install 64 and 16 matching heating coils, 14 Naquadah sheet-metal blocks and nine steel pipe casings in the first four squares. For cores above LuV put three ordinary matching energy hatches in squares 5 to 7. Keep all parts installed.

## Run the two columns

At LuV, use six amps, Cupronickel coils and circuit 1. Disconnect magic and leave the receiver empty. For the default 256 lanes, supply 256,000 mB each of Naphtha and Steam. The catalyst enters its own bank. Collect 307,200 mB of lightly steam-cracked naphtha in ten ticks for 497,664 EU.

Finish and drain the lines. Keep the circuit, then try 256,000 mB Naphtha and 409,600 mB Hydrogen. Expect 256,000 mB of the lightly hydro-cracked product. Check NEI and the configured lane limit before connecting a different feed.

When the twin drums glow amber, the cyan returns and moving central rings show active flow. The violet crowns appear with paid acceleration. If a line stops, check for mixed catalyst, a blocked receiver, insufficient glass grade or a mismatched coil stack.

## Structure

13 wide, 9 deep and 8 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 165 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 84 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 162 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 89 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 8 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · FBBHBBCBBHBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBBBBBBBBBBF / FBBHBBHBBHBBF
- Floor 2 · .F.........F. / FBGGGGGGGGGBF / .G.........G. / .GK.K.K.K.KG. / .BK.K.K.K.KB. / .GK.K.K.K.KG. / .G.........G. / FBGGGGGGGGGBF / .F.........F.
- Floor 3 · .F.........F. / FBGGGGGGGGGBF / .GK.K.K.K.KG. / .B.........B. / .BK.K.K.K.KB. / .B.........B. / .GK.K.K.K.KG. / FBGGGGGGGGGBF / .F.........F.
- Floor 4 · .F.........F. / FBGGGGGGGGGBF / .BK.K.K.K.KB. / .BK.K.K.K.KB. / .HKKKKKKKKKH. / .BK.K.K.K.KB. / .BK.K.K.K.KB. / FBGGGGGGGGGBF / .F.........F.
- Floor 5 · .F.........F. / FBGGGGGGGGGBF / .GK.K.K.K.KG. / .B.........B. / .BK.K.K.K.KB. / .B.........B. / .GK.K.K.K.KG. / FBGGGGGGGGGBF / .F.........F.
- Floor 6 · .F.........F. / FBGGGGGGGGGBF / .G.........G. / .GK.K.K.K.KG. / .BK.K.K.K.KB. / .GK.K.K.K.KG. / .G.........G. / FBGGGGGGGGGBF / .F.........F.
- Floor 7 · .F.........F. / FBGGGGGGGGGBF / .BGGGGGGGGGB. / .BGGGBBBGGGB. / .BBBBBHBBBBB. / .BGGGBBBGGGB. / .BGGGGGGGGGB. / FBGGGGGGGGGBF / .F.........F.
- Floor 8 · .F.........F. / .F.........F. / .F.........F. / .F.........F. / .F.........F. / .F.........F. / .F.........F. / .F.........F. / .F.........F.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:13" />
