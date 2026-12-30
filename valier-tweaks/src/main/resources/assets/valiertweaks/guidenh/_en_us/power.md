---
item_ids:
  - valiertweaks:arcane_machine_4:8
  - valiertweaks:arcane_machine_4:9
  - valiertweaks:arcane_machine_4:10
  - valiertweaks:arcane_machine_4:11
  - valiertweaks:arcane_machine_4:12
  - valiertweaks:arcane_machine_4:13
  - valiertweaks:arcane_machine_4:14
  - valiertweaks:arcane_machine_4:15
navigation:
  title: "Power and clean air"
  parent: index.md
  icon: valiertweaks:arcane_machine_4:8
  position: 25
---

# Power and clean air

Start with the **Arcane Steam Turbine**. Look it up in NEI, point its front at a correctly rated cable or battery buffer, pipe in ordinary steam and collect the distilled water. Each 160 mB of steam returns 1 mB of distilled water. Keep the outlet clear. If nothing takes the EU, the machine fills its reserve and waits. Small amounts of EU wait for a whole packet.

## Generators

A single block delivers up to **four amps** at its [core's](voltage_cores.md) voltage before boosts, where GregTech's give one. It wastes nothing: a fuel gives the full value NEI lists, at every tier.

| Machine | Fuel | EU |
| --- | --- | --- |
| Arcane Steam Turbine | steam | 80 EU from 160 mB |
| Arcane Combustion Generator | the diesel list | 100% |
| Arcane Gas Turbine | the gas list | 100% |
| Arcane Semifluid Generator | the semifluid list | 100% |

Pipe the fluid in at any side but the front. They only send what the cable in front can carry: use a 4x cable for four amps. The three that burn fuel make exhaust when pollution is on.

## Distribution

- **Arcane Transformer** uses the core as its high side. Step down takes up to four amps at the high voltage and gives sixteen at the low one. Step up does the reverse. At LV, the two voltages are 32 and 8. Use the front as the output on both settings. **Half down** and **Half up** carry two high amps for eight low, also with front output.

For a high-voltage input at the front, use **Front in** (four high amps for sixteen low) or **Half front in** (two high amps for eight low). All remaining faces share one low-voltage output budget. Step up and Half up already give a high-voltage output at the front.

Test with an HV core on Half down. Two 512 V packets become eight 128 V packets, 1,024 EU in each direction. Use a receiver rated for 128 V and enough cable capacity for all eight packets. An overclock can increase the packet count. You may change the setting at any time. What it holds goes out at the new voltage, so check first that the cables and machines on that side can take it.
- **Arcane Battery Buffer** holds 2048 packets internally plus up to nine rechargeable cells rated for its tier or lower. It moves up to 16 amps in and 16 out. Auto charges cells above 75% and draws from cells when the reserve drops below one output tick. Store disables front output. Supply disables grid input. Comparator strength shows the internal reserve.
- For both machines connect inputs to the other faces. Check cable amps as well as voltage before overclocking.

## Air

An **Arcane Pollution Detector** needs no EU. The gauge scans this chunk once per second. Use a comparator. The four ranges assign 1,000, 10,000, 100,000 or 1,000,000 pollution units per signal level, rounded up to a maximum of 15. Boosts shorten the scan interval to 10, 7 or 5 ticks.

An **Arcane Pollution Scrubber** needs one serviceable air filter in an input slot and EU or magic. Once a second it uses its filter once and removes up to 4,500 pollution at LV, 18,000 at MV, 40,500 at HV, 72,000 at EV and 112,500 at IV. That costs 2 EU for every 15, always less than one amp. It rests while the chunk holds less than half of that, so no filter is wasted. A boost uses up to two, three or four filter uses per pass. If pollution is disabled both machines report that state.

## Large turbines

Use the projector and put the controller at the bottom centre of the front. The [Tempest Steam Turbine](tempest_steam_turbine.md) is 5 wide, 4 high and 5 deep. The [Starfire Gas Turbine](starfire_gas_turbine.md) is 5 wide, 4 high and 7 deep. Each has two rear hatch positions and needs an HV or better core and a turbine rotor. Spare rotors wait in the other slots and take over when one breaks. Use ordinary steam and a distilled water outlet for Tempest. Use gas turbine fuel for Starfire. Take EU from the controller front. Each delivers up to 16 amps before boosts. A rotor gives twice the power it would in GregTech's large turbine at its best flow, and 10% more from every mB. A better rotor means more of both. It wears one point a second at work, more when boosted.

## Read the machine

Idle mechanisms stand still. While working, the mechanism moves and its lights turn on. A violet crown marks paid overclocking. Select 2x, 3x or 4x and feed [magical fuel](magic.md). The setting raises the rate limit. Available fuel, rotor, cables, filters and demand still matter. The rate falls back to 1x without enough charge.

| Charge per core tier | 2x | 3x | 4x |
| --- | --- | --- | --- |
| Compact | 0.5 | 1 | 2 |
| Large | 2 | 4 | 8 |

Generators and distribution pay for boosted ticks. The detector pays per accelerated scan and the scrubber per boosted wash. The scrubber can also use magical charge to cover its normal EU bill. A base wash does not light the crown.
