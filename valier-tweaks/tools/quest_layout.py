"""Lays the quest pages out as GTNH's own are: every quest beside the one that leads to it, branches round their hub, no line
through an icon or over another line. Links that would be long show only while the mouse is on a quest ("implicit").

Reads tools/quest_layout.json and rewrites "x", "y", "size", "also", the types in "requires" and "questLogic" in the specs. No quest ever needs more than it did.
Run it before tools/build_quests.py whenever quests were added:

  python -I tools/quest_layout.py [--draw <folder>]

quest_layout.json, for each page (the key of its line):
  "cell"    pixels between neighbours
  "groups"  "parent": ["child", ...]: draws a quest beside this one. If it doesn't need that one, either will do to open it
            (OR), so it opens as early as it did before. Only for quests that need one thing.
  "drop"    prerequisites such a quest may lose, so that one is left
  "main"    quests on the page's backbone, which runs to the right
  "also"    quests of another page shown here too
  "big"     hubs drawn larger
  "fold"    how many rows a long page is folded into, like a snake: cut only where one line runs on
  "place"   a quest's place beside another: {"quest": ["the other", right, down]}, for one that hangs on nothing here
  "fixed"   every quest's place, in cells, instead of all that
Python 3, standard library only (Pillow for --draw).
"""
import json
import math
import random
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
QUESTS = REPO / "quests"
CLEAR = .34  # of a cell: how far a line stays from the middle of an icon
FAR = 3.3  # cells: a second link longer than this is only shown on hover


def cross(o, a, b):
    return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])


def crosses(a, b, c, d):
    if a in (c, d) or b in (c, d):
        return False
    return cross(a, b, c) * cross(a, b, d) < 0 and cross(c, d, a) * cross(c, d, b) < 0


def near(p, a, b, clear=CLEAR):
    """Does the line a-b touch the icon at p?"""
    if p == a or p == b:
        return False
    dx, dy = b[0] - a[0], b[1] - a[1]
    t = max(0, min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / (dx * dx + dy * dy)))
    return math.hypot(a[0] + t * dx - p[0], a[1] + t * dy - p[1]) < clear


class Shape:
    """A quest and all that hangs on it, the quest at (0, 0)."""

    def __init__(self, root):
        self.root, self.at, self.lines, self.free = root, {root: (0, 0)}, [], []  # free: ways kept clear for what comes before and after

    def turned(self, k):
        f = [lambda x, y: (x, y), lambda x, y: (x, -y), lambda x, y: (-y, x), lambda x, y: (y, -x), lambda x, y: (y, x), lambda x, y: (-y, -x),
             lambda x, y: (-x, y), lambda x, y: (-x, -y)][k]
        s = Shape(self.root)
        s.at = {q: f(*p) for q, p in self.at.items()}
        s.lines = [(f(*a), f(*b)) for a, b in self.lines]
        return s

    def box(self):
        xs, ys = zip(*self.at.values())
        return min(xs), min(ys), max(xs), max(ys)

    def fits(self, o, dx, dy):
        cells = set(self.at.values())
        new = [(x + dx, y + dy) for x, y in o.at.values()]
        if any(p in cells for p in new):
            return False
        link = ((0, 0), (dx, dy))
        lines = [((a[0] + dx, a[1] + dy), (b[0] + dx, b[1] + dy)) for a, b in o.lines]
        if any(near(p, *link) for p in cells) or any(near(p, *link) for p in new):
            return False
        if any(crosses(*link, *l) for l in self.lines) or any(crosses(*link, *l) for l in lines):
            return False
        if any(near(p, *f) for f in self.free for p in new) or any(crosses(*f, *l) for f in self.free for l in lines):
            return False
        x0, y0, x1, y1 = self.box()
        for l in lines:
            if min(l[0][0], l[1][0]) > x1 + 1 or min(l[0][1], l[1][1]) > y1 + 1 or max(l[0][0], l[1][0]) < x0 - 1 or max(l[0][1], l[1][1]) < y0 - 1:
                continue
            if any(near(p, *l) for p in cells) or any(crosses(*l, *k) for k in self.lines):
                return False
        return not any(near(p, *l) for l in self.lines for p in new)

    def add(self, o, dx, dy):
        self.at.update({q: (x + dx, y + dy) for q, (x, y) in o.at.items()})
        self.lines += [((a[0] + dx, a[1] + dy), (b[0] + dx, b[1] + dy)) for a, b in o.lines]
        self.lines.append(((0, 0), (dx, dy)))


