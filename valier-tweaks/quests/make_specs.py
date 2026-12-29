"""Writes quests/lines.json and quests/logistics.json, the Valier Logistics quest line (Valier pipes, barrels and the
Valier Grid), from the texts below. Run it after editing, then tools/build_quests.py.

Keys never change (a quest's id comes from its key, and players' progress is kept by id).
"""
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
M = "valiertweaks"

# GTNH's tier milestone quests (legacy ids) and the rewards GTNH pays per tier (as Valier Magic's quests do)
TIER = {
    "steam": ("gtnh:44", "§c§l", 2, "CoinDarkWizard", 10),
    "lv": ("gtnh:88", "§2§l", 4, "CoinDarkWizard", 15),
    "mv": ("gtnh:1148", "§6§l", 5, "CoinDarkWizard", 25),
    "hv": ("gtnh:160", "§5§l", 6, "CoinDarkWizardI", 5),
    "ev": ("gtnh:176", "§8§l", 7, "CoinDarkWizardI", 10),
    "iv": ("gtnh:213", "§9§l", 8, "CoinDarkWizardII", 10),
    "luv": ("gtnh:1493", "§d§l", 41, "CoinDarkWizardIII", 5),
    "zpm": ("gtnh:2610", "§c§l", 42, "CoinDarkWizardIII", 10),
    "uv": ("gtnh:2613", "§3§l", 43, "CoinDarkWizardIV", 5),
}
COL = {"steam": 0, "lv": 216, "mv": 336, "hv": 456, "ev": 528, "iv": 600, "luv": 672, "zpm": 744, "uv": 816}


def it(name, damage=0, count=1, mod=M):
    return {"id": f"{mod}:{name}", "damage": damage, **({"count": count} if count != 1 else {})}


def rewards(tier):
    _, _, bag, coin, n = TIER[tier]
    return [{"type": "item", "items": [{"id": "enhancedlootbags:lootbag", "damage": bag}]},
            {"type": "item", "items": [{"id": f"dreamcraft:{coin}", "damage": 0, "count": n}]}]


QUESTS = []


def q(key, tier, title, x, y, desc, icon, tasks, requires=(), main=False):
    QUESTS.append({
        "key": key, "name": TIER[tier][1] + title, "desc": desc, "icon": icon, "x": x, "y": y,
        **({"main": True} if main else {}),
        "requires": list(requires), "tasks": tasks, "rewards": rewards(tier)})


def crafting(*items):
    return [{"type": "crafting", "items": list(items)}]


def have_any(*items):
    return [{"type": "retrieval", "items": list(items), "consume": False, "anyOne": True}]


CHECK = [{"type": "checkbox"}]

# ---------------------------------------------------------------- start

q("logistics.intro", "steam", "Valier Logistics", 0, 144,
  "§eGoal:§r Learn what Valier's own logistics blocks do. They are made for this server.\n\n"
  "1. §6Valier Pipes§r move items and fluids straight from block to block. Nothing travels inside them and idle pipes "
  "cost the server nothing, so build as many as you like.\n"
  "2. §6Valier Barrels§r hold lots of one item. Barrels on one channel share their contents anywhere in the world, and a "
  "§6Barrel Controller§r sorts whatever goes in into the right barrel.\n"
  "3. The §6Valier Grid§r sends EU (and RF) wirelessly, LV to UV, and never overvolts a GregTech machine.\n\n"
  "Everything here has a crafting-table recipe and a cheaper assembler recipe. NEI shows both. WAILA shows what every "
  "pipe face, barrel and Grid block is doing.",
  it("item_pipe"), CHECK, main=True)

# ---------------------------------------------------------------- pipes

q("logistics.pipes", "steam", "Valier Pipes", 48, 48,
  "§eGoal:§r Craft 8 §6Basic Item Pipes§r.\n\n"
  "1. Recipe: 6 bronze plates, 2 glass panes and a hopper make 8 (the assembler needs half the plates and panes).\n"
  "2. A pipe joins other Valier pipes of its kind (any tier) and every block beside it that has an inventory.\n"
  "3. Where a pipe touches a block, a coloured plate shows that §6face's§r mode. New faces are green: Provide.\n"
  "4. A wrench: sneak-right-click an arm to close that side, or the pipe's centre to pick the pipe up. Pickaxes break "
  "pipes too.\n\n"
  "[note]Pipes never join a block in someone else's claim.[/note]",
  it("item_pipe"), crafting(it("item_pipe", 0, 8)), ["logistics.intro", "gtnh:44"], main=True)

