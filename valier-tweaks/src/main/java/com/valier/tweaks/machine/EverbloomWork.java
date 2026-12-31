package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.IGrowthRequirement;
import com.gtnewhorizon.cropsnh.api.IMachineGrowthRequirement;
import com.gtnewhorizon.cropsnh.api.ISeedData;
import com.gtnewhorizon.cropsnh.blocks.BlockSeedBed;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.gtnewhorizon.cropsnh.farming.requirements.growth.MigratedCropGrowthRequirement;
import com.gtnewhorizon.cropsnh.tileentity.TileEntityCropSticks;
import com.gtnewhorizon.cropsnh.utility.CropsNHUtils;

/**
 * 2.27.0, the Everbloom Conservatory: instead of CropsNH's Industrial Farm with its best units fitted. Six beds; a stack of
 * seeds plants its share of them, so one strain fills the hall and six share it. Every bed has the climate its strain likes
 * best. What a bed grows is worked out from CropsNH's own numbers, once for each job: nothing stands in the world.
 */
final class EverbloomWork extends DrawerWork {

    static final int MIN_TIER = 2, BEDS = 6, FULL = 64, CYCLE = 100, CYCLES = 2;
    /** Above a bare Industrial Farm, for each core above LV: twice what its best units make of it. And the EU of an item. */
    static final double MORE = 4.4, EACH = .43;
    static final String HAUL = "Haul", GROWN = "Grown", LAST = "Last";

    /** One strain planted. */
    static final class Strain {

        ISeedData seed;
        ICropCard crop;
        int seeds, slot;
        double beds;
        String lacks;
    }

    static boolean available() {
        return MachineProfile.gregTech() && FarmWork.available() && donor() != null;
    }

    static ItemStack donor() {
        return CropsNHItemList.IndustrialFarmController.hasBeenSet() ? CropsNHItemList.IndustrialFarmController.get(1L) : null;
    }

    private static ISeedData seed(ItemStack s) {
        return s == null || s.stackSize <= 0 ? null : CropsNHUtils.getSeedData(s.copy(), false, true);
    }

    static double more(int tier) {
        return MORE * (tier - 1);
    }