SPOTS = sorted(((x, y) for x in range(-14, 15) for y in range(-14, 15) if (x, y) != (0, 0)), key=lambda p: (round(math.hypot(*p), 3), math.atan2(p[0], -p[1]) % (2 * math.pi)))


def compose(q, children, main, top):
    """children: shapes in order; main: the shape that goes on to the right, or None. The best of a few orders."""
    orders = [sorted(children, key=lambda c: len(c.at)), sorted(children, key=lambda c: -len(c.at)), sorted(children, key=lambda c: (len(c.at) == 1, len(c.at)))]
    rnd = random.Random(q)  # the same every time
    if len(children) > 2:
        orders += [rnd.sample(children, len(children)) for _ in range(12 if sum(len(c.at) for c in children) > 40 else 60)]
    tries = [t for t in (arrange(q, order, main, top) for order in orders) if t]
    if not tries:
        raise SystemExit("no room round " + q + " for " + ", ".join(c.root for c in children))

    def cost(s):
        x0, y0, x1, y1 = s.box()
        return sum(math.dist(*l) for l in s.lines) + .5 * max(x1 - x0, 1.7 * (y1 - y0))
    return min(tries, key=cost)


def arrange(q, children, main, top):
    s = Shape(q)
    s.free = [((0, 0), (90, 0))] * bool(main) + [((0, 0), (-90, 0))] * (not top)
    for c in children:
        best = None
        for k in [0] if len(c.at) == 1 else range(8):
            o = c.turned(k)
            for dx, dy in SPOTS:
                far = math.hypot(dx, dy)
                if best and far >= best[0]:
                    break
                if not s.fits(o, dx, dy):
                    continue
                a, b = s.box(), o.box()
                w = max(a[2], b[2] + dx) - min(a[0], b[0] + dx)
                h = max(a[3], b[3] + dy) - min(a[1], b[1] + dy)
                cost = far + .35 * (max(w, 1.7 * h) - max(a[2] - a[0], 1.7 * (a[3] - a[1]))) + .12 * (w + h - (a[2] - a[0]) - (a[3] - a[1]))
                if best is None or cost < best[0]:
                    best = cost, o, dx, dy
        if best is None:
            return None
        s.add(*best[1:])
    s.free = []
    for dx in range(1, 60) if main else ():
        o = next((o for o in (main, main.turned(1)) if s.fits(o, dx, 0)), None)
        if o:
            s.add(o, dx, 0)
            return s
    return None if main else s


def target(r):
    return r if isinstance(r, str) else r["key"]


