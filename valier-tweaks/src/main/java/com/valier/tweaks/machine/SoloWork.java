package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;

/**
 * 2.21.0: what a single block machine does when that isn't simply running one of GregTech's recipe maps: what it takes, and
 * how its next job starts; or, for those that help what is around them, a tick of it. One of these for each such
 * {@link SoloKind}, made when first asked for, so another mod's classes are only touched with that mod there.
 */
abstract class SoloWork {

    private static final SoloWork[] OF = new SoloWork[SoloKind.ALL.length];
    private static final boolean[] ASKED = new boolean[OF.length];

    /** The NEI pages of machines whose originals are made too late to ask them. */
    static String[] latePages(MachineKind k) {
        return k == SoloKind.BIO_LAB ? new String[] { bartworks.API.recipe.BartWorksRecipeMaps.bioLabRecipes.unlocalizedName }
            : k == GrandKind.WINDMILL ? new String[] { gregtech.api.recipe.RecipeMaps.maceratorRecipes.unlocalizedName }
            : k == GrandKind.PRECISE ? new String[] { goodgenerator.api.recipe.GoodGeneratorRecipeMaps.preciseAssemblerRecipes.unlocalizedName, gregtech.api.recipe.RecipeMaps.assemblerRecipes.unlocalizedName }
            : null;
    }

    /** Null: it runs a recipe map, or the mod it is for isn't there. */
    static SoloWork of(MachineKind any) {
        if (!MachineProfile.gregTech()) return null;
        if (any instanceof GrandKind) return GrandWork.of((GrandKind) any);
        SoloKind k = (SoloKind) any;
        int i = k.ordinal();
        if (!ASKED[i]) {
            ASKED[i] = true;
            try {
                OF[i] = make(k);
                ASKED[i] = OF[i] != null || MachineProfile.loaded();
            } catch (Throwable e) {
                ValierTweaks.LOG.error("The {} can't work", k.title, e);
            }
        }
        return OF[i];
    }

    private static SoloWork make(SoloKind k) {
        if (GridWork.managed(k)) return new GridWork();
        switch (k) {
            case WORKTABLE:
                return new SoloCrafts(false);
            case ROLLER:
                return Loader.isModLoaded("Railcraft") ? new SoloCrafts(true) : null;
            case MOLDER:
                return new SoloGreg.Molder();
            case VAT:
                return new SoloGreg.Vat();
            case ALGAE:
                return new SoloGreg.Algae();
            case ANALYZER:
                return new SoloGreg.Analyzer();
            case REPLICATOR:
                return new SoloGreg.Replicator();
            case APIARY:
                return Loader.isModLoaded("Forestry") ? new SoloBees() : null;
            case TRANSPOSER:
                return Loader.isModLoaded("Thaumcraft") ? new SoloThaum.Transposer() : null;
            case INFUSER:
                return Loader.isModLoaded("Thaumcraft") ? new SoloThaum.Infuser() : null;
            case REGULATOR:
                return new SoloAid.Regulator();
            case FORESTER:
                return Loader.isModLoaded("Forestry") ? new ForesterWork() : null;
            case SPLICER:
                return Loader.isModLoaded("EnderIO") ? new SpliceWork() : null;
            case LECTERN:
                return new LecternWork();
            case SOUL_VESSEL:
            case PAINTER:
                return Loader.isModLoaded("EnderIO") ? new SoulWork(k == SoloKind.SOUL_VESSEL) : null;
            case WARD:
                return new WardWork();
            case CHARGER:
                return new SoloAid.Charger();
            case SOLAR_BOILER:
            case SOLAR_ADVANCED:
            case SOLAR_PANEL:
                return new SolarWork(k);
            case SEED_GENERATOR:
            case CROP_BREEDER:
            case GENE_EXTRACTOR:
            case CROP_SYNTH:
                return FarmWork.available() ? new GeneticsWork(k) : null;
            case RAY_OVEN:
            case FROST_PARLOUR:
                return new KitchenWork(k);
            case ITEM_ROUTER:
            case RECIPE_FILTER:
                return new RoutingWork(k);
            case AUTO_CHISEL:
            case DRAWER_FRAMER:
                return FinishWork.available(k) ? new FinishWork(k) : null;
            case ABSORBER:
            case LIGHTNING:
                return MachineProfile.gregTech() ? new StormWork((SoloKind) k) : null;
            case MAGIC_CONVERTER:
            case MAGIC_CONVERTER_MV:
            case MAGIC_CONVERTER_HV:
                return MachineProfile.gregTech() ? new MagicConverterWork((SoloKind) k) : null;
            case TESSERACT_GENERATOR:
            case TESSERACT_TERMINAL:
                return MachineProfile.gregTech() && TesseractWork.available() ? new TesseractWork() : null;
            case BEAM:
                return MachineProfile.gregTech() && TransferWork.available() ? new TransferWork() : null;
            case BIO_LAB:
                return MachineProfile.gregTech() && BioLabWork.available() ? new BioLabWork() : null;
            case NAQUADAH_REACTOR_I:
            case NAQUADAH_REACTOR_II:
            case NAQUADAH_REACTOR_III:
            case NAQUADAH_REACTOR_V:
            case RTG:
            case NAQUADAH_REACTOR:
                return new IsotopeWork((SoloKind) k);
            case GEOTHERMAL:
            case ACID_GENERATOR:
            case ROCKET_ENGINE:
            case PLASMA_GENERATOR:
                return new PowerWork(k);
            case AMPLIFAB:
            case MASSFAB:
                return new MassWork(k);
            case CROP_MANAGER:
                return new FarmWork(0, false);
            case PROSPECTOR:
                return new Prospector();
            case STEAM_TURBINE:
            case COMBUSTION:
            case GAS_TURBINE:
            case SEMIFLUID:
            case TRANSFORMER:
            case ACCUMULATOR:
            case POLLUTION_DETECTOR:
            case SCRUBBER:
                return new PowerWork(k);
            case SIPHON:
                return new SourceSiphon();
            case ROCK_BREAKER:
                return new RockBed();
            case SKYWELL:
                return new SkywellWork();
            case STATION:
                return new SoloAid.Station();
            default:
                return null;
        }
    }

