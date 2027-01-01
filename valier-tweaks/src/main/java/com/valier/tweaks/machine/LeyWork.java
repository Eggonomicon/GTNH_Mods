package com.valier.tweaks.machine;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.TCAspects;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.misc.WirelessNetworkManager;
import thaumcraft.api.aspects.Aspect;

/**
 * 2.26.0: the three halls that make EU of magic. The Leyheart drinks essentia of any kind, for twice what GregTech's Magical
 * Energy Absorber gets of it. The Ember Maelstrom burns embers, shards, wisp essence and GregTech's magic fuels, and the longer
 * it burns the more it gets of each. The Starwell takes nothing: starlight. Each gives 16 A of its core's voltage (the Starwell
 * 4 at night), four times that on magic, and what nobody takes is not made and uses nothing up.
 * A tick is one push of EU; fuel is counted out once a second, and to the wireless network goes one entry a second.
 */
final class LeyWork extends GrandWork {

    static final int MIN_TIER = 3, WIRELESS_TIER = 6, WIRELESS = 1, AMPS = 16, STARS = 4, HOLD = 1_000_000, HOT = 6000;
    /** Times what GregTech gets of an essentia (a fuel gives as much as there, and twice that in a hot hall); EU in one magical charge. */
    static final double MORE = 2, CHARGE = 50;
    static final String STORE = "Fire", HEAT = "Heat";
    private static final Map<String, Long> ESSENTIA = new HashMap<>();
    private static final Map<String, Long> SOLID = new HashMap<>();

    private final GrandKind k;

    LeyWork(GrandKind k) {
        this.k = k;
    }

    static boolean available() {
        return MachineProfile.gregTech() && ItemList.MagicEnergyAbsorber_HV.hasBeenSet() && ItemList.MagicEnergyConverter_HV.hasBeenSet();
    }

    // ---- what there is in things --------------------------------------------------------------------------------------------

    /** GregTech's EU of an essentia, at its best. */
    static long theirs(String aspect) {
        TCAspects a;
        try {
            a = TCAspects.valueOf(aspect.toUpperCase(Locale.ENGLISH));
        } catch (IllegalArgumentException other) {
            a = TCAspects.AER;
        }
        return a.mValue * 320L;
    }

    static long essentia(String aspect) {
        return ESSENTIA.computeIfAbsent(aspect, a -> (long) (theirs(a) * MORE));
    }

    /** EU of one of these in a cold hall; 0: it doesn't burn here. */
    static long solid(ItemStack s) {
        if (s == null || s.getItem() == null || s.hasTagCompound()) return 0;
        String key = DrawerWork.name(s);
        Long had = SOLID.get(key);
        if (had != null) return had;
        ItemStack one = s.copy();
        one.stackSize = 1;
        long eu = 0;
        MagicFuels.Fuel f = MagicFuels.of(one);
        if (f != null) eu = (long) (f.charge * CHARGE);
        GTRecipe r = RecipeMaps.magicFuels.findRecipeQuery().items(one).find();
        if (r != null && r.mEnabled && r.mSpecialValue > 0 && GTUtility.getFluidForFilledItem(one, true) == null && GTUtility.getContainerItem(one, true) == null)
            eu = Math.max(eu, r.mSpecialValue * 1000L);
        if (MachineProfile.loaded()) SOLID.put(key, eu);
        return eu;
    }

    /** How much starlight there is, 0 to 1. */
    static double sky(World w, int x, int y, int z) {
        if (w.provider.hasNoSky && w.provider.dimensionId != 1 || !w.canBlockSeeTheSky(x, y, z)) return 0;
        if (w.provider.dimensionId == 1 || cpw.mods.fml.common.Loader.isModLoaded("GalacticraftCore") && Space.is(w)) return 1; // nothing between it and the stars
        return (w.isDaytime() ? .5 : 1) * (w.isRaining() ? .5 : 1);
    }

    private static final class Space {

        static boolean is(World w) {
            return w.provider instanceof micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider;
        }
    }

    // ---- its work -----------------------------------------------------------------------------------------------------------

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return k == GrandKind.MAELSTROM && solid(s) > 0;
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    @Override
    String[] pages() {
        return new String[0];
    }

