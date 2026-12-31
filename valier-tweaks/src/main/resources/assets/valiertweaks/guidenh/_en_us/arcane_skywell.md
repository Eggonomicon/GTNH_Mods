---
item_ids:
  - valiertweaks:arcane_machine_4:3
navigation:
  title: "Arcane Skywell"
  parent: index.md
  icon: valiertweaks:arcane_machine_4:3
  position: 20
---

# Arcane Skywell

Fit a Distillery, two Compressors and an Electrolyzer into one block. Feed water from the pump or pipe in air. Use the mode button before feeding it. Each job keeps its original outputs even if you change mode while it runs.

| Mode | Input in mB | First output in mB | Second output in mB | Core |
| --- | --- | --- | --- | --- |
| Still | 100 water | 100 distilled water | — | LV |
| W-O2 | 1,000 water | 1,000 oxygen | 2,000 hydrogen | LV |
| A-O2 | 10,000 air | 1,000 oxygen | 3,900 nitrogen | LV |
| W-LQ | 1,000 water | 1,000 liquid oxygen | 2,000 hydrogen | HV |
| A-LQ | 10,000 air | 1,000 liquid oxygen | 3,900 nitrogen | HV |

**Where air comes from:** an [Enchanted Gas Collector](enchanted_gas_collector.md) makes it from power alone. Send it by pipe, or put the same barrel in the collector's **Fluid to** and this machine's **Fluid from**. For a little of it, an Arcane Compressor fills Empty Cells with air and an Arcane Canner empties each into 2,000 mB. The two water modes need no air.

**Two products, two barrels:** write both names in **Fluid to** with a comma between, such as `oxygen, nitrogen`.

The water modes distil internally. The liquid modes include compression and cooling. Use fluid pipes and filtered tanks. Empty the two output buffers before changing products. A full hydrogen or nitrogen outlet stops the next batch. Nothing is vented. The oxygen is a fluid for further processing.

Like the other Arcane single blocks, a batch uses 80% of normal time and 80% of EU per tick before overclocking. Feed magical fuel into the magic slots or supply essentia. With charge, choose ×2, ×3 or ×4. With no charge, a boosted machine goes on at its ordinary speed. If power also fails the job waits. Magic can pay for power but the HV core is still required for liquefaction.
