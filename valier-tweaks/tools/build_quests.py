"""Builds Valier Tweaks' BetterQuesting quest line (Valier Logistics) from the specs in quests/.

Reads quests/lines.json and every other quests/*.json (one chapter each), validates them, and writes
BetterQuesting 3.8.94-GTNH DefaultQuests files to build/quests/:

  DefaultQuests/QuestLines/<Line16>-<id>/QuestLine.json   the line, plus one entry file per quest (position, size)
  DefaultQuests/Quests/<Line16>-<id>/<Quest16>-<id>.json  one file per quest
  QuestLinesOrder.add.txt                                 the order line(s) to insert into QuestLinesOrder.txt
  keys.json                                               quest key -> UUID
  manifest.json                                           what tools/install_quests.py needs
  bundle.json                                             the whole line in BetterQuesting's live-database form, also
                                                          written to src/main/resources/assets/valiertweaks/quests/ so
                                                          the mod can add its quest line itself at server start

Ids are fixed: uuid5(NAMESPACE_URL, "valiertweaks:quest:<key>") and "valiertweaks:questline:<key>", so rebuilding never
changes them and players keep their progress. With GTNH's own DefaultQuests as a reference (the test server's, found
automatically), it also checks every gtnh:N prerequisite exists and compares our files' structure with GTNH's, key for
key.

Python 3, standard library only:
  python -I tools/build_quests.py [--reference <DefaultQuests>|none] [--out <dir>] [--quests <spec dir>]
Exits 1 on any error (nothing is written then); warnings (other mods' item ids, pending items) don't stop it.
"""

import argparse
import base64
import hashlib
import collections
import json
import re
import shutil
import struct
import sys
import uuid
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
QUESTS = REPO / "quests"
OUT = REPO / "build" / "quests"
SRC = REPO / "src" / "main" / "java" / "com" / "valier" / "tweaks"
DEFAULT_REFERENCE = REPO.parent.parent / "test-server" / "config" / "betterquesting" / "DefaultQuests"
RESOURCE_BUNDLE = REPO / "src" / "main" / "resources" / "assets" / "valiertweaks" / "quests" / "bundle.json"
BUNDLE_FORMAT = "valiertweaks-quests-1"

MODID = "valiertweaks"
FOREIGN_MODS = ("gregtech", "minecraft", "enhancedlootbags", "dreamcraft", "bartworks", "appliedenergistics2")
NAME_MAX = 16  # BetterQuesting's FILE_NAME_MAX_LENGTH
VISIBILITIES = {"NORMAL", "CHAIN", "UNLOCKED", "SECRET", "HIDDEN"}
LOGICS = {"AND", "OR", "XOR", "NAND", "NOR", "XNOR"}
PREREQ_TYPES = {"normal": None, "beside": None, "implicit": 1, "hidden": 2}  # beside: from tools/quest_layout.py

SELF_CHECK_KEY = "test.quest"
SELF_CHECK_UUID = "0964dcb2-dcb3-5831-9e1c-ba5e6fe50dde"
# GTNH file-name suffixes and the ids inside those files: a legacy quest and a random-UUID line
SELF_CHECK_SUFFIXES = {
    "AAAAAAAAAAAAAAAAAAAAWA==": (0, 88),
    "bAal8kZ3R8eRTwaHgbYkKA==": (7784091465939371975, -7976149235983309784),
}


class Problems:
    def __init__(self):
        self.errors, self.warnings = [], []

    def error(self, msg):
        self.errors.append(msg)

    def warn(self, msg):
        self.warnings.append(msg)


# ---------------------------------------------------------------- ids


def quest_uuid(key):
    return uuid.uuid5(uuid.NAMESPACE_URL, "valiertweaks:quest:" + key)


def line_uuid(key):
    return uuid.uuid5(uuid.NAMESPACE_URL, "valiertweaks:questline:" + key)


def halves(u):
    """The UUID's high and low 64 bits as signed longs (Java's getMost/LeastSignificantBits)."""
    return struct.unpack(">qq", u.bytes)


def encode_id(high, low):
    """BetterQuesting's UuidConverter.encodeUuid: URL-safe base64 of high then low, big-endian, padding kept."""
    return base64.urlsafe_b64encode(struct.pack(">qq", high, low)).decode("ascii")


def decode_id(text):
    return struct.unpack(">qq", base64.urlsafe_b64decode(text))


def legacy(n):
    """GTNH's old quests: UUID(0, N)."""
    return (0, n)


def gtnh_ids_of(target):
    """(high, low) of a GTNH prerequisite: "gtnh:N" (an old quest, UUID(0, N)) or "gtnh:<uuid>" (the newer
    tiers, UEV on), else None."""
    m = re.fullmatch(r"gtnh:(\d+)", target)
    if m:
        return legacy(int(m.group(1)))
    m = re.fullmatch(r"gtnh:([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})", target)
    if m:
        return halves(uuid.UUID(m.group(1)))
    return None


def file_prefix(name):
    """GTNH's file-name prefix: formatting codes stripped, then the first 16 of [a-zA-Z0-9]."""
    plain = re.sub(r"(?i)§[0-9a-fk-or]", "", name)
    return re.sub(r"[^a-zA-Z0-9]", "", plain)[:NAME_MAX]


