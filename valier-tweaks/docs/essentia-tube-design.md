# Valier Essentia Tube (2.8.0): design note

The user asked for "a Valier Essentia tube like our pipes thats instant travel with tags and filters, so it's
performant and moves essentia and connects to TC things. also wireless version". They also said "configurator needs to
work for it too".

## Shape

The tube is a third pipe kind, `PipeKind.ESSENTIA`. It uses the same block class (`BlockPipe`), tile (`TilePipe`),
network (`PipeNetworks`: flood fill, timer queue, budget, sleep and wake), faces (`FaceConfig`: modes, priority, spread,
redstone, tag, overflow), lists (`FilterList` and the list widgets), menu and Configurator as item and fluid pipes. Only
the mover is new: `EssentiaMover`, a copy of `FluidMover`'s rules with aspects in place of fluids.

- **Block:** `valiertweaks:essentia_pipe`, metadata = tier, named "Essentia Tube".
- **Tiers:** the pipe tiers: Basic, Advanced, Elite, Superior, Ultimate, Wireless and Creative.
  - Essentia per transfer: 8, 32, 64, 160, 320, 64 (Wireless) and 4,096 (Creative).
  - Interval: the pipes' (20, 10 and 5 ticks).
  - Config `pipes/pipeEssentia`.
- **Instant:** nothing travels. A Pull face takes up to its amount from its block and adds it straight to the
  destinations, all in one turn. No tube ticks. TC's suction never steps along our tubes.

## Which blocks a tube connects to

A face joins any block that holds essentia, including addons' blocks.

- **Jars**, including void and labelled jars (`TileJarFillable`), work from any side, like an item pipe on a chest.
  - A labelled jar only takes its label's aspect: `doesContainerAccept` is checked before every add.
  - A void jar takes everything; what overflows is destroyed, as TC does.
- **Other `IEssentiaTransport` blocks** that connect on that side work through TC's tube API, so TC's sides still apply:
  - the alembic, the centrifuge (input below, output above), the Thaumatorium, the reservoir and the crystallizer;
  - the advanced furnace's nozzle;
  - TC tubes, buffers, filters and valves at the edge;
  - addons' blocks.
- **Other `IAspectContainer` blocks** (addons, essentia mirrors) work through the container API.
- **The infusion matrix** is never drained; it pulls by itself (see below).

Essentia comes out with `takeEssentia` or `takeFromContainer` and goes in with `addEssentia` or `addToContainer`. What a
destination refuses goes back to the source. If even the source refuses it, the face holds it (saved) and hands it on
first next time, as fluid faces do.

## TC pulling from the tube

The essentia tile also acts as TC's `IEssentiaTransport` and `IAspectSource`, on essentia tubes only.

- **Thaumatorium, TC tubes and other suction blocks** take from a tube side whose face is Provide, Push or Request.
  Each request goes straight to the network's Provide faces with that tag, through their filters. Not through a face
  that pulls from that block (Pull, Push/Pull), which would hand essentia back and forth, and never for a jar: our
  faces fill jars, and two jars drawing from each other through the network would never stop.
- **The infusion matrix and other `IAspectSource` users** (TC's EssentiaHandler) see an essentia tube within range as a
  source of everything the network's Provide faces offer. The tube passes each draw on to those faces.
- What the tube reports to TC is worked out at most once a tick per tube, so TC's polling costs almost nothing.

## Lists

An entry names an aspect when it holds one: a phial, crystallized essence, wisp essence or a jar item
(`IEssentiaContainerItem`). This is the same rule as 2.5.1's barrel labels.

- Allow, Deny and Void work as for fluids. Deny wins. Void destroys over the entry's amount. Allow amounts keep a stock.
- "Existing" matches the aspects the block already holds.
- A Request face keeps each aspect its Allow list names stocked, to the entry's amount (64 when none is set), from
  Provide faces.

## Wireless

A Wireless or Creative tube links tagged faces across the team's networks, through the same `TeamScope` and the same
`WIRELESS` map, keyed by kind. It crosses dimensions if `pipeWirelessCrossDimension` allows. Essentia faces only link
with essentia faces.

## Configurator

It needs no new code: it copies and pastes faces of the same kind ("essentia"). That covers modes, priority, every list
(aspect entries are items), spread, redstone, the tag and overflow. The tests check it on wired and wireless tubes.

## Recipes (crafting table and GT assembler, as for pipes)

Each recipe has an assembler version that costs less, as for pipes.

| Tier | Recipe |
|---|---|
| Basic (8) | thaumium plates around a TC essentia tube, glass panes left and right |
| Advanced (8) | 8 Basic around an LV pump |
| Elite (8) | 8 Advanced around an MV pump |
| Superior (8) | 8 Elite around an HV pump |
| Ultimate (8) | 8 Superior around an EV pump |
| Wireless (1) | an Elite tube, an ender pearl, an MV emitter and an MV sensor |
| Creative | none |

## Art

The 7 tier textures are drawn by `tools/gen_thaum_textures.py`: our own pipe art, with a purple glass shell and a
glowing aspect core per tier. The rows go in `ASSETS-PROVENANCE.md`.

## Tests

`selftest essentia`, all on a real test world:

- **Moving essentia:**
  - jar to jar;
  - a labelled jar refuses others;
  - a void jar overflows;
  - alembic to jar;
  - centrifuge in and out on TC's sides;
  - a TC tube at the edge;
  - the Thaumatorium pulls from a tube;
  - the infusion matrix's EssentiaHandler draws from a tube.
- **Settings:** the Allow, Deny and Void lists by aspect; Request; priority; spread.
- **Wireless:** across dimensions.
- **Configurator:** copy and paste, wired and wireless (modes, priority, lists, tag).

`selftest essentiaperf`, like PipePerfTest: many tubes and jars on Pull and Push, run for a while. The cost per tick
must be well under 1 ms.
