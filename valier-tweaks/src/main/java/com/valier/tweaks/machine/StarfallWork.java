package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;

import WayofTime.alchemicalWizardry.AlchemicalWizardry;
import WayofTime.alchemicalWizardry.ModBlocks;
import WayofTime.alchemicalWizardry.api.alchemy.energy.ReagentRegistry;
import WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler;
import WayofTime.alchemicalWizardry.common.summoning.meteor.Meteor;
import WayofTime.alchemicalWizardry.common.summoning.meteor.MeteorComponent;
import WayofTime.alchemicalWizardry.common.summoning.meteor.MeteorRegistry;
import cpw.mods.fml.common.Loader;
import gregtech.api.enums.GTValues;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;

/**
 * 2.26.0, the Starfall Altar: instead of Blood Magic's Mark of the Falling Tower. The same focus calls the same star, whatever
 * the pack's list of meteors says; the altar takes it apart in the light and nothing lands in the world: no crater, no blocks to
 * place, light and dig out. A star is as large as with the ritual's best reagents and all of it is ore, two and a half times
 * over, which is more than a pickaxe with Fortune III brings home; it costs half the life essence, from its tank or its owner's
 * network. Each core above IV doubles how many fall together.
 */
final class StarfallWork extends DrawerWork {

    static final int MIN_TIER = 5, TICKS = 400, WIDER = 2, KEEP = 4096;
    static final double MORE = 2.5, PRICE = .5;
    static final String HAUL = "Haul";

    /** One star: what falls out of it, on average. */
    static final class Star {

        Meteor of;
        long cost;
        int blocks, tint;
        /** By name: how many. */
        final Map<String, Double> gives = new LinkedHashMap<>();
        /** How many ores the ritual's has, at its plainest and with every reagent. */
        double plain, best;
    }

