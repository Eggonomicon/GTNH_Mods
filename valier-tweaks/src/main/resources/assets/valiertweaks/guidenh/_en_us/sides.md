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

1. Open the machine. The **circuit slot** is beside the mode button. With no circuit set it shows only the outline of one.
2. **Shift-click** it to see all 24 circuits, and click the one you want. Click the chosen one again for none. Shift-click picks and closes.
3. Or **click** it, or turn the wheel, for the next number. **Right-click** goes back. **Middle-click** or **shift-right-click** sets none.
4. Or click it with a programmed circuit in your hand, or drag one onto it from NEI: it reads the number, and you keep the circuit.

The number stays until you change it.

## Which side: the Sides page

**Look at the machine:** the tooltip at the top of the screen says which side you are looking at, "Front" or "Left side, front faces north".

**Turn it:** right-click a side with a wrench and that side is the front. Right-click the front to turn it a quarter round. **Turn** on the Sides page does the same. A finished multiblock stays as it is built: turn its controller before you build the rest.

**The small tabs** down the left of the menu are its six sides. Each shows what stands there, or a letter when nothing does.

1. Click a tab.
2. Press **Pull in** or **Push out**, for items or for fluids. Press it again to stop.
3. An arrow on the tab shows what moves: gold for items, blue for fluids, to the right for in, to the left for out.

It works as a GregTech conveyor or pump set to import or export does, and you need no cover. The third button is for pipes and hoppers: in and out, only in, only out, or closed.

**Barrels, fluid barrels, compressed chests and controllers** have the same tabs.

**All sides at once:** press **Sides** in the menu. Each side has one button for items and one for fluids. **Front** is the side with the machine's face. The little picture is what stands there now.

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
2. Click the **Top** tab and press **Pull in**, then the **Bottom** tab and **Push out**.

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

**How much comes through?** As much as the machine can use.

- Most machines start a whole batch straight from the barrel and hold back nothing. Their slots and tanks can look empty while they run.
- Steam, gas and plasma turbines fill their tank in one go, and look again when it is half empty.
- Products go out as soon as a batch ends.

If a tagged machine still stands idle, look at the barrel's name, its filter and whether it holds enough for one recipe.

## Power from afar: the power tag

The last box on the Tags page takes **one** name. It is the name of a Valier Grid network of your team, and needs no plug, no point and no cable.

| Box | On | Does |
| --- | --- | --- |
| **Power to** | Generators | Gives its power to that name |
| **Power from** | Machines that run on EU | Takes what it needs from that name |
| **Power tag** | Battery Buffer and Lapotronic Bank | Gives on **Supply**, is filled on the other settings |

1. Open the steam turbine, **Tags**, and write `power` in **Power to**.
2. Write `power` in **Power from** on every machine that should run on it.

Grid Cells, plugs and points with the same network name work along with them. A generator with a power tag sends nothing out of its sides. The Grid's loss counts here too, and a machine takes no more amps than by cable.
