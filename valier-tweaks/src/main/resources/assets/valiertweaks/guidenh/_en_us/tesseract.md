---
item_ids:
  - valiertweaks:arcane_machine_7:12
  - valiertweaks:arcane_machine_7:13
navigation:
  title: "Fold Anchor and Fold Mirror"
  parent: index.md
  icon: valiertweaks:arcane_machine_7:12
  position: 75
---

# Fold Anchor and Fold Mirror

GregTech's Tesseracts, rebuilt for **a third of the EU**, and **none at all while nobody uses them**. A mirror stands in for a block somewhere else: what a pipe, a hopper or an ME storage bus does at the mirror, happens at that block.

## Open a fold

1. Build GregTech's Tesseract Generator and Tesseract Terminal. They go into the anchor and the mirror.
2. Set the **Fold Anchor** down with its **back** against the block you want to reach: a chest, a barrel, a machine, a tank.
3. Under **Tags**, give it a name, such as `ore store`.
4. Bring power to the anchor: HV, 164 EU/t for each mirror in use.
5. Set the **Fold Mirror** down where you need it and give it the same name.

Now connect a pipe to the mirror. It finds the slots and tanks of the far block. One anchor may have many mirrors.

| | GregTech's | Fold |
| --- | --- | --- |
| In use | 512 EU/t | 164 EU/t |
| To another dimension | 2,048 EU/t | 655 EU/t |
| At x4, on magic | | a quarter of that |
| At rest | the same | 0 |

## Good to know

- Which **side** of the mirror you use matters just as it does at the block itself. A furnace takes ore from above and fuel from the side.
- Only your own team's mirrors open.
- Nothing is ever held on the way, so nothing gets lost when you take a mirror down.
- Neither end loads land. While the far block isn't loaded, the mirror is empty.

## When a mirror stays shut

Its screen says why:

- **No loaded anchor has this name.** Compare the two names, and see whether the anchor's land is loaded.
- **The anchor needs power.**
- **Nothing behind the anchor.** Turn it round, so that its back faces the block.
- **Another anchor has this name.** The second one doesn't count. Rename it.
