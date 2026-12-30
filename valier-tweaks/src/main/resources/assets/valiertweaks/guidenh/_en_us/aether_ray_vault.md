---
item_ids:
  - valiertweaks:grand_machine_6:15
navigation:
  title: "Aether Ray Vault"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:15
  position: 137
---

# Aether Ray Vault

<FloatingImage src="/pictures/aether_ray_vault.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:15" />
</GameScene>

## Why build it

Run several compatible microwave recipes through one heating well. The smaller Ray Oven is convenient for one ingredient. The vault gives you separate trays and an optional way to load an item from the open top.

## Assemble the well

Place a high voltage energy hatch, the Microwave Grinder and an HV output bus across the top row. Put a maintenance hatch between two HV circuits. Finish with a Runic Brass Core between two brass plates.

Follow the floor and wall diagram. Leave all 27 centre positions above the floor as air. The three upper floors form an open well. Install an HV or better [Voltage Core](voltage_cores.md). Put 64 Clean Stainless Steel Machine Casings in slot 8 and another five in slot 9. Leave them installed. Slots 1 through 7 are the working tray.

## Try a mixed batch

Look up ordinary single-input microwave recipes in NEI. Start with eight raw potatoes and four raw beef in two different slots if both recipes are enabled. Otherwise use two supported plain ingredients with known results. Clear the output tray and turn off automatic refills.

At x1 watch for a 3,200 EU debit and amber emitters. Check each result against its recipe before refilling. A one-to-one potato and beef run should give eight baked potatoes and four steaks. The base interval is eight ticks. A paid x4 pulse at HV takes 800 EU and 48 magic, with two ticks between pulses. Violet rings indicate actual paid acceleration.

## Test top loading

Keep the trays empty. Stand at your own running vault and throw one ordinary recipe ingredient into the open well. Use your own land or unclaimed ground. Keep the drop and the controller in the same chunk. Stay online within 64 blocks. Give it two seconds to settle. The observation expires after ten seconds. Only an observed, verified owner toss is eligible. Use the trays if the drop stays put. If shared land stops a toss, retrieve it before retrying the trays. Never depend on ambient drops, another player's items or a bundle merging on the floor.

If nothing moves, check that the three centre floors are clear, that both service stacks are still in place and that every result has an output slot. Check the EU and magic meters separately.

## Structure

5 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 34 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBBBB / BBBBB / BHBHB
- Floors 2 through 4 · BFFFB / F...F / F...F / F...F / BFFFB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:15" />
