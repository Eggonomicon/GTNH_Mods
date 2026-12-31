# Arcane Dimensional Network beside AE2 and its add-ons

State of 2.25.0, 30 December 2026. **No, it is not at parity.** The core (storing, looking, crafting on demand, keeping in stock) is there. Several smaller things are not. AE2 and all its add-ons stay in the pack, and an Astral Bridge joins both networks, so whatever is missing here can still be done by AE2.

Compared with Applied Energistics 2 rv3-beta-1104, AE2 Fluid Crafting 1.6.0, Thaumic Energistics 1.8.0, Wireless Crafting Terminal 1.12.17, Better P2P 1.5.0 and Not Enough Energistics 1.8.0. Blocks and parts were compared by what they do, from their code and item lists.

## Here, tested

| In AE2 and add-ons | Here |
|---|---|
| Drives, cells (items) | Folio Vault, nine folios |
| Fluid cells, fluid drive (ae2fc) | the same folios |
| Essentia cells (Thaumic Energistics) | the same folios |
| Terminal, crafting terminal, fluid and essentia terminal | Scrying Glass with tabs |
| Storage bus on barrels | barrel channels, or a Barrel Controller at the Loom |
| Import and export bus | Valier pipes and hoppers at the Loom, with their filters |
| Patterns, pattern terminal, interface | Arcane Envoy; NEI's `+` writes its recipes, encoded patterns are read |
| Fluid patterns, dual interface (ae2fc) | the same Envoy |
| Molecular assembler | the Envoy makes table recipes itself |
| Crafting CPUs, co-processors | not needed |
| Crafting status | Jobs tab |
| Fluid and item level maintainer (ae2fc) | Stock tab |
| Recipe transfer (Not Enough Energistics) | NEI's `+` in the Glass and the Envoy |

## Here, done another way

| In AE2 and add-ons | Here |
|---|---|
| Cables, channels, controllers | none: blocks of one name belong together |
| Quantum ring, wireless connector | none: works across dimensions |
| P2P for interfaces | Astral Thread, 16 far machines for one Envoy |
| Energy cells, acceptors, vibration chamber | none: it uses no power |
| Security terminal, biometric cards | the team owns the network; no separate rights for each player |

## Missing

| In AE2 and add-ons | Weight |
|---|---|
| Wireless terminals (AE2, ae2fc universal), wireless crafting terminal with magnet and infinity cards | high |
| Essentia in recipes; infusion, arcane assembler, arcane crafting terminal (Thaumic Energistics) | high |
| Level emitter, redstone control of single devices | high |
| Partitioned cells, priorities between stores, void and sticky cards (a barrel's lock and void do part of it) | medium |
| Substitutes in patterns by ore dictionary for machine recipes | medium |
| Storage, conversion and throughput monitors | medium |
| Portable cell, IO port to empty a cell into the network | medium |
| Formation and annihilation planes | medium |
| P2P for redstone, light, EU, fluids and items without an Envoy; Better P2P's memory card | medium |
| Interface that keeps items stocked in itself for other mods' machines | medium |
| Fluid packets, ingredient buffer, walrus (ae2fc) | low: Envoys need none |
| Vis interface, golem gear box, knowledge inscriber, distillation encoder (Thaumic Energistics) | low |
| Spatial storage | low |
| Matter condenser, singularities | low |
| Network tool, visualiser, facades, paint, matter cannon, charger | low |
| Certus, fluix, presses, meteorites | stays AE2's own; other recipes of the pack need them |

## Through the Astral Bridge

- Items, fluids and essentia of either network are seen, taken and stored from the other. Each counts once. Exception: a barrel that both networks reach on their own counts twice in ME.
- ME orders from Envoys, and the Scrying Glass orders from ME patterns. Kept amounts use ME patterns too.
- Whatever reads the ME network's storage (a wireless terminal, a level emitter, a monitor, an infusion provider) therefore sees what lies here too. Tested are storage of all three kinds, storage buses, interfaces and crafting CPUs, not every single device.