    static double heat(TileGrandMachine m) {
        return m.own.getInteger(HEAT) / (double) HOT;
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) return "HV core or higher";
        if (m.mode == WIRELESS && m.tier() < WIRELESS_TIER) return "Wireless: LuV core or higher";
        boolean full = m.status == TileRecipeMachine.FULL;
        if (k == GrandKind.STARWELL) {
            double s = m.live instanceof Double ? (Double) m.live : 0;
            return s <= 0 ? "It sees no sky" : full ? nobody(m) : s >= 1 ? "Full starlight" : String.format("%.0f%% starlight", s * 100);
        }
        if (full) return nobody(m);
        if (k == GrandKind.MAELSTROM) return m.status == TileSoloMachine.LACKS ? "Put in embers, shards or wisp essence" : String.format("Heat %.0f%%: x%.1f from each fuel", heat(m) * 100, 1 + heat(m));
        return m.status == TileSoloMachine.LACKS ? "Bring it essentia, any kind" : String.format("Holds %,d essentia", m.essentiaHeld());
    }

    private static String nobody(TileGrandMachine m) {
        return m.mode == WIRELESS ? "No wireless network" : "Nothing at the front takes EU";
    }

    /** Puts at least so many EU in its store, if there is enough to burn. */
    private void stoke(TileGrandMachine m, double want) {
        double has = m.own.getDouble(STORE);
        if (has >= want) return;
        if (k == GrandKind.LEYHEART) while (has < want && !m.essentia.isEmpty()) {
            String most = null;
            int n = 0;
            for (Map.Entry<String, Integer> e : m.essentia.entrySet()) if (e.getValue() > n) {
                most = e.getKey();
                n = e.getValue();
            }
            if (most == null) break;
            long each = essentia(most);
            n = m.takeEssentia(most, (int) Math.min(n, Math.ceil((want - has) / each)));
            if (n <= 0) break;
            has += (double) n * each;
            Aspect a = Aspect.getAspect(most);
            m.tint = a == null ? 0 : bright(a.getColor());
        }
        else {
            double hot = 1 + heat(m);
            for (int i = 0; i < TileRecipeMachine.IN && has < want; i++) {
                double each = solid(m.slots[i]) * hot;
                if (each <= 0) continue;
                int n = (int) Math.min(m.slots[i].stackSize, Math.ceil((want - has) / each));
                m.slots[i].stackSize -= n;
                if (m.slots[i].stackSize <= 0) m.slots[i] = null;
                has += n * each;
            }
        }
        m.own.setDouble(STORE, has);
    }

    /** A colour as light: its strongest part full. */
    static int bright(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, top = Math.max(1, Math.max(r, Math.max(g, b)));
        if (top < 40) return 0x8060C0; // darkness shines violet
        return r * 255 / top << 16 | g * 255 / top << 8 | b * 255 / top;
    }

    /** On magic it can live on what it drinks. */
    private static void charge(TileGrandMachine m, double need) {
        if (m.charge >= need) return;
        for (String a : m.essentia.keySet().toArray(new String[0])) {
            MagicFuels.Fuel f = MagicFuels.ofAspect(a);
            if (f == null) continue;
            m.addCharge((double) f.charge * m.takeEssentia(a, (int) Math.ceil((need - m.charge) / f.charge)), f.saving);
            if (m.charge >= need) return;
        }
    }

    @Override
    void tick(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        boolean second = m.clock % 20 == 0, running = m.status == TileRecipeMachine.RUNNING;
        if (!second && (m.mode == WIRELESS || !running)) return; // the last second's stands
        m.changed = false;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        if (m.ledger != null) m.ledger.sent = 0;
        int ticks = m.mode == WIRELESS ? 20 : 1;
        if (second && !running && m.own.getInteger(HEAT) > 0) m.own.setInteger(HEAT, Math.max(0, m.own.getInteger(HEAT) - 80)); // it cools
        if (m.tier() < MIN_TIER || m.mode == WIRELESS && m.tier() < WIRELESS_TIER) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (!m.allowed()) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        boolean stars = k == GrandKind.STARWELL;
        double rate = m.volts() * (double) (stars ? STARS : AMPS);
        if (stars) {
            if (second || !(m.live instanceof Double)) {
                ForgeDirection d = ForgeDirection.getOrientation(m.facing);
                m.live = sky(w, m.xCoord - 3 * d.offsetX, m.yCoord + 6, m.zCoord - 3 * d.offsetZ);
            }
            rate *= (Double) m.live;
        }
        long base = (long) rate;
        if (!stars) {
            if (second || m.own.getDouble(STORE) < base * (double) ticks) stoke(m, base * 20.0);
            base = (long) Math.min(base, m.own.getDouble(STORE) / ticks);
        }
        if (base < 1) {
            m.status = TileSoloMachine.LACKS;
            return;
        }
        double drain = m.overclock == 0 ? 0 : m.drain(m.overclock) * ticks;
        if (second && k == GrandKind.LEYHEART && drain > 0) charge(m, Math.min(m.chargeCap(), drain * 40 / ticks));
        int level = PowerRules.boost(m.overclock, m.charge, drain);
        long sent = m.mode == WIRELESS ? beam(m, base * (1 + level) * ticks) : push(m, w, base * (1 + level));
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        int paid = (int) Math.min(level, (sent - 1) / (base * ticks)); // magic only for what more was taken
        if (paid > 0) m.charge = Math.max(0, m.charge - m.drain(paid) * ticks);
        if (!stars) m.own.setDouble(STORE, Math.max(0, m.own.getDouble(STORE) - sent / (1.0 + paid)));
        if (k == GrandKind.MAELSTROM && m.own.getInteger(HEAT) < HOT) m.own.setInteger(HEAT, Math.min(HOT, m.own.getInteger(HEAT) + ticks));
        m.level = paid;
        m.onMagic = paid > 0;
        m.status = TileRecipeMachine.RUNNING;
        m.ledger().sent = sent / ticks;
        m.saveSoon();
    }

    private static long beam(TileGrandMachine m, long eu) {
        if (m.owner == null) return 0;
        WirelessNetworkManager.strongCheckOrAddUser(m.owner);
        return WirelessNetworkManager.addEUToGlobalEnergyMap(m.owner, BigInteger.valueOf(eu)) ? eu : 0;
    }

    private static long push(TileGrandMachine m, World w, long eu) {
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + d.offsetX, y = m.yCoord, z = m.zCoord + d.offsetZ;
        if (!w.blockExists(x, y, z)) return 0;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || TileSoloMachine.of(te) == m) return 0;
        long amps = Math.min(AMPS * 4, 1 + (eu - 1) / m.volts()), volts = Math.min(m.volts(), eu / amps); // whole packets
        return Math.max(0, GridEnergy.pushRated(te, d, volts * amps, volts, amps));
    }

}
