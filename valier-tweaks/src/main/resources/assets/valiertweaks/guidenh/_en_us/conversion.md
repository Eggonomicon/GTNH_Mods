---
item_ids:
  - valiertweaks:arcane_machine_7:7
  - valiertweaks:arcane_machine_7:8
  - valiertweaks:arcane_machine_7:9
navigation:
  title: "Vesper generators"
  parent: index.md
  icon: valiertweaks:arcane_machine_7:7
  position: 70
---

# Vesper generators

GregTech's Magic Energy Converters, rebuilt. They burn magical fuel for EU: **a tenth more** from each piece, at **four times the power**, and sixteen times on magic.

| Machine | Made from | Voltage | A reinforced slate gives |
| --- | --- | --- | --- |
| Vesper Font | LV Magic Energy Converter | 32 V | 418,000 EU |
| Vesper Prism | MV Magic Energy Converter | 128 V | 396,000 EU |
| Vesper Crown | HV Magic Energy Converter | 512 V | 374,000 EU |

The bigger ones are faster but get a little less out of the same fuel. None takes a voltage core.

## Running one

1. Infuse GregTech's Magic Energy Converter. Upgrade it with two emitters, two circuits and a hull of the same tier, two brass plates and a crafting core.
2. Turn its **front** to a battery buffer of the same voltage. It sends **4 amps**. The cable must carry them.
3. Leave the circuit at **0** and put in a fuel. NEI lists them under **Magic Fuels**. A **reinforced slate** is a good start.
4. A blank slate comes back. Give it a way out.

It also takes magical fluids by pipe, and fuel out of a barrel named in **Items from**.

## On magic

x2, x3 and x4 send 8, 12 and 16 amps for the same fuel. The magic goes into its own slot or tag, never in with the fuel. Lay a cable for 16 amps first: a thin one burns.

## When it stops

- The buffer is full. It burns nothing then.
- The empty slate or bottle has no room.
- The circuit isn't 0.
- The buffer has another voltage. **Never put an HV generator on an LV line.**
