"""Writes quests/lines.json and quests/logistics.json, the Valier Logistics quest line (Valier pipes, barrels and the
Valier Grid), from the texts below. Run it after editing, then tools/build_quests.py.

Keys never change (a quest's id comes from its key, and players' progress is kept by id).
"""
import json
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent / "tools")]
from grand_words import WORDS  # noqa: E402
from howto import FREEZER, IMPLOSION, REPLICATOR, SOLO as HOWTO, STEAM as STEAMHOW, gold, steps, trouble  # noqa: E402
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
#
# Built like GTNH's own multiblock quests (Mass Processing): the controller is required, the blocks of the structure are an
# optional shopping list, the text says why you want it and what to watch for, and the reward is a choice plus 50 coins.

LOGISTICS, QUESTS = QUESTS, []

CASING, SHELL, CHIMNEY, TANK, CORE = range(5)


def part(kind, n=1):
    return it("machine_part", kind, n)


def ingot(damage, n):
    return it("gt.metaitem.01", damage, n, "gregtech")


def bag(n=2, count=1):
    return {"id": "enhancedlootbags:lootbag", "damage": n, **({"count": count} if count != 1 else {})}


def coins(name, n):
    return {"type": "item", "items": [{"id": f"dreamcraft:{name}", "damage": 0, "count": n}]}


METALS = {"type": "choice", "items": [ingot(11300, 16), ingot(11301, 16), ingot(11305, 4), bag()]}  # bronze, brass, steel
MACHINE = [METALS, coins("CoinTechnician", 50)]
MAGIC = [{"type": "choice", "items": [{"id": "minecraft:blaze_powder", "damage": 0, "count": 8},
                                      {"id": "Thaumcraft:ItemShard", "damage": 4, "count": 4}, bag()]},
         coins("CoinDarkWizard", 30)]


def m(key, title, x, y, desc, icon, tasks, requires, pay=MACHINE, main=False, tier="steam"):
    if key in STEAMHOW:
        how, wrong = STEAMHOW.pop(key)
        text, note, rest = desc.partition("\n\n[note]")
        desc = text + steps(how) + trouble(wrong) + note + rest
    q("machines." + key, tier, title, x, y, desc, icon, tasks, requires, main)
    QUESTS[-1]["rewards"] = pay


def have(*items):
    return {"type": "retrieval", "items": list(items), "consume": False}


def shopping(*items):
    return {"type": "optional", "items": list(items), "consume": False}


m("intro", "Valier Machines", 0, 144,
  "Railcraft's boilers and GregTech's steam multiblocks have served you well. They have also cost you a lot of time looking "
  "for the one hatch that is facing the wrong way.\n\n"
  "Valier has its own multiblocks. They are faster, they are easier to feed, and they run very well on magic. Here is how all "
  "of them work:\n\n"
  "- Each one is a single §6controller§r and a few kinds of block. It is 3 wide and §63 to 7 long§r, and a longer one does "
  "more.\n"
  "- Place the controller and right-click it. The menu lists what is missing, outlines it in the world, and §6Build it§r "
  "places the blocks you carry.\n"
  "- There are §6no hatches and no buses§r. Pipes, hoppers and tubes can use any block of a finished machine.\n"
  "- A second page of the menu, §6Tags§r, takes from and gives to linked Valier Barrels by name. No pipes at all.\n"
  "- Every machine can be §6overclocked§r. Magic makes that cheap, and it looks the part.\n\n"
  "[note]Nothing here explodes, and nothing needs maintenance.[/note]",
  it("arcane_boiler"), CHECK, ["gtnh:44"], main=True)

m("casing", "Bricks With Ambition", 48, 144,
  "Every Valier multiblock starts with the same wall: the Arcane Brick Casing. It is ordinary brick, held together with bronze "
  "and an iron plate.\n\n"
  "By hand, one takes four bricks, four bronze plates and an iron plate. Once you have an assembler it only takes two bricks "
  "and three bronze plates, so make just what you need until then.\n\n"
  "You will want 20 for a 5 long boiler and 22 for the smallest steam machine.\n\n"
  "[note]Casings can be reused. Break the controller and the blocks go back to being ordinary casings.[/note]",
  part(CASING), [have(part(CASING, 20))], ["machines.intro"])

m("shell", "Brass and Boilerplate", 96, 96,
  "Steam under pressure wants to be somewhere else. Four steel plates and a good deal of brass will change its mind.\n\n"
  "Brass-Bound Boiler Shells make the round body of the Arcane Boiler, and a 5 long boiler takes 24 of them. That sounds like a "
  "lot of steel, but compare it with Railcraft's largest boiler: 36 high pressure tanks and nine fireboxes.\n\n"
  "The Arcane Chimneys let the smoke out, and the Ember Glass Tanks along the top show you that something is happening.\n\n"
  "[note]Short on steel? A 3 long boiler works too, and you can add to it later.[/note]",
  part(SHELL), [have(part(SHELL, 8)), shopping(part(SHELL, 24), part(CHIMNEY, 2), part(TANK, 3))], ["machines.casing"])

m("boiler", "Out With the Old Boiler", 144, 96,
  "Meet the §6Arcane Boiler§r. Five blocks long and hot, it makes §62,160 L of steam a tick§r. Railcraft's largest boiler, 36 "
  "high pressure tanks and all, makes 1,440.\n\n"
  "It gets a quarter more steam out of each piece of fuel, it reaches full heat in four minutes instead of hours, and it holds "
  "§616,000,000 L§r of steam. When the tank is full it stops burning fuel. When it runs out of water it simply stops. "
  "Railcraft's has other ideas about that.\n\n"
  "The optional task lists the blocks for a 5 long boiler. Each block more behind the front adds 540 L a tick and 4,000,000 L "
  "of room.",
  it("arcane_boiler"), [have(it("arcane_boiler")), shopping(part(CASING, 20), part(SHELL, 24), part(CHIMNEY, 2), part(TANK, 3))],
  ["machines.shell"], main=True)

m("run", "Four Minutes to Full Steam", 192, 96,
  "Now give it something to do. The boiler needs water and anything a furnace would burn, by pipe, by hopper or by hand.\n\n"
  "It has to heat up first. The hotter it is, the more steam it makes, so it is happiest when it is left running. The menu "
  "shows water, steam, heat and magical charge. Hover over a gauge to see the exact amount.\n\n"
  "The six §6Burn only§r places choose its fuel. Put charcoal in one and it will leave your logs alone.\n\n"
  "Steam goes by itself into any pipe or tank touching the upper part of the boiler. A pipe can also pull it out.\n\n"
  "[note]One L of water makes 160 L of steam, so one good water source is plenty.[/note]",
  part(SHELL), CHECK, ["machines.boiler"])

