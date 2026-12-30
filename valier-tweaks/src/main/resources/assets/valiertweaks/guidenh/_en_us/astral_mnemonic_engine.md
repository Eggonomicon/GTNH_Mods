---
item_ids:
  - valiertweaks:grand_machine_8:4
navigation:
  title: "Astral Mnemonic Engine"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:4
  position: 158
---

# Astral Mnemonic Engine

<FloatingImage src="/pictures/astral_mnemonic_engine.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:4" />
</GameScene>

Makes computation for research, like GregTech's Quantum Computer, and sends it to your team by itself.

## Why build it

- Every circuit gives **twice** what it gives in a computer rack, for a tenth less EU for the same computation.
- No heat, no vents, no uncertainty hatch, no optical cables. Circuits never burn up.
- One small shell holds what a full sixteen block long computer holds.

## Running it

1. Fit a **ZPM** [Voltage Core](voltage_cores.md) or better.
2. Put in stacks of the circuits that GregTech's computer racks take. NEI lists them, with their computation, under the Quantum Computer. They stay in and don't wear.
3. That is all. The computation goes to your team's wireless network every tick. An [Astral Research Station](astral_research_station.md) uses it anywhere, and so does any machine with GregTech's wireless computation hatch.

| Core | Circuits it runs | EU a tick |
| --- | --- | --- |
| ZPM | 35 (48 with a second energy hatch) | 2.1 million |
| UV | 96 | 5.7 million |
| UHV | 144 | 8.5 million |
| each better one | 48 more | 58,982 for each circuit |

A circuit gives four times its number in NEI: a Crystalmainframe 480 a tick, a Bioware Mainframe 1,040. With more in it than it runs, the best ones work.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu. It never takes more EU for that. Without fuel it goes on at x1.

At x4 the same circuits give four times the computation.

## When it stops

- **No power**: every circuit takes its EU all the time. Take some out, or give it more.
- It works whether or not anybody does research. Computation that nobody uses is gone the next tick, so switch it off with redstone in between.

## Structure

3 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 11 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / .KB / .KB / .KB / HBH
- Floors 2 through 3 · FGF / ... / .K. / ... / FGF
- Floor 4 · FBF / .KB / .KB / .KB / FBF

## Recipe

<RecipesFor id="valiertweaks:grand_machine_8:4" />
