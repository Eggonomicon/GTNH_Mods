---
navigation:
  title: "Cleaning the air"
  parent: index.md
  icon: valiertweaks:grand_machine_4:7
  position: 52
---

# Clean air

Three machines take care of pollution. If their menu says that pollution is off, this world has none, and you can do without them.

| | Cleans |
| --- | --- |
| Pollution Detector | Nothing: it measures, and gives a redstone signal |
| Pollution Scrubber | Its own chunk |
| [Zephyr Sanctum](zephyr_sanctum.md) | 9 chunks, and up to 49 |

## Zephyr Sanctum

Does what GregTech's Electric Air Filter does, with 2.5 times the air for the same EU. Every second it takes one of its dirty chunks, in turn.

1. Put a **turbine rotor** in a slot. A better one cleans more. It wears slowly.
2. Put up to eight **muffler hatches** in another. They count up to the voltage of its core.
3. Put in **Adsorption Filters** if you have them. Each doubles the work for five minutes, and comes back dirty for cleaning.

### More chunks

Put a better Electric Air Filter controller in one more slot. It stays there.

| Controller inside | Chunks | Lowest core | EU a tick |
| --- | --- | --- | --- |
| None | 3 x 3 | LV | 30 |
| Tier 2 | 5 x 5 | HV | 480 |
| Tier 3 | 7 x 7 | IV | 7,680 |

### When it rests

- It starts at 10,000 pollution in all its chunks together. Below that it costs nothing.
- It never loads a chunk. Those that nobody is near have to wait.
- Magic makes it clean up to four times as much, for no more EU.