m("liquid", "Creosote Has a Purpose", 192, 144,
  "If you have been making charcoal or coal coke, you have a tank of creosote somewhere and no idea what to do with it.\n\n"
  "The Arcane Boiler burns liquids too: everything Railcraft's boilers take, and everything GregTech's diesel, gas and "
  "semifluid generators burn. Pipe it into any block of the boiler, or name a fluid barrel in §6Fuel from§r.\n\n"
  "GregTech's fuels give 2 L of steam for each EU they are worth, so a fuel you already know keeps its value.\n\n"
  "[note]It takes no plasma, naquadah or rocket fuel. It is a boiler, not a dare.[/note]",
  {"id": "minecraft:lava_bucket", "damage": 0}, CHECK, ["machines.run"])

m("tags", "Look, No Pipes!", 240, 96,
  "Here is what Railcraft could never do. Put a barrel of charcoal and a fluid barrel of water anywhere you like, and link each "
  "one by giving it a channel name.\n\n"
  "On the boiler's §6Tags§r page, write those names in §6Fuel from§r and §6Water from§r. Then write the name of an empty fluid "
  "barrel in §6Steam to§r. That's all. The boiler takes what it needs and sends its steam home, over any distance.\n\n"
  "Steam also goes straight to a Wireless fluid pipe face that is on §9Push§r and has the same tag.\n\n"
  "[note]You can write several names in one box, with commas between them. Only your own team's barrels answer.[/note]",
  it("fluid_barrel"), [have(it("fluid_barrel")), shopping(it("barrel"), it("fluid_barrel", 0, 2))], ["machines.run"])

m("magic", "Not Quite Coal", 192, 48,
  "Any boiler burns coal. This one also has a slot for §5magic§r.\n\n"
  "The §6Overclock§r buttons run a machine at 2, 3 or 4 times its speed. Without magic you can only reach x2, and a boiler pays "
  "for it with 2.5 times the fuel. With magical charge, all three cost nothing extra, and good magic even saves some of the "
  "ordinary fuel.\n\n"
  "Blaze powder is the easiest to begin with. Ember, Thaumcraft shards and the Ethereal Essence of wisps are all better. §6Order "
  "shards§r save the most: 40%.\n\n"
  "When the charge runs out, x3 and x4 fall back to x2, so nothing stops while you are away.\n\n"
  "[note]Hover over the charge gauge to see how much is left and what it saves.[/note]",
  {"id": "minecraft:blaze_powder", "damage": 0},
  have_any({"id": "minecraft:blaze_powder", "damage": 0}, it("shard_ember", 0, mod="valiermagic"),
           *[{"id": "Thaumcraft:ItemShard", "damage": n} for n in range(7)]),
  ["machines.run"], MAGIC, main=True)

m("violet", "Violet Fire", 240, 48,
  "Load the boiler with magical fuel, press §6x4§r and stand back. The fire turns violet, circles of runes turn around the "
  "barrel, and a 5 long boiler makes §68,640 L of steam a tick§r.\n\n"
  "At x4 it uses 8 charge a tick. An Ember Shard holds 400, so a stack lasts under three minutes. That is a lot of shards to "
  "carry, and it is why the next two machines exist.\n\n"
  "[note]The machine holds 20,000 charge. Filling it by barrel tag is easier than filling it by hand.[/note]",
  it("arcane_boiler"), CHECK, ["machines.magic"], MAGIC)

m("well", "Well, Well, Well", 240, 0,
  "Ember is hard to come by, and digging for it gets old. The §6Ember Well§r is a single block that draws Ember Shards out of the "
  "ground by itself: one every 20 seconds, at any height, with no fuel.\n\n"
  "Give it 32 L of steam a tick and it works §64 times as fast§r. Two Wells on steam keep a 5 long boiler at x4 for good.\n\n"
  "Write a barrel's name in its §6Send to§r box and the same name in the boiler's §6Magic from§r, and you will never carry a "
  "shard again. The Well can live off the boiler's own steam barrel.",
  it("magic_source", 0), [have(it("magic_source", 0))], ["machines.magic"], MAGIC, main=True)

m("condenser", "Something From Nothing", 288, 0,
  "Thaumaturges say that vis is everywhere. The §6Aetheric Condenser§r takes them at their word.\n\n"
  "Pick one of the six primal shards in its menu, and it makes one every 30 seconds out of thin air. As with the Ember Well, 32 "
  "L of steam a tick makes it 4 times as fast.\n\n"
  "§6Order§r is the one to pick for your machines: 600 charge a shard, and 40% of the ordinary fuel saved. If you only want "
  "charge, Fire gives 800.\n\n"
  "[note]Your thaumaturge will also be glad of a barrel that fills itself with shards.[/note]",
  it("magic_source", 1), [have(it("magic_source", 1))], ["machines.well"], MAGIC)

m("essentia", "Essentia on Tap", 192, 0,
  "Shards are fine, but a thaumaturge with a good smeltery has something better.\n\n"
  "Join an essentia tube to any block of a machine, or name an Essentia Barrel in §6Magic from§r. It takes Ignis, Potentia, "
  "Praecantatio, Ordo, Aer, Lux and Auram, and leaves all others in the tube.\n\n"
  "§6Auram§r is the strongest, with 50 charge and a 40% saving for each point. Ordo saves just as much and is far easier to "
  "find.\n\n"
  "[note]Machines take ember too. Put an ember receptor from Valier Magic against any block.[/note]",
  it("essentia_barrel"), [have(it("essentia_barrel"))], ["machines.magic"], MAGIC)

m("core", "Heart of Brass", 96, 192,
  "Boilers make steam. These machines spend it.\n\n"
  "The §6Runic Brass Core§r runs through the middle of every steam machine and carries the steam to whatever is grinding, "
  "spinning or stirring in there. By hand it takes four brass plates and four small bronze pipes, and an assembler needs only "
  "two of each.\n\n"
  "The smallest machine has one core, a 5 long one has three and the longest has five. You also need one for each controller.",
  part(CORE), [have(part(CORE, 2)), shopping(part(CORE, 4))], ["machines.casing"])

m("pattern", "One Blueprint, Eight Machines", 144, 192,
  "GTNH's steam multiblocks each have a shape of their own. Valier's eight all share §6one§r, so once you have built one you "
  "can build them all. Only the controller is different.\n\n"
  "- They run GregTech's own recipes, up to LV.\n"
  "- Every block behind the front adds §64 recipes at once§r: 8 for the smallest machine, 24 for the longest.\n"
  "- They are faster than the steel steam multiblocks and use less steam for each recipe.\n"
  "- They give §6every output§r of a recipe, not just the first.\n"
  "- When there is no room for everything a recipe could give, they wait. Nothing is lost.\n\n"
  "The optional task lists the smallest machine, 3 long, without its controller. The quests after this one are in no order. "
  "Start with the machine you are waiting for the most.",
  part(CORE), [{"type": "checkbox"}, shopping(part(CASING, 22), part(SHELL, 3), part(TANK), part(CORE))], ["machines.core"],
  main=True)

