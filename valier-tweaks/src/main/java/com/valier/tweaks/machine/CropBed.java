package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.IGrowthRequirement;
import com.gtnewhorizon.cropsnh.api.IMachineGrowthRequirement;
import com.gtnewhorizon.cropsnh.api.IPotencyData;
import com.gtnewhorizon.cropsnh.api.ISeedData;
import com.gtnewhorizon.cropsnh.blocks.BlockSeedBed;
import com.gtnewhorizon.cropsnh.farming.registries.FertilizerRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.HydrationRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.gtnewhorizon.cropsnh.farming.requirements.growth.MigratedCropGrowthRequirement;
import com.gtnewhorizon.cropsnh.tileentity.TileEntityCropSticks;
import com.gtnewhorizon.cropsnh.utility.CropsNHUtils;
import com.gtnewhorizon.cropsnh.utility.IFDropTable;

/** One native seed bed. The installed seed and sub-soil are working stock, never duplicated as output. */
final class CropBed {
    private static final String FRACTIONS = "FarmFractions";
    private static final int TICKS = 100, MOST = TileRecipeMachine.OUT + TileRecipeMachine.HOLD - 1;
    private static final String SKY = "com.valier.magic.confluence.alchemy.crops.EmbersCropCards$OpenSky";

    private CropBed() {}

    static ItemStack donor(int slot) {
        if (slot == 2) {
            kubatech.api.enums.ItemList k = kubatech.api.enums.ItemList.ExtremeIndustrialGreenhouse;
            return k.hasBeenSet() ? k.get(1L) : null;
        }
        CropsNHItemList k = slot == 0 ? CropsNHItemList.CropManager_LV : CropsNHItemList.IndustrialFarmController;
        return k.hasBeenSet() ? k.get(1L) : null;
    }

