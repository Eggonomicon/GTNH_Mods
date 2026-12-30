---
item_ids:
  - valiertweaks:grand_machine_8:9
navigation:
  title: "Waning Vault"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:9
  position: 163
---

# Waning Vault

<FloatingImage src="/pictures/waning_vault.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:9" />
</GameScene>

Decays Neptunium-238, Neptunium-239, Protactinium-233 and Radium-226 dust, whole loads in seconds. It stands in for GregTech's Decay Warehouse.

## Why build it

- **No half-lives to wait for.** A Decay Warehouse turns half of what it holds, then half of the rest, and so on. A load in here comes out whole.
- **512 EU a dust**, where the warehouse takes 512 to put it in and 512 to take it out.
- Nothing is worked out again every second, so it costs the server next to nothing.
- Radium leaves **helium**.

## Running it

1. Fit an **EV core** or better.
2. Put the dust in, or name its barrel in **Items from**.
3. Name a barrel in **Items to** for what it becomes, and one in **Fluid to** for the helium.

| Dust | Becomes | Helium a dust |
| --- | --- | --- |
| Neptunium-238 | Plutonium-238 | none |
| Neptunium-239 | Plutonium-239 | none |
| Protactinium-233 | Uranium-233 | none |
| Radium-226 | Radon | 25 mB |

NEI lists them under the Decay Warehouse.

| Core | EV | IV | LuV | ZPM and up |
| --- | --- | --- | --- | --- |
| A load of up to 576 takes | 2 s | 1 s | 0.5 s | 0.25 s |

Pipes, hoppers and ME interfaces work too. Different dusts take turns.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed, and up to **3 times the helium**. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Nothing to do**: none of the dust in it decays. Look the dust up in NEI.
- **Better core**: it needs EV.
- **Full**: what it made is still inside. Give **Items to** a tag. Helium never stops it: what finds no room is let go.

## Structure

5 wide, 5 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 25 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBKBB / BBBBB / BHBHB
- Floors 2 through 3 · FGGGF / G...G / G.K.G / G...G / FGGGF
- Floor 4 · FFFFF / FB.BF / F.K.F / FB.BF / FFFFF
- Floor 5 · ..... / .FFF. / .FKF. / .FFF. / .....

## Recipe

A Decay Warehouse goes into it.

<RecipesFor id="valiertweaks:grand_machine_8:9" />
