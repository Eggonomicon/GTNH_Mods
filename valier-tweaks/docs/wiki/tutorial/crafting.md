---
title: Level maintaining and crafting
order: 8
text: Plates, circuits and fuels that are always there, made before you run out.
words: level maintaining, Level maintaining
find: level maintain maintainer autocrafting keep stock craft envoy pattern order sentinel emitter
---
You say how many should be there. When there are fewer, the network makes the missing ones, with every step before them. An amount that is there costs the server nothing.

## What you need

A running [Arcane Dimensional Network](arcane-network.md): a Loom, a vault or barrels, and a Scrying Glass. And one **Arcane Envoy**.

## Example: always 256 of a circuit

1. Set the Envoy against an [Arcane Assembler](arcane_assembler.md), or any other machine that makes it.
2. Open the Envoy. Find the circuit's recipe in NEI and press **+**.
3. Do the same for what goes into it: wires at the wiremill, plates at the bender. Each machine wants an Envoy at one of its sides, or an **Astral Thread** to one.
4. In the Scrying Glass open **Crafting** and click the circuit.
5. Type `256` and press **Keep**.

{{flow You take 40 | Stock sees 216 of 256 | Envoy sends the parts | Machine | 40 come back}}

The **Stock** tab lists everything you keep and says what is missing. Click a line for another amount.

## What to keep

| Keep | Why |
| --- | --- |
| Plates, rods, screws and wires of your usual metals | Every order starts at once |
| The circuits of your age | They take the longest |
| [Magical fuel](magic.md) | Overclocks never end |
| Fluids, such as [distilled water](r-distilled-water.md) or a coolant | In mB: 64k is 64 buckets |
| Torches, food, glass | You'll never craft them again |

Don't keep much of something made of what is rare. It uses ingredients up without asking. Up to 256 kinds fit in one network.

## Order once instead

Click the thing in **Crafting**, type how many and press Enter. The plan shows what is taken, what is made on the way, and in red what is missing. Press **Start**. The **Jobs** tab shows how far it is.

## Stop a machine that makes too much

Some machines have no recipe to order: a pump, a farm, a [Loot Spawner](loot-spawner.md). For those take an **Astral Sentinel**.

1. Set it beside the machine, or beside the pipe that empties it.
2. Click its square with the thing to watch.
3. Choose **Signal at so many or more** to hold a machine that redstone stops, or **Signal below so many** for one that redstone starts.
4. Far away? **Send a signal** under a name, and let a second Sentinel at the machine **Listen for** it.

## Keep a chest or a machine full

An **Astral Larder** against another mod's machine keeps up to a stack of each thing you show it, out of the network. A [Request face](pipe-examples.md#feed-a-machine-from-storage) does the same with a pipe.

## Without a network

One machine and one chest can do it with pipes alone: [Level maintain with one machine](pipe-examples.md#level-maintain-with-one-machine).

| | Good for |
| --- | --- |
| **Pipes** | One product, one machine, from the first Basic pipe on |
| **Network, Keep** | Many products and long recipes, from HV on |
| **Sentinel** | Machines without a recipe |
| **ME Level Maintainer** | Goes on working in your ME network, as before |

## When it stands still

- **Something is red in the plan:** nobody knows how to make it, or there is none. Teach it to an Envoy.
- **It waits for a machine:** open the Jobs tab. It names what hasn't come back.
- **It rests:** somebody stopped its job. Press **Keep** again.
- Moulds and lenses are shown in gold in the Envoy. Put them into the machine once.