    /** What grows in it, and how many beds each strain has. */
    static List<Strain> strains(TileSoloMachine m) {
        List<Strain> l = new ArrayList<>();
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ISeedData d = seed(m.slots[i]);
            if (d == null || d.getCrop() == null || d.getStats() == null) continue;
            Strain s = null;
            for (int k = 0; k < i && s == null; k++) if (m.slots[k] != null && TileMachine.same(m.slots[k], m.slots[i])) for (Strain q : l) if (q.slot == k) s = q;
            if (s != null) {
                s.seeds = Math.min(FULL, s.seeds + m.slots[i].stackSize);
                continue;
            }
            if (l.size() >= BEDS) continue;
            s = new Strain();
            s.seed = d;
            s.crop = d.getCrop();
            s.seeds = Math.min(FULL, m.slots[i].stackSize);
            s.slot = i;
            l.add(s);
        }
        int grow = 0;
        for (Strain s : l) if ((s.lacks = lacks(m, s)) == null) grow++;
        int n = 0;
        for (Strain s : l) if (s.lacks == null) s.beds = (BEDS / grow + (n++ < BEDS % grow ? 1 : 0)) * s.seeds / (double) FULL;
        return l;
    }

    private static String lacks(TileSoloMachine m, Strain s) {
        ICropCard c = s.crop;
        if (c.getDropTable() == null || c.getDropTable().isEmpty() || c.getGrowthDuration() <= 0) return "has no harvest";
        if (c.getMinSeedBedTier() > m.tier()) return "needs a core of " + ItemVoltageCore.NAME[Math.min(c.getMinSeedBedTier(), ItemVoltageCore.NAME.length - 1)];
        if (c.getGrowthRequirements() == null) return null;
        List<SubSoilRequirement> soil = new ArrayList<>();
        for (IGrowthRequirement q : c.getGrowthRequirements()) {
            if (q instanceof MigratedCropGrowthRequirement) return "is an old seed";
            if (q instanceof SubSoilRequirement) soil.add((SubSoilRequirement) q);
        }
        ItemStack under = null;
        for (int i = 0; i < TileRecipeMachine.IN && under == null && !soil.isEmpty(); i++) {
            ItemStack b = m.slots[i];
            boolean fits = b != null && b.stackSize > 0;
            for (SubSoilRequirement q : soil) fits = fits && q.isValidSubSoil(b);
            if (fits) under = b;
        }
        if (!soil.isEmpty() && under == null) return "needs a block of its soil";
        ItemStack[] with = under == null ? new ItemStack[0] : new ItemStack[] { under.copy() };
        for (IGrowthRequirement q : c.getGrowthRequirements()) if (q instanceof IMachineGrowthRequirement && !CropBed.sky(q) && !(q instanceof SubSoilRequirement)) {
            try {
                if (!((IMachineGrowthRequirement) q).canGrow(s.seed, null, with)) return "can't grow here";
            } catch (RuntimeException asksTheirs) {
                return "can't grow here";
            }
        }
        return null;
    }

    /** What a full bed of it gives in one of CropsNH's cycles, at its best climate. */
    static double harvests(ISeedData d, boolean fed) {
        int rate = TileEntityCropSticks.getGrowthRate(TileEntityCropSticks.getNutrientsPerCycle(2, 1, true, 200, fed ? 200 : 0), d.getCrop().getTier(), d.getStats().getGrowth());
        return rate <= 0 ? 0 : CYCLE / (double) TileEntityCropSticks.TICK_RATE / Math.ceil(d.getCrop().getGrowthDuration() / (double) rate);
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
        return 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && s.getItem() != null && !(Block.getBlockFromItem(s.getItem()) instanceof BlockSeedBed) && (s.getItem() instanceof ItemBlock || seed(s) != null);
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && CropBed.accepts(f);
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) return "MV core or higher";
        List<Strain> l = strains(m);
        if (l.isEmpty()) return "Put in analyzed seeds: 64 of a strain fill its beds";
        for (Strain s : l) if (s.lacks != null) return name(s) + " " + s.lacks;
        if (heaped((TileGrandMachine) m)) return "Its harvest has nowhere to go";
        double beds = 0;
        for (Strain s : l) beds += s.beds;
        return String.format("%s in %.3g of 6 beds, %.0f times a bare farm each", l.size() == 1 ? name(l.get(0)) : l.size() + " strains", beds, more(m.tier()));
    }

    /** Whether two harvests still wait for room: one more is let in, so that a slow way out never holds up a quick one. */
    private static boolean heaped(TileGrandMachine m) {
        if (!m.own.hasKey(HAUL)) return false;
        NBTTagCompound t = m.own.getCompoundTag(HAUL);
        double n = 0;
        for (Object k : t.func_150296_c()) n += t.getInteger((String) k);
        return n > m.own.getDouble(LAST) * 2;
    }

    private static String name(Strain s) {
        return net.minecraft.util.StatCollector.translateToLocal(s.crop.getUnlocalizedName());
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (heaped(m)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        List<Strain> l = strains(m);
        double beds = 0;
        StringBuilder rows = new StringBuilder();
        for (Strain s : l) if (s.lacks == null) {
            beds += s.beds;
            for (int i = 0; i < Math.ceil(s.beds * FULL / s.seeds - 1e-6); i++) rows.append(rows.length() == 0 ? "" : ";").append(s.crop.getId());
        }
        if (beds <= 0) {
            m.why = l.isEmpty() ? 0 : TileSoloMachine.LACKS;
            return null;
        }
        int tier = Math.min(m.tier(), BlockSeedBed.MAX_TIER), water = (int) Math.ceil(CYCLES * beds * BlockSeedBed.getWaterConsumption(tier));
        int[] spend = new int[m.fluidIn.length];
        if (!CropBed.supply(m.fluidIn, spend, water, false)) {
            m.why = TileSoloMachine.NO_WATER;
            return null;
        }
        int[] feed = spend.clone();
        boolean fed = CropBed.supply(m.fluidIn, feed, water, true);
        if (fed) spend = feed;
        NBTTagCompound grown = new NBTTagCompound();
        List<ItemStack> odd = new ArrayList<>();
        for (Strain s : l) {
            if (s.lacks != null) continue;
            int gain = s.seed.getStats().getGain();
            double rounds = CYCLES * s.beds * BlockSeedBed.getCapacity(tier) * more(tier) * (1 + BlockSeedBed.getHarvestRoundBonus(tier)) * harvests(s.seed, fed) * TileEntityCropSticks.getAvgDropRounds(s.crop, gain);
            double extra = TileEntityCropSticks.getAvgDropCountIncrease(gain);
            for (Map.Entry<ItemStack, Integer> d : s.crop.getDropTable().entrySet()) {
                ItemStack q = d.getKey();
                if (q == null || q.getItem() == null || d.getValue() == null) continue;
                double n = (q.stackSize + extra) * rounds * Math.min(10_000, d.getValue()) / 10_000;
                if (!(n > 0) || Double.isInfinite(n)) continue;
                if (!q.hasTagCompound()) grown.setDouble(name(q), grown.getDouble(name(q)) + n);
                else { // it says more than a name can: by the slots, a stack at a time
                    ItemStack one = q.copy();
                    one.stackSize = (int) Math.min(64, n + m.getWorldObj().rand.nextDouble());
                    if (one.stackSize > 0) odd.add(one);
                }
            }
        }
        if (grown.hasNoTags() && odd.isEmpty()) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        ItemStack[] out = odd.toArray(new ItemStack[0]);
        if (out.length > 0 && !m.fits(out, null, 1)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        for (int i = 0; i < spend.length; i++) if (spend[i] > 0 && (m.fluidIn[i].amount -= spend[i]) <= 0) m.fluidIn[i] = null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = out;
        j.chance = sure(out.length);
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = 1;
        j.made = (int) Math.max(1, Math.ceil(beds));
        j.total = CYCLES * CYCLE * m.time();
        j.eut = (int) Math.min(Integer.MAX_VALUE, BlockSeedBed.getBaseEUt(tier));
        j.power = BlockSeedBed.getBaseEUt(tier) * beds * more(tier) * EACH * m.power();
        j.extra = new NBTTagCompound();
        j.extra.setTag(GROWN, grown);
        double all = 0;
        for (Object k : grown.func_150296_c()) all += grown.getDouble((String) k);
        m.own.setDouble(LAST, all);
        m.last = null;
        m.why = 0;
        m.changed = true;
        if (!rows.toString().equals(m.rows)) {
            m.rows = rows.toString();
            m.sync();
        }
        return j;
    }

    /** On magic each harvest is larger too: half as much again at x4. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (j.extra == null) return;
        NBTTagCompound g = j.extra.getCompoundTag(GROWN);
        double more = j.done <= 0 ? 1 : 1 + Math.max(0, j.bonus / j.done - 1) / 4;
        for (Object k : g.func_150296_c()) {
            double n = Math.min(1 << 30, g.getDouble((String) k) * more);
            int whole = (int) n;
            if (m.getWorldObj().rand.nextDouble() < n - whole) whole++;
            add(m, HAUL, (String) k, whole);
        }
        swept(m);
    }

    @Override
    void swept(TileGrandMachine m) {
        if (m.own.hasKey(HAUL)) for (Object k : m.own.getCompoundTag(HAUL).func_150296_c().toArray()) back(m, HAUL, (String) k);
    }
}
