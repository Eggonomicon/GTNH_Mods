---
item_ids:
  - valiertweaks:grand_machine_8:15
navigation:
  title: "Starward Dock"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:15
  position: 169
---

# Starward Dock

<FloatingImage src="/pictures/starward_dock.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:15" />
</GameScene>

Builds the parts that are only made in space, pumps the fluids of other planets and sends drones to asteroids. It does the work of the Space Elevator's **Assembler**, **Pumping** and **Mining** modules, and needs no elevator.

## Why build it

- **At least twice as fast** as GregTech's best module for the same core.
- **Half the EU or less.** A part takes a fifth of what the first Assembler Module takes for it.
- **No computer and no plasma needed** for the drones. With plasma they bring more.
- **343 blocks of space**, and it stands anywhere: on the ground, in a cave or in your own dimension.

## What it does is what you put under Make

| Under Make | What it does | Core |
| --- | --- | --- |
| A part from the Space Assembler's NEI page | Builds it | **UHV**, **UIV** or **UXV**, as NEI's module tier 1, 2 or 3 |
| A filled cell of a fluid, or the fluid dragged from NEI | Pumps it, for EU alone | **UHV** |
| An ore, dragged from NEI | Sends drones to the best asteroid that has it | **UV** |

Put in up to six things. They **take turns**.

## Building in space

1. Put the part under **Make**.
2. Name the barrels with its ingredients in **Items from**, or bring them by pipe. Any circuit of the right tier will do.
3. Pipe in the fluids.

## Pumping

It needs nothing but EU. Each load is as large as on GregTech's page for the Pumping Module.

| Core | Loads a second | GregTech's best module |
| --- | --- | --- |
| UHV | 8 | 4 |
| UEV | 32 | 16 |
| UIV | 64 | 16 |
| UMV | 128 | 16 |
| UXV | 512 | 256 |

A load is 1,800,000 mB of lava, or 2,800,000 mB of helium-3. So name a **large fluid barrel** in **Fluids to**. A full outlet stops only that fluid.

## Drones

1. Put a **Mining Drone** in. It is not used up.
2. Bring **drill heads** and **rods** of the drone's metal. A flight uses two of each, half of what GregTech's uses.
3. Put the ore you want under **Make**.

NEI's Space Mining page shows which drones reach an asteroid. The dock looks at every asteroid that its drones reach and flies to the one that brings the most of your ore. **The other ores of that asteroid come too.**

A flight brings a quarter of the way between the smallest and the largest load that NEI shows. Plasma brings more, and is used in GregTech's amounts:

| Plasma | Load | Time |
| --- | --- | --- |
| None | 25% of the way | As shown, halved |
| Helium | 40% | The same |
| Bismuth | 55% | 10% less |
| Radon | 70% | 20% less |
| Technetium | 85% | 30% less |
| Plutonium 241 | The largest load | 40% less |

One load can be hundreds of stacks. **Name barrels in Items to**: they take all of it at once. Without them it leaves by the machine's nine slots, and the next drones wait for that.

## Power

It draws up to **4 A** of its core's voltage, **16 A** from UEV and **64 A** from UXV. Each **Energy Hatch** in an H place adds as much again.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed for no more EU. At x4 one part in ten is **made twice**, one load of fluid in ten **comes twice**, and drones bring **twice as much of every ore but the first**. Without fuel it goes on at x1.

## When it stops

- **Put the part, ore or fluid cell under Make**: it doesn't know what to do yet.
- **Lacks** and a part, a fluid, a drone or a drill head: bring that.
- **Core**: what is under Make needs a better one.
- **Full**: a load still waits to leave, or the outlet of that fluid is full.

Take everything out of **Make** and the parts, drones and drill heads come back.

## Structure

7 wide, 7 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 52 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBFFFBB / BBFKFBB / BBFFFBB / BBBBBBB / BHBBBHB
- Floor 2 · F.....F / ....... / ..GGG.. / ..GKG.. / ..GGG.. / ....... / F.....F
- Floor 3 · F.....F / ....... / ...G... / ..GKG.. / ...G... / ....... / F.....F
- Floor 4 · F.....F / ....... / ...G... / ..GKG.. / ...G... / ....... / F.....F
- Floor 5 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 6 · F.....F / ....... / ....... / ...G... / ....... / ....... / F.....F
- Floor 7 · FFFFFFF / F.....F / F.....F / F.....F / F.....F / F.....F / FFFFFFF

## Recipe

One Assembler, one Mining and one Pumping Module, all Mk-I, go into it.

<RecipesFor id="valiertweaks:grand_machine_8:15" />
