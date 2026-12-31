---
item_ids:
  - valiertweaks:arcane_machine:1
navigation:
  title: "Extruder"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:1
  position: 2
---

# Arcane Extruder

<ItemImage id="valiertweaks:arcane_machine:1"/> <ItemLink id="valiertweaks:arcane_machine:1"/>

Presses metal through a shape into rods, bolts, rings, wire and pipes. The shape stays.

The **Arcane Extruder** needs an **extruder shape**, which it doesn't use up. Many of its recipes want more than LV, so this is a good first home for a Voltage Core.

## What to make in it

| Put in | Stays in it | You get | Core | One every |
| --- | --- | --- | --- | --- |
| Tin Ingot | Extruder Shape (Rod) | 2 Tin Rod | MV | 3.1 s |
| Tin Ingot | Extruder Shape (Bolt) | 8 Tin Bolt | MV | 4.7 s |
| Tin Ingot | Extruder Shape (Ring) | 4 Tin Ring | MV | 3.1 s |
| Tin Ingot | Extruder Shape (Wire) | 2 1x Tin Wire | MV | 3.1 s |
| Glass Dust | Extruder Shape (Plate) | Glass Pane | LV | 0.4 s |
| Polyethylene Bar | Extruder Shape (Rod) | 2 Polyethylene Rod | LV | 0.2 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Put the **extruder shape** in any slot by hand. It stays there.
2. Feed ingots. The shape decides what comes out.
3. **Needs a Voltage Core**? Most metals want MV. Right-click the machine with the core.
4. Want another product? Take the shape out first, or it goes on with the old one.

## Rod by extruder or by lathe?

The extruder makes **two** rods from an ingot, the [lathe](arcane_lathe.md) one and some dust. The lathe does it at LV and needs no shape.

## Your first run

1. Fit an **MV** [Voltage Core](voltage_cores.md): this one needs it.
2. Put in 1 **Extruder Shape (Rod)**. It stays there and is never used up.
3. Put in 1 **Tin Ingot**.

After 9.4 s you have 2 Tin Rod. It does 3 at once in that time.

## When it stops

- **Voltage too high**: most metals ask for MV. Fit a [Voltage Core](voltage_cores.md).
- **Nothing to do**: no extruder shape in it, or two of them.

## Goes with

- [Arcane Material Press](arcane_material_press.md)
- [Arcane Lathe](arcane_lathe.md)
- [Arcane Forming Press](arcane_press.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:1" />