q("logistics.pipes.faces", "steam", "Faces and Modes", 96, 48,
  "§eGoal:§r Learn the six face modes.\n\n"
  "Right-click a pipe's arm where it touches a block to open that face's menu. Sneak-right-click it with an empty "
  "hand to cycle the mode instead.\n\n"
  "§aProvide§r (green): passive. Request faces may take from this block.\n"
  "§9Push§r (blue): passive. Pulling faces put things into this block.\n"
  "§6Pull§r (orange): takes things out of this block every interval and sends them to Push faces, then to Request "
  "faces that are short.\n"
  "§3Push/Pull§r (teal): both at once, a buffer.\n"
  "§5Request§r (purple): keeps what its Allow list names stocked in this block.\n"
  "§7Off§r (grey): leaves the block alone.\n\n"
  "Nothing moves until some face pulls or requests. Try it: a chest of cobblestone on a Pull face and a second chest "
  "on a Push face.\n\n"
  "[note]WAILA on an arm shows its mode, tag and lists, what it moved in the last minute, and anything it is holding "
  "back. On the centre it shows what flows through the network.[/note]",
  it("item_pipe"), CHECK, ["logistics.pipes"])

q("logistics.pipes.fluid", "steam", "Fluid Pipes", 96, 96,
  "§eGoal:§r Craft a §6Basic Fluid Pipe§r.\n\n"
  "1. Recipe: like the item pipe, with a bucket instead of the hopper.\n"
  "2. Fluid pipes join tanks and machines with tanks. Faces, lists, tags and priorities work as on item pipes, with "
  "amounts in mB.\n"
  "3. To name a fluid in a list, click the slot with a bucket or cell holding it, or drag the fluid from NEI.\n"
  "4. A Basic fluid pipe moves 1,000 L a second for each pulling face. Higher tiers move much more.",
  it("fluid_pipe"), crafting(it("fluid_pipe")), ["logistics.pipes"])

q("logistics.pipes.request", "steam", "Keep a Machine Stocked", 144, 48,
  "§eGoal:§r Feed a machine from a chest with a Request face.\n\n"
  "1. Pipe a chest and a machine together. Leave the chest's face on §aProvide§r (no setup).\n"
  "2. Set the machine's face to §5Request§r. Open its menu and put what it needs on the §6Allow§r list, for example "
  "iron dust.\n"
  "3. An item's amount is how much to keep stocked (click with a stack, or use the mouse wheel on the slot). With "
  "no amount, it keeps a stack (fluids: 1,000 mB).\n"
  "4. The face takes only what is missing, from any Provide face on the network.\n\n"
  "[note]Items dragged from NEI work in every list, so you don't need to own the item.[/note]",
  it("item_pipe", 1), CHECK, ["logistics.pipes.faces"])

q("logistics.pipes.filters", "steam", "Allow, Deny and Void", 144, 96,
  "§eGoal:§r Learn the three filter lists on every face.\n\n"
  "The tabs over the filter pick a list. All three work at once:\n"
  "§6Allow§r: only what it names passes. Its amounts are how much to keep in this block.\n"
  "§6Deny§r: what it names is never moved or destroyed by this face. It wins over the other two.\n"
  "§6Void§r: on a Pull face, what it names is destroyed in the block. An amount means \"keep this many\", so "
  "\"Cobblestone, 1,000\" destroys only the cobblestone over 1,000. On a Push face, what doesn't fit is destroyed, "
  "which makes overflow trash.\n\n"
  "Each list can match the items, their whole mod, or what the block already holds. It can also match damage (same, "
  "any, damaged or undamaged, worn 25/50/75%), NBT (same or any) and the ore dictionary. The snapshot button copies "
  "the block's items into the list.",
  it("item_pipe", 2), CHECK, ["logistics.pipes.faces"])

