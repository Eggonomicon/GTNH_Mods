---
title: Pipe use cases
order: 1
text: 
words: Provide face, Request face, Pull face, Push face, Pipe use cases
find: provide request push pull overflow void example setup level maintain sort
---
What to set on which end, for the jobs that come up most. Each works with item pipes and with fluid pipes. A [conduit](pipes.md) does both, and essentia, in one line.

The coloured plate where a pipe touches a block is a **face**. Right-click it for its menu, or sneak and right-click it with an empty hand for the next mode.

## Which mode?

| Mode | In words | Moves things by itself |
| --- | --- | --- |
| {{@Provide}} | You may take from here | No |
| {{@Request}} | Keep this much in here | Yes, it fetches |
| {{@Pull}} | Take everything out of here | Yes, it sends |
| {{@Push}} | Put things in here | No |
| {{@Push/Pull}} | Both, through one arm | Yes |
| {{@Off}} | Leave this block alone | No |

Every line needs one end that moves: a **Pull** or a **Request**. Two Provide faces, or a Provide and a Push, do nothing.

## What Provide is for

A new face is on Provide. It says "whoever needs something may take it from here", and then it waits. Only a **Request** face takes from it.

- **Use Provide and Request** when the machine should get what it needs and no more. The rest stays in the chest.
- **Use Pull and Push** when a block should be emptied, wherever the things go.
- **Keep some for yourself:** put the item on the Provide face's Allow list with an amount. Only what is over that amount may go.
- **Hide a thing:** put it on the Deny list. It is never given.
- **Overflow:** with this on, the block also takes what no Push or Request face has room for. A barrel wall becomes the buffer of the whole line.

A Provide face costs the server nothing. Put as many as you like.

## Feed a machine from storage

{{flow Barrel Controller | @Provide | pipe | @Request | Machine}}

1. Leave the store's face on Provide.
2. Set the machine's face to Request. Put its ingredients on the **Allow** list, each with the amount to keep in the machine.

The machine never fills up with one thing, because it only fetches what is missing.

## Empty a machine into storage

{{flow Machine | @Pull | pipe | @Push | Barrel Controller}}

Every product finds its own barrel. What no barrel holds stays in the machine, so give the byproducts barrels too.

## Level maintain with one machine

Always 256 circuits in the chest, and the machine rests when they are there.

{{flow Barrel Controller | @Provide | pipe | @Request | Machine | @Provide | pipe | @Request | Chest}}

1. Use two sides of the machine. The first is on Request, with the parts on its Allow list.
2. The second stays on Provide.
3. Set the chest's face to Request, with the circuit on its Allow list and **256** as amount.

The chest takes circuits until it has 256. The machine goes on until its own output is full (up to nine stacks in a single block of ours), and then it rests. Take some out of the chest and it is filled up again. All of it can be one line of pipe.

For many things at once let the network do it: [Level maintaining and crafting](tutorial-crafting.md).

## One arm in and out

{{flow Barrel Controller | @Pull | pipe | @Push/Pull | Machine}}

Split the lists of the Push/Pull face into **In** and **Out**. Ingredients on In, products on Out: the machine needs a single arm. The products go to any other Push face on the line.

## Sort into chests

{{flow Chest | @Pull | pipe | @Push | Chest for ores, priority 10}}

{{flow pipe | @Push | Chest for the rest, priority 0}}

Give each Push face an Allow list and a priority above 0. One last chest with no list and priority 0 gets the rest. Higher priorities always fill first.

## Share between machines

{{flow Chest | @Pull, Even split | pipe | @Push | Machine 1}}

{{flow pipe | @Push | Machine 2}}

**Spread** on the pulling face decides: *Round robin* takes turns, *Even split* shares every load (64 into three is 22, 21, 21), *In order* fills the first one first.

## Never more than you want

| You want | Do this |
| --- | --- |
| Leave 64 behind in a chest | On its Pull or Provide face: Allow list, amount 64 |
| Never put in more than 1,000 | On its Push face: Allow list, amount 1,000 |
| Throw away cobblestone over 1,000 | On its Pull face: **Void** list, amount 1,000. No other end is needed |
| Throw away what no longer fits | On its Push face: put it on the **Void** list. The chest fills first |

What Void takes is gone for good. Deny wins over it, so put what you love on Deny.

## A boiler on one arm

{{flow Charcoal barrel | @Pull | conduit | @Push | Arcane Boiler}}

{{flow Water barrel | @Pull | conduit | @Push | Arcane Boiler}}

One [conduit](pipes.md) carries the charcoal and the water, and can bring the steam away as well. Each kind has its own mode on the same face.

## Steam across the world

{{flow Arcane Boiler | @Pull, tag steam | wireless pipe}}

{{flow wireless pipe | @Push, tag steam | Machine}}

The same tag on both ends, and nothing in between. It works between dimensions while both ends are loaded. Only your own team can use your tags.

On ordinary pipes a tag makes a channel: two lines can share one pipe and never mix.

## Loot without a Pull face

{{flow Loot Spawner | @Provide | pipe | @Push | Barrel Controller}}

A [Loot Spawner](loot-spawner.md) is the exception. It pushes each batch into the pipe by itself.

## Essentia for an altar

{{flow Jars | @Provide | essentia tube | Runic Matrix}}

The matrix, the Thaumatorium and Thaumcraft's own tubes draw what they need from Provide faces. They need no Request face.

## Only when you say so

Each face has a redstone setting: always, only with a signal, or only without. With an **Astral Sentinel** beside the pipe it runs while the network has too few of something. See [Level maintaining and crafting](tutorial-crafting.md).

## Nothing moves?

- One end must be on Pull or Request.
- Request needs an entry on its Allow list, or it asks for nothing.
- Tags must be the same on both ends, or empty on both.
- Point at the arm: WAILA shows its mode, what it moved in the last minute, and what it holds back.
