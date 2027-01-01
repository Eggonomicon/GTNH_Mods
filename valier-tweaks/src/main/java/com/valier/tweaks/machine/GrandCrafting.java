package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;

import gregtech.api.enums.ItemList;

/**
 * 2.22.0: how the large machines are made. Only used with GregTech there.
 *
 * <pre>
 * Controller:    C X C   X: GregTech's machine it takes the place of, or its biggest part
 *                T H T   T: what it works with; the hull and circuits of the age GregTech's belongs to
 *                B K B   brass plates, a Runic Brass Core
 * </pre>
 *
 * Their blocks are steel and brass, two to four at a time; a hatch is a service casing with an LV part on its outside (in) or
 * inside (out).
 */
final class GrandCrafting {

    private GrandCrafting() {}

    /** {age, X, T} of a controller. */
    private static ItemStack containment(gregtech.api.casing.Casings c, int count) {
        return new ItemStack(c.getBlock(),count,c.getBlockMeta());
    }

    private static Object[] of(GrandKind k) {
        switch (k) {
            case TEMPEST:
                return new Object[] { 3, ItemList.SteamTurbine, ItemList.Electric_Motor_HV };
            case STARFIRE:
                return new Object[] { 3, ItemList.GasTurbine, ItemList.Electric_Motor_HV };
            case COOLING:
                return new Object[] { 8, ItemList.PCBCoolingTower, ItemList.Electric_Pump_UV };
            case EXTREME:
                return new Object[] { 8, goodgenerator.loader.Loaders.XHE, ItemList.Electric_Pump_UV };
            case THERMAL_BOILER:
                return new Object[] { 4, ItemList.ThermalBoiler, ItemList.Electric_Pump_EV };
            case HP_TURBINE:
            case SC_TURBINE:
                return new Object[] { 5, TurbineWork.donor(k), ItemList.Electric_Motor_IV };
            case PLASMA_TURBINE:
                return new Object[] { 8, TurbineWork.donor(k), ItemList.Electric_Motor_UV };
            case LARGE_ENGINE:
                return new Object[] { 4, ItemList.LargeCombustionEngine, ItemList.Electric_Motor_EV };
            case EXTREME_ENGINE:
                return new Object[] { 5, ItemList.ExtremeCombustionEngine, ItemList.Electric_Motor_IV };
            case SEMI_BURNER:
                return new Object[] { 4, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Controller_LargeSemifluidGenerator,
                    ItemList.Electric_Pump_EV };
            case HARMONY:
                return new Object[] { 8, tectech.thing.CustomItemList.TimeAccelerationFieldGeneratorTier0.get(1), ItemList.Electric_Pump_UV };
            case STAR_FORGE:
                return new Object[] { 12, tectech.thing.CustomItemList.Godforge_StellarEnergySiphonCasing.get(1), tectech.thing.CustomItemList.Godforge_GuidanceCasing.get(1) };
            case FUSION:
                return new Object[] { 6, ItemList.FusionComputer_LuV, ItemList.Electric_Pump_LuV };
            case ELEVATOR:
                return new Object[] { 5, ItemList.SpaceElevatorMotorT1, ItemList.Electric_Motor_IV };
            case SIPHON:
                return new Object[] { 5, ItemList.PlanetarySiphon, ItemList.Electric_Pump_IV };
            case COMPONENT:
                return new Object[] { 9, goodgenerator.loader.Loaders.CompAssline.copy(), ItemList.Robot_Arm_UHV };
            case MOLECULAR:
                return new Object[] { 5, ItemList.LargeMolecularAssembler, ItemList.Emitter_IV };
            case SMELTERY:
                return new Object[] { 3, SmelteryWork.donor(), ItemList.Electric_Pump_HV };
            case DECAY:
                return new Object[] { 4, DecayWork.donor(), ItemList.Conveyor_Module_EV };
            case LEYHEART:
                return new Object[] { 3, ItemList.MagicEnergyAbsorber_HV, ItemList.Electric_Pump_HV };
            case STARWELL:
                return new Object[] { 3, ItemList.Cover_SolarPanel_HV, ItemList.Emitter_HV };
            case MAELSTROM:
                return new Object[] { 3, ItemList.MagicEnergyConverter_HV, ItemList.Conveyor_Module_HV };
            case PILLAR:
                return new Object[] { 8, PillarWork.donor(), ItemList.Field_Generator_UV };
            case EVERBLOOM:
                return new Object[] { 2, EverbloomWork.donor(), ItemList.Electric_Pump_MV };
            case LIBRARIUM:
                return new Object[] { 3, LibraryWork.donor(), LibraryWork.inks() };
            case OBSERVATORY:
                return new Object[] { 3, ObservatoryWork.donor(), ItemList.Emitter_HV };
            case GROVE:
                return new Object[] { 2, GroveWork.donor(), GroveWork.altar() };
            case CHALICE:
                return new Object[] { 2, ChaliceWork.donor(), ItemList.Electric_Pump_MV };
            case MOONSHADE:
                return new Object[] { 2, MoonshadeWork.donor(), MoonshadeWork.crucible() };
            case STARFALL:
                return new Object[] { 5, StarfallWork.donor(), ItemList.Emitter_IV };
            case CROWN:
                return new Object[] { 12, CrownWork.donor(), ItemList.Field_Generator_UMV };
            case ECLIPSE:
                return new Object[] { 11, EclipseWork.donor(), ItemList.Field_Generator_UIV };
            case DAYSTAR:
                return new Object[] { 10, DaystarWork.donor(), ItemList.Emitter_UEV };
            case STARDOCK:
                return new Object[] { 9, DockWork.donor(), ItemList.SpaceElevatorModuleMinerT1 };
            case STILLPOINT:
                return new Object[] { 12, StillWork.donor(), ItemList.Field_Generator_UMV };
            case CHIPWORKS:
                return new Object[] { 9, ChipWork.donor(), ItemList.Robot_Arm_UHV };
            case COLLIDER:
                return new Object[] { 8, CollideWork.donor(), ItemList.Field_Generator_UV };
            case PLASMA:
                return new Object[] { 11, PlasmaWork.donor(), ItemList.Electric_Pump_UIV };
            case ARENA:
                return new Object[] { 4, ArenaWork.donor(), ItemList.Robot_Arm_EV };
            case QUANTUM:
                return new Object[] { 7, QuantumWork.donor(), tectech.thing.CustomItemList.eM_Computer_Bus.get(1) };
            case RESEARCH:
                return new Object[] { 8, tectech.thing.CustomItemList.Machine_Multi_Research.get(1), ItemList.Sensor_UV };
            case ASSEMBLY:
                return new Object[] { 5, ItemList.Machine_Multi_Assemblyline, ItemList.Robot_Arm_IV };
            case PCB:
                return new Object[] { 8, ItemList.PCBFactory, ItemList.Electric_Pump_UV };
            case CIRCUIT_LINE:
                return new Object[] { 7, bartworks.common.loaders.ItemRegistry.cal.copy(), ItemList.Electric_Motor_ZPM };
            case COPIER:
                return new Object[] { 4, ItemList.IndustrialPrinter, ItemList.Machine_EV_Replicator };
            case FARM:
                return new Object[] { 2, FarmWork.donor(1), ItemList.Electric_Pump_MV };
            case GREENHOUSE:
                return new Object[] { 4, FarmWork.donor(2), ItemList.Electric_Pump_EV };
            case ARBOR:
                return new Object[] { 4, ItemList.TreeGrowSimulator, ItemList.Electric_Motor_EV };
            case LAPIDARY:
                return new Object[] { 4, ItemList.IntegratedOreFactory, ItemList.Electric_Piston_EV };
            case MILL:
                return new Object[] { 4, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Controller_IsaMill, ItemList.Electric_Motor_EV };
            case FROTH:
                return new Object[] { 4, ItemList.FlotationCell, ItemList.Electric_Pump_EV };
            case PYRO:
                return new Object[] { 2, ItemList.PyrolyzeOven, ItemList.Electric_Piston_MV };
            case OIL:
                return new Object[] { 3, ItemList.OilCracker, ItemList.Electric_Pump_HV };
            case RAIN:
                return new Object[] { 3, goodgenerator.loader.Loaders.CT, ItemList.Electric_Pump_HV };
            case INFERNAL:
                return new Object[] { 2, ItemList.Machine_Multi_BlastFurnace, ItemList.Electric_Pump_MV };
            case RETORT:
                return new Object[] { 3, ItemList.IndustrialCokeOven, ItemList.Electric_Piston_HV };
            case SIFTER:
                return new Object[] { 3, ItemList.Machine_HV_Sifter, ItemList.Electric_Piston_HV };
            case DISSECTOR:
                return new Object[] { 3, ItemList.Machine_HV_Extractor, ItemList.Robot_Arm_HV };
            case BREWERY:
                return new Object[] { 3, ItemList.Machine_HV_Brewery, ItemList.Electric_Pump_HV };
            case SHAPER:
                return new Object[] { 4, ItemList.Machine_EV_Extruder, ItemList.Electric_Pump_EV };
            case POLARIZER:
                return new Object[] { 4, ItemList.Machine_EV_ElectromagneticSeparator, ItemList.Conveyor_Module_EV };
            case ENGRAVER:
                return new Object[] { 4, ItemList.Machine_EV_LaserEngraver, ItemList.Emitter_EV };
            case FRACTIONATOR:
                return new Object[] { 3, ItemList.Distillation_Tower, ItemList.Electric_Pump_HV };
            case CRYO:
                return new Object[] { 3, ItemList.Machine_Multi_VacuumFreezer, ItemList.Electric_Pump_HV };
            case SOLIDIFIER:
                return new Object[] { 4, ItemList.Machine_EV_FluidSolidifier, ItemList.Electric_Pump_EV };
            case CRAFTER:
                return new Object[] { 4, BlockSoloMachine.item(SoloKind.WORKTABLE, 1), ItemList.Robot_Arm_EV };
            case SCANNER:
                return new Object[] { 4, BlockSoloMachine.item(SoloKind.ANALYZER, 1), ItemList.Sensor_EV };
            case DISSOLVER:
                return new Object[] { 4, ItemList.Machine_EV_ChemicalBath, ItemList.Electric_Motor_EV };
            case BASIN:
                return new Object[] { 3, ItemList.Machine_Multi_LargeChemicalReactor, ItemList.Electric_Pump_HV };
            case CYCLOTRON:
                return new Object[] { 5, ItemList.Machine_IV_ElectromagneticSeparator, ItemList.Emitter_IV };
            case ACTIVATOR:
                return new Object[] { 5, ItemList.Neutron_Reflector, ItemList.Emitter_IV };
            case CONDENSER:
                return new Object[] { 8, ItemList.Machine_Multi_NeutroniumCompressor, ItemList.Electric_Piston_UV };
            case CLEANROOM:
                return new Object[] { 3, ItemList.Machine_Multi_Cleanroom, ItemList.Electric_Motor_HV };
            case ORE_RIG:
                return new Object[] { 3, ItemList.Component_Grinder_Diamond, ItemList.Electric_Motor_HV };
            case MANUAL:
                return new Object[] { 3, ManualWork.donor(), ItemList.Emitter_HV };
            case SPARGE:
                return new Object[] { 6, SpargeWork.donor(), ItemList.Electric_Pump_LuV };
            case OXIDE:
                return new Object[] { 4, OxideWork.donor(), ItemList.Electric_Pump_EV };
            case THERMAL_WELL:
                return new Object[] { 5, ThermalWellWork.donor(), ItemList.Electric_Pump_IV };
            case FLUID_RIG:
                return new Object[] { 2, ItemList.OilDrill1, ItemList.Electric_Pump_MV };
            case COLLECTOR:
                return new Object[] { 3, "rotorStainlessSteel", ItemList.Electric_Pump_HV };
            case EXCHANGER:
                return new Object[] { 4, ItemList.Machine_Multi_HeatExchanger, ItemList.Electric_Pump_EV };
            case DATA_BANK:
                return new Object[] { 6, ItemList.Tool_DataOrb, ItemList.Sensor_LuV };
            case PURIFIER:
                return new Object[] { 6, ItemList.Machine_Multi_PurificationPlant, ItemList.Electric_Pump_LuV };
            default:
                return new Object[] { 6, gtnhlanth.common.register.LanthItemList.TARGET_CHAMBER, ItemList.Emitter_LuV };
        }
    }