q("logistics.pipes.priority", "steam", "Priority and Spread", 144, 144,
  "§eGoal:§r Decide where things go first.\n\n"
  "1. §6Priority§r (in the face menu): destinations always fill highest first. A lower priority only gets what the "
  "higher ones can't take.\n"
  "2. The order is Push faces, then Request faces that are short, then Provide faces with §6Overflow§r on (a barrel "
  "as the network's buffer).\n"
  "3. §6Spread§r, on the pulling face, decides how equal priorities share: §6In order§r (the first fills first), "
  "§6Round robin§r (the default, one transfer each) or §6Even split§r (64 into three chests is 22, 21, 21).\n"
  "4. §6Redstone§r: a face can work always, only with a signal, or only without one.",
  it("item_pipe", 2), CHECK, ["logistics.pipes.filters"])

q("logistics.pipes.configurator", "steam", "Valier Configurator", 48, 96,
  "§eGoal:§r Craft a §6Valier Configurator§r to copy face settings.\n\n"
  "1. Recipe (shapeless): a Basic item pipe, a Basic fluid pipe, redstone and paper.\n"
  "2. Sneak-right-click a pipe's arm to copy that face: its mode, amount, interval, priority, redstone, tag, "
  "overflow, spread and all three lists.\n"
  "3. Right-click another face on the same kind of pipe to paste. It also copies and pastes Valier Grid block settings.\n"
  "4. Sneak-right-click the air to clear it. Its tooltip shows what it holds.",
  it("pipe_configurator"), crafting(it("pipe_configurator")), ["logistics.pipes.fluid"])

q("logistics.pipes.advanced", "lv", "Advanced Pipes", COL["lv"], 48,
  "§eGoal:§r Make an §6Advanced§r item or fluid pipe.\n\n"
  "1. 8 Basic pipes around an LV conveyor (item) or LV pump (fluid) make 8.\n"
  "2. Advanced pipes move 32 items or 4,000 mB every half second: 64 items or 8,000 L a second for each pulling face.\n"
  "3. Tiers mix freely on one network. Each face works at its own pipe's speed, so upgrade only where it's needed.\n\n"
  "[note]Faster tiers move bigger batches at the same interval rather than running more often, so they cost the "
  "server about the same.[/note]",
  it("item_pipe", 1), have_any(it("item_pipe", 1), it("fluid_pipe", 1)), ["logistics.pipes.request", "gtnh:88"])

q("logistics.pipes.elite", "mv", "Elite Pipes", COL["mv"], 48,
  "§eGoal:§r Make an §6Elite§r item or fluid pipe.\n\n"
  "1. 8 Advanced pipes around an MV conveyor or MV pump make 8.\n"
  "2. 64 items or 16,000 mB every 5 ticks: 256 items or 64,000 L a second for each pulling face.",
  it("item_pipe", 2), have_any(it("item_pipe", 2), it("fluid_pipe", 2)), ["logistics.pipes.advanced", "gtnh:1148"])

q("logistics.pipes.wireless", "mv", "Wireless Pipes and Tags", COL["mv"], 96,
  "§eGoal:§r Make a §6Wireless§r item or fluid pipe.\n\n"
  "1. Recipe: an Elite pipe, an ender pearl, an MV emitter and an MV sensor.\n"
  "2. §6Tags§r: a face only trades with faces that carry the same tag (no tag matches no tag). On ordinary pipes that "
  "makes channels within one network.\n"
  "3. On Wireless pipes, a tag is a link. A tagged face trades with every Wireless face with the same tag, anywhere, "
  "in any dimension, while both chunks are loaded. \"001 in, 001 out\".\n"
  "4. A Wireless pipe joined into other pipes counts for the whole network, so every tagged face on that network "
  "links too.\n"
  "5. Tags are private to your ServerUtilities team (or to you alone without one).",
  it("item_pipe", 3), have_any(it("item_pipe", 3), it("fluid_pipe", 3)), ["logistics.pipes.elite"])

q("logistics.pipes.superior", "hv", "Superior Pipes", COL["hv"], 48,
  "§eGoal:§r Make a §6Superior§r item or fluid pipe.\n\n"
  "1. 8 Elite pipes around an HV conveyor or HV pump make 8.\n"
  "2. 160 items or 40,000 mB every 5 ticks: 640 items or 160,000 L a second for each pulling face.",
  it("item_pipe", 4), have_any(it("item_pipe", 4), it("fluid_pipe", 4)), ["logistics.pipes.elite", "gtnh:160"])

