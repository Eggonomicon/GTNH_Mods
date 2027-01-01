package com.valier.tweaks.machine;

import java.util.Collections;
import java.lang.reflect.Proxy;
import java.util.Arrays;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.SelfTest;
import com.valier.tweaks.storage.ChannelRig;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GlassTier;

/** Part of {@code selftest soloworks}, 2.24.0: batches 42 to 50, beside GregTech's own. */
final class LateSelfTest {

    private interface Part {

        void go() throws Exception;
    }

    private static final ICleanroom CLEAN = (ICleanroom) Proxy.newProxyInstance(
        LateSelfTest.class.getClassLoader(),
        new Class<?>[] { ICleanroom.class },
        (p, q, a) -> q.getReturnType() == int.class ? (Object) 10_000 : q.getReturnType() == boolean.class ? (Object) true : null);

    private final SoloWorkSelfTest t;
    private TileSoloMachine m;
    private double eu, magic;
    private int ticks;
    private long nanos, steps, items;

    private LateSelfTest(SoloWorkSelfTest t) {
        this.t = t;
    }

    static final int LAST = System.getenv("VALIER_LATE") == null ? 0 : Integer.parseInt(System.getenv("VALIER_LATE"));

    static void go(SoloWorkSelfTest t) {
        LateSelfTest l = new LateSelfTest(t);
        Part[] all = { l::storm, l::transform, l::fishing, l::signals, l::digester, l::chemical, l::condenser, l::vesper, l::grout, l::locker, l::bridge, l::mantle, l::folds, l::focus, l::potions, l::tower, l::cell, l::salt, l::sun, l::sparge, l::works, l::refinery, l::saltReactor, l::bed, l::billing, l::gas, l::cascade, l::choirs, l::bank, l::switchyard, l::trifold, l::comet, l::caustic, l::ember, l::press, l::containment, l::rays, l::pond, l::vat, l::quench, l::parcel, l::spire, l::vein, l::well, l::retort, l::matter, l::orrery, l::nano, l::cathedral, l::skyfire, l::procession, l::prism, l::aurora, l::wyrm, l::scribe, l::mnemonic, l::halls, l::spin, l::arena, l::decay, l::plasma, l::smelt, l::ward, l::collide, l::chips, l::still, l::dock, l::daystar, l::eclipse, l::crown, l::leyheart, l::starwell, l::maelstrom, l::pillar, l::starfall, l::everbloom, l::moonshade, l::benches, l::souls, l::lines, l::chalice, l::lectern, l::librarium, l::sides, l::building, l::grove, l::observatory, l::pile, l::circuits };
        for (Part q : LAST > 0 ? java.util.Arrays.copyOfRange(all, all.length - LAST, all.length) : all) {
            l.nanos = l.steps = 0;
            try {
                q.go();
                if (l.steps > 0) SelfTest.log(String.format("TPS %s: %.2f us a tick over %d ticks", l.m.kind().title(), l.nanos / 1000.0 / l.steps, l.steps));
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] batches 42 to 48", e);
                check(false, "the newest machines ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void fresh(int tier) {
        SoloSelfTest.fresh(m);
        if (m instanceof TileGrandMachine) {
            ((TileGrandMachine) m).own = new NBTTagCompound();
            ((TileGrandMachine) m).live = null;
        }
        if (tier > 0) SoloSelfTest.tier(m, tier);
        m.cleanroom = CLEAN;
        m.overclock = 0;
        m.charge = 0;
    }

    private TileGrandMachine stand(GrandKind k) {
        int x = t.bx + 16, z = t.bz + 16;
        for (int a = -15; a < 16; a++) for (int b = -15; b < 16; b++) for (int h = 0; h < 22; h++) if (!t.world.isAirBlock(x + a, t.y + h, z + b)) t.world.setBlockToAir(x + a, t.y + h, z + b);
        MachineShots.grand(t.world, x, t.y, z, k, 3, true);
        TileGrandMachine g = (TileGrandMachine) t.world.getTileEntity(x, t.y, z);
        m = g;
        g.owner = SoloSelfTest.OWNER;
        g.check();
        for (int i = 0; i < 25; i++) g.updateEntity();
        return g;
    }

    private void step(int level) {
        m.eu = m.euCap();
        m.cleanroom = CLEAN;
        m.overclock = level;
        m.charge = level > 0 ? 10_000 : 0;
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
        eu += m.euCap() - m.eu;
        magic += level > 0 ? 10_000 - m.charge : 0;
        ticks++;
    }

    /** Runs what is in it to the end, taking everything out: how many of that item, or null for all. */
    private int run(ItemStack want, int level, int most) {
        eu = magic = ticks = 0;
        items = 0;
        int got = 0;
        do {
            step(level);
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                if (want == null || TileMachine.same(want, m.slots[i])) got += m.slots[i].stackSize;
                items += m.slots[i].stackSize;
                m.slots[i] = null;
                m.changed = true;
            }
        } while ((m.job != null || m.holding) && ticks < most);
        return got;
    }

    private void reload() {
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        m.readFromNBT(tag);
        ((TileGrandMachine) m).live = null;
    }

    private void put(int dx, int y, int dz, Block b, int meta) {
        t.world.setBlock(m.xCoord + dx, m.yCoord + y, m.zCoord + dz, b, meta, 2);
    }

    // ---- 42 ---------------------------------------------------------------------------------------------------------------------

    /** 2.32.1: the circuit slot, as its menu sends it. */
    private void circuits() {
        stand(GrandKind.PILE);
        fresh(0);
        net.minecraftforge.common.util.FakePlayer p = new net.minecraftforge.common.util.FakePlayer((net.minecraft.world.WorldServer) t.world, new com.mojang.authlib.GameProfile(m.owner, "DialTester"));
        SoloMenu menu = new SoloMenu(p, m, t.world, m.xCoord, m.yCoord, m.zCoord);
        String s = "";
        for (int n = 24; n >= 0; n--) {
            menu.act(p, MachineMenu.CIRCUIT, 2, n, null, null);
            if (m.circuit != n) s += n + " gave " + m.circuit + "; ";
        }
        m.circuit = 7;
        for (int n : new int[] { -1, 25, 1000 }) if (menu.act(p, MachineMenu.CIRCUIT, 2, n, null, null) || m.circuit != 7) s += n + " was taken; ";
        p.inventory.setItemStack(SteamRecipes.circuit(9)); // what the mouse holds does not count for the chooser
        menu.act(p, MachineMenu.CIRCUIT, 2, 3, null, null);
        if (m.circuit != 3) s += "the chooser read the hand; ";
        menu.act(p, MachineMenu.CIRCUIT, 1, 0, null, null);
        if (m.circuit != 9) s += "the hand was not read: " + m.circuit + "; ";
        p.inventory.setItemStack(null);
        menu.act(p, MachineMenu.CIRCUIT, 1, 0, null, null);
        menu.act(p, MachineMenu.CIRCUIT, -1, 0, null, null);
        menu.act(p, MachineMenu.CIRCUIT, -1, 0, null, null);
        if (m.circuit != 8) s += "steps: " + m.circuit + "; ";
        menu.act(p, MachineMenu.CIRCUIT, 0, 0, null, null);
        if (m.circuit != 0) s += "none: " + m.circuit + "; ";
        check(s.isEmpty() && SoloMenu.number(SteamRecipes.circuit(24)) == 24 && SoloMenu.number(new ItemStack(Blocks.log)) == -1, "Circuit slot: each of 24 by its number, none, one in the hand, steps, and nothing beyond (" + s + ")");
        m.circuit = 0;
    }

    private void pile() {
        stand(GrandKind.PILE);
        // 2.32.1: each log there is, and the blocks of wood that are none for the ore dictionary
        int logs = 0;
        StringBuilder no = new StringBuilder(), odd = new StringBuilder();
        for (ItemStack o : net.minecraftforge.oredict.OreDictionary.getOres("logWood")) for (int meta = 0; meta < 4; meta++) {
            boolean any = o.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE;
            if (!any && meta > 0) break;
            ItemStack one = new ItemStack(o.getItem(), 1, any ? meta : o.getItemDamage());
            logs++;
            if (!GrandWork.of(GrandKind.PILE).takes(null, 0, one)) no.append(one.getUnlocalizedName()).append(' ');
            if (Block.getBlockFromItem(one.getItem()).hasTileEntity(one.getItemDamage())) odd.append(one.getUnlocalizedName()).append(' ');
        }
        StringBuilder none = new StringBuilder();
        for (Object o : Block.blockRegistry) {
            ItemStack one = new ItemStack((Block) o);
            String name = String.valueOf(Block.blockRegistry.getNameForObject(o));
            if (one.getItem() != null && (((Block) o).isWood(t.world, 0, 0, 0) || name.toLowerCase().matches(".*(log|wood|trunk|stem)s?[0-9]*$")) && !PileWork.log(one)) none.append(name).append(' ');
        }
        SelfTest.log("LOGS " + logs + " in logWood; with a tile: " + odd + "; wood by name or nature, not taken: " + none);
        for (String id : new String[] { "HardcoreEnderExpansion:spooky_log", "TwilightForest:tile.GiantLog" }) { // in no dictionary
            Block b = (Block) Block.blockRegistry.getObject(id);
            if (b == null || b == Blocks.air || !PileWork.log(new ItemStack(b))) no.append(id).append(' ');
        }
        if (PileWork.log(new ItemStack(Blocks.planks)) || PileWork.log(new ItemStack(Blocks.dirt))) no.append("planks or dirt");
        check(logs > 50 && no.length() == 0, "Earthfire Retort: takes every log in the ore dictionary, " + logs + " of them (" + no + ")");
        ItemStack brittle = gregtech.api.enums.ItemList.Block_BrittleCharcoal.get(1);
        String s = "";
        for (int n : new int[] { 1, 64, 576 }) for (int level = 0; level < 4; level += 3) {
            fresh(0);
            for (int left = n, i = 0; left > 0; left -= 64, i++) m.slots[i] = new ItemStack(i % 2 == 0 ? Blocks.log : Blocks.log2, Math.min(64, left), i % 2);
            m.changed = true;
            int got = run(brittle, level, 100_000), theirs = PileWork.nativeTicks(n);
            if (got != n || eu != 0 || ticks > theirs * (level == 0 ? .42 : .12) + 3 || level == 0 && magic != 0) s += n + " logs x" + (level + 1) + ": " + got + " in " + ticks + " of " + theirs + " ticks, " + eu + " EU; ";
            if (n == 64) SelfTest.log(String.format("RIVAL Earthfire Retort x%d: 64 logs in %d ticks, GregTech's pile %d; no EU, %.0f magic", level + 1, ticks, theirs, magic));
        }
        check(m.length == 5 && s.isEmpty(), "Earthfire Retort: 1, 64 and 576 logs, a brittle block each, 2.5 times as fast as a pile, 10 times on magic (" + s + ")");
        fresh(0);
        int kinds = 0;
        for (ItemStack o : net.minecraftforge.oredict.OreDictionary.getOres("logWood")) { // of nine mods where there are as many
            boolean has = false;
            for (int i = 0; i < kinds; i++) has |= m.slots[i].getItem() == o.getItem();
            if (!has && kinds < 9) {
                ItemStack one = new ItemStack(o.getItem(), 7, o.getItemDamage() == 32767 ? 0 : o.getItemDamage());
                one.setTagCompound(new net.minecraft.nbt.NBTTagCompound()); // some keep their kind of wood in one
                one.getTagCompound().setString("meta", "3");
                m.slots[kinds++] = one;
            }
        }
        m.changed = true;
        int mixed = run(brittle, 0, 100_000);
        check(kinds == 9 && mixed == 63, "Earthfire Retort: nine kinds of log at once, with NBT, a brittle block each (" + mixed + " of " + kinds * 7 + ")");
        fresh(0);
        m.slots[0] = new ItemStack(Blocks.planks, 64);
        for (int i = 0; i < 200; i++) step(0);
        boolean plank = m.job == null && m.slots[0].stackSize == 64;
        fresh(0);
        m.slots[0] = new ItemStack(Blocks.log, 32);
        for (int i = 0; i < 300; i++) step(0);
        boolean busy = m.job != null && m.slots[0] == null;
        reload();
        int got = run(brittle, 0, 10_000);
        fresh(0);
        for (int i = 0; i < 9; i++) m.slots[TileRecipeMachine.IN + i] = new ItemStack(Blocks.dirt, 64);
        m.slots[0] = new ItemStack(Blocks.log, 8);
        for (int i = 0; i < 200; i++) step(0);
        check(plank && busy && got == 32 && m.job == null && m.slots[0].stackSize == 8, "Earthfire Retort: takes no planks, brings its batch over a restart once (" + got + "), and with no room keeps the logs");
    }

    // ---- 43 ---------------------------------------------------------------------------------------------------------------------

    private static final class Sink extends TileEntityChest implements IEnergyConnected {

        long amps, volts, got, most;

        @Override
        public long injectEnergyUnits(ForgeDirection side, long v, long a) {
            long take = Math.min(a, amps);
            volts = Math.max(volts, v);
            most = Math.max(most, take);
            got += take * v;
            return take;
        }

        @Override
        public void updateEntity() {}

        @Override
        public boolean inputEnergyFrom(ForgeDirection side) {
            return true;
        }

        @Override
        public boolean outputsEnergyTo(ForgeDirection side) {
            return false;
        }

        @Override
        public byte getColorization() {
            return -1;
        }

        @Override
        public byte setColorization(byte c) {
            return -1;
        }
    }

    private TileSoloMachine solo(SoloKind k) {
        TileSoloMachine b = t.machine(k, t.bx + 12, t.bz + 12);
        SoloSelfTest.fresh(b);
        b.ledger = null;
        b.owner = SoloSelfTest.OWNER;
        b.check();
        return b;
    }

    private Sink sink(TileSoloMachine b, long amps) {
        ForgeDirection f = ForgeDirection.getOrientation(b.facing);
        int x = b.xCoord + f.offsetX, z = b.zCoord + f.offsetZ;
        t.world.setBlock(x, b.yCoord, z, Blocks.chest, 2, 2);
        Sink s = new Sink();
        s.amps = amps;
        t.world.setTileEntity(x, b.yCoord, z, s);
        return s;
    }

    private void tick(int level) {
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
        m.overclock = level;
        if (level > 0) m.charge = 1000;
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
        if (level > 0) magic += 1000 - m.charge;
    }

    private void storm() {
        net.minecraft.world.storage.WorldInfo info = t.world.getWorldInfo();
        long was = info.getWorldTotalTime();
        boolean rain = info.isRaining(), thunder = info.isThundering();
        float r0 = t.world.rainingStrength, r1 = t.world.prevRainingStrength, h0 = t.world.thunderingStrength, h1 = t.world.prevThunderingStrength;
        try {
            Enchantment e = Enchantment.sharpness;
            double each = 1_000_000.0 / e.getWeight();
            String s = "";
            for (int level = 0; level < 4; level += 3) {
                m = solo(SoloKind.ABSORBER);
                m.eu = 0;
                Sink k = sink(m, 1000);
                m.slots[0] = Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(e, e.getMaxLevel()));
                m.changed = true;
                magic = 0;
                int n = 0;
                while (n < 20_000 && (n < 60 || m.eu >= 32)) {
                    tick(level);
                    n++;
                }
                double got = k.got + m.eu;
                ItemStack out = m.slots[TileRecipeMachine.IN];
                if (Math.abs(got - each * 1.1) > 1 || k.volts != 32 || k.most != (level == 0 ? 2 : 8) || out == null || out.getItem() != Items.book || out.hasTagCompound() || m.slots[0] != null) s += "x" + (level + 1) + " " + got + " of " + each + " EU at " + k.most + " A of " + k.volts + " V, left " + out + "; ";
                SelfTest.log(String.format("RIVAL Rune Siphon x%d: a book of the best Sharpness gives %.0f EU (GregTech's %.0f) at %d A (1), %d ticks, %.0f magic", level + 1, got, each, k.most, n, magic));
                t.clear();
            }
            m = solo(SoloKind.ABSORBER);
            m.eu = 0;
            sink(m, 1000);
            ItemStack sword = new ItemStack(Items.diamond_sword);
            sword.addEnchantment(e, 1);
            ItemStack bound = sword.copy();
            bound.getTagCompound().setString("Owner", "someone");
            m.slots[0] = bound;
            m.slots[1] = new ItemStack(Items.diamond_sword);
            m.changed = true;
            for (int i = 0; i < 60; i++) tick(0);
            check(s.isEmpty() && m.eu == 0 && m.slots[0] != null && m.slots[1] != null && !m.pulls(), "Rune Siphon: a tenth more EU a book at twice the amps, eight on magic, the plain book back; leaves gear alone that has unknown marks (" + s + ")");
            for (int i = 0; i < 20_000; i++) tick(0);
            t.clear();

            s = "";
            for (int level = 0; level < 4; level += 3) {
                m = solo(SoloKind.LIGHTNING);
                Sink k = sink(m, 1000);
                m.eu = StormWork.HV_CAP;
                magic = 0;
                int n = 0;
                while (n < 5000 && m.eu > 0) {
                    tick(level);
                    n++;
                }
                double rod = 50_000_000, sent = 0;
                while (rod > 0) {
                    double loss = Math.floor(rod / 100) + 1, out = Math.min(512, Math.floor(Math.max(0, rod - loss) / 512)) * 512;
                    rod -= loss + out;
                    sent += out;
                }
                if (k.volts != 512 || k.most != 512 || k.got < sent * (level == 0 ? 1.2 : 1.6)) s += "x" + (level + 1) + " " + k.got + " of " + sent + "; ";
                SelfTest.log(String.format("RIVAL Storm Spire x%d: %.1f M EU of a strike arrive (GregTech's rod %.1f M), %d ticks, %.0f magic", level + 1, k.got / 1e6, sent / 1e6, n, magic));
                t.clear();
            }
            // a mast to the sky, thunder, and spare fences
            m = solo(SoloKind.LIGHTNING);
            sink(m, 0);
            m.eu = 0;
            Block fence = Casings.IronFence.getBlock();
            for (int y = m.yCoord + 1; y < 200; y++) t.world.setBlock(m.xCoord, y, m.zCoord, fence, 0, 2);
            info.setRaining(true);
            info.setThundering(true);
            t.world.rainingStrength = t.world.prevRainingStrength = t.world.thunderingStrength = t.world.prevThunderingStrength = 1;
            for (int i = 0; i < 3000; i++) tick(0);
            boolean without = m.eu == 0;
            m.slots[0] = new ItemStack(fence, 5);
            m.changed = true;
            int n = 0;
            while (n < 100_000 && m.eu < 1_000_000) {
                tick(0);
                n++;
            }
            int left = m.slots[0] == null ? 0 : m.slots[0].stackSize;
            boolean mast = t.world.getBlock(m.xCoord, 199, m.zCoord) == fence;
            for (int y = m.yCoord + 1; y < 200; y++) t.world.setBlock(m.xCoord, y, m.zCoord, Blocks.air, 0, 2);
            check(s.isEmpty() && without && left == 4 && mast, "Storm Spire: more of a strike arrives than from GregTech's rod; in a thunderstorm it waits for a spare fence, uses one (" + left + " left after " + n + " ticks) and leaves the mast whole (" + s + ")");
            t.clear();
            m = solo(SoloKind.LIGHTNING);
            m.eu = 0;
            nanos = steps = 0;
            for (int i = 0; i < 20_000; i++) tick(0);
        } finally {
            info.incrementTotalWorldTime(was);
            info.setRaining(rain);
            info.setThundering(thunder);
            t.world.rainingStrength = r0;
            t.world.prevRainingStrength = r1;
            t.world.thunderingStrength = h0;
            t.world.prevThunderingStrength = h1;
        }
    }

    // ---- 44, 45, 47 ---------------------------------------------------------------------------------------------------------------

    /** Every recipe of a map in a large machine with one lane: faster than GregTech's own, for less, and all of it comes out. */
    private void every(RecipeMap<?> map, int least, int perfect, String rival) {
        int all = 0, above = 0, off = 0;
        double faster = 1e9, use = 0, boost = 1e9;
        boolean lanes = m.parallel() > 1; // one batch here, but they do several at once
        String s = "";
        for (GTRecipe r : map.getAllRecipes()) {
            if (r.mFakeRecipe || r.mHidden) continue;
            if (!r.mEnabled) {
                off++;
                continue;
            }
            int tier = Math.max(least, SoloSelfTest.tierFor(r));
            if (tier > ItemVoltageCore.MAX) {
                above++;
                continue;
            }
            all++;
            for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                SoloSelfTest.load(m, r, 1);
                int got = run(r.mOutputs[0], level, 400_000), wet = 0;
                for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) wet += m.fluidOut[i].amount;
                double theirs = r.mDuration, raw = (double) r.mEUt * theirs;
                for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(tier) && theirs > 1; v *= 4) theirs = Math.max(1, theirs / perfect);
                if (level == 0) {
                    if (theirs > 8) faster = Math.min(faster, theirs / ticks);
                    use = Math.max(use, eu / raw);
                } else if (theirs > 40) boost = Math.min(boost, theirs / ticks);
                if (r.getOutputChance(0) >= 10_000 && got != r.mOutputs[0].stackSize || r.mFluidOutputs.length > 0 && wet != r.mFluidOutputs[0].amount || m.slots[0] != null || ticks > Math.max(2, theirs / (level == 0 ? 2 : 7) * (lanes ? 1.65 : 1)) || eu > raw * (lanes ? .65 : .5))
                    s += r.mOutputs[0].getDisplayName() + " x" + (level + 1) + " " + got + "/" + r.mOutputs[0].stackSize + " and " + wet + " mB in " + ticks + " of " + (int) theirs + ", " + (int) (eu / raw * 100) + "% EU, status " + m.status + "; ";
            }
        }
        SelfTest.log(String.format("RIVAL %s: %d recipes, at least %.1f times as fast as the %s, at least %.1f times on magic, at most %.0f%% of its EU; %d above UXV, %d switched off", m.kind().title(), all, faster, rival, boost, use * 100, above, off));
        check(all > 0 && s.isEmpty(), m.kind().title() + ": all " + all + " recipes, " + (lanes ? "faster one by one, for two thirds of" : "at least twice as fast, for half") + " the EU (" + (s.length() > 700 ? s.substring(0, 700) : s) + ")");
    }

    /** One of its blocks gone for a while, and a restart in the middle: it waits, and then makes the thing once. */
    private void gap(GTRecipe r, int tier, int dx, int y, int dz) {
        fresh(tier);
        SoloSelfTest.load(m, r, 8);
        for (int i = 0; i < 3; i++) step(0);
        boolean starts = m.job != null;
        Block was = t.world.getBlock(m.xCoord + dx, m.yCoord + y, m.zCoord + dz);
        int meta = t.world.getBlockMetadata(m.xCoord + dx, m.yCoord + y, m.zCoord + dz);
        put(dx, y, dz, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(dx, y, dz, was, meta);
        int got = run(r.mOutputs[0], 0, 400_000);
        check(starts && waits && got == 8 * r.mOutputs[0].stackSize, m.kind().title() + ": with one block gone it waits, over a restart too, and then makes the eight things once (" + starts + waits + got + ")");
        fresh(tier);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) {
            if (m.slots[0] == null || m.slots[0].stackSize < 32) SoloSelfTest.load(m, r, 64 / r.mInputs[0].stackSize);
            step(0);
            for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) m.slots[q] = null;
            for (int q = 0; q < m.fluidOut.length; q++) m.fluidOut[q] = null;
        }
    }

    private static GTRecipe slow(RecipeMap<?> map, int tier) {
        GTRecipe best = null;
        for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe && r.mEUt <= ItemVoltageCore.volts(tier) && (best == null || r.mDuration > best.mDuration)) best = r;
        return best;
    }

    private void transform() {
        stand(GrandKind.TRANSFORM);
        Object[] glass = null;
        for (Object o : Block.blockRegistry) for (int i = 0; i < 16 && glass == null; i++) {
            Integer tier = GlassTier.getGlassBlockTier((Block) o, i);
            if (tier != null && tier >= 4) glass = new Object[] { o, i };
        }
        // facing 3: its depth goes to -z
        for (int d = -2; d <= 2; d++) for (int a = -2; a <= 2; a++) if (d != 0 && Math.abs(a) + Math.abs(d) == 2 || d != 0 && Math.abs(d) == 1 && Math.abs(a) == 1)
            for (int h = 2; h <= 6; h++) put(-a, h, -3 - d, (Block) glass[0], (Integer) glass[1]);
        every(RecipeMaps.molecularTransformerRecipes, 6, 2, "Molecular Transformer");
        GTRecipe r = slow(RecipeMaps.molecularTransformerRecipes, 6);
        gap(r, 6, 0, 4, -1);
        // the lesson: a stack of nether quartz dust is one lane, one after the other
        fresh(6);
        for (GTRecipe q : RecipeMaps.molecularTransformerRecipes.getAllRecipes()) if (q.mEUt <= ItemVoltageCore.volts(6)) SelfTest.log("Prism Inverter makes " + q.mInputs[0].stackSize + " " + q.mInputs[0].getDisplayName() + " into " + q.mOutputs[0].stackSize + " " + q.mOutputs[0].getDisplayName() + ", " + q.mEUt + " EU/t " + q.mDuration + " ticks");
    }

    private void digester() {
        stand(GrandKind.DIGESTER);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int far = Math.max(Math.abs(dx), Math.abs(dz)), near = Math.min(Math.abs(dx), Math.abs(dz));
            if (far == 3 && near <= 1 || far == 2 && near == 2) put(dx, 1, -3 + dz, GregTechAPI.sBlockCasings5, 0);
        }
        RecipeMap<?> map = gtnhlanth.api.recipe.LanthanidesRecipeMaps.digesterRecipes;
        int hot = 0, warm = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            hot = Math.max(hot, r.mSpecialValue);
            fresh(Math.max(5, SoloSelfTest.tierFor(r)));
            SoloSelfTest.load(m, r, 1);
            for (int i = 0; i < 3; i++) step(0);
            if (m.job != null && r.mSpecialValue > 1801) warm++;
            SelfTest.log("Solstice Digester makes " + r.mInputs[0].stackSize + " " + r.mInputs[0].getDisplayName() + " and " + r.mFluidInputs[0].amount + " " + r.mFluidInputs[0].getLocalizedName() + " into " + r.mOutputs[0].stackSize + " " + r.mOutputs[0].getDisplayName() + " and " + r.mFluidOutputs[0].amount + " " + r.mFluidOutputs[0].getLocalizedName() + ", " + r.mEUt + " EU/t " + r.mDuration + " ticks " + r.mSpecialValue + " K");
        }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (t.world.getBlock(m.xCoord + dx, m.yCoord + 1, m.zCoord - 3 + dz) == GregTechAPI.sBlockCasings5) put(dx, 1, -3 + dz, GregTechAPI.sBlockCasings5, 6);
        check(warm == 0, "Solstice Digester: cupronickel coils don't do for a hotter recipe (" + warm + ", the hottest " + hot + " K)");
        every(map, 5, 4, "Digester");
        gap(slow(map, 5), 5, 3, 1, -3);
    }

    private void fishing() {
        stand(GrandKind.FISHING);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) > 1 || Math.abs(dz) > 1) put(dx, 1, -4 + dz, Blocks.water, 0);
        String s = "";
        for (int circuit = 14; circuit <= 16; circuit++) {
            GTRecipe r = null;
            for (GTRecipe q : RecipeMaps.fishPondRecipes.getAllRecipes()) if (q.mInputs.length > 0 && q.mInputs[0] != null && q.mInputs[0].getItemDamage() == circuit) r = q;
            if (r == null) {
                s += "no recipe for " + circuit + "; ";
                continue;
            }
            double due = 0;
            for (int i = 0; i < r.mOutputs.length; i++) due += r.mOutputs[i].stackSize * r.getOutputChance(i) / 10000.0;
            for (int tier = 1; tier < 6; tier += 4) for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                m.circuit = circuit;
                eu = magic = ticks = 0;
                long got = 0, from = m.finished;
                // jobs shorter than a tick come and go unseen: count what it says it finished
                while (ticks < 200_000 && (m.job != null || m.holding || m.finished - from < 3000 && ticks < 60_000)) {
                    m.circuit = m.job != null || m.finished - from < 3000 ? circuit : 0;
                    step(level);
                    for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) if (m.slots[q] != null) {
                        got += m.slots[q].stackSize;
                        m.slots[q] = null;
                        m.changed = true;
                    }
                }
                long casts = m.finished - from;
                double theirs = r.mDuration;
                for (long v = Math.max(32, r.mEUt * 2L * (tier + 1)) * 4; v <= ItemVoltageCore.volts(tier); v *= 4) theirs /= 2;
                double fast = theirs / (2 * (tier + 1)) / (ticks / (double) casts), cost = eu / casts / ((double) r.mEUt * r.mDuration), yield = got / (casts * due);
                SelfTest.log(String.format("RIVAL Tideglass Fishery, circuit %d, core %d, x%d: %.1f times the Fishing Port's casts for %.0f%% of its EU, %d casts, %.0f%% of the table's catch", circuit, tier, level + 1, fast, cost * 100, casts, yield * 100));
                if (casts < 50 || fast < (level == 0 ? 2 : 7) || cost > .5 || Math.abs(yield - 1) > (casts < 1000 ? .35 : .15)) s += "circuit " + circuit + " core " + tier + " x" + (level + 1) + " " + casts + " casts, status " + m.status + "; ";
            }
        }
        check(s.isEmpty(), "Tideglass Fishery: fish, junk and treasure as GregTech's table has them, at least twice as fast for half the EU (" + s + ")");
        fresh(1);
        m.circuit = 14;
        step(0);
        boolean starts = m.job != null;
        put(3, 1, -4, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(3, 1, -4, Blocks.water, 0);
        long before = m.finished;
        for (int i = 0; i < 20_000 && m.finished == before; i++) step(0);
        check(starts && waits && m.finished == before + 4, "Tideglass Fishery: without one of its waters it waits, over a restart too, and goes on when it is back (" + starts + waits + m.finished + ")");
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) > 1 || Math.abs(dz) > 1) put(dx, 1, -4 + dz, Blocks.air, 0);
    }

    /** Somebody in front of a machine, to wear armour. */
    static final class Wearer extends net.minecraft.entity.player.EntityPlayerMP {

        Wearer(TileSoloMachine m, java.util.UUID id, String name) {
            super(net.minecraft.server.MinecraftServer.getServer(), (net.minecraft.world.WorldServer) m.getWorldObj(), new com.mojang.authlib.GameProfile(id, name), new net.minecraft.server.management.ItemInWorldManager(m.getWorldObj()));
            setPosition(m.xCoord + 1.5, m.yCoord, m.zCoord + 1.5);
        }

        @Override
        public void addChatMessage(net.minecraft.util.IChatComponent c) {}
    }

    // ---- 52 ---------------------------------------------------------------------------------------------------------------------

    private void locker() {
        m = solo(SoloKind.LOCKER);
        m.slots[TileSoloMachine.CORE] = null;
        String[] names = { "nanoBoots", "nanoLeggings", "nanoBodyarmor", "nanoHelmet" };
        Wearer me = new Wearer(m, SoloSelfTest.OWNER, "vtlate"), other = new Wearer(m, new java.util.UUID(7, 7), "vtother");
        String s = "";
        for (int i = 0; i < 4; i++) {
            ItemStack a = gregtech.api.util.GTModHandler.getIC2Item(names[i], 1);
            if (a == null) s += "no " + names[i] + "; ";
            else {
                a = a.copy();
                ic2.api.item.ElectricItem.manager.discharge(a, 1e9, 9, true, false, false);
            }
            me.inventory.armorInventory[i] = a;
        }
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 10);
        m.useLocker(other, m.facing);
        boolean alone = !m.lockerGuarded();
        m.useLocker(me, m.facing);
        boolean kept = m.lockerGuarded() && me.inventory.armorInventory[0] == null && me.inventory.armorInventory[3] == null;
        ForgeDirection back = ForgeDirection.getOrientation(m.facing).getOpposite();
        long low = 0;
        for (int i = 0; i < 100; i++) {
            low += m.injectEnergyUnits(back, 32, 16) * 32;
            tick(0);
        }
        boolean weak = m.used == 0; // a nanosuit is HV: LV doesn't charge it
        m.slots[TileSoloMachine.CORE] = new ItemStack(com.valier.tweaks.ModBlocks.voltageCore, 1, 3);
        m.eu = 0;
        nanos = steps = 0;
        long in = 0;
        int n = 0, still = 0;
        while (n < 4000 && still < 60) {
            long a = m.injectEnergyUnits(back, 512, 64);
            in += a * 512;
            tick(0);
            n++;
            still = m.used > 0 ? 0 : still + 1;
            if (n == 300) {
                NBTTagCompound tag = new NBTTagCompound();
                m.writeToNBT(tag);
                m.readFromNBT(tag);
            }
        }
        n -= still;
        boolean front = m.injectEnergyUnits(back.getOpposite(), 512, 1) == 0;
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 10);
        m.useLocker(me, m.facing);
        double charge = 0, full = 0;
        for (ItemStack a : me.inventory.armorInventory) if (a != null) {
            charge += ic2.api.item.ElectricItem.manager.getCharge(a);
            full += ((ic2.api.item.IElectricItem) a.getItem()).getMaxCharge(a);
        }
        SelfTest.log(String.format("RIVAL Aegis Locker at HV: a nanosuit of %.0f EU charged in %d ticks (GregTech's HV Locker, one amp a piece: %.0f)", full, n, full / 2048));
        check(s.isEmpty() && alone && kept && weak && front && full > 0 && charge >= full * .999 && n < full / 4096 && in >= charge + m.eu && in < (charge + m.eu) * 1.01 && !m.lockerGuarded(),
            "Aegis Locker: only its owner swaps, a core sets the voltage, a nanosuit fills sooner than in GregTech's, over a restart (" + s + alone + kept + weak + front + ", " + (long) charge + " of " + (long) full + " from " + in + ", " + (long) m.eu + " left, " + n + " ticks)");
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) tick(0);
    }

    // ---- 58, 59 -----------------------------------------------------------------------------------------------------------------

    /** Ticks and EU for one of its recipe, over a long run. */
    private double[] rate(gregtech.api.util.GTRecipe r, int level) {
        eu = magic = ticks = 0;
        nanos = steps = 0;
        long made = 0;
        for (int i = 0; i < 6000; i++) {
            for (int k = 0; k < r.mInputs.length; k++) {
                m.slots[k] = r.mInputs[k].copy();
                m.slots[k].stackSize = r.mInputs[k].stackSize == 0 ? 1 : 64;
            }
            m.changed = true;
            step(level);
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (m.slots[k] != null) {
                if (TileMachine.same(m.slots[k], r.mOutputs[0])) made += m.slots[k].stackSize;
                m.slots[k] = null;
            }
            if (i == 3000) reload();
        }
        double n = Math.max(1e-9, made / (double) r.mOutputs[0].stackSize);
        return new double[] { 6000 / n, eu / n, magic / n };
    }

    private void focus() {
        ItemStack glass = null;
        for (org.apache.commons.lang3.tuple.Pair<Block, Integer> p : gregtech.api.util.GlassTier.getGlassList()) {
            Integer n = gregtech.api.util.GlassTier.getGlassBlockTier(p.getLeft(), p.getRight());
            if (n != null && n >= 5 && net.minecraft.item.Item.getItemFromBlock(p.getLeft()) != null) {
                glass = new ItemStack(p.getLeft(), 12, p.getRight());
                break;
            }
        }
        for (GrandKind k : new GrandKind[] { GrandKind.ENGRAVER, GrandKind.POLARIZER }) {
            boolean beam = k == GrandKind.ENGRAVER;
            stand(k);
            String s = "";
            gregtech.api.util.GTRecipe r = null;
            for (gregtech.api.util.GTRecipe q : GrandRecipes.map(k, 0).getAllRecipes()) {
                if (q.mFakeRecipe || !q.mEnabled || q.mSpecialValue != 0 || q.mEUt > 512 || q.mOutputs.length != 1 || q.mOutputs[0] == null || q.mFluidInputs.length > 0 || q.mInputs.length != (beam ? 2 : 1)) continue;
                boolean plain = true;
                for (ItemStack i : q.mInputs) if (i == null || i.stackSize > 4) plain = false;
                if (!plain || beam && q.mInputs[0].stackSize == 0 == (q.mInputs[1].stackSize == 0)) continue;
                r = q;
                break;
            }
            if (r == null) {
                check(false, k.title() + ": no recipe to try");
                continue;
            }
            int[] modes = beam ? new int[] { 0, 1 } : new int[] { 0, 2 };
            double[][] got = new double[4][];
            ItemStack[] parts = beam
                ? new ItemStack[] { new ItemStack(GregTechAPI.sLaserRender), glass, tectech.thing.CustomItemList.eM_dynamoTunnel1_IV.get(1), gregtech.api.enums.ItemList.Machine_Multi_IndustrialLaserEngraver.get(1) }
                : new ItemStack[] { glass, gregtech.api.enums.ItemList.Hatch_Electromagnet.get(1), gregtech.api.enums.ItemList.Electromagnet_Samarium.get(1), gregtech.api.enums.ItemList.Machine_Multi_IndustrialElectromagneticSeparator.get(1) };
            for (int n = 0; n < 4; n++) {
                fresh(4);
                TileGrandMachine g = (TileGrandMachine) m;
                g.setMode(modes[n >> 1]);
                if (n > 1) for (int i = 0; i < 4; i++) {
                    if (!g.valid(5 + i, parts[i])) s += "part " + (6 + i) + " doesn't go in; ";
                    m.slots[5 + i] = parts[i].copy();
                    if (g.valid(5 + i, r.mInputs[0])) s += "stock goes into " + (6 + i) + "; ";
                }
                m.changed = true;
                got[n] = rate(r, n % 2 * 3);
                if (n > 1) {
                    for (int i = 0; i < 4; i++) if (!ItemStack.areItemStacksEqual(m.slots[5 + i], parts[i])) s += "part " + (6 + i) + " is gone; ";
                    m.slots[0] = null;
                    if (g.wants(r.mInputs[0]) != 1 || g.wants(parts[3]) != 0) s += "tags; ";
                }
                SelfTest.log(String.format("RIVAL %s %s x%d: %.3f ticks, %.0f EU and %.4f magic an item, %.2f us a tick", k.title(), k.modes()[modes[n >> 1]], n % 2 * 3 + 1, got[n][0], got[n][1], got[n][2], nanos / 1000.0 / steps));
            }
            // GregTech's with the same parts take 80% (a Samarium magnet 60%) of the recipe's EU before overclocks
            if (got[2][1] > got[0][1] * .92 || got[2][0] > got[0][0] * 1.01 || got[2][1] > r.mEUt * (double) r.mDuration * .8 || got[3][0] > got[2][0] / 2.5 || got[3][1] > got[2][1] * 1.01) s += "rates; ";
            fresh(4);
            ((TileGrandMachine) m).setMode(modes[1]);
            m.slots[0] = r.mInputs[0].copy();
            for (int i = 0; i < 60; i++) step(0);
            if (m.job != null) s += "ran without its parts; ";
            check(s.isEmpty(), k.title() + "'s second setting: its parts stay, tags fill only the stock, less EU an item, over a restart (" + s + ")");
        }
    }

    private void potions() {
        TileSoloMachine b = solo(SoloKind.BREWER);
        String s = "", none = "";
        Object[][] all = { { "potion.regen", new ItemStack(Items.glowstone_dust), "potion.regen.strong" }, { "potion.regen", new ItemStack(Items.gunpowder), "potion.regen.splash" },
            { "potion.regen", new ItemStack(Items.fermented_spider_eye), "potion.poison" }, { "potion.speed", new ItemStack(Items.redstone), "potion.speed.long" }, { "potion.awkward", new ItemStack(Items.ghast_tear), "potion.regen" } };
        for (Object[] o : all) {
            net.minecraftforge.fluids.Fluid from = net.minecraftforge.fluids.FluidRegistry.getFluid((String) o[0]);
            if (from == null) {
                none += o[0] + " ";
                continue;
            }
            for (int doses : new int[] { 1, 8 }) {
                SoloSelfTest.fresh(b);
                b.slots[0] = ((ItemStack) o[1]).copy();
                b.slots[0].stackSize = doses;
                if (!b.pours(from)) s += o[0] + " doesn't go in; ";
                b.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(from, 750 * doses);
                b.changed = true;
                int n = 0;
                for (; n < 5000 && (b.fluidIn[0] != null || b.job != null || n < 3); n++) {
                    b.eu = b.euCap();
                    b.updateEntity();
                    if (n == 20) {
                        NBTTagCompound tag = new NBTTagCompound();
                        b.writeToNBT(tag);
                        b.readFromNBT(tag);
                    }
                }
                net.minecraftforge.fluids.FluidStack f = b.fluidOut[0];
                if (f == null || !f.getFluid().getName().equals(o[2]) || f.amount != 750 * doses || b.slots[0] != null) s += o[0] + " x" + doses + " gave " + (f == null ? "nothing" : f.getFluid().getName() + " " + f.amount) + "; ";
            }
        }
        SelfTest.log("Arcane Brewer potions: not registered here: " + (none.isEmpty() ? "none" : none));
        check(s.isEmpty() && none.isEmpty(), "Arcane Brewer: a dose with one modifier becomes the right potion, one or eight at once, over a restart (" + s + none + ")");
    }

    // ---- 56 ---------------------------------------------------------------------------------------------------------------------

    private void folds() {
        TileFold a = (TileFold) solo(SoloKind.TESSERACT_GENERATOR);
        ForgeDirection b = ForgeDirection.getOrientation(a.facing ^ 1);
        int x = a.xCoord + b.offsetX, y = a.yCoord, z = a.zCoord + b.offsetZ;
        t.world.setBlock(x, y, z, Blocks.furnace, 0, 2);
        net.minecraft.inventory.ISidedInventory far = (net.minecraft.inventory.ISidedInventory) t.world.getTileEntity(x, y, z);
        TileFold c = (TileFold) t.machine(SoloKind.TESSERACT_TERMINAL, a.xCoord + 6, a.zCoord);
        c.owner = SoloSelfTest.OWNER;
        a.setTag(TileRecipeMachine.TAG_IN, "test fold");
        c.setTag(TileRecipeMachine.TAG_IN, "Test Fold");
        a.eu = 0;
        String s = "";
        for (int i = 0; i < 45; i++) {
            a.updateEntity();
            c.updateEntity();
        }
        if (c.getSizeInventory() != 0) s += "open without power; ";
        a.eu = a.euCap();
        for (int i = 0; i < 45; i++) {
            a.updateEntity();
            c.updateEntity();
        }
        if (a.eu != a.euCap()) s += "paid for nothing; ";
        // the furnace's own rules hold: coal from the side is fuel, ore from above is for smelting
        ItemStack coal = new ItemStack(Items.coal, 5), ore = new ItemStack(Blocks.iron_ore, 3);
        if (c.getSizeInventory() != 3 || c.getAccessibleSlotsFromSide(1)[0] != 0 || !c.canInsertItem(0, ore, 1) || c.canInsertItem(1, ore, 2) || !c.canInsertItem(1, coal, 2)) s += "the furnace's rules; ";
        c.setInventorySlotContents(0, ore);
        c.setInventorySlotContents(1, coal);
        if (far.getStackInSlot(0) != ore || far.getStackInSlot(1) != coal || c.decrStackSize(0, 1).stackSize != 1 || far.getStackInSlot(0).stackSize != 2) s += "goods; ";
        if (c.inside().getStackInSlot(0) != null || a.inside().getStackInSlot(0) != null) s += "something was left on the way; ";
        double[] cost = new double[2];
        for (int level : new int[] { 0, 3 }) {
            a.eu = a.euCap();
            a.overclock = level;
            a.charge = 1000;
            double from = a.eu, magics = a.charge;
            for (int i = 0; i < 200; i++) {
                c.getStackInSlot(0);
                a.charge += level > 0 && i % 20 == 0 ? 1000 - a.charge : 0;
                a.updateEntity();
                c.updateEntity();
            }
            cost[level == 0 ? 0 : 1] = (from - a.eu) / 200;
            if (level > 0 != a.charge < magics) s += "magic at x" + (level + 1) + "; ";
        }
        a.overclock = 0;
        long from = System.nanoTime();
        for (int i = 0; i < 200_000; i++) c.getStackInSlot(i & 1);
        double each = (System.nanoTime() - from) / 200_000 / 1000.0;
        for (TileFold f : new TileFold[] { a, c }) { // a restart
            NBTTagCompound tag = new NBTTagCompound();
            f.writeToNBT(tag);
            f.readFromNBT(tag);
        }
        for (int i = 0; i < 45; i++) {
            a.updateEntity();
            c.updateEntity();
        }
        if (c.getSizeInventory() != 3) s += "shut after a restart; ";
        c.setTag(TileRecipeMachine.TAG_IN, "other");
        if (c.getSizeInventory() != 0) s += "open under another name; ";
        c.setTag(TileRecipeMachine.TAG_IN, "test fold");
        for (int i = 0; i < 25; i++) c.updateEntity();
        boolean back = c.getSizeInventory() == 3;
        a.setTag(TileRecipeMachine.TAG_IN, "elsewhere");
        if (!back || c.getSizeInventory() != 0) s += "open to an anchor of another name; ";
        a.setTag(TileRecipeMachine.TAG_IN, "test fold");
        a.updateEntity();
        // another team's mirror, a block that is gone, and tanks
        c.owner = new java.util.UUID(7, 7);
        for (int i = 0; i < 25; i++) c.updateEntity();
        if (c.getSizeInventory() != 0) s += "open to a stranger; ";
        c.owner = SoloSelfTest.OWNER;
        for (int i = 0; i < 25; i++) c.updateEntity();
        t.world.setBlockToAir(x, y, z);
        if (c.getSizeInventory() != 0 || c.getStackInSlot(0) != null || c.decrStackSize(0, 1) != null) s += "reached a block that is gone; ";
        TileSoloMachine tank = t.machine(SoloKind.HEATER, x, z);
        tank.owner = SoloSelfTest.OWNER;
        net.minecraftforge.fluids.FluidStack water = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 500);
        int took = c.fill(ForgeDirection.UP, water, true);
        if (took != 500 || tank.fluidIn[0] == null || tank.fluidIn[0].amount != 500) s += "water " + took + "; ";
        m = c;
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) tick(0);
        SelfTest.log(String.format("RIVAL Fold Mirror: %.0f EU a tick in use, %.0f at x4, 0 at rest (GregTech's %d always), %.3f us to look at a slot", cost[0], cost[1], TesseractWork.theirs(false), each));
        check(s.isEmpty() && cost[0] < TesseractWork.theirs(false) * .35 && cost[1] < cost[0] / 3, "Fold Anchor and Mirror: a far block's own slots and tanks, for its team only, paid only when used, over a restart (" + s + ")");
        t.world.setBlockToAir(c.xCoord, y, c.zCoord);
        t.world.setBlockToAir(x, y, z);
    }

    // ---- 55 ---------------------------------------------------------------------------------------------------------------------

    // ---- 65, 66 -----------------------------------------------------------------------------------------------------------------

    private void time() {
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
    }

    private void tower() {
        TileGrandMachine g = stand(GrandKind.MANUAL);
        int rings = g.length - 1, core = Math.max(3, rings + 1), low = core - rings;
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        Sink out = new Sink();
        int x = g.xCoord - f.offsetX, y = g.yCoord + g.length + 1, z = g.zCoord - f.offsetZ;
        t.world.setBlock(x, y, z, Blocks.chest, 2, 2);
        t.world.setTileEntity(x, y, z, out);
        TileMachinePart rear = (TileMachinePart) t.world.getTileEntity(g.xCoord - 2 * f.offsetX - f.offsetZ, g.yCoord, g.zCoord - 2 * f.offsetZ + f.offsetX);
        String s = "", rate = "";
        fresh(core);
        g.eu = 0;
        g.slots[0] = new ItemStack(bartworks.common.loaders.ItemRegistry.BW_BLOCKS[2], 8 * rings, 1);
        g.slots[1] = new ItemStack(bartworks.common.loaders.ItemRegistry.BW_BLOCKS[2], rings, 0);
        g.slots[4] = gregtech.api.enums.ItemList.Hatch_Maintenance.get(1);
        g.slots[5] = new ItemStack(GregTechAPI.sBlockCasings1, 14, 2);
        double in = 0;
        for (int mode = 0; mode < 2; mode++) {
            int from = mode == 0 ? low : core, to = mode == 0 ? core : low;
            g.mode = mode; // what it still holds goes along
            g.slots[2] = gregtech.api.enums.ItemList.HATCHES_ENERGY[from].get(1);
            g.slots[3] = gregtech.api.enums.ItemList.HATCHES_DYNAMO[to].get(1);
            ManualWork.formed(g);
            double plain = 0;
            for (int level = 0; level < 4; level += 3) {
                double had = out.got, start = in;
                nanos = steps = 0;
                out.amps = 1000;
                out.volts = out.most = 0;
                int n = (int) Math.min(20_000, Math.max(400, 8 * ItemVoltageCore.volts(core) / ItemVoltageCore.volts(low)));
                for (int i = 0; i < n; i++) {
                    g.overclock = level;
                    g.charge = level > 0 ? 10_000 : 0;
                    in += rear.injectEnergyUnits(f.getOpposite(), ItemVoltageCore.volts(from), 64) * ItemVoltageCore.volts(from);
                    time();
                    if (i == n / 2) {
                        reload();
                        ManualWork.formed(g);
                    }
                }
                double each = (out.got - had) / n;
                rate += String.format("%s x%d %.0f EU a tick, %.2f us; ", GrandWork.of(GrandKind.MANUAL).note(g), level + 1, each, nanos / 1000.0 / steps);
                if (Math.abs(out.got + g.eu - in) > .5 || out.volts != ItemVoltageCore.volts(to) || each <= 0 || level > 0 && each < 3.5 * plain) s += "mode " + mode + " x" + (level + 1) + ": in " + in + ", out " + out.got + " at " + out.volts + " V, holds " + g.eu + ", status " + g.status + "; ";
                plain = each;
                out.amps = 0; // nobody takes any
                for (int i = 0; i < 100; i++) {
                    in += rear.injectEnergyUnits(f.getOpposite(), ItemVoltageCore.volts(from), 64) * ItemVoltageCore.volts(from);
                    time();
                }
                double full = in;
                for (int i = 0; i < 10; i++) in += rear.injectEnergyUnits(f.getOpposite(), ItemVoltageCore.volts(from), 64) * ItemVoltageCore.volts(from);
                if (mode == 1 && full != in || g.eu > g.euCap()) s += "overfull " + g.eu + " of " + g.euCap() + "; ";
            }
        }
        SelfTest.log("RIVAL Runic Step Tower, " + rings + " rings: " + rate);
        check(s.isEmpty(), "Runic Step Tower: both ways through a reload, a blocked receiver and a change of direction, not one EU made or lost, four times the rate on magic (" + s + ")");
    }

    private void salt() {
        m = solo(SoloKind.SALT_PROCESSOR);
        every(RecipeMaps.reactorProcessingUnitRecipes, 5, 2, "Reactor Processing Unit");
        t.clear();
        m = solo(SoloKind.COLD_TRAP);
        every(RecipeMaps.coldTrapRecipes, 5, 2, "Cold Trap");
        t.clear();
        String s = "";
        for (int i = 0; i < 2; i++) { // all lanes full
            m = solo(i == 0 ? SoloKind.SALT_PROCESSOR : SoloKind.COLD_TRAP);
            for (GTRecipe r : (i == 0 ? RecipeMaps.reactorProcessingUnitRecipes : RecipeMaps.coldTrapRecipes).getAllRecipes()) {
                fresh(5);
                int n = m.parallel(), wet = 0;
                SoloSelfTest.load(m, r, n);
                run(r.mOutputs[0], 0, 400_000);
                for (net.minecraftforge.fluids.FluidStack q : m.fluidOut) if (q != null) wet += q.amount;
                double theirs = r.mDuration;
                for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(5); v *= 4) theirs /= 2;
                SelfTest.log(String.format("RIVAL %s, IV, %d batches together: %.1f times GregTech's rate, %.0f%% of its EU", m.kind().title(), n, n * theirs / ticks, 100 * eu / n / r.mEUt / r.mDuration));
                if (wet != n * r.mFluidOutputs[0].amount || n * theirs / ticks < 2.5) s += r.mOutputs[0].getDisplayName() + " " + wet + " mB in " + ticks + "; ";
            }
            t.clear();
        }
        check(s.isEmpty(), "The salt pair fills every lane (" + s + ")");
        m = solo(SoloKind.COLD_TRAP);
    }

    private void sun() {
        TileGrandMachine g = stand(GrandKind.SOLAR_TOWER);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        long day = t.world.getWorldTime();
        int dark = t.world.skylightSubtracted;
        t.world.setWorldTime(6000);
        t.world.skylightSubtracted = 0;
        t.world.prevRainingStrength = t.world.rainingStrength = 0; // rain halves the mirrors, as it does GregTech's
        t.world.getWorldInfo().setRaining(false);
        java.util.List<int[]> field = new java.util.ArrayList<>();
        for (int i = 0; i < 88; i++) field.add(SolarTowerWork.mirror(g, i));
        for (int[] p : field) {
            t.world.setBlock(p[0], p[1], p[2], GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[864].getTileEntityBaseType(), 2);
            gregtech.api.metatileentity.BaseMetaTileEntity b = (gregtech.api.metatileentity.BaseMetaTileEntity) t.world.getTileEntity(p[0], p[1], p[2]);
            b.setInitialValuesAsNBT(new NBTTagCompound(), (short) 864);
            b.setOwnerUuid(SoloSelfTest.OWNER);
        }
        String s = "";
        net.minecraftforge.fluids.Fluid cold = SolarTowerWork.salt(false), hot = SolarTowerWork.salt(true);
        double plain = 0;
        for (int level = 0; level < 4; level += 3) {
            fresh(4);
            SolarTowerWork.formed(g);
            int[] n = { 64, 64, 64, 58, 64, 2, 60, 60, 1 };
            for (int i = 0; i < 9; i++) (g.slots[i] = SolarTowerWork.stock(i)).stackSize = n[i];
            g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(cold, 4_000_000);
            nanos = steps = 0;
            int pulses = level == 0 ? 150 : 40, heat = 0;
            double theirs = 0;
            for (int i = 0; i < pulses; i++) { // GregTech's own sum: a hundred to warm up, then all heat above 30,000 goes into salt
                double e = (7000 - Math.pow(Math.abs(heat - 50000), .8)) / 7000;
                heat = Math.min(100_000, heat + (int) (88 * e * 12)) - 10;
                if (i >= 100 && heat >= 30_000) {
                    theirs += heat;
                    heat = 0;
                }
            }
            for (int i = 0; i < pulses * SolarTowerWork.CYCLE; i++) {
                g.overclock = level;
                g.charge = level > 0 ? 100_000 : 0;
                time();
                if (i == 777) {
                    reload();
                    SolarTowerWork.formed(g);
                }
            }
            double made = 0;
            for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null && q.getFluid() == hot) made += q.amount;
            SelfTest.log(String.format("RIVAL Heliostat Spire x%d, 88 mirrors: %.0f mB of hot salt in %d ticks from cold (GregTech's %.0f), %.2f us a tick", level + 1, made, pulses * 200, theirs, nanos / 1000.0 / steps));
            boolean whole = made == 4_000_000 - (g.fluidIn[0] == null ? 0 : g.fluidIn[0].amount);
            made += g.own.getInteger("HelioHeat68"); // the heat it holds counts too, on both sides
            theirs += heat;
            if (!whole || made <= 1.05 * theirs) s += "x" + (level + 1) + " " + made + " of " + theirs + ", heat " + g.own + ", status " + g.status + "; ";
            if (level == 0) plain = made / pulses;
            else if (made / pulses < 3 * plain) s += "x4 only " + made / pulses + " a pulse against " + plain + "; ";
        }
        int[] p = field.get(20); // a gap in the first ring
        t.world.setBlockToAir(p[0], p[1], p[2]);
        int rest = g.fluidIn[0].amount, warm = g.own.getInteger("HelioHeat68");
        for (int i = 0; i < 1000; i++) time();
        if (g.fluidIn[0].amount != rest || g.own.getInteger("HelioHeat68") > warm) s += "works through a gap; ";
        for (int[] q : field) t.world.setBlockToAir(q[0], q[1], q[2]);
        t.world.setWorldTime(day);
        t.world.skylightSubtracted = dark;
        check(s.isEmpty(), "Heliostat Spire: more hot salt than a Solar Tower with the same mirrors, three times as much and more on magic, one for one with the cold, through a reload; nothing through a gap in its ring (" + s + ")");
    }

    private void sparge() {
        TileGrandMachine g = stand(GrandKind.SPARGE);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        for (int i = 1; i <= 6; i++) { // left by a taller tower before it
            net.minecraft.block.Block b = t.world.getBlock(g.xCoord - f.offsetX, g.yCoord + i, g.zCoord - f.offsetZ);
            if (b != Blocks.air) SelfTest.log("in the shaft at " + i + ": " + b.getUnlocalizedName());
            t.world.setBlockToAir(g.xCoord - f.offsetX, g.yCoord + i, g.zCoord - f.offsetZ);
        }
        String s = "";
        for (GTRecipe r : RecipeMaps.spargeTowerRecipes.getAllRecipes()) for (int level = 0; level < 4; level += 3) {
            fresh(5);
            (g.slots[0] = gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_Sparge_Tower_Exterior.get(45)).stackSize = 45;
            g.slots[1] = gregtech.api.enums.ItemList.Hatch_Maintenance.get(1);
            for (int i = 0; i < 2; i++) (g.fluidIn[i] = r.mFluidInputs[i].copy()).amount *= 20;
            g.changed = true;
            eu = magic = ticks = 0;
            int gas = r.mFluidInputs[0].amount * 20;
            NBTTagCompound had = null;
            do {
                step(level);
                if (ticks == 20) { // a restart keeps the split
                    had = jobFluids();
                    reload();
                    if (!had.equals(jobFluids())) s += "another split after a reload; ";
                }
                if (ticks == 30 && g.job == null) {
                    s += r.mFluidInputs[1].getLocalizedName() + " x" + (level + 1) + ": no batch, status " + g.status + ", " + GrandWork.of(GrandKind.SPARGE).note(g) + ", " + r.mEUt + " EU " + r.mDuration + " ticks; ";
                    break;
                }
                if (ticks == 30 && level == 0) { // something in its shaft
                    int x = g.xCoord - f.offsetX, z = g.zCoord - f.offsetZ;
                    double done = g.job.done;
                    t.world.setBlock(x, g.yCoord + 3, z, Blocks.stone);
                    for (int i = 0; i < 60; i++) step(0);
                    if (g.job == null || g.job.done > done + 30) s += "works through a block in its shaft; ";
                    t.world.setBlockToAir(x, g.yCoord + 3, z);
                    ticks -= 60;
                }
            } while ((g.job != null || g.fluidIn[0] != null) && ticks < 20_000);
            int rest = 0, kinds = 0, salt = 0;
            for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null) {
                kinds++;
                if (q.isFluidEqual(r.mFluidOutputs[0])) salt += q.amount;
                else rest += q.amount;
            }
            double theirs = 20.0 * r.mDuration, use = eu / theirs / r.mEUt;
            SelfTest.log(String.format("RIVAL Aether Sparge Tower x%d, %s: 20 batches in %d ticks (GregTech's %.0f), %.0f%% of its EU, %.0f magic", level + 1, r.mFluidInputs[1].getLocalizedName(), ticks, theirs, use * 100, magic));
            if (kinds != 7 || salt != 1000 || rest != gas || ticks > theirs / (level == 0 ? 2.2 : 8) || use > (level == 0 ? .36 : .1)) s += r.mFluidInputs[1].getLocalizedName() + " x" + (level + 1) + ": " + kinds + " kinds, " + salt + " salt, " + rest + " of " + gas + " gas in " + ticks + ", EU " + use + ", status " + g.status + "; ";
        }
        check(s.isEmpty(), "Aether Sparge Tower: all its recipes twice as fast and more for a third of the EU, eight times as fast on magic, every mB accounted for; it keeps its split over a restart and waits while its shaft is blocked (" + s + ")");
    }

    private void works() {
        TileGrandMachine g = stand(GrandKind.NUCLEAR_SALT);
        air(g, 1, 3, 5);
        air(g, 1, -3, 5);
        String s = "";
        for (GTRecipe r : RecipeMaps.nuclearSaltProcessingPlantRecipes.getAllRecipes()) for (int level = 0; level < 4; level += 3) {
            fresh(5);
            int dial = -1, n = 4;
            for (int c : new int[] { 1, 7, 8, 17, 18 }) if (r.mInputs.length > 0 && r.mInputs[0].isItemEqual(SteamRecipes.circuit(c))) dial = c;
            int[] parts = { 58, 30, 1, 1, 1, 1, 1 };
            for (int i = 0; i < 7; i++) (g.slots[i] = NuclearSaltWork.stock(i)).stackSize = parts[i];
            for (int i = 0; i < 2; i++) (g.fluidIn[i] = r.mFluidInputs[i].copy()).amount *= n;
            g.circuit = dial;
            g.changed = true;
            eu = magic = ticks = 0;
            int[] got = new int[r.mFluidOutputs.length];
            int batches = 0;
            do {
                step(level);
                if (ticks == 20) reload();
                if (ticks == 25) g.circuit = 0; // what it holds goes on
                if (ticks == 60) g.circuit = dial;
                if (ticks == 20 && g.job != null) batches = g.job.parallel;
                for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + g.outs(); i++) g.slots[i] = null;
            } while ((g.job != null || g.fluidIn[0] != null) && ticks < 200_000 && (ticks < 100 || g.job != null));
            boolean bad = false;
            for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null) for (int i = 0; i < got.length; i++) if (q.isFluidEqual(r.mFluidOutputs[i])) got[i] += q.amount;
            for (int i = 0; i < got.length; i++) bad |= r.getFluidOutputChance(i) >= 10_000 && got[i] != n * r.mFluidOutputs[i].amount;
            // GregTech's: 2.5 times its table's speed, as many at once as four amperes allow
            double all = (double) r.mDuration * r.mEUt * n, theirs = r.mDuration / 2.5;
            int p = (int) Math.min(n, 4 * ItemVoltageCore.volts(5) / r.mEUt);
            for (long e = r.mEUt * (long) p * 4; e <= 4 * ItemVoltageCore.volts(5); e *= 4) theirs /= 2;
            theirs *= (double) n / p;
            SelfTest.log(String.format("RIVAL Prismatic Salt Works x%d, circuit %d, %s: %d batches (%d at once) in %d ticks (GregTech's %.0f), %.0f%% of the table's EU (its plant 40%%), %.0f magic", level + 1, dial, r.mFluidInputs[1].getLocalizedName(), n, batches, ticks, theirs, 100 * eu / all, magic));
            if (bad || ticks > theirs / (level == 0 ? 1.8 : 6) + 5 || eu > all * .3) s += dial + " " + r.mFluidInputs[1].getLocalizedName() + " x" + (level + 1) + ": " + java.util.Arrays.toString(got) + " in " + ticks + " of " + theirs + ", EU " + eu / all + ", status " + g.status + " " + GrandWork.of(GrandKind.NUCLEAR_SALT).note(g) + "; ";
        }
        check(s.isEmpty(), "Prismatic Salt Works: all its recipes about twice as fast as the plant for less EU, six times and more on magic; through a reload and with its circuit changed (" + s + ")");
    }

    private void refinery() {
        TileGrandMachine g = stand(GrandKind.FUEL_PROCESSING);
        air(g, 3, 0, 1);
        String s = "";
        for (GTRecipe r : RecipeMaps.fissionFuelProcessingRecipes.getAllRecipes()) for (int level = 0; level < 4; level += 3) {
            int grade = r.mEUt <= ItemVoltageCore.volts(4) ? 4 : 5;
            fresh(grade);
            for (int i = 0; i < 9; i++) g.slots[i] = FuelProcessingWork.stock(i);
            if (grade == 5) g.slots[6] = gregtech.api.enums.ItemList.Hatch_Energy_IV.get(1);
            for (int i = 0; i < r.mFluidInputs.length; i++) g.fluidIn[i] = r.mFluidInputs[i].copy();
            g.changed = true;
            eu = magic = ticks = 0;
            do {
                step(level);
                if (ticks == 20) reload();
                if (ticks == 25) g.circuit = 3;
            } while (ticks < 200_000 && (ticks < 30 || g.job != null));
            int got = 0;
            for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null && q.isFluidEqual(r.mFluidOutputs[0])) got += q.amount;
            double all = (double) r.mDuration * r.mEUt;
            SelfTest.log(String.format("RIVAL Aether Fuel Refinery x%d, %s: %d mB in %d ticks (GregTech's %d), %.0f%% of its EU, %.0f magic", level + 1, r.mFluidOutputs[0].getLocalizedName(), got, ticks, r.mDuration, 100 * eu / all, magic));
            if (got != r.mFluidOutputs[0].amount || ticks > r.mDuration / (level == 0 ? 2.4 : 9) || eu > all * .35) s += r.mFluidOutputs[0].getLocalizedName() + " x" + (level + 1) + ": " + got + " mB in " + ticks + " of " + r.mDuration + ", EU " + eu / all + ", status " + g.status + " " + GrandWork.of(GrandKind.FUEL_PROCESSING).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Fuel Refinery: all its fuels 2.4 times as fast and more for a third of the EU, nine times on magic, through a reload (" + s + ")");
    }

    private void saltReactor() {
        TileGrandMachine g = stand(GrandKind.LFTR);
        for (int d = 1; d < 6; d++) for (int a = -2; a < 3; a++) for (int h = 1; h < 3; h++) air(g, d, a, h);
        for (int d = 2; d < 5; d += 2) for (int a = -1; a < 2; a += 2) air(g, d, a, 4);
        Sink out = sink(g, 1000);
        String s = "";
        for (GTRecipe r : RecipeMaps.liquidFluorineThoriumReactorRecipes.getAllRecipes()) for (int level = 0; level < 4; level += 3) {
            long theirs = r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.LFTR_OUTPUT_POWER, 0) * 4L; // four dynamos
            int grade = 4;
            while (ItemVoltageCore.volts(grade) * 16 < theirs) grade++;
            fresh(grade);
            for (int i = 0; i < 9; i++) g.slots[i] = LFTRWork.stock(i);
            for (int i = 3; i < 7; i++) g.slots[i] = (grade == 4 ? gregtech.api.enums.ItemList.Hatch_Dynamo_EV : grade == 5 ? gregtech.api.enums.ItemList.Hatch_Dynamo_IV : gregtech.api.enums.ItemList.Hatch_Dynamo_LuV).get(1);
            for (int i = 0; i < 2; i++) (g.fluidIn[i] = r.mFluidInputs[i].copy()).amount *= 2;
            g.changed = true;
            out.got = out.most = out.volts = 0;
            int warm = 0, n = 0;
            while (out.got == 0 && warm++ < 9000) {
                g.charge = 0;
                time();
            }
            out.got = out.most = 0;
            nanos = steps = 0;
            g.own.removeTag("LFTR72"); // from the beginning of a burn
            for (int i = 0; i < 2; i++) (g.fluidIn[i] = r.mFluidInputs[i].copy()).amount *= 2;
            while ((g.fluidIn[0] != null || g.own.hasKey("LFTR72")) && n++ < 9000) {
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                time();
                if (n == 100) reload();
            }
            int bad = 0;
            for (int i = 0; i < 4; i++) {
                int want = 0, got = 0;
                for (int k = 0; k < 4; k++) if (r.mFluidOutputs[k].isFluidEqual(r.mFluidOutputs[i])) want += 2 * r.mFluidOutputs[k].amount;
                for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null && q.isFluidEqual(r.mFluidOutputs[i])) got += q.amount;
                if (want != got) bad++;
            }
            double raw = 2.0 * theirs * r.mDuration;
            SelfTest.log(String.format("RIVAL Aether Salt Reactor x%d, %s: warm in %d ticks (5000), %.0f EU a tick (GregTech's %d), %.0f%% of its EU from a burn, at most %d A, %.2f us a tick", level + 1, r.mFluidInputs[0].getLocalizedName(), warm, (double) out.got / n, theirs, 100 * out.got / raw, out.most, nanos / 1000.0 / steps));
            if (bad > 0 || Math.abs(out.got / raw - 1.1) > .001 || (double) out.got / n < theirs * (level == 0 ? 1.9 : 7) || out.volts != ItemVoltageCore.volts(grade) || warm > 2600) s += grade + " x" + (level + 1) + ": " + out.got + " of " + raw + " in " + n + ", " + bad + " fluids wrong, warm " + warm + ", status " + g.status + " " + GrandWork.of(GrandKind.LFTR).note(g) + "; ";
        }
        t.world.setBlockToAir(out.xCoord, out.yCoord, out.zCoord);
        check(s.isEmpty(), "Aether Salt Reactor: twice the power of GregTech's and a tenth more from its fuel, four times that on magic, all its fluids back, through a reload (" + s + ")");
    }

    private void bed() {
        TileGrandMachine g = stand(GrandKind.THORIUM);
        for (int d = 1; d < 10; d++) for (int a = -4; a < 5; a++) for (int h = 1; h < 11; h++) if (Math.abs(d - 5) < 4 || Math.abs(a) < 4) air(g, d, a, h);
        net.minecraftforge.fluids.Fluid helium = gregtech.api.enums.Materials.Helium.getGas(1).getFluid(), cold = gregtech.api.util.GTModHandler.getIC2Coolant(1).getFluid();
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(5);
            for (int i = 0; i < 8; i++) g.slots[i] = ThoriumWork.stock(i);
            ItemStack b = new ItemStack(com.valier.tweaks.ModBlocks.barrel, 1, com.valier.tweaks.storage.BarrelTier.HV);
            NBTTagCompound root = new NBTTagCompound(), tag = new NBTTagCompound(), store = new NBTTagCompound();
            store.setTag("Item", new ItemStack(bartworks.common.tileentities.multis.MTEThoriumHighTempReactor.THTRMaterials.aTHTR_Materials, 1, 4).writeToNBT(new NBTTagCompound()));
            store.setLong("Amount", 675_000);
            tag.setTag("Store", store);
            root.setTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG, tag);
            b.setTagCompound(root);
            if (!g.valid(8, b)) s += "refuses the barrel; ";
            g.slots[8] = b;
            g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(helium, 730_000);
            g.changed = true;
            nanos = steps = 0;
            double hot = 0, paid = 0;
            int n = 0;
            do {
                g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(cold, 1_000_000);
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                g.eu = g.euCap();
                time();
                paid += g.euCap() - g.eu;
                for (int i = 0; i < g.fluidOut.length; i++) if (g.fluidOut[i] != null) {
                    hot += g.fluidOut[i].amount;
                    g.fluidOut[i] = null;
                }
                if (n == 500) reload();
            } while (n++ < 400_000 && g.finished == 0);
            int balls = 0, loose = 0;
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + g.outs(); i++) if (g.slots[i] != null) {
                if (g.slots[i].getItemDamage() == 5) balls += g.slots[i].stackSize;
                if (g.slots[i].getItemDamage() == 6) loose += g.slots[i].stackSize;
            }
            long left = g.slots[8] == null ? 0 : g.slots[8].getTagCompound().getCompoundTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG).getCompoundTag("Store").getLong("Amount");
            SelfTest.log(String.format("RIVAL Aether Thorium Reactor x%d: a cycle in %d ticks (GregTech's 648000), %.0f mB of hot coolant a tick (4800), %.0f M EU (2488 M), %d balls, %d pellets, %d left, %.2f us a tick", level + 1, n, hot / n, paid / 1e6, balls, loose, left, nanos / 1000.0 / steps));
            if (hot != 3_110_400_000D || balls != 52 || loose != 47 || left != 671_625 || n > (level == 0 ? 324_100 : 81_100) || paid > 1.25e9) s += "x" + (level + 1) + " " + hot + " mB in " + n + ", " + paid + " EU, " + balls + "/" + loose + "/" + left + ", status " + g.status + " " + GrandWork.of(GrandKind.THORIUM).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Thorium Reactor: the same heat from the same pellets as GregTech's in half the time for half the EU, an eighth on magic; the barrel comes back, through a reload (" + s + ")");
    }

    /** A packed barrel with this many of them. */
    private static ItemStack packed(ItemStack one, long n, int tier) {
        ItemStack b = new ItemStack(com.valier.tweaks.ModBlocks.barrel, 1, tier);
        NBTTagCompound root = new NBTTagCompound(), tag = new NBTTagCompound(), store = new NBTTagCompound();
        one.stackSize = 1;
        store.setTag("Item", one.writeToNBT(new NBTTagCompound()));
        store.setLong("Amount", n);
        tag.setTag("Store", store);
        root.setTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG, tag);
        b.setTagCompound(root);
        return b;
    }

    private void gas() {
        TileGrandMachine g = stand(GrandKind.HTGR);
        for (int d = 1; d < 8; d++) for (int a = -6; a < 7; a++) for (int h = 1; h < 9; h++) air(g, d, a, h);
        net.minecraftforge.fluids.Fluid cold = gregtech.api.util.GTModHandler.getIC2Coolant(1).getFluid(), water = gregtech.api.util.GTModHandler.getDistilledWater(1).getFluid();
        int[] n = { 273, 272, 164, 162, 45, 41, 30, 24, 23, 20, 17, 3, 2, 1, 1, 1, 1 };
        int fuel = ComponentSlots.FIRST + 8;
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(5);
            for (int i = 0; i < 17; i++) {
                ItemStack p = GasCooledWork.stock(i);
                if (i < 4) p = packed(p, n[i], com.valier.tweaks.storage.BarrelTier.HV);
                else p.stackSize = n[i];
                g.slots[ComponentSlots.index(i)] = p;
                if (!g.valid(ComponentSlots.index(i), p)) s += "refuses part " + i + "; ";
            }
            g.slots[fuel] = packed(kubatech.loaders.item.htgritem.HTGRItem.createTRISOFuel(gregtech.api.enums.Materials.Glowstone), 10_000, com.valier.tweaks.storage.BarrelTier.HV);
            g.fluidIn[0] = gregtech.api.enums.Materials.Helium.getGas(512_000);
            g.changed = true;
            nanos = steps = 0;
            int ticks = 0;
            long hot = 0, steam = 0;
            double paid = 0;
            do {
                g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(cold, 1_000_000);
                g.fluidIn[2] = new net.minecraftforge.fluids.FluidStack(water, 1_000_000);
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                g.eu = g.euCap();
                if (ticks == 10) reload();
                time();
                paid += g.euCap() - g.eu;
                for (int i = 0; i < g.fluidOut.length; i++) if (g.fluidOut[i] != null) {
                    if (g.fluidOut[i].getFluid().getName().equals("ic2hotcoolant")) hot += g.fluidOut[i].amount;
                    else steam += g.fluidOut[i].amount;
                    g.fluidOut[i] = null;
                }
            } while (++ticks < 3000 && g.finished == 0);
            double cold1 = nanos / 1000.0 / steps;
            int spent = 0;
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + g.outs(); i++) if (g.slots[i] != null) spent += g.slots[i].stackSize;
            long left = g.slots[fuel] == null ? 0 : g.slots[fuel].getTagCompound().getCompoundTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG).getCompoundTag("Store").getLong("Amount");
            nanos = steps = 0;
            for (int i = 0; i < 4000 && g.finished < 31; i++) {
                g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(cold, 1_000_000);
                g.fluidIn[2] = new net.minecraftforge.fluids.FluidStack(water, 1_000_000);
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                g.eu = g.euCap();
                time();
                java.util.Arrays.fill(g.fluidOut, null);
                for (int j = TileRecipeMachine.IN; j < TileRecipeMachine.IN + g.outs(); j++) g.slots[j] = null;
            }
            double after = nanos / 1000.0 / steps;
            if (g.finished < 31) s += "only " + g.finished + " runs, status " + g.status + "; ";
            // Something in the chamber stops it within three seconds.
            ForgeDirection f = ForgeDirection.getOrientation(g.facing);
            int bx = g.xCoord - 4 * f.offsetX, bz = g.zCoord - 4 * f.offsetZ, late = 0;
            t.world.setBlock(bx, g.yCoord + 5, bz, Blocks.stone, 0, 2);
            while (late < 100 && g.status != TileSoloMachine.LACKS) {
                g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(cold, 1_000_000);
                g.fluidIn[2] = new net.minecraftforge.fluids.FluidStack(water, 1_000_000);
                g.eu = g.euCap();
                time();
                java.util.Arrays.fill(g.fluidOut, null);
                for (int j = TileRecipeMachine.IN; j < TileRecipeMachine.IN + g.outs(); j++) g.slots[j] = null;
                late++;
            }
            t.world.setBlockToAir(bx, g.yCoord + 5, bz);
            if (late > 57) s += "runs on for " + late + " ticks with a block in its chamber; ";
            SelfTest.log(String.format("RIVAL Aether Gas Reactor x%d, 10000 glowstone: %d mB of hot coolant and %d of steam in %d ticks (GregTech's 202), %.0f EU (310272), %d spent, %d left, %.2f us a tick in the first run, %.2f in the 30 after it", level + 1, hot, steam, ticks, paid, spent, left, cold1, after));
            if (hot != 801_132 || steam != 25_629_760 || spent != 14 || left != 9985 || ticks > (level == 0 ? 81 : 21) || paid > 117_000) s += "x" + (level + 1) + " " + hot + "/" + steam + " in " + ticks + ", " + spent + "/" + left + ", " + paid + " EU, status " + g.status + " " + GrandWork.of(GrandKind.HTGR).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Gas Reactor: the same from the same fuel as GregTech's in less than half the time for less than half the EU, ten times as fast on magic, through a reload (" + s + ")");
    }

    private void cascade() {
        TileGrandMachine g = stand(GrandKind.XL_EXCHANGER);
        net.minecraftforge.fluids.Fluid hot = net.minecraftforge.fluids.FluidRegistry.getFluid("ic2hotcoolant"), water = gregtech.api.util.GTModHandler.getDistilledWater(1).getFluid();
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(6);
            for (int i = 0; i < 4; i++) g.slots[i] = CascadeWork.stock(i);
            g.circuit = 1;
            nanos = steps = 0;
            long[] sum = new long[4]; // hot in, cold out, water in, steam out
            long first = 0, last = 0, began = 0;
            int pulses = 0, ticks = 0;
            double magic = 0;
            while (pulses < 140 && ticks++ < 9000) {
                g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(hot, 200_000);
                g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(water, 1_000_000);
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                long was = g.finished;
                if (ticks == 55) reload();
                time();
                magic += level > 0 ? 10_000 - g.charge : 0;
                if (g.finished != was && ++pulses == 130) {
                    java.util.Arrays.fill(sum, 0);
                    began = ticks;
                } else {
                    sum[0] += 200_000 - g.fluidIn[0].amount;
                    sum[2] += 1_000_000 - g.fluidIn[1].amount;
                    for (net.minecraftforge.fluids.FluidStack q : g.fluidOut) if (q != null) sum[q.getFluid().getName().contains("steam") ? 3 : 1] += q.amount;
                }
                java.util.Arrays.fill(g.fluidOut, null);
            }
            double per = (double) sum[3] / sum[0], theirs = 400 * gregtech.api.registries.LHECoolantRegistry.getCoolant("ic2hotcoolant").steamMultiplier;
            SelfTest.log(String.format("RIVAL Aether Cascade x%d, hot: %.1f mB of superheated steam from 1 mB of coolant (GregTech's %.1f), a pulse of %d mB in %.1f ticks (20), %.1f steam from 1 water, %.0f magic in all, %.2f us a tick", level + 1, per, theirs, sum[0] / 10, (ticks - began) / 10.0, (double) sum[3] / sum[2], magic, nanos / 1000.0 / steps));
            if (sum[0] != 512_000 || sum[1] != sum[0] || Math.abs(per / theirs - 1.1) > .002 || Math.abs((double) sum[3] / sum[2] - 160) > .1 || ticks - began > (level == 0 ? 100 : 31)) s += "x" + (level + 1) + " " + java.util.Arrays.toString(sum) + " in " + (ticks - began) + ", " + pulses + " pulses, status " + g.status + " " + GrandWork.of(GrandKind.XL_EXCHANGER).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Cascade: a tenth more steam than GregTech's from the same coolant in half the time, a sixth on magic, all the coolant back, through a reload (" + s + ")");
    }

    /** The four large turbines, twelve small steel rotors each, tight. */
    private void choirs() {
        GrandKind[] kinds = { GrandKind.XL_STEAM, GrandKind.XL_HP, GrandKind.XL_SC, GrandKind.XL_GAS, GrandKind.XL_PLASMA };
        net.minecraftforge.fluids.FluidStack[] fuel = { gregtech.api.enums.Materials.Steam.getGas(1), net.minecraftforge.fluids.FluidRegistry.getFluidStack("ic2superheatedsteam", 1),
            net.minecraftforge.fluids.FluidRegistry.getFluidStack("supercriticalsteam", 1), gregtech.api.enums.Materials.Hydrogen.getGas(1), gregtech.api.enums.Materials.Helium.getPlasma(1) };
        double[] each = { .5, 1, 1, 20, gregtech.api.recipe.RecipeMaps.plasmaFuels.getBackend().findFuel(fuel[4]).mSpecialValue };
        int[][] stock = { { 440, 100, 36, 34, 20, 16 }, { 440, 100, 36, 34, 20, 16 }, { 440, 100, 36, 34, 20, 16 }, { 346, 76, 104, 80, 20, 16 }, { 352, 72, 100, 36, 32, 16 } };
        String s = "";
        for (int k = 0; k < 5; k++) {
            t.clear();
            TileGrandMachine g = stand(kinds[k]);
            ForgeDirection f = ForgeDirection.getOrientation(g.facing);
            for (int d = 0; d < 9; d++) for (int a = -4; a < 5; a++) air(g, d, a, 9);
            Sink out = new Sink();
            int x = g.xCoord + f.offsetX, y = g.yCoord, z = g.zCoord + f.offsetZ;
            t.world.setBlock(x, y, z, Blocks.chest, 2, 2);
            t.world.setTileEntity(x, y, z, out);
            for (int level = 0; level < 4; level += 3) {
                fresh(XLTurbineWork.tier(kinds[k]));
                gregtech.api.util.TurbineStatCalculator stat = null;
                for (int i = 0; i < 12; i++) {
                    ItemStack r = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(gregtech.common.items.IDMetaTool01.TURBINE_SMALL.ID, 1, gregtech.api.enums.Materials.Steel, gregtech.api.enums.Materials.Steel, null);
                    if (stat == null) stat = new gregtech.api.util.TurbineStatCalculator((gregtech.api.items.MetaGeneratedTool) r.getItem(), r);
                    if (!g.valid(ComponentSlots.index(i), r)) s += "refuses a rotor; ";
                    g.slots[ComponentSlots.index(i)] = r;
                }
                for (int i = 0; i < 6; i++) {
                    ItemStack p = XLTurbineWork.stock(kinds[k], i);
                    if (stock[k][i] > 64) p = packed(p, stock[k][i], com.valier.tweaks.storage.BarrelTier.HV);
                    else p.stackSize = stock[k][i];
                    if (!g.valid(ComponentSlots.index(12 + i), p)) s += kinds[k] + " refuses part " + i + "; ";
                    g.slots[ComponentSlots.index(12 + i)] = p;
                }
                g.changed = true;
                out.amps = 1000;
                out.got = out.most = out.volts = 0;
                long in = 0, back = 0;
                int warm = 0;
                double magic = 0;
                nanos = steps = 0;
                for (int i = 0; i < 2400; i++) {
                    if (i == 2000) {
                        in = back = out.got = 0;
                        magic = 0;
                        nanos = steps = 0;
                    }
                    g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(fuel[k].getFluid(), 100_000);
                    g.overclock = level;
                    double had = g.charge = level > 0 ? Math.min(2000, g.chargeCap()) : 0;
                    long got = out.got;
                    if (i == 1500) reload();
                    time();
                    magic += had - g.charge;
                    in += 100_000 - (g.fluidIn[0] == null ? 0 : g.fluidIn[0].amount);
                    for (int j = 0; j < g.fluidOut.length; j++) if (g.fluidOut[j] != null) {
                        back += g.fluidOut[j].amount;
                        g.fluidOut[j] = null;
                    }
                    if (out.got > got) warm++;
                }
                double eff = k == 3 ? stat.getGasEfficiency() : stat.getSteamEfficiency(), flow = 16 * (k == 3 ? stat.getOptimalGasFlow() : stat.getOptimalSteamFlow() * each[k]);
                double theirs = Math.floor(flow * eff);
                if (k == 4) { // GregTech's counts it in twenty ticks, and weak plasma loses some
                    long units = (long) (16 * stat.getOptimalPlasmaFlow() * 20 / each[4]);
                    eff = stat.getPlasmaEfficiency() * Math.min(1, Math.pow(each[4] * .005, 2) / Math.round(stat.getOptimalPlasmaEUt()));
                    theirs = Math.floor(units * each[4] / 20 * eff);
                }
                double ours = out.got / 400.0, gain = out.got / (in * each[k] * eff);
                SelfTest.log(String.format("RIVAL %s x%d: %.0f EU a tick (GregTech's %.0f), %.1f mB a tick in, %.1f back, %.0f%% of GregTech's EU a mB, %.1f magic a tick, at most %d A of %d V, %.2f us a tick", kinds[k].title, level + 1, ours, theirs, in / 400.0, back / 400.0, 100 * gain, magic / 400, out.most, out.volts, nanos / 1000.0 / steps));
                double want = level == 0 ? 1.1 : 4.4, cooled = k == 0 ? in / 160.0 : k == 3 ? 0 : in; // plasma comes back cooled
                if (Math.abs(ours / theirs - 2 * want) > .03 * want || Math.abs(gain / want - 1) > .01 || Math.abs(back - cooled) > 2 || warm < 2300) s += kinds[k] + " x" + (level + 1) + ": " + ours + "/" + theirs + " EU, gain " + gain + ", back " + back + " for " + in + ", on for " + warm + ", length " + g.length + ", check in " + g.checkIn + ", slots " + g.slots.length + ", rack " + (g.live != null) + ", tier " + g.tier() + ", status " + g.status + " " + GrandWork.of(kinds[k]).note(g) + "; ";
            }
            out.amps = 0;
            long in = 100_000;
            g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(fuel[k].getFluid(), (int) in);
            g.charge = 1000;
            for (int i = 0; i < 40; i++) time();
            if (g.charge != 1000 || g.fluidIn[0].amount != in) s += kinds[k] + " spends " + (in - g.fluidIn[0].amount) + " mB and " + (1000 - g.charge) + " magic on a full receiver; ";
            t.world.removeTileEntity(x, y, z);
            t.world.setBlockToAir(x, y, z);
        }
        check(s.isEmpty(), "The five large turbines: twice GregTech's power with a tenth more EU from the same steam or gas, four times that on magic, all the steam and the cooled plasma back, nothing spent on a full receiver, through a reload (" + s + ")");
    }

    /** A receiver in front of it, or beside it. */
    private Sink sink(int x, int y, int z) {
        Sink out = new Sink();
        t.world.setBlock(x, y, z, Blocks.chest, 2, 2);
        t.world.setTileEntity(x, y, z, out);
        out.amps = 1000;
        return out;
    }

    private Sink front(TileGrandMachine g) {
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        return sink(g.xCoord + f.offsetX, g.yCoord, g.zCoord + f.offsetZ);
    }

    private void bank() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.LAPOTRONIC);
        Sink out = front(g);
        fresh(4);
        g.slots[0] = new ItemStack(kekztech.common.Blocks.lscLapotronicEnergyUnit, 46, 0);
        g.slots[1] = new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(), 41, 0);
        g.slots[3] = new ItemStack(kekztech.common.Blocks.lscLapotronicEnergyUnit, 9, 7);
        g.slots[4] = gregtech.api.enums.ItemList.Hatch_Energy_EV.get(1L);
        g.slots[5] = gregtech.api.enums.ItemList.Hatch_Dynamo_EV.get(1L);
        g.check();
        g.checkIn = 0;
        String s = "";
        ForgeDirection back = ForgeDirection.getOrientation(g.facing).getOpposite();
        for (int level = 0; level < 4; level += 3) {
            g.eu = 400_000_000;
            g.overclock = level;
            out.got = 0;
            nanos = steps = 0;
            double magic = 0;
            long in = 0;
            for (int i = 0; i < 400; i++) {
                double had = g.charge = level > 0 ? Math.min(1000, g.chargeCap()) : 0;
                time();
                if (i >= 200) in += 2048 * g.injectEnergyUnits(back, 2048, 1000);
                magic += had - g.charge;
            }
            double lost = 400_000_000 + in - out.got - g.eu;
            SelfTest.log(String.format("RIVAL Aether Lapotronic Bank x%d: %d EU out a tick, %d in, %.2f EU a tick lost (GregTech's 3), %.1f magic a tick, %.2f us a tick", level + 1, out.got / 400, in / 200, lost / 400, magic / 400, nanos / 1000.0 / steps));
            int a = level == 0 ? 16 : 64;
            if (out.got != 400L * 2048 * a || in != 200L * 2048 * a || lost < 400 || lost > 800 || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + out.got + " out, " + in + " in, " + lost + " lost, " + magic + " magic, status " + g.status + " " + GrandWork.of(GrandKind.LAPOTRONIC).note(g) + "; ";
        }
        // 2.30.0: by its power tag: a turbine fills it, and on Supply it fills a bender; not a block of the Grid between them
        TileSoloMachine[] far = new TileSoloMachine[2];
        for (int i = 0; i < 2; i++) {
            SoloKind k = i == 0 ? SoloKind.STEAM_TURBINE : SoloKind.BENDER;
            t.world.setBlock(g.xCoord + 3 * i, g.yCoord + 40, g.zCoord, com.valier.tweaks.ModBlocks.soloMachines[k.ordinal() / SoloKind.PAGE], k.ordinal() % SoloKind.PAGE, 3);
            far[i] = (TileSoloMachine) t.world.getTileEntity(g.xCoord + 3 * i, g.yCoord + 40, g.zCoord);
            SoloSelfTest.fresh(far[i]);
            SoloSelfTest.tier(far[i], 4);
            far[i].check();
            far[i].owner = g.owner;
            far[i].setTag(TileSoloMachine.TAG_POWER, "st bank");
        }
        far[1].eu = far[1].euCap(); // full: all of it is the bank's
        g.overclock = 0;
        out.amps = 0;
        g.eu = 100_000_000;
        g.setTag(TileSoloMachine.TAG_POWER, "st bank");
        double turbine = far[0].eu = 2_000_000;
        for (int i = 0; i < 100; i++) {
            far[0].clock++;
            far[0].work();
            time();
            com.valier.tweaks.grid.PowerTag.run(g.scope(), "st bank");
        }
        double filled = g.eu - 100_000_000;
        far[0].unplug();
        g.mode = 2;
        g.plug();
        far[1].eu = 0;
        for (int i = 0; i < 100; i++) {
            time();
            com.valier.tweaks.grid.PowerTag.run(g.scope(), "st bank");
        }
        check(filled > 100_000 && filled <= turbine - far[0].eu && far[1].eu >= 200_000, "Aether Lapotronic Bank: a turbine fills it by power tag, and it fills a machine on Supply (" + (long) filled + " of " + (long) (turbine - far[0].eu) + ", " + (long) far[1].eu + ")");
        far[1].unplug();
        g.setTag(TileSoloMachine.TAG_POWER, "");
        g.mode = 0;
        for (TileSoloMachine b : far) t.world.setBlockToAir(b.xCoord, b.yCoord, b.zCoord);
        g.eu = 100_000_000;
        double had = g.eu;
        reload();
        g.live = null;
        g.check();
        for (int i = 0; i < 10; i++) time();
        if (had - g.eu > 20 || g.euCap() != 540_000_000L) s += had + " EU before a reload, " + g.eu + " after, holds " + g.euCap() + "; ";
        check(s.isEmpty(), "Aether Lapotronic Bank: 16 A in and out, 64 on magic, loses half as much as GregTech's, keeps its EU through a reload (" + s + ")");
    }

    private void switchyard() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ACTIVE_TRANSFORMER);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        // Facing south: the left output is to the west, one block behind the front.
        int side = f.offsetZ != 0 ? -f.offsetZ : 0, along = f.offsetX;
        Sink left = sink(g.xCoord - f.offsetX + 2 * side, g.yCoord, g.zCoord - f.offsetZ + 2 * along), right = sink(g.xCoord - f.offsetX - 2 * side, g.yCoord, g.zCoord - f.offsetZ - 2 * along);
        fresh(6);
        g.slots[0] = tectech.thing.CustomItemList.eM_Power.get(22L);
        g.slots[1] = gregtech.api.enums.ItemList.Hatch_Energy_LuV.get(4L);
        g.slots[2] = gregtech.api.enums.ItemList.Hatch_Dynamo_EV.get(4L);
        g.slots[3] = gregtech.api.enums.ItemList.Hatch_Dynamo_IV.get(4L);
        g.check();
        g.checkIn = 0;
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            g.overclock = level;
            left.got = right.got = 0;
            nanos = steps = 0;
            double magic = 0, spent = 0;
            for (int i = 0; i < 200; i++) {
                double had = g.charge = level > 0 ? Math.min(1000, g.chargeCap()) : 0;
                g.eu = g.euCap();
                time();
                spent += g.euCap() - g.eu;
                magic += had - g.charge;
            }
            int n = level == 0 ? 4 : 16;
            SelfTest.log(String.format("RIVAL Aether Switchyard x%d: left %d EU a tick, right %d, %.3f%% lost (GregTech's %.3f%%), %.1f magic a tick, %.2f us a tick", level + 1, left.got / 200, right.got / 200, 100 * (spent / (left.got + right.got) - 1), 100.0 * 2 * n / (n * 10240), magic / 200, nanos / 1000.0 / steps));
            if (left.got != 200L * 2048 * n || right.got != 200L * 8192 * n || spent != 200.0 * (n * 10240 + n) || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + left.got + " and " + right.got + " for " + spent + ", " + magic + " magic, holds " + g.euCap() + ", status " + g.status + " " + GrandWork.of(GrandKind.ACTIVE_TRANSFORMER).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Switchyard: four hatches a side carry four packets, sixteen on magic, for half of GregTech's loss (" + s + ")");
    }

    private void trifold() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.UNIVERSAL_ENGINE);
        air(g, 7, 0, 7);
        Sink out = front(g);
        int[] stock = { 114, 72, 39, 20, 12, 10 };
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(6);
            for (int i = 0; i < 7; i++) {
                ItemStack p = UniversalWork.stock(i);
                if (i < 2) p = packed(p, stock[i], com.valier.tweaks.storage.BarrelTier.HV);
                else if (i < 6) p.stackSize = stock[i];
                if (!g.valid(i, p)) s += "refuses part " + i + "; ";
                g.slots[i] = p;
            }
            nanos = steps = 0;
            out.got = 0;
            int on = 0;
            double magic = 0;
            for (int run = 0; run < 20; run++) {
                g.fluidIn[0] = gregtech.api.enums.Materials.Hydrogen.getGas(10_000);
                g.fluidIn[1] = net.minecraftforge.fluids.FluidRegistry.getFluidStack("combustionpromotor", 1000);
                g.changed = true;
                for (int i = 0; i < 40; i++) {
                    if (i > 12 && g.status != TileRecipeMachine.RUNNING) break;
                    double had = g.charge = level > 0 ? Math.min(1000, g.chargeCap()) : 0;
                    g.overclock = level;
                    long was = out.got;
                    if (run == 3 && i == 4) reload();
                    time();
                    if (out.got > was) on++;
                    magic += had - g.charge;
                }
                if (g.fluidIn[0] != null || g.fluidIn[1] != null) s += "leaves fuel in run " + run + "; ";
            }
            double theirs = 200_000 * Math.exp(-.4) * 1.5, ours = out.got / 20.0;
            SelfTest.log(String.format("RIVAL Trifold Engine x%d: %.0f EU from 10000 mB of hydrogen and 1000 of promoter (GregTech's %.0f), in %.1f ticks (20), %.1f magic a tick, %.2f us a tick", level + 1, ours, theirs, on / 20.0, magic / on, nanos / 1000.0 / steps));
            if (Math.abs(ours / theirs / (level == 0 ? 1.1 : 4.4) - 1) > .005 || on != 200 || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + ours + " EU in " + on + ", " + magic + " magic, status " + g.status + " " + GrandWork.of(GrandKind.UNIVERSAL_ENGINE).note(g) + "; ";
        }
        check(s.isEmpty(), "Trifold Engine: a tenth more EU than GregTech's from the same fuel in half the time, four times that on magic, through a reload (" + s + ")");
    }

    private void comet() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ROCKETDYNE);
        for (int h = 2; h < 8; h++) for (int a = -2; a < 3; a += 4) air(g, h, a, 1);
        air(g, 9, 0, 1);
        Sink out = front(g);
        int[] stock = { 62, 8, 12, 4 };
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(5);
            for (int i = 0; i < 4; i++) {
                g.slots[i] = RocketWork.stock(i);
                g.slots[i].stackSize = stock[i];
            }
            g.slots[4] = tectech.thing.CustomItemList.eM_dynamoMulti4_IV.get(1L);
            if (!g.valid(4, g.slots[4])) s += "refuses a 4 A dynamo; ";
            int cv = 0, n = 0;
            double magic = 0;
            nanos = steps = 0;
            for (int i = 0; i < 2400; i++) {
                if (i == 2000) {
                    out.got = n = 0;
                    magic = 0;
                    nanos = steps = 0;
                }
                if (g.fluidIn[0] == null || g.fluidIn[0].amount < 100) {
                    n += 100 - (g.fluidIn[0] == null ? 0 : g.fluidIn[0].amount);
                    g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(gtPlusPlus.core.fluids.GTPPFluids.RP1RocketFuel, 100);
                }
                g.fluidIn[1] = gregtech.api.enums.Materials.CarbonDioxide.getGas(1000);
                double had = g.charge = level > 0 ? Math.min(1000, g.chargeCap()) : 0;
                g.overclock = level;
                time();
                magic += had - g.charge;
            }
            cv = gregtech.api.recipe.RecipeMaps.rocketFuels.getBackend().findFuel(g.fluidIn[0]).mSpecialValue;
            // GregTech's burns 90 of the 100 mB in 20 ticks
            double theirs = Math.floor(16384.0 * RocketWork.rating(cv, 90, false) / 10000), ours = out.got / 400.0;
            SelfTest.log(String.format("RIVAL Comet Drive x%d, RP-1: %.0f EU a tick (GregTech's %.0f), %.2f mB a tick (4.5), %.1f magic a tick, %.2f us a tick", level + 1, ours, theirs, n / 400.0, magic / 400, nanos / 1000.0 / steps));
            if (Math.abs(ours / theirs / (level == 0 ? 2.2 : 8.8) - 1) > .01 || n < 3500 || n > 3700 || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + ours + "/" + theirs + " EU, " + n + " mB, status " + g.status + " " + GrandWork.of(GrandKind.ROCKETDYNE).note(g) + "; ";
        }
        check(s.isEmpty(), "Comet Drive: twice GregTech's power with a tenth more EU from the same rocket fuel, four times that on magic (" + s + ")");
    }

    private void caustic() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.NEUTRAL_ENGINE);
        Sink out = front(g);
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(5);
            g.slots[0] = gregtech.api.enums.ItemList.Casing_Strengthened_Inanimate.get(43L);
            g.slots[1] = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.frameGt, gregtech.api.enums.Materials.Polytetrafluoroethylene, 34L);
            g.slots[2] = gregtech.api.enums.ItemList.Casing_Pipe_Polytetrafluoroethylene.get(15L);
            g.slots[3] = gregtech.api.enums.ItemList.Hatch_Dynamo_IV.get(8L);
            g.mode = 1;
            g.check();
            g.checkIn = 0;
            nanos = steps = 0;
            long acid = 0;
            double magic = 0, held = 0;
            for (int i = 0; i < 1200; i++) {
                if (i == 200) {
                    acid = out.got = 0;
                    magic = 0;
                    held = g.eu;
                    nanos = steps = 0;
                }
                g.fluidIn[0] = gregtech.api.enums.Materials.SulfuricAcid.getFluid(1000);
                double had = g.charge = level > 0 ? Math.min(1000, g.chargeCap()) : 0;
                g.overclock = level;
                time();
                magic += had - g.charge;
                acid += 1000 - g.fluidIn[0].amount;
            }
            double per = (out.got + g.eu - held) / acid;
            SelfTest.log(String.format("RIVAL Aether Caustic Engine x%d, sulfuric acid at 200 mB: %.0f EU a tick (GregTech's 5600), %.2f EU a mB (28), %.1f mB a tick, %.1f magic a tick, %s, %.2f us a tick", level + 1, out.got / 1000.0, per, acid / 1000.0, magic / 1000, GrandWork.of(GrandKind.NEUTRAL_ENGINE).note(g), nanos / 1000.0 / steps));
            if (Math.abs(per / (level == 0 ? 30.8 : 123.2) - 1) > .001 || acid < 380_000 || acid > 400_000 || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + per + " EU a mB, " + acid + " mB, status " + g.status + " " + GrandWork.of(GrandKind.NEUTRAL_ENGINE).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Caustic Engine: twice GregTech's rate with a tenth more EU from the same acid, four times the EU on magic for no more acid (" + s + ")");
    }

    /** One tick with full power and, on magic, a full charge: what it took is added up. */
    private void pulse(int level) {
        double cap = m.eu = m.euCap(), had = m.charge = level > 0 ? m.chargeCap() : 0;
        m.overclock = level;
        time();
        eu += cap - m.eu;
        magic += had - m.charge;
        ticks++;
    }

    /** Runs dry: every thing it made is taken out and counted, items and mB alike. */
    private long drain(int level, int most) {
        eu = magic = ticks = 0;
        long got = 0;
        int quiet = 0;
        do {
            pulse(level);
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                got += m.slots[i].stackSize;
                m.slots[i] = null;
                m.changed = true;
            }
            for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) {
                got += m.fluidOut[i].amount;
                m.fluidOut[i] = null;
                m.changed = true;
            }
            quiet = m.job == null && !m.holding ? quiet + 1 : 0;
        } while (quiet < 3 && ticks < most);
        ticks -= quiet;
        return got;
    }

    /**
     * Many recipes of a map, each in a batch, beside GregTech's own machine: its time and EU by GregTech's calculator, on the
     * same core and amps. Ours must be twice as fast on less EU, and four times that on magic for a quarter of the EU.
     */
    private void beside(String name, gregtech.api.recipe.RecipeMap<?> map, int batch, int slots, int skipSpecial, java.util.function.BiFunction<gregtech.api.util.GTRecipe, Integer, double[]> theirs) {
        int n = 0, seen = 0;
        double slow = 99, dear = 0, slowMagic = 99, dearMagic = 0, fast = 0;
        String s = "", worst = "";
        nanos = steps = 0;
        TileGrandMachine g = (TileGrandMachine) m;
        java.util.List<gregtech.api.util.GTRecipe> all = new java.util.ArrayList<>(map.getAllRecipes());
        int every = Math.max(1, all.size() / 60);
        for (int k = 0; k < all.size(); k += every) {
            gregtech.api.util.GTRecipe r = all.get(k);
            if (!r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mEUt > g.volts() || r.mSpecialValue > skipSpecial || r.mSpecialItems != null || r.mFluidInputs.length > g.fluidIn.length) continue;
            int want = batch;
            for (ItemStack i : r.mInputs) if (i != null && i.stackSize > 0) want = Math.min(want, i.getMaxStackSize() / i.stackSize);
            for (net.minecraftforge.fluids.FluidStack f : r.mFluidInputs) if (f != null) want = Math.min(want, 1_000_000 / f.amount);
            if (want < 1 || r.mInputs.length == 0) continue;
            long[] made = new long[2];
            double[] time = new double[2], cost = new double[2];
            boolean ran = true;
            for (int magicOn = 0; magicOn < 2 && ran; magicOn++) {
                for (int i = 0; i < slots; i++) g.slots[i] = null;
                java.util.Arrays.fill(g.fluidIn, null);
                g.circuit = 0;
                int at = 0;
                for (ItemStack i : r.mInputs) if (i != null) {
                    if (i.stackSize == 0 && i.isItemEqual(SteamRecipes.circuit(i.getItemDamage() % 25))) {
                        g.circuit = i.getItemDamage();
                        continue;
                    }
                    if (at == slots) { ran = false; break; }
                    if (i.stackSize == 0) { // a mold stays where it is
                        g.slots[at] = i.copy();
                        g.slots[at++].stackSize = 1;
                        continue;
                    }
                    g.slots[at] = i.copy();
                    if (!g.valid(at, g.slots[at])) ran = false;
                    g.slots[at++].stackSize = i.stackSize * want;
                }
                for (int i = 0; i < r.mFluidInputs.length; i++) if (r.mFluidInputs[i] != null) {
                    net.minecraftforge.fluids.FluidStack f = r.mFluidInputs[i].copy();
                    f.amount *= want;
                    if (g.kind() == GrandKind.MEGA_CRACKER) ran &= g.pour(f, true) == f.amount;
                    else g.fluidIn[i] = f;
                }
                if (!ran) break;
                g.changed = true;
                g.job = null;
                made[magicOn] = drain(magicOn * 3, (int) Math.min(400_000, 40_000 + (long) r.mDuration * want));
                time[magicOn] = ticks;
                cost[magicOn] = eu;
                for (int i = 0; i < slots; i++) if (g.slots[i] != null && (i >= r.mInputs.length || r.mInputs[i] == null || r.mInputs[i].stackSize != 0)) ran = false;
            }
            seen++;
            if (!ran || made[0] == 0) {
                if (s.length() < 700) s += "left " + java.util.Arrays.toString(r.mInputs) + " for " + java.util.Arrays.toString(r.mOutputs) + java.util.Arrays.toString(r.mFluidOutputs) + " status " + g.status + "/" + g.why + " " + r.mDuration + " t at " + r.mEUt + ", heat " + r.mSpecialValue + ", GregTech finds " + found(map, r, g) + "; ";
                continue;
            }
            n++;
            double[] gt = theirs.apply(r, want);
            double q = gt[0] / time[0], e = cost[0] / gt[1], qm = gt[0] / time[1], em = cost[1] / gt[1];
            if (gt[0] <= 2 && time[0] <= gt[0]) q = qm = Math.max(q, 2); // no faster than a tick
            if (q < slow) worst = want + " x " + java.util.Arrays.toString(r.mInputs) + " " + r.mDuration + " t at " + r.mEUt + " EU/t: " + time[0] + " t and " + cost[0] + " EU, GregTech's " + gt[0] + " and " + gt[1];
            slow = Math.min(slow, q);
            fast = Math.max(fast, q);
            dear = Math.max(dear, e);
            slowMagic = Math.min(slowMagic, qm);
            dearMagic = Math.max(dearMagic, em);
            boolean luck = false; // a chance leaves its fraction to luck
            for (int i = 0; i < r.mOutputs.length; i++) luck |= r.getOutputChance(i) < 10_000;
            for (int i = 0; i < r.mFluidOutputs.length; i++) luck |= r.getFluidOutputChance(i) < 10_000;
            if ((luck ? made[1] < made[0] - 64 : made[0] != made[1]) && s.length() < 400) s += made[0] + " without and " + made[1] + " with magic from " + java.util.Arrays.toString(r.mInputs) + "; ";
        }
        SelfTest.log(String.format("RIVAL %s: %d of %d recipes, %.2f to %.1f times as fast as GregTech's, at most %.0f%% of its EU; x4 at least %.2f times and at most %.0f%%; %.2f us a tick; slowest %s", name, n, seen, slow, fast, 100 * dear, slowMagic, 100 * dearMagic, nanos / 1000.0 / Math.max(1, steps), worst));
        check(n >= 5 && slow >= 1.99 && dear < 1 && dearMagic <= dear && s.isEmpty(), name + ": twice GregTech's speed for less EU, nothing extra taken or made on magic (" + n + " of " + seen + ", " + slow + ", " + dear + ", " + dearMagic + "; " + worst + "; " + s + ")");
    }

    private void ember() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.EXOTHERMIC_HEARTH);
        for (int d = 1; d < 8; d++) for (int a = -3; a < 4; a++) for (int h = 0; h < 7; h++) if (d == 4 && a == 0) air(g, d, a, 9);
        fresh(8);
        for (int i = 0; i < 9; i++) {
            int at = ComponentSlots.FIRST + i;
            ItemStack p = packed(EmberWork.stock(i), EmberWork.NEED[i], com.valier.tweaks.storage.BarrelTier.HV);
            check(g.valid(at, p), "Aether Ember Hearth takes its bank " + (i + 1));
            g.slots[at] = p;
        }
        int heat = 9801;
        beside("Aether Ember Hearth, cold", gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes, 16, 9, heat, (r, n) -> {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(g.amps()).setParallel(n)
                .setRecipeHeat(r.mSpecialValue).setMachineHeat(EmberWork.capacity(g)).setHeatOC(true).setHeatDiscount(true).calculate();
            return new double[] { oc.getDuration(), (double) oc.getConsumption() * oc.getDuration() };
        });
        // Hot: twice the lanes after half an hour of work, or five minutes on Pyrotheum.
        g.own.setInteger("EmberWarm87", 36_000);
        g.own.setLong("EmberAt87", t.world.getTotalWorldTime());
        check(EmberWork.parallel(g) == 2 * Math.min(1_000_000, bartworks.common.configs.Configuration.Multiblocks.megaMachinesMax), "Aether Ember Hearth: hot, twice as many at once (" + EmberWork.parallel(g) + ")");
    }

    private void press() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.IMPLOSION);
        air(g, 1, 0, 1);
        air(g, 1, 0, 3);
        fresh(5);
        g.slots[8] = ImplosionWork.steel();
        g.slots[8].stackSize = 20;
        beside("Aether Implosion Press", gregtech.api.recipe.RecipeMaps.implosionRecipes, 6, 8, Integer.MAX_VALUE, (r, n) -> {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).calculate();
            return new double[] { (double) oc.getDuration() * n, (double) oc.getConsumption() * oc.getDuration() * n };
        });
    }

    private void containment() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ELECTRIC_IMPLOSION);
        fresh(12);
        g.slots[6] = packed(ElectricImplosionWork.reinforced(), 230, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[7] = ElectricImplosionWork.robust();
        g.slots[7].stackSize = 36;
        g.slots[8] = ElectricImplosionWork.neutronium();
        g.slots[8].stackSize = 24;
        for (int i = 6; i < 9; i++) check(g.valid(i, g.slots[i]), "Aether Containment Press takes its stock " + (i + 1));
        beside("Aether Containment Press", bartworks.API.recipe.BartWorksRecipeMaps.electricImplosionCompressorRecipes, 8, 6, Integer.MAX_VALUE, (r, n) -> {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).calculate();
            return new double[] { (double) oc.getDuration() * n, (double) oc.getConsumption() * oc.getDuration() * n };
        });
    }

    private void rays() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.MICROWAVE_GRINDER);
        for (int d = 1; d < 4; d++) for (int a = -1; a < 2; a++) for (int h = 1; h < 4; h++) air(g, d, a, h);
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            fresh(3);
            g.slots[7] = RayVaultWork.casing();
            g.slots[7].stackSize = 64;
            g.slots[8] = RayVaultWork.casing();
            g.slots[8].stackSize = 5;
            nanos = steps = 0;
            eu = magic = 0;
            long made = 0;
            for (int i = 0; i < 400; i++) {
                for (int k = 0; k < 7; k++) if (g.slots[k] == null) {
                    g.slots[k] = new ItemStack(k % 2 == 0 ? net.minecraft.init.Items.potato : net.minecraft.init.Items.beef, 64);
                    g.changed = true;
                }
                pulse(level);
                for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + g.outs(); k++) if (g.slots[k] != null) {
                    if (g.slots[k].getItem() == net.minecraft.init.Items.baked_potato || g.slots[k].getItem() == net.minecraft.init.Items.cooked_beef) made += g.slots[k].stackSize;
                    g.slots[k] = null;
                }
            }
            // GregTech's takes what lies in it, a minute and a half at most for one load: by the recipe 32 ticks at 4 EU each.
            SelfTest.log(String.format("RIVAL Aether Ray Vault x%d: %.1f items a tick, %.2f EU each (128 in the oven), %.1f magic a tick, %.2f us a tick", level + 1, made / 400.0, eu / made, magic / 400, nanos / 1000.0 / steps));
            if (made < (level == 0 ? 448 * 48 : 448 * 190) || eu / made > 8 || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + made + " made for " + eu + ", status " + g.status + " " + GrandWork.of(GrandKind.MICROWAVE_GRINDER).note(g) + "; ";
        }
        check(s.isEmpty(), "Aether Ray Vault: seven full trays every eight ticks, every two on magic (" + s + ")");
    }

    private void pond() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ALGAE_POND);
        for (int d = 1; d < 4; d++) for (int a = -1; a < 2; a++) for (int h = 2; h < 4; h++) {
            int[] o = Shape.offset(g.facing, a, h, d);
            t.world.setBlock(g.xCoord + o[0], g.yCoord + o[1], g.zCoord + o[2], Blocks.water, 0, 2);
        }
        String s = "";
        long[] took = new long[4], got = new long[4];
        for (int run = 0; run < 4; run++) {
            fresh(2);
            int[] stock = { 24, 5, 6, 64, 1 };
            for (int i = 0; i < 5; i++) {
                ItemStack p = i == 3 ? bartworks.API.BorosilicateGlass.getGlassBlock() == null ? null : new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(), 1, 0) : PondWork.stock(i == 4 ? 8 : 4 + i);
                p.stackSize = stock[i];
                if (!g.valid(4 + i, p)) s += "refuses " + p + "; ";
                g.slots[4 + i] = p;
            }
            if (run % 2 == 1) {
                g.slots[0] = PondWork.compost();
                g.slots[0].stackSize = 2;
            }
            nanos = steps = 0;
            eu = magic = ticks = 0;
            // Only the first crop: the next one starts at once.
            do {
                pulse(run < 2 ? 0 : 3);
                for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + g.outs(); k++) if (g.slots[k] != null) got[run] += g.slots[k].stackSize;
            } while (got[run] == 0 && ticks < 3000);
            took[run] = (long) ticks;
            SelfTest.log(String.format("RIVAL Bloom Basin x%d, %s: %d ticks (GregTech's %d), %.0f EU, %.0f magic, %d made, %.2f us a tick", run < 2 ? 1 : 4, run % 2 == 0 ? "no compost" : "2 compost", took[run], run % 2 == 0 ? 1600 : 1400, eu, magic, got[run], nanos / 1000.0 / steps));
            if (got[run] == 0 || g.slots[0] != null) s += "run " + run + " status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.ALGAE_POND).note(g) + "; ";
        }
        if (Math.abs(took[0] - 640) > 3 || Math.abs(took[1] - 560) > 3 || Math.abs(took[2] - 160) > 3 || Math.abs(took[3] - 140) > 3) s += java.util.Arrays.toString(took);
        check(s.isEmpty(), "Bloom Basin: 2.5 times GregTech's farm, ten times on magic (" + s + ")");
    }

    private void vat() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.CULTURE_VAT);
        for (int d = 1; d < 4; d++) for (int a = -1; a < 2; a++) for (int h = 1; h < 3; h++) air(g, d, a, h);
        String s = "";
        int n = 0;
        for (gregtech.api.util.GTRecipe r : bartworks.API.recipe.BartWorksRecipeMaps.bacterialVatRecipes.getAllRecipes()) {
            if (n >= 6 || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt > 512 || !(r.mSpecialItems instanceof ItemStack) || r.mFluidInputs.length != 1 || r.mFluidOutputs.length != 1) continue;
            gregtech.api.util.recipe.Sievert ray = r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.SIEVERT, null);
            if (ray != null && ray.sievert > 0 || r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.GLASS, 0) > 3) continue;
            int want = Math.min(1001, Math.min(64_000 / r.mFluidOutputs[0].amount, 1_000_000 / r.mFluidInputs[0].amount));
            for (int level = 0; level < 4; level += 3) {
                fresh(3);
                java.util.Arrays.fill(g.fluidIn, null);
                java.util.Arrays.fill(g.fluidOut, null);
                g.circuit = 0;
                int at = 0;
                for (ItemStack i : r.mInputs) if (i != null) {
                    if (i.stackSize == 0) g.circuit = i.getItemDamage();
                    else g.slots[at++] = i.copy();
                }
                g.slots[4] = ((ItemStack) r.mSpecialItems).copy();
                g.slots[4].stackSize = 1;
                g.slots[5] = VatWork.stock(5);
                g.slots[5].stackSize = 43;
                g.slots[6] = new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(), 32, 0);
                g.slots[7] = VatWork.stock(7);
                g.slots[8] = VatWork.stock(8);
                for (int i = 0; i < 9; i++) if (g.slots[i] != null && !g.valid(i, g.slots[i])) s += "refuses " + g.slots[i] + " in " + i + "; ";
                g.fluidIn[0] = r.mFluidInputs[0].copy();
                g.fluidIn[0].amount *= want;
                g.changed = true;
                nanos = steps = 0;
                long got = drain(level, 20_000);
                gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(512).setAmperage(1).calculate();
                double rival = (double) oc.getConsumption() * oc.getDuration();
                SelfTest.log(String.format("RIVAL Lumen Cistern x%d, %s: %d mB in %d ticks for %.0f EU and %.0f magic (GregTech's from an empty outlet %d mB in %d for %.0f), %.2f us a tick", level + 1, r.mFluidOutputs[0].getFluid().getName(), got, ticks, eu, magic, r.mFluidOutputs[0].amount, oc.getDuration(), rival, nanos / 1000.0 / Math.max(1, steps)));
                if (got < (long) want * r.mFluidOutputs[0].amount || ticks > oc.getDuration() / 2.0 + 2 || eu > rival) s += r.mFluidOutputs[0].getFluid().getName() + " x" + (level + 1) + ": " + got + " of " + want * r.mFluidOutputs[0].amount + " in " + ticks + " for " + eu + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.CULTURE_VAT).note(g) + "; ";
            }
            n++;
        }
        check(n > 0 && s.isEmpty(), "Lumen Cistern: a thousand portions at a time from an empty outlet, twice as fast, for less EU (" + n + " recipes; " + s + ")");
    }

    /** Ticks at full feed: what comes out is counted and taken away. */
    private long flow(int level, int n, Runnable feed) {
        eu = magic = ticks = 0;
        nanos = steps = 0;
        long got = 0;
        for (int k = 0; k < n; k++) {
            feed.run();
            pulse(level);
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                got += m.slots[i].stackSize;
                m.slots[i] = null;
                m.changed = true;
            }
            for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) {
                got += m.fluidOut[i].amount;
                m.fluidOut[i] = null;
                m.changed = true;
            }
        }
        return got;
    }

    private void full(int slot, ItemStack s) {
        ItemStack at = m.slots[slot];
        if (at != null && at.stackSize == 64) return;
        m.slots[slot] = s.copy();
        m.slots[slot].stackSize = 64;
        m.changed = true;
    }

    private static ItemStack glass(int n) {
        return new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(), n, 5);
    }

    private static ItemStack many(ItemStack s, int n) {
        s.stackSize = n;
        return s;
    }

    /** At full feed without and with magic, beside what GregTech's makes a tick and what that costs it. */
    /** What GregTech itself makes of a recipe's own parts: the recipe, another one or nothing. */
    private static String found(gregtech.api.recipe.RecipeMap<?> map, GTRecipe r, TileGrandMachine g) {
        java.util.List<ItemStack> in = new java.util.ArrayList<>();
        for (ItemStack i : r.mInputs) if (i != null) {
            ItemStack c = i.copy();
            c.stackSize = Math.max(1, c.stackSize);
            in.add(c);
        }
        GTRecipe f = SteamRecipes.find(map, in.toArray(new ItemStack[0]), r.mFluidInputs, g.volts(), null);
        if (f == null) return "nothing";
        return f == r ? "it, fits " + g.fits(r.mOutputs, r.mFluidOutputs, 1) + ", tank " + g.fluidCap() + ", fluid " + (r.mFluidOutputs.length == 0 ? 0 : r.mFluidOutputs[0].amount) + ", " + Arrays.toString(r.mInputs[0].hasTagCompound() ? new Object[] { r.mInputs[0].stackTagCompound } : new Object[0]) : "another: " + Arrays.toString(f.mInputs) + " for " + Arrays.toString(f.mOutputs) + " " + f.mEUt;
    }

    private void paced(String name, int n, double items, double each, Runnable feed) {
        String s = "";
        for (int level = 0; level < 4; level += 3) {
            flow(level, 100, feed);
            double got = (double) flow(level, n, feed) / n, cost = eu / n / got;
            SelfTest.log(String.format("RIVAL %s x%d: %.2f a tick (GregTech's %.2f), %.2f EU each (%.2f), %.1f magic a tick, %.2f us a tick", name, level + 1, got, items, cost, each, magic / n, nanos / 1000.0 / steps));
            if (level > 0 && magic == 0 && got >= 1.95 * items && cost <= each * .7) continue; // a batch a tick already: magic has nothing to add
            if (got < (level == 0 ? 1.95 : 3.9) * items || cost > each * (level == 0 ? 1 : .5) || (magic > 0) != (level > 0)) s += "x" + (level + 1) + " " + got + " at " + cost + ", " + magic + " magic, status " + m.status + "/" + m.why + "; ";
        }
        check(s.isEmpty(), name + ": twice GregTech's speed for less EU, far more on magic for no more EU (" + s + ")");
    }

    private void quench() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.QUENCH);
        air(g, 2, 0, 5);
        fresh(5);
        g.slots[6] = many(QuenchWork.casing(), 54);
        g.slots[7] = many(QuenchWork.frames(), 36);
        g.slots[8] = glass(12);
        for (int i = 6; i < 9; i++) check(g.valid(i, g.slots[i]), "Quench Foundry takes its stock " + (i + 1));
        for (int c = 1; c < 4; c += 2) {
            g.circuit = c;
            GTRecipe r = SteamRecipes.find(RecipeMaps.multiblockRockBreakerRecipes, c == 1 ? new ItemStack[] { SteamRecipes.circuit(1) } : new ItemStack[] { new ItemStack(Items.redstone, 64), SteamRecipes.circuit(3) }, new net.minecraftforge.fluids.FluidStack[0], g.volts(), null);
            check(r != null, "Quench Foundry finds program " + c);
            if (r == null) continue;
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).setParallel(8 * g.tier()).setDurationModifier(1 / 3.0).setEUtDiscount(.75).calculate();
            double items = (double) 8 * g.tier() * r.mOutputs[0].stackSize / Math.max(1, oc.getDuration());
            final int program = c;
            paced("Quench Foundry, program " + c, 200, items, oc.getConsumption() / items, () -> { if (program == 3) for (int i = 0; i < 6; i++) full(i, new ItemStack(Items.redstone)); });
        }
    }

    private void parcel() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.WAREHOUSE);
        air(g, 1, 0, 3);
        fresh(5);
        g.slots[4] = many(PackWork.stock(4), 15);
        g.slots[5] = glass(3);
        g.slots[6] = many(PackWork.stock(6), 2);
        g.slots[7] = many(PackWork.stock(7), 3);
        g.slots[8] = PackWork.stock(8);
        for (int i = 4; i < 9; i++) check(g.valid(i, g.slots[i]), "Arcane Parcel Loom takes its stock " + (i + 1));
        // The slowest recipe with one feed, so that one tick isn't the limit.
        GTRecipe r = null;
        for (GTRecipe o : RecipeMaps.packagerRecipes.getAllRecipes()) {
            int feeds = 0;
            for (ItemStack i : o.mInputs) if (i != null && i.stackSize > 0) feeds++;
            if (o.mEnabled && !o.mFakeRecipe && !o.mHidden && feeds == 1 && o.mInputs.length <= 2 && o.mInputs[0] != null && o.mInputs[0].stackSize > 0 && o.mInputs[0].stackSize <= 4 && o.mInputs[0].getMaxStackSize() == 64 && o.mOutputs.length == 1 && o.mFluidInputs.length == 0 && o.mSpecialItems == null && (r == null || o.mDuration > r.mDuration)) r = o;
        }
        check(r != null, "Arcane Parcel Loom: a packing recipe to try");
        if (r == null) return;
        ItemStack mark = r.mInputs.length == 2 ? r.mInputs[1] : null;
        boolean drawn = mark != null && !mark.isItemEqual(SteamRecipes.circuit(mark.getItemDamage() % 25)); // a schematic lies in the last place
        g.circuit = mark != null && !drawn ? mark.getItemDamage() : 0;
        if (drawn) g.slots[3] = many(mark.copy(), 1);
        ItemStack in = r.mInputs[0];
        int feed = drawn ? 3 : 4, lanes = Math.min(80, feed * 64 / in.stackSize);
        gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).setParallel(lanes).setEUtDiscount(.75).calculate();
        double items = (double) lanes * r.mOutputs[0].stackSize / Math.max(1, oc.getDuration());
        SelfTest.log("Parcel Loom packs " + in + " into " + r.mOutputs[0] + ", " + r.mDuration + " t at " + r.mEUt);
        double[] at = new double[2];
        for (int level = 0; level < 4; level += 3) {
            flow(level, 60, () -> { for (int i = 0; i < feed; i++) full(i, in); });
            at[level / 3] = flow(level, 200, () -> { for (int i = 0; i < feed; i++) full(i, in); }) / 200.0;
            SelfTest.log(String.format("RIVAL Arcane Parcel Loom x%d: %.2f a tick (GregTech's %.2f), %.2f EU each (%.2f), %.1f magic a tick, %.2f us a tick", level + 1, at[level / 3], items, eu / 200 / at[level / 3], oc.getConsumption() / items, magic / 200, nanos / 1000.0 / steps));
        }
        // A batch in one tick is as fast as it goes: then both are.
        check(at[0] >= (oc.getDuration() > 2 ? 1.6 : .95) * items && at[1] >= at[0] && eu / 200 / at[1] <= oc.getConsumption() / items, "Arcane Parcel Loom: faster than GregTech's for less EU (" + at[0] + " and " + at[1] + " against " + items + ", status " + g.status + "/" + g.why + ")");
    }

    private void spire() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ZYNGEN);
        for (int h = 1; h < 4; h++) air(g, 1, 0, h);
        air(g, 1, 0, 5);
        fresh(5);
        g.slots[8] = many(gregtech.api.enums.ItemList.Casing_Coil_Kanthal.get(1L), 16);
        check(g.valid(8, g.slots[8]), "Aether Alloy Spire takes its coils");
        beside("Aether Alloy Spire", RecipeMaps.alloySmelterRecipes, 10, 4, Integer.MAX_VALUE, (r, n) -> {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).setParallel(n).setDurationModifier(1 / 1.1)
                .setHeatOC(true).setRecipeHeat(0).setMachineHeat(2 * 1800).calculate();
            return new double[] { Math.max(1, oc.getDuration()), (double) oc.getConsumption() * Math.max(1, oc.getDuration()) };
        });
    }

    private void vein() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.VOID_MINER);
        fresh(6);
        int[] stock = { 15, 42, 6, 6, 1 };
        for (int i = 0; i < 5; i++) {
            g.slots[4 + i] = many(VoidWork.stock(4 + i), stock[i]);
            check(g.valid(4 + i, g.slots[4 + i]), "Astral Vein Loom takes its stock " + (i + 5));
        }
        for (int mode = 1; mode < 4; mode += 2) {
            g.mode = mode;
            paced("Astral Vein Loom, " + (mode == 1 ? "one draw" : "sixteen"), 320, .1, 10 * 32768 * 15 / 16.0, () -> {});
        }
    }

    private void well() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.DEEP_RIG);
        fresh(9);
        ItemStack[] stock = { many(DeepRigWork.casing(), 64), glass(20), many(DeepRigWork.iridium(), 12), many(DeepRigWork.computer(), 12), many(DeepRigWork.pipe(), 9) };
        for (int i = 0; i < 5; i++) {
            check(g.valid(i, stock[i]), "Aether Eternal Well takes its stock " + (i + 1));
            g.slots[i] = stock[i];
        }
        g.mode = 3;
        long[] got = new long[2];
        for (int level = 0; level < 4; level += 3) {
            got[level / 3] = flow(level, 200, () -> {});
            SelfTest.log(String.format("RIVAL Aether Eternal Well x%d, 1x1: %.0f mB a tick, %.0f EU a tick (GregTech's %d), %.1f magic a tick, %.2f us a tick, status %d %s", level + 1, got[level / 3] / 200.0, eu / 200, 7L << 18, magic / 200, nanos / 1000.0 / steps, g.status, GrandWork.of(GrandKind.DEEP_RIG).note(g)));
        }
        // A flat test world may have no oil here: then it says so and takes nothing.
        boolean dry = g.status == TileSoloMachine.DRY;
        check(dry ? got[0] == 0 && eu == 0 : got[0] > 0 && Math.abs(got[1] / (double) got[0] - 4) < .01, "Aether Eternal Well: four times the fluid on magic for the same EU, nothing from a dry field (" + Arrays.toString(got) + ", " + GrandWork.of(GrandKind.DEEP_RIG).note(g) + ")");
        g.mode = 0;
        flow(0, 400, () -> {});
        SelfTest.log(String.format("TPS Aether Eternal Well, 8x8 field: %.2f us a tick", nanos / 1000.0 / steps));
    }

    private void retort() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.VACUUM);
        for (int h = 1; h < 4; h++) air(g, 1, 0, h);
        air(g, 1, 0, 5);
        fresh(7);
        g.slots[ComponentSlots.FIRST] = many(VacuumWork.stock(0), 10);
        g.slots[ComponentSlots.FIRST + 1] = many(VacuumWork.stock(1), 24);
        g.slots[ComponentSlots.FIRST + 2] = gregtech.api.enums.ItemList.Hatch_Energy_ZPM.get(1L);
        for (int i = 0; i < 3; i++) check(g.valid(ComponentSlots.FIRST + i, g.slots[ComponentSlots.FIRST + i]), "Aether Retort takes its fitting " + (i + 1));
        for (int mode = 0; mode < 2; mode++) {
            g.mode = mode;
            beside("Aether Retort, " + (mode == 0 ? "vacuum furnace" : "dehydrator"), mode == 0 ? RecipeMaps.vacuumFurnaceRecipes : RecipeMaps.chemicalDehydratorNonCellRecipes, 8, 9, VacuumWork.heat(g.slots[ComponentSlots.FIRST + 1]), (r, n) -> {
                double time = 0, cost = 0;
                for (int left = n; left > 0; left -= 4) {
                    int p = Math.min(4, left);
                    gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(4).setParallel(p).setDurationModifier(1 / 2.2).setEUtDiscount(.5).calculate();
                    time += Math.max(1, oc.getDuration());
                    cost += (double) oc.getConsumption() * Math.max(1, oc.getDuration());
                }
                return new double[] { time, cost };
            });
        }
    }

    /** What works in pulses pays for a whole pulse of magic or for none. */
    /** GregTech's time and EU for this many, as many at once as its power and lanes allow. */
    private static double[] theirs(GTRecipe r, int n, long volts, int amps, int lanes, double time, double power, boolean perfect) {
        double t = 0, cost = 0;
        int most = (int) Math.max(1, Math.min(lanes, volts * amps / Math.max(1, r.mEUt * power)));
        for (int left = n; left > 0; left -= most) {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(volts).setAmperage(amps).setParallel(Math.min(most, left)).setDurationModifier(time).setEUtDiscount(power);
            if (perfect) oc.enablePerfectOC();
            oc.calculate();
            t += Math.max(1, oc.getDuration());
            cost += (double) oc.getConsumption() * Math.max(1, oc.getDuration());
        }
        return new double[] { t, cost };
    }

    private void matter() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.MASS_ARRAY);
        fresh(5);
        g.slots[6] = many(MatterArrayWork.casing(), 41);
        g.slots[7] = many(MatterArrayWork.containment(), 24);
        g.slots[8] = many(MatterArrayWork.coil(), 9);
        for (int c : new int[] { 1, 2, 9 }) {
            g.mode = 0;
            g.circuit = c;
            g.job = null;
            g.live = null;
            Arrays.fill(g.fluidIn, null);
            Arrays.fill(g.fluidOut, null);
            GTRecipe r = SteamRecipes.find(RecipeMaps.multiblockMassFabricatorRecipes, c == 9 ? new ItemStack[] { gregtech.api.enums.ItemList.IC2_Scrap.get(64), SteamRecipes.circuit(9) } : new ItemStack[] { SteamRecipes.circuit(c) },
                c == 2 ? new net.minecraftforge.fluids.FluidStack[] { gregtech.api.enums.Materials.UUAmplifier.getFluid(1000) } : new net.minecraftforge.fluids.FluidStack[0], g.volts(), null);
            check(r != null, "Aether Matter Array finds program " + c);
            if (r == null) continue;
            int p = (int) Math.min(40, g.volts() * g.amps() / (r.mEUt * .8));
            double[] gt = theirs(r, p, g.volts(), g.amps(), p, 1, .8, true);
            double made = p * r.mFluidOutputs[0].amount / gt[0];
            paced("Aether Matter Array, program " + c, 6400, made, gt[1] / p / r.mFluidOutputs[0].amount, () -> {
                if (c == 9) for (int i = 0; i < 6; i++) full(i, gregtech.api.enums.ItemList.IC2_Scrap.get(1));
                if (c == 2) g.fluidIn[0] = gregtech.api.enums.Materials.UUAmplifier.getFluid(50_000);
            });
        }
        g.mode = 1;
        g.circuit = 0;
        for (int i = 0; i < 6; i++) g.slots[i] = null;
        g.job = null;
        g.live = null;
        ItemStack junk = null; // the pack's recycler refuses some
        for (Object o : new Object[] { Blocks.cobblestone, Blocks.dirt, Blocks.planks, Items.string, Items.feather, Items.rotten_flesh, Items.leather, Items.bone, Items.flint }) {
            ItemStack q = o instanceof Block ? new ItemStack((Block) o) : new ItemStack((Item) o);
            if (junk == null && g.valid(0, q)) junk = q;
        }
        check(junk != null, "Aether Matter Array takes something to recycle");
        if (junk == null) return;
        ItemStack scrap = junk;
        double chance = .625, items = 64 * chance / 10; // one overclock fits its 2 A
        paced("Aether Matter Array, recycling", 1000, items, 32 * .8 * 40 / chance, () -> { for (int i = 0; i < 6; i++) full(i, scrap); });
    }

    private void orrery() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ORRERY);
        fresh(8);
        g.slots[8] = many(OrreryWork.material(8), 60);
        g.slots[ComponentSlots.index(17)] = many(OrreryWork.material(8), 60);
        String s = "";
        int n = 0;
        for (gregtech.api.enums.Materials e : new gregtech.api.enums.Materials[] { gregtech.api.enums.Materials.Iron, gregtech.api.enums.Materials.Copper, gregtech.api.enums.Materials.Gold, gregtech.api.enums.Materials.Naquadah }) {
            ItemStack orb = gregtech.api.enums.ItemList.Tool_DataOrb.get(1);
            gregtech.common.items.behaviors.BehaviourDataOrb.setDataTitle(orb, "Elemental-Scan");
            gregtech.common.items.behaviors.BehaviourDataOrb.setDataName(orb, e.mElement.name());
            g.circuit = 9 + n % 8;
            g.slots[OrreryWork.address(g.circuit)] = orb;
            GTRecipe r = RecipeMaps.replicatorRecipes.findRecipeQuery().fluids(gregtech.api.enums.Materials.UUMatter.getFluid(1_000_000)).specialSlot(orb.copy()).voltage(g.volts()).find();
            if (r == null) {
                s += "no recipe for " + e + "; ";
                continue;
            }
            n++;
            double[] gt = theirs(r, 256, g.volts(), g.amps(), 64, .5, 1, true);
            double[] cost = new double[2], took = new double[2];
            for (int level = 0; level < 4; level += 3) {
                g.job = null;
                g.changed = true;
                g.fluidIn[0] = gregtech.api.enums.Materials.UUMatter.getFluid(256L * r.mFluidInputs[0].amount);
                nanos = steps = 0;
                long got = drain(level, 200_000);
                cost[level / 3] = eu;
                took[level / 3] = ticks;
                long want = r.mOutputs.length > 0 ? 256L * r.mOutputs[0].stackSize : 256L * r.mFluidOutputs[0].amount;
                SelfTest.log(String.format("RIVAL Aether Orrery x%d, 256 x %s: %d ticks for %.0f EU and %.0f magic (GregTech's %.0f for %.0f), %.2f us a tick", level + 1, e.mName, ticks, eu, magic, gt[0], gt[1], nanos / 1000.0 / Math.max(1, steps)));
                if (got < want || g.fluidIn[0] != null) s += e.mName + " x" + (level + 1) + ": " + got + " of " + want + " in " + ticks + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.ORRERY).note(g) + "; ";
            }
            if (took[0] > gt[0] / 1.95 + 4 || cost[0] > gt[1] || took[1] > took[0] / 3.8 + 8 || cost[1] > cost[0] * .3) s += e.mName + " " + Arrays.toString(took) + " " + Arrays.toString(cost) + " against " + Arrays.toString(gt) + "; ";
        }
        check(n > 2 && s.isEmpty(), "Aether Orrery: sixteen scans at hand, twice GregTech's speed for less EU (" + s + ")");
    }

    private void nano() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.NANO_FORGE);
        fresh(10);
        int f = ComponentSlots.FIRST;
        g.slots[f] = packed(NanoWork.stock(0), 521, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 1] = packed(NanoWork.stock(1), 170, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 3] = NanoWork.stock(3);
        g.slots[f + 4] = NanoWork.stock(6);
        g.slots[f + 5] = NanoWork.stock(6);
        for (int i = 0; i < 6; i++) check(g.slots[f + i] == null || g.valid(f + i, g.slots[f + i]), "Astral Nanoforge takes its fitting " + (i + 1));
        String s = "";
        int n = 0;
        for (GTRecipe r : RecipeMaps.nanoForgeRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialValue > 1 || r.mEUt > 4 * g.volts() || r.mInputs.length > 9) continue;
            n++;
            double[] gt = theirs(r, 1, 4 * g.volts(), 1, 1, 1, 1, false);
            long made = 0;
            for (int level = 0; level < 4; level += 3) {
                for (int i = 0; i < 9; i++) g.slots[i] = null;
                Arrays.fill(g.fluidIn, null);
                int at = 0;
                for (ItemStack i : r.mInputs) if (i != null) {
                    g.slots[at] = i.copy();
                    if (i.stackSize == 0) g.slots[at].stackSize = 1;
                    if (!g.valid(at, g.slots[at])) s += "refuses " + i + "; ";
                    at++;
                }
                for (int i = 0; i < r.mFluidInputs.length; i++) g.fluidIn[i] = r.mFluidInputs[i].copy();
                g.job = null;
                g.changed = true;
                nanos = steps = 0;
                made = drain(level, 60_000);
                SelfTest.log(String.format("RIVAL Astral Nanoforge x%d, %s: %d in %d ticks for %.0f EU and %.0f magic (GregTech's %.0f for %.0f), %.2f us a tick", level + 1, r.mOutputs[0], made, ticks, eu, magic, gt[0], gt[1], nanos / 1000.0 / Math.max(1, steps)));
                if (made < r.mOutputs[0].stackSize || ticks > gt[0] / (level == 0 ? 1.95 : 7.8) + 2 || eu > gt[1] * (level == 0 ? 1 : .3)) s += r.mOutputs[0] + " x" + (level + 1) + " " + made + " in " + ticks + " for " + eu + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.NANO_FORGE).note(g) + "; ";
            }
        }
        check(n > 0 && s.isEmpty(), "Astral Nanoforge: twice GregTech's speed for less EU, four times that on magic (" + n + " recipes; " + s + ")");
    }

    private void cathedral() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.MEGA_CRACKER);
        fresh(6);
        int f = ComponentSlots.FIRST;
        int[] first = { 64, 64, 23, 64, 20, 64, 64, 34 }, second = { 64, 16, 14, 9 };
        for (int i = 0; i < 8; i++) g.slots[i] = i > 4 ? glass(first[i]) : many(MegaCrackerWork.stock(i < 3 ? 0 : 1), first[i]);
        for (int i = 5; i < 8; i++) g.slots[i].setItemDamage(5);
        for (int i = 0; i < 4; i++) g.slots[f + i] = many(MegaCrackerWork.stock(i < 2 ? 2 : i + 1), second[i]);
        for (int i = 0; i < f + 4; i++) if (g.slots[i] != null && (i < 8 || i >= f)) check(g.valid(i, g.slots[i]), "Aether Cracking Cathedral takes its stock in " + i);
        beside("Aether Cracking Cathedral", RecipeMaps.crackingRecipes, 256, 0, Integer.MAX_VALUE, (r, n) -> theirs(r, n, g.volts(), g.amps(), 256, 1, .9, false));
    }

    private void skyfire() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.MEGA_ALLOY);
        fresh(8);
        int f = ComponentSlots.FIRST;
        g.slots[f] = packed(MegaAlloyWork.stock(0), 218, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 1] = many(MegaAlloyWork.stock(1), 56);
        g.slots[f + 2] = packed(glass(1), 339, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 3] = packed(MegaAlloyWork.stock(1), 360, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 4] = MegaAlloyWork.stock(2);
        g.slots[f + 5] = MegaAlloyWork.stock(2);
        for (int i = 0; i < 6; i++) check(g.valid(f + i, g.slots[f + i]), "Skyfire Foundry takes its fitting " + (i + 1));
        for (int mode = 0; mode < 3; mode += 2) {
            g.mode = mode;
            beside("Skyfire Foundry, " + (mode == 0 ? "pooled" : "batches"), RecipeMaps.alloyBlastSmelterRecipes, 64, 9, Integer.MAX_VALUE, (r, n) -> theirs(r, n, g.volts(), g.amps(), 256, 1, 1, false));
        }
    }

    private void procession() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.PROCESSION);
        fresh(6);
        gregtech.api.util.GTRecipe.RecipeAssemblyLine r = null;
        for (gregtech.api.util.GTRecipe.RecipeAssemblyLine a : gregtech.api.util.GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes) if (a.mOutput.isItemEqual(ProcessionWork.donor())) r = a;
        check(r != null, "Astral Procession: the Advanced Assembly Line has its recipe");
        if (r == null) return;
        ItemStack stick = gregtech.api.enums.ItemList.Tool_DataStick.get(1);
        gregtech.api.util.AssemblyLineUtils.setAssemblyLineRecipeOnDataStick(stick, r);
        String s = "";
        double[] lone = null;
        for (int orders = 1; orders < 5; orders += 3) for (int level = 0; level < 4; level += 3) {
            fresh(6);
            g.slots[8] = stick.copy();
            g.slots[21] = many(ProcessionWork.stock(9), 8);
            for (int i = 0; i < r.mInputs.length; i++) {
                g.slots[AssemblyWork.slotOf(i)] = r.mInputs[i].copy();
                g.slots[AssemblyWork.slotOf(i)].stackSize *= orders;
            }
            for (int i = 0; i < r.mFluidInputs.length; i++) {
                g.fluidIn[i] = r.mFluidInputs[i].copy();
                g.fluidIn[i].amount *= orders;
            }
            g.changed = true;
            nanos = steps = 0;
            long got = drain(level, 40_000);
            // GregTech's own: a step for each part, the next one starting as soon as the first step is free.
            int stations = r.mInputs.length;
            double theirs = r.mDuration * (stations + orders - 1.0) / stations, price = (double) r.mEUt * r.mDuration * orders;
            SelfTest.log(String.format("RIVAL Astral Procession x%d, %d orders: %d in %d ticks for %.0f EU and %.0f magic (GregTech's %.0f for %.0f), %.2f us a tick", level + 1, orders, got, ticks, eu, magic, theirs, price, nanos / 1000.0 / Math.max(1, steps)));
            if (got != orders || ticks > theirs / (level == 0 ? 2 : 8) + 5 || eu > price * (level == 0 ? 1 : .3)) s += orders + " x" + (level + 1) + ": " + got + " in " + ticks + " for " + eu + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.PROCESSION).note(g) + "; ";
        }
        check(s.isEmpty(), "Astral Procession: one and four orders, twice GregTech's speed for less EU, four times that on magic (" + s + ")");
    }

    private void prism() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.PRISM);
        fresh(8);
        int f = ComponentSlots.FIRST;
        int[] need = { 236, 142, 177, 224, 147 };
        for (int i = 0; i < 5; i++) {
            g.slots[f + i] = packed(PrismWork.stock(i, 1), need[i], com.valier.tweaks.storage.BarrelTier.HV);
            check(g.valid(f + i, g.slots[f + i]), "Astral Prism takes its barrel " + (i + 1));
        }
        String s = "";
        int n = 0;
        for (GTRecipe r : RecipeMaps.quantumForceTransformerRecipes.getAllRecipes()) {
            if (n >= 8 || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialValue != 1 || r.mEUt > g.volts()) continue;
            int lanes = (int) Math.min(8, 2 * g.volts() / r.mEUt);
            for (ItemStack i : r.mInputs) lanes = Math.min(lanes, 64 / i.stackSize);
            for (net.minecraftforge.fluids.FluidStack i : r.mFluidInputs) lanes = Math.min(lanes, 1_000_000 / i.amount);
            if (lanes < 1) continue;
            n++;
            double[] gt = theirs(r, lanes, g.volts(), 2, lanes, 1, 1, false);
            double whole = 0;
            for (ItemStack o : r.mOutputs) whole += o.stackSize;
            for (net.minecraftforge.fluids.FluidStack o : r.mFluidOutputs) whole += o.amount;
            double[] share = new double[2];
            for (int level = 0; level < 4; level += 3) {
                long made = 0;
                int time = 0;
                double cost = 0, fee = 0;
                for (int again = 0; again < 20; again++) {
                    for (int i = 0; i < 9; i++) g.slots[i] = i < r.mInputs.length ? many(r.mInputs[i].copy(), r.mInputs[i].stackSize * lanes) : null;
                    g.slots[f + 5] = many(r.getMetadata(gregtech.api.util.GTRecipeConstants.QFT_CATALYST).copy(), lanes);
                    Arrays.fill(g.fluidIn, null);
                    for (int i = 0; i < r.mFluidInputs.length; i++) {
                        g.fluidIn[i] = r.mFluidInputs[i].copy();
                        g.fluidIn[i].amount *= lanes;
                    }
                    g.job = null;
                    g.changed = true;
                    made += drain(level, 5_000);
                    time += ticks;
                    cost += eu;
                    fee += magic;
                }
                share[level / 3] = made / (20 * lanes * whole);
                if (time / 20.0 > gt[0] / (level == 0 ? 1.95 : 7.5) + 2 || time == 0 || cost / 20 > gt[1] * (level == 0 ? 1 : .3) || (fee > 0) != (level > 0)) s += r.mOutputs.length + "+" + r.mFluidOutputs.length + " x" + (level + 1) + ": " + time / 20 + " ticks, " + cost / 20 + " EU against " + Arrays.toString(gt) + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.PRISM).note(g) + "; ";
                SelfTest.log(String.format("RIVAL Astral Prism x%d, %d lanes of %s: %.1f ticks for %.0f EU and %.0f magic (GregTech's %.0f for %.0f), %.0f%% of all its products", level + 1, lanes, Arrays.toString(r.mOutputs), time / 20.0, cost / 20, fee / 20, gt[0], gt[1], 100 * share[level / 3]));
            }
            if (r.mOutputs.length + r.mFluidOutputs.length > 1 && share[1] < Math.min(.95, share[0] * 1.5)) s += "no more on magic: " + Arrays.toString(share) + "; ";
        }
        check(n > 0 && s.isEmpty(), "Astral Prism: twice GregTech's speed for less EU, likelier products on magic (" + n + " recipes; " + s + ")");
    }

    private void aurora() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.SOLAR_FACTORY);
        fresh(7);
        int f = ComponentSlots.FIRST;
        g.slots[f] = packed(SolarFactoryWork.stock(7), 132, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 1] = packed(SolarFactoryWork.stock(9), 24, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 2] = packed(glass(1), 67, com.valier.tweaks.storage.BarrelTier.HV);
        g.slots[f + 3] = new ItemStack(goodgenerator.loader.Loaders.preciseUnitCasing, 26, 0);
        g.slots[f + 4] = many(SolarFactoryWork.stock(10), 6);
        g.slots[f + 5] = gregtech.api.enums.ItemList.Hatch_Energy_ZPM.get(1L);
        g.slots[f + 6] = gregtech.api.enums.ItemList.Hatch_Energy_ZPM.get(1L);
        for (int i = 0; i < 7; i++) check(g.valid(f + i, g.slots[f + i]), "Aurora Atelier takes its fitting " + (i + 1));
        String s = "";
        int n = 0, seen = 0;
        double slow = 99, dear = 0;
        for (GTRecipe r : RecipeMaps.solarFactoryRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mEUt > g.volts()) continue;
            gregtech.api.util.recipe.SolarFactoryRecipeData d = r.getMetadata(gregtech.api.recipe.metadata.SolarFactoryRecipeDataKey.INSTANCE);
            int wafers = d == null || d.minimumWaferTier == 0 ? 0 : d.minimumWaferCount, want = 8;
            for (ItemStack i : r.mInputs) if (i != null && i.stackSize > 0) want = Math.min(want, i.getMaxStackSize() / i.stackSize);
            if (wafers > 0) want = Math.min(want, 64 / wafers);
            if (want < 1 || r.mInputs.length + (wafers > 0 ? 1 : 0) > 9) continue;
            seen++;
            double[] gt = theirs(r, want, g.volts(), 4, 8, 1, 1, false);
            long[] made = new long[2];
            for (int level = 0; level < 4; level += 3) {
                for (int i = 0; i < 9; i++) g.slots[i] = null;
                Arrays.fill(g.fluidIn, null);
                g.circuit = 0;
                int at = 0;
                for (ItemStack i : r.mInputs) if (i.stackSize == 0) g.circuit = i.getItemDamage(); else g.slots[at++] = many(i.copy(), i.stackSize * want);
                if (wafers > 0) for (org.apache.commons.lang3.tuple.Pair<ItemStack, Integer> w : gregtech.common.tileentities.machines.multi.MTESolarFactory.validWafers) if (w.getRight() == d.minimumWaferTier) g.slots[at] = many(w.getLeft().copy(), wafers * want);
                for (int i = 0; i < r.mFluidInputs.length; i++) {
                    g.fluidIn[i] = r.mFluidInputs[i].copy();
                    g.fluidIn[i].amount *= want;
                }
                g.job = null;
                g.changed = true;
                made[level / 3] = drain(level, 60_000);
                if (level == 0) {
                    slow = Math.min(slow, gt[0] <= 2 ? 99 : gt[0] / ticks);
                    dear = Math.max(dear, eu / gt[1]);
                }
            }
            if (made[0] < (long) want * r.mOutputs[0].stackSize || made[1] != made[0]) {
                if (s.length() < 500) s += made[0] + " and " + made[1] + " of " + want + " x " + r.mOutputs[0] + " (" + wafers + " wafers), status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.SOLAR_FACTORY).note(g) + "; ";
            } else n++;
        }
        SelfTest.log(String.format("RIVAL Aurora Atelier: %d of %d recipes, at least %.2f times as fast as GregTech's, at most %.0f%% of its EU", n, seen, slow, 100 * dear));
        check(n > 4 && s.isEmpty() && slow >= 1.95 && dear < 1, "Aurora Atelier: twice GregTech's speed for less EU, wafers and all (" + n + " of " + seen + ", " + slow + ", " + dear + "; " + s + ")");
    }

    private void wyrm() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.WYRM);
        fresh(9);
        int f = ComponentSlots.FIRST;
        g.slots[f] = many(WyrmWork.core(3), 32);
        g.slots[f + 1] = many(WyrmWork.jacket(2), 32);
        g.slots[f + 2] = many(WyrmWork.coils(), 8);
        g.slots[f + 3] = gregtech.api.enums.ItemList.Hatch_Energy_UHV.get(1L);
        for (int i = 0; i < 4; i++) check(g.valid(f + i, g.slots[f + i]), "Aether Wyrm Spire takes its fitting " + (i + 1));
        String s = "";
        int n = 0;
        for (GTRecipe r : kubatech.loaders.DEFCRecipes.fusionCraftingRecipes.getAllRecipes()) {
            int tier = r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.DEFC_CASING_TIER, 1);
            if (!r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt > g.volts() || tier > 3) continue;
            boolean fits = r.mInputs.length <= 9;
            for (ItemStack i : r.mInputs) fits &= i != null && i.stackSize <= i.getMaxStackSize();
            if (!fits) continue;
            double[] gt = new double[2];
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(g.volts()).setAmperage(1).setRecipeHeat(0).setMachineHeat(tier < 3 ? 1800 * (3 - tier) : 1).setHeatOC(true).calculate();
            gt[0] = Math.max(1, oc.getDuration());
            gt[1] = (double) oc.getConsumption() * gt[0];
            n++;
            for (int level = 0; level < 4; level += 3) {
                for (int i = 0; i < 9; i++) g.slots[i] = null;
                Arrays.fill(g.fluidIn, null);
                g.circuit = 0;
                int at = 0;
                for (ItemStack i : r.mInputs) if (i.stackSize == 0 && i.isItemEqual(SteamRecipes.circuit(i.getItemDamage() % 25))) g.circuit = i.getItemDamage(); else g.slots[at++] = many(i.copy(), Math.max(1, i.stackSize));
                for (int i = 0; i < r.mFluidInputs.length; i++) g.fluidIn[i] = r.mFluidInputs[i].copy();
                g.job = null;
                g.changed = true;
                long made = drain(level, 60_000);
                if (made == 0 || ticks > gt[0] / (level == 0 ? 1.95 : 7.5) + 2 || eu > gt[1] * (level == 0 ? 1 : .3)) if (s.length() < 700) s += Arrays.toString(r.mOutputs) + " x" + (level + 1) + ": " + made + " in " + ticks + " for " + eu + " against " + Arrays.toString(gt) + ", status " + g.status + "/" + g.why + " " + GrandWork.of(GrandKind.WYRM).note(g) + "; ";
                if (n <= 3) SelfTest.log(String.format("RIVAL Aether Wyrm Spire x%d, tier %d, %s%s: %d ticks for %.0f EU and %.0f magic (GregTech's %.0f for %.0f), %.2f us a tick", level + 1, tier, Arrays.toString(r.mOutputs), Arrays.toString(r.mFluidOutputs), ticks, eu, magic, gt[0], gt[1], nanos / 1000.0 / Math.max(1, steps)));
            }
        }
        check(n > 2 && s.isEmpty(), "Aether Wyrm Spire: twice GregTech's speed for less EU, four times that on magic (" + n + " recipes; " + s + ")");
    }

    private static ItemStack sealed(int vis) {
        ItemStack s = new ItemStack(thaumcraft.common.config.ConfigItems.itemJarNode);
        thaumcraft.common.blocks.ItemJarNode jar = (thaumcraft.common.blocks.ItemJarNode) s.getItem();
        jar.setAspects(s, new thaumcraft.api.aspects.AspectList().add(thaumcraft.api.aspects.Aspect.AIR, vis / 2).add(thaumcraft.api.aspects.Aspect.FIRE, vis - vis / 2));
        jar.setNodeAttributes(s, thaumcraft.api.nodes.NodeType.PURE, null, "test");
        return s;
    }

    private static int vis(ItemStack s) {
        return s == null || !(s.getItem() instanceof thaumcraft.common.blocks.ItemJarNode) ? 0 : ((thaumcraft.common.blocks.ItemJarNode) s.getItem()).getAspects(s).visSize();
    }

    /** Beside GregTech's Research Completer on every core: its time, EU and vis. */
    private void scribe() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.SCRIPTORIUM);
        ItemStack blank = null;
        int cost = 0;
        for (thaumcraft.api.research.ResearchCategoryList c : thaumcraft.api.research.ResearchCategories.researchCategories.values()) for (thaumcraft.api.research.ResearchItem r : c.research.values()) {
            if (r.tags == null || r.tags.visSize() < 20 || r.tags.visSize() <= cost || r.tags.visSize() > 60) continue;
            ItemStack n = thaumcraft.common.lib.research.ResearchManager.createNote(new ItemStack(thaumcraft.common.config.ConfigItems.itemResearchNotes), r.key, t.world);
            if (n == null || thaumcraft.common.lib.research.ResearchManager.getData(n) == null) continue;
            blank = n;
            cost = r.tags.visSize();
        }
        check(blank != null, "a real unfinished research note");
        if (blank == null) return;
        String s = "";
        for (int tier = 2; tier <= 8; tier++) {
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(120).setDuration(1200).setEUt(ItemVoltageCore.volts(tier)).calculate();
            double time = Math.max(1, oc.getDuration()), theirs = oc.getConsumption() * time;
            for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                g.slots[0] = blank.copy();
                g.slots[1] = blank.copy();
                g.slots[4] = sealed(cost / 2);
                g.slots[5] = sealed(cost * 2);
                if (tier == 2 && level == 0 && !(g.valid(0, g.slots[0]) && g.valid(4, g.slots[4]) && !g.valid(4, g.slots[0]) && !g.valid(0, g.slots[4]))) s += "slots; ";
                int had = vis(g.slots[4]) + vis(g.slots[5]);
                ItemStack read = blank.copy();
                read.getTagCompound().setBoolean("complete", true);
                read.setItemDamage(64);
                int made = run(read, level, 5000), first = ticks;
                double used = had - vis(g.slots[4]) - vis(g.slots[5]) - g.own.getDouble("VisSaved"), may = 2 * cost * (level == 0 ? .9 : .3);
                if (made != 2 || ticks > 2 * time / (level == 0 ? 2 : 7.5) + 3 || eu > 2 * theirs * (level == 0 ? 1 : .3) || Math.abs(used - may) > .01)
                    s += "core " + tier + " x" + (level + 1) + ": " + made + " in " + first + " for " + eu + " and " + used + " vis against " + time + ", " + theirs + ", " + cost + ", status " + g.status + "/" + g.why + "; ";
                if (tier % 3 == 2) SelfTest.log(String.format("RIVAL Sable Scriptorium x%d, core %d: %d ticks, %.0f EU and %.1f vis a note, %.0f magic (GregTech's %.0f, %.0f and %d), %.2f us a tick", level + 1, tier, ticks / 2, eu / 2, used / 2, magic / 2, time, theirs, cost, nanos / 1000.0 / steps));
            }
        }
        check(s.isEmpty(), "Sable Scriptorium: twice GregTech's speed for less EU and vis on every core, more on magic (" + s + ")");
        fresh(2);
        g.slots[0] = blank.copy();
        g.slots[4] = sealed(cost / 2);
        step(0);
        check(g.job == null && g.slots[0] != null && vis(g.slots[4]) == cost / 2, "a node too weak stays as it is");
        g.slots[4] = sealed((int) Math.ceil(cost * .9));
        g.changed = true;
        for (int i = 0; i < 50; i++) step(0);
        reload();
        ItemStack back = ScriptoriumWork.broken(g);
        check(g.job != null && g.slots[4] == null && TileMachine.same(back, blank), "after a reload it goes on, and broken now it would give its note back");
        items = 0;
        run(null, 0, 1000);
        check(items == 2, "the finished note and an empty jar (" + items + ")");
        fresh(1);
        g.slots[0] = blank.copy();
        g.slots[4] = sealed(200);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "an LV core is too weak for it");
        check(g.wants(blank) == 2 && g.wants(sealed(5)) == 32 && g.wants(ScriptoriumWork.stock(0)) == 0, "tags fill the next free place");
    }

    /** Every circuit GregTech's racks take, beside a real rack of four and a Quantum Computer full of them. */
    private void mnemonic() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.QUANTUM);
        gregtech.common.WirelessComputationPacket net = gregtech.common.WirelessComputationPacket.getPacketByUserId(g.owner);
        boolean was = net.wirelessEnabled;
        ResearchWork.testClock = 1_200_000_000L;
        String s = "";
        int n = 0;
        try {
            for (ItemStack c : tectech.thing.metaTileEntity.hatch.MTEHatchRack.validRackItems) {
                if (c == null || QuantumWork.value(c) == 0) continue;
                tectech.thing.metaTileEntity.hatch.MTEHatchRack rack = (tectech.thing.metaTileEntity.hatch.MTEHatchRack) gregtech.common.blocks.ItemMachines.getMetaTileEntity(tectech.thing.CustomItemList.rack_Hatch.get(1)).newMetaEntity(null);
                for (int i = 0; i < 4; i++) rack.mInventory[i] = many(c.copy(), 1);
                int four = rack.tickComponents(1, 1);
                n++;
                for (int tier = 7; tier <= 9; tier++) for (int level = 0; level < 4; level += 3) {
                    fresh(tier);
                    int holds = QuantumWork.holds(g), put = Math.min(holds, 9 * Math.min(c.getMaxStackSize(), 64));
                    for (int i = 0, left = put; left > 0; i++) {
                        g.slots[i] = many(c.copy(), Math.min(left, Math.min(c.getMaxStackSize(), 64)));
                        left -= g.slots[i].stackSize;
                    }
                    if (!g.valid(0, g.slots[0])) s += "no place for " + c.getDisplayName() + "; ";
                    g.changed = true;
                    eu = magic = ticks = 0;
                    long got = 0;
                    for (int i = 0; i < 20; i++) {
                        step(level);
                        g.updateEntity(); // hurried in the same tick: nothing more
                        ResearchWork.testClock++;
                        got += gregtech.common.WirelessComputationPacket.downloadData(g.owner, Long.MAX_VALUE, ResearchWork.testClock);
                    }
                    double theirs = put / 4.0 * four, bill = (1 + Math.ceil(put / 4.0)) * 131072, each = eu / 20 / (got / 20.0);
                    if (holds != Math.min(48 * (tier - 6), (int) (16 * ItemVoltageCore.volts(tier) / QuantumWork.EACH)) || got / 20.0 < theirs * (level == 0 ? 1.99 : 7.9) || each > bill / theirs * (level == 0 ? .95 : .25))
                        s += put + " " + c.getDisplayName() + ", core " + tier + " x" + (level + 1) + ": " + got / 20 + " for " + eu / 20 + " against " + theirs + " for " + bill + ", status " + g.status + "; ";
                    if (n == 4 && tier < 9) SelfTest.log(String.format("RIVAL Astral Mnemonic Engine x%d, core %d, %d %s: %.0f computation for %.0f EU and %.0f magic a tick (GregTech's %.0f for %.0f), %.2f us a tick", level + 1, tier, put, c.getDisplayName(), got / 20.0, eu / 20, magic / 20, theirs, bill, nanos / 1000.0 / steps));
                }
            }
            check(n > 15 && s.isEmpty(), "Astral Mnemonic Engine: twice the computation of a rack for less EU each, four times that on magic (" + n + " circuits; " + s + ")");
            ItemStack weak = gregtech.api.enums.ItemList.Circuit_Crystalprocessor.get(1L), strong = gregtech.api.enums.ItemList.Circuit_Crystalmainframe.get(1L);
            fresh(8);
            g.slots[0] = many(weak, 64);
            g.slots[1] = many(strong, 40);
            step(0);
            check(GrandWork.of(GrandKind.QUANTUM).note(g).equals(String.format("%,d computation from 96 of 96 circuits", 4 * (40 * 120 + 56 * 60))), "the best circuits work first (" + GrandWork.of(GrandKind.QUANTUM).note(g) + ")");
            check(!g.valid(0, new ItemStack(Items.redstone)) && g.wants(weak) == 0 && !g.valid(TileRecipeMachine.IN, weak), "it takes only circuits, and tags leave yours alone");
            net.wirelessEnabled = false;
            ResearchWork.testClock += 5;
            g.slots[0] = g.slots[1] = null;
            g.changed = true;
            step(0);
            check(!net.wirelessEnabled && g.status == TileRecipeMachine.IDLE && eu >= 0, "empty, it opens no network");
            fresh(6);
            g.slots[0] = many(strong, 4);
            ResearchWork.testClock++;
            step(0);
            check(g.status == TileSoloMachine.BETTER_CORE && !net.wirelessEnabled, "a LuV core is too weak");
        } finally {
            net.wirelessEnabled = was;
            ResearchWork.testClock = 0;
        }
    }

    /** {kind, mode, GregTech's recipes at once for each voltage tier, its speed, its EU a tick}: its machine with its best parts. */
    private static final Object[][] HALLS = { { GrandKind.METALWORKS, 0, 6, 6.0, 1.0 }, { GrandKind.METALWORKS, 1, 8, 4.0, .8 }, { GrandKind.METALWORKS, 2, 4, 5.0, .75 },
        { GrandKind.METALWORKS, 3, 6, 4.5, .6 }, { GrandKind.METALWORKS, 4, 6, 6.0, 1.0 }, { GrandKind.METALWORKS, 5, 24, 2.0, 1.0 }, { GrandKind.METALWORKS, 6, 8, 6.4, 1.0 },
        { GrandKind.SEPARATORIUM, 0, 8, 3.0, .9 }, { GrandKind.SEPARATORIUM, 1, 4, 2.8, .9 }, { GrandKind.SEPARATORIUM, 2, 8, 9.0, 1.0 }, { GrandKind.SEPARATORIUM, 3, 4, 5.0, 1.0 },
        { GrandKind.SEPARATORIUM, 4, 4, 5.0, 1.0 }, { GrandKind.SEPARATORIUM, 6, 12, 2.0, .8 }, { GrandKind.SEPARATORIUM, 7, 8, 3.0, 1.0 }, { GrandKind.MANUFACTORY, 1, 8, 2.0, 1.0 },
        { GrandKind.MANUFACTORY, 2, 32, 1.0, .5 }, { GrandKind.MANUFACTORY, 4, 4, 2.0, 1.0 } };

    /** 2.25.0: the three halls beside GregTech's industrial machines, run whole on real recipes. */
    /** How often a hall can do r from eight full places: 0 if it takes anything out of the ordinary. */
    private static int lot(gregtech.api.util.GTRecipe r) {
        for (ItemStack i : r.mInputs) if (i == null || i.hasTagCompound() || i.getItemDamage() == 32767 || !SoloSelfTest.circuit(i) && i.stackSize > 0 && i.getMaxStackSize() < 64) return 0;
        for (int n = 512; n >= 64; n /= 2) {
            int places = 0, still = 0;
            for (ItemStack i : r.mInputs) if (!SoloSelfTest.circuit(i)) {
                places += (i.stackSize * n + 63) / 64;
                if (i.stackSize == 0) still++;
            }
            if (places > 0 && places <= 8 && still < 2) return n;
        }
        return 0;
    }

    private static ItemStack spawner(String mob) {
        ItemStack s = new ItemStack((Block) Block.blockRegistry.getObject("EnderIO:blockPoweredSpawner"));
        s.setTagCompound(new NBTTagCompound());
        s.getTagCompound().setString("mobType", mob);
        return s;
    }

    /** What rounds of at least that many kills give, by item: the first entry is the kills. */
    private java.util.Map<String, Integer> rounds(int level, int kills) {
        java.util.Map<String, Integer> got = new java.util.TreeMap<>();
        double e = 0, c = 0;
        int k = 0, n = 0;
        while (k < kills && n < 60_000) {
            long had = m.finished;
            eu = magic = ticks = 0;
            do {
                step(level);
            } while (m.finished == had && ticks < 20_000 && m.status != TileRecipeMachine.IDLE);
            e += eu;
            c += magic;
            n += ticks;
            if (m.finished == had) break;
            k += m.finished - had;
            for (int pass = 0; pass < 40; pass++) {
                for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                    got.merge(name(m.slots[i]), m.slots[i].stackSize, Integer::sum);
                    m.slots[i] = null;
                    m.changed = true;
                }
                if (!m.holding) break;
                m.spill();
            }
        }
        eu = e;
        magic = c;
        ticks = n;
        got.put("", k);
        return got;
    }

    private static String name(ItemStack s) {
        return Item.itemRegistry.getNameForObject(s.getItem()) + (s.getItem().isDamageable() ? "" : ":" + s.getItemDamage());
    }

    /** Every mob of GregTech's Extreme Entity Crusher, beside its own rolls; then time, EU, modes and what a round costs the server. */
    private void arena() throws Exception {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ARENA);
        gregtech.api.metatileentity.BaseMetaTileEntity base = new gregtech.api.metatileentity.BaseMetaTileEntity();
        base.setWorldObj(t.world);
        base.setInitialValuesAsNBT(new NBTTagCompound(), (short) ArenaWork.donor().getItemDamage());
        kubatech.tileentity.gregtech.multiblock.MTEExtremeEntityCrusher theirs = (kubatech.tileentity.gregtech.multiblock.MTEExtremeEntityCrusher) base.getMetaTileEntity();
        java.lang.reflect.Method over = theirs.getClass().getDeclaredMethod("calculateMobOverclock", int.class, long.class, long.class);
        over.setAccessible(true);
        java.util.Random rnd = new java.util.Random(120);
        Class<?> person = Class.forName(theirs.getClass().getName() + "$EECFakePlayer"); // as it has one from its first kill on
        java.lang.reflect.Constructor<?> birth = person.getDeclaredConstructor(theirs.getClass());
        java.lang.reflect.Field holds = person.getDeclaredField("currentWeapon");
        birth.setAccessible(true);
        holds.setAccessible(true);
        Object killer = birth.newInstance(theirs);
        // Its class has fields of client types: only this one is asked for
        java.lang.invoke.MethodHandles.Lookup in = (java.lang.invoke.MethodHandles.Lookup) java.lang.invoke.MethodHandles.class
            .getMethod("privateLookupIn", Class.class, java.lang.invoke.MethodHandles.Lookup.class).invoke(null, theirs.getClass(), java.lang.invoke.MethodHandles.lookup());
        try {
            in.findSetter(theirs.getClass(), "EECPlayer", person).invokeWithArguments(theirs, killer);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
        java.util.Map<String, kubatech.loaders.MobHandlerLoader.MobEECRecipe> all = new java.util.TreeMap<>(kubatech.loaders.MobHandlerLoader.recipeMap);
        int living = t.world.loadedEntityList.size(), mobs = 0, kinds = 0;
        String s = "";
        long theirNanos = 0, theirKills = 0;
        ItemStack sword = new ItemStack(net.minecraft.init.Items.diamond_sword);
        sword.addEnchantment(net.minecraft.enchantment.Enchantment.looting, 3);
        check(all.size() > 50, all.size() + " mobs in GregTech's table");
        for (java.util.Map.Entry<String, kubatech.loaders.MobHandlerLoader.MobEECRecipe> q : all.entrySet()) {
            if (q.getValue().recipe.alwaysinfernal) continue; // theirs rolls its loot for each kill
            for (int armed = 0; armed < 2; armed++) {
                fresh(8);
                g.setMode(ArenaWork.ALL);
                g.slots[0] = spawner(q.getKey());
                if (armed == 1) g.slots[ArenaWork.SPAWNERS] = sword.copy();
                if (!g.valid(0, g.slots[0])) s += "no place for " + q.getKey() + "; ";
                java.util.Map<String, Integer> ours = rounds(0, 3000);
                int k = ours.remove("");
                if (k < 3000) {
                    s += q.getKey() + " only " + k + " kills, status " + g.status + "/" + g.why + "; ";
                    continue;
                }
                holds.set(killer, g.slots[ArenaWork.SPAWNERS]);
                java.util.Map<String, Integer> its = new java.util.TreeMap<>();
                java.util.Map<String, Integer> most = new java.util.HashMap<>();
                long from = System.nanoTime();
                try {
                    q.getValue().generateOutputs(rnd, theirs, 9, 0, false, false);
                } catch (RuntimeException e) {
                    if (armed == 0) SelfTest.log("ARENA GregTech's crusher can't do " + q.getKey() + " (" + e + "); ours: " + ours);
                    q.getValue().entityCopy.worldObj = null;
                    continue;
                }
                for (int i = 0; i < 3000; i++) for (ItemStack o : q.getValue().generateOutputs(rnd, theirs, ArenaWork.damage(g.slots[ArenaWork.SPAWNERS]), armed * 3, false, false)) {
                    its.merge(name(o), o.stackSize, Integer::sum);
                    most.merge(name(o), o.stackSize, Math::max);
                }
                theirNanos += System.nanoTime() - from;
                theirKills += 3000;
                java.util.Set<String> names = new java.util.TreeSet<>(ours.keySet());
                names.addAll(its.keySet());
                for (String o : names) {
                    kinds++;
                    double a = ours.getOrDefault(o, 0) / (double) k, z = its.getOrDefault(o, 0) / 3000.0, big = most.getOrDefault(o, 1);
                    if (Math.abs(a - z) > 6 * Math.sqrt(Math.max(z, a) * big / 3000) + .003) s += q.getKey() + (armed == 1 ? " with a sword" : "") + ": " + o + " " + a + " a kill against " + z + "; ";
                }
            }
            mobs++;
        }
        SelfTest.log(String.format("ARENA %d mobs, %d drops compared with GregTech's rolls over 3,000 kills each", mobs, kinds));
        check(s.isEmpty() && mobs > 50, "Duskbell Arena: the same drops a kill as the Extreme Entity Crusher, with and without Looting (" + s + ")");
        check(t.world.loadedEntityList.size() == living, "no mob was ever in the world");

        s = "";
        String slow = "";
        for (String mob : new String[] { "Cow", "Zombie", "Blaze" }) for (int tier = 4; tier <= 12; tier++) for (int level = 0; level < 4; level += 3) {
            boolean strong = all.get(mob).recipe.alwaysinfernal;
            if (strong && (tier < 5 || tier > 9)) continue;
            fresh(tier);
            g.setMode(ArenaWork.ALL);
            g.slots[0] = spawner(mob);
            rounds(level, 1); // its stand-in for a player is made once, in some 5 ms
            nanos = steps = 0;
            java.util.Map<String, Integer> ours = rounds(level, 60 * (int) Math.min(1000, ArenaWork.kills(g)));
            double kills = ours.get("");
            Object oc = over.invoke(null, (int) ArenaWork.ticks(all.get(mob), ArenaWork.SPIKES), 1920L, (long) g.amps() * ItemVoltageCore.volts(tier));
            java.lang.reflect.Field f1 = oc.getClass().getDeclaredField("duration"), f2 = oc.getClass().getDeclaredField("multiplier"), f3 = oc.getClass().getDeclaredField("eut");
            f1.setAccessible(true);
            f2.setAccessible(true);
            f3.setAccessible(true);
            double rate = f2.getInt(oc) / (double) f1.getInt(oc), each = f3.getLong(oc) / rate, mine = kills / ticks;
            if (strong) { // its kills cost 8 times the EU, and take as much longer as the crusher's
                each *= 8 * ArenaWork.Elite.longer(0);
                rate /= 4 * ArenaWork.Elite.longer(0);
            }
            if (tier < ("Cow".equals(mob) ? 10 : 9) && (mine < rate * (level == 0 ? "Cow".equals(mob) ? 2 : 1 : 4) || eu / kills > each)) s += "core " + tier + " x" + (level + 1) + ": " + mine + " kills a tick for " + eu / kills + " against " + rate + ", " + each + "; ";
            if (nanos / 1000.0 / steps > 100) slow += mob + ", core " + tier + " x" + (level + 1) + ": " + nanos / 1000 / steps + " us; ";
            SelfTest.log(String.format("RIVAL Duskbell Arena x%d, core %d: %.2f %ss a tick for %.0f EU each, %.0f things from 100 (GregTech's crusher on as much power: %.2f for %.0f), %.1f magic a second, %.2f us a tick", level + 1, tier, mine, mob,
                eu / kills, 100 * (ours.values().stream().mapToInt(i -> i).sum() - kills) / kills, rate, each, magic * 20 / ticks, nanos / 1000.0 / steps));
        }
        check(s.isEmpty(), "Duskbell Arena: at least twice the kills for less EU on every core (" + s + ")");
        check(slow.isEmpty(), "a round is light on the server (" + slow + ")");
        SelfTest.log(String.format("ARENA GregTech's roll costs %.2f us a kill", theirNanos / 1000.0 / theirKills));

        // Magic brings the rare things more often; the weapon is as new
        fresh(8);
        g.slots[0] = spawner("WitherSkeleton");
        String wither = all.containsKey("witherSkeleton") ? "witherSkeleton" : null;
        if (wither != null) {
            g.slots[0] = spawner(wither);
            g.slots[ArenaWork.SPAWNERS] = sword.copy();
            java.util.Map<String, Integer> plain = rounds(0, 6000), boosted = rounds(3, 6000);
            double a = plain.getOrDefault("minecraft:skull:1", 0) / (double) plain.get(""), z = boosted.getOrDefault("minecraft:skull:1", 0) / (double) boosted.get("");
            check(a > 0 && (z > 2.5 * a || z > .99), String.format("wither skulls: %.3f a kill, %.3f on magic", a, z));
            check(TileMachine.same(g.slots[ArenaWork.SPAWNERS], sword) && g.slots[ArenaWork.SPAWNERS].getItemDamage() == 0 && g.slots[0] != null, "the sword and the spawner are as they were");
        }

        // No gear; infernal ones; every spawner has its turn
        fresh(8);
        g.setMode(ArenaWork.PLAIN);
        g.slots[0] = spawner("Zombie");
        java.util.Map<String, Integer> got = rounds(0, 5000);
        s = "";
        for (com.kuba6000.mobsinfo.api.MobDrop o : all.get("Zombie").mOutputs) if ((o.enchantable != null || o.damages != null) && got.containsKey(name(o.stack))) s += name(o.stack) + "; ";
        check(s.isEmpty() && got.getOrDefault("minecraft:rotten_flesh:0", 0) > 0, "without gear, a zombie's flesh and no armour (" + s + got + ")");
        fresh(8);
        double plainEu;
        g.slots[0] = spawner("Zombie");
        got = rounds(0, 3000);
        plainEu = eu / got.get("");
        fresh(8);
        g.setMode(ArenaWork.INFERNAL);
        g.slots[0] = spawner("Zombie");
        int elite = 0, kills = 0;
        double paid = 0;
        for (int i = 0; i < 40; i++) {
            step(0);
            if (g.job == null || g.job.extra == null) continue;
            for (int e : g.job.extra.getIntArray("Elites")) elite += e;
            kills += rounds(0, 1).get("");
            paid += eu;
        }
        double want = ArenaWork.Elite.allowed(t.world) && all.get("Zombie").recipe.infernalityAllowed ? 1d / atomicstryker.infernalmobs.common.InfernalMobsCore.instance().getEliteRarity() : 0;
        SelfTest.log(String.format("ARENA infernal: %d of %d kills (1 in %.0f), %.0f EU a kill against %.0f", elite, kills, 1 / want, paid / kills, plainEu));
        check(want == 0 ? elite == 0 : elite > 0 && elite <= kills * want * 1.5 + 5 && paid / kills > plainEu, "infernal ones come as often as they should and cost their EU");
        fresh(4);
        g.setMode(ArenaWork.ALL);
        g.slots[0] = spawner("Cow");
        g.slots[3] = spawner("Chicken");
        got = rounds(0, 40);
        check(got.containsKey("minecraft:beef:0") && got.containsKey("minecraft:chicken:0"), "a cow and a chicken take turns (" + got + ")");

        // Kept over a restart, too weak a core, tags
        fresh(4);
        g.slots[0] = spawner("Cow");
        for (int i = 0; i < 5; i++) step(0);
        reload();
        long had = g.finished;
        got = rounds(0, 1);
        check(got.get("") > 0 && got.size() > 1 && g.finished > had, "after a reload the round goes on (" + got + ")");
        fresh(3);
        g.slots[0] = spawner("Cow");
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "an HV core is too weak");
        fresh(4);
        check(g.wants(spawner("Cow")) == 1 && g.wants(sword) == 1 << ArenaWork.SPAWNERS && g.wants(new ItemStack(net.minecraft.init.Items.beef)) == 0
            && !g.valid(0, sword) && !g.valid(ArenaWork.SPAWNERS, spawner("Cow")) && !g.valid(0, new ItemStack((Block) Block.blockRegistry.getObject("EnderIO:blockPoweredSpawner"))), "a tag puts spawners and weapons in their places, and nothing else");

        // An altar has the blood
        Block altar = (Block) Block.blockRegistry.getObject("AWWayofTime:Altar");
        if (altar != null) {
            fresh(4);
            g.setMode(ArenaWork.ALTAR);
            g.slots[0] = spawner("Cow");
            put(5, 0, 2, altar, 0);
            WayofTime.alchemicalWizardry.api.tile.IBloodAltar a = (WayofTime.alchemicalWizardry.api.tile.IBloodAltar) t.world.getTileEntity(g.xCoord + 5, g.yCoord, g.zCoord + 2);
            int before = a.getCurrentBlood();
            got = rounds(0, 1);
            check(a.getCurrentBlood() - before >= Math.min(a.getCapacity(), got.get("") * ArenaWork.BLOOD) * .99 && got.size() > 1, a.getCurrentBlood() - before + " blood in the altar for " + got.get("") + " kills in " + ticks + " ticks, and the drops");
            SelfTest.log(String.format("RIVAL Duskbell Arena, altar: %.0f LP a tick at EV (GregTech's ritual 40)", (a.getCurrentBlood() - before) / (double) ticks));
            put(5, 0, 2, net.minecraft.init.Blocks.air, 0);
        } else check(false, "Blood Magic's altar is there");
    }

    /** The Separatorium's centrifuge beside a Spinmatron with eight huge rotors of the best material there is, and its heavy recipes. */
    private void spin() {
        TileGrandMachine g = stand(GrandKind.SEPARATORIUM);
        String s = "";
        int heavy = 0;
        gregtech.api.util.GTRecipe plain = null;
        List<gregtech.api.util.GTRecipe> l = new ArrayList<>();
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.centrifugeNonCellRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe) continue;
            if (r.getMetadataOrDefault(gregtech.api.recipe.metadata.CentrifugeRecipeKey.INSTANCE, Boolean.FALSE)) l.add(r);
            else if (plain == null && r.mInputs.length == 0 && r.mFluidInputs.length == 1 && r.mFluidInputs[0].amount <= 1000 && r.mDuration >= 100 && r.mDuration <= 900 && r.mEUt >= 100) plain = r;
        }
        heavy = l.size();
        for (int tier = 7; tier <= 13; tier++) l.add(plain);
        int tier = 7;
        serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
        boolean mine = u.getPlayer(SoloSelfTest.OWNER) == null;
        if (mine) u.players.put(SoloSelfTest.OWNER, new serverutils.lib.data.ForgePlayer(u, SoloSelfTest.OWNER, "vtlate"));
        String sc = String.valueOf(com.valier.tweaks.pipe.TeamScope.of(SoloSelfTest.OWNER)), tag = "";
        com.valier.tweaks.storage.ChannelRig.clear("vtspin_");
        for (int k = 0; k < plain.mOutputs.length; k++) if (plain.mOutputs[k] != null) {
            String err = com.valier.tweaks.storage.ChannelRig.items(t.world, g.xCoord + 8 + k, g.yCoord, g.zCoord + 12, SoloSelfTest.OWNER, "vtspin_" + k, plain.mOutputs[k], 1);
            if (err != null) s += err + "; ";
            tag += (tag.isEmpty() ? "" : ",") + "vtspin_" + k;
        }
        for (int i = 0; i < l.size(); i++) {
            gregtech.api.util.GTRecipe r = l.get(i);
            boolean hard = i < heavy;
            int core = hard ? Math.min(ItemVoltageCore.MAX, ItemVoltageCore.requiredTier(r.mEUt)) : tier++, q = core < 9 ? 12 : 22;
            fresh(core);
            g.mode = 0;
            int put = hard ? 16 : 100_000;
            boolean barrels = !hard && core >= 11; // more than nine slots can pass on in a tick
            if (barrels) g.setTag(TileRecipeMachine.TAG_OUT, tag);
            eu = ticks = 0;
            while (g.finished < put && ticks < 4000) {
                int slot = 0;
                for (ItemStack in : r.mInputs) if (SoloSelfTest.circuit(in)) g.circuit = in.getItemDamage();
                else g.slots[slot++] = many(in.copy(), Math.max(1, Math.min(64, in.getMaxStackSize())));
                for (int k = 0; k < r.mFluidInputs.length; k++) g.fluidIn[k] = new FluidStack(r.mFluidInputs[k], g.fluidCap());
                if (!barrels) java.util.Arrays.fill(g.slots, TileRecipeMachine.IN, TileRecipeMachine.IN + TileRecipeMachine.OUT, null);
                else for (int k = 0; k < r.mOutputs.length; k++) if (r.mOutputs[k] != null) {
                    com.valier.tweaks.storage.BarrelStore b = com.valier.tweaks.storage.BarrelChannels.get()
                        .find(sc, "vtspin_" + k).store;
                    b.extract(b.count() - 1, false, false);
                }
                java.util.Arrays.fill(g.fluidOut, null);
                g.changed = true;
                step(0);
            }
            double volts = ItemVoltageCore.volts(core), price = hard ? .7 * 16 : .7, may = volts * g.amps(), rate = g.finished / (double) ticks;
            int at = (int) Math.max(1, Math.min(8 * q * 5 / (hard ? 32 : 1), may / (r.mEUt * price)));
            gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setDurationModifier(1 / 3.0).setEUtDiscount(price)
                .setEUt((long) volts).setAmperage(g.amps()).setAmperageOC(true).setUnlimitedTierSkips().setParallel(at).calculate();
            double theirs = at / (double) oc.getDuration(), bill = (double) oc.getConsumption() * oc.getDuration() / at;
            String line = String.format("%s, core %d: %.2f a tick for %,.0f EU each; the Spinmatron %.2f for %,.0f", hard ? "heavy " + (r.mFluidOutputs.length > 0 ? r.mFluidOutputs[0].getLocalizedName() : r.mOutputs[0]) : "plain", core, rate,
                eu / g.finished, theirs, bill);
            double items = 0;
            for (int k = 0; k < r.mOutputs.length; k++) if (r.mOutputs[k] != null) items += r.mOutputs[k].stackSize * r.getOutputChance(k) / 10_000.0;
            SelfTest.log("RIVAL Astral Separatorium " + line + String.format("; %.0f items a tick%s", rate * items, barrels ? " to tagged barrels" : ""));
            if (g.finished < put || core < 13 && rate < 2 * theirs || eu / g.finished > bill) s += line + " (" + g.finished + ", status " + g.status + "/" + g.why + "); ";
        }
        check(heavy >= 3 && plain != null && s.isEmpty(), "Astral Separatorium: at least twice the Spinmatron's speed up to core 12, for less EU, its " + heavy + " heavy recipes too (" + s + ")");
        com.valier.tweaks.storage.ChannelRig.clear("vtspin_");
        if (mine) u.players.remove(SoloSelfTest.OWNER);
    }

    /** Every dust that decays, a full load of it, beside GregTech's warehouse with the same load; then helium, room and weak cores. */
    private void decay() {
        TileGrandMachine g = stand(GrandKind.DECAY);
        String s = "";
        java.util.Map<Long, DecayWork.Rot> all = DecayWork.table();
        check(all.size() >= 4 && all.size() == gregtech.api.recipe.RecipeMaps.isotopeDecay.getAllRecipes().size(), all.size() + " dusts decay in the vault, as in GregTech's");
        nanos = steps = 0;
        for (DecayWork.Rot o : all.values()) for (int tier = 4; tier <= 8; tier++) for (int level = 0; level < 4; level += 3) {
            fresh(tier);
            for (int i = 0; i < 9; i++) g.slots[i] = many(o.in.copy(), 64);
            if (!g.valid(0, g.slots[0])) s += "no place for " + o.in.getDisplayName() + "; ";
            int got = run(o.out.copy(), level, 400), took = (int) ticks;
            int gas = g.fluidOut[0] == null ? 0 : g.fluidOut[0].amount;
            // half of what is left goes each half-life; 512 EU to put one in and 512 to take it out
            double theirs = o.half * 20 * Math.log(576) / Math.log(2);
            String line = String.format("%s, core %d x%d: %d in %d ticks for %.0f EU each, %d mB of helium; a Decay Warehouse has one left of them after %,.0f ticks, 1,024 EU each", o.in.getDisplayName(), tier, level + 1, got, took,
                eu / Math.max(1, got), gas, theirs);
            SelfTest.log("RIVAL Waning Vault " + line);
            if (got != 576 * o.out.stackSize || took > theirs / 2 || eu > 576 * 512 * 1.01 || gas != (o.alpha ? 576 * DecayWork.HELIUM * (level == 0 ? 1 : 3) : 0) || g.slots[0] != null) s += line + "; ";
        }
        check(s.isEmpty(), "Waning Vault: every dust whole, for half the EU and without the half-lives (" + s + ")");
        check(nanos / 1000.0 / steps < 100, String.format("Waning Vault: %.2f us a tick", nanos / 1000.0 / steps));
        DecayWork.Rot o = all.values().iterator().next();
        fresh(3);
        g.slots[0] = many(o.in.copy(), 64);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "Waning Vault: an HV core is too weak");
        fresh(4);
        g.slots[0] = many(o.in.copy(), 3);
        for (int i = 0; i < 5; i++) step(0);
        reload();
        check(run(o.out.copy(), 0, 100) == 3 * o.out.stackSize, "Waning Vault: three dusts, and a reload while they decay");
        check(!g.valid(0, new ItemStack(Items.redstone)), "Waning Vault: only dusts that decay");
    }

    // ---- the Essentia Smeltery ------------------------------------------------------------------------------------------------

    private int essentia(ItemStack s) {
        return SoloThaum.Transposer.sum(SoloThaum.Transposer.aspects(s));
    }

    private void smelt() {
        TileGrandMachine g = stand(GrandKind.SMELTERY);
        ItemStack[] mix = { new ItemStack(Items.blaze_powder), new ItemStack(Blocks.log), new ItemStack(Items.gold_ingot), new ItemStack(Blocks.cobblestone), new ItemStack(Items.ender_pearl), new ItemStack(Items.redstone),
            new ItemStack(Items.wheat), new ItemStack(Items.bone), new ItemStack(Blocks.obsidian) };
        String s = "";
        nanos = steps = 0;
        for (int tier = 3; tier <= 13; tier++) for (int level = 0; level < 4; level += 3) {
            fresh(tier);
            g.essentia.clear();
            java.util.Map<String, Integer> want = new java.util.HashMap<>(), got = new java.util.HashMap<>();
            int all = 0;
            for (int i = 0; i < 9; i++) {
                int n = Math.min(64, mix[i].getMaxStackSize());
                g.slots[i] = many(mix[i].copy(), n);
                if (!g.valid(i, g.slots[i])) s += "no place for " + mix[i].getDisplayName() + "; ";
                thaumcraft.api.aspects.AspectList l = SoloThaum.Transposer.aspects(mix[i]);
                for (thaumcraft.api.aspects.Aspect a : l.getAspects()) want.merge(a.getTag(), l.getAmount(a) * n, Integer::sum);
                all += essentia(mix[i]) * n;
            }
            eu = magic = ticks = 0;
            do {
                step(level);
                for (java.util.Map.Entry<String, Integer> e : g.essentia.entrySet()) got.merge(e.getKey(), e.getValue(), Integer::sum);
                g.essentia.clear();
            } while ((g.job != null || g.slots[8] != null) && ticks < 20_000);
            double ours = all / (double) ticks, each = eu / all;
            // theirs: 480 EU a tick for 32 ticks a point, each four times the EU a quarter of the time, 72 items a tick at the very most; 64 amps
            double theirs = Math.min(64.0 * ItemVoltageCore.volts(tier) / (480 * 32), 72.0 * all / 528);
            String line = String.format("core %d x%d: %d essentia in %d ticks, %.1f a tick for %.0f EU each; the Large Essentia Smeltery on 64 A %.1f a tick for 15,360 EU each", tier, level + 1, all, (int) ticks, ours, each, theirs);
            SelfTest.log("RIVAL Thaumic Essentia Smeltery " + line);
            if (!got.equals(want) || ours < theirs * 2 * (level == 0 ? 1 : 1.5) || each > 510) s += line + (got.equals(want) ? "" : " gives " + got + " for " + want) + "; ";
        }
        check(s.isEmpty(), "Essentia Smeltery: all the essentia and no more, at least twice the Large Essentia Smeltery's speed on 64 amps, for a thirtieth of the EU (" + s + ")");
        check(nanos / 1000.0 / steps < 100, String.format("Essentia Smeltery: %.2f us a tick", nanos / 1000.0 / steps));
        fresh(2);
        g.slots[0] = new ItemStack(Items.blaze_powder, 4);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "Essentia Smeltery: an MV core is too weak");
        fresh(3);
        g.essentia.clear();
        g.fluidIn[0] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 5500);
        for (int i = 0; i < 3; i++) step(0);
        reload();
        for (int i = 0; i < 60; i++) step(0);
        int water = essentia(new ItemStack(Blocks.water));
        check(water > 0 && g.essentiaHeld() == 5 * water && g.fluidIn[0].amount == 500, "Essentia Smeltery: five buckets of water give " + g.essentiaHeld() + " essentia, half a bucket stays, and a reload changes nothing");
        // full: nothing is eaten
        fresh(8);
        g.essentia.clear();
        g.essentia.put("terra", SmelteryWork.CAP);
        g.slots[0] = new ItemStack(Blocks.log, 64);
        for (int i = 0; i < 10; i++) step(0);
        check(g.slots[0].stackSize == 64 && g.job == null && g.why == TileRecipeMachine.FULL, "Essentia Smeltery: full, it takes nothing in");
        check(!g.burnsEssentia() && g.takeEssentia("terra", 64) == 64, "Essentia Smeltery: tubes take essentia out, and it burns none of it");
        g.essentia.clear();
    }

    // ---- the Celestial Collider -----------------------------------------------------------------------------------------------

    private void detectors(TileGrandMachine g, int on) {
        for (int f = 0; f < 4; f++) g.slots[ComponentSlots.FIRST + f] = (on & 1 << f) != 0 ? many(CollideWork.casing(f), CollideWork.STACK) : null;
    }

    /** What came out of one product: taken away, so that there is always room. */
    private int take(TileGrandMachine g, ItemStack what) {
        int n = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (g.slots[i] != null && TileMachine.same(g.slots[i], what)) {
            n += g.slots[i].stackSize;
            g.slots[i] = null;
        }
        return n;
    }

    /** Every recipe of the Beam Crafter against GregTech's collider at its cheapest: one turn round, 60 particles a second, nothing lost. */
    private void collide() {
        TileGrandMachine g = stand(GrandKind.COLLIDER);
        String s = "", odd = "";
        int n = 0;
        nanos = steps = 0;
        for (gregtech.api.util.GTRecipe r : CollideWork.all()) {
            n++;
            gregtech.loaders.postload.recipes.beamcrafter.BeamCrafterMetadata d = CollideWork.of(r);
            String name = r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName();
            int core = Math.max(CollideWork.MIN_TIER, ItemVoltageCore.requiredTier(r.mEUt)), chance = r.mOutputs.length > 0 ? r.getOutputChance(0) : 10_000;
            double[] rate = new double[2];
            for (int k = 0; k < 2; k++) { // GregTech's: two sources, or one source of 60 a second into the collider
                int id = k == 0 ? d.particleID_A : d.particleID_B;
                if (CollideWork.source(id) == 0) rate[k] = 60 * CollideWork.perTurn(id) / 20;
                else for (gregtech.api.util.GTRecipe q : gtnhlanth.api.recipe.LanthanidesRecipeMaps.sourceChamberRecipes.getAllRecipes()) {
                    gtnhlanth.common.tileentity.recipe.beamline.SourceChamberMetadata b = q.getMetadata(gtnhlanth.api.recipe.LanthanidesRecipeMaps.SOURCE_CHAMBER_METADATA);
                    if (b != null && b.particleID == id) rate[k] = Math.max(rate[k], (double) b.rate / q.mDuration * (d.particleID_A == d.particleID_B ? 2 : 1));
                }
            }
            double theirs = d.particleID_A == d.particleID_B ? (d.amount_A + d.amount_B) / rate[0] : Math.max(d.amount_A / rate[0], d.amount_B / rate[1]), bill = CollideWork.donorEu(d);
            boolean hit = CollideWork.source(d.particleID_A) == 0 || CollideWork.source(d.particleID_B) == 0;
            for (int level = 0; level < 4; level += 3) {
                fresh(core);
                detectors(g, 15);
                int p = Math.max(1, Math.min(8, 512 / Math.max(1, r.mInputs.length > 0 && r.mInputs[0] != null ? r.mInputs[0].stackSize : 1)));
                lay(g, r, p);
                eu = ticks = 0;
                double got = 0, want = 0;
                while (g.finished < p && ticks < 400_000 && (ticks < 40 || g.job != null)) step(level);
                if (r.mOutputs.length > 0) {
                    got = take(g, r.mOutputs[0]);
                    want = p * r.mOutputs[0].stackSize;
                } else for (int i = 0; i < g.fluidOut.length; i++) if (g.fluidOut[i] != null) {
                    got += g.fluidOut[i].amount;
                    want = p * r.mFluidOutputs[0].amount;
                }
                // GregTech's collider on the power this one has here
                double power = g.amps() * (double) g.volts(), same = hit ? theirs * Math.max(1, 60 * gregtech.api.enums.GTValues.V[8] / power) : theirs, each = eu / p, time = ticks / (double) p;
                String line = String.format("core %d x%d: %s in %.1f ticks for %.4g EU; GregTech's %.1f ticks on the same power for %.4g EU", core, level + 1, name, time, each, same, bill);
                SelfTest.log("RIVAL Celestial Collider " + line);
                if (g.finished < p || each > bill * .41 + 2 || ticks > 4 && time > same / (level == 0 ? 1.95 : 7) || chance == 10_000 && got != want || got > want) s += line + ", " + got + " of " + want + ", status " + g.status + "/" + g.why + "; ";
            }
            // By chance: a thousand and more at once, on magic more often
            if (chance < 10_000 && r.mFluidInputs.length > 0) {
                double[] share = new double[2];
                for (int level = 0; level < 4; level += 3) {
                    double got = 0, tried = 0;
                    fresh(13);
                    detectors(g, 15);
                    for (int round = 0; round < 12; round++) {
                        if (r.mInputs.length > 0 && r.mInputs[0].stackSize > 8) break;
                        long was = g.finished;
                        for (int i = 0; i < 9; i++) g.slots[i] = null;
                        lay(g, r, 64);
                        for (int i = 0; i < 4000 && (i < 40 || g.job != null || g.holding); i++) {
                            step(level);
                            got += take(g, r.mOutputs[0]);
                        }
                        tried += (g.finished - was) * r.mOutputs[0].stackSize;
                    }
                    share[level / 3] = tried == 0 ? -1 : got / tried;
                }
                SelfTest.log(String.format("Celestial Collider: %s comes %.3f of the time, %.3f on magic; GregTech's %.4f", name, share[0], share[1], chance / 10_000.0));
                double off = 3.5 * Math.sqrt(chance / 1e4 * (1 - chance / 1e4) / 768) + .002;
                if (share[0] >= 0 && (Math.abs(share[0] - chance / 1e4) > off || share[1] < Math.min(.98, chance / 1e4 * 1.4) - 2 * off)) odd += name + " " + share[0] + " and " + share[1] + " for " + chance + "; ";
            }
        }
        check(n >= 20 && s.isEmpty(), "Celestial Collider: all " + n + " recipes whole, at least twice as fast on the same power, for 40% of the EU at the most (" + s + ")");
        check(odd.isEmpty(), "Celestial Collider: chances are GregTech's, and better on magic (" + odd + ")");
        check(nanos / 1000.0 / steps < 50, String.format("Celestial Collider: %.2f us a tick", nanos / 1000.0 / steps));

        // Each detector opens its own particles and no others
        String wrong = "";
        for (gregtech.api.util.GTRecipe r : CollideWork.all()) for (int on = 0; on < 16; on++) {
            fresh(13);
            detectors(g, on);
            lay(g, r, 1);
            step(0);
            gregtech.loaders.postload.recipes.beamcrafter.BeamCrafterMetadata d = CollideWork.of(r);
            boolean may = true;
            for (int id : new int[] { d.particleID_A, d.particleID_B }) {
                boolean made = false;
                for (gregtech.api.util.GTRecipe q : gtnhlanth.api.recipe.LanthanidesRecipeMaps.sourceChamberRecipes.getAllRecipes()) {
                    gtnhlanth.common.tileentity.recipe.beamline.SourceChamberMetadata b = q.getMetadata(gtnhlanth.api.recipe.LanthanidesRecipeMaps.SOURCE_CHAMBER_METADATA);
                    made |= b != null && b.particleID == id;
                }
                gtnhlanth.common.beamline.Particle p = gtnhlanth.common.beamline.Particle.getParticleFromId(id);
                gregtech.common.tileentities.machines.multi.beamcrafting.LHCModule[] f = gregtech.common.tileentities.machines.multi.beamcrafting.LHCModule.values();
                for (int i = 0; i < 4; i++) made |= (on & 1 << i) != 0 && f[i].acceptedParticles.contains(p);
                may &= made;
            }
            boolean does = g.job != null || g.finished > 0;
            if (does != may || !may && g.why != TileSoloMachine.LACKS) wrong += d + " with " + on + ": " + does + "/" + g.why + "; ";
        }
        check(wrong.isEmpty(), "Celestial Collider: each detector opens the particles GregTech's sees, no more and no less (" + (wrong.length() > 600 ? wrong.substring(0, 600) : wrong) + ")");
        fresh(13);
        detectors(g, 15);
        g.slots[ComponentSlots.FIRST + 1].stackSize = 63;
        check(CollideWork.detectors(g) == 13 && g.valid(ComponentSlots.FIRST + 7, CollideWork.casing(3)) && !g.valid(ComponentSlots.FIRST, new ItemStack(Items.redstone)), "Celestial Collider: 63 casings are no detector; only detector casings go in the middle tray");
        gregtech.api.util.GTRecipe r = null;
        for (gregtech.api.util.GTRecipe q : CollideWork.all()) if (q.mOutputs.length > 0 && TileMachine.same(q.mOutputs[0], CollideWork.casing(0))) r = q;
        fresh(7);
        lay(g, r, 1);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "Celestial Collider: a ZPM core is too weak");
        fresh(8);
        detectors(g, 15);
        lay(g, r, 2);
        for (int i = 0; i < 20; i++) step(0);
        reload();
        g = (TileGrandMachine) m;
        eu = ticks = 0;
        while (g.finished < 2 && ticks < 40_000) step(0);
        check(take(g, r.mOutputs[0]) == 8 && CollideWork.detectors(g) == 15, "Celestial Collider: a reload in the middle loses nothing, and the detectors stay");
    }

    // ---- the Chipworks ------------------------------------------------------------------------------------------------------------

    /** Its parts for n, put in by its slots. */
    private void chips(TileGrandMachine g, ChipWork.Row r, int n) {
        for (int i = 0; i < 4; i++) g.filter[i] = i == 0 ? r.out[0].copy() : null;
        for (ItemStack i : r.in.values()) for (int left = i.stackSize * n; left > 0; left -= 64) {
            ItemStack s = new ItemStack(i.getItem(), Math.min(64, left), i.getItemDamage());
            if (g.valid(0, s)) g.slots[0] = s;
            DrawerWork.sweep(g);
        }
        for (int i = 0; i < r.fluid.size(); i++) g.fluidIn[i] = new FluidStack(r.fluid.get(i), r.fluid.get(i).amount * n);
    }

    /** GregTech's own steps with the same parts, one after the other: what is missing or left at the end. */
    private static String byHand(ChipWork.Row r) {
        Map<Integer, Long> pool = new HashMap<>();
        Map<String, Integer> real = new HashMap<>();
        for (gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent c : gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.VALUES)
            if (!c.isProcessed && c.realComponent != null && c.realComponent.get() != null) real.put(DrawerWork.name((ItemStack) c.realComponent.get()), c.metaId);
        for (Map.Entry<String, ItemStack> e : r.in.entrySet()) pool.merge(real.get(e.getKey()), (long) e.getValue().stackSize, Long::sum);
        Map<Fluid, Long> wet = new HashMap<>();
        for (FluidStack f : r.fluid) wet.put(f.getFluid(), (long) f.amount);
        java.util.Set<Integer> goal = new java.util.HashSet<>();
        for (ItemStack o : r.out) goal.add(real.get(DrawerWork.name(o)));
        int cosmic = gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.CosmologicalStrands.metaId;
        if (goal.contains(gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.PlanckCircuit.metaId)) pool.put(cosmic, 4L); // spun with the other two kinds, for the rack
        double eu = 0;
        RecipeMap<?>[] maps = { RecipeMaps.nanochipPartProcessorRecipes, RecipeMaps.nanochipBoardProcessorRecipes, RecipeMaps.nanochipCuttingChamber, RecipeMaps.nanochipEncasementWrapper,
            RecipeMaps.nanochipEtchingArray, RecipeMaps.nanochipSuperconductorSplitter, RecipeMaps.nanochipWireTracer, RecipeMaps.nanochipBiologicalCoordinator, RecipeMaps.nanochipOpticalOrganizer,
            RecipeMaps.nanochipAssemblyMatrixRecipes };
        for (boolean moved = true; moved;) {
            moved = false;
            for (RecipeMap<?> map : maps) for (GTRecipe q : map.getAllRecipes()) while (true) {
                boolean has = true;
                int first = q.mOutputs[0].getItemDamage();
                if (map == RecipeMaps.nanochipAssemblyMatrixRecipes && !goal.contains(first) && first != gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.PrimedUnattunedCircuitry.metaId) break;
                for (ItemStack i : q.mInputs) has &= pool.getOrDefault(i.getItemDamage(), 0L) >= i.stackSize && !goal.contains(i.getItemDamage()); // what is finished stays so
                for (FluidStack f : q.mFluidInputs) has &= wet.getOrDefault(f.getFluid(), 0L) >= f.amount;
                if (!has) break;
                for (ItemStack i : q.mInputs) pool.merge(i.getItemDamage(), (long) -i.stackSize, Long::sum);
                for (FluidStack f : q.mFluidInputs) wet.merge(f.getFluid(), (long) -f.amount, Long::sum);
                for (ItemStack o : q.mOutputs) pool.merge(o.getItemDamage(), (long) o.stackSize, Long::sum);
                eu += (double) q.mEUt * q.mDuration;
                moved = true;
            }
        }
        String odd = "";
        for (ItemStack o : r.out) if (pool.getOrDefault(real.get(DrawerWork.name(o)), 0L) != o.stackSize) odd += pool.getOrDefault(real.get(DrawerWork.name(o)), 0L) + " of " + o.stackSize + " " + o.getDisplayName() + ", ";
        for (Map.Entry<Integer, Long> e : pool.entrySet()) if (e.getValue() != 0 && !goal.contains(e.getKey()) && !(e.getKey() == cosmic && r.out.length == 3 && e.getValue() == 4))
            odd += e.getValue() + " " + gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.tryGetFromMetaId(e.getKey()) + " left, ";
        for (Map.Entry<Fluid, Long> e : wet.entrySet()) if (e.getValue() != 0) odd += e.getValue() + " mB " + e.getKey().getName() + " left, ";
        if (Math.abs(eu - r.plain) > 1) odd += "EU " + eu + " and not " + r.plain;
        return odd.isEmpty() ? "" : r.out[0].getDisplayName() + ": " + odd + "; ";
    }

    private void chips() {
        TileGrandMachine g = stand(GrandKind.CHIPWORKS);
        List<ChipWork.Row> rows = ChipWork.rows();
        String s = "", hand = "";
        java.util.Set<String> all = new java.util.HashSet<>(), kinds = new java.util.HashSet<>();
        int most = 0, wet = 0;
        for (ChipWork.Row r : rows) {
            for (ItemStack o : r.out) kinds.add(DrawerWork.name(o));
            most = Math.max(most, r.in.size());
            wet = Math.max(wet, r.fluid.size());
            hand += byHand(r);
        }
        for (GTRecipe q : RecipeMaps.nanochipAssemblyMatrixRecipes.getAllRecipes()) {
            ItemStack o = gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent.tryGetRealStack(q.mOutputs[0]);
            if (o != null) all.add(DrawerWork.name(o));
        }
        check(rows.size() >= 39 && kinds.containsAll(all) && all.size() >= 20, "Runelight Chipworks: " + rows.size() + " ways to all " + all.size() + " circuits of the Nanochip Complex, up to " + most + " kinds of parts and " + wet + " fluids");
        check(hand.isEmpty(), "Runelight Chipworks: GregTech's own steps make the same from the same parts, with nothing over (" + (hand.length() > 900 ? hand.substring(0, 900) : hand) + ")");
        check(ChipWork.MAP.getAllRecipes().size() == rows.size(), "Runelight Chipworks: a page in NEI for each (" + ChipWork.MAP.getAllRecipes().size() + ")");

        nanos = steps = 0;
        for (ChipWork.Row r : rows) for (int level = 0; level < 4; level += 3) {
            fresh(r.tier);
            chips(g, r, 4);
            eu = ticks = 0;
            while (g.finished < 4 && ticks < 200_000 && (ticks < 60 || g.job != null)) step(level);
            double power = g.amps() * (double) g.volts(), time = ticks / 4.0, theirs = r.best / power;
            String line = String.format("%s: core %d x%d: %.1f ticks, %.4g EU; GregTech's with every bonus on the same power %.1f ticks, %.4g EU (plain %.4g)", r.out[0].getDisplayName(), r.tier, level + 1, time, eu / 4, theirs, r.best, r.plain);
            SelfTest.log("RIVAL Runelight Chipworks " + line);
            int got = 0, want = 4 * r.out[0].stackSize;
            for (int i = 0; i < 40; i++) {
                got += take(g, r.out[0]);
                step(level);
            }
            String left = "";
            for (FluidStack f : g.fluidIn) if (f != null) left += f.amount + " " + f.getLocalizedName();
            if (!DrawerWork.parts(g).hasNoTags()) left += DrawerWork.parts(g);
            if (g.finished != 4 || eu / 4 > r.best * .51 || time * 4 > Math.ceil(4 * theirs / (level == 0 ? 2 : 8)) + 1 || got < want || got > want * (level == 0 ? 1 : 2) || !left.isEmpty())
                s += line + " " + got + " of " + want + " left " + left + " status " + g.status + "/" + g.why + "; ";
        }
        check(s.isEmpty(), "Runelight Chipworks: every circuit whole, for half the EU GregTech's takes at its best and twice as fast on the same power (" + (s.length() > 900 ? s.substring(0, 900) : s) + ")");
        check(nanos / 1000.0 / steps < 50, String.format("Runelight Chipworks: %.2f us a tick", nanos / 1000.0 / steps));

        // A big order, on magic: one in ten twice
        ChipWork.Row small = null, big = null;
        for (ChipWork.Row r : rows) {
            if (small == null && r.out[0].stackSize == 1 && r.in.size() <= 9) small = r;
            if (big == null || r.in.size() > big.in.size()) big = r;
        }
        double made = 0, runs = 0;
        nanos = steps = 0;
        for (int round = 0; round < 20; round++) {
            fresh(13);
            chips(g, small, 64);
            for (int i = 0; i < 4000 && (i < 40 || g.job != null || g.holding); i++) {
                step(3);
                made += take(g, small.out[0]);
            }
            runs += g.finished;
        }
        check(runs == 1280 && made > 1280 * 1.08 && made < 1280 * 1.12, "Runelight Chipworks: on magic one circuit in ten is made twice (" + made + " from " + runs + ")");
        check(nanos / 1000.0 / steps < 50, String.format("Runelight Chipworks: %.2f us a tick with 64 at once", nanos / 1000.0 / steps));

        // What it lets in, and what it gives back
        fresh(13);
        for (int i = 0; i < 4; i++) g.filter[i] = null;
        ItemStack part = big.in.values().iterator().next();
        ItemStack one = new ItemStack(part.getItem(), 1, part.getItemDamage());
        step(0);
        boolean shut = !g.valid(0, one) && g.why == TileSoloMachine.PICK;
        chips(g, big, 1);
        boolean open = g.valid(0, one) && !g.valid(0, new ItemStack(Items.redstone)) && DrawerWork.parts(g).func_150296_c().size() == big.in.size();
        String full = DrawerWork.name(one);
        int keep = DrawerWork.at(g).keeps(g.filter, full);
        DrawerWork.parts(g).setInteger(full, keep);
        boolean stops = !g.valid(0, one);
        check(shut && open && stops, "Runelight Chipworks: lets in the parts of what it was told to make and no others, up to its fill (" + shut + open + stops + ", " + big.in.size() + " kinds)");
        DrawerWork.parts(g).setInteger(full, part.stackSize);
        g.fluidIn[0] = null;
        step(0);
        String says = GrandWork.of(GrandKind.CHIPWORKS).note(g);
        check(g.job == null && says != null && says.startsWith("Lacks "), "Runelight Chipworks: says what is missing (" + says + ")");
        reload();
        g = (TileGrandMachine) m;
        long before = 0, after = 0;
        for (ItemStack i : big.in.values()) before += i.stackSize;
        for (Object o : DrawerWork.parts(g).func_150296_c()) after += DrawerWork.parts(g).getInteger((String) o);
        boolean kept = before == after;
        g.filter[0] = null;
        after = 0;
        for (int i = 0; i < 2000 && !DrawerWork.parts(g).hasNoTags(); i++) {
            step(0);
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (g.slots[k] != null) {
                after += g.slots[k].stackSize;
                g.slots[k] = null;
            }
        }
        check(kept && before == after, "Runelight Chipworks: the drawers outlast a reload, and an empty filter gives everything back (" + before + ", " + after + ")");
        ChipWork.Row high = big;
        fresh(high.tier - 1);
        chips(g, high, 1);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "Runelight Chipworks: too weak a core makes nothing");
    }

    // ---- the Stillpoint Forge -----------------------------------------------------------------------------------------------------

    private static final String STILL_IN = "vtstill_in", STILL_OUT = "vtstill_out";

    /** Parts and fluids for n, straight into its drawers, and so many nanites of the grade it asks for. */
    private void still(TileGrandMachine g, StillWork.Row r, int n, int nanites, int grade) {
        for (int i = 0; i < 4; i++) g.filter[i] = i == 0 ? r.out[0].copy() : null;
        for (ItemStack i : r.in.values()) DrawerWork.add(g, DrawerWork.PARTS, DrawerWork.name(i), i.stackSize * n);
        for (int i = 0; i < r.fluid.size(); i++) g.fluidIn[i] = new FluidStack(r.fluid.get(i), r.fluid.get(i).amount * n);
        if (nanites > 0) DrawerWork.add(g, StillWork.NANITES, nanite(grade), nanites);
    }

    private static String nanite(int grade) {
        for (gregtech.api.enums.NaniteTier t : gregtech.api.enums.NaniteTier.values()) if (t.tier == grade) return DrawerWork.name(t.getStack());
        return null;
    }

    private void still() {
        TileGrandMachine g = stand(GrandKind.STILLPOINT);
        StillWork w = (StillWork) DrawerWork.at(g);
        List<StillWork.Row> rows = StillWork.rows();
        // Every recipe of theirs is there, with all of its parts, its fluids as they come and its nanite steps
        Map<Fluid, GTRecipe> makes = new HashMap<>();
        for (GTRecipe q : tectech.recipe.TecTechRecipeMaps.condensateGeneratorRecipes.getAllRecipes()) makes.put(q.mFluidOutputs[0].getFluid(), q);
        String odd = "";
        int n = 0, kinds = 0, fluids = 0;
        double[] cold = new double[tectech.recipe.TecTechRecipeMaps.condensateAssemblingRecipes.getAllRecipes().size()];
        Map<StillWork.Row, GTRecipe> of = new java.util.IdentityHashMap<>();
        for (GTRecipe q : tectech.recipe.TecTechRecipeMaps.condensateAssemblingRecipes.getAllRecipes()) {
            StillWork.Row r = null;
            for (StillWork.Row o : rows) if (TileMachine.same(o.out[0], q.mOutputs[0]) && o.out[0].stackSize == q.mOutputs[0].stackSize && !of.containsKey(o)) r = o;
            if (r == null) {
                odd += "no " + name(q.mOutputs[0]) + "; ";
                continue;
            }
            of.put(r, q);
            n++;
            long want = 0, has = 0;
            for (ItemStack i : q.mInputs) if (i != null) want += i.stackSize;
            for (ItemStack i : r.in.values()) has += i.stackSize;
            if (want != has || r.ticks() != q.mDuration || r.eut != q.mEUt) odd += name(q.mOutputs[0]) + ": " + has + " of " + want + " parts, " + r.ticks() + " of " + q.mDuration + " ticks; ";
            FluidStack[] c = q.getMetadata(gregtech.api.util.GTRecipeConstants.CONDENSATE_INPUT);
            double eu = 0;
            for (FluidStack f : c) {
                GTRecipe k = makes.get(f.getFluid());
                boolean found = false;
                for (FluidStack x : r.fluid) found |= x.getFluid() == k.mFluidInputs[0].getFluid() && x.amount == f.amount;
                if (!found) odd += name(q.mOutputs[0]) + ": no " + k.mFluidInputs[0].getLocalizedName() + "; ";
                eu += f.amount / (double) k.mFluidOutputs[0].amount * k.mEUt * k.mDuration;
            }
            if (Math.abs(eu - r.stills) > eu * 1e-9) odd += name(q.mOutputs[0]) + ": " + r.stills + " EU of " + eu + "; ";
            kinds = Math.max(kinds, r.in.size());
            fluids = Math.max(fluids, r.fluid.size());
        }
        check(odd.isEmpty() && n > 100 && n == rows.size(), "Stillpoint Forge: all " + n + " recipes of the Bose-Einstein machines, up to " + kinds + " kinds of parts and " + fluids + " fluids (" + (odd.length() > 900 ? odd.substring(0, 900) : odd) + ")");

        // Against GregTech's with as many nanites of the right grades and the same power
        String bad = "";
        nanos = steps = 0;
        double least = 99, dearest = 0;
        for (StillWork.Row r : rows) for (int level = 0; level < 4; level += 3) {
            fresh(13);
            int sets = 16;
            for (ItemStack i : r.in.values()) if (i.stackSize > 100_000) sets = 1;
            for (FluidStack f : r.fluid) sets = Math.min(sets, 4_000_000 / f.amount);
            if (r.ticks() > 10_000_000) sets = 1;
            int nan = r.ticks() < 100_000 ? 256 : StillWork.SWARM;
            still(g, r, sets, nan, r.best);
            eu = ticks = 0;
            while (g.finished < sets && ticks < 600_000 && (ticks < 60 || g.job != null)) step(level);
            double power = g.amps() * (double) g.volts(), asm = r.ticks() / (double) nan;
            double theirEu = asm * r.eut + r.stills, theirs = Math.max(asm, theirEu / power) * sets;
            double fast = theirs / ticks, part = eu / sets / theirEu;
            if (level == 0) {
                least = Math.min(least, ticks > 40 ? fast : 99);
                dearest = Math.max(dearest, part);
            }
            int got = 0, want = sets * r.out[0].stackSize, time = ticks;
            for (int i = 0; i < 40; i++) {
                got += take(g, r.out[0]);
                step(level);
            }
            String left = "";
            for (FluidStack f : g.fluidIn) if (f != null) left += f.amount + " " + f.getLocalizedName();
            if (!DrawerWork.parts(g).hasNoTags()) left += DrawerWork.parts(g);
            if (StillWork.swarm(g, r.best) != nan) left += " nanites " + StillWork.swarm(g, r.best);
            if (g.finished != sets || time > Math.ceil(theirs / (level == 0 ? 2 : 8) * 1.01) + 2 || part > .51 || got < want || got > want * (level == 0 ? 1 : 2) || !left.isEmpty())
                bad += String.format("%s x%d, %d sets, %d nanites: %d ticks of %.1f, %.3f of the EU, %d of %d, left %s, %d/%d; ", name(r.out[0]), level + 1, sets, nan, time, theirs, part, got, want, left, g.status, g.why);
        }
        check(bad.isEmpty(), String.format("Stillpoint Forge: every recipe whole, at least %.2f times as fast and at most %.3f of the EU with the same nanites and power (%s)", least, dearest, bad.length() > 1200 ? bad.substring(0, 1200) : bad));
        check(nanos / 1000.0 / steps < 50, String.format("Stillpoint Forge: %.2f us a tick", nanos / 1000.0 / steps));

        fresh(13);
        double held = g.euCap();
        g.energyHatches = 2;
        check(g.amps() == 768 && g.euCap() == 3 * held && held >= 8.0 * 4 * 256 * g.volts(), "Stillpoint Forge: 256 A, and 256 more for each energy hatch (" + g.amps() + ")");
        g.energyHatches = 0;

        // What it lacks, and which nanites will do
        StillWork.Row fine = null, circuit = null, chips = null;
        for (StillWork.Row r : rows) {
            if (r.best >= 4 && r.best < 9 && r.ticks() <= 6000 && fine == null) fine = r;
            for (ItemStack i : r.in.values()) {
                if (i.stackSize == 33_554_432) chips = r;
                if (circuit == null && i.getDisplayName().startsWith("Any ")) circuit = r;
            }
        }
        fresh(13);
        still(g, fine, 1, 64, fine.best - 1);
        step(0);
        String says = w.note(g);
        boolean waits = g.job == null && g.why == TileSoloMachine.LACKS && says != null && says.startsWith("Lacks ") && says.contains("or better");
        DrawerWork.add(g, StillWork.NANITES, nanite(fine.best + 1), 1);
        step(0);
        check(waits && g.job != null, "Stillpoint Forge: waits for nanites good enough, and better ones do too (" + says + ")");

        // More nanites join a long job
        double one = g.job.total;
        for (int i = 0; i < 20; i++) step(0);
        double at = g.job.done / g.job.total;
        ItemStack more = DrawerWork.stack(nanite(fine.best), 63);
        g.slots[0] = more;
        for (int i = 0; i < 5; i++) step(0);
        double now = g.job == null ? 1 : g.job.done / g.job.total;
        check(g.slots[0] == null && g.job != null && g.job.total < one / 2 && now >= at && now < at + 10 / g.job.total, "Stillpoint Forge: nanites added in the middle speed up the job (" + one + " ticks, then " + (g.job == null ? 0 : g.job.total) + "; " + at + ", " + now + ")");
        reload();
        g = (TileGrandMachine) m;
        long nan = StillWork.swarm(g, 1);
        while (g.finished < 1 && ticks < 40_000) step(0);
        check(nan == 128 && StillWork.swarm(g, 1) == 128 && g.finished == 1, "Stillpoint Forge: a reload in the middle loses nothing, and the nanites are not used up (" + nan + ")");
        g.filter[0] = null;
        int back = 0;
        for (int i = 0; i < 200; i++) {
            step(0);
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (g.slots[k] != null) {
                if (StillWork.grade(DrawerWork.name(g.slots[k])) > 0) back += g.slots[k].stackSize;
                g.slots[k] = null;
            }
        }
        check(back == 128 && g.own.hasNoTags(), "Stillpoint Forge: with nothing under Make the nanites come back (" + back + ", " + g.own + ")");

        // Any circuit of a tier
        fresh(13);
        g.filter[0] = circuit.out[0].copy();
        String any = "", no = "";
        int same = 0;
        for (ItemStack i : circuit.in.values()) if (i.getDisplayName().startsWith("Any ")) {
            any = i.getDisplayName();
            for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(i)) for (ItemStack o : net.minecraftforge.oredict.OreDictionary.getOres(net.minecraftforge.oredict.OreDictionary.getOreName(id))) {
                if (o.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) continue;
                if (g.valid(0, new ItemStack(o.getItem(), 1, o.getItemDamage()))) same++;
                else no += name(o) + ", ";
            }
        }
        check(same > 1 && no.isEmpty(), "Stillpoint Forge: " + any + " may be any of " + same + " (" + no + ")");

        // 33 million chips from a barrel, and back
        World world = t.world;
        int x = g.xCoord + 8, z = g.zCoord + 12;
        String key = null, sc = String.valueOf(com.valier.tweaks.pipe.TeamScope.of(SoloSelfTest.OWNER));
        ItemStack chip = null;
        for (Map.Entry<String, ItemStack> e : chips.in.entrySet()) if (e.getValue().stackSize == 33_554_432) {
            key = e.getKey();
            chip = new ItemStack(e.getValue().getItem(), 1, e.getValue().getItemDamage());
        }
        String err = "";
        serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
        boolean mine = u.getPlayer(SoloSelfTest.OWNER) == null;
        if (mine) u.players.put(SoloSelfTest.OWNER, new serverutils.lib.data.ForgePlayer(u, SoloSelfTest.OWNER, "vtlate"));
        com.valier.tweaks.storage.ChannelRig.clear("vtstill_");
        for (int i = 0; i < 20; i++) { // two million in each
            String a = com.valier.tweaks.storage.ChannelRig.items(world, x + i % 5, t.y + i / 5, z, SoloSelfTest.OWNER, STILL_IN, chip, 2_000_000),
                b = com.valier.tweaks.storage.ChannelRig.items(world, x + i % 5, t.y + i / 5, z + 1, SoloSelfTest.OWNER, STILL_OUT, i == 0 ? chip : null, 1);
            if (a != null) err += a;
            if (b != null) err += b;
        }
        fresh(13);
        g.filter[0] = chips.out[0].copy();
        g.setTag(TileRecipeMachine.TAG_IN, STILL_IN);
        for (int i = 0; i < 60; i++) step(0);
        long in = w.stock(g).getOrDefault(key, 0L), left = com.valier.tweaks.storage.ChannelRig.items(sc, STILL_IN);
        check(in == 40_000_000 && left == 0, "Stillpoint Forge: 40 million chips go from a barrel to the drawers in three seconds (" + in + ", " + left + " left, " + err + ")");
        g.setTag(TileRecipeMachine.TAG_IN, "");
        g.filter[0] = null;
        g.setTag(TileRecipeMachine.TAG_OUT, STILL_OUT);
        for (int i = 0; i < 60; i++) step(0);
        long out = com.valier.tweaks.storage.ChannelRig.items(sc, STILL_OUT);
        check(out == 40_000_001 && DrawerWork.parts(g).hasNoTags(), "Stillpoint Forge: and back to a barrel at once (" + out + ")");
        g.setTag(TileRecipeMachine.TAG_OUT, "");
        // Broken with millions inside
        DrawerWork.add(g, DrawerWork.PARTS, DrawerWork.name(chip), 33_554_432);
        DrawerWork.add(g, StillWork.NANITES, nanite(3), 100);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB.getBoundingBox(g.xCoord - 3, g.yCoord - 3, g.zCoord - 3, g.xCoord + 4, g.yCoord + 4, g.zCoord + 4);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) ((net.minecraft.entity.item.EntityItem) o).setDead();
        world.updateEntities();
        DrawerWork.broken(g, DrawerWork.PARTS, StillWork.NANITES);
        long chipsIn = 0, drops = 0, loose = 0;
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) {
            net.minecraft.entity.item.EntityItem e = (net.minecraft.entity.item.EntityItem) o;
            ItemStack s = e.getEntityItem();
            drops++;
            if (s.getItem() == Item.getItemFromBlock(com.valier.tweaks.ModBlocks.barrel)) {
                NBTTagCompound store = s.getTagCompound().getCompoundTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG).getCompoundTag("Store");
                chipsIn += TileMachine.same(ItemStack.loadItemStackFromNBT(store.getCompoundTag("Item")), chip) ? store.getLong("Amount") : 0;
            } else if (StillWork.grade(DrawerWork.name(s)) == 3) loose += s.stackSize;
            e.setDead();
        }
        com.valier.tweaks.storage.ChannelRig.clear("vtstill_");
        for (int i = 0; i < 40; i++) world.setBlockToAir(x + i % 5, t.y + i / 5 % 4, z + i / 20);
        if (mine) u.players.remove(SoloSelfTest.OWNER);
        check(chipsIn == 33_554_432 && loose == 100 && drops <= 4 && !g.own.hasKey(DrawerWork.PARTS), "Stillpoint Forge: broken, 33 million chips drop in one barrel (" + chipsIn + ", " + loose + ", " + drops + " drops)");
    }

    // ---- the Starward Dock --------------------------------------------------------------------------------------------------------

    /** Its tray and outlets emptied into this. */
    private static void clear(TileGrandMachine g, java.util.Map<String, Double> got) {
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (g.slots[i] != null) {
            got.merge(DrawerWork.name(g.slots[i]), (double) g.slots[i].stackSize, Double::sum);
            g.slots[i] = null;
        }
        NBTTagCompound haul = g.own.getCompoundTag(DockWork.HAUL);
        for (Object k : haul.func_150296_c()) got.merge((String) k, (double) haul.getInteger((String) k), Double::sum);
        g.own.removeTag(DockWork.HAUL);
        for (int i = 0; i < g.fluidOut.length; i++) if (g.fluidOut[i] != null) {
            got.merge(g.fluidOut[i].getFluid().getName(), (double) g.fluidOut[i].amount, Double::sum);
            g.fluidOut[i] = null;
        }
        g.changed = true;
    }

    private static void kit(TileGrandMachine g, DockWork.Rock r, int flights) {
        for (int i = 0; i < r.kit.length; i++) DrawerWork.add(g, DrawerWork.PARTS, r.kit[i], r.use[i] == 0 ? 1 : Math.max(1, r.use[i] / 2) * flights);
    }

    private void dock() {
        TileGrandMachine g = stand(GrandKind.STARDOCK);
        DockWork w = (DockWork) DrawerWork.at(g);
        java.util.Map<String, Double> got = new java.util.HashMap<>();

        // Everything built in space, at every core that can, against the best module GregTech has for that voltage
        int n = 0, runs = 0, locked = 0;
        for (GTRecipe q : gtnhintergalactic.recipe.IGRecipeMaps.spaceAssemblerRecipes.getAllRecipes()) if (q.mEnabled && !q.mFakeRecipe) n++;
        List<DockWork.Row> rows = DockWork.rows();
        String bad = "";
        double least = 99, dearest = 0;
        nanos = steps = 0;
        for (DockWork.Row r : rows) {
            String project = r.project;
            if (project != null) locked++;
            for (int tier = r.tier; tier <= 13; tier++) {
                fresh(tier);
                g.filter[0] = r.out[0].copy();
                if (project != null) {
                    r.project = project;
                    for (ItemStack i : r.in.values()) DrawerWork.add(g, DrawerWork.PARTS, DrawerWork.name(i), i.stackSize);
                    if (tier == r.tier && w.lacks(g, r) == null) bad += name(r.out[0]) + " needs no project; ";
                    r.project = null;
                    g.own = new NBTTagCompound();
                }
                int sets = 64;
                for (ItemStack i : r.in.values()) sets = Math.min(sets, 1_000_000_000 / i.stackSize);
                for (FluidStack f : r.fluid) sets = Math.min(sets, 1_000_000_000 / f.amount);
                for (ItemStack i : r.in.values()) DrawerWork.add(g, DrawerWork.PARTS, DrawerWork.name(i), i.stackSize * sets);
                for (int i = 0; i < r.fluid.size(); i++) g.fluidIn[i] = new FluidStack(r.fluid.get(i), r.fluid.get(i).amount * sets);
                got.clear();
                eu = ticks = 0;
                for (int idle = 0; g.finished < sets && ticks < 60_000 && idle < 60;) {
                    step(0);
                    clear(g, got);
                    idle = g.job == null ? idle + 1 : 0;
                }
                int spent = ticks;
                for (int i = 0; i < 60; i++) { // what waits in it follows
                    step(0);
                    clear(g, got);
                }
                ticks = spent;
                int module = tier < 11 ? 1 : tier < 13 ? 2 : 3, par = module == 1 ? 4 : module == 2 ? 16 : 64, eut = 0, time = 0;
                double speed = module == 1 ? 1 : module == 2 ? 2 / 3.0 : .5;
                for (GTRecipe q : gtnhintergalactic.recipe.IGRecipeMaps.spaceAssemblerRecipes.getAllRecipes()) if (TileMachine.same(q.mOutputs[0], r.out[0]) && Math.abs((double) q.mEUt * q.mDuration - r.eu) < 1) {
                    eut = q.mEUt;
                    time = q.mDuration;
                }
                double each = eut * speed * time, left = Math.max(1, time * speed);
                for (double v = eut * 4.0; v <= ItemVoltageCore.volts(module == 1 ? 9 : module == 2 ? 11 : 13) && left >= 2; v *= 4) {
                    left /= 2;
                    each *= 2;
                }
                double theirs = left * Math.ceil(sets / (double) par), fast = theirs / Math.max(2, ticks - 1), part = eu / sets / each;
                least = Math.min(least, ticks > 20 ? fast : 99);
                dearest = Math.max(dearest, part);
                double out = got.getOrDefault(DrawerWork.name(r.out[0]), 0.0);
                if (g.finished != sets || out != (double) sets * r.out[0].stackSize || part > .51 || theirs > 40 && fast < 2 || !DrawerWork.parts(g).hasNoTags())
                    bad += String.format("%s at %d: %d ticks of %.1f, %.3f of the EU, %.0f of %d sets, %d/%d; ", name(r.out[0]), tier, ticks, theirs, part, out, sets, g.status, g.why);
                runs++;
            }
            r.project = project;
        }
        check(bad.isEmpty() && n > 10 && n == rows.size(), String.format("Starward Dock: all %d recipes of the Space Assembler (%d behind a space project), %d runs: at least %.2f times as fast and at most %.3f of the EU (%s)",
            n, locked, runs, least, dearest, bad.length() > 1200 ? bad.substring(0, 1200) : bad));

        // Every fluid at every core
        bad = "";
        for (int tier = 9; tier <= 13; tier++) for (java.util.Map.Entry<net.minecraftforge.fluids.Fluid, Integer> f : DockWork.wells().entrySet()) for (int level = 0; level < 4; level += 3) {
            fresh(tier);
            g.filter[0] = gregtech.api.util.GTUtility.getFluidDisplayStack(new FluidStack(f.getKey(), 1), false);
            if (DockWork.well(g.filter[0]) != f.getKey() || !w.makes(g.filter[0])) bad += f.getKey().getName() + " isn't known under Make; ";
            got.clear();
            step(level);
            eu = ticks = 0;
            for (int i = 0; i < 240; i++) {
                step(level);
                clear(g, got);
            }
            double rate = got.getOrDefault(f.getKey().getName(), 0.0) / ticks, theirs = (tier == 9 ? 4 : tier == 13 ? 256 : 16) * (double) f.getValue() / 20, load = eu / ticks / (theirs * 20 / f.getValue() * gregtech.api.enums.GTValues.VP[9]) / (rate / theirs);
            // The last load is still on its way; and more than two billion a load can't wait in it
            rate *= 240 / 220.0;
            if (rate < (Math.min(theirs * 20, 512e6) / 20) * (level == 0 ? 1.95 : 7) || level == 0 && (rate > theirs * 8.8 || load > .56)) bad += String.format("%s at %d x%d: %.2f of theirs for %.2f of the EU; ", f.getKey().getName(), tier, level + 1, rate / theirs, load);
        }
        check(bad.isEmpty() && DockWork.wells().size() > 30, "Starward Dock: all " + DockWork.wells().size() + " fluids of the Pumping module, at least twice as fast for half the EU, eight times on magic (" + (bad.length() > 1200 ? bad.substring(0, 1200) : bad) + ")");

        // Every asteroid with every drone
        bad = "";
        List<DockWork.Rock> rocks = DockWork.rocks();
        int[] uses = new int[5];
        try {
            String[] names = { "HELIUM", "BISMUTH", "RADON", "TECHNETIUM", "PLUTONIUM241" };
            for (int i = 0; i < 5; i++) {
                java.lang.reflect.Field f = gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleMiner.class.getDeclaredField("PLASMA_" + names[i] + "_USAGE");
                f.setAccessible(true);
                uses[i] = f.getInt(null);
            }
        } catch (ReflectiveOperationException e) {
            bad += e;
        }
        if (!java.util.Arrays.equals(uses, DockWork.PLASMA)) bad += "plasma " + java.util.Arrays.toString(uses);
        least = 99;
        dearest = 0;
        int flown = 0;
        for (DockWork.Rock r : rocks) for (int gas = 0; gas <= 5; gas += 5) {
            int tier = Math.max(r.tier, r.id % 6 + 8);
            fresh(tier);
            g.filter[0] = r.ore[0].copy();
            // It would take a better asteroid with the same drone: that one is what is measured
            kit(g, r, 64);
            if (gas > 0) g.fluidIn[0] = new FluidStack(DockWork.plasma(gas), DockWork.PLASMA[gas - 1] * 64);
            got.clear();
            step(0);
            if (g.job == null || !g.job.extra.hasKey("Rock")) {
                bad += r.name + " with drone " + r.drone + ": no flight, " + w.note(g) + "; ";
                continue;
            }
            DockWork.Rock to = null;
            for (DockWork.Rock o : rocks) if (o.name.equals(g.job.extra.getString("Rock")) && o.drone == r.drone) to = o;
            eu = 0;
            ticks = 0;
            int flights = 0, idle = 0;
            while (ticks < 60_000 && flights < 64) {
                long before = g.finished;
                step(0);
                clear(g, got);
                flights += g.finished - before;
                idle = g.job == null ? idle + 1 : 0;
                if (idle > 20) break;
            }
            int par = tier == 8 ? 2 : tier == 9 ? 4 : 8, plasma = Math.max(1, gas);
            // GregTech's at overdrive 2, and at 1, whichever brings more
            double bonus = Math.min(.75, Math.pow(plasma / 6.0, 3)), mid = to.least + (to.most - to.least) * bonus, slow = 1 - .1 * (plasma - 1),
                theirs = par / to.ticks * Math.max(mid / slow, to.least / Math.max(.5, slow / 2)), stacks = 0;
            for (double v : got.values()) stacks += v;
            stacks /= to.ore[0].stackSize;
            double fast = stacks / Math.max(1, ticks) / theirs, part = eu / flights / (to.eu * Math.max(.5, slow / 2));
            least = Math.min(least, fast);
            dearest = Math.max(dearest, part);
            boolean drone = DrawerWork.parts(g).getInteger(r.kit[0]) == 1;
            double due = to.stacks(gas) * 64, luck = 2 * Math.sqrt(64 * to.ore.length) / to.ore[0].stackSize; // parts of an item come by chance: four deviations
            if (flights != 64 || !drone || fast < 1.9 * (1 - luck / due) || part > .52 || Math.abs(stacks - due) > due * .02 + 1 + luck || gas > 0 && g.fluidIn[0] != null)
                bad += String.format("%s, drone %d at %d, plasma %d: %d flights, %.1f of %.1f stacks, %.2f as fast, %.2f of the EU; ", to.name, r.drone, tier, gas, flights, stacks, due, fast, part);
            flown++;
        }
        check(bad.isEmpty() && rocks.size() > 100, String.format("Starward Dock: %d asteroids and drones, %d runs: at least %.2f times as many stacks as GregTech's at its best, at most %.2f of its cheapest EU for a flight, half the drill heads (%s)",
            rocks.size(), flown, least, dearest, bad.length() > 1200 ? bad.substring(0, 1200) : bad));
        check(nanos / 1000.0 / steps < 50, String.format("Starward Dock: %.2f us a tick", nanos / 1000.0 / steps));

        // On magic: the first ore as before, more of the others
        DockWork.Rock coal = rocks.get(0);
        double[] first = new double[2], rest = new double[2];
        for (int k = 0; k < 2; k++) {
            fresh(10);
            g.filter[0] = coal.ore[0].copy();
            kit(g, coal, 64);
            got.clear();
            g.finished = 0;
            for (int i = 0; i < 20_000 && g.finished < 64; i++) {
                step(k * 3);
                clear(g, got);
            }
            first[k] = got.getOrDefault(DrawerWork.name(coal.ore[0]), 0.0);
            for (double v : got.values()) rest[k] += v;
            rest[k] -= first[k];
        }
        check(first[0] > 0 && Math.abs(first[1] / first[0] - 1) < .02 && rest[1] > rest[0] * 1.1, "Starward Dock: on x4 the drones bring more of the other ores (" + java.util.Arrays.toString(first) + ", " + java.util.Arrays.toString(rest) + ")");

        // A reload in flight and with a load that waits; three wishes take turns; the drones come back
        fresh(13);
        g.filter[0] = coal.ore[0].copy();
        kit(g, coal, 16);
        step(0);
        boolean flying = g.job != null && w.note(g) != null && w.note(g).contains("flights to a");
        for (int i = 0; i < 5; i++) step(0);
        reload();
        g = (TileGrandMachine) m;
        got.clear();
        for (int i = 0; i < 4000 && g.job != null; i++) step(0);
        int waits = 0;
        for (Object k : g.own.getCompoundTag(DockWork.HAUL).func_150296_c()) waits += g.own.getCompoundTag(DockWork.HAUL).getInteger((String) k);
        reload();
        g = (TileGrandMachine) m;
        clear(g, got);
        double all = 0;
        for (double v : got.values()) all += v;
        double due = coal.stacks(0) * 16 * coal.ore[0].stackSize;
        check(flying && waits > 1000 && Math.abs(all - due) < 8, "Starward Dock: reloads in flight and with a load that waits lose nothing (" + all + " of " + due + ", " + waits + " waited)");
        fresh(13);
        g.filter[0] = coal.ore[0].copy();
        g.filter[1] = gregtech.api.util.GTUtility.getFluidDisplayStack(new FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, 1), false);
        g.filter[2] = gregtech.api.enums.Materials.Helium3.getCells(1);
        kit(g, coal, 1000);
        got.clear();
        for (int i = 0; i < 400; i++) {
            step(0);
            clear(g, got);
        }
        check(got.getOrDefault("lava", 0.0) > 0 && got.size() >= 5 && got.keySet()
            .stream()
            .filter(k -> !k.contains("@"))
            .count() == 2, "Starward Dock: an ore, lava and a cell of helium-3 under Make take turns (" + got + ")");
        java.util.Arrays.fill(g.filter, null);
        got.clear();
        for (int i = 0; i < 1500; i++) {
            step(0);
            clear(g, got);
        }
        check(got.getOrDefault(coal.kit[0], 0.0) == 1 && DrawerWork.parts(g).hasNoTags(), "Starward Dock: with nothing under Make the drone and the drill heads come back (" + DrawerWork.parts(g) + ")");
        fresh(9);
        g.filter[0] = coal.ore[0].copy();
        step(0);
        String says = w.note(g);
        fresh(8);
        g.filter[0] = gregtech.api.enums.Materials.Helium3.getCells(1);
        step(0);
        check(says != null && says.startsWith("Lacks 1 ") && String.valueOf(w.note(g)).contains("UHV"), "Starward Dock: says what it lacks (" + says + "; " + w.note(g) + ")");
    }

    // ---- the Eclipse Matrix ----------------------------------------------------------------------------------------------------

    /** GregTech's own: its EU a second to hold and to work with so much, and what it gains on average, from its own code. */
    private static double[] forge(long held, int[] grade) {
        try {
            Class<?> k = goodgenerator.blocks.tileEntity.AntimatterForge.class;
            Object f = new goodgenerator.blocks.tileEntity.AntimatterForge("test");
            java.lang.reflect.Field q = k.getDeclaredField("modifiers");
            q.setAccessible(true);
            float[] by = { -.1F, -.05F, .05F, .05F }, mod = (float[]) q.get(f);
            for (int i = 0; i < 4; i++) mod[i] = by[i] * grade[i];
            java.lang.reflect.Method hold = k.getDeclaredMethod("calculateEnergyContainmentCost", long.class), work = k.getDeclaredMethod("calculateEnergyCost", long.class);
            hold.setAccessible(true);
            work.setAccessible(true);
            double eu = 20.0 * (Long) hold.invoke(f, held) + (Long) work.invoke(f, held);
            // sixteen hatches, each its own throw of the dice, over and over
            java.util.Random r = new java.util.Random(7);
            double coeff = Math.pow(held, .5 + mod[2]), sum = 0;
            for (int n = 0; n < 200_000; n++) for (int i = 0; i < 16; i++) sum += Math.ceil((r.nextGaussian() + .2F + mod[3]) * (coeff / 16));
            return new double[] { eu, sum / 200_000 };
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** GregTech's forge with every upgrade it can have before the one after this: its lanes, kelvin and voltage. */
    private static double[] godforge(int rank, int kind, CrownWork.Row r) {
        tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade[] u = tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade.VALUES;
        tectech.thing.metaTileEntity.multi.godforge.util.ForgeOfGodsData d = new tectech.thing.metaTileEntity.multi.godforge.util.ForgeOfGodsData();
        for (tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade q : u) if (CrownWork.upgrades(rank).contains(q)) d.getUpgrades().unlockUpgrade(q);
        d.setSelectedFuelType(1); // stellar plasma
        d.setRingAmount(rank < 5 ? 1 : rank < 7 ? 2 : 3);
        int fuel = tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateMaxFuelFactor(d);
        d.setFuelConsumptionFactor(fuel);
        d.setMaxBatteryCharge(100);
        d.setInternalBattery(50);
        tectech.thing.metaTileEntity.multi.godforge.MTEBaseModule m = kind == CrownWork.SMELT ? new tectech.thing.metaTileEntity.multi.godforge.MTESmeltingModule("vt")
            : kind == CrownWork.MELT ? new tectech.thing.metaTileEntity.multi.godforge.MTEMoltenModule("vt") : kind == CrownWork.PLASMA ? new tectech.thing.metaTileEntity.multi.godforge.MTEPlasmaModule("vt")
                : new tectech.thing.metaTileEntity.multi.godforge.MTEExoticModule("vt");
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateMaxHeatForModules(m, d, fuel);
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateMaxParallelForModules(m, d, fuel);
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateSpeedBonusForModules(m, d);
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateEnergyDiscountForModules(m, d);
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.calculateProcessingVoltageForModules(m, d, fuel);
        tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath.setMiscModuleParameters(m, d);
        boolean hot = kind == CrownWork.SMELT || kind == CrownWork.MELT;
        gregtech.api.util.OverclockCalculator c = new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.eut).setDuration(r.ticks).setParallel(m.getCalculatedMaxParallel()).setEUt(m.getProcessingVoltage()).setAmperage(Integer.MAX_VALUE).setAmperageOC(false)
            .setDurationModifier(m.getSpeedBonus()).setEUtDiscount(m.getEnergyDiscount()).setDurationDecreasePerOC(m.getOverclockTimeFactor());
        if (hot) c.setRecipeHeat(r.heat).setHeatOC(true).setHeatDiscount(true).setMachineHeat(Math.max(r.heat, m.getHeatForOC())).setHeatDiscountMultiplier(m.getHeatEnergyDiscount());
        double n = Math.min(Integer.MAX_VALUE, m.getCalculatedMaxParallel() * c.calculateMultiplierUnderOneTick()); // as its ParallelHelper does
        c.calculate();
        double ticks = c.getDuration() * m.getCalculatedMaxParallel() / n;
        return new double[] { m.getCalculatedMaxParallel(), m.getHeat(), m.getProcessingVoltage(), ticks, c.getConsumption() * (double) c.getDuration() / n, d.getUpgrades().getTotalActiveUpgrades(), fuel };
    }

    private static void offer(TileGrandMachine g, int rank) {
        g.own.removeTag(CrownWork.OFFER);
        if (rank > 0) for (Map.Entry<String, Integer> e : CrownWork.offers().get(rank - 1).entrySet()) DrawerWork.add(g, CrownWork.OFFER, e.getKey(), e.getValue());
    }

    private static ItemStack cell(Fluid f) {
        return gregtech.api.util.GTUtility.getFluidDisplayStack(f);
    }

    // ---- 2.26.0: the halls of light ----------------------------------------------------------------------------------------

    /** A second of it into a cable that takes all, plain or on magic: EU a tick. */
    private double flow(int level, Sink out) {
        for (int i = 0; i < 25; i++) lit(level);
        out.got = out.most = 0;
        for (int i = 0; i < 40; i++) lit(level);
        return out.got / 40.0;
    }

    private void lit(int level) {
        m.overclock = level;
        if (level > 0) m.charge = 100_000;
        time();
    }

    private static thaumcraft.api.aspects.Aspect of(String a) {
        return thaumcraft.api.aspects.Aspect.getAspect(a);
    }

    private void leyheart() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.LEYHEART);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.LEYHEART);
        Sink out = sink(g, 1 << 20);
        StringBuilder l = new StringBuilder();
        for (String a : new String[] { "ignis", "aer", "potentia", "praecantatio", "electrum", "terra", "auram" }) l.append(a).append(" ").append(LeyWork.theirs(a)).append(" -> ").append(LeyWork.essentia(a)).append(", ");
        SelfTest.log("Leyheart EU of an essentia (GregTech's -> ours): " + l);

        // The rate at each voltage, and what an essentia gives
        fresh(3);
        g.addEssentia("ignis", 1000);
        flow(0, out); // the first look costs more
        String bad = "";
        for (int tier : new int[] { 3, 5, 8 }) for (int level = 0; level < 4; level += 3) {
            fresh(tier);
            g.essentia.clear();
            for (int i = 0; i < 25; i++) lit(level);
            int put = g.addEssentia("ignis", 500_000), had = g.essentiaHeld();
            double held = g.own.getDouble(LeyWork.STORE);
            nanos = steps = 0;
            double rate = flow(level, out);
            double want = g.volts() * 16.0 * (1 + level);
            SelfTest.log(String.format("RIVAL Leyheart tier %d x%d: %,.0f EU/t at %d A of %d V; %.2f us a tick", tier, level + 1, rate, out.most, out.volts, nanos / 1000.0 / steps));
            if (put != 500_000 || had != 500_000 || Math.abs(rate / want - 1) > .001 || out.most != 16 * (1 + level) || nanos / 1000.0 / steps > 25) bad += tier + " x" + level + ": " + rate + " of " + want + ", put " + put + ", " + out.most + " A; ";
        }
        check(bad.isEmpty(), "Leyheart: 16 A of its core's voltage, 64 A on magic (" + bad + ")");
        bad = "";
        for (String a : new String[] { "ignis", "potentia", "terra" }) for (int level = 0; level < 4; level += 3) {
            fresh(3);
            g.essentia.clear();
            for (int i = 0; i < 25; i++) lit(level);
            g.addEssentia(a, 100);
            out.got = 0;
            for (int i = 0; i < 4000 && (i < 40 || g.status == TileRecipeMachine.RUNNING); i++) {
                lit(level);
                if (i == 30) reload();
            }
            double eu = (out.got + g.own.getDouble(LeyWork.STORE) * (1 + level)) / (1 + level), due = 100.0 * LeyWork.theirs(a) * 2;
            SelfTest.log(String.format("RIVAL Leyheart 100 %s x%d: %,.0f EU before magic's share, GregTech's absorber %,.0f; held after %d", a, level + 1, eu, due / 2, g.essentiaHeld()));
            if (Math.abs(eu / due - 1) > .001 || g.essentiaHeld() != 0) bad += a + " x" + level + " " + eu + " of " + due + "; ";
        }
        check(bad.isEmpty(), "Leyheart: twice the EU of an essentia that GregTech's absorber gets, through a reload, none lost (" + bad + ")");

        // It takes any kind up to its hold, and gives none back to tubes
        fresh(3);
            g.essentia.clear();
        for (int i = 0; i < 25; i++) time();
        out.amps = 0;
        int took = g.addEssentia("vitreus", 900_000) + g.addEssentia("tenebrae", 900_000);
        for (int i = 0; i < 60; i++) time();
        double store = g.own.getDouble(LeyWork.STORE);
        int held = g.essentiaHeld();
        for (int i = 0; i < 2000; i++) time();
        check(took == LeyWork.HOLD && g.thirst() == LeyWork.HOLD - held && g.givesEssentia() == null && g.status == TileRecipeMachine.FULL && g.own.getDouble(LeyWork.STORE) == store && held == g.essentiaHeld(),
            "Leyheart: any kind, up to " + took + "; nobody takes its EU, nothing is used (" + w.note(g) + ")");
        out.amps = 1 << 20;

        // From a barrel by tag, also a kind that is no magic fuel, and from a tube at any of its hatches
        fresh(3);
        g.essentia.clear();
        out.amps = 0;
        String err = com.valier.tweaks.storage.ChannelRig.essentia(t.world, g.xCoord + 9, g.yCoord, g.zCoord + 9, g.owner, "vtst-ley", "terra", 200);
        String scope = String.valueOf(com.valier.tweaks.pipe.TeamScope.of(g.owner));
        long in = com.valier.tweaks.storage.ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA, scope, "vtst-ley");
        g.setTag(TileSoloMachine.TAG_MAGIC, "vtst-ley");
        for (int i = 0; i < 60; i++) time();
        long kept = com.valier.tweaks.storage.ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA, scope, "vtst-ley");
        int came = g.essentiaHeld() + (int) Math.round(g.own.getDouble(LeyWork.STORE) / LeyWork.essentia("terra")), tubes = 0, asks = 0;
        g.setTag(TileSoloMachine.TAG_MAGIC, "");
        for (int a = -3; a <= 3; a++) for (int b = -7; b <= 7; b++) {
            net.minecraft.tileentity.TileEntity te = t.world.getTileEntity(g.xCoord + a, g.yCoord, g.zCoord + b);
            if (!(te instanceof thaumcraft.api.aspects.IEssentiaTransport) || te == g) continue;
            thaumcraft.api.aspects.IEssentiaTransport p = (thaumcraft.api.aspects.IEssentiaTransport) te;
            if (p.getSuctionAmount(ForgeDirection.DOWN) <= 0) continue;
            if (p.getSuctionType(ForgeDirection.DOWN) == null) asks++;
            tubes += p.addEssentia(of("vitreus"), 1, ForgeDirection.DOWN);
        }
        check(err == null && in == 200 && kept == 0 && came == in && tubes > 0 && tubes == asks, "Leyheart: " + came + " of " + in + " Terra by tag from a barrel, and any kind from tubes at " + tubes + " places");
        com.valier.tweaks.storage.ChannelRig.clear("vtst-ley");
        out.amps = 1 << 20;

        // Wireless
        java.util.UUID team = new java.util.UUID(0x5645L, 131), owner = g.owner;
        gregtech.common.misc.WirelessNetworkManager.strongCheckOrAddUser(team);
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        fresh(5);
        g.setMode(LeyWork.WIRELESS);
        for (int i = 0; i < 40; i++) time();
        boolean low = g.status == TileSoloMachine.BETTER_CORE;
        fresh(6);
        g.essentia.clear();
        g.owner = team;
        g.setMode(LeyWork.WIRELESS);
        g.addEssentia("potentia", 1_000_000);
        for (int i = 0; i < 25; i++) time();
        double before = gregtech.common.misc.WirelessNetworkManager.getUserEU(team).doubleValue();
        nanos = steps = 0;
        for (int i = 0; i < 400; i++) time();
        double got = gregtech.common.misc.WirelessNetworkManager.getUserEU(team).doubleValue() - before, due = 400.0 * 16 * g.volts();
        check(low && Math.abs(got / due - 1) < .001, String.format("Leyheart: from LuV to the wireless network (%,.0f of %,.0f EU, %.2f us a tick)", got, due, nanos / 1000.0 / steps));
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        g.owner = owner;
        g.setMode(0);
        fresh(3);
    }

    private void starwell() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.STARWELL);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.STARWELL);
        Sink out = sink(g, 1 << 20);
        World world = t.world;
        int dark = world.skylightSubtracted;
        float r = world.rainingStrength;
        try {
            String bad = "";
            for (int tier : new int[] { 3, 8 }) for (int state = 0; state < 4; state++) for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                world.skylightSubtracted = state < 2 ? 0 : 11;
                world.rainingStrength = world.prevRainingStrength = state % 2 == 0 ? 0 : 1;
                nanos = steps = 0;
                double rate = flow(level, out), want = g.volts() * 4.0 * (1 + level) * (state < 2 ? .5 : 1) * (state % 2 == 0 ? 1 : .5);
                if (tier == 3) SelfTest.log(String.format("RIVAL Starwell %s x%d: %,.0f EU/t (a GregTech solar panel of its voltage: %d by day, none in rain or at night); %.2f us a tick; %s", new String[] { "day", "day, rain", "night", "night, rain" }[state], level + 1, rate,
                    state == 0 ? g.volts() : 0, nanos / 1000.0 / steps, w.note(g)));
                if (Math.abs(rate / want - 1) > .01 || nanos / 1000.0 / steps > 25) bad += tier + "/" + state + " x" + level + ": " + rate + " of " + want + "; ";
            }
            check(bad.isEmpty(), "Starwell: 4 A of its core's voltage at night, half by day, half in rain, four times that on magic (" + bad + ")");
            ForgeDirection f = ForgeDirection.getOrientation(g.facing);
            fresh(3);
            world.setBlock(g.xCoord - 3 * f.offsetX, g.yCoord + 20, g.zCoord - 3 * f.offsetZ, Blocks.stone);
            boolean shut = flow(0, out) == 0 && w.note(g).equals("It sees no sky");
            world.setBlockToAir(g.xCoord - 3 * f.offsetX, g.yCoord + 20, g.zCoord - 3 * f.offsetZ);
            check(shut && flow(0, out) > 0, "Starwell: nothing under a roof, and again when it is open (" + w.note(g) + ")");
        } finally {
            world.skylightSubtracted = dark;
            world.rainingStrength = world.prevRainingStrength = r;
        }
    }

    private void maelstrom() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.MAELSTROM);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.MAELSTROM);
        Sink out = sink(g, 1 << 20);
        List<ItemStack> fuels = new ArrayList<>();
        StringBuilder l = new StringBuilder();
        String bad = "";
        for (GTRecipe r : gregtech.api.recipe.RecipeMaps.magicFuels.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mInputs.length != 1 || r.mInputs[0] == null) continue;
            ItemStack s = r.mInputs[0];
            long ours = LeyWork.solid(s);
            l.append(name(s)).append(" ").append(r.mSpecialValue * 1000L).append(" -> ").append(ours).append(", ");
            if (ours == 0) continue; // a full cell, or with data
            fuels.add(s);
            if (ours < r.mSpecialValue * 1000L) bad += name(s) + " " + ours + "; ";
        }
        SelfTest.log("Ember Maelstrom, EU cold (GregTech's magic energy converter -> ours): " + l);
        l.setLength(0);
        for (ItemStack s : new ItemStack[] { new ItemStack(net.minecraft.init.Items.blaze_powder), cpw.mods.fml.common.registry.GameRegistry.findItemStack("Thaumcraft", "ItemShard", 1), cpw.mods.fml.common.registry.GameRegistry.findItemStack("Thaumcraft", "ItemWispEssence", 1),
            cpw.mods.fml.common.registry.GameRegistry.findItemStack("Embers", "shard_ember", 1), cpw.mods.fml.common.registry.GameRegistry.findItemStack("embers", "crystal_ember", 1) }) if (s != null) l.append(name(s)).append(" ").append(LeyWork.solid(s)).append(", ");
        SelfTest.log("Ember Maelstrom, magic fuels: " + l);
        check(bad.isEmpty() && fuels.size() > 0 && LeyWork.solid(new ItemStack(Blocks.dirt)) == 0, "Ember Maelstrom: at least what GregTech's converter gets of each of its " + fuels.size() + " solid fuels, and twice that when it is hot (" + bad + ")");

        // It heats up in five minutes; what one stack gives, cold and hot
        bad = "";
        ItemStack fuel = new ItemStack(net.minecraft.init.Items.blaze_powder, 64);
        for (int hot = 0; hot < 2; hot++) for (int level = 0; level < 4; level += 3) {
            fresh(3);
            for (int i = 0; i < 25; i++) lit(level);
            g.own.setInteger(LeyWork.HEAT, hot * LeyWork.HOT);
            g.slots[0] = fuel.copy();
            out.got = 0;
            nanos = steps = 0;
            int n = 0;
            while (n < 6000 && (n < 21 || g.status == TileRecipeMachine.RUNNING)) {
                lit(level);
                if (n++ == 30) reload();
            }
            double eu = out.got / (1.0 + level) + g.own.getDouble(LeyWork.STORE), due = 64.0 * LeyWork.solid(fuel) * (1 + hot);
            SelfTest.log(String.format("RIVAL Ember Maelstrom 64 blaze powder, %s x%d: %,.0f EU in %d ticks, %d A; %.2f us a tick; %s", hot == 0 ? "cold" : "hot", level + 1, eu, n, out.most, nanos / 1000.0 / steps, w.note(g)));
            if (g.slots[0] != null || eu < due * .995 || eu > due * (hot == 0 ? 1.05 : 1.001) || nanos / 1000.0 / steps > 25) bad += hot + " x" + level + ": " + eu + " of " + due + "; ";
        }
        check(bad.isEmpty(), "Ember Maelstrom: burns a stack to the last EU, twice as much when it is hot, through a reload (" + bad + ")");
        fresh(3);
        for (int i = 0; i < LeyWork.HOT + 200; i++) {
            g.slots[0] = fuel.copy();
            time();
        }
        double full = LeyWork.heat(g);
        g.slots[0] = null;
        for (int i = 0; i < 4000; i++) time();
        check(full == 1 && LeyWork.heat(g) < .1 && g.canInsertItem(0, fuel, 1) && !g.canInsertItem(0, new ItemStack(Blocks.dirt), 1), "Ember Maelstrom: hot after five minutes, cools when the fire is out (" + LeyWork.heat(g) + "), takes only what burns");
        fresh(3);
    }

    private void pillar() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.PILLAR);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.PILLAR);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        double cx = g.xCoord + .5 - 3 * f.offsetX, cz = g.zCoord + .5 - 3 * f.offsetZ;
        net.minecraft.entity.player.EntityPlayerMP p = new net.minecraftforge.common.util.FakePlayer((net.minecraft.world.WorldServer) t.world, new com.mojang.authlib.GameProfile(new java.util.UUID(0x5645L, 134), "[ValierPillar]"));
        int[] asked = new int[2];
        java.util.function.BiPredicate<net.minecraft.entity.player.EntityPlayerMP, Integer> real = PillarWork.map;
        t.world.playerEntities.add(p);
        try {
            PillarWork.map = (q, reach) -> {
                asked[0]++;
                asked[1] = reach;
                return true;
            };
            GTRecipe r = null;
            for (GTRecipe q : gregtech.api.recipe.RecipeMaps.assemblylineVisualRecipes.getAllRecipes()) for (ItemStack s : q.mOutputs) if (TileMachine.same(s, PillarWork.donor())) r = q;
            SelfTest.log("Ascendant Pillar: " + PillarWork.donor().getDisplayName() + (r == null ? ", no assembly line recipe seen" : ", made at " + r.mEUt + " EU/t") + "; worlds at rank 8: " + worlds(8, p) + "; at rank 9: " + worlds(9, p));
            String bad = "";
            for (int tier : new int[] { 7, 8, 10 }) for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                g.eu = g.euCap();
                asked[0] = asked[1] = 0;
                p.setPosition(cx, g.yCoord + 1.1, cz);
                p.setSneaking(false);
                int n = 0;
                double top = 0, had = g.eu;
                while (n < 200 && asked[0] == 0) {
                    p.motionY = 0;
                    lit(level);
                    p.setPosition(cx, p.posY + p.motionY, cz);
                    top = Math.max(top, p.posY - g.yCoord);
                    n++;
                }
                double paid = had - g.eu, due = tier < 8 ? 0 : g.volts() * 40.0 / (1 + level);
                SelfTest.log(String.format("Ascendant Pillar tier %d x%d: the map after %d ticks at %.0f blocks up, rank %d, for %,.0f EU", tier, level + 1, n, top, asked[1], paid));
                if (tier < 8 ? asked[0] != 0 || !w.note(g).startsWith("UV") : asked[0] != 1 || asked[1] != (tier < 10 ? 8 : 9) || Math.abs(paid - due) > 1 || top < 25 || top > 80) bad += tier + " x" + level + ": " + asked[0] + "/" + asked[1] + ", " + paid + " of " + due + ", " + top + "; ";
                // Then down again, once, without a second map
                for (int i = 0; i < 400; i++) {
                    p.motionY = 0;
                    lit(level);
                    p.setPosition(cx, Math.max(g.yCoord + 1, p.posY + p.motionY), cz);
                }
                if (tier >= 8 && (asked[0] != 1 || p.posY > g.yCoord + 2)) bad += "not let down: " + asked[0] + ", " + (p.posY - g.yCoord) + "; ";
                p.setPosition(cx + 20, g.yCoord + 1, cz);
                for (int i = 0; i < 20; i++) lit(level);
            }
            check(bad.isEmpty(), "Ascendant Pillar: carries a player up, opens the map as far as its core reaches, charges one fare and lets them down softly (" + bad + ")");
            fresh(8);
            g.eu = 0;
            asked[0] = 0;
            p.setPosition(cx, g.yCoord + 1.1, cz);
            for (int i = 0; i < 100; i++) time();
            boolean poor = asked[0] == 0 && g.status == TileRecipeMachine.NO_POWER;
            g.eu = g.euCap();
            p.setSneaking(true);
            for (int i = 0; i < 100; i++) time();
            check(poor && asked[0] == 0 && g.euCap() >= 2 * PillarWork.fare(g), "Ascendant Pillar: stays dark without EU and leaves someone who sneaks on the ground (" + w.note(g) + ")");
            p.setPosition(cx + 20, g.yCoord + 1, cz);
            nanos = steps = 0;
            for (int i = 0; i < 4000; i++) time();
            check(nanos / 1000.0 / steps < 5, String.format("Ascendant Pillar: %.2f us a tick while nobody is in it", nanos / 1000.0 / steps));
        } finally {
            PillarWork.map = real;
            t.world.playerEntities.remove(p);
        }
    }

    private static String worlds(int reach, net.minecraft.entity.player.EntityPlayerMP p) {
        try {
            return new java.util.TreeSet<>(micdoodle8.mods.galacticraft.core.util.WorldUtil.getArrayOfPossibleDimensions(reach, p).keySet()).toString();
        } catch (Exception e) {
            return e.toString();
        }
    }

    private void starfall() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.STARFALL);
        StarfallWork w = (StarfallWork) DrawerWork.at(g);
        java.util.UUID me = new java.util.UUID(0x5645L, 135), owner = g.owner;
        String who = "ValierStar";
        net.minecraft.server.MinecraftServer.getServer().func_152358_ax().func_152649_a(new com.mojang.authlib.GameProfile(me, who));
        Map<String, StarfallWork.Star> stars = StarfallWork.stars();
        // How much more a pickaxe with Fortune III brings home of the ores in them
        String bad = "";
        double fortune = 0;
        for (Map.Entry<String, StarfallWork.Star> e : stars.entrySet()) {
            StarfallWork.Star s = e.getValue();
            double sum = 0;
            StringBuilder l = new StringBuilder();
            for (Map.Entry<String, Double> q : s.gives.entrySet()) {
                sum += q.getValue();
                if (l.length() < 160) l.append(String.format("%.0f %s, ", q.getValue(), name(DrawerWork.stack(q.getKey(), 1))));
            }
            SelfTest.log(String.format("RIVAL Starfall Altar %s: %,.0f ores for %,d LP (the ritual: %,d LP, %,.0f plain, %,.0f with every reagent), colour %06X: %s", name(DrawerWork.stack(e.getKey(), 1)), sum, s.cost, s.of.cost, s.plain, s.best, s.tint, l));
            if (sum < s.best * 2.49 || s.cost > s.of.cost * .5 + 1 || sum < s.plain * 2.5) bad += e.getKey() + "; ";
        }
        check(bad.isEmpty() && stars.size() == new java.util.HashSet<Object>(focuses()).size() && stars.size() > 5, "Starfall Altar: all " + stars.size() + " meteors, for half the life essence two and a half times the best ritual's ore (" + bad + ")");
        if (stars.isEmpty()) return;
        String key = null;
        for (Map.Entry<String, StarfallWork.Star> e : stars.entrySet()) if (key == null || e.getValue().cost < stars.get(key).cost) key = e.getKey();
        StarfallWork.Star s = stars.get(key);
        ItemStack focus = DrawerWork.stack(key, 1);
        double each = 0;
        for (double d : s.gives.values()) each += d;

        // Stars from the tank, plain and on magic, at two cores
        bad = "";
        for (int tier : new int[] { 5, 8 }) for (int level = 0; level < 4; level += 3) {
            fresh(tier);
            int many = 1 << tier - 5;
            DrawerWork.add(g, DrawerWork.PARTS, key, many * 3);
            g.fluidIn[0] = new FluidStack(StarfallWork.life(), (int) (s.cost * many * 3));
            g.changed = true;
            nanos = steps = 0;
            eu = magic = ticks = 0;
            long got = 0, most = 0;
            while (ticks < 9000 && (ticks < 40 || g.job != null || g.own.hasKey(StarfallWork.HAUL))) {
                step(level);
                if (g.job != null) most = Math.max(most, g.job.parallel);
                for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + g.outs(); i++) if (g.slots[i] != null) {
                    got += g.slots[i].stackSize;
                    g.slots[i] = null;
                    g.changed = true;
                }
                if (ticks == 50) reload();
            }
            double want = each * many * 3 * (level == 0 ? 1 : 1.5);
            SelfTest.log(String.format("RIVAL Starfall Altar tier %d x%d: %d stars, %d at once, in %d ticks: %,d ores of %,.0f, %,.0f EU, %.0f magic, %.2f us a tick", tier, level + 1, many * 3, most, ticks, got, want, eu, magic, nanos / 1000.0 / steps));
            if (most != many || Math.abs(got / want - 1) > .02 || g.fluidIn[0] != null || DrawerWork.parts(g).getInteger(key) != 0 || nanos / 1000.0 / steps > 60) bad += tier + " x" + level + ": " + got + " of " + want + ", " + most + " at once; ";
        }
        check(bad.isEmpty(), "Starfall Altar: each star's ore once, half as much again at x4, twice as many at once for each core, through a reload (" + bad + ")");

        // From its owner's network, and not more than there is
        fresh(5);
        g.owner = me;
        WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, (int) (s.cost + s.cost / 2));
        w.put(g, key, w.room(g, focus) > 5 ? 5 : 0);
        for (int i = 0; i < 60; i++) step(0);
        int left = WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.getCurrentEssence(who);
        boolean one = g.job != null && left == s.cost + s.cost / 2 - s.cost && g.star > 0 && g.tint == s.tint;
        for (int i = 0; i < 1200; i++) {
            step(0);
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + g.outs(); k++) g.slots[k] = null;
            g.changed = true;
        }
        String poor = w.note(g);
        check(one && DrawerWork.parts(g).getInteger(key) == 4 && WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.getCurrentEssence(who) == left && poor.startsWith("Lacks "), "Starfall Altar: life essence from its owner's network, once a star, and waits when there is too little (" + poor + ")");
        WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, 0);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing);
        t.world.setBlock(g.xCoord - 4 * f.offsetX, g.yCoord + 20, g.zCoord - 4 * f.offsetZ, Blocks.stone);
        g.fluidIn[0] = new FluidStack(StarfallWork.life(), 1_000_000);
        g.changed = true;
        for (int i = 0; i < 60; i++) step(0);
        boolean shut = g.job == null && w.note(g).equals("It sees no sky");
        t.world.setBlockToAir(g.xCoord - 4 * f.offsetX, g.yCoord + 20, g.zCoord - 4 * f.offsetZ);
        g.changed = true;
        for (int i = 0; i < 60; i++) step(0);
        check(shut && g.job != null, "Starfall Altar: not under a roof, and again when it is open");
        g.owner = owner;
        fresh(5);
    }

    // ---- 2.27.0 -------------------------------------------------------------------------------------------------------------------

    /** The Industrial Farm with the units that give it the most, always at its best climate: { times a bare one's harvest, its EU a tick }. */
    private static double[] fitted(int tier) {
        double[] best = new double[2];
        double base = com.gtnewhorizon.cropsnh.blocks.BlockSeedBed.getBaseEUt(tier), bonus = com.gtnewhorizon.cropsnh.blocks.BlockSeedBed.getHarvestRoundBonus(tier);
        int units = tier - 1;
        for (int fu = 0; fu <= 1; fu++) for (int ahu = 0; ahu <= 2; ahu++) for (int env = 0; env <= 2; env++) for (int over = 0; over <= (tier >= 7 ? 1 : 0); over++) {
            int gau = units - fu - ahu - env - over;
            if (gau < 0) continue;
            if (over > 0) gau = 0;
            double power = base * (1 + .5 * env + 1.25 * gau + .5 * fu + .5 * ahu), more = (1 + gau) * (1 + .5 * fu);
            for (double in = 64.0 * ItemVoltageCore.volts(tier); over > 0 && power * 4 <= in;) {
                power *= 4;
                more *= 2;
            }
            more *= (1 + bonus + .5 * fu) * (1 + .2 * ahu) / (1 + bonus);
            if (more > best[0]) best = new double[] { more, power };
        }
        return best;
    }

    private static com.gtnewhorizon.cropsnh.farming.SeedData sown(com.gtnewhorizon.cropsnh.api.ICropCard c) {
        return new com.gtnewhorizon.cropsnh.farming.SeedData(c, new com.gtnewhorizon.cropsnh.farming.SeedStats((byte) 10, (byte) 10, (byte) 10, true));
    }

    private static double sum(NBTTagCompound t) {
        double n = 0;
        for (Object k : t.func_150296_c()) n += t.getDouble((String) k);
        return n;
    }

    private long emptied() {
        long n = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
            n += m.slots[i].stackSize;
            m.slots[i] = null;
            m.changed = true;
        }
        return n;
    }

    private void water(boolean fed) {
        m.fluidIn[0] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, m.fluidCap());
        m.fluidIn[1] = null;
        if (fed) for (Fluid f : net.minecraftforge.fluids.FluidRegistry.getRegisteredFluids().values()) if (com.gtnewhorizon.cropsnh.farming.registries.FertilizerRegistry.instance.getPotency(f) != null) {
            m.fluidIn[1] = new FluidStack(f, m.fluidCap());
            break;
        }
    }

    private void everbloom() {
        TileGrandMachine g = stand(GrandKind.EVERBLOOM);
        check(g.length > 0, "Everbloom Conservatory: stands whole");
        List<com.gtnewhorizon.cropsnh.api.ICropCard> plain = new ArrayList<>(), all = new ArrayList<>();
        for (com.gtnewhorizon.cropsnh.api.ICropCard c : com.gtnewhorizon.cropsnh.farming.registries.CropRegistry.instance.getAllInRegistrationOrder()) {
            if (c.getDropTable() == null || c.getDropTable().isEmpty()) continue;
            all.add(c);
            if (c.getGrowthRequirements() == null || c.getGrowthRequirements().isEmpty()) plain.add(c);
        }
        com.gtnewhorizon.cropsnh.api.ICropCard c = plain.get(0);
        for (com.gtnewhorizon.cropsnh.api.ICropCard q : plain) if (q.getMinSeedBedTier() <= 2 && q.getDropTable().size() == 1 && q.getTier() < c.getTier()) c = q;

        // Beside a farm with the best units at every tier, both with all the fertilizer they take
        String bad = "";
        for (int tier = 2; tier <= 13; tier++) {
            fresh(tier);
            g.slots[0] = sown(c).getCropSeeds(64);
            water(true);
            g.changed = true;
            for (int i = 0; i < 30 && g.job == null; i++) step(0);
            if (g.job == null) {
                bad += tier + ": does not start, " + g.status + "; ";
                continue;
            }
            double ours = sum(g.job.extra.getCompoundTag(EverbloomWork.GROWN)) / g.job.total, use = g.job.power, gain = com.gtnewhorizon.cropsnh.tileentity.TileEntityCropSticks.getAvgDropCountIncrease(10);
            double[] fit = fitted(tier);
            double bare = 0;
            for (Map.Entry<ItemStack, Integer> d : c.getDropTable().entrySet()) bare += (d.getKey().stackSize + gain) * d.getValue() / 10_000;
            bare *= com.gtnewhorizon.cropsnh.tileentity.TileEntityCropSticks.getAvgDropRounds(c, 10) * com.gtnewhorizon.cropsnh.blocks.BlockSeedBed.getCapacity(tier)
                * (1 + com.gtnewhorizon.cropsnh.blocks.BlockSeedBed.getHarvestRoundBonus(tier)) * EverbloomWork.harvests(sown(c), true) / 100;
            double theirs = bare * fit[0], each = fit[1] / theirs, a = ours / 6 / theirs, b = use / ours / each;
            SelfTest.log(String.format("RIVAL Everbloom Conservatory %s: %.1f %s a second for %.1f EU each; the best fitted Industrial Farm %.1f for %.1f: a bed %.2f times it, the hall %.1f times, %.2f of the EU", ItemVoltageCore.NAME[tier], ours * 20, c.getId(), use / ours, theirs * 20, each, a, a * 6, b));
            if (a < 2 || b > .95 || use > g.amps() * (double) g.volts()) bad += tier + "; ";
        }
        check(bad.isEmpty(), "Everbloom Conservatory: with every core each of its six beds grows at least twice what the best fitted Industrial Farm does, for less EU an item (" + bad + ")");

        // What it says it grows is what comes out, plain and on magic
        bad = "";
        double plainRate = 0;
        for (int level : new int[] { 0, 1, 3 }) {
            fresh(4);
            g.slots[0] = sown(c).getCropSeeds(64);
            long got = 0;
            double said = 0;
            int jobs = 0;
            eu = magic = ticks = 0;
            nanos = steps = 0;
            NBTTagCompound was = null;
            while (ticks < 4000) {
                water(false);
                step(level);
                if (g.job != null && g.job.extra != was) {
                    was = g.job.extra;
                    if (jobs++ < 9) said += sum(was.getCompoundTag(EverbloomWork.GROWN));
                    else break;
                }
                got += emptied();
                if (ticks == 60) {
                    reload();
                    was = g.job == null ? null : g.job.extra;
                }
            }
            for (int i = 0; i < 400 && g.own.hasKey(EverbloomWork.HAUL); i++) {
                ((DrawerWork) GrandWork.of(g.kind())).swept(g);
                got += emptied();
            }
            double rate = got / (double) ticks, want = said * (level == 1 ? 1.125 : 1 + level / 6.0);
            if (level == 0) plainRate = rate;
            SelfTest.log(String.format("Everbloom Conservatory EV x%d: %d harvests in %d ticks, %,d items of %,.0f, %.1f a tick, %,.0f EU, %.0f magic, %.2f us a tick", level + 1, jobs - 1, ticks, got, want, rate, eu, magic, nanos / 1000.0 / steps));
            if (Math.abs(got / want - 1) > .03 || rate < plainRate * (level + 1) * (level == 1 ? 1.125 : 1 + level / 6.0) * .9 || g.slots[0] == null || g.slots[0].stackSize != 64) bad += "x" + (level + 1) + ": " + got + " of " + want + "; ";
        }
        check(bad.isEmpty(), "Everbloom Conservatory: gives just what it grows, through a reload, four times as fast and half as much again on x4, and keeps the seeds (" + bad + ")");

        // Six strains share it, a seventh waits, half a stack plants half
        fresh(4);
        int put = 0;
        for (com.gtnewhorizon.cropsnh.api.ICropCard q : plain) if (put < 7 && q.getMinSeedBedTier() <= 4) g.slots[put++] = sown(q).getCropSeeds(put == 1 ? 32 : 64);
        List<EverbloomWork.Strain> l = EverbloomWork.strains(g);
        boolean shared = l.size() == 6 && l.get(0).beds == .5 && l.get(5).beds == 1;
        water(false);
        g.changed = true;
        for (int i = 0; i < 30; i++) step(0);
        boolean seen = g.rows.split(";").length == 6;
        fresh(4);
        g.slots[0] = sown(plain.get(0)).getCropSeeds(64);
        g.slots[1] = sown(plain.get(1)).getCropSeeds(64);
        l = EverbloomWork.strains(g);
        check(shared && seen && l.size() == 2 && l.get(0).beds == 3 && l.get(1).beds == 3, "Everbloom Conservatory: six strains have a bed each, two have three each, half a stack plants half (" + put + ", " + g.rows + ")");

        // No water; an output that is full; what it makes goes to a barrel by tag
        for (int i = 0; i < 30; i++) step(0);
        boolean dry = g.job == null && g.status == TileSoloMachine.NO_WATER;
        fresh(4);
        g.slots[0] = sown(c).getCropSeeds(64);
        for (int i = 0; i < 9; i++) g.slots[TileRecipeMachine.IN + i] = new ItemStack(Blocks.bedrock, 64);
        long made = 0;
        for (int i = 0; i < 1500; i++) {
            water(false);
            step(0);
        }
        NBTTagCompound haul = g.own.getCompoundTag(EverbloomWork.HAUL);
        for (Object k : haul.func_150296_c()) made += haul.getInteger((String) k);
        boolean waits = g.job == null && made > 0 && g.status == TileRecipeMachine.FULL;
        for (int i = 0; i < 9; i++) g.slots[TileRecipeMachine.IN + i] = null;
        for (int i = 0; i < 3; i++) DrawerWork.sweep(g);
        ((DrawerWork) GrandWork.of(g.kind())).swept(g);
        long back = emptied();
        check(dry && waits && back > 0 && back <= made, "Everbloom Conservatory: waits for water, and with a full output keeps what it cut and grows no more (" + dry + ", " + made + ", " + g.status + ", " + back + ")");

        // Every crop there is, over a block it likes
        List<ItemStack> blocks = new ArrayList<>();
        for (Object o : Item.itemRegistry) if (o instanceof net.minecraft.item.ItemBlock) for (int k = 0; k < 16; k++) blocks.add(new ItemStack((Item) o, 1, k));
        int run = 0, over = 0;
        String not = "";
        for (com.gtnewhorizon.cropsnh.api.ICropCard q : all) {
            ItemStack soil = null;
            boolean wants = false;
            if (q.getGrowthRequirements() != null) for (com.gtnewhorizon.cropsnh.api.IGrowthRequirement r : q.getGrowthRequirements()) if (r instanceof com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement) {
                wants = true;
                com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement u = (com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement) r;
                for (ItemStack k : blocks) try {
                    if (soil == null && u.isValidSubSoil(k)) soil = k.copy();
                } catch (RuntimeException odd) {}
                if (soil == null) for (String n : net.minecraftforge.oredict.OreDictionary.getOreNames()) if (n.startsWith("block")) for (ItemStack k : net.minecraftforge.oredict.OreDictionary.getOres(n)) if (soil == null && k.getItem() != null && u.isValidSubSoil(k)) soil = k.copy();
            }
            fresh(Math.max(2, Math.min(13, q.getMinSeedBedTier())));
            g.slots[0] = sown(q).getCropSeeds(64);
            water(true);
            boolean early = false;
            if (wants) {
                g.changed = true;
                for (int i = 0; i < 21; i++) step(0);
                early = g.job != null;
                over++;
                if (soil != null) soil.stackSize = 1;
                g.slots[1] = soil;
                g.changed = true;
            }
            for (int i = 0; i < 21 && g.job == null; i++) step(0);
            if (g.job != null && !early) run++;
            else not += q.getId() + (early ? " (without its soil)" : soil == null && wants ? " (no soil found)" : " (" + GrandWork.of(g.kind()).note(g) + ")") + "; ";
        }
        SelfTest.log("Everbloom Conservatory: " + run + " of " + all.size() + " crops grow, " + over + " of them over a block; not: " + not);
        check(run >= all.size() * .97, "Everbloom Conservatory: " + run + " of CropsNH's " + all.size() + " crops grow in it (" + (not.length() > 400 ? not.substring(0, 400) : not) + ")");
        nanos = steps = 0;
        fresh(4);
        for (int i = 0; i < 6; i++) g.slots[i] = sown(plain.get(i)).getCropSeeds(64);
        for (int i = 0; i < 2000; i++) {
            water(false);
            step(0);
            emptied();
        }
    }

    /** All it asks for, that many times. */
    private void stock(TileGrandMachine g, MoonshadeWork.Brew b, int n) {
        for (Map.Entry<String, ItemStack> e : b.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), e.getValue().stackSize * n);
        for (Map.Entry<String, Integer> e : b.essentia.entrySet()) g.essentia.merge(e.getKey(), e.getValue() * n, Integer::sum);
        if (!b.fluid.isEmpty()) g.fluidIn[0] = new FluidStack(b.fluid.get(0), 1000 * n);
        WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence("ValierBrewer", b.life * n);
        if (pool != null) pool.recieveMana(b.mana * n - pool.getCurrentMana());
        g.changed = true;
    }

    /** A mana pool beside the Moonshade Distillery. */
    private vazkii.botania.api.mana.IManaPool pool;

    private void pool(TileGrandMachine g) {
        for (net.minecraftforge.common.util.ForgeDirection d : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
            int x = g.xCoord + d.offsetX, y = g.yCoord + d.offsetY, z = g.zCoord + d.offsetZ;
            if (pool != null || !t.world.isAirBlock(x, y, z)) continue;
            t.world.setBlock(x, y, z, net.minecraft.block.Block.getBlockFromName("Botania:pool"), 0, 2);
            t.world.getTileEntity(x, y, z).updateEntity(); // it learns how much it holds
            pool = (vazkii.botania.api.mana.IManaPool) t.world.getTileEntity(x, y, z);
        }
    }

    private static int life() {
        return WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.getCurrentEssence("ValierBrewer");
    }

    private static final java.util.Map<String, ItemStack> BY_NAME = new java.util.HashMap<>();
    private static final java.util.Map<String, FluidStack> FLUID_BY_NAME = new java.util.HashMap<>();

    /** Runs one machine of a sample line with everything it is to be fed, n times the amounts, and looks at all it gives. */
    private void line(String what, TileSoloMachine b, int tier, int circuit, int mode, String in, String out, int n) {
        if (BY_NAME.isEmpty()) for (gregtech.api.recipe.RecipeMap<?> map : new gregtech.api.recipe.RecipeMap<?>[] { gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes, gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes,
            gregtech.api.recipe.RecipeMaps.distillationTowerRecipes, gregtech.api.recipe.RecipeMaps.mixerNonCellRecipes, gregtech.api.recipe.RecipeMaps.sifterRecipes }) for (GTRecipe r : map.getAllRecipes()) {
                for (ItemStack[] l : new ItemStack[][] { r.mInputs, r.mOutputs }) for (ItemStack s : l) if (s != null) BY_NAME.putIfAbsent(WikiFlows.named(s), s);
                for (FluidStack[] l : new FluidStack[][] { r.mFluidInputs, r.mFluidOutputs }) for (FluidStack f : l) if (f != null) FLUID_BY_NAME.putIfAbsent(com.valier.tweaks.wiki.WikiExport.plain(f.getLocalizedName()), f);
            }
        m = b;
        fresh(tier);
        m.mode = mode;
        m.circuit = circuit;
        String bad = "";
        java.util.Map<net.minecraftforge.fluids.Fluid, Integer> tank = new java.util.LinkedHashMap<>();
        int slot = 0;
        for (String x : in.split(",")) {
            int c = Math.max(x.indexOf('~'), x.indexOf(' '));
            if (x.indexOf('~') > 0) c = x.indexOf('~');
            String name = x.substring(c + 1);
            if (x.charAt(c) == '~') {
                FluidStack f = FLUID_BY_NAME.get(name);
                if (f == null) bad += "no fluid " + name + "; ";
                else tank.merge(f.getFluid(), Integer.parseInt(x.substring(0, c)) * n, Integer::sum);
                continue;
            }
            boolean coil = x.charAt(c - 1) == '!';
            ItemStack s = coil ? new ItemStack(gregtech.api.GregTechAPI.sBlockCasings5, 16, 0) : BY_NAME.get(name);
            if (s == null) {
                bad += "no item " + name + "; ";
                continue;
            }
            s = s.copy();
            for (int left = coil ? 16 : Integer.parseInt(x.substring(0, c)) * n; left > 0; left -= 64) {
                if (slot >= TileRecipeMachine.IN) {
                    bad += "no slot for " + name + "; ";
                    break;
                }
                m.slots[slot] = s.copy();
                m.slots[slot++].stackSize = Math.min(64, left);
            }
        }
        int k = 0;
        for (java.util.Map.Entry<net.minecraftforge.fluids.Fluid, Integer> e : tank.entrySet()) {
            if (k >= m.fluidIn.length) {
                bad += "no tank for " + e.getKey().getName() + "; ";
                break;
            }
            if (e.getValue() > m.fluidCap()) bad += "tank too small: " + e.getValue() + " of " + m.fluidCap() + "; ";
            m.fluidIn[k++] = new FluidStack(e.getKey(), e.getValue());
        }
        m.changed = true;
        java.util.Map<String, Integer> got = new java.util.TreeMap<>();
        int t = 0, idle = 0, jobs = 0;
        double busy = 0;
        while (t < 60_000 && idle < 60) {
            boolean before = m.job != null;
            step(0);
            t++;
            if (!before && m.job != null) {
                jobs++;
                SelfTest.log("LINE " + what + ": " + m.job.parallel + " at once in " + String.format("%.0f", m.job.total) + " ticks at " + String.format("%.0f", m.job.power) + " EU a tick");
            }
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                got.merge(WikiFlows.named(m.slots[i]), m.slots[i].stackSize, Integer::sum);
                m.slots[i] = null;
                m.changed = true;
            }
            for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) {
                got.merge(com.valier.tweaks.wiki.WikiExport.plain(m.fluidOut[i].getLocalizedName()), m.fluidOut[i].amount, Integer::sum);
                m.fluidOut[i] = null;
                m.changed = true;
            }
            if (m.job != null || m.holding) idle = 0;
            else idle++;
        }
        for (String x : out.split(",")) {
            int c = x.indexOf('~') > 0 ? x.indexOf('~') : x.indexOf(' ');
            String name = x.substring(c + 1);
            boolean about = x.charAt(c - 1) == '?';
            int want = Integer.parseInt(x.substring(0, about ? c - 1 : c)) * n, has = got.getOrDefault(name, 0);
            if (about ? has < want * .85 || has > want * 1.15 : has != want) bad += has + " of " + want + " " + name + "; ";
        }
        String left = "";
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null && m.slots[i].getItem() != net.minecraft.item.Item.getItemFromBlock(gregtech.api.GregTechAPI.sBlockCasings5)) left += m.slots[i].stackSize + " " + WikiFlows.named(m.slots[i]) + ", ";
        for (FluidStack f : m.fluidIn) if (f != null) left += f.amount + " " + f.getLocalizedName() + ", ";
        check(bad.isEmpty() && left.isEmpty(), "platinum line, " + what + ": all of it in " + jobs + " jobs, " + t + " ticks, gave " + got + (bad.isEmpty() && left.isEmpty() ? "" : " WRONG " + bad + " LEFT " + left));
    }

    /** The wiki's sample lines (howto-ore-line, howto-platinum): their recipes, and what the Lapidary Works really gives for ores. */
    private void lines() throws Exception {
        com.google.gson.JsonObject all = new com.google.gson.JsonObject();
        all.add("recipes", WikiFlows.lines("Platin|Pallad|Rhodi|Ruthen|Iridi|Osmi|Leach Residue|Metallic Sludge|Aqua Regia|Formic Acid|Ammonium Chloride|Potassium Disulfate|Sodium Formate|Calcium Chloride|Sodium Nitrate|Zinc Sulfate|~Ammonia\"|Hydrochloric Acid\"|Nitric Acid\"",
            gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes, gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes, gregtech.api.recipe.RecipeMaps.sifterRecipes, gregtech.api.recipe.RecipeMaps.centrifugeNonCellRecipes,
            gregtech.api.recipe.RecipeMaps.electrolyzerNonCellRecipes, gregtech.api.recipe.RecipeMaps.mixerNonCellRecipes, gregtech.api.recipe.RecipeMaps.distillationTowerRecipes, gregtech.api.recipe.RecipeMaps.vacuumFreezerRecipes,
            gregtech.api.recipe.RecipeMaps.chemicalBathRecipes, gregtech.api.recipe.RecipeMaps.fluidHeaterRecipes, gregtech.api.recipe.RecipeMaps.fluidExtractionRecipes, gregtech.api.recipe.RecipeMaps.autoclaveRecipes));
        stand(GrandKind.LAPIDARY);
        com.google.gson.JsonArray ores = new com.google.gson.JsonArray();
        FluidStack water = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 64_000), mercury = gregtech.api.enums.Materials.Mercury.getFluid(64_000), sodium = gregtech.api.enums.Materials.SodiumPersulfate.getFluid(64_000);
        for (String name : "Nickel,Cooperite,Pentlandite,Garnierite,Chalcopyrite,Tetrahedrite,Gold,Silver,Iron,Magnetite,Tin,Cassiterite,Galena,Sphalerite,Bauxite,Ilmenite,Redstone,Lapis,Diamond,Emerald,Ruby,Sapphire,CertusQuartz,Platinum,Palladium,Iridium,Osmium,Naquadah,Uraninite,Copper,Zinc,Lead,Cobalt,Molybdenite,Tungstate,Scheelite,Pyrolusite,Monazite,Bastnasite".split(","))
            for (gregtech.api.enums.OrePrefixes p : new gregtech.api.enums.OrePrefixes[] { gregtech.api.enums.OrePrefixes.rawOre, gregtech.api.enums.OrePrefixes.ore }) {
                ItemStack ore = gregtech.api.util.GTOreDictUnificator.get(p, gregtech.api.enums.Materials.get(name), 1);
                if (ore == null) continue;
                boolean any = false;
                for (int mode = 0; mode < 7; mode++) for (FluidStack wash : new FluidStack[] { water, mercury, sodium }) {
                    if (wash != water && mode != 4 && mode != 5) continue;
                    fresh(4);
                    m.mode = mode;
                    m.slots[0] = ore.copy();
                    m.slots[0].stackSize = 64;
                    m.fluidIn[0] = water.copy();
                    if (wash != water) m.fluidIn[0] = wash.copy();
                    m.eu = m.euCap();
                    TileRecipeMachine.Job j = GrandWork.of(GrandKind.LAPIDARY).start(m);
                    if (j == null) continue;
                    java.util.Map<String, Double> gives = new java.util.TreeMap<>();
                    for (int i = 0; i < j.out.length; i++) if (j.out[i] != null) gives.merge(WikiFlows.named(j.out[i]), j.out[i].stackSize * (j.chance == null ? 1 : j.chance[i] / 10000.0), Double::sum);
                    com.google.gson.JsonObject o = new com.google.gson.JsonObject();
                    o.addProperty("ore", WikiFlows.named(ore));
                    o.addProperty("mode", GrandKind.LAPIDARY.modes()[mode]);
                    o.addProperty("wash", wash.getLocalizedName());
                    o.addProperty("mB", (64_000 - (m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount)) / Math.max(1, j.parallel));
                    o.addProperty("at once", j.parallel);
                    com.google.gson.JsonObject g = new com.google.gson.JsonObject();
                    for (java.util.Map.Entry<String, Double> e : gives.entrySet()) g.addProperty(e.getKey(), Math.round(e.getValue() * 1000) / 1000.0);
                    o.add("gives", g);
                    ores.add(o);
                    any = true;
                }
                if (any) break;
            }
        all.add("ores", ores);
        java.nio.file.Files.write(java.nio.file.Paths.get("wiki-lines.json"), new com.google.gson.Gson().toJson(all).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        // The platinum line of the wiki, machine by machine: core, circuit, mode, everything in it at once, and all its products
        line("Separatorium, mix", stand(GrandKind.SEPARATORIUM), 3, 1, 2, "3000~Hydrochloric Acid,1000~Nitric Acid", "4000~Aqua Regia", 8);
        line("Basin A", stand(GrandKind.BASIN), 3, 9, 0, "9 Platinum Metallic Powder Dust,18000~Aqua Regia", "1 Platinum Residue Dust,18000~Platinum Concentrate", 2);
        line("Basin B", stand(GrandKind.BASIN), 3, 3, 0, "36000~Platinum Concentrate,3600~Ammonium Chloride,36000~Water,39600~Rhodium Sulfate",
            "16 Platinum Salt Dust,4 Reprecipitated Platinum Dust,3600~Palladium Enriched Ammonia,9000~Nitrogen Dioxide,27000~Hydrochloric Acid,4 Leach Residue Dust,39600~Rhodium Sulfate Solution", 1);
        line("Basin C", stand(GrandKind.BASIN), 3, 1, 0, "1000~Hydrochloric Acid,1000~Ammonia,1 Palladium Metallic Powder Dust,1000~Ammonia,5 Sodium Nitrate Dust,1000~Rhodium Salt Solution",
            "1000~Ammonium Chloride,1000~Palladium Enriched Ammonia,1 Rhodium Nitrate Dust,2 Salt", 4);
        line("Basin D", stand(GrandKind.BASIN), 3, 24, 0, "2000~Nitrogen Dioxide,1000~Oxygen,1000~Water", "2000~Nitric Acid", 8);
        line("Basin E", stand(GrandKind.BASIN), 3, 0, 0, "4 Reprecipitated Platinum Dust,1 Calcium Dust,4 Reprecipitated Palladium Dust,4000~Formic Acid", "2 Platinum Dust,3 Calcium Chloride Dust,2 Palladium Dust,4000~Ammonia,1000~Ethylene", 4);
        line("Basin F", stand(GrandKind.BASIN), 3, 9, 0, "9 Palladium Metallic Powder Dust,9000~Palladium Enriched Ammonia", "16 Palladium Salt Dust,2 Reprecipitated Palladium Dust", 4);
        line("Basin G", stand(GrandKind.BASIN), 3, 0, 0, "1 Zinc Dust,1000~Rhodium Sulfate Solution,1000~Rhodium Filter Cake Solution,1 Reprecipitated Rhodium Dust,1000~Hydrochloric Acid",
            "6 Zinc Sulfate Dust,1 Crude Rhodium Metal Dust,1 Reprecipitated Rhodium Dust,1 Rhodium Dust,1000~Chlorine,1000~Ammonia", 4);
        line("Basin H", stand(GrandKind.BASIN), 3, 0, 0, "6 Sodium Ruthenate Dust,3000~Chlorine,1 Ruthenium Tetroxide Dust,6000~Hydrochloric Acid,6000~Hydrochloric Acid,1000~Osmium Solution",
            "9000~Ruthenium Tetroxide Solution,1 Ruthenium Dust,1 Osmium Dust,13000~Chlorine", 2);
        line("Basin I", stand(GrandKind.BASIN), 4, 0, 0, "1 Iridium Dioxide Dust,1000~Hydrochloric Acid,3000~Ammonium Chloride,1000~Acidic Iridium Solution,1 Iridium Chloride Dust,1 Calcium Dust",
            "1000~Acidic Iridium Solution,1 Iridium Chloride Dust,3000~Ammonia,1 Iridium Dust,3000~Calcium Chloride", 4);
        line("Sifter 1", stand(GrandKind.SIFTER), 3, 0, 0, "64 Platinum Salt Dust", "61? Refined Platinum Salt Dust", 8);
        line("Sifter 2", stand(GrandKind.SIFTER), 3, 0, 0, "64 Palladium Salt Dust,64 Rhodium Nitrate Dust", "61? Palladium Metallic Powder Dust,61? Rhodium Filter Cake Dust", 4);
        line("Furnace 1", stand(GrandKind.INFERNAL), 3, 1, 0, "16! Cupronickel,1 Refined Platinum Salt Dust,1 Iridium Metal Residue Dust", "1 Platinum Metallic Powder Dust,87~Chlorine,1 Iridium Dioxide Dust,1 Sludge Dust Residue Dust", 32);
        line("Furnace 2", stand(GrandKind.INFERNAL), 3, 11, 0, "16! Cupronickel,1 Platinum Residue Dust,360~Molten Potassium Disulfate,2 Rarest Metal Residue Dust,500~Hydrochloric Acid",
            "1 Leach Residue Dust,360~Rhodium Sulfate,1 Iridium Metal Residue Dust,1000~Acidic Osmium Solution", 16);
        line("Furnace 3", stand(GrandKind.INFERNAL), 3, 0, 0, "16! Cupronickel,10 Leach Residue Dust,10 Saltpeter Dust,1000~Salt Water,1 Crude Rhodium Metal Dust,1 Salt,1000~Chlorine",
            "3 Sodium Ruthenate Dust,6 Rarest Metal Residue Dust,3 Rhodium Salt Dust", 4);
        line("Tower", stand(GrandKind.FRACTIONATOR), 5, 0, 0, "9000~Hot Ruthenium Tetroxide Solution,1000~Acidic Osmium Solution", "6 Salt,7200~Ruthenium Tetroxide,100~Osmium Solution,2700~Water", 2);
        line("Mixer", solo(SoloKind.MIXER), 1, 0, 0, "1 Rhodium Salt Dust,200~Water,1 Rhodium Filter Cake Dust,1000~Water", "200~Rhodium Salt Solution,1000~Rhodium Filter Cake Solution", 4);
        line("Electrolyzer", solo(SoloKind.ELECTROLYZER), 2, 0, 0, "3 Calcium Chloride Dust", "1 Calcium Dust,2000~Chlorine", 4);
        line("Electrolyzer, liquid", solo(SoloKind.ELECTROLYZER), 2, 0, 0, "3000~Calcium Chloride", "1 Calcium Dust,2000~Chlorine", 4);
        line("Extractor", solo(SoloKind.EXTRACTOR), 1, 0, 1, "1 Potassium Disulfate Dust", "144~Molten Potassium Disulfate", 8);
        line("Heater", solo(SoloKind.HEATER), 3, 0, 0, "1000~Ruthenium Tetroxide Solution", "2000~Hot Ruthenium Tetroxide Solution", 4);
        line("Cooler", solo(SoloKind.COOLER), 2, 1, 0, "1000~Ruthenium Tetroxide", "1 Ruthenium Tetroxide Dust", 4);
        check(ores.size() > 50 && all.getAsJsonArray("recipes").size() > 50, "sample lines: " + all.getAsJsonArray("recipes").size() + " recipes, " + ores.size() + " ore routes");
    }

    private void moonshade() throws Exception {
        // NEI was told at startup of our machines, on every page GregTech puts a list's recipes on
        String page = gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes.unlocalizedName, own = "", theirsOn = "";
        for (String l : SteamRecipes.NEI_SENT) if (l.startsWith(page + " ")) {
            String[] id = l.substring(page.length() + 1).split(":");
            ItemStack is = cpw.mods.fml.common.registry.GameRegistry.makeItemStack(id[0] + ":" + id[1], Integer.parseInt(id[2]), 1, "");
            own += (is == null ? "nothing for " + l : is.getDisplayName()) + ", ";
        }
        for (gregtech.api.interfaces.metatileentity.IMetaTileEntity mte : gregtech.api.GregTechAPI.METATILEENTITIES) if (mte instanceof gregtech.api.interfaces.tileentity.RecipeMapWorkable) {
            gregtech.api.interfaces.tileentity.RecipeMapWorkable w = (gregtech.api.interfaces.tileentity.RecipeMapWorkable) mte;
            if (w.getAvailableRecipeMaps().contains(gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes)) theirsOn += w.getStackForm(1).getDisplayName() + " " + w.getRecipeCatalystPriority() + ", ";
        }
        String split = "";
        for (gregtech.api.recipe.RecipeCategory c : gregtech.api.recipe.RecipeCategory.ALL_RECIPE_CATEGORIES.values()) for (GrandKind k : GrandKind.ALL) if (c.recipeMap != null) {
            String item = " valiertweaks:" + BlockGrandMachine.name(k.ordinal() / GrandKind.PAGE) + ":" + k.ordinal() % GrandKind.PAGE;
            if (SteamRecipes.NEI_SENT.contains(c.recipeMap.unlocalizedName + item) && !SteamRecipes.NEI_SENT.contains(c.unlocalizedName + item)) split += k + " " + c.unlocalizedName + ", ";
        }
        String steel = "";
        for (GTRecipe r : gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes.getAllRecipes()) for (ItemStack in : r.mInputs) if (in != null && in.getDisplayName().equals("Blue Steel Dust"))
            steel += (r.getRecipeCategory() == null ? "null" : r.getRecipeCategory().unlocalizedName) + (r.mHidden ? " hidden" : "") + ", ";
        check(own.contains("Infernal Furnace") && !own.contains("nothing for") && split.isEmpty() && steel.contains(page), "NEI's blast furnace page: ours " + own + "| theirs " + theirsOn + "| blue steel dust on " + steel + "| missing " + split);
        TileGrandMachine g = stand(GrandKind.MOONSHADE);
        MoonshadeWork w = (MoonshadeWork) DrawerWork.at(g);
        check(g.length > 0 && w != null, "Moonshade Distillery: stands whole");
        pool(g);
        check(pool != null, "Moonshade Distillery: room for a mana pool beside it");
        String who = "ValierBrewer";
        SoloThaum.Infuser.tester = who;
        Map<String, ArrayList<String>> done = thaumcraft.common.Thaumcraft.proxy.getCompletedResearch();
        ArrayList<String> knows = new ArrayList<>();
        done.put(who, knows);
        WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setMaxOrbToMax(who, 6);
        long night = t.world.getWorldTime();
        t.world.setWorldTime(4 * 24000L); // no moon
        try {
            // Nothing of the old lists is missing
            Map<String, int[]> count = new java.util.TreeMap<>();
            java.util.Set<String> gives = new java.util.HashSet<>();
            for (MoonshadeWork.Brew b : w.all()) {
                count.computeIfAbsent(b.from, k -> new int[1])[0]++;
                for (ItemStack s : b.out) gives.add(b.from + " " + DrawerWork.name(s));
                if (b.research != null) knows.add(b.research);
            }
            StringBuilder said = new StringBuilder();
            for (Map.Entry<String, int[]> e : count.entrySet()) said.append(e.getKey()).append(' ').append(e.getValue()[0]).append(", ");
            int old = 0;
            String missing = "";
            for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) if (o instanceof thaumcraft.api.crafting.CrucibleRecipe) {
                thaumcraft.api.crafting.CrucibleRecipe r = (thaumcraft.api.crafting.CrucibleRecipe) o;
                boolean dead = r.catalyst instanceof List && ((List<?>) r.catalyst).isEmpty() || r.getRecipeOutput() == null || r.getRecipeOutput().getItem() == null;
                if (dead || MoonshadeWork.lost(r)) continue;
                old++;
                if (!gives.contains("crucible " + DrawerWork.name(r.getRecipeOutput()))) missing += r.key + " " + r.catalyst + "; ";
            }
            String[][] lists = { { "kettle", "com.emoniph.witchery.crafting.KettleRecipes", "output" }, { "distillery", "com.emoniph.witchery.crafting.DistilleryRecipes", "outputs" }, { "wheel", "com.emoniph.witchery.crafting.SpinningRecipes", "result" } };
            for (String[] q : lists) for (Object r : (java.util.Collection<?>) MoonshadeWork.read(MoonshadeWork.call(Class.forName(q[1]), "instance"), "recipes")) {
                old++;
                Object out = MoonshadeWork.read(r, q[2]);
                for (Object s : out instanceof Object[] ? (Object[]) out : new Object[] { out }) if (s != null && !gives.contains(q[0] + " " + DrawerWork.name((ItemStack) s))) missing += q[0] + " " + s + "; ";
            }
            int alchemy = 0;
            for (Object o : WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry.recipes) {
                WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipe r = (WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipe) o;
                boolean dead = r.getResult() == null || r.getResult().getItem() == null;
                String parts = "";
                for (ItemStack s : r.getRecipe()) {
                    dead |= s != null && s.getItem() == null;
                    if (s != null && s.getItem() != null) parts += DrawerWork.name(s) + (s.hasTagCompound() ? "+tag " : " ") + (s.getItem().hasContainerItem(s) ? "(gives back) " : "");
                }
                if (dead) continue;
                old++;
                alchemy++;
                boolean here = false;
                for (MoonshadeWork.Brew b : w.all()) here |= b.from.equals("alchemy") && TileMachine.same(b.out[0], r.getResult()) && b.out[0].stackSize == r.getResult().stackSize && b.orb == r.getOrbLevel() && b.life == (int) Math.ceil(75.0 * r.getAmountNeeded());
                if (!here) missing += "alchemy " + r.getResult() + " " + parts + "; ";
            }
            java.util.function.BiPredicate<String, ItemStack> made1 = (from, out) -> w.all().stream().anyMatch(b -> b.from.equals(from) && TileMachine.same(b.out[0], out) && ItemStack.areItemStackTagsEqual(b.out[0], out) && b.out[0].stackSize == out.stackSize);
            int brews = 0, petals = 0, turned = 0;
            for (Object o : vazkii.botania.api.BotaniaAPI.brewRecipes) for (String into : new String[] { "vial@0", "vial@1", "incenseStick@0", "bloodPendant@0" }) {
                ItemStack out = ((vazkii.botania.api.recipe.RecipeBrew) o).getOutput(DrawerWork.stack("Botania:" + into, 1));
                if (out == null) continue;
                brews++;
                if (!made1.test("brewery", out)) missing += "brew " + out + out.getTagCompound() + "; ";
            }
            for (Object o : vazkii.botania.api.BotaniaAPI.petalRecipes) {
                petals++;
                ItemStack out = ((vazkii.botania.api.recipe.RecipePetals) o).getOutput();
                if (!made1.test("petals", out)) missing += "petals " + out + out.getTagCompound() + "; ";
            }
            for (Object o : vazkii.botania.api.BotaniaAPI.manaInfusionRecipes) if (((vazkii.botania.api.recipe.RecipeManaInfusion) o).isAlchemy()) {
                turned++;
                ItemStack out = ((vazkii.botania.api.recipe.RecipeManaInfusion) o).getOutput();
                if (!made1.test("catalyst", out)) missing += "catalyst " + out + out.getTagCompound() + " from " + ((vazkii.botania.api.recipe.RecipeManaInfusion) o).getInput() + "; ";
            }
            Map<Integer, List<ItemStack>> how = AlchemyLists.Potions.paths();
            StringBuilder potions = new StringBuilder();
            for (Map.Entry<Integer, List<ItemStack>> e : how.entrySet()) {
                int is = 0;
                for (ItemStack s : e.getValue()) is = net.minecraft.potion.PotionHelper.applyIngredient(is, s.getItem().getPotionEffect(s));
                if (is != e.getKey() || !made1.test("potion", new ItemStack(net.minecraft.init.Items.potionitem, 3, is))) missing += "potion " + e.getKey() + "; ";
                if (potions.length() < 1500) potions.append(new ItemStack(net.minecraft.init.Items.potionitem, 1, e.getKey()).getDisplayName()).append(' ').append(e.getKey()).append(' ').append(e.getValue().size()).append(", ");
            }
            for (int must : new int[] { 16, 8193, 8194, 8195, 8196, 8197, 8198, 8200, 8201, 8202, 8204, 8206, 8257, 8225, 16385 }) if (!how.containsKey(must)) missing += "no potion " + must + "; ";
            SelfTest.log("POTIONS " + how.size() + ": " + potions);
            old += brews + petals + turned + how.size() + com.valier.magic.embers.ev.ExchangeRecipes.all().size();
            SelfTest.log("Moonshade Distillery: " + brews + " brewery, " + petals + " petal, " + turned + " catalyst and " + how.size() + " potion recipes; " + w.all().size() + " ways: " + said + "from " + old + " recipes of theirs; missing: " + missing);
            check(missing.isEmpty() && old > 800 && alchemy > 10 && count.size() == 12 && brews > 60 && petals > 40 && turned > 90 && how.size() > 60 && count.get("exchange")[0] >= com.valier.magic.embers.ev.ExchangeRecipes.all().size(), "Moonshade Distillery: every one of " + old + " crucible, kettle, distillery, spinning, chemistry set, brewery, petal, catalyst, potion and exchange recipes is in it, and the cauldron's and oven's (" + said + missing + ")");

            // Each of them made, twice over, from just its parts
            String bad = "";
            int right = 0, tried = 0;
            for (MoonshadeWork.Brew b : w.all()) {
                fresh(12);
                g.essentia.clear();
                g.filter[0] = b.out[0].copy();
                stock(g, b, 2);
                if (b.world != 0) {
                    for (int i = 0; i < 10; i++) step(0);
                    if (g.job == null && w.note(g).contains("Spirit World")) right++;
                    else bad += b.from + " " + b.out[0] + " elsewhere: " + w.note(g) + "; ";
                    tried++;
                    continue;
                }
                tried++;
                long[] got = new long[b.out.length];
                long other = 0;
                for (int i = 0; i < 80 && (i < 8 || g.job != null || !DrawerWork.parts(g).hasNoTags()); i++) {
                    step(0);
                    for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + g.outs(); k++) if (g.slots[k] != null) {
                        boolean mine = false;
                        for (int j = 0; j < b.out.length && !mine; j++) if (TileMachine.same(g.slots[k], b.out[j])) {
                            got[j] += g.slots[k].stackSize;
                            mine = true;
                        }
                        if (!mine) other++;
                        g.slots[k] = null;
                        g.changed = true;
                    }
                }
                boolean ok = other == 0 && DrawerWork.parts(g).hasNoTags() && g.essentia.values().stream().allMatch(n -> n == 0) && life() == 0 && pool.getCurrentMana() == 0;
                for (int j = 0; j < got.length; j++) ok &= got[j] >= 2L * b.out[j].stackSize && got[j] <= 3L * b.out[j].stackSize;
                if (ok) right++;
                else if (bad.length() < 1500) bad += b.from + " " + b.out[0].getDisplayName() + " " + Arrays.toString(got) + " of 2 x " + b.out[0].stackSize + ", left " + DrawerWork.parts(g) + g.essentia + " " + w.note(g) + "; ";
            }
            check(right == tried, "Moonshade Distillery: " + right + " of " + tried + " brews made from just their parts (" + bad + ")");

            // Blood Magic's: its owner's orb, and life essence from the tank before the network
            MoonshadeWork.Brew blood = null;
            for (MoonshadeWork.Brew q : w.all()) if (q.life > 0 && q.orb > 1 && (blood == null || q.life > blood.life)) blood = q;
            WayofTime.alchemicalWizardry.api.soulNetwork.LifeEssenceNetwork soul = (WayofTime.alchemicalWizardry.api.soulNetwork.LifeEssenceNetwork) net.minecraft.server.MinecraftServer.getServer().worldServers[0].loadItemData(WayofTime.alchemicalWizardry.api.soulNetwork.LifeEssenceNetwork.class, who);
            fresh(4);
            g.essentia.clear();
            g.filter[0] = blood.out[0].copy();
            soul.maxOrb = blood.orb - 1;
            stock(g, blood, 2);
            for (int i = 0; i < 20; i++) step(0);
            boolean weak = g.job == null && w.note(g).contains("level " + blood.orb + " blood orb");
            soul.maxOrb = 9;
            WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, blood.life - 1);
            g.changed = true;
            for (int i = 0; i < 20; i++) step(0);
            boolean dry = g.job == null && w.note(g).contains("life essence");
            net.minecraftforge.fluids.Fluid red = MoonshadeWork.Blood.fluid();
            boolean pipes = w.takes(red);
            g.fluidIn[1] = new FluidStack(red, blood.life + 1);
            g.changed = true;
            int bled = 0;
            for (int i = 0; i < 4000 && (g.job != null || !DrawerWork.parts(g).hasNoTags()); i++) {
                step(0);
                bled += emptied();
            }
            check(weak && dry && pipes && bled >= 2 * blood.out[0].stackSize && life() == 0 && (g.fluidIn[1] == null || g.fluidIn[1].amount == 0), "Moonshade Distillery: alchemy asks for the orb and life essence, the tank's first, then its owner's (" + weak + dry + pipes + bled + " " + life() + " " + w.note(g) + ")");

            // Parts that only their tag tells apart: the right ones only, back out as they went in, and by their saved name
            MoonshadeWork.Brew shrink = null;
            for (MoonshadeWork.Brew q : w.all()) if (q.from.equals("catalyst") && q.in.keySet().iterator().next().contains("#") && shrink == null) shrink = q;
            String part = shrink.in.keySet().iterator().next();
            ItemStack flower = DrawerWork.stack(part, 5), wrong = flower.copy();
            wrong.getTagCompound().setString("type", "other");
            fresh(4);
            g.filter[0] = shrink.out[0].copy();
            boolean picks = ItemStack.areItemStackTagsEqual(flower, shrink.in.get(part)) && DrawerWork.lets(g, flower) && !DrawerWork.lets(g, wrong) && !DrawerWork.lets(g, new ItemStack(flower.getItem()));
            pool.recieveMana(-pool.getCurrentMana());
            g.slots[0] = flower.copy();
            g.changed = true;
            for (int i = 0; i < 20; i++) step(0);
            picks &= g.slots[0] == null && DrawerWork.parts(g).getInteger(part) == 5;
            g.filter[0] = null;
            g.changed = true;
            int back = 0;
            for (int i = 0; i < 40; i++) {
                step(0);
                for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + g.outs(); q++) if (g.slots[q] != null) {
                    if (TileMachine.same(g.slots[q], flower) && ItemStack.areItemStackTagsEqual(g.slots[q], flower)) back += g.slots[q].stackSize;
                    g.slots[q] = null;
                    g.changed = true;
                }
            }
            check(picks && back == 5, "Moonshade Distillery: flowers told apart by their tag go in and come back as they were (" + picks + " " + back + " " + part + ")");

            // Botania's: mana from the pool beside it, and no more of what goes round in rings
            MoonshadeWork.Brew turn = null;
            for (MoonshadeWork.Brew q : w.all()) if (q.from.equals("catalyst") && w.of(q.out[0]).size() == 1 && q.fluid.isEmpty() && turn == null) turn = q;
            fresh(4);
            g.filter[0] = turn.out[0].copy();
            stock(g, turn, 64);
            pool.recieveMana(turn.mana - 1 - pool.getCurrentMana());
            for (int i = 0; i < 20; i++) step(3);
            boolean empty = g.job == null && w.note(g).contains("mana");
            int turns = 0;
            for (int round = 0; round < 20; round++) {
                stock(g, turn, round == 0 ? 0 : 64);
                pool.recieveMana(turn.mana * 64 - pool.getCurrentMana());
                g.changed = true;
                do {
                    step(3);
                    turns += emptied();
                } while (g.job != null || !DrawerWork.parts(g).hasNoTags());
            }
            check(empty && turns == 20 * 64 * turn.out[0].stackSize && pool.getCurrentMana() == 0, "Moonshade Distillery: mana from the pool beside it, and at x4 a catalyst's exchange gives not one more (" + empty + " " + turns + " " + pool.getCurrentMana() + " " + turn.out[0] + ")");

            // Research, essentia from a barrel and out of tubes, and its share
            MoonshadeWork.Brew b = null;
            for (MoonshadeWork.Brew q : w.all()) if (q.research != null && !q.research.isEmpty() && q.essentia.size() == 2 && w.of(q.out[0]).size() == 1 && thaumcraft.api.research.ResearchCategories.getResearch(q.research) != null && (b == null || q.eu > b.eu)) b = q;
            fresh(4);
            g.essentia.clear();
            g.filter[0] = b.out[0].copy();
            knows.clear();
            stock(g, b, 1);
            for (int i = 0; i < 30; i++) step(0);
            boolean asked = g.job == null && w.note(g).contains("researched");
            knows.add(b.research);
            g.essentia.clear();
            g.changed = true;
            for (int i = 0; i < 30; i++) step(0);
            boolean thirsty = g.job == null && w.note(g).contains("essentia");
            String first = b.essentia.keySet().iterator().next();
            int took = g.addEssentia(first, 500), no = g.addEssentia("vinculum".equals(first) || b.essentia.containsKey("vinculum") ? "permutatio" : "vinculum", 50);
            check(asked && thirsty && took == 500 && no == 0 && g.thirst(first) == MoonshadeWork.HOLD - 500, "Moonshade Distillery: wants its owner's research and essentia, and tubes bring only what it needs (" + asked + thirsty + took + " " + no + " " + w.note(g) + ")");
            String names = "";
            ChannelRig.clear("msd");
            int x = 0;
            g.essentia.clear();
            for (Map.Entry<String, Integer> e : b.essentia.entrySet()) {
                ChannelRig.essentia(t.world, t.bx + 26 + x++, t.y, t.bz + 2, SoloSelfTest.OWNER, "msd" + e.getKey(), e.getKey(), e.getValue() * 3);
                names += (names.isEmpty() ? "" : ",") + "msd" + e.getKey();
            }
            g.setTag(TileSoloMachine.TAG_FLUID_IN, names);
            for (Map.Entry<String, ItemStack> e : b.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), e.getValue().stackSize); // one lies there
            g.changed = true;
            int made = run(b.out[0], 0, 4000);
            for (int i = 0; i < 40; i++) {
                step(0);
                made += emptied();
            }
            long left = 0;
            for (String n : TileMachine.names(names)) left += ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA, g.scope(), n);
            for (int n : g.essentia.values()) left += n;
            int one = b.essentia.values().stream().mapToInt(Integer::intValue).sum(), theirs = 0;
            g.setTag(TileSoloMachine.TAG_FLUID_IN, "");
            ChannelRig.clear("msd");
            for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) if (o instanceof thaumcraft.api.crafting.CrucibleRecipe && b.research.equals(((thaumcraft.api.crafting.CrucibleRecipe) o).key) && DrawerWork.name(((thaumcraft.api.crafting.CrucibleRecipe) o).getRecipeOutput()).equals(DrawerWork.name(b.out[0]))) theirs = ((thaumcraft.api.crafting.CrucibleRecipe) o).aspects.visSize();
            check(made == 2 * b.out[0].stackSize && left == one && one <= Math.ceil(theirs * .75) + 1, "Moonshade Distillery: by tag from essentia barrels, " + one + " for the crucible's " + theirs + " (" + made + " made, " + left + " left)");

            // Warmth: more with every batch, twice that by a full moon, and gone with another brew
            knows.clear();
            MoonshadeWork.Brew k = null, other = null;
            for (MoonshadeWork.Brew q : w.all()) if (q.from.equals("kettle") && q.world == 0) {
                if (k == null) k = q;
                else if (!DrawerWork.name(q.out[0]).equals(DrawerWork.name(k.out[0])) && other == null) other = q;
            }
            double[] more = new double[2];
            int cold = 0, warm = 0;
            for (int moon = 0; moon < 2; moon++) {
                t.world.setWorldTime(moon == 0 ? 4 * 24000L : 0);
                fresh(4);
                g.filter[0] = k.out[0].copy();
                stock(g, k, 1);
                while (g.job != null || !DrawerWork.parts(g).hasNoTags()) step(0);
                emptied();
                for (int i = 0; i < 40; i++) {
                    stock(g, k, 1);
                    do step(0); while (g.job != null || !DrawerWork.parts(g).hasNoTags());
                    if (i < 15) emptied();
                }
                warm = MoonshadeWork.warmth(g);
                emptied();
                long got = 0, runs = 0;
                eu = magic = ticks = 0;
                nanos = steps = 0;
                for (int i = 0; i < 60; i++) {
                    stock(g, k, 64);
                    do {
                        step(0);
                        got += emptied();
                    } while (g.job != null || !DrawerWork.parts(g).hasNoTags());
                    runs += 64;
                }
                more[moon] = got / (double) (runs * k.out[0].stackSize);
                SelfTest.log(String.format("RIVAL Moonshade Distillery HV-EV %s, %s moon: %d brews in %d ticks for %.0f EU each, %.3f of the plain yield, %d%% warm, %.2f us a tick; a kettle makes 1 and wants a water bucket, an altar and you for each", k.out[0].getDisplayName(), moon == 0 ? "new" : "full", runs, ticks, eu / runs, more[moon], warm, nanos / 1000.0 / steps));
                g.filter[0] = other.out[0].copy();
                stock(g, other, 1);
                for (int i = 0; i < 40; i++) step(0);
                cold += MoonshadeWork.warmth(g);
                emptied();
            }
            check(Math.abs(more[0] - 1.15) < .02 && Math.abs(more[1] - 1.3) < .02 && cold == 0, "Moonshade Distillery: 15% more when warm, 30% under a full moon, cold with another brew (" + more[0] + ", " + more[1] + ", " + cold + ")");

            // On magic, faster and more
            knows.add(b.research);
            t.world.setWorldTime(4 * 24000L);
            String speeds = "";
            for (int level = 0; level < 4; level += 3) {
                fresh(2);
                g.essentia.clear();
                g.filter[0] = b.out[0].copy();
                eu = magic = ticks = 0;
                nanos = steps = 0;
                stock(g, b, 64);
                long got = 0;
                do {
                    step(level);
                    got += emptied();
                } while (g.job != null || !DrawerWork.parts(g).hasNoTags());
                speeds += String.format("x%d: %d %s in %d ticks, %.0f EU each; ", level + 1, got, b.out[0].getDisplayName(), ticks, eu / 64);
            }
            SelfTest.log("RIVAL Moonshade Distillery at MV " + speeds + "a Thaumatorium takes 5 ticks for each essentia, " + theirs * 5 + " for one of these");
        } finally {
            t.world.setWorldTime(night);
            SoloThaum.Infuser.tester = null;
            done.remove(who);
        }
    }

    private static List<Object> focuses() {
        List<Object> l = new ArrayList<>();
        for (Object o : WayofTime.alchemicalWizardry.common.summoning.meteor.MeteorRegistry.meteorList) {
            ItemStack f = ((WayofTime.alchemicalWizardry.common.summoning.meteor.Meteor) o).focusItem;
            if (f != null && f.getItem() != null) l.add(DrawerWork.name(f));
        }
        return l;
    }

    private void crown() {
        TileGrandMachine g = stand(GrandKind.CROWN);
        CrownWork w = (CrownWork) DrawerWork.at(g);
        List<CrownWork.Row> rows = CrownWork.rows();
        java.util.UUID team = new java.util.UUID(0x5645L, 130), owner = g.owner;
        java.math.BigInteger rich = java.math.BigInteger.TEN.pow(40);
        gregtech.common.misc.WirelessNetworkManager.strongCheckOrAddUser(team);
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, rich);

        // All there is to make
        int[] n = new int[4], theirs = new int[3];
        for (CrownWork.Row r : rows) n[r.kind]++;
        for (GTRecipe r : gregtech.api.recipe.RecipeMaps.blastFurnaceRecipes.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) theirs[0]++;
        for (GTRecipe r : tectech.recipe.TecTechRecipeMaps.godforgeMoltenRecipes.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) theirs[1]++;
        for (GTRecipe r : tectech.recipe.TecTechRecipeMaps.godforgePlasmaRecipes.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) theirs[2]++;
        SelfTest.log("Empyrean Crown: " + CrownWork.donor().getDisplayName() + ", " + CrownWork.second().getDisplayName() + "; " + java.util.Arrays.toString(n) + " ways, GregTech's " + java.util.Arrays.toString(theirs) + "; plasmas "
            + CrownWork.plasmas(false).size() + " of " + (tectech.loader.recipe.Godforge.exoticModulePlasmaItemMap.size() + tectech.loader.recipe.Godforge.exoticModulePlasmaFluidMap.size()) + ", heavy " + CrownWork.plasmas(true).size() + " of "
            + tectech.loader.recipe.Godforge.exoticModuleMagmatterItemMap.size());
        for (int i = 0; i < CrownWork.STEPS; i++) {
            StringBuilder l = new StringBuilder();
            for (Map.Entry<String, Integer> e : CrownWork.offers().get(i).entrySet()) l.append(e.getValue()).append(" ").append(name(DrawerWork.stack(e.getKey(), 1))).append(", ");
            SelfTest.log("Empyrean Crown offerings to " + (i + 1) + ": " + l);
        }
        check(n[0] > theirs[0] && n[1] == theirs[1] && n[2] == theirs[2] && theirs[2] > 50 && CrownWork.offers().size() == 7, "Empyrean Crown: every recipe of the smelting, molten and plasma modules, and the furnace's (" + java.util.Arrays.toString(n) + ", " + java.util.Arrays.toString(theirs) + ")");

        // Beside GregTech's module at each ascension
        String bad = "";
        for (int rank = 1; rank <= CrownWork.STEPS; rank++) for (int kind = 0; kind < 4; kind++) {
            if (rank < new int[] { 1, 2, 3, 4 }[kind]) continue;
            double slow = 1e99, dear = 0;
            double[] of = null;
            int seen = 0;
            for (CrownWork.Row r : rows) {
                if (kind == 3 || r.kind != kind || r.rank > rank || r.heat > CrownWork.heat(rank, kind) || r.eut <= 4) continue;
                if (seen++ % 7 != 0 && kind < 2) continue;
                of = godforge(rank, kind, r);
                slow = Math.min(slow, CrownWork.lanes(rank, kind) / CrownWork.ticks(rank, r) / (of[0] / of[3]));
                dear = Math.max(dear, CrownWork.eu(rank, r) / of[4]);
            }
            if (kind == 3) {
                CrownWork.Row r = new CrownWork.Row();
                r.kind = 3;
                r.eut = Integer.MAX_VALUE;
                r.ticks = 200;
                of = godforge(rank, kind, r);
                slow = CrownWork.lanes(rank, kind) / CrownWork.ticks(rank, r) / (of[0] / of[3]);
                dear = CrownWork.eu(rank, r) / of[4];
            }
            String l = String.format("%d %s: %,d lanes (GregTech's %,.0f), %,d K (%,.0f), %.3g V (%.3g), %.0f upgrades, fuel %.0f: at least %.2f times as fast, at most %.3f of the EU", rank, new String[] { "smelt", "melt", "plasma", "exotic" }[kind],
                CrownWork.lanes(rank, kind), of[0], CrownWork.heat(rank, kind), of[1], CrownWork.volt(rank), of[2], of[5], of[6], slow, dear);
            SelfTest.log("RIVAL Empyrean Crown " + l);
            if (slow < 1.99 || dear > .76 || CrownWork.lanes(rank, kind) < of[0] * .97 || CrownWork.heat(rank, kind) < of[1] * .97) bad += l + "; ";
        }
        check(bad.isEmpty(), "Empyrean Crown: at each ascension twice as fast as a GregTech module with all the upgrades it can have by then, for less EU (" + bad + ")");

        // It takes only what its next ascension asks for, and only once
        fresh(12);
        g.owner = team;
        int asked = 0, took = 0;
        String odd = "";
        for (int rank = 1; rank <= CrownWork.STEPS; rank++) for (Map.Entry<String, Integer> e : new HashMap<>(CrownWork.offers().get(rank - 1)).entrySet()) {
            ItemStack s = DrawerWork.stack(e.getKey(), 1);
            int has = g.own.getCompoundTag(CrownWork.OFFER).getInteger(e.getKey()), room = w.room(g, s);
            if (CrownWork.rank(g) != rank - 1 && has < e.getValue()) odd += "rank " + CrownWork.rank(g) + " at " + rank + "; ";
            if (room != e.getValue() - has) odd += name(s) + ": takes " + room + " of " + (e.getValue() - has) + "; ";
            asked += e.getValue() - has;
            w.put(g, DrawerWork.name(s), room);
            took += room;
        }
        check(odd.isEmpty() && asked == took && CrownWork.rank(g) == 7 && w.room(g, DrawerWork.stack(CrownWork.offers().get(6).keySet().iterator().next(), 1)) == 0, "Empyrean Crown: ascends seven times on " + took + " offerings, each taken when its turn comes (" + odd + ")");
        String rest = g.own.getCompoundTag(CrownWork.OFFER).toString();
        for (int i = 0; i < 30; i++) step(0);
        reload();
        check(CrownWork.rank(g) == 7 && g.own.getCompoundTag(CrownWork.OFFER).func_150296_c().size() == CrownWork.offers().get(6).size() && !rest.isEmpty(), "Empyrean Crown: its offerings stay with it over a reload, none is used up");

        // One real batch of each kind, all of it accounted for, plain and on magic
        bad = "";
        for (int kind = -1; kind < 5; kind++) for (int level = 0; level < 4; level += 3) { // the first only warms up
            CrownWork.Row r = null;
            for (CrownWork.Row q : rows) if (q.kind == Math.max(0, kind) && r == null && q.rank <= 7 && q.heat <= CrownWork.heat(7, Math.max(0, kind)) && (kind < 1 ? q.heat > 1800 && q.item.length > 0 && q.fluid.size() == 1 && q.pours.length == 0
                : q.pours.length == 1 && q.item.length == 0) && q.in.size() > 0) r = q;
            fresh(12);
            g.owner = team;
            offer(g, 7);
            gregtech.common.misc.WirelessNetworkManager.setUserEU(team, rich);
            int sets = 100_000;
            if (kind < 3) {
                for (int i = 0; i < 6; i++) g.filter[i] = null;
                g.filter[0] = r.item.length > 0 ? DrawerWork.stack(DrawerWork.name(r.item[0]), 1) : cell(r.pours[0].getFluid());
                for (Map.Entry<String, ItemStack> e : r.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), e.getValue().stackSize * sets);
                for (int i = 0; i < r.fluid.size(); i++) g.fluidIn[i] = new FluidStack(r.fluid.get(i), r.fluid.get(i).amount * sets);
            } else {
                Fluid f = kind == 3 ? gregtech.api.enums.Materials.QuarkGluonPlasma.getFluid(1).getFluid() : gregtech.api.enums.Materials.MagMatter.getMolten(1).getFluid();
                for (int i = 0; i < 6; i++) g.filter[i] = null;
                g.filter[0] = cell(f);
                int i = 0;
                for (Map.Entry<Fluid, Integer> e : CrownWork.plasmas(kind == 4).entrySet()) if (i < (kind == 3 ? 7 : 1)) g.fluidIn[i++] = new FluidStack(e.getKey(), e.getValue() / 2);
                if (kind == 4) {
                    g.fluidIn[1] = gregtech.api.enums.Materials.Time.getMolten(13);
                    g.fluidIn[2] = gregtech.api.enums.Materials.Space.getMolten(38);
                }
                r = CrownWork.exotic(g, kind == 4);
                sets = CrownWork.lanes(7, 3);
            }
            if (r == null || !w.makes(g.filter[0])) {
                bad += kind + " is not made; ";
                continue;
            }
            ticks = 0;
            nanos = steps = 0;
            while (ticks < 4000 && (ticks < 30 || g.job != null)) step(level);
            double paid = rich.subtract(gregtech.common.misc.WirelessNetworkManager.getUserEU(team)).doubleValue();
            double got = 0, want = sets * (double) (r.item.length > 0 ? r.item[0].stackSize : r.pours[0].amount), bill = CrownWork.eu(7, r) * sets;
            if (r.item.length > 0) {
                String k = DrawerWork.name(r.item[0]);
                got = g.own.getCompoundTag(CrownWork.HAUL).getInteger(k);
                for (int i = 0; i < 9; i++) got += g.slots[9 + i] == null ? 0 : g.slots[9 + i].stackSize;
            } else for (FluidStack f : g.fluidOut) if (f != null && f.isFluidEqual(r.pours[0])) got += f.amount;
            String left = DrawerWork.parts(g).hasNoTags() ? "" : DrawerWork.parts(g).toString();
            for (FluidStack f : g.fluidIn) if (f != null) left += " " + f.amount + " " + f.getLocalizedName();
            String l = String.format("%s x%d: %,.0f of %,.0f from %,d sets in %d ticks for %.3g EU, %.2f us a tick, left '%s'", r.item.length > 0 ? name(r.item[0]) : r.pours[0].getLocalizedName(), level + 1, got, want, sets, ticks, paid,
                nanos / 1000.0 / steps, left);
            SelfTest.log("Empyrean Crown " + l + ", " + w.note(g));
            if (Math.abs(got / want / (level == 0 ? 1 : 1.1) - 1) > .02 || Math.abs(paid / bill - 1) > .001 || !left.isEmpty() || kind >= 0 && nanos / 1000.0 / steps > 60) bad += l + ", " + g.status + "/" + g.why + ", bill " + bill + "; ";
        }
        check(bad.isEmpty(), "Empyrean Crown: smelts, melts, makes plasma, quark gluon plasma and magmatter, all of it from what it was given, a tenth more at x4 (" + bad + ")");

        // What it says when it can't
        fresh(11);
        g.owner = team;
        step(0);
        String low = w.note(g);
        fresh(12);
        step(0);
        String none = w.note(g);
        offer(g, 1);
        step(0);
        String make = w.note(g);
        g.filter[0] = cell(gregtech.api.enums.Materials.MagMatter.getMolten(1).getFluid());
        step(0);
        String high = w.note(g);
        check(low.contains("UMV") && none.startsWith("Offer ") && make.contains("under Make") && high.startsWith("Ascension 6"), "Empyrean Crown: says what it needs (" + low + "; " + none + "; " + make + "; " + high + ")");

        // Broken, all of its offerings are there again
        offer(g, 7);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB.getBoundingBox(g.xCoord - 3, g.yCoord - 3, g.zCoord - 3, g.xCoord + 4, g.yCoord + 4, g.zCoord + 4);
        for (Object o : t.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) ((net.minecraft.entity.item.EntityItem) o).setDead();
        t.world.updateEntities();
        DrawerWork.broken(g, CrownWork.OFFER);
        int back = 0, all = 0;
        for (int v : CrownWork.offers().get(6).values()) all += v;
        for (Object o : t.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) {
            back += ((net.minecraft.entity.item.EntityItem) o).getEntityItem().stackSize;
            ((net.minecraft.entity.item.EntityItem) o).setDead();
        }
        check(back == all && CrownWork.rank(g) == 0, "Empyrean Crown: broken, all " + all + " offerings drop (" + back + ")");
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        g.owner = owner;
        fresh(9);
    }

    private void eclipse() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.ECLIPSE);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.ECLIPSE);
        net.minecraftforge.fluids.Fluid proto = EclipseWork.proto(), anti = EclipseWork.antimatter();
        java.util.UUID team = new java.util.UUID(0x5645L, 129), owner = g.owner;
        java.math.BigInteger rich = java.math.BigInteger.TEN.pow(30);
        gregtech.common.misc.WirelessNetworkManager.strongCheckOrAddUser(team);
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, rich);

        fresh(10);
        g.owner = team;
        g.fluidIn[0] = new FluidStack(proto, 1_000_000);
        for (int i = 0; i < 60; i++) time();
        check(EclipseWork.held(g) == 0 && String.valueOf(w.note(g)).equals("UIV core or higher"), "Eclipse Matrix: needs a UIV core (" + w.note(g) + ")");

        StringBuilder names = new StringBuilder(EclipseWork.donor().getDisplayName() + ", " + EclipseWork.second().getDisplayName() + ", " + new FluidStack(anti, 1).getLocalizedName());
        for (net.minecraftforge.fluids.Fluid[] c : EclipseWork.calm()) for (net.minecraftforge.fluids.Fluid f : c) names.append(", ").append(new FluidStack(f, 1).getLocalizedName());
        for (net.minecraftforge.fluids.Fluid f : EclipseWork.matter()) names.append(", ").append(new FluidStack(f, 1).getLocalizedName());
        SelfTest.log("Eclipse Matrix: " + names);

        // From nothing, on protomatter alone
        fresh(11);
        g.owner = team;
        g.fluidIn[0] = new FluidStack(proto, 1_000_000);
        long before = 0;
        boolean shrinks = false;
        for (int i = 0; i < 72_000; i++) {
            time();
            shrinks |= EclipseWork.held(g) < before;
            before = EclipseWork.held(g);
        }
        int used = 1_000_000 - (g.fluidIn[0] == null ? 0 : g.fluidIn[0].amount);
        check(before > 100_000 && !shrinks && Math.abs(used * 2.0 / before - 1) < .02, "Eclipse Matrix: an hour from nothing grows " + before + " mB of antimatter for " + used + " mB of protomatter, and it never shrinks (" + w.note(g) + ")");

        // Beside GregTech's Sequencer and Matrix with as much in them: a minute of each, plain and with the best stabilizers
        String bad = "";
        double best = 0;
        for (long held : new long[] { 10_000, 1_000_000, 30_000_000, 250_000_000 }) for (int good = 0; good < 2; good++) for (int level = 0; level < 4; level += 3) {
            int[] grade = good == 0 ? new int[4] : new int[] { 3, 3, 2, 2 };
            double[] theirs = forge(held, grade);
            double[] made = new double[2], paid = new double[2];
            int[] fed = new int[2];
            double spent = 0;
            for (int mode = 0; mode < 2; mode++) {
                fresh(11);
                g.owner = team;
                g.setMode(mode);
                g.own.setLong(EclipseWork.HELD, held);
                g.fluidIn[0] = new FluidStack(proto, 60_000_000);
                g.fluidIn[1] = new FluidStack(EclipseWork.matter()[2], 60_000_000);
                if (good == 1) for (int i = 0; i < 4; i++) g.fluidIn[2 + i] = new FluidStack(EclipseWork.calm()[i][grade[i] - 1], 10_000_000);
                gregtech.common.misc.WirelessNetworkManager.setUserEU(team, rich);
                nanos = steps = 0;
                for (int i = 0; i < 20; i++) {
                    g.overclock = level;
                    g.charge = level > 0 ? 10_000 : 0;
                    time();
                    spent += level > 0 ? 10_000 - g.charge : 0;
                }
                made[mode] = mode == 0 ? EclipseWork.held(g) - held : g.own.getDouble(EclipseWork.GAIN);
                paid[mode] = gregtech.common.misc.WirelessNetworkManager.getUserEU(team).subtract(rich).doubleValue();
                fed[mode] = 60_000_000 - g.fluidIn[0].amount;
                int matter = 60_000_000 - g.fluidIn[1].amount;
                if (matter != (mode == 0 ? 0 : fed[1]) || mode == 1 && EclipseWork.held(g) != held) bad += held + " mode " + mode + ": " + matter + " of matter for " + fed[mode] + ", holds " + EclipseWork.held(g) + "; ";
                if (good == 1) for (int i = 0; i < 4; i++) {
                    int dose = 10_000_000 - g.fluidIn[2 + i].amount;
                    double need = Math.ceil(Math.pow(held, i < 2 ? .5 : i == 2 ? 2 / 7.0 : 1 / 3.0));
                    if (dose < 1 || dose > need / 2 + 1) bad += held + ": stabilizer " + i + " " + dose + " of " + need + "; ";
                }
            }
            double burnt = Math.pow(5 * theirs[1], 1.03F) * 1e12 / 5, net = burnt - theirs[0], ours = paid[1];
            SelfTest.log(String.format("RIVAL Eclipse Matrix x%d, %,d mB held, %s: +%.0f mB a second (GregTech's %.0f), %.3g EU a second (%.3g), %d protomatter (%.0f); burning it %.4g GEU a tick (GregTech's two %.4g), %.0f magic, %.2f us a tick",
                level + 1, held, good == 0 ? "plain" : "best stabilizers", made[0], theirs[1], -paid[0], theirs[0], fed[0], theirs[1], ours / 20e9, net / 20e9, spent / 2, nanos / 1000.0 / steps));
            double more = made[0] / theirs[1] / (level == 0 ? 1 : 4.4);
            best = Math.max(best, ours / 20e9);
            if (more < 1.9 || more > 2.05 || -paid[0] > theirs[0] * .501 || fed[0] > theirs[1] * 1.03 + 1 || ours < Math.max(net, net * 2) || (spent > 0) != (level > 0) || nanos / 1000.0 / steps > 60)
                bad += String.format("%d %d x%d: %.2f times the gain, %.3g of %.3g EU, %d of %.0f protomatter, net %.3g of %.3g; ", held, good, level + 1, more, -paid[0], theirs[0], fed[0], theirs[1], ours, net);
        }
        check(bad.isEmpty(), "Eclipse Matrix: beside GregTech's two, from 10,000 to 250 million mB: twice the growth for half the EU, no more protomatter, half the stabilizers, over twice the EU when it burns; 4.4 times on magic from the same (" + bad + ")");

        // Nothing is lost for want of anything
        String lost = "";
        for (int k = 0; k < 3; k++) {
            fresh(11);
            g.owner = team;
            g.setMode(k == 1 ? EclipseWork.POWER : EclipseWork.GROW);
            g.own.setLong(EclipseWork.HELD, 5_000_000);
            if (k > 0) g.fluidIn[0] = new FluidStack(proto, 1_000_000);
            gregtech.common.misc.WirelessNetworkManager.setUserEU(team, k == 2 ? java.math.BigInteger.ZERO : rich);
            for (int i = 0; i < 2000; i++) time();
            int want = k < 2 ? TileSoloMachine.LACKS : TileRecipeMachine.NO_POWER;
            if (EclipseWork.held(g) != 5_000_000 || g.status != want || k > 0 && g.fluidIn[0].amount != 1_000_000) lost += k + ": " + EclipseWork.held(g) + " " + w.note(g) + "; ";
            SelfTest.log("Eclipse Matrix rests: " + w.note(g));
        }
        check(lost.isEmpty(), "Eclipse Matrix: without protomatter, matter or EU it rests and keeps all of its reserve (" + lost + ")");

        // From its cables first
        fresh(11);
        g.owner = team;
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        g.fluidIn[0] = new FluidStack(proto, 1000);
        g.eu = g.euCap();
        double full = g.eu;
        for (int i = 0; i < 20; i++) time();
        check(EclipseWork.held(g) > 0 && g.eu < full && gregtech.common.misc.WirelessNetworkManager.getUserEU(team).signum() == 0, "Eclipse Matrix: starts on its cables alone (" + (full - g.eu) + " EU, " + w.note(g) + ")");

        // Saved, emptied and broken
        fresh(11);
        g.owner = team;
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, rich);
        g.fluidIn[0] = new FluidStack(anti, 3_000_000);
        for (int i = 0; i < 40; i++) time();
        long joined = EclipseWork.held(g);
        reload();
        long kept = EclipseWork.held(g), out = 0;
        g.setMode(EclipseWork.EMPTY);
        for (int i = 0; i < 100; i++) {
            time();
            for (int k = 0; k < g.fluidOut.length; k++) if (g.fluidOut[k] != null) {
                out += g.fluidOut[k].getFluid() == anti ? g.fluidOut[k].amount : 0;
                g.fluidOut[k] = null;
            }
        }
        check(joined == 3_000_000 && kept == joined && out == joined && EclipseWork.held(g) == 0, "Eclipse Matrix: GregTech's antimatter joins it, a reload keeps it, Empty gives it all back (" + joined + ", " + kept + ", " + out + ")");
        g.own.setLong(EclipseWork.HELD, 1_500_000_000);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB.getBoundingBox(g.xCoord - 3, g.yCoord - 3, g.zCoord - 3, g.xCoord + 4, g.yCoord + 4, g.zCoord + 4);
        for (Object o : t.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) ((net.minecraft.entity.item.EntityItem) o).setDead();
        t.world.updateEntities();
        EclipseWork.broken(g);
        long in = 0, drops = 0;
        for (Object o : t.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) {
            ItemStack s = ((net.minecraft.entity.item.EntityItem) o).getEntityItem();
            drops++;
            if (s.getItem() == Item.getItemFromBlock(com.valier.tweaks.ModBlocks.fluidBarrel)) {
                int x = t.bx + 2, z = t.bz + 2;
                t.world.setBlock(x, t.y, z, com.valier.tweaks.ModBlocks.fluidBarrel, s.getItemDamage(), 2);
                TileEntity te = t.world.getTileEntity(x, t.y, z);
                s.getItem().onItemUse(s.copy(), net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(t.world), t.world, x, t.y, z, 1, .5F, 1, .5F);
                TileEntity up = t.world.getTileEntity(x, t.y + 1, z);
                if (up instanceof com.valier.tweaks.storage.TileFluidBarrel) in += ((com.valier.tweaks.storage.TileFluidBarrel) up).amount();
                t.world.setBlockToAir(x, t.y + 1, z);
                t.world.setBlockToAir(x, t.y, z);
            }
            ((net.minecraft.entity.item.EntityItem) o).setDead();
        }
        check(in == 1_500_000_000 && drops == 1 && EclipseWork.held(g) == 0, "Eclipse Matrix: broken, its reserve is in a fluid barrel that holds it again when placed (" + in + " in " + drops + ")");
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        g.owner = owner;
        fresh(9);
    }

    // ---- the Daystar Array ---------------------------------------------------------------------------------------------------------

    /** GregTech's own loss of n modules in an hour, with all the computation that it takes. */
    private static double swarmLoss(int n) {
        gtnhintergalactic.config.IGConfig.DysonSwarm c = gtnhintergalactic.config.IGConfig.dysonSwarm;
        return n * 2.0 * c.destroyModuleChance / (Math.exp(-c.destroyModuleA * (n - 1)) + Math.exp(c.destroyModuleB * Math.min(100_000, c.destroyModuleMaxCPS)));
    }

    private void daystar() {
        t.clear();
        TileGrandMachine g = stand(GrandKind.DAYSTAR);
        GrandWork w = (GrandWork) SoloWork.of(GrandKind.DAYSTAR);
        gtnhintergalactic.config.IGConfig.DysonSwarm c = gtnhintergalactic.config.IGConfig.dysonSwarm;
        net.minecraftforge.fluids.Fluid cold = c.getCoolantStack().getFluid();
        ItemStack module = gregtech.api.enums.ItemList.DysonSwarmModule.get(64);
        Sink out = front(g);
        out.amps = 1 << 20;

        // Its modules go in by the slots and join the swarm, up to ten thousand; from a barrel by tag too
        fresh(13);
        boolean fits = g.canInsertItem(0, module, 1) && !g.canInsertItem(0, new ItemStack(net.minecraft.init.Items.diamond), 1);
        for (int i = 0; i < 400; i++) {
            for (int k = 0; k < TileRecipeMachine.IN; k++) if (g.slots[k] == null) g.slots[k] = module.copy();
            time();
        }
        int full = DaystarWork.swarm(g), waits = 0;
        for (int k = 0; k < TileRecipeMachine.IN; k++) if (g.slots[k] != null) waits += g.slots[k].stackSize;
        check(fits && full == c.maxModules && full == 10_000 && waits == 9 * 64 - 10_000 % 64, "Daystar Array: takes " + full + " modules and leaves the rest where they are (" + waits + ", takes modules alone: " + fits + ")");
        check(g.status == TileSoloMachine.LACKS && out.got == 0 && String.valueOf(w.note(g)).startsWith("Lacks "), "Daystar Array: without coolant it rests (" + w.note(g) + ")");
        java.util.Arrays.fill(g.slots, 0, TileRecipeMachine.IN, null);

        // An hour of each number of modules beside GregTech's with all the computation it takes; and on magic
        String bad = "";
        for (int n : new int[] { 1, 100, 1000, 10_000 }) for (int level = 0; level < 4; level += 3) {
            fresh(13);
            g.own.setInteger(DaystarWork.SWARM, n);
            g.fluidIn[0] = new FluidStack(cold, 60_000_000);
            out.got = 0;
            nanos = steps = 0;
            double used = 0;
            for (int i = 0; i < 72_000; i++) {
                g.charge = level > 0 ? 10_000 : 0;
                g.overclock = level;
                time();
                used += level > 0 ? 10_000 - g.charge : 0;
                if (i == 30_000) {
                    reload();
                    g.cleanroom = CLEAN;
                }
            }
            double theirs = 72_000.0 * n * c.euPerModule, lost = n - DaystarWork.swarm(g) + g.own.getDouble(DaystarWork.WORN), coolant = 60_000_000 - (g.fluidIn[0] == null ? 0 : g.fluidIn[0].amount);
            SelfTest.log(String.format("RIVAL Daystar Array x%d, %d modules: %.3f GEU a tick (GregTech's %.3f), %.2f modules lost an hour (%.2f with 100,000 computation a second), %.0f mB of coolant (%d), %.2f magic a tick, %.2f us a tick",
                level + 1, n, out.got / 72_000.0 / 1e9, theirs / 72_000 / 1e9, lost, swarmLoss(n), coolant, c.coolantConsumption, used / 72_000, nanos / 1000.0 / steps));
            double more = out.got / theirs / (1 + level);
            if (more < 1.98 || more > 2.001 || lost > swarmLoss(n) * .51 + 1e-6 || lost < swarmLoss(n) * .45 || coolant > c.coolantConsumption * .51 || (used > 0) != (level > 0) || nanos / 1000.0 / steps > 20)
                bad += String.format("%d modules x%d: %.3f times the EU, %.3f lost, %.0f coolant, %.1f magic; ", n, level + 1, more, lost, coolant, used);
        }
        check(bad.isEmpty(), "Daystar Array: an hour of 1 to 10,000 modules: twice the EU of GregTech's, half its losses at its most computation, half its coolant, four times that on magic, through a reload (" + bad + ")");

        // Weak sun, a front that takes little, and nobody there
        World world = t.world;
        fresh(13);
        double sun = DaystarWork.sun(world);
        g.own.setInteger(DaystarWork.SWARM, 10_000);
        g.fluidIn[0] = new FluidStack(cold, 60_000);
        out.amps = 2;
        out.got = 0;
        for (int i = 0; i < 100; i++) {
            g.charge = 10_000;
            g.overclock = 3;
            time();
        }
        double kept = g.charge;
        check(sun >= 1 && out.got > 90 * 2 * ItemVoltageCore.volts(13) && kept == 10_000, "Daystar Array: a cable that takes 2 A gets 2 A, and no magic goes for what it doesn't take (" + out.got + ", " + kept + ")");
        out.amps = 0;
        for (int i = 0; i < 60; i++) time();
        int cool = g.own.getInteger(DaystarWork.COOL);
        for (int i = 0; i < 5000; i++) time();
        check(g.status == TileRecipeMachine.FULL && g.own.getInteger(DaystarWork.COOL) == cool && DaystarWork.swarm(g) == 10_000, "Daystar Array: while nobody takes its EU nothing is used up (" + w.note(g) + ")");

        // To the wireless network
        java.util.UUID team = new java.util.UUID(0x5645L, 128), owner = g.owner;
        gregtech.common.misc.WirelessNetworkManager.strongCheckOrAddUser(team);
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        fresh(10);
        g.owner = team;
        g.setMode(DaystarWork.WIRELESS);
        g.own.setInteger(DaystarWork.SWARM, 10_000);
        g.fluidIn[0] = new FluidStack(cold, 60_000);
        nanos = steps = 0;
        for (int i = 0; i < 1200; i++) time();
        double got = gregtech.common.misc.WirelessNetworkManager.getUserEU(team).doubleValue(), due = 1200.0 * 10_000 * 2 * c.euPerModule;
        check(Math.abs(got / due - 1) < .02, String.format("Daystar Array: all of it to the wireless network, whatever the core (%.4g of %.4g EU, %.2f us a tick)", got, due, nanos / 1000.0 / steps));
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);
        g.owner = owner;

        // Recall, and broken with its modules
        g.setMode(DaystarWork.RECALL);
        int left = DaystarWork.swarm(g), back = 0;
        boolean refuses = !g.canInsertItem(0, module, 1);
        for (int i = 0; i < 600; i++) {
            time();
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (g.slots[k] != null) {
                back += DaystarWork.module(g.slots[k]) ? g.slots[k].stackSize : 0;
                g.slots[k] = null;
            }
        }
        check(back == left && left > 9900 && DaystarWork.swarm(g) == 0 && refuses, "Daystar Array: Recall gives them all back (" + back + " of " + left + ", takes none: " + refuses + ")");
        g.own.setInteger(DaystarWork.SWARM, 9000);
        net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB.getBoundingBox(g.xCoord - 3, g.yCoord - 3, g.zCoord - 3, g.xCoord + 4, g.yCoord + 4, g.zCoord + 4);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) ((net.minecraft.entity.item.EntityItem) o).setDead();
        world.updateEntities();
        DaystarWork.broken(g);
        long in = 0, drops = 0;
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box)) {
            net.minecraft.entity.item.EntityItem e = (net.minecraft.entity.item.EntityItem) o;
            ItemStack s = e.getEntityItem();
            drops++;
            if (s.getItem() == Item.getItemFromBlock(com.valier.tweaks.ModBlocks.barrel)) {
                NBTTagCompound store = s.getTagCompound().getCompoundTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG).getCompoundTag("Store");
                in += DaystarWork.module(ItemStack.loadItemStackFromNBT(store.getCompoundTag("Item"))) ? store.getLong("Amount") : 0;
            }
            e.setDead();
        }
        check(in == 9000 && drops == 1 && DaystarWork.swarm(g) == 0, "Daystar Array: broken, its modules drop in one barrel (" + in + " in " + drops + ")");
        fresh(9);
        g.own.setInteger(DaystarWork.SWARM, 10);
        for (int i = 0; i < 40; i++) time();
        check(g.status == TileSoloMachine.BETTER_CORE && String.valueOf(w.note(g)).contains("UEV"), "Daystar Array: needs a UEV core (" + w.note(g) + ")");
    }

    // ---- the Nightward ------------------------------------------------------------------------------------------------------------

    private static boolean spawns(World w, net.minecraft.entity.EntityLiving e, double x, double y, double z) {
        e.setPosition(x, y, z);
        net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn c = new net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn(e, w, (float) x, (float) y, (float) z);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(c);
        return c.getResult() != cpw.mods.fml.common.eventhandler.Event.Result.DENY;
    }

    private void ward() {
        TileSoloMachine b = solo(SoloKind.WARD);
        m = b;
        World w = t.world;
        net.minecraft.entity.EntityLiving zombie = new net.minecraft.entity.monster.EntityZombie(w), bat = new net.minecraft.entity.passive.EntityBat(w), cow = new net.minecraft.entity.passive.EntityCow(w);
        double x = b.xCoord + .5, y = b.yCoord + .5, z = b.zCoord + .5;
        String s = "";
        for (int tier = 1; tier <= 13; tier++) for (int mode = 0; mode < 4; mode++) for (int level = 0; level < 4; level++) {
            SoloSelfTest.fresh(b);
            if (tier > 1) SoloSelfTest.tier(b, tier);
            b.mode = mode;
            eu = 0;
            for (int i = 0; i < 40; i++) step(level);
            double share = 1 / Math.pow(2, mode), r = (32 + 64 * tier) * share * new double[] { 1, 1.25, 1.5, 2 }[level], theirs = 16 + 48 * tier, cost = eu / 40;
            boolean in = spawns(w, zombie, x + r - 1, y, z), up = spawns(w, bat, x, y + r - 1, z), out = !spawns(w, zombie, x + r + 1, y, z), calf = !spawns(w, cow, x + 1, y, z);
            if (in || up || out || calf || cost > Math.pow(4, tier) / 3.9 || mode == 0 && r < 1.3 * theirs || Math.abs(cost - Math.pow(4, tier - 1) * share * share) > .01 * cost + .01)
                s += String.format("core %d mode %d x%d: %.0f blocks for %.2f EU a tick, GregTech's %.0f for %.0f (%b %b %b %b); ", tier, mode, level + 1, r, cost, theirs, Math.pow(4, tier), in, up, out, calf);
            if (mode == 0 && level == 0) SelfTest.log(String.format("RIVAL Nightward core %d: %.0f blocks for %.0f EU a tick; the Monster Repellator %.0f for %.0f", tier, r, cost, theirs, Math.pow(4, tier)));
        }
        check(s.isEmpty(), "Nightward: 1.3 to 1.5 times the Repellator's reach for a quarter of the EU, less when told so, cattle left alone (" + s + ")");
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, 3);
        b.mode = 0;
        b.eu = b.charge = 0;
        b.overclock = 0;
        for (int i = 0; i < 40; i++) b.updateEntity();
        check(!spawns(w, zombie, x + 55, y, z) && spawns(w, zombie, x + 57, y, z) && b.status == TileRecipeMachine.NO_POWER, "Nightward: without power it still keeps a quarter of its reach, 56 blocks at HV (the Repellator 40)");
        // Many of them, far off, and a crowd of spawns
        long from = System.nanoTime();
        for (int i = 0; i < 20_000; i++) WardWork.warded(w, x + 5000, y, z + i);
        double check = (System.nanoTime() - from) / 20_000.0;
        nanos = steps = 0;
        for (int i = 0; i < 400; i++) step(0);
        check(check < 2000 && nanos / 1000.0 / steps < 20, String.format("Nightward: %.2f us a tick, %.0f ns for each spawn it looks at", nanos / 1000.0 / steps, check));
        w.setBlockToAir(b.xCoord, b.yCoord, b.zCoord);
        long until = w.getTotalWorldTime();
        w.getWorldInfo().incrementTotalWorldTime(until + 60);
        check(spawns(w, zombie, x + 5, y, z), "Nightward: broken, it is forgotten within two seconds");
    }

    // ---- the Forester's Bench and the Splice Bench ---------------------------------------------------------------------------------

    /** The parts for n of a recipe, in the slots; false when they don't fit. */
    private boolean lay(TileSoloMachine b, BookWork.Row r, int n) {
        int slot = 0;
        for (int i = 0; i < r.any.size(); i++) {
            ItemStack one = null;
            for (ItemStack s : r.any.get(i)) if (one == null && s != null && s.getItem() != null) one = s.copy();
            if (one.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) one.setItemDamage(0);
            for (int left = r.many.get(i) * n; left > 0; left -= one.getMaxStackSize()) {
                if (slot >= TileRecipeMachine.IN) return false;
                b.slots[slot++] = many(one.copy(), Math.min(left, Math.min(64, one.getMaxStackSize())));
            }
        }
        if (r.in != null) b.fluidIn[0] = new FluidStack(r.in, r.in.amount * n);
        return true;
    }

    private void benches() {
        String[] theirs = { "a Carpenter", "a Thermionic Fabricator", "a Squeezer", "a Still", "a Fermenter", "a Moistener", "a Slice'N'Splice", "an Alloy Smelter", "a SAG Mill with its best ball", "a Vat" };
        int[] lists = { forestry.api.recipes.RecipeManagers.carpenterManager.recipes().size(), forestry.api.recipes.RecipeManagers.fabricatorManager.recipes().size(), forestry.api.recipes.RecipeManagers.squeezerManager.recipes().size(),
            forestry.api.recipes.RecipeManagers.stillManager.recipes().size(), forestry.api.recipes.RecipeManagers.fermenterManager.recipes().size(), forestry.api.recipes.RecipeManagers.moistenerManager.recipes().size(),
            crazypants.enderio.machine.slicensplice.SliceAndSpliceRecipeManager.getInstance().getRecipes().size(), crazypants.enderio.machine.alloy.AlloyRecipeManager.getInstance().getRecipes().size(),
            crazypants.enderio.machine.crusher.CrusherRecipeManager.getInstance().getRecipes().size(), crazypants.enderio.machine.vat.VatRecipeManager.getInstance().getRecipes().size() };
        for (int bench = 0; bench < 2; bench++) {
            TileSoloMachine b = solo(bench == 0 ? SoloKind.FORESTER : SoloKind.SPLICER);
            m = b;
            BookWork w = (BookWork) SoloWork.of(b.kind());
            for (int mode = 0; mode < b.kind().modes().length; mode++) {
                String name = b.kind().modes()[mode], bad = "";
                int right = 0, wide = 0, other = 0;
                BookWork.Row dear = null;
                for (BookWork.Row r : w.rows(mode)) {
                    fresh(13);
                    b.mode = mode;
                    if (w.picks(mode)) b.filter[0] = r.out.get(0).copy();
                    int n = r.keeps ? 1 : 2;
                    if (!lay(b, r, n)) {
                        for (int i = 0; i < TileRecipeMachine.IN; i++) b.slots[i] = null;
                        n = 0;
                    }
                    if (n == 0 && !lay(b, r, n = 1)) {
                        wide++;
                        continue;
                    }
                    if (dear == null || r.eu > dear.eu) dear = r;
                    b.changed = true;
                    b.finished = 0;
                    for (int i = 0; i < 60 && (i < 12 || b.job != null); i++) step(0);
                    String s = "";
                    for (int i = 0; i < r.out.size(); i++) {
                        ItemStack o = r.out.get(i);
                        int sure = 0, most = 0, got = 0;
                        for (int k = 0; k < r.out.size(); k++) if (TileMachine.same(r.out.get(k), o)) {
                            most += n * r.out.get(k).stackSize;
                            if (r.chance.get(k) >= 10_000) sure += n * r.out.get(k).stackSize;
                        }
                        for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (b.slots[k] != null && b.slots[k].getItem() == o.getItem() && b.slots[k].getItemDamage() == o.getItemDamage()) got += b.slots[k].stackSize;
                        if (got < sure || got > most) s += got + " of " + sure + " " + o.getDisplayName() + ", ";
                    }
                    if (r.to != null) {
                        int got = 0;
                        for (FluidStack f : b.fluidOut) if (f != null && f.isFluidEqual(r.to)) got += f.amount;
                        if (got != r.to.amount * n) s += got + " of " + r.to.amount * n + " mB " + r.to.getLocalizedName() + ", ";
                    }
                    boolean left = false;
                    for (int i = 0; i < TileRecipeMachine.IN; i++) left |= b.slots[i] != null;
                    if (s.isEmpty() && !left) right++;
                    else {
                        // another recipe of theirs takes the very same things
                        int same = 0;
                        for (BookWork.Row q : w.rows(mode)) if (q != r && !q.any.isEmpty() && !r.any.isEmpty()) {
                            boolean all = true;
                            for (ItemStack[] any : r.any) {
                                boolean in = false;
                                for (ItemStack[] x : q.any) in |= BookWork.is(x, any[0]);
                                all &= in;
                            }
                            if (all) same++;
                        }
                        if (same > 0 && b.finished > 0) other++;
                        else if (bad.length() < 900) bad += (r.out.isEmpty() ? r.to.getLocalizedName() : r.out.get(0).getDisplayName()) + ": " + s + (left ? "parts left, " : "") + b.status + "; ";
                    }
                }
                int all = w.rows(mode).size();
                check(bad.isEmpty() && right > 0 && right + other + wide == all && wide <= all / 50 && other <= all / 8, "Arcane " + b.kind().title().replace("Arcane ", "") + ", " + name + ": makes " + right + " of " + all + " just as " + theirs[bench * 6 + mode] + " does (its list has " + lists[bench * 6 + mode]
                    + "; " + other + " share their parts with another, " + wide + " need more than nine slots; " + bad + ")");
                if (dear == null) continue;
                String line = "";
                for (int tier = 1; tier < 6; tier += 2) for (int level = 0; level < 4; level += 3) {
                    fresh(tier);
                    b.mode = mode;
                    if (w.picks(mode)) b.filter[0] = dear.out.get(0).copy();
                    lay(b, dear, 1);
                    b.changed = true;
                    b.finished = 0;
                    eu = magic = ticks = 0;
                    for (int i = 0; i < 40_000 && b.finished < 1; i++) step(level);
                    line += String.format(" %s x%d %d ticks %.0f EU;", ItemVoltageCore.NAME[tier], level + 1, ticks, eu);
                }
                SelfTest.log(String.format("RIVAL %s, %s: its dearest, %s:%s %s %.0f EU", b.kind().title(), name, dear.out.isEmpty() ? dear.to.getLocalizedName() : dear.out.get(0).getDisplayName(), line, theirs[bench * 6 + mode], dear.eu / (bench == 1 && mode == 2 ? SpliceWork.GRIND / .35 : BookWork.CHEAP)));
            }
        }
        // Sand melts by itself, and what is dropped in is only what it can use
        TileSoloMachine b = solo(SoloKind.FORESTER);
        m = b;
        BookWork w = (BookWork) SoloWork.of(b.kind());
        BookWork.Row tube = null;
        for (BookWork.Row r : w.rows(ForesterWork.FABRICATOR)) if (tube == null && !r.keeps && r.any.size() < 5) tube = r;
        fresh(2);
        b.mode = ForesterWork.FABRICATOR;
        b.filter[0] = tube.out.get(0).copy();
        lay(b, tube, 4);
        b.fluidIn[0] = null;
        b.slots[8] = new ItemStack(Blocks.sand, 32);
        b.changed = true;
        int sand = 32;
        for (int i = 0; i < 400 && (i < 20 || b.job != null); i++) step(0);
        sand -= b.slots[8] == null ? 0 : b.slots[8].stackSize;
        int made = 0;
        for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (b.slots[k] != null) made += b.slots[k].stackSize;
        b.slots[8] = null;
        boolean lets = b.isItemValidForSlot(0, new ItemStack(Blocks.sand)), rock = b.isItemValidForSlot(0, new ItemStack(Blocks.bedrock));
        check(made == 4 * tube.out.get(0).stackSize && sand * 1000 >= 4 * tube.in.amount && lets && !rock,
            "Arcane Forester's Bench: melts its own glass from sand (" + made + " " + tube.out.get(0).getDisplayName() + " from " + sand + " sand and " + tube.in.amount + " mB each; takes sand " + lets + ", bedrock " + rock + ")");
        fresh(2);
        b.mode = ForesterWork.CARPENTER;
        for (int i = 0; i < 20; i++) step(0);
        check(b.job == null && String.valueOf(w.note(b)).contains("Make"), "Arcane Forester's Bench: a Carpenter asks what to make");
    }

    private void souls() {
        ItemStack[] ours = { BlockGrandMachine.item(GrandKind.EVERBLOOM, 1), BlockGrandMachine.item(GrandKind.MOONSHADE, 1), BlockSoloMachine.item(SoloKind.FORESTER, 1), BlockSoloMachine.item(SoloKind.SPLICER, 1), BlockSoloMachine.item(SoloKind.SOUL_VESSEL, 1), BlockSoloMachine.item(SoloKind.PAINTER, 1) };
        String none = "";
        for (ItemStack q : ours) {
            boolean made = false;
            for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) {
                ItemStack r = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
                made |= r != null && r.getItem() != null && TileMachine.same(r, q);
            }
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) for (ItemStack o : r.mOutputs) made |= o != null && TileMachine.same(o, q);
            if (!made) none += q.getDisplayName() + ", ";
        }
        check(none.isEmpty(), "all six machines of 2.27.0 can be made (" + none + ")");
        TileSoloMachine b = solo(SoloKind.SOUL_VESSEL);
        m = b;
        String bad = "";
        int right = 0, tried = 0, refused = 0;
        for (Object o : crazypants.enderio.machine.MachineRecipeRegistry.instance.getRecipesForMachine(crazypants.enderio.ModObject.blockSoulBinder.unlocalisedName).values()) {
            crazypants.enderio.machine.soul.ISoulBinderRecipe r = (crazypants.enderio.machine.soul.ISoulBinderRecipe) o;
            int nth = 0;
            for (Object mob : r.getSupportedSouls()) {
                nth++;
                tried++;
                fresh(6);
                ItemStack vial = crazypants.enderio.EnderIO.itemSoulVessel.createVesselWithEntityStub((String) mob), base = r.getInputStack().copy();
                base.stackSize = 2;
                b.slots[0] = vial.copy();
                b.slots[1] = vial.copy();
                b.slots[2] = base;
                crazypants.enderio.machine.MachineRecipeInput one = crazypants.enderio.machine.MachineRecipeInput.create(1, many(base.copy(), 1)), soul = crazypants.enderio.machine.MachineRecipeInput.create(0, vial);
                boolean may = ((crazypants.enderio.machine.IMachineRecipe) o).isRecipe(soul, one) && ((crazypants.enderio.machine.IMachineRecipe) o).getCompletedResult(1, soul, one).length > 0; // EnderIO keeps villagers and some others out of spawners
                int xp = SoulWork.experience(r), full = crazypants.enderio.xp.XpUtil.experienceToLiquid(r.getExperienceRequired());
                b.fluidIn[0] = new FluidStack(crazypants.enderio.EnderIO.fluidXpJuice, 2 * xp);
                b.changed = true;
                b.finished = 0;
                eu = ticks = 0;
                for (int i = 0; i < (may ? 4000 : 40) && b.finished < 2; i++) step(0);
                if (!may) {
                    refused++;
                    if (b.finished == 0 && b.job == null && b.slots[0] != null && b.slots[1] != null && b.slots[2] != null) right++;
                    else bad += "made " + mob + ", which EnderIO refuses; ";
                    continue;
                }
                int want = 0, got = 0;
                for (crazypants.enderio.machine.IMachineRecipe.ResultStack q : ((crazypants.enderio.machine.IMachineRecipe) o).getCompletedResult(1, soul, one)) {
                    want += 2 * q.item.stackSize;
                    for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (b.slots[k] != null && TileMachine.same(b.slots[k], q.item)) got += b.slots[k].stackSize;
                }
                boolean left = b.slots[0] != null || b.slots[1] != null || b.slots[2] != null || b.fluidIn[0] != null;
                if (got == want && !left && want > 0) right++;
                else if (bad.length() < 700) bad += r.getOutputStack() + " " + mob + ": " + got + " of " + want + (left ? ", left" : "") + " " + b.status + "; ";
                if (nth == 1) SelfTest.log(String.format("RIVAL Arcane Soul Vessel LuV %s: 2 in %d ticks, %.0f EU and %d mB of experience each; a Soul Binder %.0f EU and %d mB, %.0f ticks each with its best capacitor", r.getOutputStack().getDisplayName(), ticks, eu / 2, xp, r.getEnergyRequired() / 4.0, full, r.getEnergyRequired() / 32000.0));
            }
        }
        check(bad.isEmpty() && right == tried && tried > 5, "Arcane Soul Vessel: " + right + " of " + tried + " bindings as a Soul Binder makes them, " + refused + " of them refused as it refuses them, the vials come back (" + bad + ")");
        fresh(3);
        b.slots[0] = crazypants.enderio.EnderIO.itemSoulVessel.createVesselWithEntityStub("Zombie");
        boolean vialIn = b.isItemValidForSlot(0, b.slots[0]), rock = b.isItemValidForSlot(1, new ItemStack(Blocks.bedrock));
        for (int i = 0; i < 20; i++) step(0);
        check(vialIn && !rock && b.job == null && b.status == TileSoloMachine.LACKS, "Arcane Soul Vessel: takes a filled vial and waits for the rest (" + vialIn + rock + b.status + ")");

        // 2.28.0: a loot spawner's mob
        fresh(6);
        ItemStack cage = new ItemStack(com.valier.tweaks.ModBlocks.lootSpawner);
        cage.stackSize = 3;
        b.slots[0] = crazypants.enderio.EnderIO.itemSoulVessel.createVesselWithEntityStub("Creeper");
        b.slots[1] = crazypants.enderio.EnderIO.itemSoulVessel.createVesselWithEntityStub("Blaze");
        b.slots[2] = cage;
        boolean takes = b.isItemValidForSlot(2, cage);
        b.changed = true;
        b.finished = 0;
        eu = ticks = 0;
        for (int i = 0; i < 4000 && b.finished < 2; i++) step(3);
        String made = "";
        int cages = 0, empties = 0;
        for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (b.slots[k] != null) {
            if (com.valier.tweaks.SoulVials.isSpawner(b.slots[k])) {
                cages += b.slots[k].stackSize;
                made += b.slots[k].getDisplayName() + " ";
            } else if (com.valier.tweaks.SoulVials.mob(b.slots[k]) == null) empties += b.slots[k].stackSize;
        }
        check(takes && b.finished == 2 && cages == 2 && empties >= 2 && b.slots[0] == null && b.slots[1] == null && cage.stackSize == 1 && made.contains("Creeper") && made.contains("Blaze"),
            "Arcane Soul Vessel: two loot spawners get the mobs of two vials, no experience, never a third even at 4x (" + made + empties + " vials, " + b.finished + " done, " + Math.round(eu) + " EU)");

        b = solo(SoloKind.PAINTER);
        m = b;
        bad = "";
        right = tried = 0;
        ItemStack look = new ItemStack(Blocks.brick_block, 5);
        crazypants.enderio.machine.MachineRecipeInput src = crazypants.enderio.machine.MachineRecipeInput.create(1, many(look.copy(), 1));
        for (Object o : crazypants.enderio.machine.MachineRecipeRegistry.instance.getRecipesForMachine(crazypants.enderio.ModObject.blockPainter.unlocalisedName).values()) {
            crazypants.enderio.machine.IMachineRecipe r = (crazypants.enderio.machine.IMachineRecipe) o;
            int nth = 0;
            for (Object i : net.minecraft.item.Item.itemRegistry) {
                if (nth >= 3) break;
                ItemStack s = new ItemStack((net.minecraft.item.Item) i, 1, 0);
                crazypants.enderio.machine.MachineRecipeInput in = crazypants.enderio.machine.MachineRecipeInput.create(0, s);
                if (!r.isValidInput(in) || !r.isRecipe(in, src)) continue;
                crazypants.enderio.machine.IMachineRecipe.ResultStack[] out = r.getCompletedResult(1, in, src);
                if (out == null || out.length == 0 || out[0].item == null) continue;
                nth++;
                tried++;
                fresh(2);
                int n = Math.min(16, s.getMaxStackSize());
                boolean lets = b.isItemValidForSlot(0, s) && b.isItemValidForSlot(8, look);
                b.slots[0] = many(s.copy(), n);
                b.slots[8] = look.copy();
                b.changed = true;
                b.finished = 0;
                eu = ticks = 0;
                for (int k = 0; k < 4000 && (k < 20 || b.job != null); k++) step(0);
                int got = 0;
                for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (b.slots[k] != null && b.slots[k].getItem() == out[0].item.getItem() && b.slots[k].hasTagCompound()) got += b.slots[k].stackSize;
                if (lets && got == n * out[0].item.stackSize && b.slots[0] == null && b.slots[8] != null && b.slots[8].stackSize == 5) right++;
                else if (bad.length() < 700) bad += s.getDisplayName() + ": " + got + " of " + n + " " + lets + " " + b.status + "; ";
                if (tried == 1) SelfTest.log(String.format("RIVAL Arcane Veil Painter MV: %d %s in %d ticks, %.0f EU each; a Painter %.0f EU", got, out[0].item.getDisplayName(), ticks, eu / n, r.getEnergyRequired(in, src) / 4.0));
            }
        }
        check(bad.isEmpty() && right == tried && tried > 10, "Arcane Veil Painter: " + right + " of " + tried + " things painted as a Painter does, and the look stays (" + bad + ")");
    }

    private ItemStack coil(int kelvin) {
        ItemStack best = null;
        for (int i = 0; i < 16; i++) {
            ItemStack c = new ItemStack(gregtech.api.GregTechAPI.sBlockCasings5, 16, i);
            if (PlasmaWork.heat(c) >= kelvin && (best == null || PlasmaWork.heat(c) < PlasmaWork.heat(best))) best = c;
        }
        return best;
    }

    /** What a recipe uses, n times; its circuit is set. */
    private void lay(TileGrandMachine g, gregtech.api.util.GTRecipe r, int n) {
        int slot = 0;
        for (ItemStack in : r.mInputs) if (SoloSelfTest.circuit(in)) g.circuit = in.getItemDamage();
        else if (in.stackSize == 0) g.slots[slot++] = many(in.copy(), 1);
        else for (int left = in.stackSize * n; left > 0; left -= Math.min(64, in.getMaxStackSize())) g.slots[slot++] = many(in.copy(), Math.min(left, Math.min(64, in.getMaxStackSize())));
        for (int i = 0; i < r.mFluidInputs.length; i++) g.fluidIn[i] = new FluidStack(r.mFluidInputs[i], r.mFluidInputs[i].amount * n);
    }

    /** What came out of n recipes, and that nothing is left over; empty when right. */
    private String gave(TileGrandMachine g, gregtech.api.util.GTRecipe r, int n, double residue) {
        String s = "";
        for (FluidStack f : r.mFluidOutputs) {
            int got = 0, want = f.amount * n;
            if (f.getFluid() == gregtech.api.enums.Materials.DTR.mFluid) want = (int) (want * residue);
            for (FluidStack o : g.fluidOut) if (o != null && o.isFluidEqual(f)) got += o.amount;
            if (Math.abs(got - want) > n) s += got + " of " + want + " " + f.getLocalizedName() + ", ";
        }
        for (ItemStack f : r.mOutputs) {
            int got = 0;
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (g.slots[i] != null && TileMachine.same(g.slots[i], f)) got += g.slots[i].stackSize;
            if (got != f.stackSize * n) s += got + " of " + f.stackSize * n + " " + f.getDisplayName() + ", ";
        }
        for (FluidStack f : g.fluidIn) if (f != null) s += f.amount + " " + f.getLocalizedName() + " left, ";
        return s;
    }

    private void finish(TileGrandMachine g, int n, int level) {
        eu = ticks = 0;
        while (g.finished < n && ticks < 1_600_000 && (ticks < 40 || g.job != null)) step(level);
    }

    /** Every recipe of both of GregTech's plasma machines: from cables, from the wireless network, on magic and in convergence. */
    private void plasma() {
        TileGrandMachine g = stand(GrandKind.PLASMA);
        java.util.UUID team = new java.util.UUID(0x5645L, 122);
        String s = "", net = "";
        int mixed = 0, forged = 0;
        nanos = steps = 0;
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.transcendentPlasmaMixerRecipes.getAllRecipes()) {
            mixed++;
            double bill = r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.EU_MULTIPLIER, 10) * (double) r.mEUt * r.mDuration;
            fresh(13);
            g.owner = null;
            g.setMode(PlasmaWork.MIX);
            lay(g, r, 4);
            finish(g, 4, 0);
            String bad = gave(g, r, 4, 1);
            SelfTest.log(String.format("RIVAL Astral Worldheart mixes 4 x %s from cables in %d ticks for %.3f of the EU", r.mFluidOutputs[0].getLocalizedName(), ticks, eu / bill / 4));
            if (!bad.isEmpty() || eu > .803 * 4 * bill) s += r.mFluidOutputs[0].getLocalizedName() + ": " + bad + eu / bill / 4 + " of the EU, status " + g.status + "/" + g.why + "; ";
            fresh(11);
            g.owner = team;
            g.setMode(PlasmaWork.MIX);
            lay(g, r, 1000);
            java.math.BigInteger was = new java.math.BigDecimal(bill * 1000).toBigInteger();
            gregtech.common.misc.WirelessNetworkManager.setUserEU(team, was);
            finish(g, 1000, 0);
            double took = was.subtract(PlasmaWork.stored(team)).doubleValue() / bill / 1000;
            bad = gave(g, r, 1000, 1);
            if (!bad.isEmpty() || eu != 0 || took < .799 || took > .801 || ticks > 90) net += r.mFluidOutputs[0].getLocalizedName() + ": " + bad + took + " of the EU, " + eu + " from cables, " + ticks + " ticks; ";
        }
        check(mixed == 9 && s.isEmpty(), "Astral Worldheart: all " + mixed + " mixes whole, for 80% of the mixer's EU (" + s + ")");
        check(net.isEmpty(), "a thousand of each from the wireless network in under 5 seconds, GregTech's taking 5 (" + net + ")");
        gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.ZERO);

        s = "";
        String more = "", turn = "";
        double least = 99;
        for (PlasmaWork.Row o : PlasmaWork.rows()) {
            forged++;
            String name = o.r.mOutputs.length > 0 ? o.r.mOutputs[0].getDisplayName() : "";
            for (int i = 0; i < o.r.mFluidOutputs.length; i++) if (i != o.dtr && name.isEmpty()) name = o.r.mFluidOutputs[i].getLocalizedName();
            boolean trophy = o.r.mDuration > 100_000;
            int core = Math.max(11, Math.min(13, ItemVoltageCore.requiredTier(o.r.mEUt)));
            for (int level = 0; level < 4; level += 3) {
                fresh(core);
                g.owner = null;
                g.setMode(PlasmaWork.FORGE);
                g.slots[PlasmaWork.COIL] = coil(o.heat);
                lay(g, o.r, 1);
                finish(g, 1, level);
                String bad = gave(g, o.r, 1, level == 0 ? 1 : 1.5);
                double volts = ItemVoltageCore.volts(core);
                gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(o.r.mEUt).setDuration(o.r.mDuration).setEUt((long) volts).setAmperage(1).setUnlimitedTierSkips()
                    .setRecipeHeat(o.heat).setMachineHeat(PlasmaWork.heat(g.slots[PlasmaWork.COIL])).setHeatOC(true).setHeatDiscount(true).calculate();
                double bill = (double) oc.getConsumption() * oc.getDuration();
                SelfTest.log(String.format("RIVAL Astral Worldheart forges %s, %,d K, core %d x%d: %d ticks, %.3g EU; GregTech's %d ticks, %.3g EU and twice the catalyst for its first hours", name, o.heat, core, level + 1, ticks, eu, oc.getDuration(), bill));
                least = Math.min(least, level == 0 && oc.getDuration() > 20 ? oc.getDuration() / (double) ticks : 99);
                if (!bad.isEmpty() || eu > bill * .81 || ticks > oc.getDuration() / (level == 0 ? 2.0 : 6) + 2) s += name + " x" + (level + 1) + ": " + bad + ticks + " ticks, " + eu + " EU against " + oc.getDuration() + " and " + bill + ", status " + g.status + "/" + g.why + "; ";
            }
            // On the network: as many as its lanes hold
            if (!trophy && o.r.mInputs.length == 0) {
                fresh(core);
                g.owner = team;
                g.setMode(PlasmaWork.FORGE);
                g.slots[PlasmaWork.COIL] = coil(o.heat);
                lay(g, o.r, 64);
                gregtech.common.misc.WirelessNetworkManager.setUserEU(team, java.math.BigInteger.TEN.pow(24));
                finish(g, 64, 0);
                String bad = gave(g, o.r, 64, 1);
                if (!bad.isEmpty() || ticks > o.r.mDuration * .41 + 2) more += name + ": " + bad + ticks + " ticks; ";
            }
            // Convergence: catalyst for speed and residue
            if (trophy) continue;
            fresh(13);
            g.owner = null;
            g.setMode(PlasmaWork.CONVERGE);
            g.slots[PlasmaWork.COIL] = coil(13_500);
            g.slots[PlasmaWork.MATRIX] = gregtech.api.enums.ItemList.Transdimensional_Alignment_Matrix.get(1);
            lay(g, o.r, 1);
            int at = o.cat >= 0 ? o.cat : o.r.mFluidInputs.length;
            Fluid with = o.cat >= 0 ? o.r.mFluidInputs[at].getFluid() : gregtech.api.enums.Materials.ExcitedDTSC.mFluid;
            g.fluidIn[at] = new FluidStack(with, 100_000_000);
            int n = PlasmaWork.steps(g, o.r.mEUt);
            gregtech.api.util.GTRecipe want = PlasmaWork.converged(o, n, SteamRecipes.fluids(g));
            finish(g, 1, 0);
            int burnt = 100_000_000 - (g.fluidIn[at] == null ? 0 : g.fluidIn[at].amount), left = 0;
            for (FluidStack f : g.fluidOut) if (f != null && f.getFluid() == gregtech.api.enums.Materials.DTR.mFluid) left += f.amount;
            SelfTest.log(String.format("RIVAL Astral Worldheart converges %s: %d perfect overclocks, %d ticks, %,d mB of catalyst, %,d mB of residue", name, n, ticks, burnt, left));
            if (n < 1 || want == null || g.finished != 1 || burnt != want.mFluidInputs[at].amount || o.dtr >= 0 && left != want.mFluidOutputs[o.dtr].amount || ticks > Math.max(o.r.mDuration * .4 / Math.pow(4, n), .8 * o.r.mEUt * o.r.mDuration / g.amps() / g.volts()) + 3)
                turn += name + ": " + n + " overclocks, " + burnt + " catalyst, " + left + " residue in " + ticks + " ticks, status " + g.status + "/" + g.why + "; ";
        }
        check(forged >= 60 && s.isEmpty(), "Astral Worldheart: all " + forged + " forgings whole, twice as fast for 80% of the EU, on half the catalyst (" + s + ")");
        SelfTest.log(String.format("Astral Worldheart: at least %.2f times the forge's speed on one recipe at a time", least));
        check(more.isEmpty(), "64 at once from the network (" + more + ")");
        check(turn.isEmpty(), "convergence burns catalyst by GregTech's own sum and leaves its residue (" + turn + ")");
        SelfTest.log(String.format("Astral Worldheart: %.2f us a tick", nanos / 1000.0 / steps));
        check(nanos / 1000.0 / steps < 50, "a worldheart is light on the server");

        // Coils, matrix, core; what is kept over a reload
        PlasmaWork.Row o = null;
        for (PlasmaWork.Row q : PlasmaWork.rows()) if (q.heat == 12_600 && q.r.mInputs.length == 0) o = q;
        fresh(12);
        g.owner = null;
        g.setMode(PlasmaWork.FORGE);
        lay(g, o.r, 1);
        step(0);
        boolean none = g.job == null && g.why == TileSoloMachine.COILS;
        g.slots[PlasmaWork.COIL] = coil(9_000);
        g.changed = true;
        for (int i = 0; i < 25; i++) step(0);
        boolean cold = g.job == null && g.why == TileSoloMachine.COLD;
        g.setMode(PlasmaWork.CONVERGE);
        g.slots[PlasmaWork.COIL] = coil(12_600);
        g.changed = true;
        for (int i = 0; i < 25; i++) step(0);
        boolean bare = g.job == null && g.why == TileSoloMachine.LACKS;
        check(none && cold && bare, "it says when coils are missing, too cold, or the matrix is not there: " + none + cold + bare);
        fresh(10);
        g.setMode(PlasmaWork.MIX);
        g.fluidIn[0] = new FluidStack(o.r.mFluidInputs[0], 1000);
        step(0);
        check(g.job == null && g.why == TileSoloMachine.BETTER_CORE, "Astral Worldheart: a UEV core is too weak");
        fresh(12);
        g.setMode(PlasmaWork.FORGE);
        g.slots[PlasmaWork.COIL] = coil(12_600);
        lay(g, o.r, 1);
        for (int i = 0; i < 10; i++) step(0);
        g.fluidIn[19] = new FluidStack(o.r.mFluidInputs[0], 777);
        NBTTagCompound tag = new NBTTagCompound();
        g.writeToNBT(tag);
        TileGrandMachine twin = new TileGrandMachine();
        twin.readFromNBT(tag);
        check(twin.fluidIn.length == 20 && twin.fluidIn[19] != null && twin.fluidIn[19].amount == 777 && twin.slots.length > PlasmaWork.MATRIX && twin.slots[PlasmaWork.COIL] != null && twin.job != null,
            "twenty tanks, the middle tray and the work in hand are saved");
        check(!g.valid(PlasmaWork.COIL, new ItemStack(Items.redstone)) && g.valid(PlasmaWork.COIL, coil(1_801)) && g.valid(PlasmaWork.MATRIX, gregtech.api.enums.ItemList.Transdimensional_Alignment_Matrix.get(1))
            && !g.valid(PlasmaWork.MATRIX + 1, coil(1_801)), "coils and the matrix go in their places only");
    }

    private void halls() {
        String s = "";
        int n = 0;
        for (Object[] h : HALLS) {
            GrandKind k = (GrandKind) h[0];
            int mode = (Integer) h[1];
            TileGrandMachine g = stand(k);
            gregtech.api.util.GTRecipe best = null;
            int lot = 0;
            for (int pass = 0; pass < 2 && best == null; pass++) for (gregtech.api.util.GTRecipe r : GrandRecipes.map(k, mode).getAllRecipes()) { // a long one if there is one
                if (!r.mEnabled || r.mFakeRecipe || r.mDuration < (pass == 0 ? 300 : 16) || r.mDuration > (pass == 0 ? 900 : 4000) || r.mEUt < (pass == 0 ? 16 : 2) || r.mEUt > 120 || r.mSpecialValue != 0
                    || r.mFluidInputs.length > (pass == 0 ? 1 : 2) || r.mOutputs.length + r.mFluidOutputs.length == 0) continue;
                int fits = lot(r);
                if (fits < (pass == 0 ? 512 : 64)) continue;
                best = r;
                lot = fits;
                break;
            }
            if (best == null) {
                SelfTest.log("HALLS nothing plain to compare in " + k.title() + " " + k.modes()[mode]);
                continue;
            }
            n++;
            for (int tier = 3; tier <= 5; tier += 2) for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                g.mode = mode;
                int put = lot, slot = 0;
                for (ItemStack i : best.mInputs) if (SoloSelfTest.circuit(i)) g.circuit = i.getItemDamage();
                else if (i.stackSize == 0) g.slots[8] = many(i.copy(), 1);
                else for (int left = put * i.stackSize; left > 0; left -= 64) g.slots[slot++] = many(i.copy(), Math.min(64, left));
                for (int i = 0; i < best.mFluidInputs.length; i++) {
                    g.fluidIn[i] = best.mFluidInputs[i].copy();
                    g.fluidIn[i].amount *= put;
                }
                g.changed = true;
                eu = magic = ticks = 0;
                while (g.finished < put && ticks < 20_000) {
                    step(level);
                    java.util.Arrays.fill(g.slots, TileRecipeMachine.IN, TileRecipeMachine.IN + TileRecipeMachine.OUT, null);
                    java.util.Arrays.fill(g.fluidOut, null);
                    g.changed = true; // as a pipe or a tag leaves it
                }
                double speed = (Double) h[3], price = (Double) h[4], volts = ItemVoltageCore.volts(tier);
                int at = (int) Math.max(1, Math.min((Integer) h[2] * tier, 4 * volts / (best.mEUt * price)));
                gregtech.api.util.OverclockCalculator oc = new gregtech.api.util.OverclockCalculator().setRecipeEUt(best.mEUt).setDuration(best.mDuration).setDurationModifier(1 / speed).setEUtDiscount(price)
                    .setEUt((long) volts).setAmperage(4).setParallel(at).calculate();
                double theirs = Math.ceil((double) put / at) * oc.getDuration(), bill = (double) oc.getConsumption() * oc.getDuration() * put / at;
                String line = String.format("%s %s, core %d x%d: %d in %d ticks for %.0f EU and %.0f magic; GregTech's %.0f ticks, %.0f EU", k.title(), k.modes()[mode], tier, level + 1, put, ticks, eu, magic, theirs, bill);
                SelfTest.log("RIVAL " + line);
                if (g.finished < put || ticks > theirs / (level == 0 ? 2 : 7) + 2 || eu > bill * (level == 0 ? .95 : .5)) s += line + " (" + g.finished + ", status " + g.status + "); ";
            }
        }
        check(n == HALLS.length && s.isEmpty(), "the three halls: at least twice as fast as GregTech's industrial machines for less EU, more on magic (" + n + " kinds; " + s + ")");
        TileGrandMachine g = stand(GrandKind.MANUFACTORY);
        fresh(3);
        g.mode = GrandKind.SMELT;
        g.slots[0] = new ItemStack(net.minecraft.init.Blocks.iron_ore, 64);
        g.slots[1] = new ItemStack(net.minecraft.init.Blocks.cobblestone, 64); // not sand: this pack's furnaces make no glass of it
        ItemStack stone = net.minecraft.item.crafting.FurnaceRecipes.smelting().getSmeltingResult(g.slots[1]);
        SelfTest.log("HALLS a furnace makes of sand: " + net.minecraft.item.crafting.FurnaceRecipes.smelting().getSmeltingResult(new ItemStack(net.minecraft.init.Blocks.sand)) + ", of cobblestone: " + stone);
        int iron = run(new ItemStack(Items.iron_ingot), 0, 400);
        int second = (int) items - iron; // they may follow each other within one run
        for (int i = 0; i < 100 && stone != null && second < 64; i++) second += run(stone.copy(), 0, 400); // a batch of its own
        check(iron == 64 && second == 64 && g.slots[0] == null && g.slots[1] == null, "the Cinder Manufactory smelts whatever lies in it (" + iron + " iron, " + second + " stone, left " + g.slots[0] + " and " + g.slots[1] + ", status " + g.status + ")");
        fresh(3);
        g.mode = 4;
        g.tags[TileRecipeMachine.TAG_IN] = "";
        ItemStack[] many = new ItemStack[12];
        for (int i = 0; i < many.length; i++) many[i] = new ItemStack(Items.dye, 1, i);
        g.slots[TileRecipeMachine.IN + 3] = new ItemStack(Items.apple);
        boolean no = g.fits(many, null, 1);
        g.slots[TileRecipeMachine.IN + 3] = null;
        check(!no && g.fits(many, null, 1), "a recipe with more kinds of output than places starts once they are empty");
    }

    private void billing() {
        String s = "";
        TileGrandMachine g = stand(GrandKind.CLEANROOM);
        for (int i = 0; i < 3; i++) {
            fresh(5);
            double fee = g.drain(3) * 20, had = i == 0 ? fee - 1 : i == 1 ? fee : 0;
            int top = 0;
            g.charge = had;
            g.level = 0; // shown until the next pulse
            for (int n = 0; n < 20; n++) {
                g.eu = g.euCap();
                g.overclock = 3;
                time();
                top = Math.max(top, g.level);
            }
            if (g.status != TileRecipeMachine.RUNNING || top != (i == 1 ? 3 : 0) || Math.abs(g.charge - (i == 1 ? 0 : had)) > .001) s += "cleanroom with " + had + " of " + fee + ": level " + top + ", " + g.charge + " left, status " + g.status + "; ";
        }
        t.clear();
        m = solo(SoloKind.CHARGER);
        fresh(5);
        m.charge = 5000;
        for (int n = 0; n < 40; n++) {
            m.eu = m.euCap();
            m.overclock = 3;
            time();
        }
        if (m.charge != 5000) s += "an empty charger spends " + (5000 - m.charge) + "; ";
        check(s.isEmpty(), "Machines that work in pulses pay for a whole pulse of magic or for none (" + s + ")");
    }

    /** Clears a place of its own that a taller machine before it may have left full: this deep, this far across, this high. */
    private void air(TileGrandMachine g, int d, int a, int up) {
        int[] o = Shape.offset(g.facing, a, up + 1, d);
        t.world.setBlockToAir(g.xCoord + o[0], g.yCoord + o[1], g.zCoord + o[2]);
    }

    private NBTTagCompound jobFluids() {
        NBTTagCompound tag = new NBTTagCompound();
        for (int i = 0; m.job != null && i < m.job.fluid.length; i++) tag.setTag("" + i, m.job.fluid[i].writeToNBT(new NBTTagCompound()));
        return tag;
    }

    private void cell() {
        TileGrandMachine g = stand(GrandKind.OXIDE);
        Sink out = sink(g, 1000);
        net.minecraftforge.fluids.Fluid air = gregtech.api.enums.Materials.Oxygen.getGas(1L).getFluid(), gas = null;
        SoloWork w = GrandWork.of(GrandKind.OXIDE);
        for (int id = 1; id < 6000 && gas == null; id++) {
            net.minecraftforge.fluids.Fluid q = net.minecraftforge.fluids.FluidRegistry.getFluid(id);
            if (q != null && q != air && w.takes(q)) gas = q;
        }
        String s = "";
        for (int grade = 1; grade < 3; grade++) for (int level = 0; level < 4; level += 3) {
            fresh(grade + 3);
            g.eu = 0;
            g.slots[0] = gregtech.api.enums.ItemList.Hatch_Maintenance.get(1);
            for (int i = 1; i < 4; i++) g.slots[i] = new ItemStack(grade == 1 ? kekztech.common.Blocks.yszUnit : kekztech.common.Blocks.gdcUnit, 1);
            g.slots[4] = grade == 1 ? null : kekztech.common.TileEntities.sofc2.getStackForm(1);
            g.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(gas, 4_000_000);
            g.fluidIn[1] = new net.minecraftforge.fluids.FluidStack(air, 4_000_000);
            g.changed = true;
            out.amps = 1000;
            int warm = (grade == 1 ? 250 : 50) * 10;
            for (int i = 0; i < warm; i++) {
                g.overclock = 0;
                time();
            }
            double had = out.got, burnt = g.fluidIn[0].amount, breath = g.fluidIn[1].amount, kept = g.eu, steam = 0;
            nanos = steps = 0;
            out.most = out.volts = 0;
            for (int i = 0; i < 1000; i++) {
                g.overclock = level;
                g.charge = level > 0 ? 10_000 : 0;
                time();
                for (int k = 0; k < g.fluidOut.length; k++) if (g.fluidOut[k] != null) {
                    steam += g.fluidOut[k].amount;
                    g.fluidOut[k] = null;
                    g.changed = true;
                }
                if (i == 504) reload();
            }
            double each = (out.got - had) / (level + 1.0) / 100, want = grade == 1 ? 40_960 : 491_520;
            burnt = (burnt - g.fluidIn[0].amount) / 100;
            breath = (breath - g.fluidIn[1].amount) / 100;
            SelfTest.log(String.format("RIVAL Aether Oxide Cell %d x%d: %.0f EU a tick (GregTech's %.0f), %.0f EU of its own from %.1f mB of %s and %.0f of oxygen (GregTech's %.0f), %.0f mB of steam, at most %d A, %.2f us a tick", grade, level + 1, each * (level + 1) / 10, want / 20, each, burnt, gas.getName(), breath, want, steam / 100, out.most, nanos / 1000.0 / steps));
            if (Math.abs(each - want * 1.1) > want * .02 || Math.abs(steam / 100 - (grade == 1 ? 20_000 : 96_000)) > 1000 || breath != (grade == 1 ? 100 : 2000) || out.volts != g.volts()) s += grade + " x" + (level + 1) + ": " + each + " EU, " + steam / 100 + " steam, " + breath + " oxygen, status " + g.status + "; ";
            out.amps = 0; // nobody takes any
            for (int i = 0; i < 200; i++) time();
            int rest = g.fluidIn[0].amount;
            for (int i = 0; i < 400; i++) time();
            if (g.fluidIn[0].amount != rest || g.eu > g.euCap()) s += "burns for nobody; ";
            out.amps = 1000; // the steam has nowhere to go
            for (int k = 0; k < g.fluidOut.length; k++) g.fluidOut[k] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, g.fluidCap());
            g.changed = true;
            for (int i = 0; i < 100; i++) time();
            rest = g.fluidIn[0].amount;
            for (int i = 0; i < 400; i++) time();
            if (g.fluidIn[0].amount != rest) s += "burns without room for its steam; ";
            java.util.Arrays.fill(g.fluidOut, null);
            g.changed = true;
            for (int i = 0; i < 40; i++) time();
            if (g.fluidIn[0].amount == rest) s += "doesn't go on when there is room, status " + g.status + "; ";
        }
        check(s.isEmpty(), "Aether Oxide Cell: both grades give a tenth more EU for the same gas at twice the pace, four times as much on magic for no more gas, through a reload, a blocked load and full steam tanks (" + s + ")");
    }

    private void mantle() {
        stand(GrandKind.THERMAL_WELL);
        int x = m.xCoord, z = m.zCoord - 1;
        Block floor = t.world.getBlock(x, 0, z);
        t.world.setBlock(x, 0, z, Blocks.bedrock, 0, 2);
        ItemStack pipe = gregtech.api.util.GTModHandler.getIC2Item("miningPipe", 1);
        net.minecraftforge.fluids.FluidStack water = gregtech.api.util.GTModHandler.getDistilledWater(1), cold = gregtech.api.util.GTModHandler.getIC2Coolant(1);
        String s = "";
        for (int mode = 0; mode < 2; mode++) for (int level : new int[] { 0, 3 }) {
            fresh(3);
            ((TileGrandMachine) m).setMode(mode);
            for (int i = 0; i < 300; i++) {
                m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(mode == 0 ? water : cold, 100_000);
                step(level);
                if (i == 40) for (int k = 0, left = m.yCoord; left > 0; k++, left -= 64) { // it waits until the pipes are in
                    if (m.job != null) s += "ran without pipes; ";
                    m.slots[k] = pipe.copy();
                    m.slots[k].stackSize = Math.min(64, left);
                }
            }
            eu = magic = ticks = 0;
            nanos = steps = 0;
            long made = 0, used = 0;
            for (int i = 0; i < 4000; i++) {
                m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(mode == 0 ? water : cold, 100_000);
                step(level);
                used += 100_000 - (m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount);
                for (int k = 0; k < m.fluidOut.length; k++) if (m.fluidOut[k] != null) {
                    made += m.fluidOut[k].amount;
                    m.fluidOut[k] = null;
                }
                if (i == 2000) reload();
            }
            double rate = made / 4000.0, theirs = mode == 0 ? 25600 : 192;
            SelfTest.log(String.format("RIVAL Mantle Well, %s x%d: %.0f mB a tick from %.0f for %.0f EU (GregTech's %.0f for 480), %.2f magic a tick, %.2f us a tick", mode == 0 ? "steam" : "coolant", level + 1, rate, used / 4000.0, eu / 4000, theirs, magic / 4000, nanos / 1000.0 / steps));
            if (rate < theirs * (level == 0 ? 1.85 : 7) || eu / Math.max(1, made) > 480 / theirs * .34 || level > 0 != magic > 0) s += mode + " x" + (level + 1) + ": " + rate + " a tick; ";
        }
        fresh(3);
        t.world.setBlock(x, 0, z, Blocks.stone, 0, 2);
        for (int y = 1; y < 6; y++) if (t.world.getBlock(x, y, z) == Blocks.bedrock) t.world.setBlock(x, y, z, Blocks.stone, 0, 2);
        for (int k = 0; k < 4; k++) {
            m.slots[k] = pipe.copy();
            m.slots[k].stackSize = 64;
        }
        m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(water, 100_000);
        for (int i = 0; i < 40; i++) step(0);
        boolean dry = m.job == null && m.fluidIn[0].amount == 100_000;
        t.world.setBlock(x, 0, z, floor, 0, 2);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) step(0);
        check(s.isEmpty() && dry, "Mantle Well: twice GregTech's steam and hot coolant for a third of the EU, four times that on magic, not without pipes or bedrock (" + s + dry + ")");
    }

    // ---- 54 ---------------------------------------------------------------------------------------------------------------------

    private void bridge() {
        m = solo(SoloKind.BEAM);
        String s = "";
        int x = m.xCoord, y = m.yCoord, z = m.zCoord + 40;
        ItemStack hatch = gregtech.api.enums.ItemList.Hatch_Energy_HV.get(1);
        t.world.setBlock(x, y, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[hatch.getItemDamage()].getTileEntityBaseType(), 3);
        gregtech.api.metatileentity.BaseMetaTileEntity to = (gregtech.api.metatileentity.BaseMetaTileEntity) t.world.getTileEntity(x, y, z);
        NBTTagCompound none = new NBTTagCompound();
        to.setInitialValuesAsNBT(none, (short) hatch.getItemDamage());
        check(!TransferWork.edit(m, "1, 2") && !TransferWork.edit(m, "1, 300, 2") && TransferWork.edit(m, x + ", " + y + ", " + z), "Lumen Bridge: takes a place, refuses nonsense");
        SoloSelfTest.tier(m, 3);
        m.slots[TileSoloMachine.CORE] = null;
        double theirs = 512 + 512 * TransferWork.loss(0, 0, 40, false, gregtech.common.config.MachineStats.microwaveEnergyTransmitter.maxLoss, gregtech.common.config.MachineStats.microwaveEnergyTransmitter.maxLossDistance) / 100;
        long hv = to.getInputAmperage();
        for (int level : new int[] { 0, 3 }) {
            nanos = steps = 0;
            magic = 0;
            double paid = 0, got = 0;
            int n = 200;
            for (int i = 0; i < n; i++) {
                m.overclock = level;
                m.charge = 1000;
                double had = m.eu = m.euCap();
                to.decreaseStoredEnergyUnits(to.getStoredEU(), true);
                t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
                to.updateEntity();
                long from = System.nanoTime();
                m.updateEntity();
                nanos += System.nanoTime() - from;
                steps++;
                got += to.getStoredEU();
                paid += had - m.eu;
                magic += 1000 - m.charge;
                if (i == 100) {
                    NBTTagCompound tag = new NBTTagCompound();
                    m.writeToNBT(tag);
                    m.readFromNBT(tag);
                }
            }
            double each = paid / Math.max(1, got / 512);
            SelfTest.log(String.format("RIVAL Lumen Bridge x%d: %.0f EU a tick into an HV hatch taking %d A, %.1f EU a packet of 512 (GregTech's 512 a tick, %.0f), %.1f magic a tick, %.2f us a tick", level + 1, got / n, hv, each, theirs, magic / n, nanos / 1000.0 / steps));
            if (got / n < 512 * Math.min(hv, 4) * .9 || each >= theirs || each < 512 || level > 0 != magic > 0 && hv > 4) s += "x" + (level + 1) + ": " + got / n + " a tick at " + each + "; ";
        }
        // one of ours, at its own voltage; a full one; and one that is gone
        t.world.setBlock(x, y, z, Blocks.air);
        TileSoloMachine bridge = m, other = null;
        other = t.machine(SoloKind.BENDER, x, z);
        other.owner = SoloSelfTest.OWNER;
        other.eu = 0;
        bridge.overclock = 0;
        for (int i = 0; i < 60; i++) {
            bridge.eu = bridge.euCap();
            t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
            bridge.updateEntity();
        }
        boolean mine = other.eu > 0 && other.eu <= other.euCap() + 32;
        t.world.setBlock(x, y, z, Blocks.air);
        hatch = tectech.thing.CustomItemList.eM_energyMulti16_EV.get(1); // it takes 16 A and more
        t.world.setBlock(x, y, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[hatch.getItemDamage()].getTileEntityBaseType(), 3);
        to = (gregtech.api.metatileentity.BaseMetaTileEntity) t.world.getTileEntity(x, y, z);
        to.setInitialValuesAsNBT(none, (short) hatch.getItemDamage());
        SoloSelfTest.tier(bridge, 4);
        for (int level : new int[] { 0, 3 }) {
            double most = 0, paid = 0;
            magic = 0;
            for (int i = 0; i < 60; i++) {
                bridge.eu = bridge.euCap();
                bridge.charge = 1000;
                bridge.overclock = level;
                to.decreaseStoredEnergyUnits(to.getStoredEU(), true);
                t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
                to.updateEntity();
                bridge.updateEntity();
                if (to.getStoredEU() > most) paid = (bridge.euCap() - bridge.eu) / to.getStoredEU();
                most = Math.max(most, to.getStoredEU());
                magic += 1000 - bridge.charge;
            }
            SelfTest.log(String.format("RIVAL Lumen Bridge x%d at EV: %.0f EU a tick into a hatch that takes %d A of 2,048 V, %.1f%% lost, %.1f magic a tick (GregTech's 2,048 a tick, 10%% lost)", level + 1, most, to.getInputAmperage(), paid * 100 - 100, magic / 60));
            if (most < 2048 * Math.min(to.getInputAmperage(), level == 0 ? 4 : 16) || level > 0 != magic > 0) s += "x" + (level + 1) + " gave " + most + " for " + magic + "; ";
        }
        bridge.overclock = 0;
        t.world.setBlock(x, y, z, Blocks.air);
        double was = 0;
        for (int i = 0; i < 40; i++) {
            if (i == 20) was = bridge.eu;
            bridge.updateEntity();
        }
        boolean gone = bridge.eu == was && bridge.used == 0;
        TransferWork.edit(bridge, "");
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) tick(0);
        check(s.isEmpty() && mine && gone, "Lumen Bridge: more packets than GregTech's for less loss, to GregTech's and our blocks, nothing spent without a receiver (" + s + mine + gone + ")");
    }

    // ---- 51 ---------------------------------------------------------------------------------------------------------------------

    private void grout() {
        stand(GrandKind.BACKFILL);
        int cx = m.xCoord, cz = m.zCoord - 1, top = m.yCoord;
        String s = "";
        net.minecraftforge.fluids.FluidStack mix = gregtech.api.enums.Materials.Concrete.getMolten(1);
        for (int run = 0; run < 3; run++) {
            // a pit of 7 x 7 x 6 under it, a puddle on its floor, a pillar in it, on rock
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 1; y <= 7; y++) {
                boolean pit = Math.abs(x) <= 3 && Math.abs(z) <= 3 && y <= 6;
                t.world.setBlock(cx + x, top - y, cz + z, !pit || x == 2 && z == 2 ? Blocks.stone : y == 6 && x < 0 ? Blocks.water : Blocks.air, 0, 2);
            }
            int free = 48 * 6 - (run == 1 ? 21 : 0), level = run == 2 ? 3 : 0;
            fresh(run == 2 ? 4 : 2);
            ((TileGrandMachine) m).setMode(run == 1 ? 1 : 0);
            m.circuit = 3;
            eu = magic = ticks = 0;
            nanos = steps = 0;
            boolean cut = false, waits = true;
            for (int i = 0; i < 20_000; i++) {
                if (m.fluidIn[0] == null || m.fluidIn[0].amount < 2000) m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(mix, 4000);
                step(level);
                if (i == 300) { // a restart
                    reload();
                    cut = true;
                }
                if (((TileGrandMachine) m).own.getBoolean("Full")) break;
            }
            int full = 0, water = 0, stone = 0, out = 0;
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 1; y <= 7; y++) {
                Block b = t.world.getBlock(cx + x, top - y, cz + z);
                if (b == GregTechAPI.sBlockConcretes) full++;
                if (b == Blocks.water || b == Blocks.flowing_water) water++;
                if (b == Blocks.stone) stone++;
            }
            int theirs = run == 2 ? 15 : 60;
            SelfTest.log(String.format("RIVAL Grout Spire at %s x%d: %d blocks in %d ticks, %.0f EU a block (GregTech's %d ticks and %d EU a block), %.0f magic, %.1f us a block", run == 2 ? "EV" : "MV", level + 1, full, ticks, eu / Math.max(1, full), theirs, run == 2 ? 23040 : 5760, magic, nanos / 1000.0 / Math.max(1, full)));
            if (run == 1 ? full > free || full < free - 45 : full != free) s += "run " + run + ": " + full + " of " + free + " filled; "; // the puddle spreads
            if (stone != 121 * 7 - 48 * 6 || run != 1 && water > 0 || run == 1 && water == 0) s += "run " + run + ": " + stone + " stone, " + water + " water; ";
            if (ticks > full * theirs / 2 || eu > full * 2000.0) s += "run " + run + " is slow; ";
        }
        check(s.isEmpty(), "Grout Spire: fills a pit from the floor, water too unless told not to, leaves stone, over a restart, at twice GregTech's speed for a third of the EU (" + s + ")");
        // a place taken while it pours, with the tank full again: no concrete is lost
        fresh(2);
        ((TileGrandMachine) m).setMode(0);
        m.circuit = 1;
        t.world.setBlockToAir(cx, top - 1, cz);
        m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(mix, m.fluidCap());
        for (int i = 0; i < 40 && m.job == null; i++) step(0);
        boolean poured = m.job != null;
        t.world.setBlock(cx, top - 1, cz, Blocks.stone, 0, 2);
        m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(mix, m.fluidCap() - 44);
        for (int i = 0; i < 60 && m.job != null; i++) step(0);
        reload();
        int owed = ((TileGrandMachine) m).own.getInteger("Credit"), has = m.fluidIn[0].amount;
        check(poured && owed == 100 && has == m.fluidCap(), "Grout Spire: gives back the concrete of a place that was taken, full tank or not (" + poured + ", " + owed + " owed, " + has + " in the tank)");
        // no concrete, and nothing left to do
        fresh(2);
        m.circuit = 3;
        for (int i = 0; i < 30; i++) step(0);
        boolean idle = m.job == null;
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) step(0);
        check(idle, "Grout Spire: waits without concrete");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 1; y <= 7; y++) t.world.setBlock(cx + x, top - y, cz + z, y > 3 ? Blocks.stone : Blocks.air, 0, 2);
    }

    // ---- 49 ---------------------------------------------------------------------------------------------------------------------

    private static final String IN = "vtlate_blocks", OUT = "vtlate_done";

    private void turns(int n, int level) {
        for (int i = 0; i < n; i++) {
            m.eu = m.euCap();
            tick(level);
        }
    }

    private void condenser() {
        GTRecipe iron = null;
        int holes = 0;
        String let = "";
        stand(GrandKind.CONDENSER);
        fresh(12);
        for (GTRecipe r : RecipeMaps.neutroniumCompressorRecipes.getAllRecipes()) {
            if (r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.COMPRESSION_TIER, 0) > 0) {
                holes++;
                if (SoloRecipes.refuses(m, r) == 0) let += r.mOutputs[0].getDisplayName() + "; ";
            } else if (r.mInputs.length == 1 && r.mInputs[0].getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.iron_block) && r.mInputs[0].stackSize == 7296) iron = r;
        }
        check(holes > 0 && let.isEmpty(), "Void Matter Condenser: leaves the " + holes + " black hole recipes to GregTech's machine (" + let + ")");
        check(iron != null, "the iron singularity is 7,296 iron blocks");
        if (iron == null) return;
        serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
        boolean mine = u.getPlayer(SoloSelfTest.OWNER) == null;
        if (mine) u.players.put(SoloSelfTest.OWNER, new serverutils.lib.data.ForgePlayer(u, SoloSelfTest.OWNER, "vtlate"));
        String sc = String.valueOf(com.valier.tweaks.pipe.TeamScope.of(SoloSelfTest.OWNER));
        com.valier.tweaks.storage.BarrelChannels d = com.valier.tweaks.storage.BarrelChannels.get();
        try {
            com.valier.tweaks.storage.ChannelRig.clear("vtlate_");
            int tier = Math.max(1, SoloSelfTest.tierFor(iron)), x = m.xCoord + 6, z = m.zCoord + 4, n = 24;
            ItemStack one = new ItemStack(Blocks.iron_block);
            String err = "" + com.valier.tweaks.storage.ChannelRig.items(t.world, x, t.y, z, SoloSelfTest.OWNER, IN, one, 7296 * n + 100)
                + com.valier.tweaks.storage.ChannelRig.items(t.world, x + 1, t.y, z, SoloSelfTest.OWNER, OUT, iron.mOutputs[0], 1);
            String s = "";
            long left = com.valier.tweaks.storage.ChannelRig.items(sc, IN);
            for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                m.setTag(TileRecipeMachine.TAG_IN, IN);
                m.setTag(TileRecipeMachine.TAG_OUT, OUT);
                long was = com.valier.tweaks.storage.ChannelRig.items(sc, OUT), stock = com.valier.tweaks.storage.ChannelRig.items(sc, IN);
                nanos = steps = 0;
                int at = 0;
                boolean cut = false;
                while (at < 4000 && com.valier.tweaks.storage.ChannelRig.items(sc, OUT) - was < stock / 7296) {
                    turns(1, level);
                    at++;
                    if (!cut && m.job != null && m.job.done > 2) { // a restart in the middle
                        reload();
                        cut = true;
                    }
                }
                turns(200, level);
                long made = com.valier.tweaks.storage.ChannelRig.items(sc, OUT) - was;
                NBTTagCompound o = d.condenserOrder(m.owner + ":" + t.world.provider.dimensionId + ":" + m.xCoord + ":" + m.yCoord + ":" + m.zCoord);
                int held = o == null ? 0 : o.getInteger("Stored");
                left = com.valier.tweaks.storage.ChannelRig.items(sc, IN);
                double theirs = Math.ceil(n / 8.0) * iron.mDuration;
                SelfTest.log(String.format("RIVAL Void Matter Condenser x%d at tier %d: %d iron singularities in %d ticks from a barrel (GregTech's 8 at a time: %.0f), %.2f us a tick", level + 1, tier, made, at, theirs, nanos / 1000.0 / steps));
                if (made != n || held != stock - n * 7296L || left != 0 || !cut || at > theirs) s += "x" + (level + 1) + " " + made + " made, " + held + " held, " + left + " left, " + cut + ", " + at + " ticks, status " + m.status + "; ";
                // what is held comes back when it is cancelled, or broken
                net.minecraftforge.common.util.FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.get(t.world, new com.mojang.authlib.GameProfile(SoloSelfTest.OWNER, "vtlate"));
                p.setPosition(m.xCoord + 2.5, m.yCoord, m.zCoord + 2.5);
                if (level == 0) {
                    p.setSneaking(true);
                    CondenserWork.click((TileGrandMachine) m, p);
                    p.setSneaking(false);
                    if (!m.tags[TileRecipeMachine.TAG_IN].isEmpty()) s += "still names its barrel; ";
                } else {
                    t.world.setBlock(m.xCoord, m.yCoord, m.zCoord, Blocks.air, 0, 3);
                }
                long back = com.valier.tweaks.storage.ChannelRig.items(sc, IN);
                if (back != stock - n * 7296L || d.condenserOrder(m.owner + ":" + t.world.provider.dimensionId + ":" + m.xCoord + ":" + m.yCoord + ":" + m.zCoord) != null) s += "x" + (level + 1) + " gave back " + back + "; ";
                d.condenserFill(sc, IN, one, 7296L * n + 100);
            }
            check("nullnull".equals(err) && s.isEmpty(), "Void Matter Condenser: " + n + " iron singularities from one barrel into another, over a restart, sooner than GregTech's, and what is held comes back (" + err + s + ")");
        } finally {
            com.valier.tweaks.storage.ChannelRig.clear("vtlate_");
            if (mine) u.players.remove(SoloSelfTest.OWNER);
        }
    }

    // ---- 50 ---------------------------------------------------------------------------------------------------------------------

    private void vesper() {
        SoloKind[] kinds = { SoloKind.MAGIC_CONVERTER, SoloKind.MAGIC_CONVERTER_MV, SoloKind.MAGIC_CONVERTER_HV };
        String s = "";
        int fuels = 0, wet = 0;
        for (int k = 0; k < 3; k++) for (int level = 0; level < 4; level += 3) {
            int eff = 95 - 5 * k, volts = 32 << 2 * k, all = 0;
            m = solo(kinds[k]);
            Sink sink = sink(m, 1000);
            for (GTRecipe r : RecipeMaps.magicFuels.getAllRecipes()) {
                boolean dry = r.mInputs.length == 1 && r.mInputs[0] != null;
                double worth = r.mSpecialValue * 10.0 * eff * 1.1;
                net.minecraftforge.fluids.FluidStack held = dry ? gregtech.api.util.GTUtility.getFluidForFilledItem(r.mInputs[0], true) : null;
                if (held != null) worth *= held.amount / 1000.0;
                if (!dry || worth > 1500.0 * 4 * volts) continue; // the long ones burn alike
                ItemStack in = r.mInputs[0].copy();
                in.stackSize = 1;
                SoloSelfTest.fresh(m);
                m.ledger = null;
                m.slots[0] = in;
                m.changed = true;
                sink.got = sink.most = 0;
                int n = 0;
                while (n < 1700 && (m.slots[0] != null || m.ledger().milli >= volts * 1000L || n < 40)) {
                    tick(level);
                    n++;
                }
                double got = sink.got / (level + 1.0) + m.ledger().milli / 1000.0;
                boolean cell = net.minecraftforge.fluids.FluidContainerRegistry.isFilledContainer(in), back = r.mOutputs.length == 0 && (!cell || m.slots[TileRecipeMachine.IN] != null) || r.mOutputs.length > 0 && m.slots[TileRecipeMachine.IN] != null && TileMachine.same(m.slots[TileRecipeMachine.IN], r.mOutputs[0]) && m.slots[TileRecipeMachine.IN].stackSize == r.mOutputs[0].stackSize;
                all++;
                if (Math.abs(got - worth) > 1 || m.slots[0] != null || !back || sink.most > 4 * (level + 1) || worth > 8 * volts && sink.most < 4 * (level + 1) || sink.volts != volts) s += kinds[k].title() + " x" + (level + 1) + " " + in.getDisplayName() + " " + (long) got + " of " + (long) worth + " at " + sink.most + " A of " + sink.volts + " V, back " + back + "; ";
            }
            fuels = Math.max(fuels, all);
            for (int id = 1; id < 6000 && level == 0; id++) { // a fluid it takes
                net.minecraftforge.fluids.Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid(id);
                if (f == null || !SoloWork.of(kinds[k]).takes(f)) continue;
                wet++;
                SoloSelfTest.fresh(m);
                m.ledger = null;
                m.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(f, 100);
                m.changed = true;
                sink.got = 0;
                for (int i = 0; i < 1000; i++) tick(0);
                if (sink.got == 0) s += kinds[k].title() + " gets nothing from " + f.getName() + "; ";
                break;
            }
            sink.amps = 0; // nobody takes any: it burns nothing
            SoloSelfTest.fresh(m);
            m.ledger = null;
            for (GTRecipe r : RecipeMaps.magicFuels.getAllRecipes()) if (r.mInputs.length == 1 && r.mInputs[0] != null && m.slots[0] == null && SoloWork.of(kinds[k]).takes(null, 0, r.mInputs[0])) m.slots[0] = r.mInputs[0].copy();
            m.changed = true;
            for (int i = 0; i < 60; i++) tick(0);
            if (m.slots[0] == null || m.ledger().milli != 0) s += kinds[k].title() + " burns for nobody; ";
            t.clear();
        }
        check(fuels > 0 && s.isEmpty(), "Vesper generators: " + fuels + " magic fuels and " + wet + " fluids give a tenth more EU than GregTech's converters at 4 A, 16 on magic, and give the empties back (" + (s.length() > 800 ? s.substring(0, 800) : s) + ")");
        m = solo(SoloKind.MAGIC_CONVERTER_HV);
        sink(m, 1000);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) {
            if (m.slots[0] == null) for (GTRecipe r : RecipeMaps.magicFuels.getAllRecipes()) if (r.mInputs.length == 1 && r.mInputs[0] != null && r.mSpecialValue > 50 && SoloWork.of(m.kind()).takes(null, 0, r.mInputs[0])) {
                m.slots[0] = r.mInputs[0].copy();
                break;
            }
            Arrays.fill(m.slots, TileRecipeMachine.IN, TileRecipeMachine.IN + TileRecipeMachine.OUT, null);
            tick(0);
        }
    }

    // ---- 48 ---------------------------------------------------------------------------------------------------------------------

    private void court(int shell, int casing, int coil, int pipe) {
        Block custom = gtPlusPlus.core.block.ModBlocks.blockCustomMachineCasings;
        Object[][] metal = { { custom, 0 }, { GregTechAPI.sBlockCasings2, 0 }, { custom, 1 }, { GregTechAPI.sBlockCasings4, 1 }, { GregTechAPI.sBlockCasings4, 2 }, { GregTechAPI.sBlockCasings4, 0 }, { custom, 2 }, { custom, 3 } };
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int far = Math.max(Math.abs(dx), Math.abs(dz));
            boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
            for (int i = far == 3 && !(corner && dz == -3) ? 1 : 0; i <= 6; i++) {
                if (corner || i == 6) put(dx, i, dz - 3, (Block) metal[shell][0], (Integer) metal[shell][1]);
                else if (i == 0 || far == 2 && (i == 1 || i == 5)) put(dx, i, dz - 3, GregTechAPI.sBlockCasings1, casing);
                else if (far <= 1) put(dx, i, dz - 3, i % 2 == 1 ? GregTechAPI.sBlockCasings5 : GregTechAPI.sBlockCasings2, i % 2 == 1 ? coil : 11 + pipe);
                else put(dx, i, dz - 3, Blocks.air, 0);
            }
        }
        ((TileGrandMachine) m).live = null;
    }

    private boolean stock(GTRecipe r, int p) {
        int n = 0;
        for (ItemStack q : r.mInputs) {
            if (gregtech.api.util.GTUtility.isAnyIntegratedCircuit(q)) m.circuit = q.getItemDamage();
            else {
                boolean fixed = q.stackSize == 0;
                if (q.stackSize * p > q.getMaxStackSize()) return false;
                ItemStack in = q.copy();
                in.stackSize = fixed ? 1 : q.stackSize * p;
                m.slots[fixed ? 8 : n++] = in;
            }
        }
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            m.fluidIn[i] = r.mFluidInputs[i].copy();
            m.fluidIn[i].amount *= p;
        }
        m.changed = true;
        return true;
    }

    private void chemical() {
        stand(GrandKind.CHEMICAL);
        int all = 0, wide = 0, above = 0;
        double faster = 1e9, use = 0;
        String s = "";
        GTRecipe acid = null, worn = null;
        for (GTRecipe r : RecipeMaps.chemicalPlantRecipes.getAllRecipes()) {
            if (r.mFakeRecipe || r.mHidden || !r.mEnabled) continue;
            int tier = Math.max(2, SoloSelfTest.tierFor(r));
            if (tier > ItemVoltageCore.MAX) {
                above++;
                continue;
            }
            boolean cat = false;
            for (ItemStack q : r.mInputs) cat |= gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.chemplant.MTEChemicalPlant.isCatalyst(q);
            court(r.mSpecialValue, Math.min(9, tier), 0, 1);
            fresh(tier);
            if (!stock(r, 1)) {
                wide++;
                continue;
            }
            all++;
            if (cat && worn == null && r.mOutputs.length < 3) worn = r;
            if (acid == null && !cat && r.mInputs.length == 2 && r.mFluidInputs.length == 1) acid = r;
            int got = r.mOutputs.length == 0 ? run(null, 0, 400_000) : run(r.mOutputs[0], 0, 400_000), wet = 0, due = r.mOutputs.length == 0 ? 0 : r.mOutputs[0].stackSize;
            for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) wet += m.fluidOut[i].amount;
            int want = 0;
            for (int i = 0; i < r.mFluidOutputs.length; i++) want += r.mFluidOutputs[i].amount;
            double theirs = 2.0 * r.mDuration / 1, raw = r.mEUt * theirs; // cupronickel: twice the listed time
            for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(tier) && theirs > 1; v *= 4) theirs = Math.max(1, theirs / 2);
            if (theirs > 8) faster = Math.min(faster, theirs / ticks);
            use = Math.max(use, eu / raw);
            if ((r.mOutputs.length > 0 && r.getOutputChance(0) == 10000 && got < due) || wet < want && r.mFluidOutputs.length > 0 && r.getFluidOutputChance(0) == 10000 || ticks > Math.max(2, theirs / 2) || eu > raw * .5)
                s += (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + " " + got + "/" + due + " and " + wet + "/" + want + " mB in " + ticks + " of " + (int) theirs + ", " + (int) (eu / raw * 100) + "% EU, tier " + r.mSpecialValue + ", status " + m.status + "; ";
        }
        SelfTest.log(String.format("RIVAL Alembic Court: %d recipes, at least %.1f times as fast as the Chemical Plant with the same blocks, at most %.0f%% of its EU; %d with more than a stack, %d above UXV", all, faster, use * 100, wide, above));
        check(all > 20 && s.isEmpty(), "Alembic Court: " + all + " Chemical Plant recipes, at least twice as fast for half the EU (" + (s.length() > 700 ? s.substring(0, 700) : s) + ")");

        // a catalyst lasts fifty runs with the first pipes, and its carrier comes back once
        ItemStack carrier = gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.EmptyCatalystCarrier.get(1);
        int runs = 0, back = 0;
        if (worn != null) {
            int tier = Math.max(2, SoloSelfTest.tierFor(worn));
            court(worn.mSpecialValue, Math.min(9, tier), 0, 1);
            fresh(tier);
            stock(worn, 1);
            ItemStack cat = m.slots[8];
            long from = m.finished;
            for (int i = 0; i < 80 && m.slots[8] != null; i++) {
                stock(worn, 1);
                m.slots[8] = cat;
                back += run(carrier, 0, 400_000);
                cat = m.slots[8];
            }
            runs = (int) (m.finished - from);
        }
        check(runs == 50 && back == 1, "Alembic Court: a catalyst lasts 50 runs, and its carrier comes back once (" + runs + ", " + back + ")");
        if (acid == null) return;
        int tier = Math.max(2, SoloSelfTest.tierFor(acid));
        court(acid.mSpecialValue, Math.min(9, tier), 0, 1);
        fresh(tier);
        stock(acid, 1);
        for (int i = 0; i < 2; i++) step(0);
        boolean starts = m.job != null;
        put(0, 1, -3, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(0, 1, -3, GregTechAPI.sBlockCasings5, 0);
        long before = m.finished;
        run(null, 0, 100_000);
        check(starts && waits && m.finished == before + 1, "Alembic Court: with a coil gone it waits, over a restart too, and then finishes once (" + starts + waits + (m.finished - before) + ")");
        fresh(tier);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) {
            if (m.job == null) stock(acid, 1);
            step(0);
            for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) m.slots[q] = null;
            for (int q = 0; q < m.fluidOut.length; q++) m.fluidOut[q] = null;
        }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -6; dz <= 0; dz++) for (int i = 0; i <= 6; i++) if (!(t.world.getBlock(m.xCoord + dx, m.yCoord + i, m.zCoord + dz) instanceof BlockGrandMachine)) put(dx, i, dz, Blocks.air, 0);
    }

    // ---- 46 ---------------------------------------------------------------------------------------------------------------------

    private void signals() {
        m = solo(SoloKind.SIGNAL_LAMP);
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        Block b = m.getBlockType();
        for (int i = 0; i < 3; i++) m.updateEntity();
        int dark = b.getLightValue(t.world, x, y, z);
        t.world.setBlock(x + 1, y, z, Blocks.redstone_block, 0, 3);
        for (int i = 0; i < 25; i++) m.updateEntity();
        int lit = b.getLightValue(t.world, x, y, z);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        double on = (System.nanoTime() - nanos) / 2e7;
        t.world.setBlock(x + 1, y, z, Blocks.air, 0, 3);
        for (int i = 0; i < 25; i++) m.updateEntity();
        int out = b.getLightValue(t.world, x, y, z);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        double off = (System.nanoTime() - nanos) / 2e7;
        SelfTest.log(String.format("TPS Signal Lantern: %.3f us a tick lit, %.3f us dark", on, off));
        check(dark == 0 && lit == 15 && out == 0, "Signal Lantern: dark, 15 beside a redstone block, dark again (" + dark + " " + lit + " " + out + ")");
        t.clear();
        m = solo(SoloKind.OWNER_DETECTOR);
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean rest = !((TileSignal) m).isArmed() && m.comparator() == 0;
        m.click(net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(t.world));
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean fake = !((TileSignal) m).isArmed();
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        tag.setByte("BeaconConsent", (byte) 2);
        m.readFromNBT(tag);
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean armed = ((TileSignal) m).isArmed() && m.comparator() == 0; // its owner isn't online
        tag = new NBTTagCompound();
        m.writeToNBT(tag);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        SelfTest.log(String.format("TPS Oath Beacon: %.3f us a tick armed", (System.nanoTime() - nanos) / 2e7));
        nanos = steps = 0;
        check(rest && fake && armed && tag.getByte("BeaconConsent") == 2, "Oath Beacon: off when placed, no machine can arm it, armed it is saved and gives nothing while its owner is away (" + rest + fake + armed + ")");
    }

    // ---- 2.30.0 -----------------------------------------------------------------------------------------------------------------

    private static boolean made(ItemStack q) {
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) {
            ItemStack r = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
            if (r != null && r.getItem() != null && TileMachine.same(r, q)) return true;
        }
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) for (ItemStack o : r.mOutputs) if (o != null && TileMachine.same(o, q)) return true;
        return false;
    }

    /** All that lies in its places for what comes out; they are empty after. */
    private List<ItemStack> outs() {
        List<ItemStack> l = new ArrayList<>();
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
            l.add(m.slots[i]);
            m.slots[i] = null;
            m.changed = true;
        }
        return l;
    }

    /** Runs until nothing is worked on: all that came out. */
    private List<ItemStack> all(int level, int most) {
        List<ItemStack> l = new ArrayList<>();
        eu = magic = ticks = 0;
        m.changed = true;
        for (int i = 0; i < most && (i < 12 || m.job != null || m.holding); i++) {
            step(level);
            l.addAll(outs());
        }
        return l;
    }

    private void chalice() {
        check(made(BlockGrandMachine.item(GrandKind.CHALICE, 1)) && made(BlockGrandMachine.item(GrandKind.LIBRARIUM, 1)) && made(BlockSoloMachine.item(SoloKind.LECTERN, 1)), "2.30.0: the Chalice, the Librarium and the Lectern can be made");
        TileGrandMachine g = stand(GrandKind.CHALICE);
        ChaliceWork w = (ChaliceWork) DrawerWork.at(g);
        check(g.length > 0 && w != null, "Crimson Chalice: stands whole");
        String who = "ValierBrewer";
        SoloThaum.Infuser.tester = who;
        WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setMaxOrbToMax(who, 5);
        Fluid red = MoonshadeWork.Blood.fluid();
        try {
            // Nothing of the altar's or the ritual's is missing, and each for half
            int old = 0;
            String missing = "";
            for (Object o : WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry.altarRecipes) {
                WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe r = (WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe) o;
                if (r.result == null || r.requiredItem == null || r.requiredItem.getItem() == null || r.result.getItem() == null) continue;
                old++;
                boolean here = false;
                for (MoonshadeWork.Brew b : w.all()) here |= b.from.equals("altar") && TileMachine.same(b.out[0], r.result) && b.out[0].stackSize == r.result.stackSize && b.tier == Math.max(2, r.minTier) && b.life == (int) Math.ceil(r.liquidRequired * .5) && b.in.containsKey(MoonshadeWork.learn(r.requiredItem));
                if (!here) missing += r.requiredItem + " to " + r.result + "; ";
            }
            int bound = 0;
            for (Object o : WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRegistry.bindingRecipes) {
                WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRecipe r = (WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRecipe) o;
                bound++;
                boolean here = false;
                for (MoonshadeWork.Brew b : w.all()) here |= b.from.equals("binding") && TileMachine.same(b.out[0], r.outputItem) && b.in.containsKey(MoonshadeWork.learn(r.requiredItem)) && b.life == (int) Math.ceil(ChaliceWork.binding() * .5);
                if (!here) missing += "binding " + r.requiredItem + "; ";
            }
            SelfTest.log("Crimson Chalice: " + old + " altar recipes, " + bound + " bindings at " + ChaliceWork.binding() + " life essence; missing " + missing);
            check(missing.isEmpty() && old > 20 && bound > 3 && ChaliceWork.binding() > 0, "Crimson Chalice: every one of " + old + " altar recipes and " + bound + " bindings is in it for half the life essence (" + missing + ")");

            // Each of them made, two of each, from just its part and just that much
            String bad = "";
            int right = 0, tried = 0;
            for (MoonshadeWork.Brew b : w.all()) {
                tried++;
                fresh(Math.max(2, b.tier));
                g.filter[0] = b.out[0].copy();
                String part = b.in.keySet().iterator().next();
                g.slots[0] = DrawerWork.stack(part, 1);
                ItemStack first = g.slots[0];
                g.slots[0] = null;
                boolean lets = g.isItemValidForSlot(0, first);
                g.slots[0] = first;
                if (g.slots[0].getMaxStackSize() > 1) g.slots[0].stackSize = 2;
                else g.slots[1] = g.slots[0].copy();
                boolean tank = tried % 2 == 0;
                WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, tank ? 0 : b.life * 2);
                if (tank && b.life > 0) g.fluidIn[0] = new FluidStack(red, b.life * 2);
                int got = 0, other = 0;
                for (ItemStack s : all(0, 6000)) if (TileMachine.same(s, b.out[0])) got += s.stackSize;
                else other++;
                boolean ok = lets && other == 0 && got >= 2 * b.out[0].stackSize && got <= 3 * b.out[0].stackSize && DrawerWork.parts(g).hasNoTags() && life() == 0 && Enchanting.poured(g, red) == 0;
                if (ok) right++;
                else if (bad.length() < 900) bad += b.from + " " + b.out[0].getDisplayName() + " " + got + (lets ? "" : " refused") + " left " + life() + " " + DrawerWork.parts(g) + " " + w.note(g) + "; ";
            }
            check(right == tried, "Crimson Chalice: " + right + " of " + tried + " made from their part and half the altar's life essence (" + bad + ")");

            // Beside an altar of that tier with every rune a speed rune
            bad = "";
            for (int tier = 2; tier <= 6; tier++) {
                MoonshadeWork.Brew b = null;
                int rate = 0, lp = 0;
                for (Object o : WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry.altarRecipes) {
                    WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe r = (WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe) o;
                    if (r.result == null || Math.max(2, r.minTier) > tier || r.liquidRequired <= lp || r.requiredItem == null) continue;
                    for (MoonshadeWork.Brew q : w.all()) if (q.from.equals("altar") && TileMachine.same(q.out[0], r.result)) {
                        b = q;
                        rate = r.consumptionRate;
                        lp = r.liquidRequired;
                    }
                }
                fresh(tier);
                g.filter[0] = b.out[0].copy();
                g.slots[0] = DrawerWork.stack(b.in.keySet().iterator().next(), 1);
                g.fluidIn[0] = new FluidStack(red, b.life);
                all(0, 9000);
                double runes = 1 + .2 * new int[] { 0, 0, 8, 28, 64, 140, 200 }[tier], theirs = lp / (rate * runes);
                SelfTest.log(String.format("RIVAL Crimson Chalice %s %s: %d ticks, %d life essence, %.0f EU; an altar %.0f ticks bare, %.0f all speed runes, %d", ItemVoltageCore.NAME[tier], b.out[0].getDisplayName(), ticks, b.life, eu, lp / (double) rate, theirs, lp));
                if (ticks > lp / (double) rate) bad += tier + ": " + ticks + " ticks; ";
            }
            check(bad.isEmpty(), "Crimson Chalice: quicker than an altar at every tier (" + bad + ")");

            // A core too low, too little life essence
            MoonshadeWork.Brew high = null;
            for (MoonshadeWork.Brew q : w.all()) if (high == null || q.tier > high.tier) high = q;
            fresh(high.tier - 1);
            g.filter[0] = high.out[0].copy();
            g.slots[0] = DrawerWork.stack(high.in.keySet().iterator().next(), 1);
            WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, high.life);
            boolean low = all(0, 60).isEmpty() && g.job == null && life() == high.life;
            String said = w.note(g);
            SoloSelfTest.tier(m, high.tier);
            WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, high.life - 1);
            boolean dry = all(0, 60).isEmpty() && life() == high.life - 1 && w.note(g).contains("life essence");
            check(low && dry, "Crimson Chalice: waits for a better core and for enough life essence, and takes nothing (" + low + " " + said + ", " + dry + " " + w.note(g) + ")");

            // What is in the tank to its owner's network, never more than the orb holds
            fresh(3);
            g.setMode(ChaliceWork.POUR);
            int cap = ChaliceWork.cap(who);
            WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.setCurrentEssence(who, cap - 30_000);
            g.fluidIn[0] = new FluidStack(red, 100_000);
            all(0, 400);
            check(cap > 30_000 && life() == cap && Enchanting.poured(g, red) == 70_000, "Crimson Chalice: fills its owner's network to the brim and keeps the rest (" + life() + " of " + cap + ", " + Enchanting.poured(g, red) + " left)");
            fresh(3);
            g.setMode(0);
            ChaliceWork.spill(g, 1000);
            check(Enchanting.poured(g, red) == 1500, "Crimson Chalice: a Duskbell Arena fills it half as much again (" + Enchanting.poured(g, red) + ")");
        } finally {
            SoloThaum.Infuser.tester = null;
        }
    }

    /** Puts a food into the Grove as a pipe does: one slot, taken at the next look. */
    private void feed(ItemStack s, int n) {
        s = s.copy();
        s.stackSize = n;
        m.slots[0] = s;
        m.changed = true;
        for (int i = 0; i < 12; i++) step(0);
    }

    private void grove() {
        check(made(BlockGrandMachine.item(GrandKind.GROVE, 1)), "2.31.0: the Manaspring Grove can be made");
        TileGrandMachine g = stand(GrandKind.GROVE);
        GroveWork w = (GroveWork) DrawerWork.at(g);
        check(g.length > 0 && w != null, "Manaspring Grove: stands whole");

        // Nothing of Botania's is missing, and each for three quarters of the mana
        String missing = "";
        int lists = 0;
        java.util.function.BiPredicate<ItemStack, Integer> here = (o, mana) -> {
            for (MoonshadeWork.Brew b : w.of(o)) if (b.out[0].stackSize == o.stackSize && (mana < 0 || b.mana == (int) Math.ceil(mana * .75))) return true;
            return false;
        };
        for (Object o : vazkii.botania.api.BotaniaAPI.manaInfusionRecipes) {
            vazkii.botania.api.recipe.RecipeManaInfusion r = (vazkii.botania.api.recipe.RecipeManaInfusion) o;
            lists++;
            if (MoonshadeWork.ok(r.getOutput()) && !here.test(r.getOutput(), r.getManaToConsume())) missing += "pool " + r.getInput() + " to " + r.getOutput() + "; ";
        }
        for (Object o : vazkii.botania.api.BotaniaAPI.runeAltarRecipes) if (o.getClass() == vazkii.botania.api.recipe.RecipeRuneAltar.class) {
            vazkii.botania.api.recipe.RecipeRuneAltar r = (vazkii.botania.api.recipe.RecipeRuneAltar) o;
            lists++;
            if (!here.test(r.getOutput(), r.getManaUsage())) missing += "rune " + r.getOutput() + "; ";
        }
        for (Object o : vazkii.botania.api.BotaniaAPI.petalRecipes) if (o.getClass() == vazkii.botania.api.recipe.RecipePetals.class) {
            vazkii.botania.api.recipe.RecipePetals r = (vazkii.botania.api.recipe.RecipePetals) o;
            lists++;
            if (!here.test(r.getOutput(), -1)) missing += "petals " + r.getOutput() + "; ";
        }
        for (Object o : vazkii.botania.api.BotaniaAPI.elvenTradeRecipes) if (o.getClass() == vazkii.botania.api.recipe.RecipeElvenTrade.class) {
            vazkii.botania.api.recipe.RecipeElvenTrade r = (vazkii.botania.api.recipe.RecipeElvenTrade) o;
            lists++;
            boolean back = false;
            for (List<ItemStack> in : AlchemyLists.Flora.ways(r.getInputs())) back |= in.size() == 1 && TileMachine.same(in.get(0), r.getOutput());
            if (!back && MoonshadeWork.ok(r.getOutput()) && !here.test(r.getOutput(), GroveWork.TRADE)) missing += "trade " + r.getInputs() + " to " + r.getOutput() + "; ";
        }
        for (Object o : vazkii.botania.api.BotaniaAPI.pureDaisyRecipes) {
            vazkii.botania.api.recipe.RecipePureDaisy r = (vazkii.botania.api.recipe.RecipePureDaisy) o;
            ItemStack out = new ItemStack(r.getOutput(), 1, r.getOutputMeta());
            lists++;
            if (MoonshadeWork.ok(out) && !here.test(out, 0)) missing += "daisy " + r.getInput() + " to " + out + "; ";
        }
        SelfTest.log("Manaspring Grove: " + lists + " recipes of Botania's, " + w.all().size() + " rows; missing " + missing);
        check(missing.isEmpty() && lists > 150, "Manaspring Grove: every one of Botania's " + lists + " recipes is in it, for three quarters of the mana (" + missing + ")");

        // Each of them made, two of each, from just its parts and just that much mana
        String bad = "";
        int right = 0, tried = 0;
        for (MoonshadeWork.Brew b : w.all()) {
            tried++;
            fresh(Math.max(GroveWork.MIN_TIER, b.tier));
            g.filter[0] = b.out[0].copy();
            int lentLeft = 0;
            boolean lets = true, first = true;
            for (Map.Entry<String, ItemStack> e : b.in.entrySet()) {
                boolean lent = b.lent.contains(e.getKey());
                ItemStack one = DrawerWork.stack(e.getKey(), 1);
                lets &= g.isItemValidForSlot(0, one);
                int n = e.getValue().stackSize * (lent ? 1 : 2);
                if (lent) lentLeft += n;
                if (first && n <= one.getMaxStackSize()) { // the first through a slot, the rest straight into the drawers
                    one.stackSize = n;
                    g.slots[0] = one;
                } else DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), n);
                first = false;
            }
            if (!b.fluid.isEmpty()) g.fluidIn[0] = new FluidStack(b.fluid.get(0), b.fluid.get(0).amount * 2);
            GroveWork.gain(g, 2L * b.mana);
            int got = 0, other = 0, kept = 0;
            for (ItemStack s : all(0, 9000)) if (TileMachine.same(s, b.out[0])) got += s.stackSize;
            else other += s.stackSize;
            for (Object k : DrawerWork.parts(g).func_150296_c()) kept += DrawerWork.parts(g).getInteger((String) k);
            int most = b.plain ? 2 * b.out[0].stackSize : 3 * b.out[0].stackSize;
            boolean ok = lets && got >= 2 * b.out[0].stackSize && got <= most && GroveWork.own(g) == 0 && kept == lentLeft && (g.fluidIn[0] == null || g.fluidIn[0].amount == 0);
            if (ok) right++;
            else if (bad.length() < 900) bad += b.from + " " + b.out[0].getDisplayName() + " " + got + " other " + other + (lets ? "" : " refused") + " left " + GroveWork.own(g) + " " + DrawerWork.parts(g) + " " + w.note(g) + "; ";
        }
        check(right == tried && tried > 150, "Manaspring Grove: " + right + " of " + tried + " made from their parts and just their mana, runes given back, conjured things never more (" + bad + ")");

        // What it eats
        fresh(4);
        long was = 0;
        String meals = "";
        ItemStack[] menu = { new ItemStack(Items.bread), new ItemStack(Items.coal), new ItemStack(Blocks.leaves), new ItemStack(Blocks.red_flower), new ItemStack(Items.cake), new ItemStack(Items.cooked_beef), new ItemStack(Items.baked_potato), new ItemStack(Items.blaze_rod) };
        for (int i = 0; i < menu.length; i++) {
            int n = menu[i].getMaxStackSize() == 1 ? 1 : 5;
            feed(menu[i], n);
            long more = GroveWork.own(g) - was, want = (long) (GroveWork.feeds(menu[i]) * (.8 + .2 * i) * n);
            was = GroveWork.own(g);
            if (more != want || want <= 0 || g.slots[0] != null || GroveWork.bloom(g) != i + 1) meals += menu[i].getDisplayName() + " " + more + " of " + want + " bloom " + GroveWork.bloom(g) + "; ";
        }
        SelfTest.log("Manaspring Grove: bread " + GroveWork.feeds(menu[0]) + ", coal " + GroveWork.feeds(menu[1]) + ", cake " + GroveWork.feeds(menu[4]) + ", steak " + GroveWork.feeds(menu[5]) + ", blaze rod " + GroveWork.feeds(menu[7]) + " mana, before bloom");
        check(meals.isEmpty(), "Manaspring Grove: eight kinds of food bring it into full bloom, each worth more than the last (" + meals + ")");
        for (int i = 0; i < 8; i++) feed(menu[0], 1);
        was = GroveWork.own(g);
        feed(menu[0], 10);
        check(GroveWork.bloom(g) == 1 && GroveWork.own(g) - was == (long) (GroveWork.feeds(menu[0]) * .8 * 10), "Manaspring Grove: the same food again and again lets the bloom fade (" + GroveWork.bloom(g) + ")");
        String tag = g.own.toString();
        reload();
        check(tag.equals(g.own.toString()) && GroveWork.bloom(g) == 1, "Manaspring Grove: mana and meals come over a restart");
        String takes = "";
        for (ItemStack s : new ItemStack[] { new ItemStack(Blocks.planks), new ItemStack(Items.lava_bucket), new ItemStack(Items.diamond), new ItemStack(Items.wooden_sword) }) if (g.isItemValidForSlot(0, s)) takes += s.getDisplayName() + "; ";
        java.util.Map<String, Integer> fuels = new java.util.TreeMap<>();
        for (String ore : net.minecraftforge.oredict.OreDictionary.getOreNames()) for (ItemStack s : net.minecraftforge.oredict.OreDictionary.getOres(ore, false)) {
            ItemStack one = s.copy();
            if (one.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) one.setItemDamage(0);
            if (one.getItem() instanceof net.minecraft.item.ItemFood || GroveWork.feeds(one) < 1000) continue;
            fuels.put(ore, GroveWork.feeds(one));
        }
        SelfTest.log("Manaspring Grove: fuels by name " + fuels);
        check(takes.isEmpty() && g.isItemValidForSlot(0, menu[0]), "Manaspring Grove: eats no planks, tools or buckets (" + takes + ")");
        GroveWork.gain(g, GroveWork.cap(g.tier()) - GroveWork.own(g) - 100);
        feed(menu[0], 20);
        check(g.slots[0] != null && g.slots[0].stackSize == 20 && GroveWork.own(g) == GroveWork.cap(g.tier()) - 100, "Manaspring Grove: full, it leaves its food alone");

        // Ingots, bread and coal from three barrels by name: the ingots are worked, the rest is eaten, what it has no use for stays
        String sc = String.valueOf(com.valier.tweaks.pipe.TeamScope.of(SoloSelfTest.OWNER)), err = "";
        serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
        boolean mine = u.getPlayer(SoloSelfTest.OWNER) == null;
        if (mine) u.players.put(SoloSelfTest.OWNER, new serverutils.lib.data.ForgePlayer(u, SoloSelfTest.OWNER, "vtlate"));
        com.valier.tweaks.storage.ChannelRig.clear("vtgrove_");
        ItemStack steelIngot = DrawerWork.stack("Botania:manaResource@0", 1);
        String from = "";
        MoonshadeWork.Brew ingot = null;
        for (MoonshadeWork.Brew b : w.of(steelIngot)) {
            from += b.from + " " + b.in + " " + b.mana + "; ";
            if (ingot == null && b.in.size() == 1) ingot = b;
        }
        SelfTest.log("Manaspring Grove: Manasteel from " + from);
        ItemStack[] shelf = { DrawerWork.stack(ingot.in.keySet().iterator().next(), 1), new ItemStack(Items.bread), new ItemStack(Items.coal), new ItemStack(Items.diamond) };
        int[] has = { 100, 500, 300, 50 };
        for (int i = 0; i < 4; i++) {
            String a = com.valier.tweaks.storage.ChannelRig.items(t.world, g.xCoord + 8 + i, t.y, g.zCoord + 12, SoloSelfTest.OWNER, "vtgrove_" + i, shelf[i], has[i]);
            if (a != null) err += a;
        }
        fresh(3);
        g.filter[0] = steelIngot.copy();
        g.setTag(TileRecipeMachine.TAG_IN, "vtgrove_0, vtgrove_1, vtgrove_2, vtgrove_3");
        int ingots = 0;
        for (int i = 0; i < 900; i++) {
            step(0);
            for (ItemStack s : outs()) if (TileMachine.same(s, steelIngot)) ingots += s.stackSize;
        }
        long[] left = new long[4];
        for (int i = 0; i < 4; i++) left[i] = com.valier.tweaks.storage.ChannelRig.items(sc, "vtgrove_" + i);
        g.setTag(TileRecipeMachine.TAG_IN, "");
        com.valier.tweaks.storage.ChannelRig.clear("vtgrove_");
        check(err.isEmpty() && ingots >= 100 && left[0] == 0 && left[1] < 500 && left[2] < 300 && left[3] == 50, "Manaspring Grove: " + shelf[0].getDisplayName() + ", bread and coal from barrels by name become " + ingots + " Manasteel, and the diamonds stay (" + java.util.Arrays.toString(left) + ", bloom " + GroveWork.bloom(g) + ", " + GroveWork.own(g) + " mana, " + err + ")");

        // Runes are lent: one set for many; too little mana, a core too low
        MoonshadeWork.Brew rune = null, terra = null;
        for (MoonshadeWork.Brew b : w.all()) {
            if (b.from.equals("runes") && b.lent.size() > 1 && (rune == null || b.mana > rune.mana)) rune = b;
            if (b.from.equals("terra")) terra = b;
        }
        fresh(rune.tier);
        g.filter[0] = rune.out[0].copy();
        for (Map.Entry<String, ItemStack> e : rune.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), e.getValue().stackSize * (rune.lent.contains(e.getKey()) ? 1 : 16));
        GroveWork.gain(g, 16L * rune.mana);
        int got = 0;
        for (ItemStack s : all(0, 20_000)) if (TileMachine.same(s, rune.out[0])) got += s.stackSize;
        check(got >= 16 * rune.out[0].stackSize && GroveWork.own(g) == 0 && DrawerWork.parts(g).func_150296_c().size() == rune.lent.size(), "Manaspring Grove: one set of runes serves for sixteen (" + got + ", " + DrawerWork.parts(g) + ")");
        g.filter[0] = null;
        g.changed = true;
        int home = 0;
        for (ItemStack s : all(0, 200)) home += s.stackSize;
        check(DrawerWork.parts(g).hasNoTags() && home >= rune.lent.size(), "Manaspring Grove: with another choice it gives the lent runes back (" + home + ")");
        fresh(3);
        g.filter[0] = terra.out[0].copy();
        for (Map.Entry<String, ItemStack> e : terra.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), 1);
        GroveWork.gain(g, terra.mana);
        boolean low = all(0, 60).isEmpty() && g.job == null && GroveWork.own(g) == terra.mana;
        SoloSelfTest.tier(m, 4);
        GroveWork.gain(g, -1);
        boolean dry = all(0, 60).isEmpty() && g.job == null && w.note(g).contains("Lacks 1 mana");
        check(low && dry, "Manaspring Grove: waits for a better core and for the last of its mana, and takes nothing (" + low + ", " + dry + " " + w.note(g) + ")");

        // The pools that touch it: its own mana first, theirs after that; and filling them
        pool = null;
        pool(g);
        pool.recieveMana(100_000 - pool.getCurrentMana());
        GroveWork.gain(g, terra.mana - 60_000 - GroveWork.own(g));
        g.changed = true;
        List<ItemStack> steel = all(0, 20_000);
        check(!steel.isEmpty() && TileMachine.same(steel.get(0), terra.out[0]) && GroveWork.own(g) == 0 && pool.getCurrentMana() == 40_000, "Manaspring Grove: its own mana first, then from the pool beside it (" + GroveWork.own(g) + ", " + pool.getCurrentMana() + ")");
        fresh(3);
        g.setMode(GroveWork.POUR);
        pool.recieveMana(-pool.getCurrentMana());
        GroveWork.gain(g, 3_000_000);
        all(0, 2000);
        check(pool.isFull() && GroveWork.own(g) == 3_000_000 - pool.getCurrentMana(), "Manaspring Grove: fills the pool to the brim and pays just that (" + pool.getCurrentMana() + ", " + GroveWork.own(g) + " left)");
        long idle = g.own.getLong("Mana");
        for (int i = 0; i < 100; i++) step(0);
        check(g.own.getLong("Mana") == idle && g.job == null, "Manaspring Grove: with full pools it rests");
        t.world.setBlockToAir(((net.minecraft.tileentity.TileEntity) pool).xCoord, ((net.minecraft.tileentity.TileEntity) pool).yCoord, ((net.minecraft.tileentity.TileEntity) pool).zCoord);
        pool = null;
        g.setMode(0);

        // A restart in the middle
        MoonshadeWork.Brew steelRow = null;
        for (MoonshadeWork.Brew b : w.all()) if (b.from.equals("pool") && b.mana > 1000 && (steelRow == null || b.mana > steelRow.mana)) steelRow = b;
        for (int level = 0; level < 4; level += 3) {
            fresh(4);
            g.filter[0] = steelRow.out[0].copy();
            for (Map.Entry<String, ItemStack> e : steelRow.in.entrySet()) DrawerWork.add(g, DrawerWork.PARTS, e.getKey(), 64 * e.getValue().stackSize);
            GroveWork.gain(g, 64L * steelRow.mana);
            g.changed = true;
            for (int i = 0; i < 8; i++) step(level);
            boolean busy = g.job != null;
            reload();
            got = 0;
            for (ItemStack s : all(level, 50_000)) if (TileMachine.same(s, steelRow.out[0])) got += s.stackSize;
            SelfTest.log(String.format("RIVAL Manaspring Grove x%d: 64 %s in %d ticks, %.0f EU, %d mana, %.0f magic", level + 1, steelRow.out[0].getDisplayName(), ticks, eu, 64L * steelRow.mana, magic));
            check(busy && got >= 64 * steelRow.out[0].stackSize && got <= 160 * steelRow.out[0].stackSize && GroveWork.own(g) == 0, "Manaspring Grove x" + (level + 1) + ": a restart in the middle loses and doubles nothing (" + got + ")");
        }
    }

    private static ItemStack book(Enchantment e, int level) {
        return Enchanting.book(e, level);
    }

    private static boolean holds(List<ItemStack> l, Enchantment e, int level) {
        for (ItemStack s : l) if (Enchanting.on(s).getOrDefault(e, 0) == level) return true;
        return false;
    }

    private void lectern() {
        TileSoloMachine b = solo(SoloKind.LECTERN);
        m = b;
        Fluid xp = Enchanting.experience();
        check(xp != null && b.canFill(ForgeDirection.UP, xp), "Arcane Lectern: takes liquid experience");

        // Every enchantment EnderIO writes, at each level, for half
        String bad = "";
        int right = 0, tried = 0;
        for (Object o : crazypants.enderio.machine.enchanter.EnchanterRecipeManager.getInstance().getRecipes()) {
            crazypants.enderio.machine.enchanter.EnchanterRecipe r = (crazypants.enderio.machine.enchanter.EnchanterRecipe) o;
            if (!r.isValid()) continue;
            ItemStack in = r.getInput().getInput();
            if (in == null) continue;
            for (int l = 1; l <= r.getEnchantment().getMaxLevel(); l++) {
                if (r.getItemsPerLevel() * l > in.getMaxStackSize()) continue;
                tried++;
                fresh(2);
                b.setMode(LecternWork.INSCRIBE);
                long cost = (long) (Enchanting.points(crazypants.enderio.machine.enchanter.TileEnchanter.getEnchantmentCost(r, l)) * 20 * .5);
                b.slots[0] = new ItemStack(net.minecraft.init.Items.writable_book);
                b.slots[1] = many(in.copy(), r.getItemsPerLevel() * l);
                boolean lets = b.isItemValidForSlot(2, b.slots[1]) && b.isItemValidForSlot(2, b.slots[0]);
                b.fluidIn[0] = new FluidStack(xp, (int) cost);
                List<ItemStack> got = all(0, 2000);
                if (lets && got.size() == 1 && holds(got, r.getEnchantment(), l) && b.slots[0] == null && b.slots[1] == null && Enchanting.poured(b, xp) == 0) right++;
                else if (bad.length() < 700) bad += r.getEnchantment().getName() + " " + l + ": " + got + " left " + Enchanting.poured(b, xp) + "; ";
            }
        }
        check(right == tried && tried > 40, "Arcane Lectern: " + right + " of " + tried + " of EnderIO's books written for half the experience (" + bad + ")");

        // As a table does at level 30
        fresh(3);
        b.setMode(LecternWork.FATE);
        b.slots[0] = new ItemStack(net.minecraft.init.Items.diamond_sword);
        b.slots[1] = new ItemStack(net.minecraft.init.Items.book, 3);
        b.fluidIn[0] = new FluidStack(xp, (int) Enchanting.fate() * 4 - 1);
        List<ItemStack> got = all(0, 2000);
        int with = 0;
        for (ItemStack s : got) if (!Enchanting.on(s).isEmpty()) with++;
        check(with == 3 && got.size() == 3 && Enchanting.poured(b, xp) == Enchanting.fate() - 1 && b.slots[1].stackSize == 1, "Arcane Lectern: enchants by chance as a table with all its shelves, and stops when the experience is short (" + with + " " + got + " " + Enchanting.poured(b, xp) + ")");

        // Books on a sword: those that don't go together or on it stay
        fresh(3);
        b.setMode(LecternWork.BIND);
        b.slots[0] = new ItemStack(net.minecraft.init.Items.diamond_sword);
        b.slots[0].setStackDisplayName("Old Friend");
        b.slots[0].setItemDamage(7);
        b.slots[1] = book(Enchantment.sharpness, 5);
        b.slots[2] = book(Enchantment.smite, 5);
        b.slots[3] = book(Enchantment.looting, 3);
        b.slots[4] = book(Enchantment.efficiency, 5);
        b.fluidIn[0] = new FluidStack(xp, 1_000_000);
        long want = Enchanting.experience(Enchantment.sharpness, 5) / 2 + Enchanting.experience(Enchantment.looting, 3) / 2;
        got = all(0, 2000);
        ItemStack sword = got.isEmpty() ? null : got.get(0);
        check(got.size() == 1 && holds(got, Enchantment.sharpness, 5) && holds(got, Enchantment.looting, 3) && Enchanting.on(sword).size() == 2 && sword.getDisplayName().equals("Old Friend") && sword.getItemDamage() == 7 && b.slots[1] == null && b.slots[2] != null && b.slots[3] == null && b.slots[4] != null && 1_000_000 - Enchanting.poured(b, xp) == want,
            "Arcane Lectern: binds what goes on it, keeps its name and wear, leaves the other books (" + got + " " + Enchanting.on(sword) + " " + (1_000_000 - Enchanting.poured(b, xp)) + " of " + want + ")");

        // And off again: nothing is lost
        fresh(3);
        b.setMode(LecternWork.UNBIND);
        b.slots[0] = sword.copy();
        b.slots[1] = new ItemStack(net.minecraft.init.Items.book, 1);
        boolean waits = all(0, 100).isEmpty() && b.slots[0] != null && b.slots[1].stackSize == 1;
        b.slots[1].stackSize = 5;
        got = all(0, 2000);
        boolean bare = false;
        for (ItemStack s : got) bare |= s.getItem() == net.minecraft.init.Items.diamond_sword && Enchanting.on(s).isEmpty() && s.getDisplayName().equals("Old Friend") && s.getItemDamage() == 7;
        check(waits && got.size() == 3 && bare && holds(got, Enchantment.sharpness, 5) && holds(got, Enchantment.looting, 3) && b.slots[1].stackSize == 3, "Arcane Lectern: takes them off into a book each, and waits for books enough (" + waits + bare + got + ")");

        // Two alike make the next; the highest stays as it is
        fresh(3);
        b.setMode(LecternWork.BIND);
        b.slots[0] = book(Enchantment.protection, 3);
        b.slots[1] = book(Enchantment.protection, 3);
        b.slots[2] = book(Enchantment.sharpness, 5);
        b.slots[3] = book(Enchantment.sharpness, 5);
        b.fluidIn[0] = new FluidStack(xp, 1_000_000);
        got = all(0, 2000);
        check(got.size() == 1 && holds(got, Enchantment.protection, 4) && b.slots[2] != null && b.slots[3] != null, "Arcane Lectern: two alike make the next level, never past the highest (" + got + ")");

        // No room: nothing is taken
        fresh(3);
        b.setMode(LecternWork.UNBIND);
        b.slots[0] = sword.copy();
        b.slots[1] = new ItemStack(net.minecraft.init.Items.book, 5);
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + b.outs(); i++) b.slots[i] = new ItemStack(Blocks.cobblestone, 64);
        for (int i = 0; i < 60; i++) step(0);
        check(b.job == null && b.slots[0] != null && b.slots[1].stackSize == 5 && b.status == TileRecipeMachine.FULL, "Arcane Lectern: with no room it takes nothing (" + b.status + ")");
    }

    private void librarium() {
        TileGrandMachine g = stand(GrandKind.LIBRARIUM);
        LibraryWork w = (LibraryWork) GrandWork.of(g.kind());
        check(g.length > 0, "Arcane Librarium: stands whole");
        String who = "ValierBrewer";
        SoloThaum.Infuser.tester = who;
        pool = null;
        pool(g);
        Fluid xp = Enchanting.experience(), red = MoonshadeWork.Blood.fluid();
        try {
            fresh(3);
            pool.recieveMana(-pool.getCurrentMana());
            // Reads one of each
            int all = 0;
            for (Enchantment e : Enchanting.all().values()) {
                g.slots[0] = book(e, 1);
                boolean takes = g.isItemValidForSlot(1, g.slots[0]);
                if (takes) all++;
                g.changed = true;
                for (int i = 0; i < 40 && g.slots[0] != null; i++) step(0);
                g.slots[0] = null;
            }
            int first = LibraryWork.known(g);
            boolean again = g.isItemValidForSlot(1, book(Enchantment.sharpness, 1)), better = g.isItemValidForSlot(1, book(Enchantment.sharpness, 5));
            check(all == Enchanting.all().size() && first == all && all > 40 && !again && better && g.many == first, "Arcane Librarium: reads every one of " + all + " enchantments, a book it knows it doesn't take, a better one it does (" + first + again + better + g.many + ")");
            NBTTagCompound known = new NBTTagCompound();
            for (Enchantment e : Enchanting.all().values()) known.setInteger(e.getName(), e.getMaxLevel());

            // Writes each with each ink, for no more than half of what theirs asks; which of theirs doesn't know it
            String[] ink = { "mana", "life essence", "essentia", "experience" };
            for (int k = 0; k < 4; k++) {
                String bad = "", none = "";
                int right = 0, tried = 0;
                for (Enchantment e : Enchanting.all().values()) {
                    int l = Math.max(1, e.getMaxLevel());
                    fresh(3);
                    g.essentia.clear();
                    g.own.setTag(LibraryWork.BOOKS, known.copy());
                    g.setMode(LibraryWork.INSCRIBE);
                    g.filter[0] = book(e, l);
                    g.slots[0] = new ItemStack(net.minecraft.init.Items.book);
                    pool.recieveMana(-pool.getCurrentMana());
                    double theirs = 0;
                    long price = 0;
                    if (k == 0) {
                        price = Enchanting.mana(e, l);
                        theirs = Enchanting.manaThere(e, l);
                        if (price <= 0) {
                            none += LibraryWork.title(e) + ", ";
                            continue;
                        }
                        pool.recieveMana((int) price);
                        if (pool.getCurrentMana() < price) {
                            none += LibraryWork.title(e) + " (more than a pool), ";
                            continue;
                        }
                    } else if (k == 1) {
                        price = Enchanting.life(e, l);
                        theirs = Enchanting.lifeThere(e, l);
                        g.fluidIn[0] = new FluidStack(red, (int) price);
                    } else if (k == 2) {
                        Map<String, Integer> a = Enchanting.essentia(e, l);
                        if (a == null) {
                            none += LibraryWork.title(e) + ", ";
                            continue;
                        }
                        g.essentia.putAll(a);
                        price = 1;
                        theirs = 2;
                    } else {
                        price = Enchanting.experience(e, l);
                        theirs = price * 2;
                        g.fluidIn[0] = new FluidStack(xp, (int) price);
                    }
                    tried++;
                    List<ItemStack> got = all(0, 3000);
                    int left = pool.getCurrentMana();
                    for (FluidStack f : g.fluidIn) if (f != null) left += f.amount;
                    for (int n : g.essentia.values()) left += n;
                    if (got.size() == 1 && holds(got, e, l) && g.slots[0] == null && left == 0 && price <= theirs * .5 + 1) right++;
                    else if (bad.length() < 700) bad += LibraryWork.title(e) + " " + l + ": " + got + " left " + left + " " + w.note(g) + "; ";
                }
                SelfTest.log("Arcane Librarium with " + ink[k] + ": " + right + " of " + tried + "; not by it: " + none);
                check(right == tried && tried > 25, "Arcane Librarium: " + right + " of " + tried + " enchantments written with " + ink[k] + " for half of what its own enchanter takes (" + bad + ")");
            }

            // Past the highest, by its core
            String said = "";
            boolean steps = true;
            for (int tier : new int[] { 3, 4, 5, 6, 7, 8, 12 }) {
                fresh(tier);
                g.own.setTag(LibraryWork.BOOKS, known.copy());
                g.setMode(LibraryWork.EXALT);
                g.filter[0] = book(Enchantment.sharpness, 1);
                g.filter[1] = book(Enchantment.silkTouch, 1);
                g.filter[2] = book(Enchantment.looting, 1);
                g.slots[0] = new ItemStack(net.minecraft.init.Items.diamond_sword);
                g.fluidIn[0] = new FluidStack(xp, g.fluidCap());
                List<ItemStack> got = all(0, 6000);
                int over = tier >= 8 ? 3 : tier >= 6 ? 2 : tier >= 4 ? 1 : 0;
                said += tier + ": " + (got.isEmpty() ? w.note(g) : Enchanting.on(got.get(0)).values()) + " " + ticks + " ticks, " + (g.fluidCap() - Enchanting.poured(g, xp)) + " mB; ";
                steps &= got.size() == 1 && holds(got, Enchantment.sharpness, 5 + over) && holds(got, Enchantment.looting, 3 + over) && Enchanting.on(got.get(0)).size() == 2;
            }
            check(steps, "Arcane Librarium: one, two and three levels past the highest with EV, LuV and UV cores (" + said + ")");

            // Many at once; what has it all passes through
            fresh(5);
            g.own.setTag(LibraryWork.BOOKS, known.copy());
            g.setMode(LibraryWork.BIND);
            g.filter[0] = book(Enchantment.unbreaking, 3);
            for (int i = 0; i < 6; i++) g.slots[i] = new ItemStack(net.minecraft.init.Items.iron_pickaxe);
            g.slots[5] = Enchanting.with(g.slots[5], Collections.singletonMap(Enchantment.unbreaking, 3));
            g.fluidIn[0] = new FluidStack(red, (int) Enchanting.life(Enchantment.unbreaking, 3) * 5);
            List<ItemStack> got = all(0, 3000);
            int ok = 0;
            for (ItemStack s : got) if (Enchanting.on(s).getOrDefault(Enchantment.unbreaking, 0) == 3) ok++;
            check(got.size() == 6 && ok == 6 && Enchanting.poured(g, red) == 0, "Arcane Librarium: binds many at once, and what has it already passes through for nothing (" + ok + " of " + got.size() + ", " + ticks + " ticks, " + Enchanting.poured(g, red) + " left)");

            // On magic a quarter of the ink comes back as credit
            fresh(5);
            g.own.setTag(LibraryWork.BOOKS, known.copy());
            g.setMode(LibraryWork.INSCRIBE);
            g.filter[0] = book(Enchantment.fortune, 3);
            g.fluidIn[0] = new FluidStack(xp, (int) Enchanting.experience(Enchantment.fortune, 3) * 8);
            g.slots[0] = new ItemStack(net.minecraft.init.Items.book, 64);
            got = all(3, 6000);
            int most = 0;
            for (ItemStack s : got) if (holds(Collections.singletonList(s), Enchantment.fortune, 3)) most++;
            check(most >= 9 && most <= 10 && got.size() == most && Enchanting.poured(g, xp) == 0 && g.slots[0].stackSize == 64 - most, "Arcane Librarium: at 4x the ink of eight books writes " + most + " (" + w.note(g) + ")");

            // It keeps what it knows, and gives it back when it is broken
            fresh(4);
            g.own.setTag(LibraryWork.BOOKS, known.copy());
            int before = LibraryWork.known(g);
            reload();
            int after = LibraryWork.known(g);
            ItemStack tome = LibraryWork.tome(g);
            boolean whole = tome != null && Enchanting.on(tome).size() == before && LibraryWork.known(g) == 0;
            g.setMode(LibraryWork.BIND);
            g.slots[0] = tome == null ? null : tome.copy();
            g.changed = true;
            for (int i = 0; i < 40; i++) step(0);
            check(before == after && whole && LibraryWork.known(g) == before && g.slots[0] == null, "Arcane Librarium: keeps what it knows when saved, gives a tome with all of it when broken, and reads that again (" + before + " " + after + " " + whole + " " + LibraryWork.known(g) + ")");
            String none = w.note(g);
            g.filter[0] = book(Enchantment.sharpness, 5);
            g.own = new NBTTagCompound();
            check(none.contains("Make") && w.note(g).contains("not read"), "Arcane Librarium: says what it waits for (" + none + ", " + w.note(g) + ")");
        } finally {
            SoloThaum.Infuser.tester = null;
        }
    }

    /** A tank to stand beside a machine. */
    public static final class Tun extends TileEntityChest implements net.minecraftforge.fluids.IFluidHandler {

        final net.minecraftforge.fluids.FluidTank tank = new net.minecraftforge.fluids.FluidTank(64_000);

        @Override
        public void updateEntity() {}

        @Override
        public int fill(ForgeDirection d, FluidStack f, boolean go) {
            return tank.fill(f, go);
        }

        @Override
        public FluidStack drain(ForgeDirection d, FluidStack f, boolean go) {
            return f == null || !f.isFluidEqual(tank.getFluid()) ? null : tank.drain(f.amount, go);
        }

        @Override
        public FluidStack drain(ForgeDirection d, int n, boolean go) {
            return tank.drain(n, go);
        }

        @Override
        public boolean canFill(ForgeDirection d, Fluid f) {
            return true;
        }

        @Override
        public boolean canDrain(ForgeDirection d, Fluid f) {
            return true;
        }

        @Override
        public net.minecraftforge.fluids.FluidTankInfo[] getTankInfo(ForgeDirection d) {
            return new net.minecraftforge.fluids.FluidTankInfo[] { tank.getInfo() };
        }
    }

    private TileEntityChest beside(TileMachineIO io, ForgeDirection d, TileEntityChest as) {
        int x = io.xCoord + d.offsetX, y = io.yCoord + d.offsetY, z = io.zCoord + d.offsetZ;
        t.world.setBlock(x, y, z, Blocks.chest, 2, 2);
        if (as != null) t.world.setTileEntity(x, y, z, as);
        return (TileEntityChest) t.world.getTileEntity(x, y, z);
    }

    private static int count(net.minecraft.inventory.IInventory c, ItemStack s) {
        int n = 0;
        for (int i = 0; i < c.getSizeInventory(); i++) if (c.getStackInSlot(i) != null && (s == null || TileMachine.same(c.getStackInSlot(i), s))) n += c.getStackInSlot(i).stackSize;
        return n;
    }

    /** "Build it" where a player laid a whole floor of casings: the wrong ones are swapped, and what isn't ours is named. */
    private void building() {
        TileGrandMachine g = stand(GrandKind.COLLECTOR);
        boolean stood = g.length > 0;
        java.util.List<int[]> service = new java.util.ArrayList<>();
        int[] stone = null;
        Shape shape = g.shape();
        for (int h = shape.bottom(); h <= shape.top(); h++) for (int d = 0; d < shape.min(); d++) for (int a = shape.low(); a <= shape.high(); a++) {
            int k = shape.part(a, h, d, shape.min());
            int[] o = Shape.offset(g.facing, a, h, d);
            if (k == GrandShape.SERVICE) service.add(o);
            else if (k == GrandShape.SIGHT) stone = o;
        }
        for (int[] o : service) t.world.setBlock(g.xCoord + o[0], g.yCoord + o[1], g.zCoord + o[2], com.valier.tweaks.ModBlocks.grandPart, GrandShape.CASING, 3);
        t.world.setBlock(g.xCoord + stone[0], g.yCoord + stone[1], g.zCoord + stone[2], Blocks.stone, 0, 3);
        for (int i = 0; i < 25; i++) g.updateEntity();
        net.minecraftforge.common.util.FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.get(t.world, new com.mojang.authlib.GameProfile(SoloSelfTest.OWNER, "vtlate"));
        p.inventory.clearInventory(null, -1);
        ItemStack casing = new ItemStack(com.valier.tweaks.ModBlocks.grandPart, 1, GrandShape.CASING), glass = new ItemStack(com.valier.tweaks.ModBlocks.grandPart, 1, GrandShape.SIGHT);
        int none = g.build(p, shape.min());
        String why = g.blocked;
        check(stood && service.size() == 2 && none == 3 && why != null && why.contains("Casing is in the way") && why.contains("Service Casing goes there"), "Build it: with nothing to swap it says which casing is in the way (" + none + ", " + why + ")");
        p.inventory.mainInventory[4] = new ItemStack(com.valier.tweaks.ModBlocks.grandPart, 2, GrandShape.SERVICE);
        p.inventory.mainInventory[5] = glass.copy();
        int left = g.build(p, shape.min());
        why = g.blocked;
        check(left == 1 && count(p.inventory, casing) == 2 && count(p.inventory, null) == 3 && why != null && why.startsWith(Blocks.stone.getLocalizedName()), "Build it: two casings swapped for service casings and handed back, the stone is named (" + left + " missing, "
            + count(p.inventory, casing) + " back, " + why + ")");
        t.world.setBlockToAir(g.xCoord + stone[0], g.yCoord + stone[1], g.zCoord + stone[2]);
        left = g.build(p, shape.min());
        for (int i = 0; i < 25; i++) g.updateEntity();
        check(left == 0 && g.blocked == null && g.length > 0 && count(p.inventory, glass) == 0, "Build it: and finished (" + left + ", " + g.length + ", " + g.blocked + ")");
        p.inventory.clearInventory(null, -1);
    }

    private void sides() {
        TileSoloMachine b = solo(SoloKind.BENDER);
        m = b;
        // Its own sides are the world's, whichever way it looks
        String bad = "";
        for (int f = 2; f < 6; f++) {
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (int s = 0; s < 6; s++) {
                seen.add(Sides.of(f, s));
                if (Sides.way(f, Sides.of(f, s)).ordinal() != s) bad += f + " " + s + "; ";
            }
            if (seen.size() != 6 || Sides.of(f, f) != 2 || Sides.of(f, 1) != 1) bad += f + "; ";
        }
        // before one that looks north (to -z) a player looks south: their left is east
        check(bad.isEmpty() && Sides.of(2, 5) == 4 && Sides.of(2, 4) == 5 && Sides.of(5, 3) == 4, "Sides: left is a player's left who stands before it (" + bad + Sides.of(2, 5) + Sides.of(5, 3) + ")");

        // Chest on top, machine, chest below
        ItemStack iron = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.ingot, gregtech.api.enums.Materials.Iron, 1), plate = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.plate, gregtech.api.enums.Materials.Iron, 1);
        fresh(3);
        b.sides = null;
        b.setCircuit(1);
        int high = b.yCoord;
        t.world.setBlockToAir(b.xCoord, high - 1, b.zCoord);
        TileEntityChest over = beside(b, ForgeDirection.UP, null), under = beside(b, ForgeDirection.DOWN, null);
        over.setInventorySlotContents(5, many(iron.copy(), 40));
        over.setInventorySlotContents(6, new ItemStack(Blocks.dirt, 9));
        b.changed = true;
        for (int i = 0; i < 100; i++) step(0);
        boolean still = count(over, iron) == 40 && b.job == null && b.sides == null;
        check(still && b.canInsertItem(0, iron, 1) && b.canInsertItem(0, iron, 0), "Sides: until one is set, everything is as it was (" + still + ")");
        Sides.set(b, 1, Sides.PULL);
        Sides.set(b, 0, Sides.PUSH);
        for (int i = 0; i < 3000 && (i < 60 || b.job != null); i++) step(0);
        for (int i = 0; i < 12; i++) step(0);
        check(count(over, iron) == 0 && count(over, null) == 9 && count(under, plate) == 40 && count(under, null) == 40, "Sides: it fetches 40 ingots from the chest on top, leaves the dirt, and puts 40 plates in the chest below (" + count(over, null) + " " + count(under, plate) + ")");
        check(b.canInsertItem(0, iron, 1) && !b.canExtractItem(TileRecipeMachine.IN, plate, 1) && !b.canInsertItem(0, iron, 0) && b.canExtractItem(TileRecipeMachine.IN, plate, 0) && b.canInsertItem(0, iron, 3), "Sides: a side that takes gives nothing, one that gives takes nothing, the others do both");
        Sides.set(b, 1, Sides.CLOSED);
        check(b.getAccessibleSlotsFromSide(1).length == 0 && !b.canInsertItem(0, iron, 1) && b.getAccessibleSlotsFromSide(2).length > 0, "Sides: a closed side is shut");

        // A chest of two blocks; what finds no room is not lost
        Sides.set(b, 1, Sides.PULL);
        ForgeDirection aside = ForgeDirection.EAST;
        t.world.setBlockToAir(b.xCoord + 1, high - 1, b.zCoord);
        t.world.setBlock(b.xCoord + 1, high - 1, b.zCoord, Blocks.chest, 2, 2);
        TileEntityChest twin = (TileEntityChest) t.world.getTileEntity(b.xCoord + 1, high - 1, b.zCoord);
        for (int i = 0; i < 27; i++) under.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
        for (int i = 1; i < 27; i++) twin.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
        for (int i = 0; i < 3; i++) over.setInventorySlotContents(i, many(iron.copy(), 64));
        b.changed = true;
        for (int i = 0; i < 6000 && (i < 60 || b.job != null || b.holding); i++) step(0);
        int inside = count(b, iron), done = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + b.outs(); i++) if (b.slots[i] != null) done += b.slots[i].stackSize;
        check(count(twin, plate) == 64 && count(over, iron) + inside + done + 64 == 192, "Sides: both halves of a chest are filled, and what has no room waits in the machine (" + count(twin, plate) + " there, " + done + " in it, " + inside + " and " + count(over, iron) + " ingots)");
        // saved
        byte[] was = b.sides.clone();
        NBTTagCompound tag = new NBTTagCompound();
        b.writeToNBT(tag);
        b.sides = null;
        b.readFromNBT(tag);
        check(Arrays.equals(was, b.sides) && !new NBTTagCompound().hasKey("Sides"), "Sides: saved and loaded");
        t.world.setBlockToAir(b.xCoord + 1, high - 1, b.zCoord);
        t.world.setBlockToAir(b.xCoord, high - 1, b.zCoord);
        t.world.setBlockToAir(b.xCoord, high + 1, b.zCoord);

        // Machine to machine: plates from a bender to a lathe-side neighbour that takes them
        fresh(3);
        b.sides = null;
        b.setCircuit(1);
        MachineShots.solo(t.world, b.xCoord + 1, high, b.zCoord, SoloKind.BENDER, 2);
        TileSoloMachine next = (TileSoloMachine) t.world.getTileEntity(b.xCoord + 1, high, b.zCoord);
        SoloSelfTest.fresh(next);
        SoloSelfTest.tier(next, 3);
        next.owner = SoloSelfTest.OWNER;
        next.sides = null;
        next.setCircuit(1);
        ItemStack two = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.stick, gregtech.api.enums.Materials.Iron, 1);
        b.slots[TileRecipeMachine.IN] = many(two.copy(), 5);
        b.slots[0] = many(iron.copy(), 1); // its own parts stay its own
        b.redstone = 0;
        Sides.set(b, Sides.of(b.facing, aside.ordinal()), Sides.PUSH);
        Sides.set(next, Sides.of(next.facing, aside.getOpposite().ordinal()), Sides.IN);
        boolean mayIn = next.canInsertItem(0, two, aside.getOpposite().ordinal());
        for (int i = 0; i < 12; i++) Sides.move(tick(b));
        int over2 = count(next, two), back = count(b, two), own = count(b, iron);
        check(mayIn ? over2 == 5 && back == 0 && own == 1 : over2 == 0 && back == 5, "Sides: one machine hands its products to the next, and never its own parts (" + mayIn + " " + over2 + " " + back + " " + own + ")");
        next.sides = b.sides = null;
        Arrays.fill(next.slots, 0, TileRecipeMachine.IN, null);
        next.slots[TileRecipeMachine.IN] = many(iron.copy(), 7);
        b.slots[0] = b.slots[TileRecipeMachine.IN] = null;
        Sides.set(b, Sides.of(b.facing, aside.ordinal()), Sides.PULL);
        for (int i = 0; i < 12; i++) Sides.move(tick(b));
        check(count(b, iron) == 7 && count(next, iron) == 0, "Sides: or it fetches what the other one made (" + count(b, iron) + ")");
        t.world.setBlockToAir(b.xCoord + 1, high, b.zCoord);

        // Several barrels in one tag: each output finds the one that holds it, whichever comes first
        Fluid water = net.minecraftforge.fluids.FluidRegistry.WATER, lava = net.minecraftforge.fluids.FluidRegistry.LAVA;
        String one = "late empty", other = "late lava", sc = b.scope();
        ChannelRig.fluid(t.world, b.xCoord + 4, high, b.zCoord, SoloSelfTest.OWNER, one, null);
        ChannelRig.fluid(t.world, b.xCoord + 5, high, b.zCoord, SoloSelfTest.OWNER, other, new FluidStack(lava, 5));
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, one + ", " + other);
        b.fluidOut[0] = new FluidStack(lava, 100);
        b.fluidOut[1] = new FluidStack(water, 200);
        b.giveOut();
        long lavas = com.valier.tweaks.storage.ChannelAccess.fluidHeld(sc, other), waters = com.valier.tweaks.storage.ChannelAccess.fluidHeld(sc, one);
        check(lavas == 105 && waters == 200 && b.fluidOut[0] == null && b.fluidOut[1] == null, "Tags: \"" + b.tags[TileRecipeMachine.TAG_FLUID_OUT] + "\" sends each fluid to its own barrel, the empty one takes the new one (" + lavas + " " + waters + ")");
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, "");

        // Fluids: one tank to it, one from it
        TileSoloMachine e = solo(SoloKind.LECTERN);
        m = e;
        fresh(3);
        e.sides = null;
        Fluid xp = Enchanting.experience();
        Tun from = (Tun) beside(e, ForgeDirection.WEST, new Tun()), to = (Tun) beside(e, ForgeDirection.SOUTH, new Tun());
        from.tank.setFluid(new FluidStack(xp, 9000));
        e.fluidOut[0] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 3000);
        Sides.set(e, 6 + Sides.of(e.facing, ForgeDirection.WEST.ordinal()), Sides.PULL);
        Sides.set(e, 6 + Sides.of(e.facing, ForgeDirection.SOUTH.ordinal()), Sides.PUSH);
        for (int i = 0; i < 12; i++) Sides.move(tick(e));
        check(Enchanting.poured(e, xp) == 9000 && from.tank.getFluidAmount() == 0 && to.tank.getFluidAmount() == 3000 && to.tank.getFluid().getFluid() == net.minecraftforge.fluids.FluidRegistry.WATER && (e.fluidOut[0] == null || e.fluidOut[0].amount == 0),
            "Sides: fluids too, from one tank and into another (" + Enchanting.poured(e, xp) + " " + to.tank.getFluidAmount() + ")");
        check(e.fill(ForgeDirection.SOUTH, new FluidStack(xp, 100), false) == 0 && e.fill(ForgeDirection.WEST, new FluidStack(xp, 100), false) == 100 && e.canInsertItem(0, new ItemStack(net.minecraft.init.Items.book), 3), "Sides: fluids and items have sides of their own");
        e.sides = null;

        // A large one: at its hatches
        TileGrandMachine g = stand(GrandKind.LIBRARIUM);
        fresh(3);
        int[] faces = TileMachine.faces(g.shape(), g.length, g.facing);
        int doors = 0;
        TileEntityChest at = null;
        ForgeDirection way = null;
        for (int i = 0; i < faces.length; i += 5) {
            ForgeDirection d = ForgeDirection.getOrientation(faces[i + 3]);
            TileEntity te = t.world.getTileEntity(g.xCoord + faces[i] - d.offsetX, g.yCoord + faces[i + 1] - d.offsetY, g.zCoord + faces[i + 2] - d.offsetZ);
            if (!(te instanceof TileMachineIO) || ((TileMachineIO) te).machine() != g) continue;
            doors++;
            if (at == null && !(te instanceof TileMachine) && d.offsetY == 0 && ((TileMachineIO) te).lets(TileMachineIO.ITEM_IN) && t.world.isAirBlock(te.xCoord + d.offsetX, te.yCoord, te.zCoord + d.offsetZ)) {
                way = d;
                at = beside((TileMachineIO) te, d, null);
            }
        }
        if (at != null) {
            at.setInventorySlotContents(0, book(Enchantment.sharpness, 5));
            Sides.set(g, Sides.of(g.facing, way.ordinal()), Sides.PULL);
            for (int i = 0; i < 40; i++) step(0);
        }
        check(at != null && LibraryWork.known(g) == 1 && at.getStackInSlot(0) == null, "Sides: a multiblock fetches through its hatches (" + doors + " doors, " + way + ", knows " + LibraryWork.known(g) + ")");

        // What it costs the server
        b = solo(SoloKind.BENDER);
        m = b;
        fresh(3);
        double[] each = new double[3];
        TileEntityChest full = beside(b, ForgeDirection.UP, null);
        for (int i = 0; i < 27; i++) full.setInventorySlotContents(i, new ItemStack(Blocks.wool, 64, i % 16));
        for (int round = 0; round < 2; round++) for (int k = 0; k < 3; k++) {
            b.sides = null;
            if (k > 0) Sides.set(b, 1, k == 1 ? Sides.IN : Sides.PULL);
            nanos = steps = 0;
            for (int i = 0; i < 20_000; i++) step(0);
            each[k] = nanos / 1000.0 / steps;
        }
        SelfTest.log(String.format("TPS Sides: an idle machine %.3f us a tick, with a side set %.3f, fetching from a full chest it wants nothing of %.3f", each[0], each[1], each[2]));
        check(each[1] < each[0] + .5 && each[2] < each[0] + 5, "Sides: they cost next to nothing");
        b.sides = null;
    }

    private static TileMachine tick(TileMachine q) {
        q.clock++;
        return q;
    }

    // ---- 2.32.0: the Auric Observatory --------------------------------------------------------------------------------------------

    private static Star star(int type, int mod, int... primal) {
        Star s = new Star();
        s.type = type;
        s.mod = mod;
        s.node = "valiertest";
        System.arraycopy(primal, 0, s.primal, 0, 6);
        return s;
    }

    /** What makes one the same as another: not its number nor where its jar was filled. */
    private static String looks(Star s) {
        return s.type + " " + s.mod + " " + java.util.Arrays.toString(s.primal) + " " + s.other;
    }

    private static long sum(int[] v) {
        long n = 0;
        for (int i : v) n += i;
        return n;
    }

    private void look(int ticks) {
        for (int i = 0; i < ticks; i++) step(0);
    }

    /** As if so many ticks had gone by: in a test the world's own clock stands still. */
    private void shine(TileGrandMachine g, int ticks) {
        for (int i = 0; i < ticks; i += 20) {
            ObservatoryWork.sky(g).seen = t.world.getTotalWorldTime() - 20;
            ObservatoryWork.look(g, false);
        }
    }

    /** As fresh, and its old sky no longer gives to anyone. */
    private void anew(int tier) {
        if (GrandWork.of(GrandKind.OBSERVATORY) != null) GrandWork.of(GrandKind.OBSERVATORY).stopped(m);
        fresh(tier);
        ((TileGrandMachine) m).essentia.clear();
    }

    private void observatory() {
        // The rules by themselves: every pair, whichever is named first
        int[][] want = { { 0, 1, 2, 3, 4, 5 }, { 1, 1, 4, 3 - 1, 5, 5 }, { 2, 4, 2, 1, 3, 0 }, { 3, 2, 1, 3, 2, 0 }, { 4, 5, 3, 2, 4, 0 }, { 5, 5, 0, 0, 0, 5 } };
        String bad = "";
        for (int a = 0; a < 6; a++) for (int b = 0; b < 6; b++) for (int q = -1; q < 3; q++) for (int r = -1; r < 3; r++) {
            Star x = star(a, q, 57, 30, 0, 99, 1, 120), y = star(b, r, 30, 57, 9, 99, 0, 100);
            x.id = 4;
            y.id = 9;
            x.other.put("lux", 11);
            y.other.put("lux", 4);
            y.other.put("vitreus", 8);
            Star one = Star.join(x, y, 100), two = Star.join(y, x, 100);
            int better = Star.grade(q) >= Star.grade(r) ? q : r;
            if (!looks(one).equals(looks(two)) || one.id != 4 || two.id != 4 || one.type != want[a][b] || one.mod != better || !java.util.Arrays.equals(one.primal, new int[] { 72, 72, 9, 100, 1, 120 }) || one.other.get("lux") != 13 || one.other.get("vitreus") != 8)
                bad += a + " " + b + " " + q + " " + r + ": " + looks(one) + "; ";
        }
        check(bad.isEmpty(), "2.32.0: every pair of stars makes the same third, either way round, as the guide says (" + bad + ")");
        check(made(BlockGrandMachine.item(GrandKind.OBSERVATORY, 1)), "2.32.0: the Auric Observatory can be made");

        TileGrandMachine g = stand(GrandKind.OBSERVATORY);
        check(g.length > 0 && GrandWork.of(GrandKind.OBSERVATORY) instanceof ObservatoryWork, "Auric Observatory: stands whole");

        // Jars in, as many as it has room for, and back as they were
        anew(3);
        Star[] in = { star(0, -1, 60, 60, 60, 60, 60, 60), star(1, 0, 10, 0, 90, 0, 0, 5), star(2, 1, 0, 0, 0, 80, 0, 70), star(5, 2, 50, 0, 0, 0, 200, 0), star(4, -1, 1, 1, 1, 1, 1, 1) };
        in[1].other.put("praecantatio", 21);
        in[1].other.put("lux", 7);
        boolean lets = true;
        for (int i = 0; i < 5; i++) {
            ItemStack j = ObservatoryWork.jar(in[i]);
            boolean ok = g.isItemValidForSlot(i, j);
            lets &= ok == i < 4;
            if (ok) g.slots[i] = j;
            m.changed = true;
            look(i % 2 == 0 ? 0 : 6);
        }
        look(12);
        List<Star> has = ObservatoryWork.sky(g).stars;
        String got = "";
        for (int i = 0; i < 4 && i < has.size(); i++) if (!looks(has.get(i)).equals(looks(in[i]))) got += looks(has.get(i)) + "; ";
        check(lets && has.size() == 4 && got.isEmpty() && g.slots[0] == null && g.slots[3] == null, "Auric Observatory: four jars become four stars with an HV core, a fifth stays out (" + lets + " " + has.size() + " " + got + ")");
        String tag = g.own.getTag(ObservatoryWork.STARS).toString();
        reload();
        look(1);
        check(tag.equals(g.own.getTag(ObservatoryWork.STARS).toString()) && ObservatoryWork.sky(g).stars.size() == 4, "Auric Observatory: its stars come over a restart");
        int second = ObservatoryWork.sky(g).stars.get(1).id;
        boolean out = ObservatoryWork.act(g, SoloMenu.STAR_TAKE, second, 0);
        look(12);
        ItemStack jar = null;
        int jars = 0;
        for (ItemStack s : outs()) if (ObservatoryWork.jar(s) != null) {
            jar = s;
            jars += s.stackSize;
        }
        thaumcraft.api.aspects.AspectList al = jar == null ? null : ((thaumcraft.common.blocks.ItemJarNode) jar.getItem()).getAspects(jar);
        check(out && jars == 1 && al != null && looks(ObservatoryWork.jar(jar)).equals(looks(in[1])) && al.getAmount(thaumcraft.api.aspects.Aspect.MAGIC) == 21 && ((thaumcraft.common.blocks.ItemJarNode) jar.getItem()).getNodeType(jar) == thaumcraft.api.nodes.NodeType.UNSTABLE
            && ((thaumcraft.common.blocks.ItemJarNode) jar.getItem()).getNodeModifier(jar) == thaumcraft.api.nodes.NodeModifier.BRIGHT && ObservatoryWork.sky(g).stars.size() == 3, "Auric Observatory: one taken out is Thaumcraft's own jar again, its aspects, kind and brightness as they were (" + jars + " " + (jar == null ? null : jar.getTagCompound()) + ")");

        // What one gives beside an energized node, then wands
        anew(3);
        g.slots[0] = ObservatoryWork.jar(star(0, -1, 60, 60, 60, 60, 60, 60));
        look(6);
        ObservatoryWork.Sky k = ObservatoryWork.sky(g);
        java.util.Arrays.fill(k.vis, 0);
        shine(g, 200);
        int theirs = (int) Math.sqrt(60) * 200;
        SelfTest.log(String.format("RIVAL Auric Observatory: a plain star of 60 each gives %.2f vis of each kind in 10 s, Thaumcraft's energized node %.2f while it is drawn from, and it stores none", k.vis[0] / 100.0, theirs / 100.0));
        check(k.vis[0] == k.vis[5] && k.vis[0] >= theirs * 1.2 && k.vis[0] <= theirs * 1.5, "Auric Observatory: its vis is a little more than an energized node's (" + k.vis[0] + " of " + theirs + ")");
        long had = sum(k.vis);
        ItemStack wand = new ItemStack(thaumcraft.common.config.ConfigItems.itemWandCasting);
        thaumcraft.common.items.wands.ItemWandCasting wc = (thaumcraft.common.items.wands.ItemWandCasting) wand.getItem();
        boolean wandIn = g.isItemValidForSlot(0, wand);
        g.slots[0] = wand;
        look(6);
        long inWand = 0;
        for (String a : Star.PRIMAL) inWand += wc.getVis(wand, thaumcraft.api.aspects.Aspect.getAspect(a));
        long paid = had - sum(k.vis);
        java.util.Arrays.fill(k.vis, 50_000);
        look(12);
        ItemStack full = null;
        for (ItemStack s : outs()) if (s.getItem() == wc) full = s;
        check(wandIn && inWand > 0 && inWand == paid && g.slots[0] == null && full != null && wc.getAllVis(full).getAmount(thaumcraft.api.aspects.Aspect.AIR) == wc.getMaxVis(full) && !g.isItemValidForSlot(0, full), "Auric Observatory: a wand gets just the vis that leaves it, and comes out when it is full (" + inWand + " of " + paid + ")");
        java.util.Arrays.fill(k.vis, 0);
        shine(g, 400_000);
        check(k.vis[2] == ObservatoryWork.store(3), "Auric Observatory: it stores 500 vis of each with an HV core and no more (" + k.vis[2] + ")");

        // Kinds together
        k.stars.clear();
        for (int i = 0; i < 4; i++) k.add(star(i, -1, 64, 64, 64, 64, 64, 64));
        k.changed();
        double plain = 8 * 1.25 * 1.18;
        check(k.kinds == 4 && Math.abs(k.gives[0] - plain * 4.2) < .01 && Math.abs(k.gives[1] - plain * 4.7) < .01 && Math.abs(k.gives[3] - plain * 4.7) < .01, "Auric Observatory: four kinds together give 18% more, each what its kind does (" + java.util.Arrays.toString(k.gives) + ")");

        // Growing: nothing for nothing, no further than its core allows, and the pair of it on magic
        String grow = "";
        double[] ate = new double[2], grew = new double[2];
        for (int level = 0; level < 4; level += 3) {
            anew(3);
            g.slots[0] = ObservatoryWork.jar(star(0, 2, 20, 20, 20, 20, 20, 20));
            look(6);
            for (int p = 0; p < 6; p++) g.slots[p] = new ItemStack(thaumcraft.common.config.ConfigItems.itemShard, 64, p);
            g.slots[6] = new ItemStack(thaumcraft.common.config.ConfigItems.itemShard, 32, 6);
            m.changed = true;
            ObservatoryWork.sweep(g); // before it begins to eat
            int food = 0;
            for (int n : g.essentia.values()) food += n;
            if (food != 6 * 64 * 4 + 32 * 12) grow += "food " + food + "; ";
            Star s = ObservatoryWork.sky(g).stars.get(0);
            int was = s.size();
            all(level, 60);
            for (int i = 0; i < 400 && g.job == null; i++) step(level);
            if (s.mod != 2 && level == 0 || g.job == null) grow += "too soon; ";
            all(level, 20_000);
            s = ObservatoryWork.sky(g).stars.get(0);
            int left = 0;
            for (int n : g.essentia.values()) left += n;
            ate[level / 3] = food - left;
            grew[level / 3] = s.size() - was;
            for (int p : s.primal) if (p > 100) grow += "over " + p + "; ";
            if (s.mod != Star.BRIGHT || s.size() != 600 || g.job != null) grow += looks(s) + " job " + (g.job != null) + "; ";
            SelfTest.log(String.format("Auric Observatory x%d: %d to %d on %.0f food, %d ticks, %.0f EU, %.0f charge", level + 1, was, s.size(), ate[level / 3], ticks, eu, magic));
        }
        check(grow.isEmpty() && ate[1] < ate[0] * .97 && ate[1] > ate[0] * .8, "Auric Observatory: a fading star of 120 grows to 600 and shines bright, no further, and on magic takes less food (" + grow + ate[0] + " " + ate[1] + ")");
        g.essentia.put("aer", 500);
        g.essentia.put("terra", 500);
        m.changed = true;
        all(0, 400);
        check(g.essentia.get("aer") == 500 && g.essentia.get("terra") == 500 && g.job == null, "Auric Observatory: what can't grow eats nothing");

        // The one chosen, and a restart in the middle of a meal
        anew(3);
        k = ObservatoryWork.sky(g);
        k.add(star(0, -1, 10, 0, 0, 0, 0, 0));
        k.add(star(4, -1, 50, 50, 50, 50, 50, 50));
        k.changed();
        int big = k.stars.get(1).id;
        ObservatoryWork.act(g, SoloMenu.STAR_FEED, big, 0);
        for (String a : Star.PRIMAL) g.essentia.put(a, 30);
        m.changed = true;
        for (int i = 0; i < 60 && g.job == null; i++) step(0);
        boolean mid = g.job != null && g.job.extra.getInteger("A") == big;
        int still = ObservatoryWork.sky(g).get(big).size();
        reload();
        all(0, 20_000);
        Star fed = ObservatoryWork.sky(g).get(big), small = ObservatoryWork.sky(g).stars.get(0);
        int over = 0;
        for (int n : g.essentia.values()) over += n;
        check(mid && still == 300 && small.size() == 10 && fed.size() == 402 && over == 6, "Auric Observatory: the star chosen eats, a hungry one for half, and a restart in between costs nothing (" + mid + " " + still + " " + small.size() + " " + fed.size() + " left " + over + ")");

        // Two into one: as shown before, both whole until then, over a restart
        anew(4);
        k = ObservatoryWork.sky(g);
        k.add(star(2, 1, 90, 0, 0, 120, 0, 40));
        k.add(star(3, -1, 40, 70, 0, 120, 0, 10));
        k.add(star(0, -1, 5, 5, 5, 5, 5, 5));
        k.changed();
        int a1 = k.stars.get(0).id, b1 = k.stars.get(1).id;
        String shown = looks(Star.join(k.stars.get(0), k.stars.get(1), ObservatoryWork.cap(4)));
        boolean no = ObservatoryWork.act(g, SoloMenu.STAR_JOIN, a1, a1) || ObservatoryWork.act(g, SoloMenu.STAR_JOIN, a1, 999), yes = ObservatoryWork.act(g, SoloMenu.STAR_JOIN, b1, a1);
        for (int i = 0; i < 60 && g.job == null; i++) step(0);
        ObservatoryWork.act(g, SoloMenu.STAR_TAKE, a1, 0); // not while it is joined
        look(12);
        boolean both = ObservatoryWork.sky(g).stars.size() == 3 && g.job != null && g.own.getIntArray(ObservatoryWork.LEAVE).length == 0;
        reload();
        all(0, 20_000);
        k = ObservatoryWork.sky(g);
        int found = k.stars.size();
        for (ItemStack s : outs()) if (ObservatoryWork.jar(s) != null) found += 10;
        Star born = k.get(Math.min(a1, b1));
        SelfTest.log(String.format("Auric Observatory: joining took %d ticks and %.0f EU; %s", ticks, eu, shown));
        check(!no && yes && both && found == 2 && born != null && looks(born).equals(shown), "Auric Observatory: two become the one it showed, both there until it is done, over a restart (" + no + yes + both + found + " " + (born == null ? null : looks(born)) + ")");

        // One that waits to be joined while another eats, and is taken out: no joining then
        anew(3);
        k = ObservatoryWork.sky(g);
        for (int i = 0; i < 3; i++) k.add(star(i, -1, 30 + i, 30, 30, 30, 30, 30));
        k.changed();
        g.essentia.put("aer", 200);
        m.changed = true;
        for (int i = 0; i < 60 && g.job == null; i++) step(0);
        int c1 = k.stars.get(1).id, c2 = k.stars.get(2).id;
        String gone = looks(k.stars.get(2));
        boolean asked = g.job != null && ObservatoryWork.act(g, SoloMenu.STAR_JOIN, c1, c2) && ObservatoryWork.act(g, SoloMenu.STAR_TAKE, c2, 0);
        String came = "";
        for (ItemStack s : all(0, 20_000)) if (ObservatoryWork.jar(s) != null) came += looks(ObservatoryWork.jar(s));
        check(asked && came.equals(gone) && g.own.getIntArray(ObservatoryWork.PAIR).length == 0 && ObservatoryWork.sky(g).stars.size() == 2, "Auric Observatory: one taken out while it waits to be joined comes out as it was (" + asked + " " + came + ")");

        relays(g);
        byTag(g);

        // What it costs the server with a full sky
        anew(7);
        k = ObservatoryWork.sky(g);
        for (int i = 0; i < 12; i++) k.add(star(i % 6, i % 4 - 1, 300 + i, 200, 300, 400, 100, 600));
        k.changed();
        check(ObservatoryWork.room(g.tier()) == 12 && !g.isItemValidForSlot(0, ObservatoryWork.jar(in[0])), "Auric Observatory: twelve stars with a ZPM core are all it holds");
        look(400);
        nanos = steps = 0;
        look(8000);
        check(nanos / 1000.0 / steps < 15, String.format("Auric Observatory: %.2f us a tick with twelve stars", nanos / 1000.0 / steps));

        // Broken: every star in its jar
        int dropped = 0;
        g.dropAll();
        for (Object o : t.world.loadedEntityList) if (o instanceof net.minecraft.entity.item.EntityItem && ObservatoryWork.jar(((net.minecraft.entity.item.EntityItem) o).getEntityItem()) != null) {
            dropped += ((net.minecraft.entity.item.EntityItem) o).getEntityItem().stackSize;
            ((net.minecraft.entity.item.EntityItem) o).setDead();
        }
        check(dropped == 12 && !g.own.hasKey(ObservatoryWork.STARS), "Auric Observatory: broken, it drops its twelve stars in their jars (" + dropped + ")");
    }

    /** Thaumcraft's relays find it as they find an energized node. */
    private void relays(TileGrandMachine g) {
        anew(3);
        ObservatoryWork.Sky k = ObservatoryWork.sky(g);
        k.add(star(0, -1, 60, 60, 60, 60, 60, 60));
        k.changed();
        java.util.Arrays.fill(k.vis, 10_000);
        ForgeDirection f = ForgeDirection.getOrientation(g.facing());
        int x = g.xCoord + 5 * f.offsetX, y = g.yCoord, z = g.zCoord + 5 * f.offsetZ;
        t.world.setBlock(x, y - 1, z, Blocks.stone, 0, 3);
        t.world.setBlock(x, y, z, thaumcraft.common.config.ConfigBlocks.blockMetalDevice, 14, 3);
        net.minecraft.tileentity.TileEntity te = t.world.getTileEntity(x, y, z);
        int got = 0;
        boolean seen = false;
        if (te instanceof thaumcraft.common.tiles.TileVisRelay) {
            thaumcraft.common.tiles.TileVisRelay r = (thaumcraft.common.tiles.TileVisRelay) te;
            r.orientation = 1;
            for (int i = 0; i < 90; i++) {
                step(0);
                r.updateEntity();
            }
            seen = thaumcraft.api.visnet.VisNetHandler.isNodeValid(r.getParent()) && r.getParent().get() == k.source;
            java.util.Arrays.fill(k.vis, 10_000);
            for (int i = 0; i < 5; i++) got += thaumcraft.api.visnet.VisNetHandler.drainVis(t.world, x + 2, y, z, thaumcraft.api.aspects.Aspect.FIRE, 300);
        }
        check(seen && got == 1500 && k.vis[1] == 8500 && k.vis[0] == 10_000, "Auric Observatory: a vis relay before it finds it, and what is drawn from that leaves it (" + te + " " + seen + " " + got + " " + k.vis[1] + ")");
        g.unform();
        boolean gone = !(te instanceof thaumcraft.common.tiles.TileVisRelay) || !thaumcraft.api.visnet.VisNetHandler.isNodeValid(((thaumcraft.common.tiles.TileVisRelay) te).getParent());
        int none = thaumcraft.api.visnet.VisNetHandler.drainVis(t.world, x + 2, y, z, thaumcraft.api.aspects.Aspect.FIRE, 300);
        check(gone && none == 0, "Auric Observatory: unmade, it gives the relay nothing more (" + gone + " " + none + ")");
        t.world.setBlockToAir(x, y, z);
        t.world.setBlockToAir(x, y - 1, z);
        g.check();
        for (int i = 0; i < 25; i++) g.updateEntity();
    }

    /** Its vis by name, to a machine of the same team, and essentia to it from barrels. */
    private void byTag(TileGrandMachine g) {
        anew(3);
        ObservatoryWork.Sky k = ObservatoryWork.sky(g);
        k.add(star(0, -1, 60, 60, 60, 60, 60, 60));
        k.changed();
        g.setTag(TileRecipeMachine.TAG_FLUID_OUT, "vtsky");
        look(20);
        java.util.Arrays.fill(k.vis, 10_000);
        k.vis[3] = 300;
        int x = g.xCoord + 12, z = g.zCoord + 12;
        TileSoloMachine b = t.machine(SoloKind.BENDER, x, z);
        SoloSelfTest.fresh(b);
        b.owner = SoloSelfTest.OWNER;
        b.check();
        b.setTag(TileSoloMachine.TAG_MAGIC, "other, vtsky");
        long was = sum(k.vis);
        double empty = b.charge = 0, room = b.chargeCap();
        b.pullTags();
        double first = b.charge, paid = (was - sum(k.vis)) * VisTag.CHARGE / 100;
        check(first > 0 && Math.abs(first - paid) <= 1 && first <= room && Math.abs(b.saving - VisTag.SAVING) < .01, "Auric Observatory: a machine far off runs on its vis by name, a hundredth for a hundredth (" + first + " for " + paid + " of " + room + ")");
        b.owner = java.util.UUID.fromString("00000000-0000-0000-0000-00000000aaaa");
        b.charge = 0;
        was = sum(k.vis);
        b.pullTags();
        check(b.charge == 0 && sum(k.vis) == was, "Auric Observatory: another team with the same name gets none");
        b.owner = SoloSelfTest.OWNER;
        java.util.Arrays.fill(k.vis, 10);
        b.pullTags();
        check(b.charge > 0 && b.charge <= 6 && sum(k.vis) == 0, "Auric Observatory: with little left it gives what there is (" + b.charge + ")");
        int[] none = { 100, 0, 0, 0, 0, 0 };
        k.vis[0] = 150;
        String sc = g.scope();
        boolean pay = VisTag.pay(sc, "vtsky", none, false) && k.vis[0] == 150 && VisTag.pay(sc, "VTSKY", none, true) && k.vis[0] == 50 && !VisTag.pay(sc, "vtsky", none, true) && k.vis[0] == 50;
        check(pay, "Auric Observatory: a price in vis is paid whole or not at all");
        g.charge = 0;
        g.setTag(TileSoloMachine.TAG_MAGIC, "vtsky");
        g.pullTags();
        check(g.charge == 0 && k.vis[0] >= 50, "Auric Observatory: its own vis is no fuel to it");
        g.setTag(TileSoloMachine.TAG_MAGIC, "");
        g.setTag(TileRecipeMachine.TAG_FLUID_OUT, "");
        look(21);
        boolean off = VisTag.of(sc, "vtsky").isEmpty();
        g.setTag(TileRecipeMachine.TAG_FLUID_OUT, "vtsky");
        look(21);
        boolean on = VisTag.of(sc, "vtsky").size() == 1;
        long kept = sum(ObservatoryWork.sky(g).vis);
        int many = ObservatoryWork.sky(g).stars.size();
        g.onChunkUnload();
        check(off && on && VisTag.of(sc, "vtsky").isEmpty(), "Auric Observatory: the name goes when its tag does, and when its land is unloaded (" + off + on + ")");
        g.validate();
        look(21);
        k = ObservatoryWork.sky(g);
        check(k.stars.size() == many && sum(k.vis) >= kept && VisTag.of(sc, "vtsky").size() == 1, "Auric Observatory: loaded again it has its stars and its vis, and gives by name (" + k.stars.size() + " " + sum(k.vis) + " of " + kept + ")");
        g.setTag(TileRecipeMachine.TAG_FLUID_OUT, "");
        look(21);
        t.world.setBlockToAir(x, t.y, z);

        com.valier.tweaks.storage.ChannelRig.clear("vtsky_");
        String err = com.valier.tweaks.storage.ChannelRig.essentia(t.world, x, t.y, z, SoloSelfTest.OWNER, "vtsky_a", "aer", 700) + com.valier.tweaks.storage.ChannelRig.essentia(t.world, x + 1, t.y, z, SoloSelfTest.OWNER, "vtsky_l", "lux", 700);
        k.stars.get(0).primal[0] = 100; // what has no room for it leaves it in store
        k.changed();
        g.essentia.clear();
        g.setTag(TileRecipeMachine.TAG_FLUID_IN, "vtsky_a, vtsky_l");
        look(41);
        int air = g.essentia.getOrDefault("aer", 0), left = com.valier.tweaks.storage.ChannelAccess.takeEssentia(sc, "vtsky_a", 9999), lux = com.valier.tweaks.storage.ChannelAccess.takeEssentia(sc, "vtsky_l", 9999);
        check("nullnull".equals(err) && air == 700 && left == 0 && lux == 700 && g.essentia.size() == 1, "Auric Observatory: essentia of the six from barrels by name, and no other (" + err + " " + air + " " + left + " " + lux + ")");
        g.setTag(TileRecipeMachine.TAG_FLUID_IN, "");
        com.valier.tweaks.storage.ChannelRig.clear("vtsky_");
        t.world.setBlockToAir(x, t.y, z);
        t.world.setBlockToAir(x + 1, t.y, z);
    }
}