def self_check(problems):
    u = quest_uuid(SELF_CHECK_KEY)
    ok = str(u) == SELF_CHECK_UUID
    print(f"self-check: uuid of quest key {SELF_CHECK_KEY!r} = {u} ({'OK' if ok else 'WRONG, expected ' + SELF_CHECK_UUID})")
    if not ok:
        problems.error("UUID self-check failed")
    for text, want in SELF_CHECK_SUFFIXES.items():
        got = decode_id(text)
        back = encode_id(*got)
        ok = got == want and back == text
        print(f"self-check: decode {text} -> high {got[0]}, low {got[1]}; re-encoded {back} ({'OK' if ok else 'WRONG'})")
        if not ok:
            problems.error(f"id encoding self-check failed for {text}")


# ---------------------------------------------------------------- registry names from the Java sources


def _calls(text, name):
    """Yield the argument text of every call `name(...)` (balanced brackets, strings skipped). A dotted name may be
    split over lines, as spotless formats long calls ("GameRegistry\\n    .registerBlock(")."""
    pattern = r"\s*\.\s*".join(re.escape(part) for part in name.split("."))
    for m in re.finditer(r"(?<![\w.])" + pattern + r"\s*\(", text):
        i, depth, start = m.end(), 1, m.end()
        while i < len(text) and depth:
            c = text[i]
            if c in "\"'":
                q, i = c, i + 1
                while i < len(text) and text[i] != q:
                    i += 2 if text[i] == "\\" else 1
            elif c == "(":
                depth += 1
            elif c == ")":
                depth -= 1
            i += 1
        yield text[start:i - 1]


def _literals(text):
    return re.findall(r'"((?:[^"\\]|\\.)*)"', text)


def _class_source(qualified):
    """(source text, simple name) of a class or nested class (com.x.Outer.Inner -> Outer.java's text, "Inner")."""
    parts = qualified.split(".")
    for part in parts:
        if part[:1].isupper():
            found = list(SRC.rglob(part + ".java"))
            if found:
                return found[0].read_text(encoding="utf-8"), parts[-1]
    return None, parts[-1]


def _name_from_class(expr):
    """(registry name, class source) for `new X()` or `X.factory()` with no string argument, from X's source."""
    m = re.search(r"new\s+([\w.]+)\s*\(\s*\)", expr)
    factory = None
    if not m:
        m = re.search(r"([\w.]+)\.(\w+)\s*\(\s*\)", expr)
        if not m:
            return None, None
        factory = m.group(2)
    src, simple = _class_source(m.group(1))
    if src is None:
        return None, None
    if factory:
        fm = re.search(r"\b" + re.escape(factory) + r"\s*\(\s*\)\s*\{(.*?)\n\s*\}", src, re.S)
        lits = _literals(fm.group(1)) if fm else []
        return (lits[0] if lits else None), src
    cm = re.search(r"(?<!new )(?:public\s+|protected\s+|private\s+)?\b" + re.escape(simple)
                   + r"\s*\(\s*\)\s*\{(.*?)\n\s*\}", src, re.S)
    if not cm:
        return None, src
    body = cm.group(1)
    for setter in ("setUnlocalizedName", "setBlockName", "super"):
        for args in _calls(body, setter):
            lits = _literals(args)
            if lits:
                return lits[0], src
    return None, src


def _name_from_args(expr, text):
    """Registry name for registrations _name_from_class can't read: `new X(args)` (the class's setUnlocalizedName or
    setBlockName literal, or `"valiermagic." + NAMES[kind]` with an int argument, following `extends`), or a variable
    built above in the same file (`v = new X("name", ...)`)."""
    v = re.fullmatch(r"\s*(\w+)\s*(?:,\s*null\s*)?", expr)
    if v:
        m = re.search(r"\b" + re.escape(v.group(1)) + r"\s*=\s*new\s+([\w.]+)\s*\(", text)
        if m:
            depth, i = 1, m.end()
            while i < len(text) and depth:
                depth += {"(": 1, ")": -1}.get(text[i], 0)
                i += 1
            args = text[m.end():i - 1]
            lits = _literals(args)
            if lits:
                return lits[0], None
            # built with no name of its own (new X()): the class says it
            if not args.strip():
                name, src = _name_from_class("new " + m.group(1) + "()")
                if name is not None:
                    return name, src
            return _name_from_args("new " + m.group(1) + "(" + args + ")", text)
        return None, None
    m = re.search(r"new\s+([\w.]+)\s*\((.*)\)", expr, re.S)
    if not m:
        return None, None
    cls, arg = m.group(1), m.group(2).strip()
    for _ in range(4):  # the class, then what it extends
        src, simple = _class_source(cls)
        if src is None:
            return None, None
        for setter in ("setUnlocalizedName", "setBlockName"):
            for args in _calls(src, setter):
                lits = _literals(args)
                if len(lits) == 1 and "+" not in args:
                    return lits[0], src
                # a boolean argument choosing the name: setUnlocalizedName(raw ? "a" : "b") with new X(true|false)
                tern = re.fullmatch(r'\s*\w+\s*\?\s*"([^"]*)"\s*:\s*"([^"]*)"\s*', args)
                if tern:
                    if arg in ("true", "false"):
                        return tern.group(1 if arg == "true" else 2), src
                    return [tern.group(1), tern.group(2)], src
                if re.search(r"\+\s*NAMES\s*\[", args):
                    nm = re.search(r"String\[\]\s+NAMES\s*=\s*\{([^}]*)\}", src)
                    names = _literals(nm.group(1)) if nm else []
                    prefix = lits[0] if lits else ""
                    if re.fullmatch(r"\d+", arg) and int(arg) < len(names):
                        return prefix + names[int(arg)], src
                    # new X(k) in a loop: for (int k = a; k < b; k++)
                    loop = re.search(r"for\s*\(\s*int\s+" + re.escape(arg) + r"\s*=\s*(\d+)\s*;\s*" + re.escape(arg)
                                     + r"\s*<\s*(\d+)\s*;", text)
                    if loop:
                        return [prefix + n for n in names[int(loop.group(1)):int(loop.group(2))]], src
        ext = re.search(r"class\s+" + re.escape(simple) + r"\b[^{]*?\bextends\s+([\w.]+)", src)
        if not ext:
            return None, src
        cls = ext.group(1)
    return None, None


