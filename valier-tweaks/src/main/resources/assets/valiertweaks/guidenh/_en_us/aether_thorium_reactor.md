---
item_ids:
  - valiertweaks:grand_machine_6:1
navigation:
  title: "Aether Thorium Reactor"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:1
  position: 123
---

# Aether Thorium Reactor

<FloatingImage src="/pictures/aether_thorium_reactor.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:1" />
</GameScene>

This reactor heats IC2 coolant. Use the hot coolant in a separate heat exchanger and return the cold fluid. The reactor needs EU for the pumps. It does not send EU directly.

## Assemble the vessel

1. Surround a Thorium High Temperature Reactor with its support hardware. Place an IV fluid input hatch, the controller and an IV fluid output hatch across the top of the crafting grid. The middle row takes an IV input bus, IV energy hatch and maintenance hatch. Finish with an IV circuit, Runic Brass Core and IV output bus.
2. Place the projector at the front middle of the lowest course. Build the 11 by 11 pressure vessel twelve blocks high. Keep the central chamber empty. There are four service points in the bottom course and two on the cap.
3. Fit an IV [Voltage Core](voltage_cores.md). Put 500 radiation-proof casings in the tray. Load seven stacks of 64 in the first seven slots and 52 in slot eight.
4. Fill an ordinary unlinked HV Valier barrel with **675,000 TRISO pellets**. Pack the barrel and insert it in slot nine. Leave two item outputs open and supply a separate empty tank for hot coolant.

## Heat a full bed

Select **Heat**. Supply **730,000 mB helium**. This is a retained charge. Add a continuous IC2 coolant supply. At full stock it takes 9,600 mB of cold coolant a tick and returns the same amount hot, twice as much as the reactor it replaces. The first paid step seals the pellet barrel into the job. Leave slot nine free for its return.

| Setting | Ticks | EU per tick | Magic per tick with IV core | Coolant buffer for a peak tick |
| --- | --- | --- | --- | --- |
| Normal | 324,000 | 3,648 | 0 | 9,600 mB |
| Paid x4 | 81,000 | 3,648 | 40 | 38,400 mB |

The twelve-course shell shows orange heat under load. The violet bands mark paid acceleration. Circulate the same coolant through heat exchange. You do not need to store the full 3,110,400,000 mB of throughput at once.

A complete cycle returns the barrel with **671,625 pellets**, **52 burned balls** and **47 loose spent pellets**. Each ball accounts for 64 pellets. Compare these numbers before allowing another automatic cycle.

## Stop and move

Select **Drain** to pause and empty the cold coolant and helium. Empty the receiving tanks first. Preserve the sealed barrel and return it to the reactor to resume the same cycle. A sealed barrel cannot be placed as storage. A break during a paid cycle can seal remaining fluids with the job. Leave the new tanks clear when reinserting it so all contents fit. Restore the reservoir and coolant before resuming Heat.

## Low stock

The allowed load is 100,000 to 675,000 pellets. A smaller bed releases less heat and increases the pump cost. At 100,000 pellets budget 36,480 EU per tick. Fit two additional Valier energy hatches and provide up to six IV amps. Higher packet voltage is not a substitute. Restore the bed, clear the output tanks or check for an obstruction if a cycle holds.

## Structure

11 wide, 11 deep and 12 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 198 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 124 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 208 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 6 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · ..BHBCBHB.. / .BBBBBBBBB. / BBBBBBBBBBB / BBBBBBBBBBB / BBBBBBBBBBB / BBBBBBBBBBB / BBBBBBBBBBB / BBBBBBBBBBB / BBBBBBBBBBB / .BBBBBBBBB. / ..BHBBBHB..
- Floor 2 · ..BBBBBBB.. / .B.......B. / B.........B / B.........B / B.........B / B.........B / B.........B / B.........B / B.........B / .B.......B. / ..BBBBBBB..
- Floors 3 through 10 · ..FFGGGFF.. / .F.......F. / G.........G / G.........G / G.........G / G.........G / G.........G / G.........G / G.........G / .F.......F. / ..FFGGGFF..
- Floor 11 · ..BBBBBBB.. / .B.......B. / B.........B / B.........B / B.........B / B.........B / B.........B / B.........B / B.........B / .B.......B. / ..BBBBBBB..
- Floor 12 · ..BHBBBHB.. / .BFFFFFFFB. / BFGGGGGGGFB / BFGGGGGGGFB / BFGGGGGGGFB / BFGGGKGGGFB / BFGGGGGGGFB / BFGGGGGGGFB / BFGGGGGGGFB / .BFFFFFFFB. / ..BBBBBBB..

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:1" />
