---
item_ids:
  - valiertweaks:grand_machine_7:15
navigation:
  title: "Astral Procession"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:15
  position: 153
---

# Astral Procession

<FloatingImage src="/pictures/astral_procession.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:15" />
</GameScene>

## A second job on the line

Use the ordinary Arcane Assembly Line for short orders. On the Procession, each station can accept another set of parts as the earlier job moves ahead. A long run earns back the time spent filling and emptying the line.

## Assemble the hardware

1. In a LuV assembler make one <ItemLink id="valiertweaks:containment:11"/> from 16 Assembler Machine Casings, 16 Assembly Line Casings, 32 Chemical Grade Glass, 30 Grate Machine Casings and 34 Solid Steel Machine Casings. Allow 30 seconds at 30,720 EU per tick.
2. In the same assembler combine the frame with one Advanced Assembly Line, 16 IV input buses, four IV fluid input hatches, an IV output bus, a maintenance hatch and a Runic Brass Core. Allow 60 seconds.
3. Project the machine five wide, four high and nine deep. Fit a LuV or higher [Voltage Core](voltage_cores.md). Put eight standard energy hatches matching the core together in the power socket.

## Make a second Advanced Assembly Line

Scan a regular Assembly Line to write the research stick. Put it in the reader. To use team research instead, fit the real wireless data connector and confirm permission. An empty reader cannot unlock a job.

Fill the first five input positions in order. Put one Assembly Line first. Put two LuV circuits, four IV circuits and eight EV circuits in the next three slots. Put one LuV Chest Buffer fifth. Supply 1,296 mB Indalloy 140 and 2,000 mB lubricant. Make room for one Advanced Assembly Line in the output.

Start with a single order at LuV and no magic. Expect one machine in 1,440 ticks. Then load all four orders together. Five stations can finish four machines in 2,304 ticks. At paid x4 the same run takes 576 ticks and 27,648 charge. Watch the stamping heads alternate above the cyan feed. A violet light over each station shows paid acceleration.

## If the heads stop

Confirm the research, circuit order, liquid amounts, output room and hatch stack. Check the raw power requirement of the entire line before buying speed with magic. Keep the reader and power fittings in place until delivery.

## Structure

5 wide, 9 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 64 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 33 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 34 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBBBB / BBBBB / BBBBB / BBBBB / BBBBB / BBBBB / BHBHB
- Floor 2 · FGKGF / GKBKG / FKBKF / GKBKG / FKBKF / GKBKG / FKBKF / GKBKG / FKBKF
- Floor 3 · FGGGF / G.G.G / F.G.F / G.G.G / F.G.F / G.G.G / F.G.F / G.G.G / F.G.F
- Floor 4 · FBKBF / .KGK. / BKBKB / .KGK. / BKBKB / .KGK. / BKBKB / .KGK. / BKBKB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:15" />
