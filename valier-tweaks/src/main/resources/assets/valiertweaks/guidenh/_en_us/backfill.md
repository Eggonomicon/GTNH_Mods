---
navigation:
  title: "Grout Spire"
  parent: index.md
  icon: valiertweaks:grand_machine_5:8
  position: 71
---

# [Grout Spire](grout_spire.md)

GregTech's Concrete Backfiller, rebuilt: **two and a half times as fast for a third of the EU**, and it needs no mining pipe. It fills old quarries, shafts and caves with concrete, so that nothing spawns down there.

## Filling a pit

1. Build GregTech's MV Concrete Backfiller. It goes into the controller.
2. Build the spire over the hole. The middle of its foot, one block behind the controller, belongs over the deepest spot.
3. Fit an **MV core** or better.
4. Pipe in **molten concrete**, 144 mB a block, or name a tank in **Fluid from**.
5. It starts by itself on the floor of the hole and works its way up, layer by layer.

| Core | Reach each way | Ticks a block | At x4 |
| --- | --- | --- | --- |
| MV | 16 | 24 | 6 |
| HV | 32 | 12 | 3 |
| EV | 64 | 6 | 1.5 |
| IV and up | 64 | 3 and less | |

Set the **circuit** for a smaller reach: 3 means a square of 7 by 7.

| Setting | What it fills |
| --- | --- |
| Pit | Air and liquids, from the floor of the hole below it |
| Dry pit | Air only. Water and lava stay |
| Caves | Everything open under it, from bedrock up |

## Take care

It fills **every** opening in reach: your cellar, a tunnel, the space round a machine. Set the circuit first, then give it concrete. It never touches blocks, other teams' land or land that isn't loaded, and leaves the spot where a player stands.

## When it stops

- No concrete. It takes nothing else.
- The core is below MV.
- Everything in reach is filled. Turn the circuit or the setting to have it look again.