SMALLEST = [part(CASING, 22), part(SHELL, 3), part(TANK), part(CORE)]
STEAM = [
    ("macerator", 1, "The Daily Grind", 192, 192,
     "You know the Steam Grinder. It is quick, and it throws away everything but the first output. That was the price of not "
     "having an HV Macerator.\n\n"
     "The §6Arcane Macerator§r does not charge that price. It gives you §6all the byproducts§r of every recipe, in the Steam Age, "
     "and a 5 long one grinds two and a half times as fast as the steel Steam Grinder on four fifths of the steam.\n\n"
     "If you only build one of these machines, build this one."),
    ("washer", 2, "Rinse and Repeat", 240, 192,
     "Crushed ore is filthy, and there is good metal in the dirt. The §6Alchemical Washer§r scrubs up to 24 ores at once behind "
     "its blue windows, and keeps what comes off.\n\n"
     "It needs water as well as steam: by pipe, by bucket, or from a fluid barrel named in §6Fluid from§r.\n\n"
     "A button in the menu switches between §6ore washing§r, which gives byproducts, and §6simple washing§r, which is much "
     "faster and does not."),
    ("separator", 3, "You Spin Me Round", 288, 192,
     "Some dusts are really two or three dusts that have not been introduced to a centrifuge yet.\n\n"
     "The §6Arcane Separator§r spins them apart. Many of its recipes have four, five or six outputs, which makes it the machine "
     "that gains the most from overclocking with magic.\n\n"
     "Some recipes give fluids or gases as well. Take those out by pipe, or name a fluid barrel in §6Fluid to§r."),
    ("squasher", 0, "Under Pressure", 336, 192,
     "Nine of something is untidy. One block of it is storage.\n\n"
     "The §6Runic Squasher§r runs every compressor recipe up to LV: ingots and gems into blocks, and the odd plant ball. "
     "The brass flanges on top are not only for show. They come down.\n\n"
     "Use the §6Take only§r places if you feed it from a mixed chest. A squasher will squash whatever it is given."),
    ("hammer", 4, "Hammer Time", 192, 240,
     "Ingots in, plates out, and your ears ringing: the forge hammer was never a subtle machine. This one is the same, eight to "
     "twenty-four times over.\n\n"
     "The §6Runic Forge Hammer§r swings its rune hammers between open arches, so you can see it work. It makes plates and long "
     "rods, and breaks stone into cobblestone, gravel and sand.\n\n"
     "The recipe asks for a whole anvil. It is going to need it."),
    ("fuser", 5, "Two Into One", 240, 240,
     "Bronze, red alloy, electrum, cupronickel: the Steam Age runs on two metals becoming one.\n\n"
     "The §6Arcane Alloy Fuser§r pours them together from a pair of crucibles. It is made to run from barrels, so one metal can "
     "fill at most two of its slots. A full barrel of copper will not keep the tin out.\n\n"
     "It also does everything else an alloy smelter does, such as casting with molds."),
    ("furnace", 6, "Smelt, Smoke, Blast", 288, 240,
     "The §6Arcane Furnace§r is a furnace, eight to twenty-four times over. It needs no coal, just steam.\n\n"
     "A button in its menu picks one of three ways to work. §6Smelt§r does everything a furnace does. §6Smoke§r cooks only food, "
     "and §6Blast§r smelts only what a blast furnace would.\n\n"
     "Several different items can wait in it at once, and it smelts them one kind after another."),
    ("mixer", 7, "Stir Crazy", 336, 240,
     "A bowl, a brass ring and something purple going round and round. The §6Arcane Mixer§r stirs dusts and fluids together, and "
     "it takes fluids straight from the pipe with no cells to fill.\n\n"
     "Some mixer recipes differ only in the §6programmed circuit§r they ask for. You choose the circuit's number in the menu, and "
     "no circuit item is needed.\n\n"
     "As in the Alloy Fuser, one item fills two slots at most, so there is always room for the rest of the recipe."),
]
for key, meta, title, x, y, text in STEAM:
    m(key, title, x, y, text + "\n\n[note]The optional task lists the smallest one, 3 long. It runs recipes up to LV.[/note]",
      it("steam_machine", meta), [have(it("steam_machine", meta)), shopping(*SMALLEST)], ["machines.pattern"],
      main=key == "macerator")

m("orechain", "From Rock to Riches", 240, 144,
  "A macerator, a washer and a separator in a row are more than three machines. They are an ore processing plant.\n\n"
  "1. The §6Macerator§r turns ore into crushed ore, with a byproduct.\n"
  "2. The §6Washer§r turns crushed ore into purified crushed ore, with another.\n"
  "3. The Macerator turns that into purified dust, with one more.\n"
  "4. The §6Separator§r spins the purified dust into clean dust, and there is one last byproduct.\n\n"
  "Link a barrel for each step and let the machines pass the ore along by tag. §6Items to§r takes several names, so each "
  "byproduct can have a barrel of its own.\n\n"
  "Take some purified crushed iron ore out of your new plant to finish this quest.",
  it("gt.metaitem.01", 6032, 1, "gregtech"), [have(it("gt.metaitem.01", 6032, 16, "gregtech"))],
  ["machines.macerator", "machines.washer", "machines.separator"], main=True)

m("byproducts", "The More the Merrier", 336, 144,
  "Magic does more for a steam machine than speed.\n\n"
  "On magical charge, the §6second, third and every further output§r of a recipe becomes more likely:\n\n"
  "- x2: 1.5 times as likely\n- x3: 2 times\n- x4: §63 times§r\n\n"
  "A 10% byproduct at x4 comes out 30% of the time, and anything over 33% becomes certain. A recipe never gives more than it "
  "lists, and its first output stays as it is.\n\n"
  "Hover over the arrow in a working machine's menu to see every chance as it is now.\n\n"
  "[note]x2 without magic is only faster. It costs a quarter more steam and gives no bonus.[/note]",
  it("steam_machine", 3), CHECK, ["machines.orechain", "machines.magic"], MAGIC, main=True)

m("long", "Seven Blocks of Trouble", 144, 240,
  "A machine doesn't have to stay small. Set §6Length to build§r to 7, carry the blocks, and press §6Build it§r.\n\n"
  "At 7 long a steam machine runs §624 recipes at once§r, three times as many as GregTech's steam multiblocks. A 7 long boiler "
  "makes 3,240 L of steam a tick.\n\n"
  "The optional task lists the blocks of a 7 long steam machine.\n\n"
  "[note]It costs less than three short ones and does the same work, because it needs only one controller and one pair of ends.[/note]",
  part(CASING), [{"type": "checkbox"}, shopping(part(CASING, 46), part(SHELL, 11), part(TANK, 3), part(CORE, 5))],
  ["machines.pattern"])

m("feeding", "Nobody Touches the Hatches", 144, 288,
  "There are none.\n\n"
  "Steam machines have six tags: §6Items from§r, §6Items to§r, §6Fluid from§r, §6Fluid to§r, §6Steam from§r and §6Magic from§r. "
  "Write §6Steam from§r once and the machine runs off the boiler's steam barrel wherever it is.\n\n"
  "If you prefer pipes, use any block and any kind: hoppers, Valier pipes and Conduits, GregTech pipes. Things to put in go to "
  "the inputs by themselves, and only finished goods come out.\n\n"
  "The six §6Take only§r places are a filter for pipes, hoppers and tags alike. The redstone button makes a machine wait for a "
  "signal, or for no signal.\n\n"
  "[note]GregTech pipes only join a finished machine. Lay them last.[/note]",
  it("conduit"), CHECK, ["machines.pattern"])

