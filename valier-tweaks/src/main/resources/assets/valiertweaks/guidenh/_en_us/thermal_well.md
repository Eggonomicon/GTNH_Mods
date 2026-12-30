---
navigation:
  title: "Mantle Well"
  parent: index.md
  icon: valiertweaks:grand_machine_5:9
  position: 74
---

# [Mantle Well](mantle_well.md)

GregTech's Deep Earth Heating Pump, rebuilt: **twice the steam for a third of the EU**. It digs nothing, and it never explodes when the water runs out.

1. Build GregTech's Deep Earth Heating Pump. It goes into the controller.
2. Build the well anywhere with **bedrock** below it.
3. Fit an **HV core** or better.
4. Put in **mining pipes**, one for each block of its height: 64 for a well at y 64. They stay in it, and you get them back.
5. Pipe in **distilled water** and lead the steam away. Superheated steam comes fast: use wide pipes or a tank.

| Setting | In, each tick | Out, each tick | EU |
| --- | --- | --- | --- |
| Steam | 320 mB distilled water | 51,200 mB superheated steam | 307 |
| Coolant | 384 mB IC2 coolant | 384 mB hot coolant | 307 |
| Steam at x4, on magic | 1,280 mB | 204,800 mB | 307 |

A turbine for superheated steam gives the distilled water back, so lead that round to the well again.

## When it stops

- **Too few mining pipes.** Its screen counts them. A well built higher needs more.
- **No bedrock below.** Asteroids and other empty places have no heat.
- **No distilled water.** Plain water won't do. It waits, and goes on when some comes.
- **The steam has nowhere to go.**