def page(line, quests, by_key, conf):
    """Gives {quest: (x, y) in cells}, {quest: the one it is drawn beside}."""
    if "fixed" in conf:
        at = {k: tuple(p) for k, p in conf["fixed"].items()}
        beside = {q["key"]: target(r) for q in quests for r in q.get("requires", []) if target(r) in at}
        assert set(at) == {q["key"] for q in quests}, line + ": " + str(set(at) ^ {q["key"] for q in quests})
        return at, beside, [(at[p], at[c]) for c, p in beside.items()]
    here = {q["key"] for q in quests} | set(conf.get("also", []))
    order = {k: i for i, k in enumerate([*conf.get("also", []), *(q["key"] for q in quests)])}
    beside = {c: p for p, cs in conf.get("groups", {}).items() for c in cs}
    for c, p in beside.items():
        assert c in here and p in here, f"{line}: {c} beside {p}: not on this page"
    main = set(conf.get("main", []))
    for k in here:
        need = [target(r) for r in by_key[k].get("requires", []) if target(r) in here]
        if k in beside or not need:
            continue
        beside[k] = next((r for r in need if r in main and k in main), None) or max(need, key=lambda r: (r not in conf.get("not", []), order[r] if len(need) > 1 else 0))
    for k in list(main):  # and all that leads there
        while k in beside:
            k = beside[k]
            main.add(k)
    kids = {}
    for c, p in sorted(beside.items(), key=lambda e: order[e[0]]):
        kids.setdefault(p, []).append(c)

    def depth(k):
        return 1 + max((depth(c) for c in kids.get(k, []) if c in main), default=0)

    def grow(k, top, seen):
        assert k not in seen, f"{line}: a ring at {k}"
        cs = kids.get(k, [])
        go = max((c for c in cs if c in main), key=depth, default=None)
        return compose(k, [grow(c, False, seen | {k}) for c in cs if c != go], grow(go, False, seen | {k}) if go else None, top)

    roots = [k for k in sorted(here, key=order.get) if k not in beside]
    shapes = [grow(k, True, frozenset()) for k in roots]
    # trees under one another, the largest first; small ones side by side
    shapes.sort(key=lambda s: -len(s.at))
    at, put = {}, []
    limit = max(conf.get("wide", 0), max(s.box()[2] - s.box()[0] for s in shapes))
    for s in shapes:
        best = None
        for k in ([0, 1, 2, 4] if len(s.at) < 12 else [0]):
            o = s.turned(k)
            x0, y0, x1, y1 = o.box()
            w, h = x1 - x0, y1 - y0
            for gy in range(0, 80):
                for gx in range(0, int(limit - w) + 1):
                    if best and (gy + h, gx) >= best[0]:
                        break
                    cells = [(x - x0 + gx, y - y0 + gy) for x, y in o.at.values()]
                    lines = [((a[0] - x0 + gx, a[1] - y0 + gy), (b[0] - x0 + gx, b[1] - y0 + gy)) for a, b in o.lines]
                    if any(abs(c[0] - p[0]) < 2 and abs(c[1] - p[1]) < 2 for c in cells for p in at.values()):
                        continue
                    if any(near(c, *l, .8) for c in cells for l in put) or any(near(p, *l, .8) for p in at.values() for l in lines) or any(crosses(*a, *b) for a in lines for b in put):
                        continue
                    best = (gy + h, gx), dict(zip(o.at, cells)), lines
                    break
                if best and gy + h > best[0][0]:
                    break
        at.update(best[1])
        put += best[2]
    return at, beside, put


