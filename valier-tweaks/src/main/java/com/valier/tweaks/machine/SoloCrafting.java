package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.ItemList;

/**
 * 2.20.0: how the single block machines and their voltage cores are made, about what GregTech's machine of the tier costs
 * and a Runic Brass Core. Only used with GregTech there.
 *
 * <pre>
 * Machine:       X T X   X and T: what it works with (motors, pistons, a saw blade...)
 *                C H C   two basic circuits, an LV machine hull
 *                B K B   brass plates, a Runic Brass Core
 * Voltage Core:  C M C   circuits, motors and pistons of its tier
 *                P H P   a machine hull of its tier
 *                M K M
 * </pre>
 */
final class SoloCrafting {

    /** What couldn't be made (an item missing from GregTech); the self-test wants none. */
    static final List<String> MISSING = new ArrayList<>();

    private SoloCrafting() {}

    static final ItemList[] HULL = { null, ItemList.Hull_LV, ItemList.Hull_MV, ItemList.Hull_HV, ItemList.Hull_EV, ItemList.Hull_IV, ItemList.Hull_LuV,
        ItemList.Hull_ZPM, ItemList.Hull_UV, ItemList.Hull_MAX, ItemList.Hull_UEV, ItemList.Hull_UIV, ItemList.Hull_UMV, ItemList.Hull_UXV },
        MOTOR = { null, ItemList.Electric_Motor_LV, ItemList.Electric_Motor_MV, ItemList.Electric_Motor_HV, ItemList.Electric_Motor_EV, ItemList.Electric_Motor_IV,
            ItemList.Electric_Motor_LuV, ItemList.Electric_Motor_ZPM, ItemList.Electric_Motor_UV, ItemList.Electric_Motor_UHV, ItemList.Electric_Motor_UEV,
            ItemList.Electric_Motor_UIV, ItemList.Electric_Motor_UMV, ItemList.Electric_Motor_UXV },
        PISTON = { null, ItemList.Electric_Piston_LV, ItemList.Electric_Piston_MV, ItemList.Electric_Piston_HV, ItemList.Electric_Piston_EV,
            ItemList.Electric_Piston_IV, ItemList.Electric_Piston_LuV, ItemList.Electric_Piston_ZPM, ItemList.Electric_Piston_UV, ItemList.Electric_Piston_UHV,
            ItemList.Electric_Piston_UEV, ItemList.Electric_Piston_UIV, ItemList.Electric_Piston_UMV, ItemList.Electric_Piston_UXV };

