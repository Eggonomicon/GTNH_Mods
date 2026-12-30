package com.valier.tweaks.machine;

import java.util.List;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;

import gregtech.api.enums.ItemList;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe.RecipeAssemblyLine;
import gregtech.api.util.GTUtility;
import gregtech.common.WirelessComputationPacket;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import tectech.recipe.TecTechRecipeMaps;
import tectech.recipe.TecTechRecipeMaps.TTResearchStationALRecipe;

/**
 * Native research station route. Never issues assembly credentials from a scanner
 * preview, an output filter, an assembly ingredient list or a guessed research cost.
 * Sample and blank remain in their slots until the server receives the last packet.
 */
final class ResearchWork extends SoloWork {

    static final int MIN_TIER = 8;
    /** For the self-test, which runs many ticks in one. */
    static long testClock;
    private static final String STATE = "LineResearch";
    private static final int GRACE = 20, DECAY = 80;

    private static boolean blank(ItemStack s) {
        return s != null && s.stackSize == 1 && AssemblyLineUtils.isItemDataStick(s)
            && (s.getTagCompound() == null || s.getTagCompound().hasNoTags());
    }

    private static int lookup(ItemStack sample) {
        if (sample == null || sample.getItem() == null || sample.stackSize < 1 || sample.stackSize > 64) return -1;
        List<TTResearchStationALRecipe> recipes = TecTechRecipeMaps.researchableALRecipeList;
        for (int i = 0; i < recipes.size(); i++) {
            TTResearchStationALRecipe r = recipes.get(i);
            if (r == null || r.mResearchItem == null || !GTUtility.areStacksEqual(r.mResearchItem, sample, true)) continue;
            // Do not skip a station match in search of a cheaper, later row.
            return ItemStack.areItemStackTagsEqual(r.mResearchItem, sample) ? i : -1;
        }
        return -1;
    }

    static boolean slot(TileGrandMachine m, int i, ItemStack s) {
        return i == 0 ? lookup(s) >= 0 : i == 1 && blank(s);
    }