m("ae2", "Machines, Meet Network", 192, 288,
  "One day all of this will belong to an ME network. The machines are ready when you are.\n\n"
  "An §6ME Export Bus§r on any block feeds a machine, and an §6ME Import Bus§r takes what it makes. A fluid export bus brings "
  "steam and water. A fluid storage bus on an Arcane Boiler shows its whole steam tank in your terminal.\n\n"
  "The barrels work as well. A storage bus on a Barrel Controller, a Fluid Controller or an Essentia Controller gives the network "
  "everything behind it.",
  it("steam_machine", 1), CHECK, ["machines.feeding"], MACHINE)

m("workshop", "The Whole Workshop", 384, 216,
  "Squasher, macerator, washer, separator, hammer, fuser, furnace and mixer. Have all eight controllers at hand and you have "
  "retired every one of your old steam machines.\n\n"
  "It is a good time to look at the steam bill. A 5 long boiler makes 2,160 L a tick, and a 5 long macerator on ordinary ore uses "
  "about 80. There is room to grow.\n\n"
  "These machines won't be out of date once you have electricity, either. They still run every recipe up to LV, 24 at once, on "
  "magic you get for nothing.",
  it("steam_machine", 7), [have(*[it("steam_machine", k) for k in range(8)])],
  ["machines." + k for k, *_ in STEAM],
  [{"type": "choice", "items": [ingot(11300, 64), ingot(11301, 64), ingot(11305, 32), bag(2, 3)]}, coins("CoinTechnicianI", 10)],
  main=True)

# 2.20.0: the guide (hold G), and the 37 single block machines with their Voltage Cores

m("guide", "Hold That Thought", 0, 192,
  "You are standing in front of a heap of blocks, and you can't remember which one goes in the middle.\n\n"
  "Point at any Valier controller in your inventory or in NEI and §6hold G§r. The guide opens at that machine's page, with the "
  "whole structure in front of you:\n\n"
  "- Drag it to turn it around.\n"
  "- One slider takes it apart §6layer by layer§r. The other changes its §6length§r.\n"
  "- Point at a block to see what it is.\n"
  "- A table lists how many of each block you need at every length, and what may go where.\n\n"
  "The hologram projector works on Valier controllers as well. One in the stack shows it 3 long, and five show it 7 long.\n\n"
  "[note]Pipes and hoppers can use any block, so there is no place where a hatch has to go.[/note]",
  it("item.structurelib.constructableTrigger", 0, 1, "structurelib"), CHECK, ["machines.intro"])

LVMETALS = {"type": "choice", "items": [ingot(11305, 16), ingot(11035, 32), ingot(11057, 32), bag(4)]}  # steel, copper, tin
SOLO = [LVMETALS, coins("CoinTechnician", 75)]


def solo(n, count=1):
    return it("arcane_machine" + (f"_{n // 16 + 1}" if n >= 16 else ""), n % 16, count)


m("solo", "One Block Wonders", 0, 384,
  "The Low Voltage Age is thirty different grey boxes with thirty different fronts. Then comes Medium Voltage, and you build "
  "them all again.\n\n"
  "Valier's §6Arcane single block machines§r run the same GregTech recipes, and you build each one §6once§r:\n\n"
  "- They run §62 recipes at once§r, in 80% of the time and on 80% of the EU a tick.\n"
  "- A §6Voltage Core§r raises the machine you already have to MV, HV and beyond.\n"
  "- Every side takes and gives items and fluids. There is no output side to set.\n"
  "- Too high a voltage is refused. Nothing explodes.\n"
  "- They have the same §6Tags§r page, filter and magical overclock as the multiblocks.\n\n"
  "Each one is made from an LV hull, two basic circuits, brass plates, a §6Runic Brass Core§r and the parts of its trade. The "
  "quests around this one are in no order.",
  solo(12), [have(part(CORE, 1)), shopping({"id": "gregtech:gt.blockmachines", "damage": 11, "count": 1})],
  ["machines.core", "gtnh:88"], SOLO, main=True, tier="lv")

m("solo_power", "Plugged In, or Not", 48, 336,
  "Your new machines eat EU. They are also perfectly happy without it.\n\n"
  "- §6EU§r comes by GregTech cable on any side, or from the Valier Grid.\n"
  "- With no EU, a machine runs on §6magical charge§r alone. Each charge does the work of 32 EU.\n\n"
  "For the overclock you have two choices. §6x2§r without magic costs 2.5 times the EU a tick. With magic you can have §6x2, x3 "
  "or x4§r for no more EU a tick than before, and the byproducts become more likely too.\n\n"
  "[note]Better magic also saves some of the EU itself, up to 40%.[/note]",
  {"id": "minecraft:blaze_powder", "damage": 0}, CHECK, ["machines.solo", "machines.magic"], MAGIC, tier="lv")

m("solo_number", "No Circuit Required", 48, 432,
  "Every GregTech engineer has a drawer full of programmed circuits, and the one they need is never in it.\n\n"
  "An Arcane machine has a §6circuit button§r instead. Choose a number from 1 to 24 and it behaves as if that circuit were "
  "inside. You don't need the item, and it takes up no slot.\n\n"
  "Molds, shapes and lenses still go in like any other item. They are not used up, and pipes can bring them.",
  {"id": "gregtech:gt.integrated_circuit", "damage": 1}, CHECK, ["machines.solo"], SOLO, tier="lv")