def _crafted(src):
    """Damage values from a class's `int[] CRAFTED = { ... }` (the subtypes it makes), or None."""
    m = re.search(r"int\[\]\s+CRAFTED\s*=\s*\{([^}]*)\}", src or "")
    return {int(v) for v in re.findall(r"\d+", m.group(1))} if m else None


def known_names(problems):
    """{registry name: damage values it makes, or None for any} of every Valier Tweaks block and item, read from
    ModBlocks.java (GameRegistry.registerBlock/registerItem with a literal name, and the grid(kind, "name") helper).
    Damage values are checked at run time by the quests self-test (every quest item must exist there)."""
    mod_blocks = SRC / "ModBlocks.java"
    if not mod_blocks.exists():
        problems.warn(f"{mod_blocks} not found: Valier Tweaks item ids are not checked")
        return None
    text = mod_blocks.read_text(encoding="utf-8")
    names = {}
    for n in re.findall(r'register(?:Block|Item)\([^;]*?"([a-z_]+)"\s*\)', text):
        names[n] = None
    for n in re.findall(r'\bgrid\([^;]*?"([a-z_]+)"\s*\)', text):
        names[n] = None
    if "BlockSoloMachine.name(" in text:  # 2.20.0: arcane_machine, arcane_machine_2, ... sixteen machines each
        names["arcane_machine*"] = None
    if "BlockGrandMachine.name(" in text:  # 2.22.0
        names["grand_machine*"] = None
    return names


def known(name, names):
    """Whether a registry name is one of ours (exactly, or in a family like "gem_*")."""
    return name in names or any(k.endswith("*") and name.startswith(k[:-1]) for k in names)


# ---------------------------------------------------------------- reading and validating the specs


def load_json(path, problems):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError) as e:
        problems.error(f"{path.name}: {e}")
        return None


def check_item(item, where, problems, items_used):
    if not isinstance(item, dict):
        problems.error(f"{where}: an item must be an object")
        return
    unknown = set(item) - {"id", "damage", "count", "ore", "nbt", "pending"}
    if unknown:
        problems.error(f"{where}: unknown item field(s) {sorted(unknown)}")
    iid = item.get("id")
    if not isinstance(iid, str) or not re.fullmatch(r"[\w.\-]+:[\w.\-]+", iid):
        problems.error(f"{where}: bad item id {iid!r}")
        return
    dmg = item.get("damage", 0)
    if not isinstance(dmg, int) or not 0 <= dmg <= 32767:
        problems.error(f"{where}: damage must be 0..32767 (a short), got {dmg!r}")
    cnt = item.get("count", 1)
    if not isinstance(cnt, int) or cnt < 1:
        problems.error(f"{where}: count must be a positive integer, got {cnt!r}")
    if "ore" in item and not isinstance(item["ore"], str):
        problems.error(f"{where}: ore must be a string")
    if "nbt" in item:
        check_nbt(item["nbt"], where + " nbt", problems)
    items_used.append((iid, dmg, bool(item.get("pending")), where))


def check_nbt(tag, where, problems):
    if not isinstance(tag, dict):
        problems.error(f"{where}: must be an object written as BQ writes NBT")
        return
    for k, v in tag.items():
        if not re.fullmatch(r".+:\d+", k):
            problems.error(f"{where}: key {k!r} has no NBT type suffix (e.g. \"Size:3\")")
        if isinstance(v, dict):
            check_nbt(v, where + "." + k, problems)


def load_specs(problems, folder=QUESTS):
    lines_doc = load_json(folder / "lines.json", problems) or {}
    lines = {}
    for ln in lines_doc.get("lines", []):
        key = ln.get("key")
        if not key or key in lines:
            problems.error(f"lines.json: missing or duplicate line key {key!r}")
            continue
        for field in ("name", "desc", "icon", "after"):
            if field not in ln:
                problems.error(f"lines.json: line {key!r} has no {field!r}")
        if ln.get("visibility", "UNLOCKED") not in VISIBILITIES:
            problems.error(f"lines.json: line {key!r}: bad visibility {ln.get('visibility')!r}")
        lines[key] = ln
    if not lines:
        problems.error("lines.json: no lines")

    quests, items_used = [], []
    chapters = sorted(p for p in folder.glob("*.json") if p.name != "lines.json")
    if not chapters:
        problems.error(f"no chapter files in {folder}")
    for path in chapters:
        doc = load_json(path, problems)
        if doc is None:
            continue
        line = doc.get("line")
        if line not in lines:
            problems.error(f"{path.name}: line {line!r} is not in lines.json")
        for i, q in enumerate(doc.get("quests", [])):
            where = f"{path.name} quest {q.get('key', '#' + str(i))}"
            q = dict(q)
            q["_line"], q["_file"], q["_where"] = q.get("line", line), path.name, where
            check_quest(q, where, problems, items_used)
            quests.append(q)
    for key, ln in lines.items():
        check_item(ln.get("icon"), f"lines.json line {key} icon", problems, items_used)
    return lines, quests, items_used