    /** Whether it uses an item. {@code make}: what it was told to make (its filter). */
    abstract boolean takes(ItemStack[] make, int mode, ItemStack s);

    boolean takes(Fluid f) {
        return false;
    }

    /** Whether it can be told to make an item. */
    boolean makes(ItemStack s) {
        return false;
    }

    /** Uses up what its next job needs and returns it; null: nothing to do, or {@code m.why}. */
    TileRecipeMachine.Job start(TileSoloMachine m) {
        return null;
    }

    /** 2.30.0: its jobs start from its tagged barrels as well ({@link Draw}), however many items or mB it is shown. */
    boolean draws() {
        return false;
    }

    /** It has no jobs: {@link #tick} is all it does. */
    boolean ticks() {
        return false;
    }

    void tick(TileSoloMachine m) {}

    /** Its job is done, before what it made goes to the output slots: an entry set to null is left out. */
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {}

    /** It isn't whole any more, or its chunk goes: what it holds on to outside itself is let go. */
    void stopped(TileSoloMachine m) {}

    /** A line for its menu about what it is at; null: how much it does at once. */
    String note(TileSoloMachine m) {
        return null;
    }

    /** NEI pages it is shown on. */
    String[] pages() {
        return new String[0];
    }

    // ---- shared -------------------------------------------------------------------------------------------------------

    static boolean told(ItemStack[] make) {
        for (ItemStack s : make) if (s != null) return true;
        return false;
    }

    static long key(ItemStack s) {
        return (long) net.minecraft.item.Item.getIdFromItem(s.getItem()) << 16 | s.getItemDamage() & 0xFFFF;
    }

    /** A job that gives these, each whole, made of so many at once. */
    static TileRecipeMachine.Job job(TileSoloMachine m, List<ItemStack> out, int made, int eut, int duration) {
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : out) for (int left = s.stackSize; left > 0; left -= 64) { // saved stacks hold 127 at most
            ItemStack q = s.copy();
            q.stackSize = Math.min(64, left);
            l.add(q);
        }
        j.out = l.toArray(new ItemStack[0]);
        j.chance = new int[j.out.length];
        java.util.Arrays.fill(j.chance, 10_000);
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = 1;
        j.made = made;
        m.plan(j, eut, 1, duration);
        return j;
    }

    static void merge(List<ItemStack> l, ItemStack s) {
        for (ItemStack q : l) if (TileMachine.same(q, s)) {
            q.stackSize += s.stackSize;
            return;
        }
        l.add(s.copy());
    }

    static void tidy(TileSoloMachine m) {
        for (int i = 0; i < TileSoloMachine.IN; i++) if (m.slots[i] != null && m.slots[i].stackSize <= 0) m.slots[i] = null;
        for (int i = 0; i < m.fluidIn.length; i++) if (m.fluidIn[i] != null && m.fluidIn[i].amount <= 0) m.fluidIn[i] = null;
    }
}
