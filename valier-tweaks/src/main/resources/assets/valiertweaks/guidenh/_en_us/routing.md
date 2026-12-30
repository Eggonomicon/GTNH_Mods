---
item_ids:
  - valiertweaks:arcane_machine_6:1
  - valiertweaks:arcane_machine_6:2
navigation:
  title: "Item routing"
  parent: index.md
  icon: valiertweaks:arcane_machine_6:1
  position: 46
---

# Sorting and stocking

Two blocks that move items without EU and without a core. Magic moves up to four kinds a tick, and is only paid when they really move.

| Machine | What it does | Set it with |
| --- | --- | --- |
| Stock Regulator | Keeps up to nine kinds in stock in the machine behind it | One sample for each kind |
| Recipe Sieve | Passes what a GregTech machine's recipes use, or all the rest | One machine as a sample |

A sample is only a setting. The item stays on your cursor.

## Arcane Stock Regulator

Place it with its back to a Valier single block machine of your own team, in the same chunk.

- **Left-click** a sample with an item: that kind goes in there and nowhere else.
- **Scroll** over it: how many to keep in stock.
- **Shift-click**: which slot of the machine it goes to, 1 to 9 in reading order.
- **Right-click**: clear it.

It waits until it has all that is missing, then brings it in one go. Try it with a furnace and four potatoes: take two out and just two follow.

It never fills chests, GregTech machines, large machines or another team's machine.

## Arcane Recipe Sieve

Left-click the sample with a GregTech machine. What comes in passes to the output slots, for a pipe, a hopper or an output tag.

| Mode | Passes |
| --- | --- |
| Allow | What one of its recipes uses |
| Deny | Everything else |
| Allow+ NBT, Deny+ NBT | The same, for named, enchanted and other special items too |

Without a sample nothing passes. It knows that an item is used by some recipe, not whether the rest of that recipe is there.
