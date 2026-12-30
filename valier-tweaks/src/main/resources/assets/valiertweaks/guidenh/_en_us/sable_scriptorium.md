---
item_ids:
  - valiertweaks:grand_machine_8:3
navigation:
  title: "Sable Scriptorium"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:3
  position: 157
---

# Sable Scriptorium

<FloatingImage src="/pictures/sable_scriptorium.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:3" />
</GameScene>

Finishes research notes with the vis of aura nodes, like GregTech's Research Completer, but with the nodes in jars.

## Why build it

- Nodes stay out of the machine room: jar the spare ones where you find them.
- It takes a tenth less vis, and is two and a half times as fast on an MV core. Every better core is faster still.
- Up to four notes and five jars wait inside, and jars add up.

## Running it

1. Fit an **MV** [Voltage Core](voltage_cores.md) or better.
2. Put unfinished research notes in the **first four** places.
3. Put jarred nodes in the **last five**. To jar a node, build glass around it with wooden slabs on top and use a wand.
4. Take the finished note out and right-click it to learn it. A used up jar comes out empty.

A note costs nine tenths of all the aspects its research asks for, of any kind. The first jar goes first.

**The nodes are used up for good.** Never put in one you want to keep.

**Items from** fills both sides from barrels or chests you tag. Hoppers, pipes and ME interfaces work too.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu. It never takes more EU for that. Without fuel it goes on at x1.

Boosted notes also need less vis: at x2 a third less, at x3 half, at x4 two thirds. What a note didn't need is kept and pays for the next one. The menu shows how much is saved.

## When it stops

- **Missing something**: the jars hold too little vis for that note. Add one. A cheaper note goes first meanwhile.
- **Full**: take the finished notes and the empty jars out.
- Break it at work and the note drops, unfinished as it was. The vis is lost.

## Structure

3 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 18 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / BBB / BBB / BBB / HBH
- Floor 2 · BBB / GKG / GKG / FKF / BBB
- Floor 3 · ... / ... / F.F / GKG / FGF
- Floor 4 · ... / ... / ... / FKF / .G.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_8:3" />
