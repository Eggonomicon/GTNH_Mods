package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.IBreedingRequirement;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.ICropMutation;
import com.gtnewhorizon.cropsnh.api.IMachineBreedingRequirement;
import com.gtnewhorizon.cropsnh.api.ISeedData;
import com.gtnewhorizon.cropsnh.api.ISeedStats;
import com.gtnewhorizon.cropsnh.farming.SeedStats;
import com.gtnewhorizon.cropsnh.farming.mutation.CropMutation;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.MutationRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.gtnewhorizon.cropsnh.farming.requirements.breeding.MachineBreedingCatalystRequirement;
import com.gtnewhorizon.cropsnh.init.CropsNHFluids;
import com.gtnewhorizon.cropsnh.items.ItemGenericSeed;
import com.gtnewhorizon.cropsnh.recipes.CropsNHGTRecipeMaps;
import com.gtnewhorizon.cropsnh.reference.Constants;
import com.gtnewhorizon.cropsnh.reference.Names;
import com.gtnewhorizon.cropsnh.tileentity.singleblock.MTECropBreeder;
import com.gtnewhorizon.cropsnh.tileentity.singleblock.MTECropGeneExtractor;
import com.gtnewhorizon.cropsnh.tileentity.singleblock.MTECropSynthesizer;
import com.gtnewhorizon.cropsnh.tileentity.singleblock.MTESeedGenerator;
import com.gtnewhorizon.cropsnh.utility.CropsNHUtils;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTUtility;
import gregtech.common.items.behaviors.BehaviourDataOrb;

/** Optional CropsNH adapter. Fake NEI maps are display-only. Quotes use the live registry and machine predicates. */
final class GeneticsWork extends SoloWork {
    private static final int IN = TileRecipeMachine.IN;
    private static final String TIER = "GenTier", HOLD = "GenHold", CUT = "GenKind";
    private final SoloKind kind;

    GeneticsWork(SoloKind kind) {
        this.kind = kind;
    }

