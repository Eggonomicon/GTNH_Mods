package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTEIndustrialElectromagneticSeparator;
import gregtech.common.tileentities.machines.multi.MTEIndustrialLaserEngraver;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoTunnel;

/** Additional optics and field settings on the existing shells. Only entered under the GT profile. */
final class FocusWork {
    private FocusWork() {}

    private static final int STOCK = 5, GLASS_OR_PLATE = 5, HOLDER = 6, DRIVER = 7, DONOR = 8;
    private static final String PROOF = "Focus58";
    private static final ItemList[] MAGNETS = {
        ItemList.Electromagnet_Iron, ItemList.Electromagnet_Steel, ItemList.Electromagnet_Neodymium,
        ItemList.Electromagnet_Samarium, ItemList.Electromagnet_Tengam
    };
    private static final int[] LANES = { 8, 24, 48, 96, 256 };
    private static final double[] FIELD_POWER = { .8, .75, .7, .6, .5 };

    private static boolean ordinary(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static IMetaTileEntity unit(ItemStack s) {
        int id = s.getItemDamage();
        if (s.stackSize != 1 || id < 0 || id >= GregTechAPI.METATILEENTITIES.length) return null;
        IMetaTileEntity e = ItemMachines.getMetaTileEntity(s);
        return e != null && GregTechAPI.METATILEENTITIES[id] == e ? e : null;
    }

    private static boolean matches(ItemList k, ItemStack s) {
        if (!k.hasBeenSet()) return false;
        ItemStack canonical = k.get(1);
        return canonical != null && s.stackSize == 1 && TileMachine.same(s, canonical);
    }

    private static boolean donor(boolean beam, ItemStack s) {
        IMetaTileEntity e = unit(s);
        return e != null && (beam ? s.getItemDamage() == 3004 && e.getClass() == MTEIndustrialLaserEngraver.class
            && matches(ItemList.Machine_Multi_IndustrialLaserEngraver, s)
            : s.getItemDamage() == 358 && e.getClass() == MTEIndustrialElectromagneticSeparator.class
            && matches(ItemList.Machine_Multi_IndustrialElectromagneticSeparator, s));
    }

    private static int magnet(ItemStack s) {
        int n = s.getItemDamage() - 32345;
        return n >= 0 && n < MAGNETS.length && matches(MAGNETS[n], s)
            && MTEIndustrialElectromagneticSeparator.isValidElectromagnet(s) ? n : -1;
    }

    private static MTEHatchDynamoTunnel laser(ItemStack s) {
        IMetaTileEntity e = unit(s);
        if (e == null || e.getClass() != MTEHatchDynamoTunnel.class || s.hasTagCompound()) return null;
        MTEHatchDynamoTunnel t = (MTEHatchDynamoTunnel) e;
        int tier = t.mTier;
        return tier >= 5 && tier <= VoltageIndex.UXV && t.getOutputTier() == tier
            && t.maxAmperesOut() > 0 && t.maxAmperesOut() <= t.maxAmperes ? t : null;
    }

    private static int glass(ItemStack s) {
        if (s.hasTagCompound()) return -1;
        Block b = Block.getBlockFromItem(s.getItem());
        if (b == null || Item.getItemFromBlock(b) != s.getItem()) return -1;
        Integer rating = GlassTier.getGlassBlockTier(b, s.getItemDamage());
        return rating == null ? -1 : rating;
    }

    private static boolean hardware(boolean beam, int slot, ItemStack s) {
        if (!ordinary(s)) return false;
        if (slot == DONOR) return donor(beam, s);
        if (slot == DRIVER) return beam ? laser(s) != null : magnet(s) >= 0;
        if (slot == HOLDER) return beam ? glass(s) >= 5 : matches(ItemList.Hatch_Electromagnet, s);
        if (slot == GLASS_OR_PLATE) return beam ? GregTechAPI.sLaserRender != null && s.stackSize == 1
            && s.getItem() == Item.getItemFromBlock(GregTechAPI.sLaserRender)
            && s.getItemDamage() == 0 && !s.hasTagCompound() : glass(s) >= 1;
        return false;
    }

    /** The first five actual inventories stay under the normal map, filter and slot policy. */
    static boolean slot(GrandKind k, int mode, int slot, ItemStack s) {
        if (!MachineProfile.gregTech() || !k.focus58(mode) || slot < STOCK || slot > DONOR) return false;
        try {
            return hardware(k == GrandKind.ENGRAVER, slot, s);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    /** Its tags fill inputs 1 to 5: one place for each kind of item. Parts are never pulled. */
    static int wants(TileGrandMachine m, ItemStack s) {
        if (!MachineProfile.accepts(m, s)) return 0;
        int free = -1;
        for (int i = 0; i < STOCK; i++) {
            if (m.slots[i] == null) {
                if (free < 0) free = i;
            } else if (TileMachine.same(m.slots[i], s)) return m.slots[i].stackSize < s.getMaxStackSize() ? 1 << i : 0;
        }
        return free < 0 ? 0 : 1 << free;
    }

    static final class Rating {
        int lanes;
        long volts;
        double power;
    }

    private static Rating read(TileGrandMachine m) {
        GrandKind k = m.kind();
        if (!MachineProfile.gregTech() || !k.focus58(m.mode) || m.tier() < 4 || m.length != 4 || m.checkIn != 0)
            return null;
        boolean beam = k == GrandKind.ENGRAVER;
        for (int i = STOCK; i <= DONOR; i++) if (!hardware(beam, i, m.slots[i])) return null;
        Rating rating = new Rating();
        rating.volts = m.volts();
        rating.power = m.power();
        if (beam) {
            MTEHatchDynamoTunnel t = laser(m.slots[DRIVER]);
            if (t == null || m.slots[HOLDER].stackSize < 3 || glass(m.slots[HOLDER]) < t.mTier) return null;
            if (t.mTier < VoltageIndex.UXV)
                rating.volts = Math.min(rating.volts, GTValues.V[t.mTier + 1]);
            rating.lanes = m.lanes() + 2 * (int) Math.cbrt(t.maxAmperesOut()); // on top of what the machine does anyway
        } else {
            int rank = magnet(m.slots[DRIVER]);
            if (rank < 0 || m.slots[GLASS_OR_PLATE].stackSize < 12) return null;
            rating.lanes = m.lanes() + LANES[rank];
            rating.power = Math.min(rating.power, FIELD_POWER[rank]);
        }
        rating.power *= .95;
        return rating;
    }

    private static Rating rating(TileGrandMachine m) {
        try {
            return read(m);
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    static int parallel(TileGrandMachine m) {
        Rating r = rating(m);
        return r == null ? 0 : r.lanes;
    }

    static String note(TileGrandMachine m) {
        if (m.job != null && m.job.extra != null && m.job.extra.hasKey(PROOF)
            && m.job.extra.getInteger("Mode") != m.mode) return "Restore mode " + m.job.extra.getInteger("Mode");
        if (!m.kind().focus58(m.mode)) return null;
        Rating r = rating(m);
        if (r != null) return r.lanes + " at once, up to " + r.volts + " V";
        if (m.tier() < 4) return "EV+ core needed";
        return m.kind() == GrandKind.ENGRAVER ? "6 plate · 7 glass ×3 · 8 laser · 9 engraver"
            : "6 glass ×12 · 7 housing · 8 magnet · 9 exhibitor";
    }

    /** Reusable catalysts stay in their physical inputs throughout a ticket, including across a save. */
    private static final class Proof {
        final NBTTagCompound receipt;
        final ItemStack[] kept = new ItemStack[DONOR + 1];
        int mask;
        IMetaTileEntity machine, source;

        Proof(NBTTagCompound receipt) {
            this.receipt = receipt;
            mask = receipt.getInteger("Kept");
            for (int i = 0; i <= DONOR; i++) if ((mask & 1 << i) != 0)
                kept[i] = ItemStack.loadItemStackFromNBT(receipt.getCompoundTag("Keep" + i));
        }

        void retain(TileGrandMachine m, int index) {
            mask |= 1 << index;
            kept[index] = m.slots[index].copy();
            receipt.setTag("Keep" + index, kept[index].writeToNBT(new NBTTagCompound()));
            receipt.setInteger("Kept", mask);
        }

        void bind(TileGrandMachine m) {
            machine = unit(m.slots[DONOR]);
            if (m.kind() == GrandKind.ENGRAVER) source = unit(m.slots[DRIVER]);
        }

        boolean matches(TileGrandMachine m) {
            if ((mask & 480) != 480 || mask > 511 || mask < 0) return false;
            for (int i = 0; i <= DONOR; i++) {
                if ((mask & 1 << i) == 0) continue;
                ItemStack a = m.slots[i], b = kept[i];
                if (!ordinary(a) || b == null || !TileMachine.same(a, b)
                    || (i >= STOCK && a.stackSize < b.stackSize)) return false;
            }
            return true;
        }
    }

    private static Proof ticket(TileGrandMachine m, GTRecipe r, Rating g) {
        Proof p = new Proof(new NBTTagCompound());
        p.receipt.setInteger(PROOF, m.kind() == GrandKind.ENGRAVER ? 3004 : 358);
        p.receipt.setInteger("Mode", m.mode);
        p.receipt.setInteger("Core", m.tier());
        p.receipt.setInteger("World", m.getWorldObj().provider.dimensionId);
        p.receipt.setInteger("Amps", m.amps());
        p.receipt.setInteger("Clean", SoloRecipes.clean(m, r));
        p.receipt.setInteger("Special", r.mSpecialValue);
        p.receipt.setInteger("Lanes", g.lanes);
        p.receipt.setInteger("Circuit", m.circuit);
        for (int i = STOCK; i <= DONOR; i++) p.retain(m, i);
        boolean paidInput = false;
        for (ItemStack required : r.mInputs) {
            if (required == null) continue;
            if (required.stackSize < 0 || required.getItem() == null) return null;
            boolean dial = GTUtility.isAnyIntegratedCircuit(required);
            if (required.stackSize > 0) {
                // A virtual selector is never a consumable ingredient.
                if (dial && m.circuit != 0) return null;
                paidInput = true;
                continue;
            }
            if (dial && m.circuit > 0 && GTUtility.areStacksEqual(required, SteamRecipes.circuit(m.circuit))) continue;
            int found = -1;
            for (int i = 0; i < STOCK; i++) {
                ItemStack have = m.slots[i];
                if (ordinary(have) && (GTUtility.areStacksEqual(required, have)
                    || GTUtility.areUnificationsEqual(required, have))) { found = i; break; }
            }
            if (found < 0) return null;
            for (ItemStack other : r.mInputs) if (other != null && other.stackSize > 0
                && GTUtility.areUnificationsEqual(other, m.slots[found])) return null;
            p.retain(m, found);
        }
        if (r.mFluidInputs != null)
            for (FluidStack f : r.mFluidInputs) if (f != null && f.amount > 0) paidInput = true;
        return paidInput ? p : null;
    }

    static TileRecipeMachine.Job start(TileGrandMachine m) {
        m.why = TileRecipeMachine.IDLE;
        if (m.getWorldObj() == null || m.getWorldObj().isRemote || m.getWorldObj().provider == null
            || m.job != null || m.holding || !MachineProfile.canRun(m) || !m.allowed() || m.isInvalid()
            || m.unloaded || m.circuit < 0 || m.circuit > 24) return null;
        Rating g = rating(m);
        if (g == null) {
            m.why = m.tier() < 4 ? TileSoloMachine.BETTER_CORE : TileSoloMachine.LACKS;
            return null;
        }
        RecipeMap<?> map = GrandRecipes.map(m.kind(), m.kind().stock58(m.mode));
        if (map == null || map.getAmperage() != 1) return null;
        List<ItemStack> inputs = new ArrayList<>(STOCK + 1);
        for (int i = 0; i < STOCK; i++) if (m.slots[i] != null) {
            if (!ordinary(m.slots[i])) return null;
            inputs.add(m.slots[i]);
        }
        FluidStack[] fluids = SteamRecipes.fluids(m);
        if (inputs.isEmpty() && fluids.length == 0) return null;
        if (m.circuit > 0) inputs.add(SteamRecipes.circuit(m.circuit));
        ItemStack[] items = inputs.toArray(new ItemStack[0]);
        GTRecipe r = SteamRecipes.find(map, items, fluids, g.volts, null);
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mSpecialItems != null || r.mEUt < 1
            || r.mEUt > g.volts || r.mDuration < 1 || r.mInputs == null) return null;
        if (r.mSpecialValue != 0 && r.mSpecialValue != -100 && r.mSpecialValue != -200 && r.mSpecialValue != -300)
            return null;
        if ((m.why = SoloRecipes.refuses(m, r)) != 0) return null;
        Proof p = ticket(m, r, g);
        if (p == null) { m.why = TileSoloMachine.LACKS; return null; }
        // Feed ONLY ordinary stock to GT. The host owns fit, parallel, chance, batching and consumption.
        TileRecipeMachine.Job j = SteamRecipes.run(m, r, 1, items, fluids, g);
        if (j != null) {
            j.extra = p.receipt;
            p.bind(m);
            m.live = p;
            m.last = null;
        }
        return j;
    }

    static boolean ready(TileGrandMachine m) {
        m.why = TileSoloMachine.LACKS;
        NBTTagCompound n = m.job.extra;
        boolean beam = m.kind() == GrandKind.ENGRAVER;
        if (m.getWorldObj() == null || m.getWorldObj().isRemote || m.getWorldObj().provider == null
            || m.length != 4 || m.checkIn != 0 || !m.kind().focus58(m.mode)
            || n == null || n.getInteger("World") != m.getWorldObj().provider.dimensionId || n.getInteger(PROOF) != (beam ? 3004 : 358)
            || n.getInteger("Mode") != m.mode || n.getInteger("Circuit") != m.circuit
            || m.tier() < n.getInteger("Core") || m.amps() != n.getInteger("Amps")
            || m.unloaded || m.isInvalid() || !MachineProfile.canRun(m)) return false;
        Proof p = m.live instanceof Proof ? (Proof) m.live : null;
        if (p == null || p.receipt != n) m.live = p = new Proof(n);
        if (!p.matches(m)) return false;
        if (p.machine == null) {
            Rating g = rating(m);
            if (g == null || g.lanes != n.getInteger("Lanes") || m.job.eut > g.volts) return false;
            p.bind(m);
        }
        if (unit(m.slots[DONOR]) != p.machine || (beam && unit(m.slots[DRIVER]) != p.source)) return false;
        int special = n.getInteger("Special");
        if ((special == -200 || special == -300)
            && SoloRecipes.cleanness(m.cleanroom) < Math.max(1, n.getInteger("Clean"))) {
            m.why = TileSoloMachine.NO_CLEANROOM;
            return false;
        }
        m.why = 0;
        return true;
    }
}

