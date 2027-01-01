---
title: How do I connect machines without pipes?
order: 2
text: Barrel channels and the Tags page.
find: tag channel wireless barrel link
---
1. Sneak and right-click a barrel with an empty hand. Type a **channel** name and press **Link**. Or click the item square with an item in hand, or drag one there from NEI: the name fills itself in, like `Iron_Dust` (from 2.32.4).
2. Open the machine's **Tags** page.
3. Write the name where it belongs.

| Box | What it does |
| --- | --- |
| Items from, Fluid from | Takes what its recipes need out of that barrel |
| Items to, Fluid to | Puts what it makes there |
| Steam from | Runs a steam machine |
| Magic from | Magical fuel for the overclock |
| Power to, Power from | EU from generators to machines, by the name of a Grid network (from 2.30.0) |

See also [Sides, tags and circuits](sides.md): a chest or machine right beside it needs no tag.

Several names go in one box with commas between them, and each thing goes to the barrel that holds it. The **Take only** places keep it from taking anything else.

A tag has no speed limit to think of (from 2.30.0): a machine takes a whole batch at once, and a turbine fills its tank in one go.

Only barrels of your own team answer. Distance doesn't matter, nor does the dimension.

Fluid and essentia barrels work the same way. A **Wireless fluid pipe** face on Push with the same tag takes steam straight from a boiler.