    private static Map<String, Star> stars;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("AWWayofTime") && donor() != null;
    }

    static ItemStack donor() {
        return ModBlocks.blockMasterStone == null ? null : new ItemStack(ModBlocks.blockMasterStone);
    }

    static ItemStack crystal() { // the awakened one, that the ritual needs too
        return new ItemStack(WayofTime.alchemicalWizardry.ModItems.activationCrystal, 1, 1);
    }

    /** By the name of its focus. */
    static Map<String, Star> stars() {
        if (stars != null) return stars;
        if (MeteorRegistry.meteorList == null || MeteorRegistry.meteorList.isEmpty()) return Collections.emptyMap();
        Map<String, Star> all = new LinkedHashMap<>();
        List<WayofTime.alchemicalWizardry.api.alchemy.energy.Reagent> every = new ArrayList<>(ReagentRegistry.reagentList.values());
        for (Object o : MeteorRegistry.meteorList) {
            Meteor m = (Meteor) o;
            if (m == null || m.focusItem == null || m.focusItem.getItem() == null) continue;
            Star s = new Star();
            s.of = m;
            s.cost = (long) Math.ceil(m.cost * PRICE);
            s.blocks = ball(m.radius + WIDER);
            List<?> ores = Meteor.removeBlocksMissingRequiredReagents(m.ores, every);
            double sum = 0;
            for (Object c : ores) if (((MeteorComponent) c).getBlock() != null) sum += ((MeteorComponent) c).getWeight();
            if (sum <= 0) continue;
            int most = 0;
            for (Object c : ores) {
                MeteorComponent q = (MeteorComponent) c;
                ItemStack b = q.getBlock();
                if (b == null || b.getItem() == null) continue;
                s.gives.merge(name(b), s.blocks * MORE * q.getWeight() / sum, Double::sum);
                if (q.getWeight() > most) {
                    most = q.getWeight();
                    s.tint = colour(b);
                }
            }
            s.plain = ball(m.radius) * (1 - Math.min(100, Math.max(0, m.fillerChance)) / 100.0);
            s.best = s.blocks;
            all.putIfAbsent(name(m.focusItem), s);
        }
        return MachineProfile.loaded() ? stars = all : all;
    }

    /** Blocks in a meteor of that radius, counted as the ritual does. */
    static int ball(int r) {
        int n = 0;
        double most = (r + .5) * (r + .5);
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) for (int k = -r; k <= r; k++) if (i * i + j * j + k * k < most) n++;
        return n;
    }

    private static int colour(ItemStack b) {
        ItemData d = GTOreDictUnificator.getItemData(b);
        short[] c = d == null || d.mMaterial == null || d.mMaterial.mMaterial == null ? null : d.mMaterial.mMaterial.mRGBa;
        return c == null || c.length < 3 ? 0 : LeyWork.bright((c[0] & 255) << 16 | (c[1] & 255) << 8 | c[2] & 255);
    }

    static Fluid life() {
        return AlchemicalWizardry.lifeEssenceFluid;
    }

    /** How many fall together. */
    static int most(int tier) {
        return tier < MIN_TIER ? 0 : 1 << tier - MIN_TIER;
    }

    @Override
    List<Row> of(ItemStack out) {
        return Collections.emptyList();
    }

    @Override
    List<Row> all() {
        return Collections.emptyList();
    }

    @Override
    boolean makes(ItemStack s) {
        return false;
    }

    @Override
    int keeps(ItemStack[] make, String part) {
        return stars().containsKey(part) ? KEEP : 0;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && f == life();
    }

    @Override
    String[] pages() {
        return new String[0];
    }

    // ---- life essence ---------------------------------------------------------------------------------------------------------

    private static String owner(TileGrandMachine m) {
        UUID id = m.owner;
        MinecraftServer s = MinecraftServer.getServer();
        GameProfile p = id == null || s == null ? null : s.func_152358_ax().func_152652_a(id);
        return p == null ? null : p.getName();
    }

    static long tank(TileGrandMachine m) {
        long n = 0;
        for (FluidStack f : m.fluidIn) if (f != null && f.getFluid() == life()) n += f.amount;
        return n;
    }

    static long network(TileGrandMachine m) {
        String o = owner(m);
        return o == null ? 0 : Math.max(0, SoulNetworkHandler.getCurrentEssence(o));
    }

    /** From its tanks first. */
    private static void pay(TileGrandMachine m, long lp) {
        for (int i = 0; i < m.fluidIn.length && lp > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || f.getFluid() != life()) continue;
            int n = (int) Math.min(lp, f.amount);
            f.amount -= n;
            if (f.amount <= 0) m.fluidIn[i] = null;
            lp -= n;
        }
        if (lp > 0) SoulNetworkHandler.syphonFromNetwork(owner(m), (int) lp);
    }

    // ---- its work -------------------------------------------------------------------------------------------------------------

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) return "IV core or higher";
        if (m.job != null) return m.many > 1 ? m.many + " stars are falling" : "A star is falling";
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        if (m.getWorldObj() != null && LeyWork.sky(m.getWorldObj(), m.xCoord - 4 * d.offsetX, m.yCoord + 6, m.zCoord - 4 * d.offsetZ) <= 0) return "It sees no sky";
        Star s = null;
        String kind = null;
        for (Map.Entry<String, Long> e : stock(m).entrySet()) if (e.getValue() > 0 && stars().containsKey(e.getKey())) {
            Star q = stars().get(e.getKey());
            if (s == null || q.cost < s.cost) {
                s = q;
                kind = e.getKey();
            }
        }
        if (s == null) return "Put in the focus of a meteor";
        long has = tank(m) + network(m);
        if (has < s.cost) return String.format("Lacks %,d LP for %s", s.cost - has, stack(kind, 1).getDisplayName());
        return m.own.hasKey(HAUL) ? "Its ore has nowhere to go" : null;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (m.own.hasKey(HAUL)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        List<String> foci = new ArrayList<>();
        Map<String, Long> stock = stock(m);
        for (String k : stars().keySet()) if (stock.getOrDefault(k, 0L) > 0) foci.add(k);
        if (foci.isEmpty()) {
            m.why = 0;
            return null;
        }
        if (LeyWork.sky(m.getWorldObj(), m.xCoord - 4 * d.offsetX, m.yCoord + 6, m.zCoord - 4 * d.offsetZ) <= 0) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        long lp = tank(m) + network(m);
        int turn = m.own.getInteger("Turn");
        for (int i = 0; i < foci.size(); i++) {
            String k = foci.get((turn + i) % foci.size());
            Star s = stars().get(k);
            int p = (int) Math.min(Math.min(most(m.tier()), stock.get(k)), s.cost <= 0 ? Integer.MAX_VALUE : lp / s.cost);
            if (p < 1) continue;
            m.own.setInteger("Turn", (turn + i + 1) % foci.size());
            pay(m, s.cost * p);
            use(m, k, p);
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = new ItemStack[0];
            j.chance = new int[0];
            j.fluid = new FluidStack[0];
            j.fluidChance = new int[0];
            j.parallel = p;
            j.total = TICKS * m.time();
            j.eut = (int) GTValues.VP[MIN_TIER];
            j.power = (double) j.eut * p * m.power();
            j.extra = new NBTTagCompound();
            j.extra.setString("Star", k);
            m.last = null;
            m.changed = true;
            m.why = 0;
            m.star = m.getWorldObj().getTotalWorldTime();
            m.tint = s.tint;
            m.many = p;
            m.sync();
            return j;
        }
        m.why = TileSoloMachine.LACKS;
        return null;
    }

    /** On magic there is more in each star: half as much again at x4. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) o;
        Star s = j.extra == null ? null : stars().get(j.extra.getString("Star"));
        if (s == null) return;
        double more = j.parallel * (j.done <= 0 ? 1 : 1 + Math.max(0, j.bonus / j.done - 1) / 4);
        for (Map.Entry<String, Double> e : s.gives.entrySet()) {
            double n = Math.min(1 << 30, e.getValue() * more);
            int whole = (int) n;
            if (m.getWorldObj().rand.nextDouble() < n - whole) whole++;
            add(m, HAUL, e.getKey(), whole);
        }
        swept(m);
    }

    @Override
    void swept(TileGrandMachine m) {
        if (m.own.hasKey(HAUL)) for (Object k : m.own.getCompoundTag(HAUL).func_150296_c().toArray()) back(m, HAUL, (String) k);
    }
}