QUEST_FIELDS = {"key", "name", "desc", "icon", "x", "y", "size", "requires", "tasks", "rewards", "main", "visibility",
                "taskLogic", "questLogic", "line", "also"}  # line: another page than its file's; also: {page: place} shown there too


def check_quest(q, where, problems, items_used):
    unknown = {k for k in q if not k.startswith("_")} - QUEST_FIELDS
    if unknown:
        problems.error(f"{where}: unknown field(s) {sorted(unknown)}")
    key = q.get("key")
    if not isinstance(key, str) or not re.fullmatch(r"[a-z0-9_]+(\.[a-z0-9_]+)+", key):
        problems.error(f"{where}: key must look like 'chapter.name' (lower case, dots), got {key!r}")
    for field in ("name", "desc"):
        if not isinstance(q.get(field), str) or not q.get(field):
            problems.error(f"{where}: {field} missing")
    if isinstance(q.get("name"), str) and not file_prefix(q["name"]):
        problems.error(f"{where}: the name has no letters or digits for the file name")
    for field in ("x", "y"):
        if not isinstance(q.get(field), int):
            problems.error(f"{where}: {field} must be an integer")
    if not isinstance(q.get("size", 24), int) or q.get("size", 24) < 1:
        problems.error(f"{where}: size must be a positive integer")
    if q.get("visibility", "NORMAL") not in VISIBILITIES:
        problems.error(f"{where}: bad visibility {q.get('visibility')!r}")
    for field in ("taskLogic", "questLogic"):
        if q.get(field, "AND") not in LOGICS:
            problems.error(f"{where}: bad {field} {q.get(field)!r}")
    if "main" in q and not isinstance(q["main"], bool):
        problems.error(f"{where}: main must be true or false")
    check_item(q.get("icon"), where + " icon", problems, items_used)
    tasks = q.get("tasks")
    if not isinstance(tasks, list) or not tasks:
        problems.error(f"{where}: needs at least one task")
        tasks = []
    for i, t in enumerate(tasks):
        tw = f"{where} task {i}"
        kind = t.get("type")
        unknown = set(t) - {"type", "items", "consume", "anyOne"}
        if unknown:
            problems.error(f"{tw}: unknown field(s) {sorted(unknown)}")
        if kind == "checkbox":
            if t.get("items"):
                problems.error(f"{tw}: a checkbox has no items")
        elif kind in ("retrieval", "optional", "crafting"):
            if not t.get("items"):
                problems.error(f"{tw}: needs items")
            if kind == "crafting" and ("consume" in t or "anyOne" in t):
                problems.error(f"{tw}: consume/anyOne are for retrieval tasks")
            for j, it in enumerate(t.get("items", [])):
                check_item(it, f"{tw} item {j}", problems, items_used)
        else:
            problems.error(f"{tw}: type must be retrieval, optional, crafting or checkbox, got {kind!r}")
    for i, r in enumerate(q.get("rewards", [])):
        rw = f"{where} reward {i}"
        kind = r.get("type")
        if kind in ("item", "choice"):
            if set(r) - {"type", "items"}:
                problems.error(f"{rw}: unknown field(s) {sorted(set(r) - {'type', 'items'})}")
            if not r.get("items"):
                problems.error(f"{rw}: needs items")
            for j, it in enumerate(r.get("items", [])):
                check_item(it, f"{rw} item {j}", problems, items_used)
        elif kind == "xp":
            if set(r) - {"type", "amount", "levels"}:
                problems.error(f"{rw}: unknown field(s) {sorted(set(r) - {'type', 'amount', 'levels'})}")
            if not isinstance(r.get("amount"), int) or r["amount"] < 1:
                problems.error(f"{rw}: xp needs a positive integer amount")
        else:
            problems.error(f"{rw}: type must be item, choice or xp, got {kind!r}")
    if not isinstance(q.get("requires", []), list):
        problems.error(f"{where}: requires must be a list")


def requirement(entry):
    """(target, type) from a requires entry: "key", "gtnh:N", "gtnh:<uuid>" or {"key": ..., "type": ...}."""
    if isinstance(entry, dict):
        return entry.get("key"), entry.get("type", "normal")
    return entry, "normal"