    static int wants(TileGrandMachine m, ItemStack s) {
        return lookup(s) >= 0 ? 1 : m.slots[1] == null && AssemblyLineUtils.isItemDataStick(s) && !s.hasTagCompound() ? 2 : 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return blank(s) || lookup(s) >= 0;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String[] pages() {
        return new String[] { TecTechRecipeMaps.researchStationFakeRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        if (!(m.live instanceof Session)) return "Sample in 1, blank data stick in 2";
        Session s = (Session) m.live;
        return s.state.getLong("Done") * 100 / s.total + "% researched, needs " + s.rate + "/s";
    }

    private static boolean supported(TTResearchStationALRecipe r) {
        if (r == null || r.getClass() != TTResearchStationALRecipe.class
            || r.mResearchItem == null || r.mResearchItem.stackSize < 1 || r.mResearchItem.stackSize > 64
            || r.mOutput == null || r.mOutput.getItem() == null || r.mOutput.stackSize < 1 || r.mOutput.stackSize > 64
            || r.mComputation <= 0 || r.mComputation > Long.MAX_VALUE / 20
            || r.mComputationRequiredPerSec <= 0 || r.mComputationRequiredPerSec > Long.MAX_VALUE / 8
            || r.mEUt == 0 || r.mEUt == Integer.MIN_VALUE || r.mAmperage <= 0 || r.mAmperage > Short.MAX_VALUE) return false;
        // This TT list contains research rows, not the native assembly rows.
        // The generated stick must resolve through GT's own output-keyed index.
        for (RecipeAssemblyLine line : AssemblyLineUtils.findALRecipeByOutput(r.mOutput)) {
            if (line != null && line.mOutput != null && TileMachine.same(r.mOutput, line.mOutput)
                && line.mOutput.stackSize == r.mOutput.stackSize) return true;
        }
        return false;
    }

    private static final class Session {
        final int index;
        final TTResearchStationALRecipe row;
        final UUID owner, team;
        final ItemStack sample, result;
        final long total, rate, amps;
        final int voltage, hash;
        final NBTTagCompound state;
        long last = Long.MIN_VALUE;

        Session(TileGrandMachine m, UUID leader, int id) {
            index = id;
            row = TecTechRecipeMaps.researchableALRecipeList.get(id);
            owner = m.owner;
            team = leader;
            sample = m.slots[0].copy();
            sample.stackSize = row.mResearchItem.stackSize;
            result = row.mOutput.copy();
            total = row.mComputation * 20L;
            rate = row.mComputationRequiredPerSec;
            voltage = Math.abs(row.mEUt);
            amps = row.mAmperage;
            hash = row.getPersistentHash();
            NBTTagCompound key = new NBTTagCompound();
            key.setString("Owner", owner.toString());
            key.setString("Team", team.toString());
            key.setInteger("Hash", hash);
            key.setTag("Sample", sample.copy().writeToNBT(new NBTTagCompound()));
            key.setTag("Result", result.copy().writeToNBT(new NBTTagCompound()));
            key.setLong("Total", total);
            key.setLong("Rate", rate);
            key.setInteger("Voltage", voltage);
            key.setLong("Amps", amps);
            NBTTagCompound old = m.own.getCompoundTag(STATE);
            if (key.equals(old.getCompoundTag("Key"))
                && old.getLong("Done") >= 0 && old.getLong("Done") < total
                && old.getInteger("Loss") >= 0 && old.getInteger("Loss") < GRACE + DECAY) {
                state = old;
            } else {
                state = new NBTTagCompound();
                state.setTag("Key", key);
                m.own.setTag(STATE, state);
                m.saveSoon();
            }
        }

        boolean current(TileGrandMachine m, UUID leader) {
            return owner.equals(m.owner) && team.equals(leader)
                && index < TecTechRecipeMaps.researchableALRecipeList.size()
                && row == TecTechRecipeMaps.researchableALRecipeList.get(index)
                && m.slots[0] != null && TileMachine.same(sample, m.slots[0])
                && sample.stackSize <= m.slots[0].stackSize && m.slots[0].stackSize <= 64
                && row.mResearchItem != null && sample.stackSize == row.mResearchItem.stackSize
                && GTUtility.areStacksEqual(row.mResearchItem, sample, false)
                && row.mOutput != null && TileMachine.same(result, row.mOutput) && result.stackSize == row.mOutput.stackSize
                && row.mComputation == total / 20 && row.mComputationRequiredPerSec == rate
                && Math.abs(row.mEUt) == voltage && row.mAmperage == amps && row.getPersistentHash() == hash
                && state == m.own.getCompoundTag(STATE);
        }
    }

    private static void clear(TileGrandMachine m) {
        m.live = null;
        if (m.own.hasKey(STATE)) {
            m.own.removeTag(STATE);
            m.saveSoon();
        }
    }

    private static void loss(TileGrandMachine m, Session s) {
        // As with the native station, after one second of grace, decay over four.
        // Partial packets never advance the bar or drain a other stations' supply.
        m.status = TileSoloMachine.NO_RESEARCH;
        long done = s.state.getLong("Done");
        if (done == 0) return;
        int ticks = s.state.getInteger("Loss") + 1;
        if (ticks >= GRACE + DECAY) {
            clear(m);
            return;
        }
        s.state.setInteger("Loss", ticks);
        if (ticks > GRACE) {
            long left = GRACE + DECAY - ticks;
            s.state.setLong("Done", done / (left + 1) * left + done % (left + 1) * left / (left + 1));
        }
    }

    private static int room(TileGrandMachine m) {
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            if (m.slots[i] == null) return i;
        }
        return -1;
    }

    private static ItemStack issue(Session s) {
        if (!supported(s.row)) return null;
        ItemStack written = ItemList.Tool_DataStick.get(1);
        if (written == null) return null;
        written.setTagCompound(new NBTTagCompound());
        written.getTagCompound().setString("author", "Valier Research Station");
        if (!AssemblyLineUtils.setAssemblyLineRecipeOnDataStick(written, s.row)
            || written.getTagCompound() == null || written.getTagCompound().getLong("lastUpdate") <= 0) return null;
        for (RecipeAssemblyLine line : AssemblyLineUtils.findALRecipeFromDataStick(written)) {
            if (line != null && line.mOutput != null && TileMachine.same(s.result, line.mOutput) && line.mOutput.stackSize == s.result.stackSize) {
                return written;
            }
        }
        return null;
    }

    @Override
    void tick(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        m.used = m.level = 0;
        m.status = TileRecipeMachine.IDLE;
        if (m.slots[0] == null || !blank(m.slots[1]) || m.slots[0] == m.slots[1]) {
            clear(m);
            if (m.slots[0] != null || m.slots[1] != null) m.status = TileSoloMachine.LACKS;
            return;
        }
        for (int i = 2; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) {
            m.status = TileSoloMachine.LACKS;
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        UUID team = m.owner == null ? null : SpaceProjectManager.getLeader(m.owner);
        if (team == null || server == null) {
            clear(m);
            m.status = TileSoloMachine.NO_RESEARCH;
            return;
        }
        Session s = m.live instanceof Session ? (Session) m.live : null;
        if (s != null && !s.current(m, team)) {
            clear(m);
            return;
        }
        if (s == null) {
            int id = lookup(m.slots[0]);
            if (id < 0 || !supported(TecTechRecipeMaps.researchableALRecipeList.get(id))
                || m.slots[0].stackSize < TecTechRecipeMaps.researchableALRecipeList.get(id).mResearchItem.stackSize) {
                clear(m);
                m.status = TileSoloMachine.LACKS;
                return;
            }
            m.live = s = new Session(m, team, id);
        }
        if (m.tier() < MIN_TIER || m.volts() < s.voltage || m.amps() < s.amps) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        int dest = room(m);
        if (dest < 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        long now = testClock != 0 ? testClock : server.getTickCounter();
        if (s.last == now) return;
        s.last = now;
        double power = s.voltage * (double) s.amps * m.power();
        if (!(power > 0) || !(m.eu >= power || m.charge >= power / TileSoloMachine.EU_PER_CHARGE)) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        WirelessComputationPacket packet = WirelessComputationPacket.getPacketByUserId(m.owner);
        if (packet == null || !packet.wirelessEnabled) {
            loss(m, s);
            return;
        }
        // Refresh the native double buffer before checking its size. A request
        // for zero rotates it but cannot consume another station's remainder.
        WirelessComputationPacket.downloadData(m.owner, 0L, now);
        long available = packet.getAvailableComputationStored();
        if (available < s.rate) {
            loss(m, s);
            return;
        }
        long done = s.state.getLong("Done");
        if (done < 0 || done >= s.total) {
            clear(m);
            return;
        }
        long left = s.total - done;
        // As the native station it uses all the computation there is; on magic each unit counts 2, 3 or 4 times
        int level = m.overclock > 0 && m.overclock <= 3 && m.stoked() ? m.overclock : 0;
        if (m.eu < power && m.charge < power / TileSoloMachine.EU_PER_CHARGE + m.drain(level)) level = 0;
        long mult = 1L + level, ask = Math.min(available, (left + mult - 1) / mult), gain = Math.min(left, ask * mult);
        ItemStack output = gain >= left ? issue(s) : null;
        if (gain >= left && output == null) {
            clear(m);
            m.status = TileSoloMachine.NO_RESEARCH;
            return;
        }
        if (WirelessComputationPacket.downloadData(m.owner, ask, now) != ask) {
            loss(m, s);
            return;
        }
        if (!m.pay(power, level == 0 ? 0 : m.drain(level))) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        m.status = TileRecipeMachine.RUNNING;
        m.level = level;
        if (gain < left) {
            s.state.setLong("Done", done + gain);
            s.state.setInteger("Loss", 0);
            return;
        }
        m.slots[0].stackSize -= s.sample.stackSize;
        m.slots[1] = null;
        tidy(m);
        m.slots[dest] = output;
        m.finished++;
        clear(m);
    }
}
