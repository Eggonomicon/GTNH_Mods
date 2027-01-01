"""Builds the Valier wiki: a static site with search, from the same texts the game shows.

  python -I tools/wiki/build_wiki.py [--out build/wiki]
  python -I tools/wiki/build_wiki.py --collect <folder with wiki-items.json and wiki-flows.json> --icons <folder of icons>

Sources: the in-game guide (assets/.../guidenh), the quest lessons (quests/*.json), the README's chapters on pipes,
barrels and the rest, the pages in docs/wiki, what processes.py knows by hand, and docs/wiki/data, which --collect
condenses from the test server's `valiertweaks selftest all:wikiexport` and the dev client's `wiki` mode.
Only our own art is shown; other mods' items are tiles with their name. Python's standard library only."""
import argparse, html, json, re, runpy, shutil, sys
from collections import defaultdict
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
GUIDE = REPO / "src/main/resources/assets/valiertweaks/guidenh"
DOCS = REPO / "docs/wiki"
DATA = DOCS / "data"
MAGIC = "https://eggonomicon.github.io/Valier-Magic/"
P = runpy.run_path(str(HERE / "processes.py"))
RES, WORK, CHAINS, GROUPS = P["RES"], P["WORK"], P["CHAINS"], P["GROUPS"]
KIND = {"steam": "Steam multiblock", "solo": "Single block", "grand": "Multiblock"}
NEI = {"gt.recipe.efrsmelting": "Smoker", "gt.recipe.efrblasting": "Blast Furnace"}
CORES = "ULV LV MV HV EV IV LuV ZPM UV UHV UEV UIV UMV UXV".split()
E = lambda s: html.escape(str(s), quote=True)
problems = []


def slug(s):
    return re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")


# ------------------------------------------------------------------ condensing what the game exported

def collect(src, icons):
    DATA.mkdir(parents=True, exist_ok=True)
    items = json.loads((src / "wiki-items.json").read_text(encoding="utf-8"))
    flows = json.loads((src / "wiki-flows.json").read_text(encoding="utf-8"))["machines"]
    out = {"machines": [], "fluids": {}}
    fluids, products = defaultdict(lambda: {"made": [], "used": []}), defaultdict(set)
    holds = re.compile(r"Cell|Capsule|Bucket|Bottle|Canister|Drum")
    for i, m in enumerate(flows):
        out["machines"].append([m["item"], m["id"], m["title"], m["kind"],
                                [[o["mode"], NEI.get(o["page"], o["page"]), o["n"]] for o in m["modes"]]])
        for f in m.get("own", ()):
            products[f].add(i)
        used = defaultdict(int)
        for k, o in enumerate(m["modes"]):
            if o["page"] in ("Canner", "Recycler"):
                continue
            for f, (n, ins, outs, *_) in o["fluidsOut"].items():
                if not any(holds.search(x) and f.split()[0] in x for x in ins):  # emptying a cell makes nothing
                    fluids[f]["made"].append([i, k, n, ins, outs])
                    products[f].add(i)
            for f, n in o["fluidsIn"].items():
                used[f] += n
            for f in o["itemsOut"]:
                products[f].add(i)
        for f, n in used.items():
            fluids[f]["used"].append([i, n])
    out["fluids"] = {k: fluids[k] for k in sorted(fluids)}
    dump = lambda o: json.dumps(o, ensure_ascii=False, separators=(",", ":"))
    (DATA / "items.json").write_text(dump(items), encoding="utf-8")
    (DATA / "flows.json").write_text(dump(out), encoding="utf-8")
    (DATA / "products.json").write_text(dump({k: sorted(v) for k, v in sorted(products.items())}), encoding="utf-8")
    if icons:
        shutil.rmtree(DOCS / "icons", ignore_errors=True)
        shutil.copytree(icons, DOCS / "icons")


# ------------------------------------------------------------------ the site