q("logistics.pipes.ultimate", "ev", "Ultimate Pipes", COL["ev"], 48,
  "§eGoal:§r Make an §6Ultimate§r item or fluid pipe.\n\n"
  "1. 8 Superior pipes around an EV conveyor or EV pump make 8.\n"
  "2. 320 items or 160,000 mB every 5 ticks: 1,280 items or 640,000 L a second for each pulling face. That is more "
  "than a Huge Dark Steel GregTech pipe.",
  it("item_pipe", 5), have_any(it("item_pipe", 5), it("fluid_pipe", 5)), ["logistics.pipes.superior", "gtnh:176"])

# ---------------------------------------------------------------- barrels

q("logistics.barrels", "steam", "Valier Barrels", 48, 192,
  "§eGoal:§r Craft a §6Valier Barrel§r.\n\n"
  "1. Recipe: 4 wood slabs, 4 planks and a chest. It holds 64 stacks of one item and shows the item and its count "
  "on the front.\n"
  "2. Right-click puts the held stack in. A quick second right-click puts in every matching item you carry.\n"
  "3. Left-click takes a stack. Sneak + left-click takes one.\n"
  "4. Hoppers, pipes and conveyors put items in and take them out. Comparators read how full it is.\n"
  "5. A wrench (sneaking) picks it up with everything in it. Broken any other way, it still drops as an item holding "
  "it all.",
  it("barrel"), crafting(it("barrel")), ["logistics.intro"], main=True)

q("logistics.barrels.settings", "steam", "Lock, Keep and Void", 96, 192,
  "§eGoal:§r Learn a barrel's settings.\n\n"
  "Sneak + right-click a barrel with an empty hand for its menu:\n"
  "§6Lock§r: it keeps its item even at 0, so nothing else takes its place.\n"
  "§6Void overflow§r: when full, it still takes its item and destroys it. Use it as a cobblestone sink.\n"
  "§6Ore dictionary§r: items that share an ore name with its item go in as its item.\n"
  "§6Keep§r: hoppers, pipes and the like leave this many behind.\n"
  "§6Channel§r: see Linked Barrels.",
  it("barrel"), CHECK, ["logistics.barrels"])

q("logistics.barrels.linked", "steam", "Linked Barrels", 144, 192,
  "§eGoal:§r Link barrels on a channel.\n\n"
  "1. In the barrel menu, type a channel name (or click one of your team's) and press Link.\n"
  "2. Every barrel on a channel shares one store, anywhere, in any dimension, loaded or not. Take one item out of any "
  "of them and it is gone from all of them.\n"
  "3. A channel holds the sum of its barrels' capacities.\n"
  "4. A barrel that already holds something can join only an empty channel or one with the same item.\n"
  "5. A barrel that leaves (Unlink, broken or picked up) takes away what the rest can't hold, so nothing is lost. "
  "Placed again, it rejoins its channel.\n"
  "6. Channels belong to your team (or to you alone).\n\n"
  "[note]A Valier Satchel can send items you pick up home to a barrel channel.[/note]",
  it("barrel", 1), CHECK, ["logistics.barrels.settings"])

q("logistics.barrels.controller", "steam", "Barrel Controller", 96, 240,
  "§eGoal:§r Craft a §6Valier Barrel Controller§r.\n\n"
  "1. Recipe: 5 stone, 2 comparators, a Basic barrel in the middle and a diamond.\n"
  "2. It reaches every barrel touching it, and every barrel touching those, in a chain (up to 2,048 barrels within "
  "64 blocks).\n"
  "3. Whatever goes in goes to the barrel holding that item. Enchanted books go by their enchantment. An item no "
  "barrel holds is refused and stays where it came from, unless you turn on §6Fill empty barrels§r in its menu.\n"
  "4. Right-click with an item puts the stack in. A quick second right-click puts in everything you carry that a "
  "barrel already holds. An empty hand opens the menu.",
  it("barrel_controller"), crafting(it("barrel_controller")), ["logistics.barrels"])

q("logistics.barrels.automation", "steam", "Controllers, Pipes and AE2", 144, 240,
  "§eGoal:§r Run a barrel wall from pipes or AE2.\n\n"
  "1. A pipe face on the controller works on every barrel behind it.\n"
  "2. §aProvide§r on the controller, §5Request§r on a machine: the machine asking for 32 charcoal gets charcoal from "
  "whichever barrel holds it, never coal. Wireless pipes work too.\n"
  "3. §6Pull§r with items on its Allow list takes those items. A Pull with no list takes everything.\n"
  "4. §9Push§r into the controller: each item goes to its barrel.\n"
  "5. §6AE2§r: one storage bus on the controller sees every barrel's whole count, and fills and empties them.\n\n"
  "[note]The controller never ticks. It looks for its barrels again only after a barrel near it changes.[/note]",
  it("barrel_controller"), CHECK, ["logistics.barrels.controller", {"key": "logistics.pipes.request", "type": "hidden"}])

