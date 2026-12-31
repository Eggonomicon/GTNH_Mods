---
item_ids:
  - valiertweaks:grand_machine_9:6
navigation:
  title: "Ascendant Pillar"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:6
  position: 176
---

# Ascendant Pillar

<FloatingImage src="/pictures/ascendant_pillar.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:6" />
</GameScene>

A pillar of light that carries you to other worlds. It stands in for the **Space Elevator** when you want to travel.

## Why build it

- **Step in and go.** You rise in the light, and the map of worlds opens. No rocket, no fuel, no launch pad.
- **294 blocks of space.** The elevator's base alone is many times that.
- **No running power.** It takes EU only for a trip.
- **Faster and cheaper on magic.**

The Space Elevator's mining, pumping and assembling have their own machine: the [Starward Dock](starward_dock.md).

## Use it

1. Fit a **UV core** or better and give it EU of that voltage.
2. Walk onto the runes in the middle. The light lifts you for three seconds.
3. Pick a world on the map. Close the map, and it lets you down softly.
4. **Sneak** in the light to stay, or to come down at once.

| Core | Where it takes you | EU for a trip | On x4 |
| --- | --- | --- | --- |
| UV, UHV | Where the elevator's first motors take you | 21 million (UV) | 5.2 million |
| UEV and up | Every world | 336 million (UEV) | 84 million |

You need a way back. Take what you need for one, or build a Pillar there too.

## On magic

Set **x2**, **x3** or **x4**. It lifts you that much faster and takes that much less EU.

## When it stops

- **UV core or higher**: fit a better core.
- **Needs … EU for a trip**: give it power and wait a moment.
- The light is out: it has no EU, or redstone holds it.

## Structure

7 wide, 7 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 25 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBFFFBB / BFKKKFB / BFKKKFB / BFKKKFB / BBFFFBB / BBHBHBB
- Floor 2 · F.....F / ....... / ....... / ....... / ....... / ....... / F.....F
- Floor 3 · F.....F / ....... / ....... / ....... / ....... / ....... / F.....F
- Floor 4 · F.....F / ....... / ....... / ....... / ....... / ....... / F.....F
- Floor 5 · FF...FF / F.....F / ....... / ....... / ....... / F.....F / FF...FF
- Floor 6 · GF...FG / F.....F / ....... / ....... / ....... / F.....F / GF...FG

## Recipe

GregTech's Space Elevator goes into it.

<RecipesFor id="valiertweaks:grand_machine_9:6" />