def check_graph(lines, quests, problems, gtnh_ids):
    by_key = {}
    for q in quests:
        k = q.get("key")
        if k in by_key:
            problems.error(f"duplicate quest key {k!r} ({by_key[k]['_file']} and {q['_file']})")
        by_key[k] = q
    ids = {}
    for k in by_key:
        u = quest_uuid(k)
        if u in ids:
            problems.error(f"UUID clash between {k!r} and {ids[u]!r}")
        ids[u] = k
    for q in quests:
        seen = set()
        for entry in q.get("requires", []):
            target, kind = requirement(entry)
            if kind not in PREREQ_TYPES:
                problems.error(f"{q['_where']}: requirement type must be normal, implicit or hidden, got {kind!r}")
            if not isinstance(target, str):
                problems.error(f"{q['_where']}: bad requirement {entry!r}")
                continue
            if target in seen:
                problems.error(f"{q['_where']}: {target} required twice")
            seen.add(target)
            ids = gtnh_ids_of(target)
            if ids is not None:
                if gtnh_ids is not None and ids not in gtnh_ids:
                    problems.error(f"{q['_where']}: {target} is not a quest in GTNH's DefaultQuests")
            elif target.startswith("gtnh:"):
                problems.error(f"{q['_where']}: {target} is neither gtnh:<number> nor gtnh:<uuid>")
            elif target == q.get("key"):
                problems.error(f"{q['_where']}: requires itself")
            elif target not in by_key:
                problems.error(f"{q['_where']}: requires unknown quest {target!r}")
    # cycles among our own quests
    state = {}

    def visit(k, path):
        state[k] = 1
        for entry in by_key[k].get("requires", []):
            t, _ = requirement(entry)
            if t in by_key:
                if state.get(t) == 1:
                    problems.error("requirement cycle: " + " -> ".join(path + [t]))
                elif t not in state:
                    visit(t, path + [t])
        state[k] = 2

    for k in by_key:
        if k not in state:
            visit(k, [k])
    # positions: no two quests of one line overlap
    per_line = collections.defaultdict(list)
    for q in quests:
        if isinstance(q.get("x"), int) and isinstance(q.get("y"), int):
            per_line[q["_line"]].append(q)
        for line, place in q.get("also", {}).items():
            if line not in lines:
                problems.error(f"{q['_where']}: also on unknown line {line!r}")
            per_line[line].append({**q, "size": 24, **place})
    for line, qs in per_line.items():
        for i, a in enumerate(qs):
            sa = a.get("size", 24)
            for b in qs[i + 1:]:
                sb = b.get("size", 24)
                if a["x"] < b["x"] + sb and b["x"] < a["x"] + sa and a["y"] < b["y"] + sb and b["y"] < a["y"] + sa:
                    problems.error(f"line {line}: {a['key']} at ({a['x']},{a['y']}) overlaps {b['key']} at "
                                   f"({b['x']},{b['y']})")
    return by_key


def check_items(items_used, names, reference_items, problems):
    foreign = collections.defaultdict(list)
    pendings = collections.defaultdict(list)
    for iid, dmg, pending, where in items_used:
        mod, name = iid.split(":", 1)
        if mod == MODID:
            if pending:
                pendings[(iid, dmg)].append(where)
            elif names is not None and not known(name, names):
                problems.error(f"{where}: {iid} is not a Valier Tweaks block or item")
            elif names is not None and names.get(name) is not None and dmg not in names[name]:
                problems.error(f"{where}: {iid} has no damage value {dmg} (its class makes {sorted(names[name])})")
        elif mod in FOREIGN_MODS:
            foreign[(iid, dmg)].append(where)
        else:
            problems.warn(f"{where}: {iid} is from an unexpected mod ({mod})")
    for (iid, dmg), wheres in sorted(pendings.items()):
        name = iid.split(":", 1)[1]
        if names is None or not known(name, names):
            note = "not in the code yet"
        elif names.get(name) is not None and dmg not in names[name]:
            note = f"the id exists, damage {dmg} not yet (its class makes {sorted(names[name])})"
        else:
            note = "now in the source tree: drop 'pending' once it is in a tested build"
        quests = sorted({w.split(" ")[2] for w in wheres if w.count(" ") >= 2})
        problems.warn(f"pending item {iid}@{dmg} (in {', '.join(quests)}): {note}")
    for (iid, dmg), wheres in sorted(foreign.items()):
        seen = ""
        if reference_items is not None:
            seen = "; seen in GTNH's own quests" if (iid, dmg) in reference_items else \
                ("; id seen in GTNH's quests, not this damage" if any(r[0] == iid for r in reference_items)
                 else "; NOT seen in GTNH's quests")
        problems.warn(f"other mod's item, not checked here: {iid}@{dmg} (x{len(wheres)}{seen})")


# ---------------------------------------------------------------- BetterQuesting JSON


def bq_item(item):
    out = {
        "Count:3": item.get("count", 1),
        "Damage:2": item.get("damage", 0),
        "OreDict:8": item.get("ore", ""),
        "id:8": item["id"],
    }
    if "nbt" in item:
        out["tag:10"] = item["nbt"]
    return out


def bq_list(values):
    return {f"{i}:10": v for i, v in enumerate(values)}


def bq_task(t, index):
    kind = t["type"]
    if kind == "checkbox":
        return {"index:3": index, "taskID:8": "bq_standard:checkbox"}
    items = t["items"]
    ignore_nbt = 0 if any("nbt" in it for it in items) else 1
    if kind in ("retrieval", "optional"):  # optional: a shopping list, as GTNH's multiblock quests have
        return {
            "autoConsume:1": 0,
            "consume:1": 1 if t.get("consume") else 0,
            "groupDetect:1": 0,
            "ignoreNBT:1": ignore_nbt,
            "index:3": index,
            "partialMatch:1": 1,
            "requireOnlyOneItem:1": 1 if t.get("anyOne") else 0,
            "requiredItems:9": bq_list([bq_item(it) for it in items]),
            "taskID:8": "bq_standard:optional_retrieval" if kind == "optional" else "bq_standard:retrieval",
        }
    return {  # crafting
        "allowAnvil:1": 0,
        "allowCraft:1": 1,
        "allowCraftedFromStatistics:1": 0,
        "allowSmelt:1": 1,
        "ignoreNBT:1": ignore_nbt,
        "index:3": index,
        "partialMatch:1": 1,
        "requiredItems:9": bq_list([bq_item(it) for it in items]),
        "taskID:8": "bq_standard:crafting",
    }