def main():
    conf = json.loads((REPO / "tools" / "quest_layout.json").read_text(encoding="utf-8"))
    files, by_key = {}, {}
    for f in sorted(QUESTS.glob("*.json")):
        j = json.loads(f.read_text(encoding="utf-8"))
        if "quests" not in j:
            continue
        files[f] = j
        for q in j["quests"]:
            q["_line"] = conf["pages"].get(q["key"]) or next((l for pre, l in conf.get("prefix", {}).items() if q["key"].startswith(pre)), j["line"]) if "pages" in conf else j["line"]
            by_key[q["key"]] = q
            q.pop("also", None)
            q.pop("size", None)
    logic = {}
    for q in by_key.values():
        if q.pop("_or", None) or q.get("questLogic") == "OR" and "_was" in q:
            pass
    for line in dict.fromkeys(q["_line"] for q in by_key.values()):
        c = conf["lines"].get(line, {})
        qs = [q for q in by_key.values() if q["_line"] == line]
        for q in qs:  # an earlier run's own links go
            q["requires"] = [r for r in q.get("requires", []) if not (isinstance(r, dict) and r.get("type") == "beside")]
        at, beside, lines = page(line, qs, by_key, c)
        for q in c.get("place", {}):
            assert not any(at[q] in l for l in lines), f"{q} has a line to another quest"
            at.pop(q)
        if c.get("fold"):
            at, lines = fold(at, lines, c["fold"])
        for q, (other, right, down) in c.get("place", {}).items():
            at[q] = (at[other][0] + right, at[other][1] + down)
            assert list(at.values()).count(at[q]) == 1, f"{q} is on another quest"
        cell = c.get("cell", 42)
        taken = [(a, b) for a, b in lines]
        for k, (x, y) in at.items():
            q, size = by_key[k], 36 if k in c.get("big", []) else 24
            here = {"x": round(x * cell - size / 2), "y": round(y * cell - size / 2)}
            if size != 24:
                here["size"] = size
            if q["_line"] != line:
                q.setdefault("also", {})[line] = here
                continue
            q.update(here)
            out = []
            for r in q.get("requires", []):
                t = target(r)
                if t.startswith("gtnh:") or by_key[t]["_line"] != line and t not in at:
                    out.append(t if isinstance(r, str) or r.get("type") == "implicit" else r)
                    continue
                link = (at[t], (x, y))
                ok = beside.get(k) == t or math.hypot(at[t][0] - x, at[t][1] - y) <= FAR and not any(near(p, *link) for p in at.values()) and not any(crosses(*link, *l) for l in taken)
                if ok and beside.get(k) != t:
                    taken.append(link)
                out.append(t if ok else {"key": t, "type": "implicit"})
            p = beside.get(k)
            if p and p not in [target(r) for r in out]:
                out = [r for r in out if target(r) not in c.get("drop", [])] or out
                need = [target(r) for r in out]
                assert len(need) == 1, f"{k} beside {p}: it needs {need}, so OR would open it too early"
                out.append({"key": p, "type": "beside"})
                q["questLogic"] = "OR"
            elif q.get("questLogic") == "OR":
                q.pop("questLogic")
            q["requires"] = out
        shown = [math.hypot(a[0] - b[0], a[1] - b[1]) * cell for a, b in taken]
        shown.sort()
        xs, ys = zip(*at.values())
        print(f"{line}: {len(at)} quests, {(max(xs) - min(xs)) * cell} by {(max(ys) - min(ys)) * cell}, {len(shown)} lines, half under {shown[len(shown) // 2]:.0f}, the longest {shown[-1]:.0f}" if shown else line)
        if "--draw" in sys.argv:
            draw(line, at, taken, by_key, c, Path(sys.argv[sys.argv.index("--draw") + 1]))
    for f, j in files.items():
        for q in j["quests"]:
            l = q.pop("_line")
            q.pop("line", None)
            if l != j["line"]:
                q["line"] = l
        f.write_text(json.dumps(j, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def fold(at, lines, rows):
    """Cuts a long page into rows and turns every second one round, so the backbone runs on at the edge."""
    x0, x1 = min(x for x, _ in at.values()), max(x for x, _ in at.values())
    cuts = [c for c in range(x0 + 1, x1 + 1) if sum(min(a[0], b[0]) < c <= max(a[0], b[0]) for a, b in lines) == 1
            and all(a[1] == b[1] for a, b in lines if min(a[0], b[0]) < c <= max(a[0], b[0]))]
    best = [min(cuts, key=lambda c: abs(c - x0 - (x1 + 1 - x0) * i / rows)) for i in range(1, rows)]
    edges = [x0] + sorted(set(best)) + [x1 + 1]
    new, bottom, edge = {}, None, 0
    for i, (a, b) in enumerate(zip(edges, edges[1:])):
        part = {q: p for q, p in at.items() if a <= p[0] < b}
        top = min(y for _, y in part.values())
        down = 0 if bottom is None else bottom + 2 - top
        for q, (x, y) in part.items():
            new[q] = (edge + (x - a) * (1 if i % 2 == 0 else -1), y + down)
        edge += (b - a - 1) * (1 if i % 2 == 0 else -1)
        bottom = max(y + down for _, y in part.values())
    name = {p: q for q, p in at.items()}
    return new, [(new[name[a]], new[name[b]]) for a, b in lines]


def draw(line, at, lines, by_key, conf, folder):
    from PIL import Image, ImageDraw
    k = 46
    xs, ys = zip(*at.values())
    X, Y = lambda v: int((v - min(xs) + 1) * k), lambda v: int((v - min(ys) + 1) * k)
    im = Image.new("RGB", (X(max(xs)) + k, Y(max(ys)) + k), (20, 20, 20))
    d = ImageDraw.Draw(im)
    for a, b in lines:
        d.line([X(a[0]), Y(a[1]), X(b[0]), Y(b[1])], fill=(190, 0, 0), width=5)
    for q, (x, y) in at.items():
        s = 20 if q in conf.get("big", []) else 14
        d.rectangle([X(x) - s, Y(y) - s, X(x) + s, Y(y) + s], fill=(150, 115, 40) if by_key[q].get("main") else (90, 90, 90), outline=(170, 170, 170))
        n = q.split(".", 1)[1].replace("solo_", "").replace("grand_", "").replace("aether_", "a.").replace("astral_", "s.").replace("arcane_", "c.")
        d.text((X(x) - 21, Y(y) - 11), n[:7], fill=(255, 255, 255))
        d.text((X(x) - 21, Y(y)), n[7:14], fill=(255, 255, 255))
    folder.mkdir(parents=True, exist_ok=True)
    im.save(folder / (line + ".png"))


if __name__ == "__main__":
    main()