UPGRADES = [("lv", 1, "512"), ("mv", 2, "4,096"), ("hv", 3, "32,768"), ("ev", 4, "262,144"), ("iv", 5, "2,097,152"),
            ("luv", 6, "16,777,216")]
PLATES = {"lv": "steel", "mv": "aluminium", "hv": "stainless steel", "ev": "titanium", "iv": "tungstensteel",
          "luv": "chrome"}
prev = "logistics.barrels.linked"
for tier, meta, stacks in UPGRADES:
    name = {"lv": "LV", "mv": "MV", "hv": "HV", "ev": "EV", "iv": "IV", "luv": "LuV"}[tier]
    key = f"logistics.barrels.{tier}"
    first = tier == "lv"
    desc = (f"§eGoal:§r Make a §6Barrel Upgrade ({name})§r.\n\n"
            f"1. Recipe: 4 {PLATES[tier]} plates in the corners, 3 pistons, a chest in the middle and a "
            f"{PLATES[tier]} rod. No circuits and no tools. The assembler needs only 2 plates and 2 pistons.\n"
            f"2. Right-click a barrel of the tier below with it. The barrel becomes an {name} barrel holding "
            f"{stacks} stacks and keeps everything in it.\n"
            + ("3. Each tier holds 8 times more than the one before, up to LuV. Upgrade linked barrels one at a "
               "time; the channel grows with each.\n" if first else ""))
    q(key, tier, f"{name} Barrels", COL[tier], 192, desc, it("barrel_upgrade", meta),
      crafting(it("barrel_upgrade", meta)), [prev, TIER[tier][0]])
    prev = key

# ---------------------------------------------------------------- the Valier Grid

q("logistics.grid", "lv", "The Valier Grid", COL["lv"], 336,
  "§eGoal:§r Craft an LV §6Grid Plug§r and an LV §6Grid Point§r.\n\n"
  "1. Plug: LV hull, LV emitter, 2 LV circuits and 2 LV cables. Point: the same with an LV sensor.\n"
  "2. Put a §6Plug§r next to a generator or a cable. Power goes in: EU from GregTech up to its tier's voltage (more is "
  "refused and nothing explodes), IC2 EU, and RF.\n"
  "3. Put a §6Point§r next to a machine. Power comes out: GregTech machines get EU at §6their own input voltage§r, so "
  "nothing explodes. RF machines get RF.\n"
  "4. Give both blocks the same §6network§r name in their menu. They share power anywhere, in any dimension, while "
  "their chunks are loaded.",
  it("grid_plug"), crafting(it("grid_plug"), it("grid_point")), ["logistics.intro", "gtnh:88"], main=True)

q("logistics.grid.networks", "lv", "Networks", COL["lv"] + 48, 336,
  "§eGoal:§r Learn how a Grid network shares power.\n\n"
  "1. A network is a name in your team, chosen in any block's menu. Its colour shows as a ring of light on its "
  "blocks. You can pick one of the 16 dye colours in the menu.\n"
  "2. Points fill by §6priority§r (Surge goes before all). Equal points share by what they want.\n"
  "3. What plugs give and no point takes charges the cells. Points draw on cells when plugs don't give enough.\n"
  "4. Each block has a §6limit§r (EU a tick) and a §6redstone§r setting.\n"
  "5. The menu's §6Blocks§r page lists the network's blocks: where each is, what it moved last second, and the "
  "network's last minute in and out.\n\n"
  "[note]A wrench picks a Grid block up with its settings and network. The Valier Configurator copies and pastes "
  "them.[/note]",
  it("grid_point"), CHECK, ["logistics.grid"])

