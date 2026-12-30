package com.valier.tweaks.machine;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.recipe.QuantumComputerRecipeData;
import gregtech.common.WirelessComputationPacket;
import tectech.thing.CustomItemList;

/**
 * 2.25.0, the Astral Mnemonic Engine: GregTech's Quantum Computer. The circuits that go in its racks go in here, with no
 * vents and no heat. Each gives twice the computation it gives there. It goes to the team's wireless computation network,
 * every tick as GregTech's own wireless hatch sends it. What is in it is added up again only when that changes.
 */
final class QuantumWork extends GrandWork {

    /** EU a tick for one circuit: four take an ampere of ZPM in a rack, for half the computation. */
    static final double EACH = 131_072 / 4 * 2 * .9;
    static final int MIN_TIER = 7, HOLDS = 48;
    /** What a circuit gives in a rack that isn't overclocked is twice its number in NEI. */
    private static final int GIVES = 4;

    private static Map<Long, Float> values;

    static ItemStack donor() {
        return MachineProfile.gregTech() && CustomItemList.Machine_Multi_Computer.hasBeenSet() ? CustomItemList.Machine_Multi_Computer.get(1) : null;
    }

    static boolean available() {
        return donor() != null && CustomItemList.eM_Computer_Bus.hasBeenSet();
    }

    /** GregTech's number for a circuit; 0: it doesn't compute. */
    static float value(ItemStack s) {
        if (s == null) return 0;
        if (values == null) {
            Map<Long, Float> v = new HashMap<>();
            for (GTRecipe r : RecipeMaps.quantumComputerFakeRecipes.getAllRecipes()) {
                QuantumComputerRecipeData d = r.getMetadata(GTRecipeConstants.QUANTUM_COMPUTER_DATA);
                if (d != null && d.computation > 0 && r.mInputs.length > 0 && r.mInputs[0] != null) v.put(key(r.mInputs[0]), d.computation);
            }
            if (v.isEmpty()) return 0; // not made yet
            values = v;
        }
        Float f = values.get(key(s));
        return f == null ? 0 : f;
    }

    static boolean slot(ItemStack s) {
        return MachineProfile.gregTech() && value(s) > 0;
    }

    /** How many circuits it runs: what its core pays for, up to 48 for each tier from ZPM on. */
    static int holds(TileSoloMachine m) {
        return m.tier() < MIN_TIER ? 0 : (int) Math.min(HOLDS * (m.tier() - MIN_TIER + 1), m.amps() * (double) m.volts() / EACH);
    }

    private static final class Load {

        long data;
        int count;
        long last = Long.MIN_VALUE;
    }

    /** The best circuits first, as many as it runs. */
    private static void count(TileGrandMachine m, Load l) {
        int left = holds(m);
        double sum = 0;
        boolean[] seen = new boolean[TileRecipeMachine.IN];
        l.count = 0;
        while (left > 0) {
            int best = -1;
            for (int i = 0; i < seen.length; i++) if (!seen[i] && value(m.slots[i]) > 0 && (best < 0 || value(m.slots[i]) > value(m.slots[best]))) best = i;
            if (best < 0) break;
            seen[best] = true;
            int n = Math.min(left, m.slots[best].stackSize);
            sum += n * value(m.slots[best]);
            l.count += n;
            left -= n;
        }
        l.data = (long) (GIVES * sum);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return slot(s);
    }

    @Override
    void tick(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        m.level = 0;
        m.used = 0;
        MinecraftServer server = MinecraftServer.getServer();
        if (m.tier() < MIN_TIER || m.owner == null || server == null) {
            m.status = m.tier() < MIN_TIER ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED;
            return;
        }
        Load l = m.live instanceof Load ? (Load) m.live : null;
        if (l == null) m.live = l = new Load();
        if (l.last == Long.MIN_VALUE || m.changed || m.clock % 100 == 0) {
            m.changed = false;
            count(m, l);
        }
        if (l.count == 0) {
            m.status = TileRecipeMachine.IDLE;
            return;
        }
        long now = ResearchWork.testClock != 0 ? ResearchWork.testClock : server.getTickCounter();
        if (l.last == now) return; // once a tick, whatever hurries it
        l.last = now;
        double need = l.count * EACH;
        int level = m.overclock > 0 && m.overclock <= 3 && m.stoked() ? m.overclock : 0;
        if (m.eu < need && m.charge < need / TileSoloMachine.EU_PER_CHARGE + m.drain(level)) level = 0;
        if (!m.pay(need, level == 0 ? 0 : m.drain(level))) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        m.status = TileRecipeMachine.RUNNING;
        m.level = level;
        WirelessComputationPacket.getPacketByUserId(m.owner).wirelessEnabled = true;
        WirelessComputationPacket.uploadData(m.owner, l.data * TileRecipeMachine.MULT[level], now);
    }

    @Override
    void stopped(TileSoloMachine m) {
        ((TileGrandMachine) m).live = null;
    }

    @Override
    String note(TileSoloMachine m) {
        Load l = ((TileGrandMachine) m).live instanceof Load ? (Load) ((TileGrandMachine) m).live : new Load();
        return String.format("%,d computation from %d of %d circuits", l.data * TileRecipeMachine.MULT[m.level], l.count, holds(m));
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.quantumComputerFakeRecipes.unlocalizedName };
    }
}