SINGLE = [  # key, metadata, title, column, row, text
    ("bender", 0, "Bend, Don't Break", 0, 0,
     "Hammering plates by hand wastes your metal and all of your patience.\n\nThe §6Arcane Bending Machine§r makes one plate "
     "from one ingot, two sheets at a time. The circuit number decides the shape: plates, double plates, foils and more."),
    ("lathe", 2, "A Fair Turn", 1, 0,
     "Rods are half of every recipe, and filing them by hand is nobody's idea of an industrial age.\n\nThe §6Arcane Lathe§r turns "
     "ingots into rods and bolts into screws. It keeps the shavings as well, so take the small dust out along with the "
     "rods."),
    ("wiremill", 3, "Down to the Wire", 2, 0,
     "Cables, coils and circuits all begin as wire.\n\nThe §6Arcane Wiremill§r pulls an ingot into two wires, where the wire "
     "cutter gives you one. Set the circuit number for thicker wire or for fine wire."),
    ("cutter", 4, "The Cutting Edge", 3, 0,
     "A diamond saw blade goes a long way when it has something to cool it.\n\nThe §6Arcane Cutting Machine§r slices logs into "
     "planks, rods into bolts and boules into wafers. It needs water, distilled water or lubricant. §6Lubricant§r is by far the "
     "fastest, and you use the least of it."),
    ("extruder", 1, "Play-Doh Physics", 4, 0,
     "Push hot metal through a hole, and it comes out the shape of the hole. Civilisation has never found a better trick.\n\n"
     "The §6Arcane Extruder§r needs an §6extruder shape§r, which it doesn't use up. Many of its recipes want more than LV, so this "
     "is a good first home for a Voltage Core."),
    ("press", 5, "Pressing Matters", 5, 0,
     "Some things only fit together if you insist.\n\nThe §6Arcane Forming Press§r presses circuit parts and food into shape, "
     "with molds that are not used up. One item fills two slots at most, so a full barrel can't push the mold "
     "out."),
    ("hammer1", 31, "If I Had a Hammer", 6, 0,
     "The Runic Forge Hammer is a building. The §6Arcane Sledgehammer§r is the same idea for people with one spare block.\n\n"
     "It makes plates, long rods and gravel, and crushes ore without a macerator."),
    ("compressor", 21, "Peer Pressure", 7, 0,
     "Dust to blocks, plants to balls, and air to something you can put in a cell.\n\nThe §6Arcane Compressor§r runs everything the "
     "Runic Squasher does, and with a Voltage Core it goes past LV as well.\n\n[note]It can't do recipes that need a black "
     "hole. Neither can you, yet.[/note]"),
    ("macerator1", 20, "Dust to Dust", 0, 1,
     "GregTech keeps byproducts from you until the HV Macerator. We don't see why you should wait.\n\nThe §6Arcane Macerator§r "
     "in one block gives §6every output§r from the day you build it, at LV."),
    ("thermal", 6, "Spin Cycle, Hot", 1, 1,
     "Purified ore still has secrets, and heat is how you get them out.\n\nThe §6Arcane Thermal Centrifuge§r spins purified ore "
     "red hot, into centrifuged ore and now and then a byproduct. It is the slow step in most ore plants, so give it the overclock first."),
    ("magnet", 7, "Attractive Prospects", 2, 1,
     "Some dusts have a little iron, gold or neodymium in them. It comes out if you ask with a big enough magnet.\n\nThe "
     "§6Arcane Electromagnetic Separator§r takes purified dusts. Its byproducts have small chances, and that is just what a "
     "magical overclock is good for."),
    ("furnace1", 19, "The Last Furnace", 3, 1,
     "You have built a stone one, an iron one, a steam one and an electric one. Stop here.\n\nThe one-block §6Arcane Furnace§r "
     "smelts everything a furnace does. It takes only what smelts, so you can feed it from a mixed barrel."),
    ("alloy", 24, "Better Together", 4, 1,
     "Bronze was the easy one. Red alloy, blue alloy and electrum all want the same thing: two ingredients and some heat.\n\n"
     "The §6Arcane Alloy Smelter§r keeps room for both. One item fills two slots at most, however much of it you have."),
    ("arc", 10, "Sparks Will Fly", 5, 1,
     "Every machine you no longer need is a pile of ingots that hasn't been told yet.\n\nThe §6Arcane Arc Furnace§r melts hulls, "
     "pipes and tools back to metal, and with a little oxygen it makes §6annealed copper§r in seconds."),
    ("polarizer", 8, "Opposites Attract", 6, 1,
     "A motor is a magnet with ambitions, and motors are in everything.\n\nThe §6Arcane Polarizer§r magnetises rods of iron and "
     "steel, and later neodymium and samarium, without redstone."),
    ("recycler", 11, "Waste Not", 7, 1,
     "You have eleven thousand cobblestone. You were saving it for something.\n\nThe §6Arcane Recycler§r turns about one item in "
     "eight into §6scrap§r. Point its §6Items from§r tag at the barrel that is always full.\n\n[note]A few very cheap items "
     "give nothing at all, as in GregTech's own.[/note]"),
    ("mixer1", 23, "Shaken and Stirred", 0, 2,
     "For small batches, a whole mixing hall is a bit much.\n\nThe §6Arcane Mixer§r in one block stirs dusts and fluids "
     "together. When two recipes use the same things, the circuit number tells them apart."),
    ("reactor", 9, "Better Living Through Chemistry", 1, 2,
     "From here on, most of your problems are chemistry. So are most of your solutions.\n\nThe §6Arcane Chemical Reactor§r makes "
     "plastics, acids and everything else that is on fire. One fluid comes by pipe. If a recipe wants a second one, bring it in "
     "§6cells§r, and the empty cells come back out."),
    ("electrolyzer", 27, "Splitting Hairs", 2, 2,
     "Water is hydrogen and oxygen, holding hands. Clay is aluminium in disguise.\n\nThe §6Arcane Electrolyzer§r pulls them "
     "apart. Set to §6Fluids by pipe§r, the gases come straight out by pipe or tag, and you don't need a stack "
     "of empty cells. A few recipes give three gases or more. Those want the §6Fluids in cells§r setting."),
    ("centrifuge", 28, "Round and Round Again", 3, 2,
     "The Arcane Separator does this on steam, twenty-four at a time. This one fits in a corner.\n\nThe §6Arcane Centrifuge§r "
     "spins dusts into up to six others, and gases into lighter gases. A button in its menu chooses whether fluids "
     "come out by pipe or in cells."),
    ("extractor", 22, "Extraction Point", 4, 2,
     "Rubber from resin was how it all started.\n\nThe §6Arcane Extractor§r is two machines in one block. A button in its menu "
     "switches between §6Extract§r and §6Fluid extraction§r, which melts glass, metals and dusts into fluid."),
    ("bath", 25, "Bath Time", 5, 2,
     "Paper, wood pulp, hot ingots and crushed ore. There is hardly a thing that isn't improved by a good soak.\n\nThe §6Arcane "
     "Chemical Bath§r runs on whatever you pour in it: water, chlorine, mercury or sodium persulfate, for different byproducts "
     "from the same ore."),
    ("autoclave", 17, "Crystal Clear", 6, 2,
     "Dust to crystals, with a little water and a lot of patience.\n\nThe §6Arcane Autoclave§r grows gems and quartz. With "
     "§6distilled water§r it nearly always works. With plain water, not so often."),
    ("distillery", 26, "Moonshine Ministry", 7, 2,
     "Every engineer has a still. Yours has a permit.\n\nThe §6Arcane Distillery§r takes one fluid and gives you one part of it "
     "at a time. The circuit number chooses which part. It is how you begin with distilled water and oil."),
    ("brewer", 34, "Trouble Brewing", 0, 3,
     "§6Lubricant§r from redstone or talc, and biomass from anything green. Your cutting machine will thank you for the first.\n\n"
     "The §6Arcane Brewer§r keeps room for both the plant and the fluid, so it runs nicely from two barrels."),
    ("fermenter", 33, "A Little Culture", 1, 3,
     "Leave it alone for long enough, and biomass becomes fuel.\n\nThe §6Arcane Fermenter§r works with fluids only, and it is "
     "slow by nature. Give it an overclock early."),
    ("heater", 29, "Hot Stuff", 2, 3,
     "Some recipes don't want water. They want hot water.\n\nThe §6Arcane Fluid Heater§r warms fluids for the recipes that ask "
     "for them. Set the circuit number when a fluid can become two different things."),
    ("cooler", 30, "Chill Out", 3, 3,
     "Molten metal is only an ingot that hasn't made up its mind.\n\nThe §6Arcane Fluid Cooler§r pours fluids into a §6mold§r and "
     "gives you plates, ingots, gears and more. The mold is not used up."),
    ("canner", 15, "Yes You Can", 4, 3,
     "Batteries, cells and lunch. All of them need something put into something else.\n\nThe §6Arcane Canner§r fills and empties "
     "containers, for items and for fluids."),
    ("assembler", 12, "Some Assembly Required", 5, 3,
     "If you build a single machine from this page, build this one.\n\nThe §6Arcane Assembler§r makes hulls, pumps, motors and "
     "nearly every part of nearly every other machine. It takes a fluid as well, and one item never fills more than one slot, so "
     "recipes of many parts always fit.\n\nPut its number in with the circuit button and leave your circuits in the drawer."),
    ("circuit", 13, "Board Meeting", 6, 3,
     "Circuits are made of boards, chips and swearing. This machine takes care of the boards and chips.\n\nThe §6Arcane Circuit "
     "Assembler§r needs molten solder. Soldering alloy goes further than tin, and tin goes further than lead."),
    ("engraver", 14, "Laser Focus", 7, 3,
     "Wafers become chips when you shine the right colour at them for long enough.\n\nThe §6Arcane Laser Engraver§r takes a "
     "§6lens§r that is not used up. The better chips need a §6cleanroom§r, and the machine works in GregTech's just as GregTech's "
     "own do."),
    ("printer", 32, "Copy That", 0, 4,
     "It prints things. Some of them are even books.\n\nThe §6Arcane 3D Printer§r prints pages, maps and punch cards with squid ink, as GregTech's "
     "printer does."),
    ("packager", 16, "Pack It In", 1, 4,
     "Tiny dust to dust, nuggets to ingots, ingots to blocks.\n\nThe §6Arcane Packaging Unit§r has a button with three settings: "
     "§6Pack§r for GregTech's own packaging recipes, and §62x2§r and §63x3 crafting§r for everything else. The schematics are "
     "built in."),
    ("unpackager", 18, "Unboxing Video", 2, 4,
     "What was packed can be unpacked, and no one will ask you to like and subscribe.\n\nThe §6Arcane Unpackager§r takes "
     "wrapped goods, crates and dusts apart again."),
]
# 2.21.0: the 14 with work of their own
WORKS = [  # key, metadata, tier, title, x, y, text, asked for before it
    ("roller", 37, "lv", "How We Roll", 3, 4,
     "Railways are nine parts rolled steel and one part patience.\n\nThe §6Arcane Rolling Machine§r runs Railcraft's rolling "
     "recipes: rails, plates and rebar. Put what you want in its §6Make§r row, or leave the row empty and it rolls whatever it has the parts "
     "for.", ()),
    ("plater", 38, "lv", "Rubber Side Down", 4, 4,
     "A bare wire is a cable that wants to meet you in person.\n\nThe §6Arcane Plating Machine§r covers wires in molten rubber, and in the "
     "better plastics that come later. It uses the same recipes as GregTech's cable machines.", ()),
    ("molder", 39, "lv", "Shape Up", 5, 4,
     "You own nineteen extruder shapes. You can find four.\n\nThe §6Arcane Material Press§r runs the extruder's recipes with "
     "§6no shape at all§r. Put the thing you want in its §6Make§r row. It takes only the metal for that, so it can share a barrel "
     "with everything else.", ("machines.solo_extruder",)),
    ("worktable", 40, "lv", "Idle Hands", 6, 4,
     "Nine slots. You have clicked them a hundred thousand times.\n\nThe §6Arcane Worktable§r crafts for you. Put up to six things in its "
     "§6Make§r row, and it makes the first one it has the parts for. So put parts first, and what is made of them after.\n\n"
     "Tools stay in it and wear down as they would in your hands. Empty buckets come back out.", ()),
    ("charger", 49, "lv", "Take Charge", 7, 4,
     "Batteries, drills, jetpacks, and a wand that has been empty since Tuesday.\n\nThe §6Arcane Charger§r fills anything that holds "
     "power, one after the other, and sends the full ones on by pipe or tag. §6Wands§r it fills with vis, out of magical charge.", ()),
    ("station", 50, "lv", "Percussive Maintenance", 0, 5,
     "Your wrench is one good knock away from being two halves of a wrench.\n\nThe §6Arcane Maintenance Station§r repairs tools and "
     "armour for 200 EU a point. Put them in, or just walk past: it takes care of what you §6wear§r and what is on your "
     "§6hotbar§r within 8 blocks. Each tier of Voltage Core adds 2 blocks.\n\n[note]Tinkers' tools, powered tools and "
     "turbine rotors are not its line of work.[/note]", ()),
    ("apiary", 43, "lv", "To Bee or Not to Bee", 1, 5,
     "Your bees don't like the rain. Or the night. Or the desert, or those flowers.\n\nThe §6Arcane Apiary§r doesn't ask them. Put in a "
     "princess and a drone, and it runs the queen's whole life as one job. Set to §6Keep breeding§r, it puts the new princess and a drone "
     "back in by itself.\n\n[note]Mutations keep the chances they have in an apiary. For breeding you can plan, there are fairies.[/note]", ()),
    ("transposer", 45, "lv", "Essential Services", 2, 5,
     "An alchemical furnace loses some of what it burns. You have been breathing it in.\n\nThe §6Arcane Essentia Transposer§r breaks an "
     "item into §6all§r of its essentia. Name your §6Essentia Barrels§r in its tag, and each aspect finds the barrel that holds it already. "
     "Jars beside it and essentia tubes work too.", ()),
    ("infuser", 46, "mv", "No Altar Required", 3, 5,
     "Twelve pedestals, four candles, and a bolt of flux through your best chestplate.\n\nThe §6Arcane Infuser§r does infusions in one "
     "block, and §6nothing goes wrong§r. Choose what to make, name the barrels its essentia is in, and bring the parts. If there are more than nine, name their barrels as well.\n\n"
     "- You must have done the research yourself.\n- It takes exactly the essentia of the recipe.\n"
     "- Unstable infusions need a better §6Voltage Core§r.", ("machines.solo_transposer",)),
    ("analyzer", 47, "mv", "Scan Artist", 4, 5,
     "What is this made of? Whose bee is that? Where is the oil?\n\nThe §6Arcane Analyzer§r answers all three. It scans elements to data "
     "orbs, copies orbs and data sticks, and reads bees, trees, plants and prospecting data. Living things want a little honey first.", ()),
    ("algae", 42, "mv", "Pond Life", 5, 5,
     "It's green, it's slimy, and half of chemistry is made of it.\n\nThe §6Arcane Algae Reactor§r grows algae on §6power alone§r. Give it "
     "§6compost§r, and the next harvest is as good as one tier up.", ()),
    ("regulator", 44, "mv", "Goldilocks", 6, 5,
     "Too hot, and it warps. Too cold, and it cracks. Machines are as fussy as bears.\n\nEvery Valier machine that touches an "
     "§6Arcane Temperature Regulator§r works §620% faster§r, and up to 50% when you overclock it with magic. Put it in the middle: it has six "
     "sides. Multiblocks count too.", ()),
    ("vat", 41, "hv", "Cultural Exchange", 7, 5,
     "Somewhere in this jar are nine billion workers, and none of them has asked for a day off.\n\nThe §6Arcane Bacterial Vat§r runs "
     "GregTech's vat recipes in one block, §6up to 100 times at once§r. The culture stays in it. Its Voltage Core counts as the glass, and where a "
     "recipe wants radiation it takes §6magical charge§r.", ("machines.core_mv",)),
]
for key, meta, tier, title, col, row, text, before in WORKS:
    m("solo_" + key, title, 96 + 40 * col, 336 + 40 * row, text + steps(HOWTO.pop(key)), solo(meta), [have(solo(meta))], ["machines.solo", *before], SOLO, tier=tier)