    static boolean accepts(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() instanceof ItemBlock
            || CropsNHUtils.getSeedData(s.copy(), false, true) != null);
    }

    static boolean accepts(Fluid f) {
        return HydrationRegistry.instance.getPotency(f) != null || FertilizerRegistry.instance.getPotency(f) != null
            || com.gtnewhorizon.cropsnh.farming.registries.WeedEXRegistry.instance.getPotency(f) != null;
    }

    /** How many plants a seed stands for, and a support block with it: a stack fills more of the bed than 64 plants. */
    static final int PLANTS = 4;

    /** Uses up its water and fertilizer and leaves seed, bed and support where they are. What isn't a whole item yet is kept for the next. */
    static TileRecipeMachine.Job start(TileGrandMachine m) {
        ItemStack seed = null, bed = null;
        ISeedData data = null;
        int tier = -1, seeds = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null || s.stackSize <= 0) continue;
            Block b = Block.getBlockFromItem(s.getItem());
            if (b instanceof BlockSeedBed) {
                if (bed != null) return lacks(m);
                Integer value = ((BlockSeedBed) b).getTier(s.getItemDamage());
                if (value == null || value < BlockSeedBed.MIN_TIER || value > BlockSeedBed.MAX_TIER) return lacks(m);
                tier = value;
                bed = s;
            } else if (seed != null && TileMachine.same(seed, s)) seeds += s.stackSize;
            else {
                ISeedData found = CropsNHUtils.getSeedData(s.copy(), false, true);
                if (found == null) continue;
                if (seed != null) return lacks(m); // one kind at a time
                seed = s;
                data = found;
                seeds = s.stackSize;
            }
        }
        if (seed == null && bed == null) return null;
        if (seed == null || bed == null || data.getStats() == null) return lacks(m);
        ICropCard card = data.getCrop();
        if (card == null || card.getDropTable() == null || card.getDropTable().isEmpty() || card.getGrowthDuration() <= 0) return lacks(m);
        if (tier > m.tier() || tier < card.getMinSeedBedTier()) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        List<SubSoilRequirement> soil = new ArrayList<>();
        if (card.getGrowthRequirements() != null) for (IGrowthRequirement req : card.getGrowthRequirements()) {
            if (req instanceof MigratedCropGrowthRequirement) return lacks(m);
            if (req instanceof SubSoilRequirement) soil.add((SubSoilRequirement) req);
            // only these two don't ask about GregTech's own machine
            else if (req instanceof IMachineGrowthRequirement && !SKY.equals(req.getClass().getName())) return lacks(m);
        }
        int planted = (int) Math.min((long) seeds * PLANTS, BlockSeedBed.getCapacity(tier));
        ItemStack support = null;
        if (!soil.isEmpty()) {
            int have = 0;
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (s == null || s == bed || TileMachine.same(seed, s) || !fitsSupport(soil, s)) continue;
                if (support == null) support = s;
                if (TileMachine.same(support, s)) have += s.stackSize;
            }
            if (support == null) return lacks(m);
            planted = Math.min(planted, have * PLANTS);
        }
        ItemStack[] catalysts = support == null ? new ItemStack[0] : new ItemStack[] { support.copy() };
        if (card.getGrowthRequirements() != null) for (IGrowthRequirement req : card.getGrowthRequirements())
            if (req instanceof IMachineGrowthRequirement && !((IMachineGrowthRequirement) req).canGrow(data, null, catalysts)) return lacks(m);

        TileRecipeMachine.Job job = SoloWork.job(m, Collections.<ItemStack>emptyList(), 1, (int) Math.min(Integer.MAX_VALUE, BlockSeedBed.getBaseEUt(tier)), TICKS);
        int cycles = 1;
        if (job.total < TileSoloMachine.BATCH) { // short ones go together
            cycles = (int) Math.ceil(TileSoloMachine.BATCH / job.total);
            job.total *= cycles;
        }
        int[] spend = new int[m.fluidIn.length];
        while (cycles > 0 && !supply(m.fluidIn, spend, cycles * BlockSeedBed.getWaterConsumption(tier), false)) {
            java.util.Arrays.fill(spend, 0);
            job.total = job.total / cycles * --cycles;
        }
        if (cycles == 0) {
            m.why = TileSoloMachine.NO_WATER;
            return null;
        }
        int[] feed = spend.clone();
        boolean fed = supply(m.fluidIn, feed, cycles * BlockSeedBed.getFertilizerConsumption(tier), true);
        if (fed) spend = feed;
        BiomeGenBase biome = m.getWorldObj().getBiomeGenForCoords(m.xCoord, m.zCoord);
        int liked = 0;
        for (BiomeDictionary.Type type : BiomeDictionary.getTypesForBiome(biome)) if (card.getLikedBiomeTags().contains(type)) liked++;
        int rate = TileEntityCropSticks.getGrowthRate(
            TileEntityCropSticks.getNutrientsPerCycle(liked, biome.rainfall, true, 200, fed ? 200 : 0), card.getTier(), data.getStats().getGrowth());
        if (rate <= 0) return lacks(m);
        int gain = data.getStats().getGain();
        double harvests = cycles * TICKS / (double) TileEntityCropSticks.TICK_RATE * planted / Math.ceil(card.getGrowthDuration() / (double) rate);
        double rounds = TileEntityCropSticks.getAvgDropRounds(card, gain) * (1 + BlockSeedBed.getHarvestRoundBonus(tier));
        double extra = TileEntityCropSticks.getAvgDropCountIncrease(gain);
        IFDropTable kept = new IFDropTable(m.own, FRACTIONS);
        for (Map.Entry<ItemStack, Integer> drop : card.getDropTable().entrySet()) {
            ItemStack s = drop.getKey();
            if (s == null || s.stackSize < 1 || drop.getValue() == null) continue;
            double add = (s.stackSize + extra) * rounds * harvests * Math.min(10_000, drop.getValue()) / 10_000;
            if (add > 0 && !Double.isInfinite(add)) kept.addDrop(s.copy(), add);
        }
        List<ItemStack> out = new ArrayList<>(), gone = new ArrayList<>();
        int stacks = 0;
        for (Map.Entry<ItemStack, Double> drop : kept.entrySet()) {
            int max = Math.min(64, Math.max(1, drop.getKey().getMaxStackSize())), n = (int) Math.min(drop.getValue(), (long) max * (MOST - stacks));
            if (drop.getValue() - n > 8192) return full(m); // more than it can give out: it waits
            if (n <= 0) continue;
            stacks += (n + max - 1) / max;
            for (int left = n; left > 0; left -= max) {
                ItemStack s = drop.getKey().copy();
                s.stackSize = Math.min(left, max);
                out.add(s);
            }
            drop.setValue(drop.getValue() - n);
            if (drop.getValue() <= 0) gone.add(drop.getKey());
        }
        if (!m.fits(out.toArray(new ItemStack[0]), null, 1)) return full(m);
        for (ItemStack s : gone) kept.removeItem(s);
        m.own.setTag(FRACTIONS, kept.save());
        for (int i = 0; i < spend.length; i++) if (spend[i] > 0 && (m.fluidIn[i].amount -= spend[i]) <= 0) m.fluidIn[i] = null;
        job.out = out.toArray(new ItemStack[0]);
        job.chance = GrandWork.sure(job.out.length);
        job.extra = new NBTTagCompound();
        job.extra.setInteger("BedTier", tier);
        m.saveSoon();
        return job;
    }

    /** Valier Magic's own that only asks for the sky. */
    static boolean sky(IGrowthRequirement q) {
        return SKY.equals(q.getClass().getName());
    }

    private static TileRecipeMachine.Job lacks(TileSoloMachine m) {
        m.why = TileSoloMachine.LACKS;
        return null;
    }

    private static TileRecipeMachine.Job full(TileSoloMachine m) {
        m.why = TileRecipeMachine.FULL;
        return null;
    }

    static boolean supply(FluidStack[] inputs, int[] spend, int needed, boolean fertilizer) {
        if (needed <= 0) return false;
        for (int i = 0; i < inputs.length; i++) {
            FluidStack tank = inputs[i];
            if (tank == null || tank.tag != null || tank.amount <= spend[i]) continue;
            IPotencyData data = fertilizer ? FertilizerRegistry.instance.getPotency(tank.getFluid())
                : HydrationRegistry.instance.getPotency(tank.getFluid());
            if (data == null) continue;
            int units = data.getUnitsConsumedPerApplication(), potency = data.getPotency();
            if (units <= 0 || potency <= 0) continue;
            long doses = Math.min((tank.amount - spend[i]) / units, (needed + (long) potency - 1) / potency);
            spend[i] += (int) (doses * units);
            if (doses * potency >= needed) return true;
            needed -= (int) (doses * potency);
        }
        return false;
    }

    private static boolean fitsSupport(List<SubSoilRequirement> checks, ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        for (SubSoilRequirement req : checks) if (!req.isValidSubSoil(s)) return false;
        return true;
    }
}
