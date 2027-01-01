package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.UnaryOperator;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;

import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gtPlusPlus.core.item.chemistry.IonParticles;

/**
 * 2.22.0: {@link SoloWork} for the large machines: the recipe maps with rules of their own, and what the others share. The
 * drills are in {@link GrandDrills}, the rest that make nothing by recipe in {@link GrandAid}, water in {@link GrandWater}
 * and the beam line in {@link GrandBeam}.
 */
abstract class GrandWork extends SoloWork {

    /** The longest recipe any of them takes, in ticks: GregTech has some of 13 million. */
    static final int LONGEST = 100_000_000;

    /** 2.24.0: whether this tick can finish the batch: the time to look at everything once more. */
    static boolean last(TileGrandMachine m, TileRecipeMachine.Job j) {
        return j.total - j.done <= TileRecipeMachine.MULT[m.overclock] + m.carry;
    }

    private static final SoloWork[] OF = new SoloWork[GrandKind.ALL.length];
    private static final boolean[] ASKED = new boolean[OF.length];

    /** Null: it runs a recipe map as it is. */
    static SoloWork of(GrandKind k) {
        int i = k.ordinal();
        if (!ASKED[i] && MachineProfile.gregTech()) {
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

    private static SoloWork make(GrandKind k) {
        switch (k) {
            case SOLAR_TOWER:
                return MachineProfile.gregTech() && SolarTowerWork.available() ? new SolarTowerWork() : null;
            case MANUAL:
                return MachineProfile.gregTech() && ManualWork.available() ? new ManualWork() : null;
            case TEMPEST:
            case STARFIRE:
                return new PowerWork(k);
            case RAIN:
                return new Rainspire();
            case COOLING:
                return new CoolingWork();
            case EXTREME:
                return new ExtremeWork();
            case THERMAL_BOILER:
                return new ThermalBoilerWork();
            case AIR_FILTER:
                return new AirWork();
            case HP_TURBINE:
            case SC_TURBINE:
            case PLASMA_TURBINE:
                return new TurbineWork(k);
            case LARGE_ENGINE:
            case EXTREME_ENGINE:
            case SEMI_BURNER:
                return new EngineWork(k);
            case LARGE_REACTOR:
                return new LargeReactorWork();
            case NAQUADAH_REFINERY:
                return RefineryWork.available() ? new RefineryWork() : null;
            case BIO_CHAMBER:
                return MachineProfile.gregTech() && BioChamberWork.available() ? new BioChamberWork() : null;
            case WINDMILL:
                return MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("IC2")
                    && WindWork.available() ? new WindWork() : null;
            case PRECISE:
                return MachineProfile.gregTech() && PreciseWork.available() ? new PreciseWork() : null;
            case PILE:
                return MachineProfile.gregTech() && PileWork.available() ? new PileWork() : null;
            case TRANSFORM:
                return MachineProfile.gregTech() && TransformWork.available() ? new TransformWork() : null;
            case FISHING:
                return MachineProfile.gregTech() && FishingWork.available() ? new FishingWork() : null;
            case DIGESTER:
                return MachineProfile.gregTech() && DigesterWork.available() ? new DigesterWork() : null;
            case CHEMICAL:
                return MachineProfile.gregTech() && ChemicalWork.available() ? new ChemicalWork() : null;
            case BACKFILL:
                return MachineProfile.gregTech() && BackfillWork.available() ? new BackfillWork() : null;
            case ALGAE_POND:
                return MachineProfile.gregTech() && PondWork.available() ? new PondWork() : null;
            case CULTURE_VAT:
                return MachineProfile.gregTech() && VatWork.available() ? new VatWork() : null;
            case DEEP_RIG:
                return MachineProfile.gregTech() && DeepRigWork.available() ? new DeepRigWork() : null;
            case MASS_ARRAY:
                return MachineProfile.gregTech() && MatterArrayWork.available() ? new MatterArrayWork() : null;
            case ZYNGEN:
                return MachineProfile.gregTech() && ZyngenWork.available() ? new ZyngenWork() : null;
            case QUENCH:
                return MachineProfile.gregTech() && QuenchWork.available() ? new QuenchWork() : null;
            case WAREHOUSE:
                return MachineProfile.gregTech() && PackWork.available() ? new PackWork() : null;
            case VOID_MINER:
                return MachineProfile.gregTech() && VoidWork.available() ? new VoidWork() : null;
            case MEGA_CRACKER:
                return MachineProfile.gregTech() && MegaCrackerWork.available() ? new MegaCrackerWork() : null;
            case PRISM:
                return MachineProfile.gregTech() && PrismWork.available() ? new PrismWork() : null;
            case WYRM:
                return MachineProfile.gregTech() && WyrmWork.available() ? new WyrmWork() : null;
            case VACUUM:
                return MachineProfile.gregTech() && VacuumWork.available() ? new VacuumWork() : null;
            case NANO_FORGE:
                return MachineProfile.gregTech() && NanoWork.available() ? new NanoWork() : null;
            case MEGA_ALLOY:
                return MachineProfile.gregTech() && MegaAlloyWork.available() ? new MegaAlloyWork() : null;
            case PROCESSION:
                return MachineProfile.gregTech() && ProcessionWork.available() ? new ProcessionWork() : null;
            case SOLAR_FACTORY:
                return MachineProfile.gregTech() && SolarFactoryWork.available() ? new SolarFactoryWork() : null;
            case QUANTUM:
                return MachineProfile.gregTech() && QuantumWork.available() ? new QuantumWork() : null;
            case SMELTERY:
                return MachineProfile.gregTech() && SmelteryWork.available() ? new SmelteryWork() : null;
            case DECAY:
                return MachineProfile.gregTech() && DecayWork.available() ? new DecayWork() : null;
            case LEYHEART:
            case STARWELL:
            case MAELSTROM:
                return MachineProfile.gregTech() && LeyWork.available() ? new LeyWork(k) : null;
            case PILLAR:
                return MachineProfile.gregTech() && PillarWork.available() ? new PillarWork() : null;
            case EVERBLOOM:
                return MachineProfile.gregTech() && EverbloomWork.available() ? new EverbloomWork() : null;
            case LIBRARIUM:
                return LibraryWork.available() ? new LibraryWork() : null;
            case OBSERVATORY:
                return ObservatoryWork.available() ? new ObservatoryWork() : null;
            case GROVE:
                return MachineProfile.gregTech() && GroveWork.available() ? new GroveWork() : null;
            case CHALICE:
                return MachineProfile.gregTech() && ChaliceWork.available() ? new ChaliceWork() : null;
            case MOONSHADE:
                return MachineProfile.gregTech() && MoonshadeWork.available() ? new MoonshadeWork() : null;
            case STARFALL:
                return MachineProfile.gregTech() && StarfallWork.available() ? new StarfallWork() : null;
            case CROWN:
                return MachineProfile.gregTech() && CrownWork.available() ? new CrownWork() : null;
            case ECLIPSE:
                return MachineProfile.gregTech() && EclipseWork.available() ? new EclipseWork() : null;
            case DAYSTAR:
                return MachineProfile.gregTech() && DaystarWork.available() ? new DaystarWork() : null;
            case STARDOCK:
                return MachineProfile.gregTech() && DockWork.available() ? new DockWork() : null;
            case STILLPOINT:
                return MachineProfile.gregTech() && StillWork.available() ? new StillWork() : null;
            case CHIPWORKS:
                return MachineProfile.gregTech() && ChipWork.available() ? new ChipWork() : null;
            case COLLIDER:
                return MachineProfile.gregTech() && CollideWork.available() ? new CollideWork() : null;
            case PLASMA:
                return MachineProfile.gregTech() && PlasmaWork.available() ? new PlasmaWork() : null;
            case ARENA:
                return MachineProfile.gregTech() && ArenaWork.available() ? new ArenaWork() : null;
            case SCRIPTORIUM:
                return MachineProfile.gregTech() && ScriptoriumWork.available() ? new ScriptoriumWork() : null;
            case NUCLEAR_SALT:
                return MachineProfile.gregTech() && NuclearSaltWork.available() ? new NuclearSaltWork() : null;
            case LFTR:
                return MachineProfile.gregTech() && LFTRWork.available() ? new LFTRWork() : null;
            case SPARGE:
                return MachineProfile.gregTech() && SpargeWork.available() ? new SpargeWork() : null;
            case ROCKETDYNE:
                return MachineProfile.gregTech() && RocketWork.available() ? new RocketWork() : null;
            case UNIVERSAL_ENGINE:
                return MachineProfile.gregTech() && UniversalWork.available() ? new UniversalWork() : null;
            case XL_PLASMA:
            case XL_GAS:
            case XL_SC:
            case XL_HP:
            case XL_STEAM:
                return MachineProfile.gregTech() && XLTurbineWork.available(k) ? new XLTurbineWork(k) : null;
            case HTGR:
                return MachineProfile.gregTech() && GasCooledWork.available() ? new GasCooledWork() : null;
            case THORIUM:
                return MachineProfile.gregTech() && ThoriumWork.available() ? new ThoriumWork() : null;
            case FUEL_PROCESSING:
                return MachineProfile.gregTech() && FuelProcessingWork.available() ? new FuelProcessingWork() : null;
            case XL_EXCHANGER:
                return MachineProfile.gregTech() && CascadeWork.available() ? new CascadeWork() : null;
            case LAPOTRONIC:
                return MachineProfile.gregTech() && LapotronicWork.available() ? new LapotronicWork() : null;
            case ACTIVE_TRANSFORMER:
                return MachineProfile.gregTech() && ActiveWork.available() ? new ActiveWork() : null;
            case MICROWAVE_GRINDER:
                return MachineProfile.gregTech() && RayVaultWork.available() ? new RayVaultWork() : null;
            case NEUTRAL_ENGINE:
                return MachineProfile.gregTech() && NeutralWork.available() ? new NeutralWork() : null;
            case EXOTHERMIC_HEARTH:
                return MachineProfile.gregTech() && EmberWork.available() ? new EmberWork() : null;
            case ELECTRIC_IMPLOSION:
                return MachineProfile.gregTech() && ElectricImplosionWork.available() ? new ElectricImplosionWork() : null;
            case IMPLOSION:
                return MachineProfile.gregTech() && ImplosionWork.available() ? new ImplosionWork() : null;
            case OXIDE:
                return MachineProfile.gregTech() && MachineProfile.loaded() && OxideWork.available() ? new OxideWork() : null;
            case THERMAL_WELL:
                return MachineProfile.gregTech() && ThermalWellWork.available() ? new ThermalWellWork() : null;
            case HARMONY:
                return HarmonyWork.available() ? new HarmonyWork() : null;
            case STAR_FORGE:
                return StarForgeWork.available() ? new StarForgeWork() : null;
            case FUSION:
                return new FusionWork();
            case ELEVATOR:
                return ElevatorWork.available() ? new ElevatorWork() : null;
            case SIPHON:
                return OrbitalWork.available() ? new OrbitalWork() : null;
            case COMPONENT:
                return new ComponentWork();
            case MOLECULAR:
                return MachineProfile.patterns() ? MolecularBridge.work() : null;
            case RESEARCH:
                return new ResearchWork();
            case ASSEMBLY:
                return new AssemblyWork();
            case PCB:
            case CIRCUIT_LINE:
                return new CircuitWork(k);
            case ORRERY:
                return MachineProfile.gregTech() && OrreryWork.available() ? new OrreryWork() : null;
            case COPIER:
                return new MassWork(k);
            case FARM:
                return new FarmWork(5, false);
            case GREENHOUSE:
                return new FarmWork(3, true);
            case ARBOR:
                return new ArborWork();
            case LAPIDARY:
                return new OreLine();
            case MILL:
            case FROTH:
                return new OreFinishing(k);
            case OIL:
            case PYRO:
            case INFERNAL:
            case RETORT:
            case ALLOY_CRUCIBLE:
                return new GrandThermal(k);
            case CRAFTER:
                return new SoloCrafts(false);
            case SCANNER:
                return new SoloGreg.Analyzer();
            case CYCLOTRON:
                return new Cyclotron();
            case ACTIVATOR:
                return new Tuned(GoodGeneratorRecipeMaps.neutronActivatorRecipes, GrandWork::neutrons);
            case BASIN:
                return new GrandWater.Basin();
            case PURIFIER:
                return new GrandWater.Purifier();
            case BEAM:
                return new GrandBeam();
            case ORE_RIG:
                return new GrandDrills.Ore();
            case FLUID_RIG:
                return new GrandDrills.Well();
            case CLEANROOM:
                return new GrandAid.Clean();
            case COLLECTOR:
                return new GrandAid.Collector();
            case EXCHANGER:
                return new GrandAid.Exchanger();
            case DATA_BANK:
                return new GrandAid.Bank();
            default:
                return null;
        }
    }

    // ---- shared -------------------------------------------------------------------------------------------------------

    /** A job of p parts: what each gives, how likely of 10,000. The first is certain; the rest get likelier on magic. */
    static TileRecipeMachine.Job parts(TileSoloMachine m, List<ItemStack> out, int[] chance, List<FluidStack> fluid, int[] fluidChance, int p, int made, int eut, double duration) {
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = out.toArray(new ItemStack[0]);
        j.chance = chance;
        j.fluid = fluid.toArray(new FluidStack[0]);
        j.fluidChance = fluidChance;
        j.parallel = p;
        j.made = made; // what its EU and its count go by; 0: p
        m.plan(j, eut, 1, Math.max(1, (int) Math.round(duration)));
        return j;
    }

    static int[] sure(int n) {
        int[] c = new int[n];
        Arrays.fill(c, 10_000);
        return c;
    }

    static int has(TileSoloMachine m, Fluid f) {
        int n = 0;
        for (FluidStack t : m.fluidIn) if (t != null && f != null && t.getFluid() == f) n += t.amount;
        return n;
    }

    static void use(TileSoloMachine m, Fluid f, int n) {
        for (FluidStack t : m.fluidIn) if (t != null && t.getFluid() == f && n > 0) {
            int go = Math.min(n, t.amount);
            t.amount -= go;
            n -= go;
        }
        tidy(m);
    }

    static int has(TileSoloMachine m, ItemStack s) {
        int n = 0;
        for (int i = 0; i < TileSoloMachine.IN; i++) if (m.slots[i] != null && s != null && TileMachine.same(m.slots[i], s)) n += m.slots[i].stackSize;
        return n;
    }

    static void use(TileSoloMachine m, ItemStack s, int n) {
        for (int i = 0; i < TileSoloMachine.IN && n > 0; i++) if (m.slots[i] != null && TileMachine.same(m.slots[i], s)) {
            int go = Math.min(n, m.slots[i].stackSize);
            m.slots[i].stackSize -= go;
            n -= go;
        }
        tidy(m);
    }

    static ItemStack times(ItemStack s, int n) {
        ItemStack q = s.copy();
        q.stackSize = n;
        return q;
    }

    static FluidStack times(FluidStack s, int n) {
        FluidStack q = s.copy();
        q.amount = n;
        return q;
    }

    // ---- recipe maps with rules of their own ----------------------------------------------------------------------------

    /** Runs a map's recipes, each changed first to what it costs here. */
    static class Tuned extends SoloWork {

        private final RecipeMap<?> map;
        private final UnaryOperator<GTRecipe> tune;

        Tuned(RecipeMap<?> map, UnaryOperator<GTRecipe> tune) {
            this.map = map;
            this.tune = tune;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return map.containsInput(s);
        }

        @Override
        boolean takes(Fluid f) {
            return map.containsInput(f);
        }

        @Override
        boolean draws() {
            return true;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            ItemStack[] in = SteamRecipes.items(m);
            FluidStack[] fl = SteamRecipes.fluids(m);
            if (in.length == (m.circuit > 0 ? 1 : 0) && fl.length == 0) return null;
            GTRecipe r = SteamRecipes.find(map, in, fl, Integer.MAX_VALUE, null);
            if (r == null) return null;
            r = tune.apply(r);
            if (r.mEUt > m.volts()) {
                m.why = TileSoloMachine.BETTER_CORE;
                return null;
            }
            return SteamRecipes.run(m, r, map.getAmperage(), in, fl);
        }

        @Override
        String[] pages() {
            return new String[] { map.unlocalizedName };
        }
    }

    /**
     * GregTech's neutron activator has no EU cost of its own: accelerators, and moderators by hand, keep its neutrons within
     * a recipe's band. This one holds the band itself, on 16 EU a tick for each MeV at its bottom (500 MeV: IV).
     */
    static GTRecipe neutrons(GTRecipe r) {
        GTRecipe q = r.copy();
        q.mEUt = Math.max(1_920, r.mSpecialValue % 10_000 * 16);
        q.mSpecialValue = 0;
        return q;
    }

    /** An ion comes out with a charge at random, as from GregTech's. */
    static final class Cyclotron extends Tuned {

        private static final int[] CHARGE = { -5, -4, -4, -3, -3, -3, -2, -2, -2, -2, -1, -1, -1, -1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 5, 5, 6 };

        Cyclotron() {
            super(RecipeMaps.cyclotronRecipes, r -> r);
        }

        @Override
        void done(TileSoloMachine m, TileRecipeMachine.Job j) {
            for (ItemStack s : j.out) if (s != null && s.getItem() instanceof IonParticles && IonParticles.getChargeState(s) == 0)
                IonParticles.setChargeState(s, CHARGE[m.getWorldObj().rand.nextInt(CHARGE.length)]);
        }
    }

    static List<ItemStack> none() {
        return new ArrayList<>();
    }
}