for key, meta, title, col, row, text in SINGLE:
    m("solo_" + key, title, 96 + 40 * col, 336 + 40 * row, text + steps(HOWTO.pop(key)), solo(meta), [have(solo(meta))], ["machines.solo"], SOLO,
      main=key == "assembler", tier="lv")

CORES = [
    (2, "mv", "Medium Rare Voltage", 5, 25, bag(5),
     "New voltage, new machines. That is how it has always been, and it has always been a pain.\n\n"
     "This is the last time you will think about it. Hold a §6Voltage Core§r and right-click any Arcane machine. That machine is "
     "now MV and runs §63 recipes at once§r. It keeps its tags, its filter and whatever is in it.\n\n"
     "Put in a better core later, and the old one comes back to you for the next machine.\n\n"
     "[note]Give it a cable of its new voltage. It still works on a lower one, but slowly.[/note]"),
    (3, "hv", "High Hopes", 0, 5, bag(6),
     "An HV core runs §64 recipes at once§r. At this voltage most LV recipes are over before you have closed the menu.\n\n"
     "The machine makes room before it makes speed: it runs as many recipes together as two amps allow, and only then overclocks "
     "them. That way you waste no EU."),
    (4, "ev", "Extremely Useful", 0, 5, bag(7),
     "Titanium, oil and a cleanroom. An EV core runs §65 recipes at once§r and does all of them in the same block you crafted back "
     "in LV.\n\nWithout magic, that is. With it you are up to four times ahead of that."),
    (5, "iv", "Insanely Convenient", 0, 5, bag(8),
     "§66 recipes at once§r. GTNH gives you other multiblocks by now, and they are good. An IV core in a machine you already have "
     "is still the quickest way to a new line that works today."),
    (6, "luv", "All You Need Is LuV", 0, 5, bag(41),
     "§67 recipes at once§r. Fusion on the horizon, and your little violet box still keeps up.\n\n"
     "Voltage Cores go on up to §6UMV§r, each one for one more recipe at a time. There are no more quests for them. By then you "
     "won't need us to tell you."),
]
before = "machines.solo"
for i, (t, tier, title, _, _, prize, text) in enumerate(CORES):
    key = f"core_{tier}"
    m(key, title, 48 * i, 576, text, it("voltage_core", t), [have(it("voltage_core", t))],
      [before, TIER[tier][0]] if i else ["machines.solo", TIER[tier][0]],
      [{"type": "item", "items": [prize]}, coins("CoinTechnicianI", 5 + 5 * i)], main=i == 0, tier=tier)
    before = "machines." + key

