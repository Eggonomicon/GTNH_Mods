---
item_ids:
  - valiertweaks:arcane_machine_5:14
  - valiertweaks:arcane_machine_5:15
  - valiertweaks:arcane_machine_6:0
navigation:
  title: "Taming the power line"
  parent: index.md
  icon: valiertweaks:arcane_machine_5:14
  position: 45
---

# Taming the power line

Three blocks for a base that has outgrown its first cables. None of them loses any EU.

| Machine | In | Out |
| --- | --- | --- |
| Prism Buck | 2 amps of its core's voltage, at the back | Any lower voltage on its four sides, 1 to 64 amps together |
| Current Seal | 1 to 16 amps, on every side but the front | The same at its front, never back |
| Tide Transformer | 16 amps at its front | 64 amps of a quarter of the voltage on the other sides, or back |

## Arcane Prism Buck

Needs an IV core or better. The circuit is the voltage: 1 ULV, 2 LV, 3 MV and so on. The mode is the amps, for all four sides together. Circuit 0 is off.

## Arcane Current Seal

The circuit is the amps, 0 shuts it. The line must have just the voltage of its core, or 8 V in the ULV mode. A long cable that loses part of it is refused.

## Arcane Tide Transformer

Its core is the higher voltage, always at its front. Step down and Step up turn it around, the half modes stop at 8 and 32 amps.

## Changing the voltage

What the Buck and the Tide Transformer hold only leaves at the voltage it came in for. Let them run empty before you change the circuit, the mode or the core. The status line tells you when that is needed.

## On magic

When the line gives fewer amps than you allow, magic fills in the rest, up to twice, three or four times what came in and never above your limit. It never takes more EU.
