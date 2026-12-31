---
item_ids:
- valiertweaks:steam_machine:8
navigation:
  title: "Arcane Water Pump"
  parent: index.md
  icon: valiertweaks:steam_machine:8
  position: 18
---

# Arcane Water Pump

<FloatingImage src="/pictures/arcane_water_pump.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
<ImportStructureLib controller="valiertweaks:steam_machine:8" tier="3" />
</GameScene>

## Dig the spring first

Under the two rear rows of the floor, place four still water sources in a square. Use the centre column and either side. Keep the floor casings above the water. The pump leaves the spring intact.

## Prime the boiler

Supply the first water by hand or pipe. Fuel the boiler, then send steam to the pump. Connect a fluid pipe to pull water back to the boiler. For wireless output, set **Fluid to** to the tag of a water barrel. Keep the steam and water channels separate. A second branch can supply an ore washer.

## Check the gauges

Three blocks long, it trades 80 mB of steam for 5 buckets of ordinary water twice a second. Five blocks long gives 10 buckets per pulse and seven gives 15. On magic at x4 that is up to 60 buckets a pulse, for no more steam. Its tank holds 32,768 buckets. Keep room for a whole pulse. Missing water, a blocked outlet or a redstone stop costs no steam. The pump cannot drill fluid fields.

The brass pistons lift in turn. A rising band marks the water stroke. Magical charge drives it at two to four times the rate, with violet sparks around the lift column. When the charge runs out, it goes on at x1.
