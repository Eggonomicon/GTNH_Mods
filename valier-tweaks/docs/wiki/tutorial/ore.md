---
title: A steam workshop for ore
order: 2
text: Three machines that turn one ore into clean dust and byproducts.
---
Eight steam machines share one shape, so once you have built one you can build them all. Only the controller is different. These three make an ore line.

## Build the first one

1. Start with the [Arcane Macerator](arcane_macerator.md): it gives you every byproduct in the Steam Age already.
2. The smallest is 3 long and does 8 recipes at once. The longest is 7 long and does 24.
3. Give it steam: a pipe from the boiler, or the name of your steam barrel in **Steam from**.

## Add the other two

The [Alchemical Washer](alchemical_washer.md) also needs water. The [Arcane Separator](arcane_separator.md) only wants steam.

{{chain ore}}

## Join them without pipes

Each machine has a **Tags** page with **Items from** and **Items to**. Give a barrel a channel name and write that name in the box.

1. Raw ore barrel `ore` · Macerator: Items from `ore`, Items to `crushed, stonedust`
2. Washer: Items from `crushed`, Items to `washed`
3. Macerator again: add `washed` to Items from and `dust` to Items to
4. Separator: Items from `dust`, Items to `clean`

Every byproduct wants a barrel too. A machine waits when one of its outputs has nowhere to go, and nearly always that is stone dust.

## Get more out of it

On [magical fuel](magic.md) the second, third and later outputs become up to three times as likely. See [How to overclock](howto-overclock.md).

Read more: [From Rock to Riches](lesson:machines.orechain) and [The More the Merrier](lesson:machines.byproducts).

From EV on one machine does the whole line: [a sample ore hall with a floor plan](howto-ore-line.md).