class Site:
    def __init__(self, out):
        self.out = out
        self.items = json.loads((DATA / "items.json").read_text(encoding="utf-8"))
        self.items["names"].setdefault("structurelib:item.structurelib.constructableTrigger", "Multiblock Structure Hologram Projector")
        f = json.loads((DATA / "flows.json").read_text(encoding="utf-8"))
        self.fluids = f["fluids"]
        self.version = re.search(r"valiertweaks.*?(\d+\.\d+\.\d+)", (REPO / "docs/wiki/version.txt").read_text()).group(1)
        self.pages, self.search, self.lesson_url, self.page_of = {}, [], {}, {}
        self.machines, self.by_id = [], {}
        for item, mid, title, kind, modes in f["machines"]:
            m = dict(item=item, id=mid, title=title, kind=kind, modes=modes)
            self.machines.append(m)
            self.by_id[mid] = m
        for mid, item, title in (("arcane_boiler", "valiertweaks:arcane_boiler:0", "Arcane Boiler"),
                                 ("ember_well", "valiertweaks:magic_source:0", "Ember Well"),
                                 ("aetheric_condenser", "valiertweaks:magic_source:1", "Aetheric Condenser")):
            if mid not in self.by_id:
                self.by_id[mid] = dict(item=item, id=mid, title=title, kind="steam" if "boiler" in mid else "solo", modes=[])
        self.icons = {p.stem for p in (DOCS / "icons").glob("*.png")}
        self.load_quests()
        self.load_guide()
        self.name_pages()

    # ---- sources

    def load_quests(self):
        self.quests, self.lines = {}, json.loads((REPO / "quests/lines.json").read_text(encoding="utf-8"))["lines"]
        for f in ("logistics", "machines"):
            d = json.loads((REPO / f"quests/{f}.json").read_text(encoding="utf-8"))
            for q in d["quests"]:
                q["of"] = q.get("line") or d["line"]
                self.quests[q["key"]] = q

    def load_guide(self):
        self.guide = {}
        for p in sorted((GUIDE / "_en_us").glob("*.md")):
            _, fm, body = p.read_text(encoding="utf-8").split("---", 2)
            g = lambda k: (re.search(rf"^\s*{k}: \"?(.*?)\"?$", fm, re.M) or [None, ""])[1]
            self.guide[p.stem] = dict(name=p.stem, title=g("title"), parent=g("parent")[:-3], icon=g("icon"), body=body.strip(),
                                      items=re.findall(r"^\s*- (\S+:\S+:\d+)\s*$", fm, re.M))
        # pages tools/guide_singles.py wrote from the lessons: those say what the lesson says
        self.told = {n for n, g in self.guide.items() if n.startswith("arcane_") and g["parent"] == "single_blocks" and "## When it stops" in g["body"]}

    def name_pages(self):
        """Decides every page's file name before anything is written, so that every link can be made."""
        for name in self.guide:
            if name != "index":
                self.pages[name] = self.guide[name]["title"]
        own = {i: g["name"] for g in self.guide.values() if len(g["items"]) == 1 for i in g["items"]}
        self.single = []
        for m in self.by_id.values():
            if m["kind"] != "solo" and m["id"] in self.guide:
                m["url"] = m["id"]
            elif m["item"] in own and own[m["item"]] == m["id"]:
                m["url"] = m["id"]
            else:
                m["url"] = m["id"] if m["id"] not in self.pages else m["id"] + "_block"
                self.single.append(m)
            self.pages[m["url"]] = m["title"]
            self.page_of[m["item"]] = m["url"]
        titles = defaultdict(list)
        for m in self.by_id.values():
            titles[m["title"]].append(m)
        for ms in titles.values():
            for m in ms:
                m["label"] = m["title"] + (f" ({KIND[m['kind']].lower()})" if len(ms) > 1 else "")
                self.pages[m["url"]] = m["label"]
        for g in self.guide.values():
            for i in g["items"]:
                self.page_of.setdefault(i, g["name"])
        for mid in WORK:
            if mid not in self.by_id:
                problems.append(f"processes.py: no machine {mid}")
        for ids in GROUPS.values():
            for mid in ids.split():
                if mid not in self.by_id:
                    problems.append(f"GROUPS: no machine {mid}")
        grouped = {i for v in GROUPS.values() for i in v.split()}
        for m in self.by_id.values():
            if m["kind"] != "solo" and m["id"] not in grouped:
                problems.append(f"GROUPS: {m['id']} is in no group")
        # resources
        self.res = {}
        for name in list(RES) + [n for n, f in self.fluids.items() if f["made"] and f["used"]]:
            self.res.setdefault(name, "r-" + slug(name))
        made, used = defaultdict(list), defaultdict(list)
        for mid, (takes, gives, note) in WORK.items():
            for t in takes:
                for one in t.lstrip("?").split("/"):
                    used[one].append(mid)
            for one in gives:
                made[one].append(mid)
        for one in list(made) + list(used):
            if one not in self.res:
                problems.append(f"processes.py: no resource {one}")
        self.made, self.used = made, used
        for name, url in self.res.items():
            self.pages[url] = name
        self.extra = {}
        for p in sorted(DOCS.glob("*/*.md")):
            _, fm, body = p.read_text(encoding="utf-8").split("---", 2)
            meta = dict(re.findall(r"^(\w+): (.*)$", fm, re.M))
            name = p.stem if p.parent.name == "pages" else f"{p.parent.name}-{p.stem}"
            self.extra[name] = dict(meta, name=name, dir=p.parent.name, body=body.strip())
            self.pages[name] = meta["title"]
            for i in meta.get("items", "").split():
                self.page_of[i] = name
        for k in ("index", "machines", "singles", "processes", "resources", "find", "items", "quests", "tutorials", "howtos"):
            self.pages[k] = k
        # which lessons a page carries
        self.lessons = defaultdict(list)
        for key, q in self.quests.items():
            ids = [q["icon"]] + [i for t in q.get("tasks", []) for i in t.get("items", [])]
            url = None
            for name, x in self.extra.items():
                if any(key == k or k.endswith("*") and key.startswith(k[:-1]) for k in x.get("lessons", "").split()):
                    url = name
            if not url:
                for i in ids:
                    ref = f"{i['id']}:{i.get('damage', 0)}"
                    u = self.page_of.get(ref)
                    if u and (u in self.by_id or u in {m["url"] for m in self.single}):
                        url = u
                        break
            if not url:
                url = next((self.page_of[r] for r in (f"{i['id']}:{i.get('damage', 0)}" for i in ids) if r in self.page_of), None)
            url = url or "steam-lessons"
            if url not in self.pages:
                problems.append(f"lesson {key} has no page")
            self.lessons[url].append(key)
            self.lesson_url[key] = f"{url}.html#{slug('lesson ' + key)}"
        self.make_words()

    # ---- links

    def make_words(self):
        """Every word that becomes a link when a text mentions it."""
        w = {}
        shy = set("Water Steam EU Oil Ore Air Logs Steel Seeds Crops Concrete Components Acids Froth Plasma Computation Fuel Glue "
                  "Milk Honey Wine Blood Pollution Biomass Ember Essentia Algae Naphtha Antimatter Lava Antimatter Charcoal".split())
        for name, url in self.res.items():
            if name in RES:
                if name not in shy:
                    w[name] = url
                for a in RES[name][1]:
                    w[a] = url
            elif name not in shy and (" " in name or len(name) > 8) and not name.startswith("Molten "):
                w[name] = url
        for a, r in (("water", "Water"), ("steam", "Steam"), ("Ember Shards", "Ember"), ("lava", "Lava")):
            w[a] = self.res[r]
        for name, url in list(w.items()):
            if name in RES or name in self.res:
                low = name.lower()
                if " " in name and low not in w and not re.search(r"\d|IC2|UU", name):
                    w[low] = url
        for ref, name in self.items["names"].items():
            if ref.startswith("valiertweaks:") and ref in self.page_of:
                w.setdefault(re.sub(r" \((Basic|[A-Za-z]+V)\)$| Controller$", "", name), self.page_of[ref])
        for g in self.guide.values():
            if g["name"] != "index" and " " in g["title"]:
                w.setdefault(g["title"], g["name"])
        for m in sorted(self.by_id.values(), key=lambda m: m["kind"] == "solo", reverse=True):
            w[m["title"]] = m["url"]
        for x in self.extra.values():
            for a in filter(None, x.get("words", "").split(", ")):
                w[a] = x["name"]
        self.words = w
        self.word_re = re.compile(r"(?<![\w-])(" + "|".join(re.escape(html.escape(x)) for x in sorted(w, key=len, reverse=True)) + r")(?![\w-])")

    def autolink(self, s, here):
        """Links the first mention of a thing in each chapter. Leaves headings, links and code alone."""
        out, skip, seen = [], 0, set()
        for part in re.split(r"(<[^>]+>)", s):
            if part.startswith("<"):
                t = re.match(r"<(/?)(\w+)", part)
                if t:
                    if t[2] == "h2" and not t[1]:
                        seen = set()
                    if t[2] in ("a", "code", "h1", "h2", "h3", "h4", "summary", "th", "button", "figcaption"):
                        skip += -1 if t[1] else 1
                out.append(part)
            elif skip or not part.strip():
                out.append(part)
            else:
                def link(m):
                    url = self.words[html.unescape(m[1])]
                    if url == here or url in seen:
                        return m[1]
                    seen.add(url)
                    return f'<a href="{url}.html">{m[1]}</a>'
                out.append(self.word_re.sub(link, part))
        return "".join(out)

    def a(self, url, text=None):
        if url.split("#")[0] not in self.pages:
            problems.append(f"no page {url}")
        page, _, anchor = url.partition("#")
        return f'<a href="{page}.html{"#" + anchor if anchor else ""}">{text or E(self.pages.get(page, page))}</a>'

    # ---- pieces

    def name(self, ref):
        n = self.items["names"].get(ref)
        if not n:
            problems.append(f"no name for {ref}")
        return n or ref

    def icon(self, ref, size=32):
        stem = ref.replace(":", "-")
        return f'<img class="ico" src="icons/{stem}.png" width="{size}" height="{size}" alt="">' if stem in self.icons else ""

    def machine(self, mid, note=""):
        m = self.by_id[mid]
        return f'<a class="chip m" href="{m["url"]}.html">{self.icon(m["item"], 28)}<span>{E(m["label"])}</span></a>{note}'

    def resource(self, name):
        c = RES.get(name, [None])[0] or f"hsl({sum(map(ord, name)) * 47 % 360} 45% 60%)"
        return f'<a class="chip r" href="{self.res[name]}.html"><i style="background:{c}"></i><span>{E(name)}</span></a>'

    def stuff(self, s):
        """'1,000 mB Hydrogen' with its link."""
        m = re.match(r"([\d,]+ mB) (.+)$", s)
        return f'{m[1]} <a href="{self.res[m[2]]}.html">{E(m[2])}</a>' if m and m[2] in self.res else E(s)

    def tile(self, i):
        if not i:
            return '<span class="t"></span>'
        ref, n = i["id"], i.get("n", 1)
        name = self.name(ref)
        many = f" (or {i['any'] - 1} other kinds)" if i.get("any", 1) > 1 else ""
        pic, num = self.icon(ref, 40), f"<b>{n}</b>" if n > 1 else ""
        inner = (pic or f"<small>{E(name)}</small>") + num
        url = self.page_of.get(ref)
        return f'<a class="t" href="{url}.html" title="{E(name)}">{inner}</a>' if url else f'<span class="t" title="{E(name + many)}">{inner}</span>'

    def recipe(self, ref, r):
        ins = [i for i in r["in"] if i]
        count, order = defaultdict(int), []
        for i in ins:
            k = (i["id"], i.get("any", 1) > 1)
            if k not in count:
                order.append(k)
            count[k] += i.get("n", 1)
        words = ", ".join((f"{count[k]:,} × " if count[k] else "") + E(self.name(k[0])) + (" or alike" if k[1] else "") + ("" if count[k] else " (stays)") for k in order)
        words += "".join(f", {self.stuff(x)}" for x in r.get("fluids", []))
        out = f'<span class="t o">{self.icon(ref, 40) or "<small>" + E(self.name(ref)) + "</small>"}{"<b>%d</b>" % r["makes"] if r.get("makes", 1) > 1 else ""}</span>'
        if r["kind"] == "table":
            w = r["w"]
            grid = "".join(self.tile(r["in"][y * w + x] if x < w and y * w + x < len(r["in"]) else None) for y in range(3) for x in range(3))
            how, grid = "Crafting table", f'<span class="g3">{grid}</span>'
        else:
            grid = f'<span class="gx">{"".join(self.tile(i) for i in ins)}</span>'
            how = "Crafting table, in any order" if r["kind"] == "loose" else E(r.get("page", r["kind"]))
            if r.get("eut"):
                how += f' · {r["eut"]:,} EU/t · {r["ticks"] / 20:g} s'
        return f'<div class="recipe"><div class="how">{how}</div><div class="line">{grid}<span class="arrow">→</span>{out}</div><div class="words">{words}</div></div>'

    def recipes(self, ref, open_=True):
        ref = ref if re.search(r":\d+$", ref) else ref + ":0"
        rs = self.items["recipes"].get(ref)
        if not rs:
            return ""
        shown, rest = rs[:2], rs[2:6]
        return f'<h3>{self.icon(ref, 24)} {E(self.name(ref))}</h3>' + '<div class="recipes">' + "".join(self.recipe(ref, r) for r in shown) + "</div>" + (
            f'<details><summary>{len(rest)} more ways to make it</summary><div class="recipes">' + "".join(self.recipe(ref, r) for r in rest) + "</div></details>" if rest else "")

    # ---- text

    def inline(self, s):
        if "{{@" in s:
            return "".join(self.face(x[2:-2]) if x.startswith("{{@") else self.inline(x) if x else "" for x in re.split(r"(\{\{@[^}]+\}\})", s))
        keep = []

        def tag(m):
            keep.append(m)
            return f"\0{len(keep) - 1}\0"
        s = re.sub(r'<ItemImage id="([^"]+)"\s*/>', lambda m: tag(self.icon(m[1], 28)), s)
        s = re.sub(r'<ItemLink id="([^"]+)"\s*/>', lambda m: tag(self.a(self.page_of[m[1]], E(self.name(m[1]))) if m[1] in self.page_of else E(self.name(m[1]))), s)
        s = re.sub(r"`([^`]+)`", lambda m: tag(f"<code>{E(m[1])}</code>"), s)
        s = html.escape(s, quote=False)

        def link(m):
            t, u = m[1], html.unescape(m[2])
            if u.startswith("http"):
                return f'<a href="{E(u)}">{t}</a>'
            if u.startswith("lesson:"):
                if u[7:] not in self.lesson_url:
                    problems.append(f"no lesson {u}")
                return f'<a href="{self.lesson_url.get(u[7:], "")}">{t}</a>'
            if u.startswith("#"):
                return f'<a href="{u}">{t}</a>'
            return self.a(re.sub(r"\.(md|html)", "", u), t)
        s = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", link, s)
        s = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", s)
        s = re.sub(r"(?<![\w*])\*([^*\n]+)\*(?![\w*])", r"<em>\1</em>", s)
        for _ in range(2):
            s = re.sub("\0(\\d+)\0", lambda m: keep[int(m[1])], s)
        return s

    def markdown(self, text, up=0):
        lines, out, i = text.replace("\r", "").split("\n"), [], 0
        self.letters = {"C": "Controller"}
        for m in re.finditer(r'<ItemLink id="([^"]+)"\s*/> \| \*\*(\w)\*\*', text):
            self.letters[m[2]] = self.name(m[1])
        for m in re.finditer(r"\*\*([A-Z])\*\* ([A-Za-z][\w' -]+?)(?=[,.;]| comes| come)", text):
            self.letters.setdefault(m[1], m[2])
        while i < len(lines):
            l = lines[i]
            if not l.strip():
                i += 1
            elif l.lstrip().startswith("<GameScene"):
                while "</GameScene>" not in lines[i]:
                    i += 1
                i += 1
            elif l.startswith("<FloatingImage"):
                i += 1  # it stands in the info box
            elif l.startswith("<RecipesFor"):
                out.append(self.recipes(re.search(r'id="([^"]+)"', l)[1]))
                i += 1
            elif l.startswith("{{"):
                out.append(self.block(l.strip()[2:-2]))
                i += 1
            elif re.match(r"#{1,5} ", l):
                n = min(len(l) - len(l.lstrip("#")) + up, 4)
                t = self.inline(l.lstrip("# "))
                out.append(f'<h{n} id="{slug(re.sub("<[^>]+>", "", t))}">{t}</h{n}>')
                i += 1
            elif l.startswith("```"):
                j = i + 1
                while j < len(lines) and not lines[j].startswith("```"):
                    j += 1
                out.append("<pre><code>" + html.escape("\n".join(lines[i + 1:j])) + "</code></pre>")
                i = j + 1
            elif l.startswith("|"):
                rows = []
                while i < len(lines) and lines[i].startswith("|"):
                    rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                    i += 1
                out.append(self.table(rows))
            elif re.match(r"- Floors? [\d–-]+ · ", l):
                floors = []
                while i < len(lines) and lines[i].startswith("- Floor"):
                    a, b = lines[i][2:].split(" · ", 1)
                    floors.append((a, [r.strip() for r in b.strip().split("/")]))
                    i += 1
                out.append(self.floors([(a, [list(r) for r in rows[::-1]]) for a, rows in floors], True))
            elif re.match(r"\s*([-*]|\d+\.) ", l):
                out.append("")
                i = self.list(lines, i, out)
            elif l.startswith(">"):
                q = []
                while i < len(lines) and lines[i].startswith(">"):
                    q.append(lines[i][1:].strip())
                    i += 1
                out.append(f'<aside class="note">{self.inline(" ".join(q))}</aside>')
            else:
                p = []
                while i < len(lines) and lines[i].strip() and not re.match(r"(#{1,5} |```|\||>|<GameScene|<RecipesFor|<FloatingImage|\{\{|\s*([-*]|\d+\.) )", lines[i]):
                    p.append(lines[i].strip())
                    i += 1
                if not p:
                    problems.append("stuck at: " + lines[i][:80])
                    i += 1
                    continue
                t = " ".join(p)
                for drop in (r"Finished\. Below are the blocks it is built from: place the last one and it turns into this\.", r"Drag the picture to turn it\.",
                             r"Under it, the \*\*Tier\*\* slider changes[^.]*\.", r"The \*\*Layer\*\* slider takes it apart layer by layer\.", r"Point at a block to see what goes there\.",
                             r"Hold G over it for the building, layer by layer\."):
                    t = re.sub(drop, "", t)
                if t.strip():
                    out.append(f"<p>{self.inline(t.strip())}</p>")
        return "\n".join(x for x in out if x)

    def list(self, lines, i, out):
        items, ordered = [], bool(re.match(r"\s*\d+\.", lines[i]))
        base = len(lines[i]) - len(lines[i].lstrip())
        while i < len(lines):
            l = lines[i]
            ind = len(l) - len(l.lstrip())
            m = re.match(r"\s*([-*]|\d+\.) +(.*)", l)
            if m and ind == base and bool(re.match(r"\s*\d+\.", l)) == ordered:
                items.append(m[2])
            elif m and ind > base and items:
                sub = []
                i = self.list(lines, i, sub)
                items[-1] += "\1" + sub[-1]
                continue
            elif l.strip() and ind > base and items:
                items[-1] += " " + l.strip()
            else:
                break
            i += 1
        t = "ol" if ordered else "ul"
        li = lambda x: self.inline(x.split("\1")[0]) + "".join(x.split("\1")[1:])
        out.append(f"<{t}>" + "".join(f"<li>{li(x)}</li>" for x in items) + f"</{t}>")
        return i

    def table(self, rows):
        head, body = rows[0], [r for r in rows[1:] if not all(re.fullmatch(r":?-*:?", c) for c in r)]
        if any(re.match(r"Layer \d+", c) for c in head):  # a drawing in letters
            layers = []
            for k, h in enumerate(head):
                if h.startswith("Layer"):
                    layers.append((h, [r[k].split() if k < len(r) else [] for r in body]))
            return self.floors(layers, False)
        cells = lambda r, t: "".join(f"<{t}>{self.inline(c)}</{t}>" for c in r)
        top = "" if not any(head) else f"<thead><tr>{cells(head, 'th')}</tr></thead>"
        return f'<div class="wide"><table>{top}<tbody>{"".join("<tr>" + cells(r, "td") + "</tr>" for r in body)}</tbody></table></div>'

    TONE = {"Arcane Machine Casing": "#6f6a7d", "Arcane Brick Casing": "#9c5f4a", "Reinforced Brass Frame": "#c99a3e", "Brass-Bound Boiler Shell": "#c99a3e",
            "Arcane Sight Frame": "#6ec3d8", "Ember Glass Tank": "#e8873a", "Spindle Housing": "#8d6bd0", "Runic Brass Core": "#8d6bd0", "Arcane Chimney": "#4d4a55",
            "Service Casing": "#58a06a", "Controller": "#e2483d"}

    def floors(self, floors, turned):
        """Layers drawn as coloured squares, seen from above, front at the bottom."""
        used, figs, k = {}, [], 0
        while k < len(floors):
            e = k
            while e + 1 < len(floors) and floors[e + 1][1] == floors[k][1]:
                e += 1
            n = [re.search(r"\d+", floors[x][0])[0] for x in (k, e)]
            cap = f"Layer {n[0]}" if k == e else f"Layers {n[0]} to {n[1]}"
            rows = []
            for r in floors[k][1]:
                tds = []
                for c in r:
                    if c in "-.·":
                        tds.append("<td></td>")
                        continue
                    name = self.letters.get(c, "You place this")
                    used[c] = name
                    tds.append(f'<td style="background:{self.tone(c, name)}" title="{E(name)}">{E(c)}</td>')
                rows.append("<tr>" + "".join(tds) + "</tr>")
            figs.append(f'<figure><table class="layer">{"".join(rows)}</table><figcaption>{cap}</figcaption></figure>')
            k = e + 1
        key = "".join(f'<li><i style="background:{self.tone(c, n)}">{E(c)}</i>{E(n)}</li>' for c, n in used.items())
        return f'<div class="floors">{"".join(figs)}</div><ul class="key">{key}</ul><p class="dim">Seen from above. The bottom layer comes first, and the front is at the bottom of each drawing.</p>'

    def tone(self, c, name):
        return self.TONE.get(name) or ["#8fae5d", "#b0708f", "#5f86b8", "#b8a27c"][ord(c) % 4]

    def lesson(self, key, head="h3", full=True):
        """A quest's text as a chapter."""
        q = self.quests[key]
        plain = lambda s: re.sub("§.", "", s)
        i = f"{q['icon']['id']}:{q['icon'].get('damage', 0)}"
        out, items, note = [], None, None

        def flush():
            nonlocal items
            if items:
                out.append(f"<{items[0]}>" + "".join(f"<li>{x}</li>" for x in items[1]) + f"</{items[0]}>")
            items = None
        text = re.sub(r"\[note\](.*?)\[/note\]", lambda m: "\n>" + m[1].replace("\n", " ") + "\n", q["desc"], flags=re.S)
        for l in text.split("\n"):
            m = re.fullmatch(r"§e([^§]+?):?§r:?\s*", l.strip())
            g = re.match(r"§e([^§]+?):?§r:?\s+(\S.*)", l.strip())
            fmt = lambda s: re.sub(r"§l|§r|§.", "", re.sub(r"§[65bdac]([^§]+)§r", r"<strong>\1</strong>", html.escape(s, quote=False)))
            b = re.match(r"\s*(-|\d+\.) (.*)", plain(l))
            if m:
                flush()
                out.append(f"<h4>{E(m[1])}</h4>")
            elif g:
                flush()
                out.append(f"<h4>{E(g[1])}</h4><p>{fmt(g[2])}</p>")
            elif b:
                t = "ul" if b[1] == "-" else "ol"
                if not items or items[0] != t:
                    flush()
                    items = [t, []]
                items[1].append(fmt(re.sub(r"^\s*(§.)*(-|\d+\.)(§.)* ?", "", l)))
            elif l.startswith(">"):
                flush()
                out.append(f'<aside class="note">{fmt(l[1:])}</aside>')
            elif l.strip():
                flush()
                out.append(f"<p>{fmt(l)}</p>")
        flush()
        req = [k for k in (r if isinstance(r, str) else r.get("key") for r in q.get("requires", [])) if k in self.quests]
        before = f'<p class="dim">Comes after {", ".join(f"""<a href="{self.lesson_url[r]}">{E(plain(self.quests[r]["name"]))}</a>""" for r in req[:4])}.</p>' if req else ""
        return f'<section class="lesson" id="{slug("lesson " + key)}"><{head}>{self.icon(i, 28)} {E(plain(q["name"]))}</{head}>{"".join(out)}{before}</section>'

    # ---- processes

    def takes(self, mid):
        takes, gives, note = WORK[mid]
        one = lambda t: ('<small class="dim">if you like</small> ' if t[0] == "?" else "") + ' <small class="dim">or</small> '.join(self.resource(x) for x in t.lstrip("?").split("/"))
        return [one(t) for t in takes], [self.resource(g) for g in gives], note

    def makers(self, name, skip=None, n=99):
        """Our machines that make a resource, the ones named by hand first."""
        ids = list(self.made[name])
        for i, *_ in self.fluids.get(name, {"made": []})["made"]:
            if self.machines[i]["id"] not in ids:
                ids.append(self.machines[i]["id"])
        return [i for i in ids if i != skip][:n]

    def users(self, name, skip=None, n=99):
        ids = list(self.used[name])
        for i, _ in sorted(self.fluids.get(name, {"used": []})["used"], key=lambda x: -x[1]):
            if self.machines[i]["id"] not in ids:
                ids.append(self.machines[i]["id"])
        return [i for i in ids if i != skip][:n]

    def linked(self, m):
        """What a machine takes and who makes that, what it gives and who wants that."""
        mid, out = m["id"], []
        takes, gives, note = WORK.get(mid, ([], [], ""))
        i = next((k for k, x in enumerate(self.machines) if x["id"] == mid), None)
        if i is not None and m["modes"]:  # the best known of what its recipe lists hold
            known = [r for r in RES if r in self.fluids]
            named = {x for t in takes for x in t.lstrip("?").split("/")}
            takes = takes + [r for r in known if r not in named and any(k == i for k, _ in self.fluids[r]["used"])][:8]
            gives = gives + [r for r in known if r not in gives and any(x[0] == i for x in self.fluids[r]["made"])][:8]
        if not takes and not gives:
            return ""
        out.append('<h2 id="linked">Linked processes</h2>')
        if note:
            out.append(f"<p>{E(note)}</p>")

        def rows(names, who, verb, none):
            r = []
            for t in names:
                for k, name in enumerate(t.lstrip("?").split("/")):
                    ids = who(name, mid)
                    more = f' <a class="more" href="{self.res[name]}.html">and {len(ids) - 3} more</a>' if len(ids) > 3 else ""
                    lead = '<small class="dim">or</small> ' if k else '<small class="dim">if you like</small> ' if t[0] == "?" else ""
                    r.append(f'<tr><td>{lead}{self.resource(name)}</td><td>{"".join(self.machine(x) for x in ids[:3]) or none}{more}</td></tr>')
            return r
        if takes:
            out.append('<div class="wide"><table class="link"><thead><tr><th>It takes</th><th>Made in</th></tr></thead><tbody>' + "".join(
                rows(takes, self.makers, "Made in", '<span class="dim">None of ours. See NEI.</span>')) + "</tbody></table></div>")
        if gives:
            out.append('<div class="wide"><table class="link"><thead><tr><th>It gives</th><th>Used in</th></tr></thead><tbody>' + "".join(
                rows(gives, self.users, "Used in", '<span class="dim">Anything that wants it</span>')) + "</tbody></table></div>")
        ch = [c for c in CHAINS if any("m:" + mid in row for row in c[3])]
        if ch:
            out.append("<h3>In a line with others</h3>" + "".join(self.chain(c, mid) for c in ch[:3]))
        return "".join(out)

    def chain(self, c, here=None, head="h4"):
        rows = []
        for row in c[3]:
            s = []
            for x in row:
                if x.startswith("m:"):
                    s.append(self.machine(x[2:]).replace('class="chip m"', 'class="chip m here"') if x[2:] == here else self.machine(x[2:]))
                elif x.startswith("r:"):
                    if x[2:] not in self.res:
                        problems.append(f"chain {c[0]}: no resource {x}")
                        continue
                    s.append(self.resource(x[2:]))
                else:
                    s.append(f'<span class="chip">{E(x)}</span>')
            rows.append('<div class="chain">' + '<span class="arrow">→</span>'.join(s) + "</div>")
        return f'<div class="card" id="{c[0]}"><{head}><a href="processes.html#{c[0]}">{E(c[1])}</a></{head}><p class="dim">{E(c[2])}</p>{"".join(rows)}</div>'

    def block(self, what):
        kind, _, arg = what.partition(" ")
        if kind == "chain":
            return self.chain(next(c for c in CHAINS if c[0] == arg))
        if kind == "machines":
            return '<p class="chips">' + "".join(self.machine(x) for x in arg.split()) + "</p>"
        if kind == "resources":
            return '<p class="chips">' + "".join(self.resource(x.strip()) for x in arg.split(",")) + "</p>"
        if kind == "recipe":
            return self.recipes(arg)
        if kind == "flow":  # blocks and the pipe faces between them; @ is a face with its mode
            return '<div class="chain flow">' + '<span class="arrow">→</span>'.join(self.face(x.strip()) for x in arg.split("|")) + "</div>"
        if kind == "plan":
            return self.plan(*P["PLANS"][arg])
        if kind == "lesson":
            return self.lesson(arg)
        if kind == "lessons":
            pre = arg.rstrip("*")
            ks = [k for k in self.lessons[self.here] if k == arg or arg.endswith("*") and k.startswith(pre)]
            top = '<ul class="cols3">' + "".join(f'<li><a href="#{slug("lesson " + k)}">{E(re.sub("§.", "", self.quests[k]["name"]))}</a></li>' for k in ks) + "</ul>"
            return (top if len(ks) > 5 else "") + "".join(self.lesson(k) for k in ks)
        if kind == "readme":
            return self.readme(arg)
        problems.append(f"unknown block {what}")
        return ""

    def plan(self, name, w, d, halls, aisles):
        """A floor plan from above: every hall in its real size, its controller on the aisle."""
        u, out, taken = 24, [], {}
        for n, mid, what, x, z, hw, hd in halls:
            m = self.by_id[mid]
            size = re.search(r"(\d+) wide, (\d+) deep and", (GUIDE / "_en_us" / f"{mid}.md").read_text(encoding="utf-8")) if m["kind"] == "grand" else None
            if size and (int(size[1]), int(size[2])) != (hw, hd):
                problems.append(f"plan {name}: {mid} is {size[1]} x {size[2]}")
            for q in ((a, b) for a in range(x, x + hw) for b in range(z, z + hd)):
                if q in taken or q[0] >= w or q[1] >= d:
                    problems.append(f"plan {name}: {n} stands in {taken.get(q, 'the wall')}")
                taken[q] = n
            cx, small = (x + hw / 2) * u, hw == 1
            box = f'<rect x="{x * u + 1}" y="{z * u + 1}" width="{hw * u - 2}" height="{hd * u - 2}" rx="4"/>'
            if small:
                text = f'<text class="n" x="{cx}" y="{(z + .5) * u + 5}">{n}</text>'
            else:
                near = min(aisles, key=lambda q: abs(q[2] - (z + hd / 2)))[2]
                c = (z + hd - .5 if near > z else z + .5) * u
                words, lines = E(m["label"].replace("Runic ", "").replace("Arcane ", "")).split(), [""]
                for t in words:
                    lines[-1:] = [lines[-1] + " " + t] if len(lines[-1]) + len(t) < 15 else [lines[-1], t]
                top = (z + (.2 if near > z else .9)) * u + 12
                text = f'<text class="n" x="{cx}" y="{top}">{n}</text>' + "".join(f'<text x="{cx}" y="{top + 15 + 13 * i}">{t.strip()}</text>' for i, t in enumerate(t for t in lines if t)) + f'<text class="w" x="{cx}" y="{top + 15 + 13 * sum(1 for t in lines if t)}">{E(what)}</text><circle cx="{cx}" cy="{c}" r="5"/>'
            out.append(f'<a href="{m["url"]}.html"><title>{E(n + ": " + m["label"])}</title>{box}{text}</a>')
        for t, x, z in aisles:
            out.append(f'<text class="aisle" x="{x * u}" y="{z * u}">{E(t)}</text>')
        return f'<div class="wide"><svg class="plan" viewBox="0 0 {w * u} {d * u}" width="{w * u}" height="{d * u}" role="img" aria-label="{E(name)}, seen from above">{"".join(out)}</svg></div><p class="dim">Seen from above, one hall in its real size: {w} by {d} blocks in all. The dot is the controller. Click a hall for its page.</p>'

    def face(self, x):
        if x.startswith("@"):
            return f'<b class="face {re.sub("[^a-z]", "", x[1:].split(",")[0].lower())}">{E(x[1:])}</b>'
        m = next((m for m in self.machines if m["title"] == x), None)
        return self.machine(m["id"]) if m else f'<span class="chip">{E(x)}</span>'

    def readme(self, head):
        """A chapter of the README, as reference."""
        t = (REPO / "README.md").read_text(encoding="utf-8")
        m = re.search(rf"^## {re.escape(head)}.*?\n(.*?)(?=^## )", t, re.M | re.S)
        if not m:
            problems.append(f"README has no chapter {head}")
            return ""
        body = re.sub(r"!\[[^\]]*\]\([^)]*\)", "", m[1])
        body = re.sub(r"\[([^\]]+)\]\((?!http)[^)]*\)", r"\1", body)
        body = re.sub(r" \((?:since )?\d\.\d+\.\d+(?:[;,][^()]*)?\)", "", body)  # which version brought it: not for a handbook
        return self.markdown(body, 1)

    # ---- pages

    def write(self, url, title, body, kind, words="", box="", crumb=""):
        body = self.autolink(body, url)
        heads = re.findall(r'<h2 id="([^"]+)">(.*?)</h2>', body)
        toc = ('<nav class="toc"><b>On this page</b><ol>' + "".join(f'<li><a href="#{i}">{re.sub("<[^>]+>", "", t)}</a></li>' for i, t in heads) + "</ol></nav>") if len(heads) > 3 and url != "index" else ""
        side = "".join(f'<h4>{h}</h4><ul>' + "".join(f'<li><a href="{u}.html"{" class=on" if u == url else ""}>{t}</a></li>' for u, t in ls) + "</ul>" for h, ls in self.side)
        first = re.search(r"<p>(.*?)</p>", body, re.S)
        desc = re.sub(r"\s+", " ", re.sub("<[^>]+>", "", first[1]))[:150] if first else title
        f = DOCS / "soon.txt"  # what the server doesn't have yet: "<page> <version>" a line, or "<page> <version> <what of it>"; take them out at go-live
        late = {x[0]: x[1:] for x in (l.split(None, 2) for l in f.read_text("utf8").splitlines()) if len(x) > 1} if f.exists() else {}
        soon = "" if url not in late else f'<div class="note">New in version {late[url][0]}, not on the server yet: {E(late[url][1])}</div>' if len(late[url]) > 1 \
            else f'<div class="note">Comes with version {late[url][0]}. It is not on the server yet.</div>'
        page = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{E(title)} · Valier Wiki</title><meta name="description" content="{E(html.unescape(desc))}"><link rel="icon" href="icons/valiertweaks-machine_part-4.png"><script>try{{var t=localStorage.getItem("valier-theme");if(t)document.documentElement.dataset.theme=t}}catch(e){{}}</script><link rel="stylesheet" href="style.css"></head><body>