def bq_reward(r, index):
    kind = r["type"]
    if kind == "xp":
        return {"amount:3": r["amount"], "ignoreDisabled:1": 0, "index:3": index,
                "isLevels:1": 1 if r.get("levels", True) else 0, "rewardID:8": "bq_standard:xp"}
    items = bq_list([bq_item(it) for it in r["items"]])
    if kind == "choice":
        return {"choices:9": items, "ignoreDisabled:1": 0, "index:3": index, "rewardID:8": "bq_standard:choice"}
    return {"ignoreDisabled:1": 0, "index:3": index, "rewardID:8": "bq_standard:item", "rewards:9": items}


def bq_prereq(entry):
    target, kind = requirement(entry)
    ids = gtnh_ids_of(target)
    high, low = ids if ids is not None else halves(quest_uuid(target))
    out = {"questIDHigh:4": high, "questIDLow:4": low}
    if PREREQ_TYPES.get(kind) is not None:
        out["type:1"] = PREREQ_TYPES[kind]
    return out


def bq_quest(q):
    high, low = halves(quest_uuid(q["key"]))
    props = {
        "autoClaim:1": 0,
        "completion_animation:8": "default",
        "completion_particle:8": "default",
        "confetti_icon:10": {"Count:3": 0, "Damage:2": 0, "OreDict:8": "", "id:8": "minecraft:stick"},
        "countAsQuest:1": 1,
        "desc:8": q["desc"],
        "globalShare:1": 1,
        "icon:10": bq_item(q["icon"]),
        "isGlobal:1": 0,
        "isMain:1": 1 if q.get("main") else 0,
        "isSilent:1": 0,
        "lockedProgress:1": 0,
        "name:8": q["name"],
        "notification_duration:5": -1.0,
        "notification_effect:3": -1,
        "notification_fade_in:5": -1.0,
        "notification_fade_out:5": -1.0,
        "notification_icon_offset_y:3": -2147483648,
        "notification_icon_scale:5": -1.0,
        "notification_pos_x:3": -2147483648,
        "notification_pos_y:3": -2147483648,
        "notification_show_icon:8": "default",
        "notification_style:8": "default",
        "notification_subtitle:8": "",
        "notification_subtitle_scale:5": -1.0,
        "notification_title:8": "",
        "notification_title_scale:5": -1.0,
        "particle_count:3": -1,
        "partySingleReward:1": 0,
        "questLogic:8": q.get("questLogic", "AND"),
        "repeatTime:3": -1,
        "repeat_relative:1": 1,
        "simultaneous:1": 0,
        "snd_complete:8": "random.levelup",
        "snd_update:8": "random.levelup",
        "taskLogic:8": q.get("taskLogic", "AND"),
        "visibility:8": q.get("visibility", "NORMAL"),
    }
    return {
        "preRequisites:9": bq_list([bq_prereq(e) for e in q.get("requires", [])]),
        "properties:10": {"betterquesting:10": props},
        "questIDHigh:4": high,
        "questIDLow:4": low,
        "rewards:9": bq_list([bq_reward(r, i) for i, r in enumerate(q.get("rewards", []))]),
        "tasks:9": bq_list([bq_task(t, i) for i, t in enumerate(q["tasks"])]),
    }


def bq_entry(q):
    high, low = halves(quest_uuid(q["key"]))
    size = q.get("size", 24)
    return {"questIDHigh:4": high, "questIDLow:4": low, "sizeX:3": size, "sizeY:3": size, "x:3": q["x"], "y:3": q["y"]}


def bq_line(key, ln):
    high, low = halves(line_uuid(key))
    return {
        "properties:10": {"betterquesting:10": {
            "bg_image:8": "",
            "bg_size:3": 256,
            "desc:8": ln["desc"],
            "icon:10": bq_item(ln["icon"]),
            "name:8": ln["name"],
            "visibility:8": ln.get("visibility", "UNLOCKED"),
        }},
        "questLineIDHigh:4": high,
        "questLineIDLow:4": low,
    }


def _ordered(obj):
    """Keys as BetterQuesting writes them: sorted, except NBT lists ("0:10", "1:10", ...) in index order."""
    if isinstance(obj, dict):
        keys = list(obj)
        if keys and all(re.fullmatch(r"\d+:\d+", k) for k in keys):
            keys.sort(key=lambda k: int(k.split(":")[0]))
        else:
            keys.sort()
        return {k: _ordered(obj[k]) for k in keys}
    return obj


GSON_ESCAPES = {"'": "\\u0027", "=": "\\u003d", "<": "\\u003c", ">": "\\u003e", "&": "\\u0026",
                " ": "\\u2028", " ": "\\u2029"}


