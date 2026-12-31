---
navigation:
  title: "Sides, tags and circuits"
  parent: index.md
  icon: valiertweaks:arcane_machine
  position: 29
---

# Sides, tags and circuits

How things get into a machine and out of it, and how it knows which recipe you want.

## Which recipe: the programmed circuit

NEI shows a circuit with a number in some recipes. Our machines need no circuit item.

1. Open the machine. The square button with a **circuit** on it is beside the mode button.
2. **Click** it, or turn the wheel, for the next number. **Right-click** goes back. **Middle-click** sets none.
3. Or click it with a programmed circuit in your hand: it reads the number, and you keep the circuit.

The number stays until you change it.

## Which side: the Sides page

Press **Sides** in the menu. Each side has one button for items and one for fluids. **Front** is the side with the machine's face. The little picture is what stands there now.

| A side set to | Does |
| --- | --- |
| **In and out** | Pipes and hoppers may do both. Every side starts like this |
| **Only in** | Takes, never gives |
| **Only out** | Gives, never takes |
| **Pull in** | Fetches by itself from what stands there |
| **Push out** | Hands its products by itself to what stands there |
| **Closed** | Nothing goes through |

Click for the next, right-click for the one before.

### Chest on top, chest below

1. Put a chest on the machine and one under it.
2. **Sides**, items: **Top** to **Pull in**, **Bottom** to **Push out**.

It takes only what its recipes can use. Barrels and double chests work just the same, and tanks do for fluids.

### Machine to machine

1. Put two machines side by side.
2. Set the first one's side towards the second to **Push out**.

A Macerator hands its dust to an Ore Washer, and that to a Thermal Centrifuge: a whole line without a pipe.

**A multiblock's** sides are those of its [hatches](grand_hatches.md).

## From afar: the Tags page

1. Sneak and right-click a Valier Barrel with an empty hand. Type a **channel** name and press **Link**.
2. Press **Tags** in the machine's menu and write that name where it belongs: **Items from**, **Items to**, **Fluid from**, **Fluid to**, **Magic from**.

**Several barrels:** put commas between their names, such as `oxygen, hydrogen`.

- Each product goes to a barrel that already holds it.
- If none does, it goes to the first empty one in your list.
- Give each barrel a **filter** or lock it, and nothing can end up in the wrong one.

So a [Skywell](arcane_skywell.md) in W-O2 mode with `oxygen, hydrogen` in **Fluid to** fills two fluid barrels, wherever they stand.