m("solo_clean", "Spotless", 240, 576,
  "Some recipes are fussy. They want a room with no dust in it, or no gravity.\n\n"
  "Arcane machines follow the same rules as GregTech's. Put one inside a working §6cleanroom§r and it does cleanroom recipes. Take "
  "it to a §6space station§r and it does low gravity recipes. If a recipe needs either, the menu says so, and nothing is lost.\n\n"
  "[note]Tags reach through cleanroom walls, so you need fewer holes in them.[/note]",
  solo(14), CHECK, ["machines.solo_engraver", "machines.core_mv"], SOLO, tier="hv")

m("solo_freezer", "Cold Snap", 288, 576,
  "GregTech's Vacuum Freezer is a room. This is the same cold in a jar.\n\n"
  "The §6Arcane Void Freezer§r cools hot ingots and turns gases to liquid. Its recipe takes a real Vacuum Freezer controller, "
  "because the cold has to come from somewhere.\n\n[note]Most of its recipes want MV or more. Give it a Voltage Core.[/note]" + steps(FREEZER),
  solo(35), [have(solo(35))], ["machines.core_mv", "gtnh:160"], SOLO, tier="hv")

m("solo_implosion", "Quiet Explosions", 336, 576,
  "Industrial diamonds are made by putting dust next to dynamite. The neighbours have complained.\n\n"
  "The §6Arcane Void Compressor§r runs the Implosion Compressor's recipes inside a very small nothing. It still wants the "
  "explosives. You just won't hear them.\n\nIts recipe takes GregTech's own controller." + steps(IMPLOSION),
  solo(36), [have(solo(36))], ["machines.core_mv", "gtnh:160"], SOLO, tier="hv")

m("solo_replicator", "Ctrl+C, Ctrl+V", 384, 576,
  "Matter is only information that takes up room. This machine deals with the second half.\n\n"
  "The §6Arcane Replicator§r makes an element out of §6UU-Matter§r. It wants a data orb with that element on it, which your "
  "§6Arcane Analyzer§r writes. The orb is not used up." + steps(REPLICATOR),
  solo(48), [have(solo(48))], ["machines.core_mv", "machines.solo_analyzer"], SOLO, tier="ev")

m("solo_all", "Gotta Craft 'Em All", 432, 576,
  "Fifty-one machines. One block each, and not one of them ever has to be built again.\n\n"
  "This quest wants to see §6ten§r of the ones a factory leans on the most. Bring them all at the same time. You can put them back "
  "where they were straight after.",
  solo(12), [have(*[solo(n) for n in (0, 2, 3, 4, 9, 12, 13, 20, 27, 28)])],
  ["machines.solo_" + k for k in ("bender", "lathe", "wiremill", "cutter", "reactor", "assembler", "circuit", "macerator1", "electrolyzer",
                                  "centrifuge")],
  [{"type": "choice", "items": [ingot(11305, 64), ingot(11019, 32), bag(5, 3)]}, coins("CoinTechnicianI", 15)], main=True, tier="mv")

# ---------------------------------------------------------------- 2.22.0: the large machines

GRANDS = list(WORDS)


def grand(n, count=1):
    return it("grand_machine" + (f"_{n // 16 + 1}" if n >= 16 else ""), n % 16, count)


def gpart(kind, n=1):
    return it("grand_part", kind, n)


def grand_blocks():
    """{id: how many of each of the five blocks}, from the layouts the game builds by."""
    import re
    src = (HERE.parent / "src/main/java/com/valier/tweaks/machine/GrandLayouts.java").read_text(encoding="utf-8")
    return {i: [l.count(c) for c in "BFGKH"] for i, l in re.findall(r'case "([a-z_]+)":\s+return "([^"]+)";', src)}