def gson(obj):
    """JSON text as BetterQuesting's Gson writes it: 2-space indent, UTF-8, HTML-safe escapes, no final newline."""
    text = json.dumps(_ordered(obj), indent=2, ensure_ascii=False, separators=(",", ": "))
    for ch, esc in GSON_ESCAPES.items():
        text = text.replace(ch, esc)  # these only ever occur inside strings
    return text


def write(path, text, written):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    written.append(path)


def build(lines, quests, out):
    dq = out / "DefaultQuests"
    if dq.exists():
        shutil.rmtree(dq)  # only what this script writes, so a stale quest never lingers
    written, keys, order, manifest = [], {}, [], {"lines": []}
    bundle = {"format": BUNDLE_FORMAT, "lines": [], "quests": []}
    for key, ln in lines.items():
        high, low = halves(line_uuid(key))
        suffix = encode_id(high, low)
        folder = f"{file_prefix(ln['name'])}-{suffix}"
        write(dq / "QuestLines" / folder / "QuestLine.json", gson(bq_line(key, ln)), written)
        names = set()
        quest_suffixes = []
        for q in quests:
            if q["_line"] != key:
                continue
            qs = encode_id(*halves(quest_uuid(q["key"])))
            fname = f"{file_prefix(q['name'])}-{qs}.json"
            if fname.lower() in names:
                raise SystemExit(f"file name clash (case-insensitive): {fname}")
            names.add(fname.lower())
            write(dq / "QuestLines" / folder / fname, gson(bq_entry(q)), written)
            write(dq / "Quests" / folder / fname, gson(bq_quest(q)), written)
            keys[q["key"]] = str(quest_uuid(q["key"]))
            quest_suffixes.append(qs)
            bundle["quests"].append(bq_quest(q))
        # the line as the live database holds it: its properties and ids, and its entries (positions)
        live_line = bq_line(key, ln)
        live_line["quests:9"] = bq_list([bq_entry(q) for q in quests if q["_line"] == key]
                                        + [bq_entry({**q, "size": 24, **q["also"][key]}) for q in quests if key in q.get("also", {})])
        bundle["lines"].append({"key": key, "uuid": str(line_uuid(key)), "after": ln["after"], "line": live_line})
        order_line = f"{suffix}: {ln['name']}"
        order.append(order_line)
        manifest["lines"].append({
            "key": key, "name": ln["name"], "uuid": str(line_uuid(key)), "id": suffix, "folder": folder,
            "order_line": order_line, "after": ln["after"], "quests": quest_suffixes,
        })
    write(out / "QuestLinesOrder.add.txt", "\n".join(order) + "\n", written)
    write(out / "keys.json", json.dumps(keys, indent=2) + "\n", written)
    write(out / "manifest.json", json.dumps(manifest, indent=2) + "\n", written)
    body = json.dumps(_ordered({"lines": bundle["lines"], "quests": bundle["quests"]}), ensure_ascii=False,
                      sort_keys=False, separators=(",", ":"))
    bundle["version"] = hashlib.sha256(body.encode("utf-8")).hexdigest()[:16]
    text = json.dumps(_ordered(bundle), indent=1, ensure_ascii=False) + "\n"
    write(out / "bundle.json", text, written)
    write(RESOURCE_BUNDLE, text, written)
    return written


# ---------------------------------------------------------------- GTNH reference: ids, items, structure


def load_reference(ref, problems):
    """GTNH's quests and lines from a DefaultQuests folder, or None."""
    if ref is None or not ref.is_dir():
        return None
    quests = {}
    bad_names = 0
    for p in (ref / "Quests").rglob("*.json"):
        try:
            d = json.loads(p.read_text(encoding="utf-8"))
        except ValueError as e:
            problems.warn(f"reference {p.name}: {e}")
            continue
        ids = (d["questIDHigh:4"], d["questIDLow:4"])
        quests[ids] = d
        if decode_id(p.stem[-24:]) != ids:
            bad_names += 1
    lines = []
    for p in (ref / "QuestLines").glob("*/QuestLine.json"):
        entries = [json.loads(e.read_text(encoding="utf-8")) for e in p.parent.glob("*.json") if e.name != p.name]
        lines.append((json.loads(p.read_text(encoding="utf-8")), entries))
    print(f"reference: {len(quests)} GTNH quests and {len(lines)} lines in {ref}; "
          f"{len(quests) - bad_names} of {len(quests)} file names decode (with our decoder) to the ids inside them")
    if bad_names:
        problems.error(f"{bad_names} reference file names don't decode to their ids: the id encoding is wrong")
    return quests, lines


def reference_items(ref_quests):
    items = set()

    def walk(o):
        if isinstance(o, dict):
            if "id:8" in o and "Damage:2" in o:
                items.add((o["id:8"], o["Damage:2"]))
            for v in o.values():
                walk(v)

    for q in ref_quests.values():
        walk(q)
    return items


def _shapes(quest):
    """(kind, sorted key tuple) for every object in a quest file, by what it is."""
    out = [("quest", tuple(sorted(quest)))]
    props = quest["properties:10"]["betterquesting:10"]
    out.append(("properties", tuple(sorted(props))))
    out.append(("item", tuple(sorted(props["icon:10"]))))
    for p in quest["preRequisites:9"].values():
        out.append(("prerequisite", tuple(sorted(p))))
    for t in quest["tasks:9"].values():
        out.append((t["taskID:8"], tuple(sorted(t))))
        for it in t.get("requiredItems:9", {}).values():
            out.append(("item", tuple(sorted(it))))
    for r in quest["rewards:9"].values():
        out.append((r["rewardID:8"], tuple(sorted(r))))
        for it in list(r.get("rewards:9", {}).values()) + list(r.get("choices:9", {}).values()):
            out.append(("item", tuple(sorted(it))))
    return out