    static ItemStack part(int meta, int n) {
        return new ItemStack(ModBlocks.grandPart, n, meta);
    }

    static ItemStack hatch(int meta) {
        return new ItemStack(ModBlocks.grandHatch, 1, meta);
    }

    static void register() {
        ItemStack core = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.CORE), brick = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.CASING),
            tank = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.TANK), casing = part(GrandShape.CASING, 1), service = part(GrandShape.SERVICE, 1);
        String steel = "plateSteel", brass = "plateBrass";
        SoloCrafting.craft(part(GrandShape.CASING, 2), "SBS", "BAB", "SBS", 'S', steel, 'B', brass, 'A', brick);
        SoloCrafting.craft(part(GrandShape.FRAME, 4), "RBR", "BAB", "RBR", 'R', "stickSteel", 'B', brass, 'A', brick);
        SoloCrafting.craft(part(GrandShape.SIGHT, 4), "RGR", "GTG", "RGR", 'R', "stickBrass", 'G', "blockGlass", 'T', tank);
        SoloCrafting.craft(part(GrandShape.SPINDLE, 2), "SGS", "PKP", "SGS", 'S', steel, 'G', "gearGtSmallSteel", 'P', "pipeSmallBronze", 'K', core);
        SoloCrafting.craft(service, " B ", "BAB", " B ", 'B', "screwBrass", 'A', casing);
        hatch(BlockGrandPart.ITEM_IN, ItemList.Conveyor_Module_LV, true);
        hatch(BlockGrandPart.ITEM_OUT, ItemList.Conveyor_Module_LV, false);
        hatch(BlockGrandPart.FLUID_IN, ItemList.Electric_Pump_LV, true);
        hatch(BlockGrandPart.FLUID_OUT, ItemList.Electric_Pump_LV, false);
        hatch(BlockGrandPart.ESSENTIA, tank, true);
        hatch(BlockGrandPart.ENERGY, "wireGt04Tin", true);
        hatch(BlockGrandPart.MAINTENANCE, new ItemStack(Blocks.redstone_torch), true);
        ValierRecipes.assembler(part(GrandShape.CASING, 2), 50, 16, brick, ValierRecipes.ore(steel, 3), ValierRecipes.ore(brass, 3));
        ValierRecipes.assembler(part(GrandShape.FRAME, 4), 50, 16, brick, ValierRecipes.ore("stickSteel", 3), ValierRecipes.ore(brass, 3));
        ValierRecipes.assembler(part(GrandShape.SIGHT, 4), 50, 16, tank, ValierRecipes.ore("stickBrass", 3), new ItemStack(Blocks.glass, 3));
        ValierRecipes.assembler(part(GrandShape.SPINDLE, 2), 50, 16, core, ValierRecipes.ore(steel, 3), ValierRecipes.ore("gearGtSmallSteel", 2));
        SoloCrafting.craft(part(GrandShape.COKE, 1), "CB", 'C', ItemList.CokeOvenCasing, 'B', "plateBronze");
        SoloCrafting.craft(part(GrandShape.FIRE, 1), "CB", 'C', ItemList.Casing_Firebricks, 'B', "plateBronze");
        SoloCrafting.craft(part(GrandShape.TAP, 2), "BPB", "CBC", 'C', new ItemStack(Blocks.brick_block),
            'P', "pipeSmallBronze", 'B', "plateBronze");
        machines(false);
    }

    /** @param late at load complete: only those that had to wait */
    static void machines(boolean late) {
        ItemStack core = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.CORE);
        String brass = "plateBrass";
        for (GrandKind k : GrandKind.ALL) {
            if (late && !SoloCrafting.LATER.remove(k)) continue;
            if (k.kiln()) {
                boolean coke = k == GrandKind.COKERY;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "BRB", "CXC", "BGB", 'B', "plateBronze",
                    'R', "dustRedstone", 'G', "dustGlowstone", 'C', coke ? ItemList.CokeOvenCasing : ItemList.Casing_Firebricks,
                    'X', coke ? ItemList.CokeOvenController : ItemList.Machine_Bricked_BlastFurnace);
                continue;
            }
            if (k == GrandKind.LARGE_REACTOR) {
                if (!LargeReactorWork.available()) continue;
                ValierRecipes.assembler(ItemContainment.pack(0,1), 20, 491520,
                    containment(gregtech.api.casing.Casings.NaquadahReactorCasing,47),
                    containment(gregtech.api.casing.Casings.FieldRestrictionCasing,27));
                ValierRecipes.assembler(ItemContainment.pack(1,1), 40, 491520,
                    ItemContainment.pack(0,3), containment(gregtech.api.casing.Casings.RadiantProofSteelFrameBox,32),
                    ItemList.Hatch_Input_UV.get(1), ItemList.Hatch_Output_UV.get(1), ItemList.Hatch_Maintenance.get(1));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"ADA","XHY","BKB",
                    'A', ValierRecipes.circuit(8), 'D', LargeReactorWork.donor(),
                    'X', ItemList.Hatch_Dynamo_UV, 'H', ItemContainment.pack(1,1), 'Y', ItemList.Hatch_Energy_UV,
                    'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == GrandKind.NAQUADAH_REFINERY) {
                if (!RefineryWork.available()) continue;
                ValierRecipes.assembler(ItemContainment.pack(2,1),20,1966080,
                    containment(gregtech.api.casing.Casings.NaquadahFuelRefineryCasing,60),
                    containment(gregtech.api.casing.Casings.FieldRestrictionGlass,24));
                ValierRecipes.assembler(ItemContainment.pack(3,1),40,1966080,
                    ItemContainment.pack(2,2),
                    containment(gregtech.api.casing.Casings.EuropiumReinforcedRadiationProofMachineCasing,31),
                    containment(gregtech.api.casing.Casings.RadiantProofSteelFrameBox,16));
                ValierRecipes.assembler(ItemContainment.pack(4,1),60,1966080,
                    ItemContainment.pack(3,4), containment(gregtech.api.casing.Casings.NaquadahFuelRefineryCasing,3),
                    ItemList.Hatch_Dynamo_UHV.get(1), ItemList.Hatch_Energy_UHV.get(1), ItemList.Hatch_Maintenance.get(1));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"ADX","LBY","CKC",
                    'A', ItemList.Hatch_Input_Bus_UV, 'D', RefineryWork.donor(), 'X', "plateBrass",
                    'L', ItemList.Hatch_Output_UHV, 'B', ItemContainment.pack(4,1), 'Y', ItemList.Hatch_Input_UHV,
                    'C', ValierRecipes.circuit(9), 'K', core);
                continue;
            }
            if (k == GrandKind.BIO_CHAMBER) {
                if (!BioChamberWork.available()) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                ValierRecipes.assembler(ItemContainment.pack(5,1),20,491520,
                    containment(gregtech.api.casing.Casings.CleanStainlessSteelMachineCasing,33),
                    gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.frameGt,
                        gregtech.api.enums.Materials.DamascusSteel,20),
                    containment(gregtech.api.casing.Casings.BorosilicateGlassAny,36));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHX","BKB",
                    'C', ValierRecipes.circuit(8), 'D', BioChamberWork.donor(), 'X', ItemContainment.pack(5,1),
                    'H', containment(gregtech.api.casing.Casings.CleanStainlessSteelMachineCasing,1), 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == GrandKind.WINDMILL) {
                if (!MachineProfile.gregTech() || !cpw.mods.fml.common.Loader.isModLoaded("IC2") || !WindWork.available()) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"PDP","BXB","PDP",
                    'P',"plankWood",'D',Blocks.dispenser,'B',"plateBrass",'X',WindWork.donor());
                continue;
            }
            if (k == GrandKind.PRECISE) {
                if (!PreciseWork.available()) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                ValierRecipes.assembler(ItemContainment.pack(6,1),20,7680,
                    gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.frameGt,
                        gregtech.api.enums.Materials.TungstenSteel,12),
                    ItemList.Hatch_Energy_IV.get(2), ItemList.Hatch_Input_Bus_IV.get(1), ItemList.Hatch_Output_Bus_IV.get(1));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(5),'D',PreciseWork.donor(),'X',ItemList.Hatch_Input_IV,
                    'H',ItemContainment.pack(6,1),'Y',ItemList.Hatch_Muffler_IV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',"plateBrass");
                continue;
            }
            if (k == GrandKind.PILE) {
                if (!MachineProfile.gregTech() || !PileWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"DBD","BXB","DBD",
                    'D',Blocks.dirt,'B',Blocks.brick_block,'X',PileWork.donor());
                continue;
            }
            if (k == GrandKind.TRANSFORM) {
                if (!MachineProfile.gregTech() || !TransformWork.available()) continue;
                gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList coil =
                    gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_Molecular_Transformer_1;
                ValierRecipes.assembler(ItemContainment.pack(7,1),20,30720,
                    coil.get(64),coil.get(39),ItemList.Casing_Advanced_Iridium.get(14),
                    goodgenerator.util.ItemRefer.Speeding_Pipe.get(35), ItemList.Hatch_Energy_LuV.get(2));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(6),'D',TransformWork.donor(),'X',ItemList.Hatch_Input_Bus_LuV,
                    'H',ItemContainment.pack(7,1),'Y',ItemList.Hatch_Output_Bus_LuV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',ItemList.Hatch_Muffler_LuV);
                continue;
            }
            if (k == GrandKind.FISHING) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) { // GregTech names its sheet metal only after our recipes
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!FishingWork.available()) continue;
                gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList bin =
                    gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_FishPond;
                ValierRecipes.assembler(ItemContainment.pack(8,1),20,480,
                    bin.get(64),bin.get(64),bin.get(38),
                    gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.frameGt,
                        gregtech.api.enums.Materials.StainlessSteel,12),
                    gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.sheetmetal,
                        gregtech.api.enums.Materials.StainlessSteel,12),
                    ItemList.Hatch_Energy_LV.get(2));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(1),'D',FishingWork.donor(),'X',ItemList.Hatch_Output_Bus_LV,
                    'H',ItemContainment.pack(8,1),'Y',ItemList.Hatch_Muffler_LV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',"plateBrass");
                continue;
            }
            if (k == GrandKind.DIGESTER) {
                if (!MachineProfile.gregTech() || !DigesterWork.available()) continue;
                ValierRecipes.assembler(ItemContainment.pack(9,1),20,7680,
                    ItemList.Casing_RobustTungstenSteel.get(51), ItemList.Casing_HeatProof.get(16),
                    ItemList.Casing_CleanStainlessSteel.get(9), ItemList.Hatch_Energy_IV.get(2),
                    ItemList.Hatch_Input_IV.get(1), ItemList.Hatch_Output_IV.get(1));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(5),'D',DigesterWork.donor(),'X',ItemList.Hatch_Input_Bus_IV,
                    'H',ItemContainment.pack(9,1),'Y',ItemList.Hatch_Output_Bus_IV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',ItemList.Hatch_Muffler_IV);
                continue;
            }
            if (k == GrandKind.CHEMICAL) {
                if (!MachineProfile.gregTech() || !ChemicalWork.available()) continue;
                ValierRecipes.assembler(ItemContainment.pack(10,1),20,120,ItemList.Hatch_Energy_MV.get(2),
                    ItemList.Hatch_Input_MV.get(1), ItemList.Hatch_Output_MV.get(1));
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(2),'D',ChemicalWork.donor(),'X',ItemList.Hatch_Input_Bus_MV,
                    'H',ChemicalWork.housing(),'Y',ItemList.Hatch_Output_Bus_MV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',ItemContainment.pack(10,1));
                continue;
            }
            if (k == GrandKind.BACKFILL) {
                if (!MachineProfile.gregTech() || !BackfillWork.available() || !ItemList.ConcreteBackfiller1.hasBeenSet()) continue;
                ItemStack donor=ItemList.ConcreteBackfiller1.get(1);
                if (donor==null || donor.getItemDamage()!=143 ||
                    gregtech.api.GregTechAPI.METATILEENTITIES[143]==null ||
                    gregtech.common.blocks.ItemMachines.getMetaTileEntity(donor)!=gregtech.api.GregTechAPI.METATILEENTITIES[143]) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k,1),"CDC","XHY","BKA",
                    'C',ValierRecipes.circuit(2),'D',donor,'X',ItemList.Hatch_Input_Bus_MV,
                    'H',ItemList.Electric_Pump_MV,'Y',ItemList.Hatch_Input_MV,
                    'B',ItemList.Hatch_Maintenance,'K',core,'A',ItemList.Hatch_Energy_MV);
                continue;
            }
            if (k == GrandKind.ALLOY_CRUCIBLE) {
                gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList machine =
                    gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Industrial_AlloyBlastSmelter;
                gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList coil =
                    gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_Coil_BlastSmelter;
                if (machine.hasBeenSet() && coil.hasBeenSet()) {
                    ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, 1920, machine.get(1), coil.get(16),
                        ItemList.Hull_EV.get(1), ItemList.Electric_Pump_EV.get(2), core, ValierRecipes.ore(brass, 4));
                }
                continue;
            }
            if ((k == GrandKind.FARM || k == GrandKind.GREENHOUSE)
                && FarmWork.donor(k == GrandKind.FARM ? 1 : 2) == null) continue;
            if (k == GrandKind.CIRCUIT_LINE && bartworks.common.loaders.ItemRegistry.cal == null) continue;
            if (k == GrandKind.RESEARCH && !tectech.thing.CustomItemList.Machine_Multi_Research.hasBeenSet()) continue;
            if (k == GrandKind.COMPONENT && goodgenerator.loader.Loaders.CompAssline == null) continue;
            if (k == GrandKind.MOLECULAR && (!MachineProfile.patterns() || !ItemList.LargeMolecularAssembler.hasBeenSet())) continue;
            if (k == GrandKind.SIPHON && !OrbitalWork.available()) continue;
            if (k == GrandKind.ELEVATOR && !ElevatorWork.available()) continue;
            if (k == GrandKind.FUSION && !ItemList.FusionComputer_LuV.hasBeenSet()) continue;
            if (k == GrandKind.STAR_FORGE && !StarForgeWork.available()) continue;
            if (k == GrandKind.AIR_FILTER) {
                ItemStack filter = AirWork.donor(1);
                if (!AirWork.available() || filter == null || !ItemList.Hatch_Maintenance.hasBeenSet()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "MHM", "BTK", 'C', ValierRecipes.circuit(1),
                    'X', filter, 'M', ItemList.Electric_Motor_LV, 'H', ItemList.Hull_LV, 'B', brass,
                    'T', ItemList.Hatch_Maintenance.get(1L), 'K', core);
                continue;
            }
            if (k == GrandKind.HARMONY && !HarmonyWork.available()) continue;
            if (PowerRules.rotating(k) && TurbineWork.donor(k)==null) continue;
            if (PowerRules.engine(k) && (!MachineProfile.gregTech() || !EngineWork.available(k))) continue;
            if (k==GrandKind.THERMAL_WELL) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ThermalWellWork.available()) continue;
            }
            if (k==GrandKind.MANUAL) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ManualWork.available()) continue;
            }
            if (k==GrandKind.OXIDE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!OxideWork.available()) continue;
            }
            if (k == GrandKind.SOLAR_TOWER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!SolarTowerWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "IHO", "BKB", 'C', ValierRecipes.circuit(4),
                    'X', SolarTowerWork.donor(), 'I', SolarTowerWork.input(), 'O', SolarTowerWork.output(), 'H', SoloCrafting.HULL[4],
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.SPARGE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!SpargeWork.available()) continue;
            }
            if (k == GrandKind.NUCLEAR_SALT) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!NuclearSaltWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "LCM", "BKB",
                    'I', NuclearSaltWork.input(), 'X', NuclearSaltWork.donor(), 'O', NuclearSaltWork.output(),
                    'L', NuclearSaltWork.inputBus(), 'C', ValierRecipes.circuit(5), 'M', NuclearSaltWork.outputBus(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.FUEL_PROCESSING) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!FuelProcessingWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXI", "CHO", "BKB",
                    'I', FuelProcessingWork.input(), 'X', FuelProcessingWork.donor(), 'O', FuelProcessingWork.output(),
                    'C', ValierRecipes.circuit(6), 'H', SoloCrafting.HULL[6], 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.LFTR) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!LFTRWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXI", "OCO", "OKO",
                    'I', LFTRWork.input(), 'X', LFTRWork.donor(), 'O', LFTRWork.output(),
                    'C', ValierRecipes.circuit(5), 'K', core);
                continue;
            }
            if (k == GrandKind.THORIUM) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ThoriumWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "LEM", "CKR",
                    'I', ThoriumWork.input(), 'X', ThoriumWork.donor(), 'O', ThoriumWork.output(),
                    'L', ThoriumWork.inputBus(), 'E', ThoriumWork.energy(), 'M', ThoriumWork.maintenance(),
                    'C', ValierRecipes.circuit(5), 'K', core, 'R', ThoriumWork.outputBus());
                continue;
            }
            if (k == GrandKind.HTGR) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!GasCooledWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "LEM", "CKR",
                    'I', GasCooledWork.input(), 'X', GasCooledWork.donor(), 'O', GasCooledWork.output(),
                    'L', GasCooledWork.inputBus(), 'E', GasCooledWork.energy(), 'M', GasCooledWork.maintenance(),
                    'C', ValierRecipes.circuit(5), 'K', core, 'R', GasCooledWork.outputBus());
                continue;
            }
            if (k == GrandKind.XL_EXCHANGER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!CascadeWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXI", "OCO", "BKM",
                    'I', ItemList.Hatch_Input_LuV, 'X', CascadeWork.donor(), 'O', ItemList.Hatch_Output_LuV,
                    'C', ValierRecipes.circuit(6), 'B', brass, 'K', core, 'M', ItemList.Hatch_Maintenance);
                continue;
            }
            if (k == GrandKind.XL_STEAM) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!XLTurbineWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "DMC", "BKB",
                    'I', XLTurbineWork.input(), 'X', XLTurbineWork.donor(), 'O', XLTurbineWork.output(),
                    'D', XLTurbineWork.dynamo(), 'M', XLTurbineWork.maintenance(), 'C', ValierRecipes.circuit(4),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.XL_HP) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!XLTurbineWork.available(GrandKind.XL_HP)) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "DMC", "BKB",
                    'I', XLTurbineWork.input(k), 'X', XLTurbineWork.donor(k), 'O', XLTurbineWork.output(k),
                    'D', XLTurbineWork.dynamo(k), 'M', XLTurbineWork.maintenance(), 'C', ValierRecipes.circuit(5),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.XL_SC) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!XLTurbineWork.available(GrandKind.XL_SC)) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "DMC", "BKB",
                    'I', XLTurbineWork.input(k), 'X', XLTurbineWork.donor(k), 'O', XLTurbineWork.output(k),
                    'D', XLTurbineWork.dynamo(k), 'M', XLTurbineWork.maintenance(), 'C', ValierRecipes.circuit(7),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.XL_GAS) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!XLTurbineWork.available(GrandKind.XL_GAS)) continue;
                ItemStack gears = XLTurbineWork.gearbox().copy();
                if (gears.getMaxStackSize() < 7) continue;
                gears.stackSize = 7;
                ItemStack mufflers = XLTurbineWork.muffler().copy();
                if (mufflers.getMaxStackSize() < 4) continue;
                mufflers.stackSize = 4;
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, 30720,
                    XLTurbineWork.donor(k), XLTurbineWork.input(k), mufflers,
                    XLTurbineWork.dynamo(k), XLTurbineWork.maintenance(), gears,
                    ValierRecipes.ore(ValierRecipes.circuit(6), 1), ValierRecipes.ore(brass, 2), core);
                continue;
            }
            if (k == GrandKind.XL_PLASMA) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!XLTurbineWork.available(GrandKind.XL_PLASMA)) continue;
                ItemStack gears = XLTurbineWork.gearbox().copy();
                if (gears.getMaxStackSize() < 7) continue;
                gears.stackSize = 7;
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, 122880,
                    XLTurbineWork.donor(k), XLTurbineWork.input(k), XLTurbineWork.output(k),
                    XLTurbineWork.dynamo(k), XLTurbineWork.maintenance(), gears,
                    ValierRecipes.ore(ValierRecipes.circuit(7), 1), ValierRecipes.ore(brass, 2), core);
                continue;
            }
            if (k == GrandKind.LAPOTRONIC) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!LapotronicWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "BHB", "MKB",
                    'C', ValierRecipes.circuit(6), 'X', LapotronicWork.donor(), 'B', brass,
                    'H', ItemList.Hull_LuV, 'M', ItemList.Hatch_Maintenance, 'K', core);
                continue;
            }
            if (k == GrandKind.ACTIVE_TRANSFORMER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ActiveWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "AHB", "BKB",
                    'C', ValierRecipes.circuit(6), 'X', ActiveWork.donor(), 'A', ActiveWork.coil(),
                    'H', ItemList.Hull_LuV, 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.UNIVERSAL_ENGINE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!UniversalWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXI", "MCA", "BKB",
                    'I', UniversalWork.input(), 'X', UniversalWork.donor(), 'M', UniversalWork.maintenance(),
                    'C', ValierRecipes.circuit(6), 'A', UniversalWork.muffler(), 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.ROCKETDYNE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!RocketWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "MHA", "BKB",
                    'C', ValierRecipes.circuit(6), 'X', RocketWork.donor(), 'M', RocketWork.maintenance(),
                    'H', ItemList.Hull_IV, 'A', RocketWork.muffler(), 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.NEUTRAL_ENGINE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!NeutralWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXM", "CHC", "BKB",
                    'I', NeutralWork.intake(), 'X', NeutralWork.donor(), 'M', NeutralWork.upkeep(),
                    'C', ValierRecipes.circuit(4), 'H', ItemList.Hull_EV, 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.EXOTHERMIC_HEARTH) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!EmberWork.available()) continue;
                ItemStack pillars = EmberWork.frame().copy();
                if (pillars.getMaxStackSize() < 56) continue;
                pillars.stackSize = 56;
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, 122880,
                    EmberWork.donor(), pillars, EmberWork.energy(), EmberWork.maintenance(), EmberWork.muffler(),
                    EmberWork.input(), EmberWork.output(), ValierRecipes.ore(ValierRecipes.circuit(7), 1), core.copy());
                continue;
            }
            if (k == GrandKind.MICROWAVE_GRINDER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!RayVaultWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "CMC", "BKB",
                    'I', RayVaultWork.input(), 'X', RayVaultWork.donor(), 'O', RayVaultWork.output(),
                    'C', ValierRecipes.circuit(3), 'M', RayVaultWork.maintenance(), 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.IMPLOSION) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ImplosionWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IMU", "EXO", "BKB",
                    'I', ItemList.Hatch_Input_Bus_LV, 'M', ItemList.Hatch_Muffler_LV, 'U', ItemList.Hatch_Maintenance,
                    'E', ItemList.Hatch_Energy_LV, 'X', ImplosionWork.donor(), 'O', ItemList.Hatch_Output_Bus_LV,
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.ELECTRIC_IMPLOSION) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ElectricImplosionWork.available()) continue;
                ItemStack ducts = ElectricImplosionWork.pipes().copy();
                ItemStack supports = ElectricImplosionWork.frames().copy();
                ItemStack panes = ElectricImplosionWork.glass().copy();
                if (ducts.getMaxStackSize() < 10 || supports.getMaxStackSize() < 2 || panes.getMaxStackSize() < 22) continue;
                ducts.stackSize = 10;
                supports.stackSize = 2;
                panes.stackSize = 22;
                ItemStack result = BlockGrandMachine.item(k, 1);
                net.minecraftforge.fluids.FluidStack braze = gregtech.api.enums.Materials.Brass.getMolten(288L);
                if (braze == null || braze.getFluid() == null || braze.amount != 288) continue;
                if (!gregtech.api.enums.GTValues.RA.stdBuilder()
                    .itemInputs(ElectricImplosionWork.donor(), ducts, supports, panes,
                        ElectricImplosionWork.energy(), ElectricImplosionWork.maintenance(),
                        ElectricImplosionWork.input(), ElectricImplosionWork.output(), core.copy())
                    .fluidInputs(braze)
                    .itemOutputs(result.copy()).duration(1200).eut(491520)
                    .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes).isEmpty()) ValierRecipes.made.add(result.copy());
                continue;
            }
            if (k == GrandKind.ALGAE_POND) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!PondWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "CMC", "BKB",
                    'I', PondWork.input(), 'X', PondWork.donor(), 'O', PondWork.output(),
                    'C', ValierRecipes.circuit(2), 'M', PondWork.maintenance(), 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.CULTURE_VAT) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!VatWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXM", "JCO", "BKB",
                    'I', VatWork.input(), 'X', VatWork.donor(), 'M', VatWork.maintenance(),
                    'J', VatWork.inputBus(), 'C', ValierRecipes.circuit(4), 'O', VatWork.outputBus(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.QUENCH) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!QuenchWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "EXF", "IMO", "BKB",
                    'E', QuenchWork.energy(), 'X', QuenchWork.donor(), 'F', QuenchWork.muffler(),
                    'I', QuenchWork.input(), 'M', QuenchWork.maintenance(), 'O', QuenchWork.output(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.WAREHOUSE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!PackWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "MCF", "BKB",
                    'I', PackWork.inputBus(), 'X', PackWork.donor(), 'O', PackWork.outputBus(),
                    'M', PackWork.maintenance(), 'C', ValierRecipes.circuit(5), 'F', PackWork.muffler(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.ZYNGEN) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ZyngenWork.available()) continue;
                ItemStack outer = ZyngenWork.casing().copy();
                ItemStack lining = ZyngenWork.encasement().copy();
                if (outer.getMaxStackSize() < 12 || lining.getMaxStackSize() < 8) continue;
                outer.stackSize = 12;
                lining.stackSize = 8;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1), 60, 1920,
                    ZyngenWork.donor(), outer, lining, ZyngenWork.input(), ZyngenWork.output(),
                    ZyngenWork.energy(), ZyngenWork.muffler(), ZyngenWork.maintenance(), core.copy());
                continue;
            }
            if (k == GrandKind.VOID_MINER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!VoidWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "MCF", "BKB",
                    'I', VoidWork.inputBus(), 'X', VoidWork.donor(), 'O', VoidWork.outputBus(),
                    'M', VoidWork.maintenance(), 'C', ValierRecipes.circuit(6), 'F', VoidWork.input(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.DEEP_RIG) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!DeepRigWork.available()) continue;
                ItemStack outer = DeepRigWork.casing().copy();
                ItemStack frames = DeepRigWork.frames().copy();
                ItemStack sheets = DeepRigWork.sheets().copy();
                if (outer.getMaxStackSize() < 38 || frames.getMaxStackSize() < 38 || sheets.getMaxStackSize() < 8) continue;
                outer.stackSize = frames.stackSize = 38;
                sheets.stackSize = 8;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1), 60, 1966080,
                    DeepRigWork.donor(), outer, frames, sheets, DeepRigWork.input(), DeepRigWork.output(),
                    DeepRigWork.energy(), DeepRigWork.maintenance(), core.copy());
                continue;
            }
            if (k == GrandKind.VACUUM) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!VacuumWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "LDR", "MKB",
                    'I', VacuumWork.inputBus(), 'X', VacuumWork.donor(), 'O', VacuumWork.outputBus(),
                    'L', VacuumWork.input(), 'D', VacuumWork.maintenance(), 'R', VacuumWork.output(),
                    'M', VacuumWork.muffler(), 'K', core, 'B', brass);
                continue;
            }
            if (k == GrandKind.MASS_ARRAY) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!MatterArrayWork.available()) continue;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,491520,
                    MatterArrayWork.donor(), MatterArrayWork.energy(), MatterArrayWork.maintenance(), MatterArrayWork.muffler(),
                    MatterArrayWork.input(), MatterArrayWork.output(), MatterArrayWork.inlet(), MatterArrayWork.outlet(), core.copy());
                continue;
            }
            if (k == GrandKind.ORRERY) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!OrreryWork.available()) continue;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,491520,
                    OrreryWork.input(0), OrreryWork.input(1), OrreryWork.input(2), OrreryWork.input(3),
                    OrreryWork.input(4), OrreryWork.input(5), OrreryWork.input(6), OrreryWork.input(7), core.copy());
                continue;
            }
            if (k == GrandKind.NANO_FORGE) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!NanoWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "MCF", "BKB",
                    'I', NanoWork.inputBus(), 'X', NanoWork.donor(), 'O', NanoWork.outputBus(),
                    'M', NanoWork.maintenance(), 'C', ValierRecipes.circuit(8), 'F', NanoWork.input(),
                    'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.MEGA_CRACKER) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!MegaCrackerWork.available()) continue;
                ItemStack power = MegaCrackerWork.energy().copy(), feed = MegaCrackerWork.inlet().copy();
                if(power.getMaxStackSize()<3 || feed.getMaxStackSize()<2) continue;
                power.stackSize=3;
                feed.stackSize=2;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,30720,
                    MegaCrackerWork.donor(), power, MegaCrackerWork.maintenance(), MegaCrackerWork.bus(),
                    feed, MegaCrackerWork.outlet(), core.copy());
                continue;
            }
            if (k == GrandKind.MEGA_ALLOY) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!MegaAlloyWork.available()) continue;
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "IXO", "LDR", "MKB",
                    'I', MegaAlloyWork.inputBus(), 'X', MegaAlloyWork.donor(), 'O', MegaAlloyWork.outputBus(),
                    'L', MegaAlloyWork.input(), 'D', MegaAlloyWork.maintenance(), 'R', MegaAlloyWork.output(),
                    'M', MegaAlloyWork.muffler(), 'K', core, 'B', brass);
                continue;
            }
            if (k == GrandKind.PROCESSION) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!ProcessionWork.available()) continue;
                ItemStack[] packs = new ItemStack[9];
                int[] sizes = { 16,16,32,30,34,16,4,1,1 };
                boolean ok = true;
                for (int i=0;i<sizes.length;i++) {
                    packs[i]=ProcessionWork.stock(i).copy();
                    if (packs[i].getMaxStackSize()<sizes[i]) ok=false;
                    packs[i].stackSize=sizes[i];
                }
                if (!ok) continue;
                ValierRecipes.assembler(ItemContainment.pack(11,1),30,30720,
                    packs[0], packs[1], packs[2], packs[3], packs[4]);
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,30720,
                    ProcessionWork.donor(), ItemContainment.pack(11,1), packs[5], packs[6], packs[7], packs[8], core.copy());
                continue;
            }
            if (k == GrandKind.PRISM) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!PrismWork.available()) continue;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,gregtech.api.enums.TierEU.RECIPE_UIV,
                    PrismWork.donor(),PrismWork.housing(),PrismWork.energy(),PrismWork.inlet(),
                    PrismWork.outlet(),PrismWork.input(),PrismWork.output(),PrismWork.maintenance(),core.copy());
                continue;
            }
            if (k == GrandKind.SOLAR_FACTORY) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!SolarFactoryWork.available()) continue;
                ItemStack[] stock106={ SolarFactoryWork.donor().copy(), SolarFactoryWork.stock(0).copy(), SolarFactoryWork.stock(1).copy(), SolarFactoryWork.stock(2).copy(), SolarFactoryWork.stock(3).copy(), SolarFactoryWork.stock(4).copy(), core.copy() };
                int[] counts106={ 1,1,1,3,1,1,1 };
                boolean valid106=true;
                for(int i=0;i<stock106.length;i++){
                    if(stock106[i].getMaxStackSize()<counts106[i])valid106=false;
                    stock106[i].stackSize=counts106[i];
                }
                if (!valid106) continue;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,gregtech.api.enums.TierEU.RECIPE_HV,(Object[])stock106);
                continue;
            }
            if (k == GrandKind.WYRM) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    SoloCrafting.LATER.add(k);
                    continue;
                }
                if (!WyrmWork.available()) continue;
                ItemStack[] stock107={ WyrmWork.donor().copy(), WyrmWork.housing().copy(), WyrmWork.energy().copy(), WyrmWork.input().copy(), WyrmWork.output().copy(), WyrmWork.inlet().copy(), WyrmWork.outlet().copy(), WyrmWork.maintenance().copy(), core.copy() };
                int[] counts107={ 1,43,1,1,1,1,1,1,1 };
                boolean valid107=true;
                for(int i=0;i<stock107.length;i++){
                    if(stock107[i].getMaxStackSize()<counts107[i])valid107=false;
                    stock107[i].stackSize=counts107[i];
                }
                if (!valid107) continue;
                ValierRecipes.assembler(BlockGrandMachine.item(k,1),60,gregtech.api.enums.TierEU.RECIPE_UEV,(Object[])stock107);
                continue;
            }
            if (k == GrandKind.SCRIPTORIUM) {
                if (!ScriptoriumWork.available()) continue;
                Object[] parts = { ScriptoriumWork.donor(), ScriptoriumWork.stock(0), ScriptoriumWork.stock(1), ScriptoriumWork.stock(2), ScriptoriumWork.stock(3), ScriptoriumWork.stock(4), ScriptoriumWork.stock(5), core };
                ((ItemStack) parts[1]).stackSize = 20;
                ((ItemStack) parts[2]).stackSize = 11;
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, gregtech.api.enums.TierEU.RECIPE_MV, parts);
                continue;
            }
            if (k == GrandKind.METALWORKS || k == GrandKind.SEPARATORIUM || k == GrandKind.MANUFACTORY) { // from our own single blocks
                SoloKind[] of = k == GrandKind.METALWORKS ? new SoloKind[] { SoloKind.BENDER, SoloKind.LATHE, SoloKind.WIREMILL, SoloKind.CUTTER, SoloKind.PRESS, SoloKind.HAMMER, SoloKind.MACERATOR }
                    : k == GrandKind.SEPARATORIUM ? new SoloKind[] { SoloKind.CENTRIFUGE, SoloKind.ELECTROLYZER, SoloKind.MIXER, SoloKind.BATH, SoloKind.ORE_WASHER, SoloKind.AUTOCLAVE, SoloKind.THERMAL }
                    : new SoloKind[] { SoloKind.ASSEMBLER, SoloKind.CANNER, SoloKind.ARC, SoloKind.FURNACE, SoloKind.ALLOY, SoloKind.PLATER };
                Object[] parts = new Object[of.length + 2];
                for (int i = 0; i < of.length; i++) parts[i] = BlockSoloMachine.item(of[i], 1);
                parts[of.length] = ItemList.Hull_HV.get(1);
                parts[of.length + 1] = core;
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, gregtech.api.enums.TierEU.RECIPE_HV, parts);
                continue;
            }
            if (k.ley() && !LeyWork.available() || k == GrandKind.PILLAR && !PillarWork.available() || k == GrandKind.STARFALL && !StarfallWork.available()
                || k == GrandKind.EVERBLOOM && !EverbloomWork.available() || k == GrandKind.MOONSHADE && !MoonshadeWork.available()
                || k == GrandKind.LIBRARIUM && !LibraryWork.available() || k == GrandKind.CHALICE && !ChaliceWork.available() || k == GrandKind.GROVE && !GroveWork.available() || k == GrandKind.OBSERVATORY && !ObservatoryWork.available()) continue;
            if (k == GrandKind.QUANTUM && !QuantumWork.available() || k == GrandKind.ARENA && !ArenaWork.available() || k == GrandKind.DECAY && !DecayWork.available() || k == GrandKind.SMELTERY && !SmelteryWork.available()
                || k == GrandKind.PLASMA && !PlasmaWork.available() || k == GrandKind.COLLIDER && !CollideWork.available() || k == GrandKind.CHIPWORKS && !ChipWork.available() || k == GrandKind.STILLPOINT && !StillWork.available() || k == GrandKind.STARDOCK && !DockWork.available() || k == GrandKind.DAYSTAR && !DaystarWork.available() || k == GrandKind.ECLIPSE && !EclipseWork.available() || k == GrandKind.CROWN && !CrownWork.available()) continue;
            Object[] o = of(k);
            int t = (Integer) o[0];
            if (k == GrandKind.EVERBLOOM) { // the farm and one of each unit it fits
                ValierRecipes.assembler(BlockGrandMachine.item(k, 1), 60, gregtech.api.enums.TierEU.RECIPE_MV, o[1], CropsNHItemList.GrowthAccelerationUnit_MV.get(1L), CropsNHItemList.FertilizerUnit_MV.get(1L),
                    CropsNHItemList.AdvancedHarvestingUnit_MV.get(1L), CropsNHItemList.EnvironmentalEnhancementUnit_MV.get(1L), ItemList.Hull_MV.get(1), core);
                continue;
            }
            if (k == GrandKind.LIBRARIUM) { // two enchanters and our own lectern
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', BlockSoloMachine.item(SoloKind.LECTERN, 1), 'H',
                    SoloCrafting.HULL[t], 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.OBSERVATORY) { // the node transducer, and the stabilizer it stands over
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', ObservatoryWork.second(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.MOONSHADE) { // the witch's distillery and kettle, and the crucible
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', MoonshadeWork.kettle(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.STARFALL) { // the ritual's stone and its crystal
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', StarfallWork.crystal(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.CROWN) { // the forge and its first module
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', CrownWork.second(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.ECLIPSE) { // what grows it and what burns it
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', EclipseWork.second(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.STILLPOINT) { // what stills the fluids and what builds with them
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', StillWork.second(), 'H', SoloCrafting.HULL[t], 'B', brass,
                    'K', core);
                continue;
            }
            if (k == GrandKind.STARDOCK) { // one module of each kind
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', ItemList.SpaceElevatorModulePumpT1, 'H',
                    SoloCrafting.HULL[t], 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.CHIPWORKS) { // the complex and the one module every circuit needs
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M', ItemList.NanoChipModule_AssemblyMatrix, 'H',
                    SoloCrafting.HULL[t], 'B', brass, 'K', core);
                continue;
            }
            if (k == GrandKind.PLASMA) { // from both of GregTech's
                SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THM", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'M',
                    ItemList.Machine_Multi_TranscendentPlasmaMixer, 'H', SoloCrafting.HULL[t], 'B', brass, 'K', core);
                continue;
            }
            SoloCrafting.craft(BlockGrandMachine.item(k, 1), "CXC", "THT", "BKB", 'C', ValierRecipes.circuit(t), 'X', o[1], 'T', o[2], 'H', SoloCrafting.HULL[t], 'B',
                brass, 'K', core);
        }
    }

    private static void hatch(int kind, Object x, boolean in) {
        SoloCrafting.craft(hatch(kind), in ? "X" : "A", in ? "A" : "X", 'X', x, 'A', part(GrandShape.SERVICE, 1));
    }
}