q("logistics.grid.cables", "lv", "Points on GregTech Cables", COL["lv"] + 48, 288,
  "§eGoal:§r Feed a whole cable line from a Grid Point.\n\n"
  "1. A GregTech cable connects to a Point as it would to a generator.\n"
  "2. Set the Point's voltage in its menu. It never sends more than the cable carries, so the cable doesn't burn.\n"
  "3. Machines touching a Point directly always get their own voltage. Use cables for machines further away.\n"
  "4. RF goes to RF machines. EU becomes RF at GregTech's own rate (3.6 RF per EU). RF does not become EU, as in "
  "GregTech itself.",
  it("grid_point"), CHECK, ["logistics.grid"])

q("logistics.grid.cell", "lv", "Grid Cells", COL["lv"] + 48, 384,
  "§eGoal:§r Craft an LV §6Grid Cell§r.\n\n"
  "1. Recipe: LV hull, an LV battery and 2 LV circuits.\n"
  "2. A cell stores EU for its network: 1,000,000 EU at LV, 4 times more each tier (16,384,000,000 at UV).\n"
  "3. It charges from what plugs give and nothing takes, and gives back when points need more.\n"
  "4. Broken or picked up, it keeps its energy.",
  it("grid_cell"), crafting(it("grid_cell")), ["logistics.grid"])

q("logistics.grid.controller", "mv", "Grid Controller", COL["mv"], 336,
  "§eGoal:§r Craft a §6Grid Controller§r.\n\n"
  "1. Recipe: MV hull, 2 MV emitters and an MV field generator.\n"
  "2. On a network, it charges your team's online players' items every half second, in any dimension: armour, "
  "inventory and baubles (GregTech, IC2 and RF items).\n"
  "3. Each player can turn it off for themselves (\"not me\") in its menu.",
  it("grid_controller"), crafting(it("grid_controller")), ["logistics.grid.networks", "gtnh:1148"])

GRID_TIERS = [("mv", 1), ("hv", 2), ("ev", 3), ("iv", 4), ("luv", 5), ("zpm", 6), ("uv", 7)]
prev = "logistics.grid"
for tier, meta in GRID_TIERS:
    name = {"mv": "MV", "hv": "HV", "ev": "EV", "iv": "IV", "luv": "LuV", "zpm": "ZPM", "uv": "UV"}[tier]
    key = f"logistics.grid.{tier}"
    x = COL[tier] + (48 if tier == "mv" else 0)
    desc = (f"§eGoal:§r Make an {name} Grid Plug or Point.\n\n"
            f"1. The same recipe as LV, with the {name} hull, emitter or sensor, circuits and cables.\n"
            f"2. It takes and gives up to {name} voltage, 4 amps a tick by default. Plugs still refuse more than their "
            "tier, and Points still give each machine its own voltage.\n"
            f"3. {name} cells store 4 times more than the tier before.")
    q(key, tier, f"{name} Grid", x, 384 if tier == "mv" else 336, desc, it("grid_plug", meta),
      have_any(it("grid_plug", meta), it("grid_point", meta)), [prev, TIER[tier][0]])
    prev = key

LINES = {"lines": [{
    "key": "valierlogistics",
    "name": "Valier Logistics",
    "desc": "Valier's own pipes, barrels and wireless power, made for this server: they cost it next to nothing.",
    "icon": it("item_pipe", 2),
    "visibility": "UNLOCKED",
    "after": "Handle Logistics with Pipes",
}]}