<header><a class="brand" href="index.html"><img src="icons/valiertweaks-machine_part-4.png" width="30" height="30" alt="">Valier Wiki</a>
<div class="search"><input id="q" type="search" placeholder="Search machines, fluids, guides" aria-label="Search" autocomplete="off"><div id="hits" hidden></div></div><button id="theme" type="button" hidden></button></header>
<div class="cols"><details class="side" id="side"><summary>Menu</summary><nav>{side}</nav></details>
<main>{f'<div class="crumb">{crumb}</div>' if crumb else ''}<h1>{E(title)}</h1>{soon}{box}{toc}{body}</main></div>
<footer>Valier Tweaks {self.version} for GT New Horizons 2.9.2. Written from the same texts as the in-game guide and quest book. Not an official GTNH or Mojang page.</footer>
<script src="search.js" defer></script><script src="app.js" defer></script></body></html>"""
        (self.out / f"{url}.html").write_text(page, encoding="utf-8")
        self.written.add(url)
        self.search.append([title, url, kind, words])

    def infobox(self, m, g=None):
        rows, text = [], g["body"] if g else ""
        rows.append(("Kind", KIND[m["kind"]]))
        size = re.search(r"(\d+) wide, (\d+) deep and (\d+) high", text)
        if size:
            rows.append(("Size", f"{size[1]} × {size[2]} × {size[3]}"))
        core = re.search(r"\bFit an? \**(" + "|".join(CORES) + r")\b", text)
        m["core"] = core[1] if core else ""
        if core:
            rows.append(("Lowest core", self.a("voltage_cores", core[1])))
        nei = [n for _, n, _ in m["modes"]]
        if nei:
            rows.append(("NEI pages", ", ".join(E(n) for n in dict.fromkeys(nei))))
            rows.append(("Recipes", f"{sum(n for *_, n in m['modes']):,}"))
        rows.append(("Item", f"<code>{E(m['item'])}</code>"))
        pic = self.guide_picture(text)
        top = f'<img src="{pic}" alt="{E(m["title"])}, finished">' if pic else self.icon(m["item"], 96)
        return f'<aside class="box"><b>{E(m["title"])}</b>{top}<dl>' + "".join(f"<dt>{a}</dt><dd>{b}</dd>" for a, b in rows) + "</dl></aside>"

    def guide_picture(self, text):
        p = re.search(r'<FloatingImage src="([^"]+)"', text)
        return p[1].lstrip("/") if p else None

    def lead(self, body):
        """The guide's own title goes: the page has one."""
        return re.sub(r"\A(\s*<FloatingImage[^\n]*\n|\s)*# [^\n]*\n", lambda m: "".join(x + "\n" for x in m[0].split("\n") if x.startswith("<Floating")), body)

    def build(self):
        out = self.out
        if out.exists():
            if not (out / "search.js").exists() and any(out.iterdir()):
                sys.exit(f"{out} is not a wiki folder; not emptying it")
            shutil.rmtree(out)
        out.mkdir(parents=True)
        shutil.copytree(DOCS / "icons", out / "icons")
        shutil.copytree(GUIDE / "pictures", out / "pictures")
        shutil.copyfile(HERE / "style.css", out / "style.css")
        shutil.copyfile(HERE / "app.js", out / "app.js")
        self.written = set()
        t = lambda d: [(x["name"], E(x["title"])) for x in sorted(self.extra.values(), key=lambda x: int(x.get("order", 99))) if x["dir"] == d and x.get("nav") != "no"]
        self.side = [("Start here", [("index", "Home"), ("tutorials", "Tutorials"), ("howtos", "How-tos"), ("quests", "Quest book")]),
                     ("Machines", [("machines", "Multiblocks"), ("singles", "Single blocks"), ("voltage_cores", "Voltage Cores"), ("magic", "Magical fuel"), ("blocks", "Machine blocks")]),
                     ("Processes", [("processes", "Process chains"), ("resources", "Resources and fluids"), ("find", "What makes it?")]),
                     ("Networks and storage", t("pages")),
                     ("More", [("items", "All our items")])]
        solo = {m["url"] for m in self.single}
        for g in self.guide.values():
            if g["name"] == "index":
                continue
            m = self.by_id.get(g["name"])
            m = m if m and m["url"] == g["name"] else None
            self.here = g["name"]
            body = self.markdown(self.lead(g["body"]))
            box, kind, crumb = "", "Guide", '<a href="index.html">Home</a>'
            pic = self.guide_picture(g["body"])
            if m:
                box, kind, crumb = self.infobox(m, dict(body="") if g["name"] in self.told else g), KIND[m["kind"]], '<a href="machines.html">Multiblocks</a>' if m["kind"] != "solo" else '<a href="singles.html">Single blocks</a>'
            elif pic:
                body = f'<img class="lead" src="{pic}" alt="">' + body
            else:  # a page about several machines
                ms = [x for x in self.by_id.values() if x["item"] in g["items"]]
                if ms:
                    body = '<p class="chips">' + "".join(self.machine(x["id"]) for x in ms) + "</p>" + body
            if m:
                h = body.find('<h2 id="blocks')
                h = h if h > 0 else body.find('<h2 id="structure')
                links = self.linked(m)
                body = body + links if h < 0 else body[:h] + links + body[h:]
            les = self.lesson_block(g["name"])
            body += f"<details><summary>The same as a lesson in the quest book</summary>{les}</details>" if les and g["name"] in self.told else les
            self.write(g["name"], m["label"] if m else g["title"], body, kind, self.words_for(m) if m else "", box, crumb)
        for m in self.single:
            self.single_page(m)
        for name, url in self.res.items():
            self.resource_page(name, url)
        for x in self.extra.values():
            self.here = x["name"]
            crumb = {"tutorial": '<a href="tutorials.html">Tutorials</a>', "howto": '<a href="howtos.html">How-tos</a>'}.get(x["dir"], '<a href="index.html">Home</a>')
            body = self.markdown(x["body"])
            nxt = [y for y in self.extra.values() if y["dir"] == x["dir"] == "tutorial" and int(y["order"]) == int(x["order"]) + 1]
            if nxt:
                body += f'<p class="next">Next: {self.a(nxt[0]["name"])}</p>'
            self.write(x["name"], x["title"], body, {"tutorial": "Tutorial", "howto": "How-to"}.get(x["dir"], "Guide"), x.get("words", "").lower() + " " + x.get("find", ""), "", crumb)
        self.lists()
        (out / "search.js").write_text("var SEARCH=" + json.dumps(self.search, ensure_ascii=False, separators=(",", ":")) + ";", encoding="utf-8")
        ms = [[m["label"], m["url"]] for m in self.machines]
        (out / "products.js").write_text("var MACHINES=" + json.dumps(ms, ensure_ascii=False, separators=(",", ":")) + ";var PRODUCTS=" +
                                         (DATA / "products.json").read_text(encoding="utf-8") + ";", encoding="utf-8")

    def words_for(self, m):
        g = [x for t in WORK.get(m["id"], ([], [], ""))[1] for x in [t]]
        return " ".join([n for _, n, _ in m["modes"]] + g).lower()

    def lesson_block(self, url):
        ks = [k for k in self.lessons.get(url, [])]
        return ('<h2 id="lessons">Step by step</h2><p class="dim">From the quest book.</p>' + "".join(self.lesson(k) for k in ks)) if ks else ""

    def single_page(self, m):
        group = next((g for g in self.guide.values() if m["item"] in g["items"] and g["name"] not in ("single_blocks", "grand", "index")), None)
        body = ""
        for g in [group] if group else []:  # its own chapter in a page about several
            short = re.escape(m["title"].replace("Arcane ", ""))
            c = re.search(rf"^#+ [^\n]*{short}\W*\n(.*?)(?=^#+ |\Z)", g["body"], re.M | re.S)
            if c:
                body = self.markdown(c[1].replace("](#", f"]({g['name']}.md#"))
                break
        self.here = m["url"]
        if m["modes"]:
            body = f'<p>It runs GregTech\'s own recipes: {", ".join(f"<strong>{E(n)}</strong>" + (f" ({E(o)})" if o else "") for o, n, _ in m["modes"])} in NEI. ' \
                   f'It does 2 at once at LV and one more with each better {self.a("voltage_cores", "Voltage Core")}, in 80% of the time and for 80% of the EU of GregTech\'s machine. ' \
                   f'{self.a("single_blocks", "How single blocks work")}.</p>' + body
        elif group:
            body += f'<p>All about it, with its numbers: {self.a(group["name"])}.</p>'
        body += self.linked(m)
        r = self.recipes(m["item"])
        body += f'<h2 id="recipe">Recipe</h2>{r}' if r else ""
        body += self.lesson_block(m["url"])
        self.write(m["url"], m["label"], body, KIND["solo"], self.words_for(m), self.infobox(m, dict(body="")), '<a href="singles.html">Single blocks</a>')

    def resource_page(self, name, url):
        f = self.fluids.get(name, {"made": [], "used": []})
        c, _, text = RES.get(name, (None, [], ""))
        body = [f'<p class="big">{self.resource(name).replace("<a ", "<span ").replace("</a>", "</span>")}</p>', f"<p>{E(text)}</p>" if text else ""]
        rows, seen = [], set()
        for mid in self.made[name]:
            t, g, note = self.takes(mid)
            seen.add(mid)
            rows.append(f'<tr><td>{self.machine(mid)}</td><td>{" + ".join(t) or "<span class=dim>Nothing piped in</span>"}</td><td>{E(note)}</td></tr>')
        if rows:
            body.append('<h2 id="made">Made in</h2><div class="wide"><table class="link"><thead><tr><th>Machine</th><th>From</th><th></th></tr></thead><tbody>' + "".join(rows) + "</tbody></table></div>")
        auto = sorted(f["made"], key=lambda x: (len([i for i in x[3] if "Circuit" not in i]), -x[2]))
        if auto:
            r = []
            for i, k, n, ins, outs in auto:
                m = self.machines[i]
                mode, page, _ = m["modes"][k]
                r.append(f'<tr><td>{self.machine(m["id"])}</td><td>{E(page)}{" (" + E(mode) + ")" if mode else ""}</td><td>{" + ".join(self.stuff(x) for x in ins)} → {" + ".join(self.stuff(x) for x in outs)}</td><td class="num">{n:,}</td></tr>')
            t = lambda r: '<div class="wide"><table class="link"><thead><tr><th>Machine</th><th>NEI page</th><th>For example</th><th>Recipes</th></tr></thead><tbody>' + "".join(r) + "</tbody></table></div>"
            h = '<h2 id="recipes">Recipes that make it</h2>' if rows else '<h2 id="made">Made in</h2>'
            body.append(h + t(r[:8]) + (f"<details><summary>{len(r) - 8} more machines</summary>{t(r[8:])}</details>" if len(r) > 8 else ""))
        count = {self.machines[i]["id"]: n for i, n in f["used"]}
        ids = self.users(name)
        if ids:
            r = [f'<tr><td>{self.machine(i)}</td><td>{" + ".join(self.takes(i)[1]) if i in WORK and WORK[i][1] and i in self.used[name] else ""}</td><td class="num">{f"{count[i]:,}" if i in count else ""}</td></tr>' for i in ids]
            t = lambda r: '<div class="wide"><table class="link"><thead><tr><th>Machine</th><th>It gives</th><th>Recipes</th></tr></thead><tbody>' + "".join(r) + "</tbody></table></div>"
            body.append('<h2 id="used">Used in</h2>' + t(r[:10]) + (f"<details><summary>{len(r) - 10} more machines</summary>{t(r[10:])}</details>" if len(r) > 10 else ""))
        ch = [c for c in CHAINS if any("r:" + name in row for row in c[3])]
        if ch:
            body.append('<h2 id="chains">In these processes</h2>' + "".join(self.chain(c) for c in ch))
        if name in ("Ember", "Thaumcraft Shards", "Magical Fuel"):
            body.append(f'<p>Valier Magic has its own wiki, with Ember, starlight and all that is made of them: <a href="{MAGIC}">Valier Magic</a>.</p>')
        self.write(url, name, "".join(body), "Resource", " ".join(RES[name][1]).lower() if name in RES else "", "", '<a href="resources.html">Resources</a>')

    def lists(self):
        def first(m):
            g = self.guide.get(m["url"])
            if g and m["kind"] != "solo" or g and m not in self.single:
                t = self.markdown(self.lead(g["body"]))
            else:
                ks = self.lessons.get(m["url"])
                t = self.lesson(ks[0]) if ks else ""
                w = re.search(r"<h4>Why</h4><p>(.*?)</p>", t, re.S)
                t = f"<p>{w[1]}</p>" if w else t
            p = re.search(r"<p>(.*?)</p>", t, re.S)
            s = re.sub(r"\s+", " ", re.sub("<[^>]+>", "", p[1])) if p else ""
            return re.split(r"(?<=[a-z\d)][.!?]) ", s)[0]
        body = ['<p>Machines you build from blocks. Hold G over a controller in the game for the same page with a model you can turn.</p><p><input class="filter" type="search" placeholder="Filter this list" aria-label="Filter this list"></p>']
        for g, ids in GROUPS.items():
            body.append(f'<h2 id="{slug(g)}">{g}</h2><div class="wide"><table class="link list"><thead><tr><th>Machine</th><th>What it does</th><th>Lowest core</th></tr></thead><tbody>' + "".join(
                f'<tr><td>{self.machine(i)}</td><td>{first(self.by_id[i])}</td><td>{self.by_id[i].get("core", "")}</td></tr>' for i in ids.split() if i in self.by_id) + "</tbody></table></div>")
        self.write("machines", "Multiblocks", "".join(body), "List")
        a = [m for m in self.by_id.values() if m["kind"] == "solo"]
        body = [f'<p>One block for every tier: put in a better {self.a("voltage_cores", "Voltage Core")} instead of building the next machine. {self.a("single_blocks", "How they work")}.</p><p><input class="filter" type="search" placeholder="Filter this list" aria-label="Filter this list"></p>']
        for h, ms in (("Processing", [m for m in a if m["modes"]]), ("With work of their own", [m for m in a if not m["modes"]])):
            body.append(f'<h2 id="{slug(h)}">{h}</h2><div class="wide"><table class="link list"><thead><tr><th>Machine</th><th>{"NEI pages" if ms[0]["modes"] else "What it does"}</th></tr></thead><tbody>' + "".join(
                f'<tr><td>{self.machine(m["id"])}</td><td>{", ".join(E(n) for _, n, _ in m["modes"]) or first(m)}</td></tr>' for m in sorted(ms, key=lambda m: m["title"])) + "</tbody></table></div>")
        self.write("singles", "Single blocks", "".join(body), "List")
        self.write("processes", "Process chains", "<p>What feeds what. Every box leads to its page.</p>" + "".join(self.chain(c, head="h3") for c in CHAINS), "List", "production line chain")
        rest = sorted(n for n in self.res if n not in RES)
        body = '<p>Where a thing comes from in our machines, and what wants it.</p><p><input class="filter" type="search" placeholder="Filter this list" aria-label="Filter this list"></p><h2 id="main">The ones you meet first</h2><p class="chips list">' + \
            "".join(self.resource(n) for n in RES) + f'</p><h2 id="fluids">Every other fluid ({len(rest)})</h2><p class="chips list">' + "".join(self.resource(n) for n in rest) + "</p>"
        self.write("resources", "Resources and fluids", body, "List")
        self.write("find", "What makes it?", f'<p>Type an item or a fluid. You get every machine of ours with a recipe for it. NEI shows the recipe itself.</p><p><input id="find" type="search" placeholder="Iron Plate, Oxygen, Good Electronic Circuit" aria-label="Item or fluid"></p><div id="found"></div><p class="dim">It knows the machines that run GregTech\'s recipe lists. For the others look at {self.a("resources", "Resources and fluids")}.</p><script src="products.js" defer></script>', "List", "recipe finder product")
        names = sorted((n, r) for r, n in self.items["names"].items() if r.startswith("valiertweaks:"))
        self.write("items", "All our items", '<p><input class="filter" type="search" placeholder="Filter this list" aria-label="Filter this list"></p><div class="wide"><table class="link list"><tbody>' + "".join(
            f'<tr><td>{self.icon(r, 32)}</td><td>{self.a(self.page_of[r], E(n)) if r in self.page_of else E(n)}</td><td><code>{E(r)}</code></td></tr>' for n, r in names) + "</tbody></table></div>", "List")
        plain = lambda s: re.sub("§.", "", s)
        body = ["<p>The quest book's lessons, in the order of its pages.</p>"]
        order = defaultdict(list)
        for k, q in self.quests.items():
            order[q["of"]].append(k)
        for key, l in [(x["key"], x) for x in self.lines]:
            if key in order:
                body.append(f'<h2 id="{key}">{E(plain(l["name"]))}</h2><p>{E(plain(l.get("desc", "")))}</p><ul class="cols3">' + "".join(
                    f'<li><a href="{self.lesson_url[k]}">{E(plain(self.quests[k]["name"]))}</a></li>' for k in order[key]) + "</ul>")
        self.write("quests", "Quest book", "".join(body), "List", "lessons quests")
        for d, url, title, text in (("tutorial", "tutorials", "Tutorials", "Read them in this order the first time. Each ends with something that works."), ("howto", "howtos", "How-tos", "One question, one answer.")):
            xs = sorted((x for x in self.extra.values() if x["dir"] == d), key=lambda x: int(x["order"]))
            self.write(url, title, f"<p>{text}</p>" + '<div class="cards">' + "".join(
                f'<a class="card" href="{x["name"]}.html"><b>{E(x["title"])}</b><span>{E(x["text"])}</span></a>' for x in xs) + "</div>", "List")
        home = (DOCS / "home.md").read_text(encoding="utf-8")
        cards = lambda d, n: '<div class="cards">' + "".join(f'<a class="card" href="{x["name"]}.html"><b>{E(x["title"])}</b><span>{E(x["text"])}</span></a>' for x in sorted((x for x in self.extra.values() if x["dir"] == d), key=lambda x: int(x.get("order", 99)))[:n]) + "</div>"
        groups = '<div class="cards">' + "".join(f'<a class="card" href="machines.html#{slug(g)}"><b>{self.icon(self.by_id[v.split()[0]]["item"], 28)} {g}</b><span>{len(v.split())} machines</span></a>' for g, v in GROUPS.items()) + "</div>"
        body = self.markdown(home).replace("<p>TUTORIALS</p>", cards("tutorial", 9)).replace("<p>HOWTOS</p>", cards("howto", 6)).replace("<p>GROUPS</p>", groups)
        self.write("index", "Valier Wiki", body, "List")


