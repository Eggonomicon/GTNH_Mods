package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.storage.ChannelAccess;

import cpw.mods.fml.common.Loader;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.wands.ItemWandCasting;
import thaumcraft.common.lib.research.ResearchManager;

/**
 * 2.32.0, the Auric Observatory: aura nodes kept as stars ({@link Star}). Their vis goes into wands, to Thaumcraft's vis
 * relays and by name ({@link VisTag}) to our machines. It grows them on shards and essentia, and joins two into one by fixed
 * rules. No node stands in the world: its stars are numbers, looked at once a second.
 */
final class ObservatoryWork extends GrandWork {

    static final int MIN_TIER = 3, HOLD = 1024, SHARD = 4, CHARM = 2, EACH = 500, JOINS = 2000;
    static final int[] CAP = { 100, 150, 250, 400, 600, 800, 1000 };
    static final String STARS = "Stars", VIS = "Vis", FEED = "Feed", NEXT = "Next", PAIR = "Pair", LEAVE = "Leave", CRUMBS = "Crumbs", OVER = "Over";
    private static final String A = "A", B = "B", GAIN = "Gain", ATE = "Ate";
    private static final int VIOLET = 0x8A3CFF, GOLD = 0xFFC040;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") && ConfigItems.itemJarNode != null && ConfigBlocks.blockStoneDevice != null;
    }

    /** The node transducer, and the stabilizer it stands over. */
    static ItemStack donor() {
        return new ItemStack(ConfigBlocks.blockStoneDevice, 1, 11);
    }

    static ItemStack second() {
        return new ItemStack(ConfigBlocks.blockStoneDevice, 1, 9);
    }

    // ---- what it holds --------------------------------------------------------------------------------------------------

    static int step(int tier) {
        return Math.max(0, tier - MIN_TIER);
    }

    /** How many stars: four with an HV core, two more with each better one. */
    static int room(int tier) {
        return tier < MIN_TIER ? 0 : Math.min(12, 4 + 2 * step(tier));
    }

    /** As far as it grows one aspect of a star. */
    static int cap(int tier) {
        return CAP[Math.min(CAP.length - 1, step(tier))];
    }

    /** Hundredths of a vis of each primal: 500 vis with an HV core, twice that with each better one. */
    static int store(int tier) {
        return 50_000 << Math.min(12, step(tier));
    }

    /** Its stars as they are loaded; what is saved stays in the hall's own tag. */
    static final class Sky implements VisTag.Giver {

        final TileGrandMachine m;
        final List<Star> stars = new ArrayList<>();
        final int[] vis;
        /** Hundredths of a vis a tick, and what is left over from the last look. */
        final double[] gives = new double[6], part = new double[6];
        int kinds;
        long seen = -1;
        String tagged = "";
        VisSource source;

        Sky(TileGrandMachine m) {
            this.m = m;
            NBTTagList l = m.own.getTagList(STARS, 10);
            for (int i = 0; i < l.tagCount(); i++) {
                Star s = Star.read(l.getCompoundTagAt(i));
                if (s != null) stars.add(s);
            }
            vis = m.own.getIntArray(VIS).length == 6 ? m.own.getIntArray(VIS) : new int[6]; // the saved ones themselves
            count();
        }

        /** From its first star on its vis is saved: the array itself, so what changes in it is saved too. */
        void keep() {
            if (m.own.getIntArray(VIS) != vis) m.own.setIntArray(VIS, vis);
        }

        void count() {
            Arrays.fill(gives, 0);
            int types = 0;
            for (Star s : stars) {
                s.light = light(s);
                types |= 1 << s.type;
            }
            kinds = Integer.bitCount(types);
            for (Star s : stars) for (int p = 0; p < 6; p++) gives[p] += s.gives(p) * Star.sky(kinds);
        }

        Star get(int id) {
            if (id > 0) for (Star s : stars) if (s.id == id) return s;
            return null;
        }

        /** Its stars are others now: saved, counted and shown. */
        void changed() {
            NBTTagList l = new NBTTagList();
            for (Star s : stars) {
                NBTTagCompound t = s.write();
                t.setInteger("ValierStar", s.id);
                l.appendTag(t);
            }
            m.own.setTag(STARS, l);
            keep();
            count();
            m.rows = shown(this);
            m.changed = true;
            m.markDirty();
            m.sync();
        }

        void add(Star s) {
            int n = Math.max(1, m.own.getInteger(NEXT));
            s.id = n;
            m.own.setInteger(NEXT, n + 1);
            stars.add(s);
        }

        @Override
        public int[] vis() {
            return vis;
        }

        @Override
        public void spent() {
            m.markDirty();
        }
    }

    static Sky sky(TileGrandMachine m) {
        if (!(m.live instanceof Sky)) m.live = new Sky(m);
        return (Sky) m.live;
    }

    /** A star's aspects in primals, as Thaumcraft's own energized nodes count them. */
    static int[] light(Star s) {
        int[] n = s.primal.clone();
        if (s.other.isEmpty()) return n;
        AspectList l = new AspectList();
        for (int i = 0; i < 6; i++) if (s.primal[i] > 0) l.add(Aspect.getAspect(Star.PRIMAL[i]), s.primal[i]);
        for (Map.Entry<String, Integer> e : s.other.entrySet()) {
            Aspect a = Aspect.getAspect(e.getKey());
            if (a != null) l.add(a, e.getValue());
        }
        AspectList out = ResearchManager.reduceToPrimals(l, true);
        for (int i = 0; i < 6; i++) n[i] = out.getAmount(Aspect.getAspect(Star.PRIMAL[i]));
        return n;
    }

    /** For its light on the players' side: five digits for each star: kind, brightness, its two colours and its size. */
    static String shown(Sky k) {
        StringBuilder b = new StringBuilder();
        for (Star s : k.stars) b.append(s.type).append(s.mod + 1).append(s.main()).append(s.second()).append(Math.min(9, (int) (Math.sqrt(s.size()) / 3)));
        return b.toString();
    }

    // ---- what goes in ---------------------------------------------------------------------------------------------------

    static Star jar(ItemStack s) {
        return s != null && s.getItem() == ConfigItems.itemJarNode ? Star.read(s.getTagCompound()) : null;
    }

    static ItemStack jar(Star s) {
        ItemStack j = new ItemStack(ConfigItems.itemJarNode);
        j.setTagCompound(s.write());
        return j;
    }

    /** What a shard is to one aspect: 0 none of it. */
    static int shard(ItemStack s, int p) {
        if (s == null || s.getItem() != ConfigItems.itemShard) return 0;
        int d = s.getItemDamage();
        return d == p ? SHARD : d == 6 ? CHARM : 0;
    }

    private static boolean shard(ItemStack s) {
        return s != null && s.getItem() == ConfigItems.itemShard && s.getItemDamage() >= 0 && s.getItemDamage() <= 6;
    }

    /** Hundredths of a vis a wand still takes in one aspect. */
    static int wants(ItemStack s, int p) {
        if (s == null || !(s.getItem() instanceof ItemWandCasting)) return 0;
        ItemWandCasting w = (ItemWandCasting) s.getItem();
        return Math.max(0, w.getMaxVis(s) - w.getVis(s, Aspect.getAspect(Star.PRIMAL[p])));
    }

    private static boolean empties(ItemStack s) {
        for (int p = 0; p < 6; p++) if (wants(s, p) > 0) return true;
        return false;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && (shard(s) || jar(s) != null || empties(s));
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    /** Whether it has use for one more of these now. */
    static boolean lets(TileGrandMachine m, ItemStack s) {
        if (jar(s) != null) {
            int n = sky(m).stars.size();
            for (int i = 0; i < TileRecipeMachine.IN; i++) if (jar(m.slots[i]) != null) n++;
            return n < room(m.tier());
        }
        if (shard(s)) {
            for (int p = 0; p < 6; p++) if (shard(s, p) > 0 && thirst(m, Star.PRIMAL[p]) <= 0) return false;
            return true;
        }
        return empties(s);
    }

    /** How much more essentia of this kind it stores; null: of any. */
    static int thirst(TileGrandMachine m, String aspect) {
        if (aspect != null) return Star.at(aspect) < 0 ? 0 : Math.max(0, HOLD - m.essentia.getOrDefault(aspect, 0));
        int n = 0;
        for (String a : Star.PRIMAL) n = Math.max(n, thirst(m, a));
        return n;
    }

    /** Essentia from the barrels it is told of. */
    static void pull(TileGrandMachine m) {
        String tag = m.tags[TileRecipeMachine.TAG_FLUID_IN];
        if (tag.isEmpty()) return;
        String sc = m.scope();
        for (String n : TileMachine.names(tag)) {
            String a = ChannelAccess.peekEssentia(sc, n);
            int want = a == null ? 0 : thirst(m, a);
            if (want > HOLD / 4) m.addEssentia(a, ChannelAccess.takeEssentia(sc, n, want));
        }
    }

    /** Jars become stars, shards go to the larder, and wands fill up. */
    static void sweep(TileGrandMachine m) {
        Sky k = sky(m);
        boolean other = false;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            Star star = s.stackSize == 1 ? jar(s) : null;
            if (star != null) {
                if (k.stars.size() >= room(m.tier())) continue;
                k.add(star);
                m.slots[i] = null;
                other = true;
                flash(m, Star.COLOUR[star.main()]);
            } else if (shard(s)) {
                int n = s.stackSize;
                for (int p = 0; p < 6; p++) if (shard(s, p) > 0) n = Math.min(n, (thirst(m, Star.PRIMAL[p]) + shard(s, p) - 1) / shard(s, p));
                if (n <= 0) continue;
                for (int p = 0; p < 6; p++) if (shard(s, p) > 0) m.essentia.merge(Star.PRIMAL[p], n * shard(s, p), Integer::sum);
                if ((s.stackSize -= n) <= 0) m.slots[i] = null;
                m.changed = true;
            } else if (s.getItem() instanceof ItemWandCasting) wand(m, k, i);
        }
        int[] leave = m.own.getIntArray(LEAVE);
        for (int id : leave) {
            Star s = k.get(id);
            if (s != null && busy(m, id)) continue;
            int to = s == null ? -1 : free(m);
            if (s != null && to < 0) continue;
            if (s != null) {
                m.slots[to] = jar(s);
                k.stars.remove(s);
                other = true;
            }
            int[] rest = Arrays.stream(m.own.getIntArray(LEAVE)).filter(q -> q != id).toArray();
            if (rest.length == 0) m.own.removeTag(LEAVE);
            else m.own.setIntArray(LEAVE, rest);
        }
        if (other) k.changed();
    }

    private static int free(TileGrandMachine m) {
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) return i;
        return -1;
    }

    private static void wand(TileGrandMachine m, Sky k, int i) {
        ItemStack s = m.slots[i];
        ItemWandCasting w = (ItemWandCasting) s.getItem();
        boolean full = true;
        for (int p = 0; p < 6; p++) {
            int n = Math.min(wants(s, p), k.vis[p]);
            if (n > 0) {
                w.addRealVis(s, Aspect.getAspect(Star.PRIMAL[p]), n, true);
                k.vis[p] -= n;
                m.markDirty();
            }
            full &= wants(s, p) <= 0;
        }
        int to = full ? free(m) : -1;
        if (to < 0) return;
        m.slots[to] = s;
        m.slots[i] = null;
        m.changed = true;
    }

    // ---- once a second --------------------------------------------------------------------------------------------------

    /** Its stars shine: what they gave since the last look, who takes it by name, and the relays. */
    static void look(TileGrandMachine m, boolean relays) {
        Sky k = sky(m);
        long now = m.getWorldObj().getTotalWorldTime(), ticks = k.seen < 0 ? 0 : Math.max(0, Math.min(40, now - k.seen)); // none for the time it was away
        k.seen = now;
        if (m.tier() < MIN_TIER) ticks = 0;
        int full = store(m.tier());
        boolean got = false;
        for (int p = 0; p < 6 && ticks > 0; p++) {
            if (k.gives[p] <= 0 || k.vis[p] >= full) continue;
            double n = k.gives[p] * ticks + k.part[p];
            k.part[p] = n - Math.floor(n);
            k.vis[p] = (int) Math.min(full, k.vis[p] + (long) n);
            got = true;
        }
        if (got) m.markDirty();
        if (m.rows.isEmpty() && !k.stars.isEmpty()) m.rows = shown(k);
        String tag = m.tags[TileRecipeMachine.TAG_FLUID_OUT], is = tag.isEmpty() ? "" : m.scope() + '\n' + tag;
        if (!is.equals(k.tagged)) {
            VisTag.remove(k);
            if (!tag.isEmpty()) for (String n : TileMachine.names(tag)) VisTag.add(m.scope(), n, k);
            k.tagged = is;
        }
        if (!relays) return;
        if (k.source == null) k.source = new VisSource(m);
        k.source.look();
    }

    @Override
    void stopped(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (!(m.live instanceof Sky)) return;
        Sky k = (Sky) m.live;
        VisTag.remove(k);
        if (k.source != null) k.source.drop();
        k.source = null;
        k.tagged = "";
    }

    // ---- its work -------------------------------------------------------------------------------------------------------

    private static boolean busy(TileGrandMachine m, int id) {
        return m.job != null && m.job.extra != null && (m.job.extra.getInteger(A) == id || m.job.extra.getInteger(B) == id);
    }

    private static boolean leaves(TileGrandMachine m, int id) {
        for (int q : m.own.getIntArray(LEAVE)) if (q == id) return true;
        return false;
    }

    /** The one it feeds now: the one chosen, else the smallest that can still grow on what there is. */
    private static Star hungry(TileGrandMachine m, Sky k) {
        int[] stock = stock(m);
        int cap = cap(m.tier());
        Star chosen = k.get(m.own.getInteger(FEED));
        if (chosen != null) return !leaves(m, chosen.id) && bite(chosen, cap, chosen.primal, stock) >= 0 ? chosen : null;
        Star least = null;
        for (Star s : k.stars) if ((least == null || s.size() < least.size()) && !leaves(m, s.id) && bite(s, cap, s.primal, stock) >= 0) least = s;
        return least;
    }

    /** Which primal it grows in next: the one it has least of among those there is essentia for; -1: none. */
    private static int bite(Star s, int cap, int[] has, int[] stock) {
        int at = -1;
        for (int p = 0; p < 6; p++) if (has[p] < cap && (at < 0 || has[p] < has[at]) && stock[p] >= s.costs(has[p])) at = p;
        return at;
    }

    /** Food of each kind, in half essentia: the half left of one that was bitten counts too. */
    private static int[] stock(TileGrandMachine m) {
        int[] n = new int[6], crumbs = m.own.getIntArray(CRUMBS);
        for (int p = 0; p < 6; p++) n[p] = 2 * m.essentia.getOrDefault(Star.PRIMAL[p], 0) + (crumbs.length == 6 ? crumbs[p] : 0);
        return n;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        m.why = 0;
        Sky k = sky(m);
        int[] pair = m.own.getIntArray(PAIR);
        if (pair.length == 2) {
            Star a = k.get(pair[0]), b = k.get(pair[1]);
            m.own.removeTag(PAIR);
            if (a != null && b != null && a != b) {
                TileRecipeMachine.Job j = Enchanting.job(m, new ArrayList<>(), (double) JOINS * (a.size() + b.size()), 100);
                j.extra.setInteger(A, a.id);
                j.extra.setInteger(B, b.id);
                shine(m, VIOLET, 16 * (k.stars.indexOf(a) + 1) + k.stars.indexOf(b) + 1);
                return j;
            }
        }
        Star s = hungry(m, k);
        if (s == null) return null;
        int[] has = s.primal.clone(), stock = stock(m), crumbs = new int[6];
        int all = 0;
        for (int n = 16 << Math.min(5, step(m.tier())), p; n > 0 && (p = bite(s, cap(m.tier()), has, stock)) >= 0; n--) {
            int each = s.costs(has[p]++);
            stock[p] -= each;
            all += each;
        }
        if (all <= 0) return null;
        for (int p = 0; p < 6; p++) {
            crumbs[p] = stock[p] & 1;
            if (stock[p] > 1) m.essentia.put(Star.PRIMAL[p], stock[p] >> 1);
            else m.essentia.remove(Star.PRIMAL[p]);
        }
        m.own.setIntArray(CRUMBS, crumbs);
        TileRecipeMachine.Job j = Enchanting.job(m, new ArrayList<>(), EACH * all / 2.0, 40);
        for (int p = 0; p < 6; p++) has[p] -= s.primal[p];
        j.extra.setInteger(A, s.id);
        j.extra.setIntArray(GAIN, has);
        j.extra.setInteger(ATE, all);
        shine(m, GOLD, 16 * (k.stars.indexOf(s) + 1));
        return j;
    }

    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        if (j.extra == null) return;
        TileGrandMachine m = (TileGrandMachine) o;
        Sky k = sky(m);
        Star a = k.get(j.extra.getInteger(A)), b = k.get(j.extra.getInteger(B));
        int cap = cap(m.tier());
        if (j.extra.hasKey(GAIN)) {
            if (a == null) return;
            int[] gain = j.extra.getIntArray(GAIN);
            double more = 1 + .05 * Math.max(0, (j.done <= 0 ? 1 : j.bonus / j.done) - 1); // on magic one point in ten more, at x4
            double over = m.own.getDouble(OVER);
            for (int p = 0; p < 6 && p < gain.length; p++) if (gain[p] > 0) {
                a.primal[p] = Math.max(a.primal[p], Math.min(cap, a.primal[p] + gain[p]));
                over += gain[p] * (more - 1);
            }
            for (int p; over >= 1 && (p = least(a, gain, cap)) >= 0; over--) a.primal[p]++; // a whole one at a time, what is left waits
            m.own.setDouble(OVER, over - Math.floor(over));
            boolean brighter = false;
            for (int q = j.extra.getInteger(ATE) / 2; q > 0; q -= 50) brighter |= a.eats(Math.min(50, q));
            if (brighter) flash(m, GOLD);
        } else {
            if (a == null || b == null) return;
            Star s = Star.join(a, b, cap);
            k.stars.set(k.stars.indexOf(a.id < b.id ? a : b), s);
            k.stars.remove(a.id < b.id ? b : a);
            flash(m, VIOLET);
        }
        k.changed();
    }

    private static int least(Star s, int[] of, int cap) {
        int at = -1;
        for (int p = 0; p < 6 && p < of.length; p++) if (of[p] > 0 && s.primal[p] < cap && (at < 0 || s.primal[p] < s.primal[at])) at = p;
        return at;
    }

    /** Which one is at work, and with which: 16 for the first star, and one more for the first as its partner. */
    private static void shine(TileGrandMachine m, int colour, int which) {
        if (m.tint == colour && m.many == which) return;
        m.tint = colour;
        m.many = which;
        m.sync();
    }

    private static void flash(TileGrandMachine m, int colour) {
        m.tint = colour;
        m.star = m.getWorldObj().getTotalWorldTime();
        m.sync();
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        Sky k = sky(m);
        if (k.stars.isEmpty()) return m.tier() < MIN_TIER ? "Core: HV or higher" : "Put in an aura node in a jar";
        double n = 0;
        for (double g : k.gives) n += g;
        return String.format("%d of %d stars, %d kind%s: %,.0f vis a second", k.stars.size(), room(m.tier()), k.kinds, k.kinds == 1 ? "" : "s", n * 20 / 100);
    }

    // ---- its menu -------------------------------------------------------------------------------------------------------

    static NBTTagCompound state(TileGrandMachine m) {
        Sky k = sky(m);
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (Star s : k.stars) {
            NBTTagCompound q = s.write();
            q.setInteger("ValierStar", s.id);
            q.setIntArray("ValierLight", s.light);
            l.appendTag(q);
        }
        t.setTag("Stars", l);
        t.setIntArray("Vis", k.vis.clone());
        int[] g = new int[6];
        for (int i = 0; i < 6; i++) g[i] = (int) Math.round(k.gives[i] * 20);
        t.setIntArray("Gives", g);
        t.setInteger("Store", store(m.tier()));
        t.setInteger("Room", room(m.tier()));
        t.setInteger("Cap", cap(m.tier()));
        t.setInteger("Feed", m.own.getInteger(FEED));
        t.setIntArray("Leave", m.own.getIntArray(LEAVE));
        int[] pair = m.own.getIntArray(PAIR);
        boolean at = m.job != null && m.job.extra != null;
        t.setInteger("A", at ? m.job.extra.getInteger(A) : pair.length == 2 ? pair[0] : 0);
        t.setInteger("B", at ? m.job.extra.getInteger(B) : pair.length == 2 ? pair[1] : 0);
        return t;
    }

    static boolean act(TileGrandMachine m, int action, int a, int b) {
        Sky k = sky(m);
        if (m.length <= 0) return false;
        switch (action) {
            case SoloMenu.STAR_FEED:
                if (a != 0 && k.get(a) == null) return false;
                if (a == 0) m.own.removeTag(FEED);
                else m.own.setInteger(FEED, a);
                break;
            case SoloMenu.STAR_JOIN:
                if (a == b || k.get(a) == null || k.get(b) == null || leaves(m, a) || leaves(m, b) || m.tier() < MIN_TIER) return false;
                m.own.setIntArray(PAIR, new int[] { a, b });
                break;
            case SoloMenu.STAR_TAKE:
                if (k.get(a) == null || busy(m, a) && m.job.extra.getInteger(B) != 0) return false; // it is being joined
                for (int q : m.own.getIntArray(PAIR)) if (q == a) {
                    m.own.removeTag(PAIR); // not joined after all
                    break;
                }
                if (leaves(m, a)) { // a second click: it stays
                    m.own.setIntArray(LEAVE, Arrays.stream(m.own.getIntArray(LEAVE)).filter(q -> q != a).toArray());
                    break;
                }
                int[] now = m.own.getIntArray(LEAVE), then = Arrays.copyOf(now, now.length + 1);
                then[now.length] = a;
                m.own.setIntArray(LEAVE, then);
                break;
            default:
                return false;
        }
        m.changed = true;
        return true;
    }

    /** Its stars drop, each in its jar. */
    static void broken(TileGrandMachine m) {
        for (Star s : sky(m).stars) DrawerWork.drop(m, jar(s));
        m.own.removeTag(STARS);
        m.live = null;
    }

    static boolean item(Item i) {
        return i == ConfigItems.itemJarNode;
    }
}