def compare_structure(out, reference, problems):
    """Every object we write must have exactly the keys (and value types) of the same kind of object in GTNH's files."""
    ref_quests, ref_lines = reference
    known = collections.defaultdict(set)
    prop_types = collections.defaultdict(set)
    for q in ref_quests.values():
        for kind, keys in _shapes(q):
            known[kind].add(keys)
        for k, v in q["properties:10"]["betterquesting:10"].items():
            prop_types[k].add(type(v).__name__)
    for line, entries in ref_lines:
        known["questline"].add(tuple(sorted(line)))
        known["questline properties"].add(tuple(sorted(line["properties:10"]["betterquesting:10"])))
        for e in entries:
            known["questline entry"].add(tuple(sorted(e)))
    checked = collections.Counter()
    sample = None
    dq = out / "DefaultQuests"
    for p in sorted((dq / "Quests").rglob("*.json")):
        q = json.loads(p.read_text(encoding="utf-8"))
        sample = sample or q
        for kind, keys in _shapes(q):
            checked[kind] += 1
            if keys not in known[kind]:
                problems.error(f"structure: {p.name}: {kind} keys {keys} match no GTNH {kind}")
        for k, v in q["properties:10"]["betterquesting:10"].items():
            if type(v).__name__ not in prop_types.get(k, ()):
                problems.error(f"structure: {p.name}: {k} is a {type(v).__name__}, GTNH has {prop_types.get(k)}")
    for p in sorted((dq / "QuestLines").rglob("*.json")):
        d = json.loads(p.read_text(encoding="utf-8"))
        if p.name == "QuestLine.json":
            pairs = [("questline", tuple(sorted(d))),
                     ("questline properties", tuple(sorted(d["properties:10"]["betterquesting:10"])))]
        else:
            pairs = [("questline entry", tuple(sorted(d)))]
        for kind, keys in pairs:
            checked[kind] += 1
            if keys not in known[kind]:
                problems.error(f"structure: {p.name}: {kind} keys {keys} match no GTNH {kind}")
    # key for key against one real GTNH quest: Welcome to Tier 1, LV (UUID(0, 88)) if present
    gt = ref_quests.get(legacy(88)) or next(iter(ref_quests.values()))
    ours_props = set(sample["properties:10"]["betterquesting:10"]) if sample else set()
    theirs_props = set(gt["properties:10"]["betterquesting:10"])
    same = ours_props == theirs_props and set(sample) == set(gt)
    print(f"structure: checked {sum(checked.values())} objects ({', '.join(f'{n} {k}' for k, n in sorted(checked.items()))})")
    print(f"structure: sample quest vs GTNH's {gt['properties:10']['betterquesting:10']['name:8']!r}: "
          f"{len(ours_props)} vs {len(theirs_props)} property keys, "
          + ("identical key sets" if same else f"differ: ours only {sorted(ours_props - theirs_props)}, "
                                               f"theirs only {sorted(theirs_props - ours_props)}"))


# ---------------------------------------------------------------- main


def main():
    try:
        sys.stdout.reconfigure(errors="replace")
    except AttributeError:
        pass
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--reference", default=str(DEFAULT_REFERENCE),
                    help="GTNH's DefaultQuests folder to check against, or 'none' (default: the test server's)")
    ap.add_argument("--out", default=str(OUT), help="output folder (default build/quests)")
    ap.add_argument("--quests", default=str(QUESTS), help="spec folder (default quests/)")
    args = ap.parse_args()
    problems = Problems()

    self_check(problems)
    ref_path = None if args.reference.lower() == "none" else Path(args.reference)
    reference = load_reference(ref_path, problems)
    if reference is None:
        print(f"reference: none ({args.reference}); gtnh:N prerequisites and the structure are not checked")
    names = known_names(problems)
    if names is not None:
        print(f"registry: {len(names)} Valier Tweaks block and item names read from ModBlocks.java")

    lines, quests, items_used = load_specs(problems, Path(args.quests))
    gtnh_ids = set(reference[0]) if reference else None
    check_graph(lines, quests, problems, gtnh_ids)
    check_items(items_used, names, reference_items(reference[0]) if reference else None, problems)

    if not problems.errors:
        out = Path(args.out)
        written = build(lines, quests, out)
        per_line = collections.Counter(q["_line"] for q in quests)
        print(f"built: {len(quests)} quests in {len(lines)} line(s) "
              f"({', '.join(f'{k}: {n}' for k, n in per_line.items())}), {len(written)} files in {out}")
        for ln in lines:
            print(f"  line {ln}: {line_uuid(ln)} -> order line: "
                  f"{encode_id(*halves(line_uuid(ln)))}: {lines[ln]['name']}")
        if reference:
            compare_structure(out, reference, problems)

    for w in problems.warnings:
        print("WARNING:", w)
    for e in problems.errors:
        print("ERROR:", e)
    print(f"{len(problems.errors)} error(s), {len(problems.warnings)} warning(s)")
    return 1 if problems.errors else 0


if __name__ == "__main__":
    sys.exit(main())