    static ItemStack donor(SoloKind kind) {
        if (!Loader.isModLoaded("cropsnh")) return null;
        try {
            CropsNHItemList part;
            switch (kind) {
                case SEED_GENERATOR: part = CropsNHItemList.SeedGenerator_LV; break;
                case CROP_BREEDER: part = CropsNHItemList.CropBreeder_LV; break;
                case GENE_EXTRACTOR: part = CropsNHItemList.CropGeneExtractor_EV; break;
                case CROP_SYNTH: part = CropsNHItemList.CropSynthesizer_EV; break;
                default: return null;
            }
            ItemStack s = part.hasBeenSet() ? part.get(1L) : null;
            return good(s) ? s : null;
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    @Override
    String[] pages() {
        switch (kind) {
            case SEED_GENERATOR: return new String[] { CropsNHGTRecipeMaps.fakeSeedGeneratorRecipes.unlocalizedName };
            case CROP_BREEDER: return new String[] { CropsNHGTRecipeMaps.fakeCropBreederRecipeMap.unlocalizedName };
            case GENE_EXTRACTOR: return new String[] { CropsNHGTRecipeMaps.fakeCropGeneExtractorRecipeMap.unlocalizedName };
            case CROP_SYNTH: return new String[] { CropsNHGTRecipeMaps.fakeCropSynthesizerRecipeMap.unlocalizedName };
            default: return new String[0];
        }
    }

    @Override
    String note(TileSoloMachine m) {
        switch (kind) {
            case SEED_GENERATOR: return "Analyzed seed + listed catalyst";
            case CROP_BREEDER: return "Exact parents | " + chance(m.tier()) / 100 + "% success";
            case GENE_EXTRACTOR: return "1 specimen, 2 growth, 3 gain, 4 resistance";
            case CROP_SYNTH: return "Four scans + UU-Matter | 3 A";
            default: return null;
        }
    }

    private static final java.util.Map<Class<?>, java.util.Map<?, ?>> FERTILIZER = new java.util.HashMap<>();

    /** What CropsNH multiplies its fluid amounts by; below 0 when the machine doesn't take it. Its map's class isn't there to compile against. */
    private static float fertilizer(Class<?> machine, Fluid f) {
        java.util.Map<?, ?> all = FERTILIZER.get(machine);
        if (all == null) try {
            FERTILIZER.put(machine, all = (java.util.Map<?, ?>) machine.getField("ALLOWED_LIQUID_FERTILIZER").get(null));
        } catch (ReflectiveOperationException | ClassCastException e) {
            FERTILIZER.put(machine, all = Collections.emptyMap());
        }
        Object n = all.get(f);
        return n instanceof Number ? ((Number) n).floatValue() : -1;
    }

    private static boolean good(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0;
    }

    private static boolean stat(int n) {
        return n >= Constants.MIN_SEED_STAT && n <= Constants.MAX_SEED_STAT;
    }

    private static ISeedData seed(ItemStack s) {
        if (!good(s) || !(s.getItem() instanceof ItemGenericSeed)) return null;
        ISeedData data = CropsNHUtils.getSeedData(s.copy(), false, true);
        if (data == null || data.getCrop() == null || data.getStats() == null) return null;
        ISeedStats t = data.getStats();
        return t.isAnalyzed() && stat(t.getGrowth()) && stat(t.getGain()) && stat(t.getResistance()) ? data : null;
    }

    // 0 is an empty data orb. Only genuine registry identities and non-clamped 1..31 stats are accepted.
    private static int orb(ItemStack s) {
        if (!good(s) || !ItemList.Tool_DataOrb.isStackEqual(s, false, true)) return -1;
        String title = BehaviourDataOrb.getDataTitle(s);
        String value = BehaviourDataOrb.getDataName(s);
        if (title == null || value == null) return -1;
        if (title.isEmpty() && value.isEmpty()) return 0;
        if (Names.DataOrb.specimen.equals(title)) {
            ICropCard card = CropRegistry.instance.get(value);
            return card != null && value.equals(card.getId()) ? 1 : -1;
        }
        Byte n = MTECropSynthesizer.getOrbStat(s);
        if (n == null || !stat(n) || !Byte.toString(n).equals(value)) return -1;
        if (Names.DataOrb.growth.equals(title)) return 2;
        if (Names.DataOrb.gain.equals(title)) return 3;
        return Names.DataOrb.resistance.equals(title) ? 4 : -1;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        if (kind == SoloKind.CROP_SYNTH) return f == Materials.UUMatter.mFluid;
        if (f != CropsNHFluids.enrichedFertilizer) return false;
        if (kind == SoloKind.SEED_GENERATOR) return fertilizer(MTESeedGenerator.class, f) >= 0;
        return kind == SoloKind.CROP_BREEDER && fertilizer(MTECropBreeder.class, f) >= 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (!good(s)) return false;
        if (kind == SoloKind.CROP_SYNTH) return orb(s) > 0;
        if (kind == SoloKind.GENE_EXTRACTOR) return orb(s) == 0 || seed(s) != null;
        if (!(s.getItem() instanceof ItemGenericSeed)) return true; // slot() checks a live catalyst
        ISeedData data = seed(s);
        return data != null && (kind != SoloKind.SEED_GENERATOR || data.getCrop().getCrossingThreshold() >= 0);
    }

    private static int slots(SoloKind k, int tier) {
        if (k == SoloKind.CROP_BREEDER) return tier < 3 ? 3 : 6;
        return k == SoloKind.CROP_SYNTH ? 4 : 2;
    }

    /** Normal inventory, pipe and tag entry points use the same order-independent roles. */
    static boolean slot(TileSoloMachine m, int slot, ItemStack s) {
        if (slot < 0 || slot >= IN || !good(s) || !(m.kind() instanceof SoloKind)) return false;
        SoloKind k = (SoloKind) m.kind();
        if (m.slots[slot] != null && !TileMachine.same(m.slots[slot], s)) return false;
        int count = 0, role = -1;
        boolean scans = k == SoloKind.CROP_SYNTH, extractor = k == SoloKind.GENE_EXTRACTOR;
        if (scans || extractor) {
            role = orb(s);
            if (scans && role <= 0 || extractor && role != 0 && seed(s) == null) return false;
        } else if (k != SoloKind.CROP_BREEDER && k != SoloKind.SEED_GENERATOR) return false;
        ISeedData here = scans || extractor ? null : seed(s);
        if (!scans && !extractor && here == null && s.getItem() instanceof ItemGenericSeed) return false;
        ArrayList<ICropCard> parents = new ArrayList<>(4);
        for (int i = 0; i < IN; i++) if (i != slot && m.slots[i] != null) {
            if (++count >= slots(k, m.tier())) return false;
            if (scans || extractor) {
                if (orb(m.slots[i]) == role) return false;
            } else {
                ISeedData other = seed(m.slots[i]);
                if (other != null) {
                    if (here != null && other.getCrop() == here.getCrop()) return false;
                    parents.add(other.getCrop());
                }
            }
        }
        if (scans || extractor) return true;
        if (here != null) return k == SoloKind.SEED_GENERATOR
            ? parents.isEmpty() && here.getCrop().getCrossingThreshold() >= 0 : parents.size() < 4;
        if (k == SoloKind.SEED_GENERATOR) {
            if (parents.size() == 1) for (ItemStack q : parents.get(0).getDuplicationCatalysts())
                if (GTUtility.areStacksEqual(q, s)) return true;
            return false;
        }
        List<ICropMutation> choices = MutationRegistry.instance.getPossibleDeterministicMutations(parents);
        if (choices != null) for (ICropMutation mutation : choices) {
            if (!supported(mutation) || mutation.getParentCount() != parents.size()) continue;
            for (List<ItemStack> group : mutation.getBreedingMachineCatalystsForNEI(true))
                for (ItemStack q : group) if (GTUtility.areStacksEqual(q, s)) return true;
        }
        return false;
    }

    static int wants(TileSoloMachine m, ItemStack s) {
        if (!good(s)) return 0;
        int free = -1;
        for (int i = 0; i < IN; i++) {
            if (m.slots[i] == null) {
                if (free == -1) free = i;
            } else if (TileMachine.same(m.slots[i], s))
                return m.slots[i].stackSize < s.getMaxStackSize() && slot(m, i, s) ? 1 << i : 0;
        }
        return free >= 0 && slot(m, free, s) ? 1 << free : 0;
    }

    private static final class Stock {
        final TileRecipeMachine.Job job;
        final ItemStack[] retained = new ItemStack[4];

        Stock(TileRecipeMachine.Job job) {
            this.job = job;
            TileMachine.stacks(job.extra.getTagList(HOLD, 10), retained);
        }
    }

    /** Recheck installed templates after sorting, loss of power, a core swap or NBT reload. */
    static boolean ready(TileSoloMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        if (j.extra == null || !(m.kind() instanceof SoloKind)
            || !((SoloKind) m.kind()).name().equals(j.extra.getString(CUT))) {
            m.why = TileSoloMachine.LACKS;
            return false;
        }
        int tier = j.extra.getInteger(TIER), expected = j.extra.getInteger("GenHolds");
        int minimum = m.kind() == SoloKind.CROP_SYNTH || m.kind() == SoloKind.GENE_EXTRACTOR ? 4 : 1;
        if (tier < minimum || tier > ItemVoltageCore.MAX || expected > 0 && expected != j.extra.getTagList(HOLD, 10).tagCount()
            || (m.kind() == SoloKind.CROP_SYNTH ? expected != 4
                : m.kind() == SoloKind.SEED_GENERATOR ? expected != 1 && expected != 2 : expected != 0)) {
            m.why = TileSoloMachine.LACKS;
            return false;
        }
        if (tier > m.tier()) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        if (expected > 0) {
            Stock stock = m.last instanceof Stock && ((Stock) m.last).job == j ? (Stock) m.last : new Stock(j);
            m.last = stock;
            for (int i = 0; i < expected; i++) {
                boolean found = false;
                if (good(stock.retained[i])) for (int p = 0; p < IN; p++) {
                    if (good(m.slots[p]) && TileMachine.same(stock.retained[i], m.slots[p])) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    m.why = TileSoloMachine.LACKS;
                    return false;
                }
            }
        }
        m.why = 0;
        return true;
    }

    private static final class Quote {
        final int[] pay = new int[IN];
        final ItemStack[] stock = new ItemStack[4];
        ItemStack output;
        int eut, ticks, fluid, chance = 10_000;
    }

    private static ItemStack one(ItemStack s) {
        ItemStack copy = s.copy();
        copy.stackSize = 1;
        return copy;
    }

    private static int chance(int tier) {
        return 100 * Math.min(100, 40 + 10 * (tier - 1));
    }

    private static TileRecipeMachine.Job fail(TileSoloMachine m, int reason) {
        m.why = reason;
        return null;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.kind() != kind || !Loader.isModLoaded("cropsnh")) return null;
        int tier = m.tier(), occupied = 0;
        if (tier < (kind == SoloKind.GENE_EXTRACTOR || kind == SoloKind.CROP_SYNTH ? 4 : 1) || tier > ItemVoltageCore.MAX)
            return fail(m, TileSoloMachine.BETTER_CORE);
        for (int i = 0; i < IN; i++) if (m.slots[i] != null) {
            ItemStack s = m.slots[i];
            if (!good(s) || s.stackSize > Math.min(64, s.getMaxStackSize()) || ++occupied > slots(kind, tier))
                return fail(m, TileSoloMachine.LACKS);
        }
        if (occupied == 0) return fail(m, 0);
        Quote q = new Quote();
        int why;
        switch (kind) {
            case SEED_GENERATOR: why = duplicate(m, q); break;
            case CROP_BREEDER: why = breed(m, q); break;
            case GENE_EXTRACTOR: why = extract(m, q); break;
            case CROP_SYNTH: why = synth(m, q); break;
            default: return null;
        }
        if (why != 0) return fail(m, why);
        if (!good(q.output) || q.ticks < 1 || q.eut < 1 || q.fluid < 0)
            return fail(m, TileSoloMachine.LACKS);
        if (q.eut > m.volts() * (kind == SoloKind.CROP_SYNTH ? 3L : 1L))
            return fail(m, TileSoloMachine.BETTER_CORE);
        if (kind != SoloKind.GENE_EXTRACTOR && q.fluid == 0) return fail(m, TileSoloMachine.DRY);
        return reserve(m, q);
    }

    private static int duplicate(TileSoloMachine m, Quote q) {
        ISeedData source = null;
        int other = -1;
        for (int i = 0; i < IN; i++) if (m.slots[i] != null) {
            ISeedData seed = seed(m.slots[i]);
            if (seed == null) other = i;
            else if (source == null) {
                source = seed;
                q.stock[0] = one(m.slots[i]);
            } else return TileSoloMachine.LACKS;
        }
        if (source == null || !(source.getCrop().getCrossingThreshold() >= 0)) return TileSoloMachine.LACKS;
        if (!source.getCrop().getDuplicationCatalysts().isEmpty()) {
            if (other < 0) return TileSoloMachine.LACKS;
            int pay = -1;
            for (ItemStack c : source.getCrop().getDuplicationCatalysts()) {
                if (c != null && c.stackSize >= 0 && GTUtility.areStacksEqual(c, m.slots[other])
                    && m.slots[other].stackSize >= c.stackSize) {
                    pay = c.stackSize;
                    break;
                }
            }
            if (pay < 0) return TileSoloMachine.LACKS;
            q.pay[other] = pay;
            if (pay == 0) q.stock[1] = one(m.slots[other]);
        } else if (other >= 0) return TileSoloMachine.LACKS;
        ISeedStats stats = source.getStats();
        float mult = fertilizer(MTESeedGenerator.class, CropsNHFluids.enrichedFertilizer);
        if (!(mult >= 0) || !Float.isFinite(mult)) return TileSoloMachine.DRY;
        q.fluid = MTESeedGenerator.getFluidAmount(stats.getGrowth(), stats.getGain(), stats.getResistance(), mult);
        if (q.fluid > MTESeedGenerator.getCustomFluidCapacity(m.tier())) return TileSoloMachine.BETTER_CORE;
        q.eut = MTESeedGenerator.BASE_RECIPE_EUT;
        q.ticks = MTESeedGenerator.BASE_RECIPE_DURATION;
        q.output = one(q.stock[0]);
        return 0;
    }

    // This machine is not a GT tile. Admit only the registry's own mutation and its inspected
    // tile-independent predicates. Unknown machine requirements, including a world-only lock, fail closed.
    private static boolean supported(ICropMutation mutation) {
        if (mutation == null || mutation.getClass() != CropMutation.class || mutation.getOutput() == null) return false;
        for (IBreedingRequirement req : mutation.getRequirements()) {
            if (req == null || req instanceof IMachineBreedingRequirement
                && req.getClass() != SubSoilRequirement.class && req.getClass() != MachineBreedingCatalystRequirement.class)
                return false;
        }
        return true;
    }

    private static int breed(TileSoloMachine m, Quote q) {
        ArrayList<ICropCard> parents = new ArrayList<>(4);
        ItemStack[] catalysts = new ItemStack[IN];
        int growth = 0, gain = 0, resistance = 0;
        for (int i = 0; i < IN; i++) if (m.slots[i] != null) {
            ISeedData seed = seed(m.slots[i]);
            if (seed == null) {
                if (m.slots[i].getItem() instanceof ItemGenericSeed) return TileSoloMachine.LACKS;
                catalysts[i] = m.slots[i].copy();
                continue;
            }
            if (parents.contains(seed.getCrop())) return TileSoloMachine.LACKS;
            parents.add(seed.getCrop());
            q.pay[i] = 1;
            growth += seed.getStats().getGrowth();
            gain += seed.getStats().getGain();
            resistance += seed.getStats().getResistance();
        }
        int n = parents.size();
        if (n < 2 || n > 4) return TileSoloMachine.LACKS;
        List<ICropMutation> choices = MutationRegistry.instance.getPossibleDeterministicMutations(parents);
        if (choices == null) return TileSoloMachine.LACKS;
        float mult = fertilizer(MTECropBreeder.class, CropsNHFluids.enrichedFertilizer);
        if (!(mult >= 0) || !Float.isFinite(mult)) return TileSoloMachine.DRY;
        SeedStats stats = new SeedStats((byte) (growth / n), (byte) (gain / n), (byte) (resistance / n), true);
        int why = TileSoloMachine.LACKS;
        for (ICropMutation mutation : choices) {
            if (!supported(mutation) || mutation.getParentCount() != n || !mutation.getParents().containsAll(parents)) continue;
            int eut = mutation.getBreedingMachineRecipeEUt();
            if (eut < 1 || eut > m.volts()) {
                why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            int[] pay = mutation.canBreed(parents, null, catalysts);
            if (pay == null || pay.length != IN) continue;
            boolean match = true;
            for (int i = 0; i < IN; i++) {
                if (pay[i] < 0 || pay[i] > 0 && (catalysts[i] == null || pay[i] > catalysts[i].stackSize)) match = false;
            }
            if (!match) continue;
            ICropCard child = mutation.getOutput();
            int fluid = MTECropBreeder.getFluidAmount(child.getTier(), stats.getGrowth(), stats.getGain(),
                stats.getResistance(), mult);
            if (fluid > MTECropBreeder.getCustomFluidCapacity(m.tier())) {
                why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            if (q.output != null) return TileSoloMachine.PICK; // ambiguous combination, no arbitrary output
            ItemStack out = child.getSeedItem(stats);
            if (!good(out)) return TileSoloMachine.LACKS;
            q.output = one(out);
            q.chance = chance(m.tier());
            q.eut = eut;
            q.ticks = mutation.getBreedingMachineRecipeDuration();
            q.fluid = fluid;
            for (int i = 0; i < IN; i++) q.pay[i] += pay[i];
        }
        return q.output == null ? why : 0;
    }

    private static int extract(TileSoloMachine m, Quote q) {
        int circuit = m.circuit;
        if (circuit < 1 || circuit > 4) return TileSoloMachine.PICK;
        ISeedData data = null;
        int blank = -1;
        for (int i = 0; i < IN; i++) if (m.slots[i] != null) {
            if (orb(m.slots[i]) == 0) blank = i;
            else {
                data = seed(m.slots[i]);
                if (data == null) return TileSoloMachine.LACKS;
            }
            q.pay[i] = 1;
        }
        if (blank < 0 || data == null) return TileSoloMachine.LACKS;
        if (m.tier() < MTECropGeneExtractor.getVoltageTierForCrop(data.getCrop())) return TileSoloMachine.BETTER_CORE;
        String title, name;
        switch (circuit) {
            case 1: title = Names.DataOrb.specimen; name = data.getCrop().getId(); break;
            case 2: title = Names.DataOrb.growth; name = Byte.toString(data.getStats().getGrowth()); break;
            case 3: title = Names.DataOrb.gain; name = Byte.toString(data.getStats().getGain()); break;
            case 4: title = Names.DataOrb.resistance; name = Byte.toString(data.getStats().getResistance()); break;
            default: return TileSoloMachine.PICK;
        }
        q.output = ItemList.Tool_DataOrb.get(1L);
        if (!good(q.output)) return TileSoloMachine.LACKS;
        BehaviourDataOrb.setDataTitle(q.output, title);
        BehaviourDataOrb.setDataName(q.output, name);
        q.ticks = MTECropGeneExtractor.getRecipeDuration(circuit);
        q.eut = MTECropGeneExtractor.getRecipeEUt(data.getCrop());
        return 0;
    }

    private static int synth(TileSoloMachine m, Quote q) {
        for (int i = 0; i < IN; i++) if (m.slots[i] != null) {
            int role = orb(m.slots[i]);
            if (role < 1 || q.stock[role - 1] != null) return TileSoloMachine.LACKS;
            q.stock[role - 1] = one(m.slots[i]);
        }
        for (ItemStack s : q.stock) if (s == null) return TileSoloMachine.LACKS;
        ICropCard crop = CropRegistry.instance.get(BehaviourDataOrb.getDataName(q.stock[0]));
        if (crop == null || crop.getTier() < 1) return TileSoloMachine.LACKS;
        if (m.tier() < MTECropGeneExtractor.getVoltageTierForCrop(crop)) return TileSoloMachine.BETTER_CORE;
        byte gr = MTECropSynthesizer.getOrbStat(q.stock[1]), ga = MTECropSynthesizer.getOrbStat(q.stock[2]),
            re = MTECropSynthesizer.getOrbStat(q.stock[3]);
        q.fluid = MTECropSynthesizer.getFluidAmount(crop, gr, ga, re);
        q.ticks = MTECropSynthesizer.getRecipeDuration(crop);
        q.eut = MTECropSynthesizer.getRecipeEUt(crop);
        ItemStack item = crop.getSeedItem(new SeedStats(gr, ga, re, true));
        if (!good(item)) return TileSoloMachine.LACKS;
        q.output = one(item);
        return 0;
    }

    private TileRecipeMachine.Job reserve(TileSoloMachine m, Quote q) {
        Fluid fluid = kind == SoloKind.CROP_SYNTH ? Materials.UUMatter.mFluid : CropsNHFluids.enrichedFertilizer;
        TileRecipeMachine.Job j = SoloWork.job(m, Collections.<ItemStack>emptyList(), 1, q.eut, q.ticks);
        if (!(j.total > 0) || !Double.isFinite(j.total)) return fail(m, TileSoloMachine.BETTER_CORE);
        int batch = Math.min(32, Math.max(1, (int) Math.ceil(64 / j.total)));
        batch = Math.min(batch, Math.min(64, q.output.getMaxStackSize()));
        if (q.fluid > 0) {
            if (!takes(fluid)) return fail(m, TileSoloMachine.DRY);
            long stock = 0;
            for (FluidStack tank : m.fluidIn)
                if (tank != null && tank.tag == null && tank.getFluid() == fluid && tank.amount > 0) stock += tank.amount;
            batch = (int) Math.min(batch, stock / q.fluid);
            if (batch == 0) return fail(m, TileSoloMachine.DRY);
        }
        for (int i = 0; i < IN; i++) if (q.pay[i] > 0) batch = Math.min(batch, m.slots[i].stackSize / q.pay[i]);
        if (batch == 0) return fail(m, TileSoloMachine.LACKS);
        // Check the maximum result before charging, even for a 40% mutation roll.
        ItemStack[] out = { q.output };
        while (batch > 0) {
            q.output.stackSize = batch;
            if (m.fits(out, null, 1)) break;
            batch /= 2;
        }
        if (batch == 0) return fail(m, TileRecipeMachine.FULL);
        double ticks = Math.max(64, Math.ceil(j.total * batch));
        double budget = Math.ceil(q.eut * (double) q.ticks * m.time() * m.power() - 1e-7);
        j.power = budget * batch / ticks;
        if (!(j.power > 0) || j.power > m.volts() * (double) m.amps()) return fail(m, TileSoloMachine.BETTER_CORE);
        j.total = ticks;
        j.made = batch;
        j.out = out;
        if (q.chance < 10_000) {
            // Keep independent rolls. The base machine uses one roll per chance array entry.
            j.out = new ItemStack[batch];
            for (int i = 0; i < batch; i++) j.out[i] = one(q.output);
        }
        j.chance = new int[j.out.length];
        java.util.Arrays.fill(j.chance, q.chance);
        j.extra = new NBTTagCompound();
        j.extra.setInteger(TIER, m.tier());
        j.extra.setString(CUT, kind.name());
        if (q.stock[0] != null) {
            int holds = 0;
            for (ItemStack stock : q.stock) if (stock != null) holds++;
            j.extra.setInteger("GenHolds", holds);
            j.extra.setTag(HOLD, TileMachine.stacks(q.stock));
        }

        long debit = q.fluid * (long) batch;
        for (int i = 0; debit > 0 && i < m.fluidIn.length; i++) {
            FluidStack tank = m.fluidIn[i];
            if (tank == null || tank.tag != null || tank.getFluid() != fluid || tank.amount <= 0) continue;
            int amount = (int) Math.min(debit, tank.amount);
            tank.amount -= amount;
            if (tank.amount == 0) m.fluidIn[i] = null;
            debit -= amount;
        }
        for (int i = 0; i < IN; i++) if (q.pay[i] > 0) {
            m.slots[i].stackSize -= q.pay[i] * batch;
            if (m.slots[i].stackSize == 0) m.slots[i] = null;
        }
        m.why = 0;
        m.saveSoon();
        return j;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job job) {
        // Every entry is a separate main drop, never an OC-boosted byproduct.
        if (kind == SoloKind.CROP_BREEDER) job.bonus = job.done;
    }
}