GY = 672
GRAND_PAY = {"mv": (ingot(11019, 16), "CoinTechnicianI", 5), "hv": (ingot(11306, 16), "CoinTechnicianI", 10), "ev": (ingot(11028, 16), "CoinTechnicianI", 15),
             "iv": (ingot(11316, 16), "CoinTechnicianII", 5), "luv": (ingot(11084, 8), "CoinTechnicianII", 10), "uv": (ingot(11129, 4), "CoinTechnicianII", 20)}


def gpay(tier):
    i, c, n = GRAND_PAY[tier]
    return [{"type": "choice", "items": [i, ingot(11305, 32), bag(TIER[tier][2])]}, coins(c, n)]


m("grand", "Think Bigger", 0, GY,
  "Your single blocks do two or three things at a time. That was plenty for a while.\n\n"
  "The §6large machines§r do dozens, then hundreds. There are 24 of them. They run on EU, on magic, or on both. GregTech's "
  "multiblocks of the same trade ask for hatches, mufflers, coils and a wrench. These don't."
  + steps(["Point at any large controller in NEI and *hold G*. The guide shows the whole machine, layer by layer, and names every block.",
           "Every one of them is built of the same *five blocks*. The next quests make those.",
           "Place the controller with its front towards you. Right-click it: the menu lists what is missing and outlines it in the world.",
           "Carry the blocks and press *Build it*. It places them for you.",
           "Bring EU, items and fluids to *any block* of it. Or write barrel names on its *Tags* page and use no pipes at all."], "How they work")
  + "\n\n[note]Each has one size. A Voltage Core makes it stronger, not longer.[/note]",
  grand(0), CHECK, ["machines.core_mv", "machines.guide"], SOLO, main=True, tier="mv")

m("grand_blocks", "Five Easy Pieces", 48, GY,
  "Every large machine is a different puzzle of the same five pieces. Take one down, and you have the pieces for the next."
  + steps(["*Arcane Machine Casing*: the floor. You need 17 to 30 of these for each machine.",
           "*Reinforced Brass Frame*: posts and arches.",
           "*Arcane Sight Frame*: glass, where you see the work.",
           "*Spindle Housing*: round the parts that move. A Runic Brass Core goes in it.",
           "*Service Casing*: two for each machine, at the back."], "What they are")
  + "\n\nThe assembler makes them for half the steel. Set your §6Arcane Assembler§r on it, and let the blocks pile up in a barrel.",
  gpart(0), [have(gpart(0, 20)), shopping(gpart(1, 16), gpart(2, 16), gpart(3, 16), gpart(4, 2))], ["machines.grand"], SOLO, main=True, tier="mv")

m("grand_hatches", "No Hatch Required", 48, GY + 40,
  "GregTech has taught you to look for the hatch. You may stop now.\n\nEvery block of a large machine takes and gives everything. A hatch is for "
  "the one time you want a wall to say no."
  + steps(["A hatch goes in the place of one of the two *Service Casings*. Nowhere else.",
           "*Item* and *Fluid Hatches* let one kind through, one way. Useful when an import bus takes back what an export bus just put in.",
           "An *Energy Hatch* adds 16 A. That is the one worth building: more amps, more recipes at once at full speed.",
           "An *Essentia Hatch* is for a tube that must not touch anything else.",
           "A *Maintenance Hatch* gives a redstone signal while the machine is stuck. Put a lamp on it. There is no maintenance."], "Which one and why"),
  it("grand_hatch", 5), [have(it("grand_hatch", 5))], ["machines.grand_blocks"], SOLO, tier="mv")

m("grand_power", "Sixteen Amps", 96, GY + 40,
  "A bigger core makes it do more at once, and more at once eats more power. Here is how to feed it."
  + steps(["As crafted, a large machine is *LV*. Right-click it with a *Voltage Core* and it is as good as that core.",
           "It takes *16 A* of its voltage, and 16 more for each Energy Hatch. A 16x cable on any block does it, and so does a Grid Point beside it.",
           "It first runs as many recipes as the power allows. Only when there is some left does it make them faster.",
           "Too little power? It runs fewer recipes and doesn't stop.",
           "Magic for the overclock: x2 without magic costs 2.5 times the EU. With magic x2, x3 and x4 cost none, and small chances get 1.5, 2 and 3 times as good."], "Power and overclock"),
  it("voltage_core", 2), CHECK, ["machines.grand_blocks", "machines.magic"], MAGIC, tier="mv")

assert len(GRANDS) == 24
for i, (key, blocks) in enumerate(zip(GRANDS, map(grand_blocks().get, GRANDS))):
    tier, title, why, how, wrong = WORDS[key]
    needs = ["machines.grand_blocks"]
    if tier in ("hv", "ev", "iv", "luv"):
        needs.append("machines.core_" + tier)
    elif tier == "uv":
        needs.append(TIER["uv"][0])
    m("grand_" + key, title, 144 + 48 * (i % 8), GY + 48 * (i // 8), gold(why) + steps(how) + trouble(wrong)
      + "\n\n[note]Hold G on the controller for its layers. The optional task lists its blocks.[/note]",
      grand(i), [have(grand(i)), shopping(*[gpart(k, n) for k, n in enumerate(blocks) if n])], needs, gpay(tier), tier=tier)

m("grand_line", "The Whole Nine Yards", 528, GY + 48,
  "Each of these is good. In a row, they are a factory."
  + steps(["*Oil*: Fluid Drilling Station, Prismatic Fractionator, Neutralization Basin. Crude oil to plastic with three machines.",
           "*Metal*: blast furnace, Cryogenic Condenser, Fluid Shaper on Melt, Solidification Chamber. Hot ingots to finished parts.",
           "*Wafers*: cutting machine, Laser Engraver, Arcane Cleanroom beside them, and your circuit assembler last.",
           "*Ore*: Ore Drilling Rig, Alchemical Washer, thermal centrifuge, Vacuum Sifter for the gems.",
           "Join them by *tag*: what one sends to a barrel, the next takes from it. Nothing has to stand side by side."], "Four lines to build")
  + "\n\nTick this off when your first line runs by itself.",
  grand(6), CHECK, ["machines.grand_arcane_fluid_drilling_station", "machines.grand_prismatic_fractionator", "machines.grand_arcane_neutralization_basin",
                    "machines.grand_runic_cryogenic_condenser", "machines.grand_runic_laser_engraver", "machines.grand_thaumic_ore_drilling_rig"],
  gpay("ev"), main=True, tier="ev")

LINES["lines"].append({
    "key": "valiermachines",
    "name": "Valier Machines",
    "desc": "Valier's own multiblocks: the Arcane Boiler, eight steam machines, 51 machines in one block, 24 large machines, and the magic that drives them.",
    "icon": it("arcane_boiler"),
    "visibility": "UNLOCKED",
    "after": "Valier Logistics",
})
(HERE / "lines.json").write_text(json.dumps(LINES, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
(HERE / "machines.json").write_text(
    json.dumps({"line": "valiermachines", "quests": QUESTS}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(len(QUESTS), "machine quests")
assert not STEAMHOW, "how-to texts without a quest: " + ", ".join(STEAMHOW)
