---
item_ids:
  - valiertweaks:arcane_machine_5:15
navigation:
  title: "Current Seal"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_5:15
  position: 80
---

# Arcane Current Seal

<ItemImage id="valiertweaks:arcane_machine_5:15"/> <ItemLink id="valiertweaks:arcane_machine_5:15"/>

Lets power through one way, out of its front. The circuit sets the amps, 1 to 16.

Power lets itself be drained backwards through a battery. The Seal lets it through one way only, and no more amps than you allow.

## Its button

| Setting | What it does |
| --- | --- |
| **ULV** | For 8 V lines. It needs no core for that. |
| **Core** | For a line of just its core's voltage. |

The circuit is the amps it lets through, **1** to **16**. At **0** it is shut.

## Your first run

Turn its front to the machines. Bring power of its own voltage in on any other side and set the circuit to the amps you want, 1 to 16. The ULV mode is for 8 V lines.

Set circuit 1 and see one packet a tick go through. Set 4 and see four. Then try to feed it at its front: nothing goes in.

## When it stops

With no circuit set it is shut. It passes a voltage on and never changes it, so the line must have just its core's voltage. A long cable that loses some of it is refused.

## Goes with

- [Arcane Prism Buck](arcane_prism_buck.md)
- [Arcane Battery Buffer](arcane_battery_buffer.md)
- [Taming the power line](grid.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_5:15" />