(HERE / "lines.json").write_text(json.dumps(LINES, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
(HERE / "logistics.json").write_text(
    json.dumps({"line": "valierlogistics", "quests": QUESTS}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(len(QUESTS), "quests")

# ---------------------------------------------------------------- 2.19.0: Valier Machines, a line of its own

LOGISTICS, QUESTS = QUESTS, []

q("machines.intro", "steam", "Valier Machines", 0, 96,
  "§eGoal:§r Learn how Valier's multiblocks are built and fed.\n\n"
  "1. Each is one controller and a few kinds of block, 3 wide and §63 to 7 long§r. Longer does more.\n"
  "2. Place the controller and right-click it. Its menu lists the blocks it needs, shows them in the world, and §6Build "
  "it§r places the ones you carry.\n"
  "3. There are no hatches or buses. Pipes, hoppers and AE2 can use §6any block§r of a finished machine.\n"
  "4. Its §6Tags§r page takes from and gives to linked Valier barrels by name, with no pipes at all.\n"
  "5. Every machine can be §6overclocked§r, and magic makes that cheap.",
  it("arcane_boiler"), CHECK, ["gtnh:44"], main=True)

q("machines.casing", "steam", "Arcane Brick Casings", 48, 96,
  "§eGoal:§r Craft §620 Arcane Brick Casings§r.\n\n"
  "1. Recipe: 4 bricks, 4 bronze plates and an iron plate. The assembler needs only 2 bricks and 3 bronze plates.\n"
  "2. They are the walls of every Valier multiblock. A 5 long boiler takes 20, a 5 long steam machine 34.",
  it("machine_part", 0), crafting(it("machine_part", 0, 20)), ["machines.intro"])

q("machines.boiler", "steam", "Arcane Boiler", 96, 48,
  "§eGoal:§r Craft an §6Arcane Boiler Controller§r.\n\n"
  "1. Recipe: 4 steel plates, 2 Arcane Brick Casings, a cauldron, a furnace and a block of lapis.\n"
  "2. 5 long, it also takes 20 casings, 24 Brass-Bound Boiler Shells, 2 Arcane Chimneys and 3 Ember Glass Tanks.\n"
  "3. It makes 1.5 times the steam of Railcraft's largest boiler, with more from each piece of fuel, and it never "
  "explodes.\n"
  "4. It burns anything a furnace does, and GregTech's and Railcraft's liquid boiler fuels.",
  it("arcane_boiler"), crafting(it("arcane_boiler")), ["machines.casing"], main=True)

q("machines.boiler.run", "steam", "First Steam", 144, 48,
  "§eGoal:§r Finish the boiler and make steam.\n\n"
  "1. Give it water and fuel by pipe, hopper or hand.\n"
  "2. It heats up first; the hotter it is, the more steam it makes.\n"
  "3. It stores millions of mB of steam and stops burning when full.\n"
  "4. The six §6Burn only§r places in its menu choose its fuel.\n\n"
  "[note]Steam goes into any pipe or tank touching it. Pipes can pull it out too.[/note]",
  it("machine_part", 1), CHECK, ["machines.boiler"])

q("machines.boiler.tags", "steam", "A Boiler Without Pipes", 192, 48,
  "§eGoal:§r Run the boiler from barrels by tag.\n\n"
  "1. Link a barrel of charcoal and a fluid barrel of water: give each a channel name in its menu.\n"
  "2. On the boiler's §6Tags§r page, write those names in §6Fuel from§r and §6Water from§r.\n"
  "3. Write a fluid barrel's name in §6Steam to§r. A Wireless fluid pipe face on Push with the same tag gets steam "
  "too.\n"
  "4. Several names go in one box, with commas between.",
  it("fluid_barrel"), CHECK, ["machines.boiler.run"])

q("machines.magic", "steam", "Fueled by Magic", 144, 0,
  "§eGoal:§r Get blaze powder, an Ember Shard or a Thaumcraft shard to overclock with.\n\n"
  "1. §6x2§r works without magic, on 2.5 times the fuel or steam.\n"
  "2. With magical charge, §6x2, x3 and x4§r cost no extra, and good magic saves up to 40%.\n"
  "3. Charge comes from ember, Thaumcraft shards, wisp essence, blaze powder, essentia (by tube or barrel tag) or an "
  "ember receptor on the machine.\n"
  "4. §6Order§r saves the most. When the charge runs out, x3 and x4 fall back to x2.",
  it("magic_source", 1), have_any({"id": "minecraft:blaze_powder", "damage": 0}, it("shard_ember", 0, mod="valiermagic"),
                                  *[{"id": "Thaumcraft:ItemShard", "damage": n} for n in range(7)]),
  ["machines.boiler"], main=True)

q("machines.well", "steam", "Ember Well", 192, 0,
  "§eGoal:§r Craft an §6Ember Well§r.\n\n"
  "1. Recipe: 2 Arcane Brick Casings, 2 steel plates, 2 pistons, a diamond, a hopper and an Ember Shard.\n"
  "2. It makes Ember Shards by itself, at any height and without fuel. Steam makes it faster.\n"
  "3. Its tag sends the shards to a barrel, and a machine's §6Magic from§r tag takes them there.",
  it("magic_source", 0), crafting(it("magic_source", 0)), ["machines.magic"])

q("machines.condenser", "steam", "Aetheric Condenser", 240, 0,
  "§eGoal:§r Craft an §6Aetheric Condenser§r.\n\n"
  "1. Recipe: 2 Arcane Brick Casings, 2 brass plates, 2 Ember Glass Tanks, a diamond, a hopper and any Thaumcraft "
  "shard.\n"
  "2. Choose a primal shard in its menu. It makes them by itself, without fuel, and faster on steam.\n"
  "3. Order shards are the best to overclock with.",
  it("magic_source", 1), crafting(it("magic_source", 1)), ["machines.magic"])

q("machines.core", "steam", "Runic Brass Cores", 96, 144,
  "§eGoal:§r Craft §63 Runic Brass Cores§r.\n\n"
  "1. Recipe: 4 brass plates and 4 small bronze pipes. The assembler needs 2 of each.\n"
  "2. They run through the middle of a steam machine. 5 long, one takes 3 cores, 34 casings, 7 shells and 2 tanks.\n"
  "3. All eight steam machines are built the same way: only the controller differs.",
  it("machine_part", 4), crafting(it("machine_part", 4, 3)), ["machines.casing"])

STEAM = [
    ("macerator", 1, "Arcane Macerator", 144, 144, "a diamond", "Macerator",
     "2. It gives §6every§r output of a recipe, byproducts too. GregTech's steam macerator gives only the first.\n"),
    ("washer", 2, "Alchemical Washer", 192, 144, "a cauldron", "Ore Washing Plant",
     "2. It needs water: by pipe, bucket or the §6Fluid from§r tag.\n3. A button in its menu switches it to simple washing.\n"),
    ("separator", 3, "Arcane Separator", 240, 144, "a bronze gear", "Centrifuge",
     "2. Fluids it makes come out by pipe or its §6Fluid to§r tag.\n"),
    ("squasher", 0, "Runic Squasher", 144, 192, "a piston", "Compressor", ""),
    ("hammer", 4, "Runic Forge Hammer", 192, 192, "an anvil", "Forge Hammer", ""),
    ("fuser", 5, "Arcane Alloy Fuser", 240, 192, "nether bricks", "Alloy Smelter",
     "2. One item fills two of its slots at most, so a full barrel can't shut the other metal out.\n"),
    ("furnace", 6, "Arcane Furnace", 144, 240, "a furnace", "Furnace",
     "2. A button in its menu switches between smelting, smoking and blasting.\n"),
    ("mixer", 7, "Arcane Mixer", 192, 240, "a tin rotor", "Mixer",
     "2. Set the programmed circuit in its menu; no circuit item is needed.\n"),
]
for key, meta, name, x, y, tool, does, more in STEAM:
    q(f"machines.{key}", "steam", name, x, y,
      f"§eGoal:§r Craft an §6{name} Controller§r.\n\n".replace("an §6R", "a §6R")
      + f"1. It runs GregTech's {does} recipes up to LV on steam, 8 to 24 at once. The controller takes 2 bronze and 2 brass "
        f"plates, 2 casings, a Runic Brass Core, a block of lapis and {tool}.\n" + more
      + "\n[note]It is faster than GregTech's steel steam multiblock and uses less steam for each recipe.[/note]",
      it("steam_machine", meta), crafting(it("steam_machine", meta)), ["machines.core"], main=key == "macerator")

q("machines.byproducts", "steam", "More Byproducts", 288, 144,
  "§eGoal:§r Overclock a steam machine with magic.\n\n"
  "1. On magic, each second, third and further output of a recipe is more likely: §61.5 times at x2, 2 times at x3 and 3 "
  "times at x4§r.\n"
  "2. An output can reach 100% and no more, so a recipe never gives more than it lists.\n"
  "3. Hover over the arrow in the menu to see each output's chance now.\n"
  "4. Ore run through an overclocked macerator, washer and separator gives the most.",
  it("steam_machine", 1), CHECK, ["machines.macerator", "machines.magic"], main=True)

LINES["lines"].append({
    "key": "valiermachines",
    "name": "Valier Machines",
    "desc": "Valier's multiblocks: the Arcane Boiler, the steam machines and the magic that overclocks them.",
    "icon": it("arcane_boiler"),
    "visibility": "UNLOCKED",
    "after": "Valier Logistics",
})
(HERE / "lines.json").write_text(json.dumps(LINES, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
(HERE / "machines.json").write_text(
    json.dumps({"line": "valiermachines", "quests": QUESTS}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(len(QUESTS), "machine quests")