def check(out):
    """Every link leads somewhere, every picture is there, no half-made text is left."""
    pages = {p.name: p.read_text(encoding="utf-8") for p in out.glob("*.html")}
    ids = {n: set(re.findall(r'\bid="([^"]+)"', t)) for n, t in pages.items()}
    n = 0
    for name, t in pages.items():
        for u in re.findall(r'(?:href|src)="([^"]+)"', t):
            if u.startswith(("http", "data:")):
                continue
            n += 1
            f, _, a = html.unescape(u).partition("#")
            f = f or name
            if not (out / f).exists():
                problems.append(f"{name}: no file {u}")
            elif a and f in ids and a not in ids[f]:
                problems.append(f"{name}: no place {u}")
        text = re.sub(r"<script.*?</script>|<code>.*?</code>|<[^>]+>", " ", t, flags=re.S)
        for bad in re.findall(r"§.|\*\*|\{\{|\]\(|\x00|<Item|valiertweaks:\S+", text):
            problems.append(f"{name}: left over {bad!r}")
    print(f"{len(pages)} pages, {n:,} links and pictures checked")


if __name__ == "__main__":
    a = argparse.ArgumentParser()
    a.add_argument("--out", type=Path, default=REPO / "build/wiki")
    a.add_argument("--collect", type=Path)
    a.add_argument("--icons", type=Path)
    a = a.parse_args()
    if a.collect:
        collect(a.collect, a.icons)
    s = Site(a.out)
    s.build()
    check(a.out)
    for p in sorted(set(problems)):
        print("PROBLEM", p)
    sys.exit(1 if problems else 0)