    /** {X, T} of a machine's recipe. */
    private static Object[] works(SoloKind k) {
        Object motor = ItemList.Electric_Motor_LV, piston = ItemList.Electric_Piston_LV, pump = ItemList.Electric_Pump_LV, conveyor = ItemList.Conveyor_Module_LV,
            arm = ItemList.Robot_Arm_LV, emitter = ItemList.Emitter_LV, glass = "blockGlass", coil = "wireGt04Copper";
        switch (k) {
            case SOLAR_BOILER:
                return new Object[] { ItemList.Electric_Pump_LV, ItemList.Machine_Bronze_Boiler_Solar };
            case SOLAR_ADVANCED:
                return new Object[] { ItemList.Electric_Pump_LV, ItemList.Machine_HP_Solar };
            case SOLAR_PANEL:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Machine_ULV_SolarPanel };
            case RAY_OVEN:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Machine_LV_Microwave };
            case DIODE:
                return new Object[] { "wireGt02Copper", bartworks.common.loaders.ItemRegistry.diode2A[0] };
            case WET_TRANSFORMER:
                return new Object[] { ItemList.Electric_Pump_LV, ItemList.WetTransformer_LV_ULV };
            case ITEM_ROUTER:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Automation_Regulator_ULV };
            case RECIPE_FILTER:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Automation_RecipeFilter_ULV };
            case AUTO_CHISEL:
                return new Object[] { ItemList.Electric_Piston_LV, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.GT_Chisel_LV };
            case DRAWER_FRAMER:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Machine_LV_DrawerFramer };
            case NAME_REMOVER:
                return new Object[] { "stickBrass", ItemList.NameRemover };
            case MODIFICATION_TABLE:
                return new Object[] { ItemList.Electric_Piston_LV, ItemList.ModificationTable };
            case AMPLIFAB:
                return new Object[] { ItemList.Electric_Pump_LV, ItemList.Machine_LV_Amplifab };
            case MASSFAB:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Machine_LV_Massfab };
            case CROP_MANAGER:
                return new Object[] { ItemList.Electric_Pump_LV, FarmWork.donor(0) };
            case PROSPECTOR:
                return new Object[] { ItemList.Electric_Piston_LV, ItemList.Machine_LV_Miner };
            case STEAM_TURBINE:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Generator_Steam_Turbine_LV };
            case COMBUSTION:
                return new Object[] { ItemList.Electric_Piston_LV, ItemList.Generator_Diesel_LV };
            case GAS_TURBINE:
                return new Object[] { ItemList.Electric_Motor_LV, ItemList.Generator_Gas_Turbine_LV };
            case SEMIFLUID:
                return new Object[] { ItemList.Electric_Pump_LV, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Generator_SemiFluid_LV };
            case TRANSFORMER:
                return new Object[] { ItemList.Emitter_LV, ItemList.Transformer_LV_ULV };
            case ACCUMULATOR:
                return new Object[] { ItemList.Conveyor_Module_LV, ItemList.Battery_Buffer_2by2_LV };
            case POLLUTION_DETECTOR:
                return new Object[] { ItemList.Sensor_LV, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Pollution_Detector };
            case SCRUBBER:
                return new Object[] { ItemList.Electric_Pump_LV, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Pollution_Cleaner_LV };
            case SIPHON:
                return new Object[] { pump, "rotorBronze" };
            case ROCK_BREAKER:
                return new Object[] { piston, "gemDiamond" };
            case SIFTER:
                return new Object[] { motor, "wireGt02Tin" };
            case ORE_WASHER:
                return new Object[] { pump, "rotorSteel" };
            case BENDER:
                return new Object[] { piston, motor };
            case EXTRUDER:
                return new Object[] { piston, coil };
            case LATHE:
                return new Object[] { motor, "gemDiamond" };
            case WIREMILL:
                return new Object[] { motor, piston };
            case CUTTER:
                return new Object[] { motor, "toolHeadBuzzSawCobaltBrass" };
            case PRESS:
                return new Object[] { piston, piston };
            case THERMAL:
                return new Object[] { motor, coil };
            case MAGNET:
                return new Object[] { conveyor, "stickSteelMagnetic" };
            case POLARIZER:
                return new Object[] { "wireGt02Tin", "stickIronMagnetic" };
            case REACTOR:
                return new Object[] { motor, "rotorTin" };
            case ARC:
                return new Object[] { coil, pump };
            case RECYCLER:
                return new Object[] { piston, "dustGlowstone" };
            case ASSEMBLER:
                return new Object[] { arm, conveyor };
            case CIRCUIT:
                return new Object[] { arm, emitter };
            case ENGRAVER:
                return new Object[] { piston, emitter };
            case CANNER:
                return new Object[] { pump, glass };
            case PACKAGER:
                return new Object[] { arm, "chestWood" };
            case AUTOCLAVE:
                return new Object[] { glass, pump };
            case UNPACKAGER:
                return new Object[] { conveyor, arm };
            case FURNACE:
                return new Object[] { "wireGt02Copper", new ItemStack(Blocks.furnace) };
            case MACERATOR:
                return new Object[] { motor, ItemList.Component_Grinder_Diamond };
            case COMPRESSOR:
                return new Object[] { piston, "plateSteel" };
            case EXTRACTOR:
                return new Object[] { pump, piston };
            case MIXER:
                return new Object[] { "rotorTin", motor };
            case ALLOY:
                return new Object[] { coil, conveyor };
            case BATH:
                return new Object[] { conveyor, pump };
            case DISTILLERY:
                return new Object[] { new ItemStack(Items.blaze_rod), pump };
            case ELECTROLYZER:
                return new Object[] { "wireGt01Gold", glass };
            case CENTRIFUGE:
                return new Object[] { motor, motor };
            case HEATER:
                return new Object[] { coil, glass };
            case COOLER:
                return new Object[] { pump, "chestWood" };
            case HAMMER:
                return new Object[] { piston, new ItemStack(Blocks.anvil) };
            case PRINTER:
                return new Object[] { motor, conveyor };
            case FERMENTER:
                return new Object[] { pump, "treeSapling" };
            case BREWER:
                return new Object[] { pump, new ItemStack(Items.brewing_stand) };
            case ROLLER:
                return new Object[] { motor, "plateSteel" };
            case PLATER:
                return new Object[] { pump, "plateRubber" };
            case MOLDER:
                return new Object[] { piston, ItemList.Shape_Empty };
            case WORKTABLE:
                return new Object[] { arm, new ItemStack(Blocks.crafting_table) };
            case VAT:
                return new Object[] { glass, motor };
            case ALGAE:
                return new Object[] { glass, "treeSapling" };
            case APIARY:
                return new Object[] { conveyor, found("Forestry", "apiculture", 0) };
            case REGULATOR:
                return new Object[] { pump, coil };
            case TRANSPOSER:
                return new Object[] { pump, found("Thaumcraft", "blockJar", 0) };
            case INFUSER: // a pedestal each side of a runic matrix
                return new Object[] { found("Thaumcraft", "blockStoneDevice", 1), found("Thaumcraft", "blockStoneDevice", 2) };
            case ANALYZER:
                return new Object[] { emitter, ItemList.Sensor_LV };
            case REPLICATOR:
                return new Object[] { emitter, ItemList.Field_Generator_LV };
            case FORESTER:
                return new Object[] { found("Forestry", "factory", 1), found("Forestry", "factory2", 0) };
            case SPLICER:
                return new Object[] { found("EnderIO", "blockSliceAndSplice", 0), found("EnderIO", "blockSagMill", 0) };
            case SOUL_VESSEL:
                return new Object[] { emitter, found("EnderIO", "blockSoulBinder", 0) };
            case LECTERN:
                return new Object[] { net.minecraft.init.Blocks.enchanting_table, net.minecraft.init.Blocks.bookshelf };
            case PAINTER:
                return new Object[] { motor, found("EnderIO", "blockPainter", 0) };
            case WARD:
                return new Object[] { emitter, ItemList.MobRep_LV };
            case CHARGER:
                return new Object[] { "wireGt04Tin", "batteryBasic" };
            case STATION:
                return new Object[] { arm, ItemList.Hatch_Maintenance };
            case FREEZER: // GregTech's are multiblocks: their controller goes in, and two of their casings
                return new Object[] { ItemList.Casing_FrostProof, ItemList.Machine_Multi_VacuumFreezer };
            default:
                return new Object[] { ItemList.Casing_SolidSteel, ItemList.Machine_Multi_ImplosionCompressor };
        }
    }

    /** Another mod's block; null without it. */
    private static ItemStack found(String mod, String name, int meta) {
        net.minecraft.item.Item i = GameRegistry.findItem(mod, name);
        return i == null ? null : new ItemStack(i, 1, meta);
    }

    /** An item as recipes want it, or null when it isn't there. */
    private static Object real(Object o) {
        if (o instanceof gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList) {
            gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList item = (gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList) o;
            return item.hasBeenSet() ? item.get(1) : null;
        }
        if (o instanceof ItemList) return ((ItemList) o).hasBeenSet() ? ((ItemList) o).get(1) : null;
        if (o instanceof String) return OreDictionary.getOres((String) o)
            .isEmpty() ? null : o;
        return o;
    }

    /** Rows of the grid, then what each letter is. */
    static void craft(ItemStack out, Object... in) {
        Object[] r = in.clone();
        int rows = 0;
        while (r[rows] instanceof String) rows++;
        for (int i = rows + 1; i < r.length; i += 2) {
            r[i] = real(in[i]);
            if (r[i] == null) {
                MISSING.add(out.getUnlocalizedName() + ": " + in[i]);
                ValierTweaks.LOG.warn("No recipe for {}: {} is missing", out.getUnlocalizedName(), in[i]);
                return;
            }
        }
        GameRegistry.addRecipe(new ShapedOreRecipe(out, r));
    }

    /** Machines whose original isn't there yet. */
    static final java.util.Set<MachineKind> LATER = new java.util.HashSet<>();

    static void register() {
        machines(false);
        ItemStack core = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.CORE);
        for (int t = ItemVoltageCore.MIN; t <= ItemVoltageCore.MAX; t++) craft(new ItemStack(ModBlocks.voltageCore, 1, t), "CMC", "PHP", "MKM", 'C',
            ValierRecipes.circuit(t), 'M', MOTOR[t], 'P', PISTON[t], 'H', HULL[t], 'K', core);
    }

    /** @param late at load complete: only those that had to wait */
    static void machines(boolean late) {
        ItemStack core = new ItemStack(ModBlocks.machinePart, 1, BlockMachinePart.CORE);
        for (SoloKind k : SoloKind.ALL) {
            if (late && !LATER.remove(k)) continue;
            if (k == SoloKind.SEED_GENERATOR || k == SoloKind.CROP_BREEDER
                || k == SoloKind.GENE_EXTRACTOR || k == SoloKind.CROP_SYNTH) {
                if (!FarmWork.available()) continue;
                ItemStack donor = GeneticsWork.donor(k);
                if (donor == null) continue;
                int v = k == SoloKind.SEED_GENERATOR || k == SoloKind.CROP_BREEDER ? 1 : 4;
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', MOTOR[v],
                    'T', donor, 'C', ValierRecipes.circuit(v), 'H', HULL[v], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (PowerRules.fuelled(k)) {
                int v = PowerRules.floor(k);
                Object donor = k == SoloKind.GEOTHERMAL ? gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Geothermal_Engine_EV.get(1L)
                    : k == SoloKind.ROCKET_ENGINE ? gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Rocket_Engine_EV.get(1L)
                    : k == SoloKind.PLASMA_GENERATOR ? ItemList.Generator_Plasma_EV : bartworks.common.loaders.ItemRegistry.acidGens[0];
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', MOTOR[v],
                    'T', donor, 'C', ValierRecipes.circuit(v), 'H', HULL[v], 'B', "plateBrass", 'K', core);
                continue;
            }
            if ((k == SoloKind.AUTO_CHISEL || k == SoloKind.DRAWER_FRAMER) && !FinishWork.available(k)) continue;
            if (PowerRules.vesper(k) != 0) {
                if (!MachineProfile.gregTech() || !MagicConverterWork.available(k)) continue;
                int v = PowerRules.vesper(k);
                ItemStack donor = MagicConverterWork.donor(k);
                if (donor == null) continue;
                craft(BlockSoloMachine.item(k,1),"XTX","CHC","BKB",
                    'X', v == 1 ? ItemList.Emitter_LV : v == 2 ? ItemList.Emitter_MV : ItemList.Emitter_HV,
                    'T',donor,'C',ValierRecipes.circuit(v),'H',HULL[v],'B',"plateBrass",'K',core);
                continue;
            }
            if (k == SoloKind.LOCKER) {
                if (!MachineProfile.gregTech() || !LockerWork.available()) continue;
                SoloCrafting.craft(BlockSoloMachine.item(k,1),"BRB","XLX"," K ",
                    'B',"plateBrass",'R',"ringIron",'X',"plateIron",'L',LockerWork.donor(),'K',core);
                continue;
            }
            if (k == SoloKind.TESSERACT_GENERATOR || k == SoloKind.TESSERACT_TERMINAL) {
                if (!MachineProfile.gregTech() || !TesseractWork.available()) continue;
                ItemStack foldDonor = TesseractWork.donor(k);
                if (foldDonor == null) continue;
                SoloCrafting.craft(BlockSoloMachine.item(k,1),"EDE","CHC","BKB",
                    'E',k == SoloKind.TESSERACT_GENERATOR ? ItemList.Emitter_EV : ItemList.Sensor_EV,
                    'D',foldDonor,'C',ValierRecipes.circuit(4),'H',HULL[4],'B',"plateBrass",'K',core);
                continue;
            }
            if (k == SoloKind.BEAM) {
                if (!MachineProfile.gregTech() || !TransferWork.available()) continue;
                SoloCrafting.craft(BlockSoloMachine.item(k,1),"EDE","CHC","BKB",
                    'E',ItemList.Emitter_HV,'D',TransferWork.donor(),'C',ValierRecipes.circuit(3),
                    'H',HULL[3],'B',"plateBrass",'K',core);
                continue;
            }
            if (PowerRules.isotope(k)) {
                ItemStack donor = IsotopeWork.donor(k);
                if (donor == null) continue;
                int v = IsotopeWork.tier(k);
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', MOTOR[v],
                    'T', donor, 'C', ValierRecipes.circuit(v), 'H', HULL[v], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (TileEngraving.handles(k) && !TileEngraving.available(k)) continue;
            if (SoloKind.salt(k)) {
                if (!MachineProfile.gregTech()) continue;
                if (!late) {
                    LATER.add(k);
                    continue;
                }
                gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList base = k == SoloKind.COLD_TRAP ? gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.ColdTrap_IV : gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.ReactorProcessingUnit_IV;
                if (base.hasBeenSet()) craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB",
                    'X', MOTOR[5], 'T', base.get(1), 'C', ValierRecipes.circuit(5), 'H', HULL[5], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.SEISMIC) {
                if (!TileSurvey.available()) continue;
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', ItemList.Sensor_EV,
                    'T', ItemList.Seismic_Prospector_Adv_EV, 'C', ValierRecipes.circuit(4),
                    'H', HULL[4], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (TileSignal.handles(k)) {
                if (!MachineProfile.gregTech()) continue;
                boolean oath = k == SoloKind.OWNER_DETECTOR;
                if (oath && !tectech.thing.CustomItemList.Machine_OwnerDetector.hasBeenSet()) continue;
                craft(BlockSoloMachine.item(k, 1), "PGP", "RDR", "BKB", 'P', "plateBrass", 'G', "blockGlass", 'R', "dustRedstone", 'D',
                    oath ? tectech.thing.CustomItemList.Machine_OwnerDetector.get(1) : net.minecraft.init.Blocks.redstone_lamp, 'B', net.minecraft.init.Items.comparator, 'K', core);
                continue;
            }
            if (k == SoloKind.ABSORBER || k == SoloKind.LIGHTNING) {
                if (!MachineProfile.gregTech()) continue;
                boolean rod = k == SoloKind.LIGHTNING;
                ItemList item = rod ? ItemList.Machine_HV_LightningRod : ItemList.MagicEnergyAbsorber_LV;
                if (!item.hasBeenSet()) continue;
                int v = rod ? 3 : 1;
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', rod ? ItemList.Emitter_HV : ItemList.Emitter_LV, 'T', item.get(1), 'C',
                    ValierRecipes.circuit(v), 'H', HULL[v], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.BIO_LAB) {
                if (!BioLabWork.available()) {
                    LATER.add(k);
                    continue;
                }
                craft(BlockSoloMachine.item(k,1),"XTX","CHC","BKB",
                    'X',ItemList.Electric_Pump_HV,'T',BioLabWork.donor(),'C',ValierRecipes.circuit(3),
                    'H',HULL[3],'B',"plateBrass",'K',core);
                continue;
            }
            if (k == SoloKind.BUCK) {
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', MOTOR[5],
                    'T', tectech.thing.CustomItemList.Machine_BuckConverter_IV.get(1L),
                    'C', ValierRecipes.circuit(5), 'H', HULL[5], 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.FROST_PARLOUR) {
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', ItemList.Electric_Motor_MV,
                    'T', ItemList.Ice_Cream_Machine, 'C', ValierRecipes.circuit(2), 'H', ItemList.Hull_MV, 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.DEHYDRATOR) {
                craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', ItemList.Electric_Pump_MV,
                    'T', gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.GT_Dehydrator_MV,
                    'C', ValierRecipes.circuit(2), 'H', ItemList.Hull_MV, 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.SKYWELL) {
                craft(BlockSoloMachine.item(k, 1), "PDP", "CEC", "BKB", 'P', "plateCopper",
                    'D', BlockSoloMachine.item(SoloKind.DISTILLERY, 1), 'C', BlockSoloMachine.item(SoloKind.COMPRESSOR, 1),
                    'E', BlockSoloMachine.item(SoloKind.ELECTROLYZER, 1), 'B', "plateBrass", 'K', core);
                continue;
            }
            if (k == SoloKind.CROP_MANAGER && FarmWork.donor(0) == null) continue;
            Object[] w = works(k);
            craft(BlockSoloMachine.item(k, 1), "XTX", "CHC", "BKB", 'X', w[0], 'T', w[1], 'C', ValierRecipes.circuit(1), 'H', ItemList.Hull_LV, 'B', "plateBrass", 'K',
                core);
        }
    }
}
