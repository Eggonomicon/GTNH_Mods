---
navigation:
  title: "Large turbines in a row"
  parent: index.md
  icon: valiertweaks:grand_machine_4:8
  position: 54
---

# Large turbines in a row

Hot steam can drive one turbine after another. Each takes its share of the EU and passes on **the same amount** of cooler steam:

| Turbine | Takes | Gives back | Lowest core |
| --- | --- | --- | --- |
| [Sunspire Turbine](sunspire_turbine.md) | Supercritical steam | Superheated steam | IV |
| [Gale Turbine](gale_turbine.md) | Superheated steam | Steam | IV |
| [Tempest](tempest_steam_turbine.md) | Steam | Distilled water | HV |
| [Astral Turbine](astral_turbine.md) | Plasma | The cooled fluid | UV |

On the same rotor they make twice the EU a tick of GregTech's large turbines, and a tenth more from each mB.

## Building one

They are 3 wide, 3 high and 6 long. The cable goes to the front of the controller, at the bottom. The **eight blocks around that cable stay empty**: the rotor needs the room.

1. Fit the core and put in a turbine rotor. Spare ones wait beside it.
2. Pipe the hot side in and the cool side out. If the cool side is full, the turbine stops.
3. It speeds up slowly, about half a minute to full power.

## Tight and Loose

The rotor can sit in two ways; the button in its menu changes it. **Tight** gets more EU from each mB. **Loose** takes more steam at once and gets less from each mB. Which makes more power depends on the rotor, so try both.

## Cable

Up to 16 A at the voltage of the core, and up to 64 A at x4. The magic pays for the difference: the fuel stays the same.
