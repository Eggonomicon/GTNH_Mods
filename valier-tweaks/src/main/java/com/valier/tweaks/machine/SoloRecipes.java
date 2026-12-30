package com.valier.tweaks.machine;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;

/**
 * 2.20.0: the single block machines' recipes: GregTech's own maps, and its rules for them (cleanroom, low gravity). The
 * Packaging Unit's two crafting sets are its packager's with a 2x2 or 3x3 schematic. Only used with GregTech there.
 */
final class SoloRecipes {

    private static final Map<Long, Optional<GTRecipe>> CRAFTS = new HashMap<>();

    private SoloRecipes() {}

    static RecipeMap<?> map(MachineKind any, int mode) {
        if (any instanceof GrandKind) return GrandRecipes.map((GrandKind) any, ((GrandKind) any).stock58(mode));
        SoloKind k = (SoloKind) any;
        switch (k) {
            case BENDER:
                return RecipeMaps.benderRecipes;
            case EXTRUDER:
                return RecipeMaps.extruderRecipes;
            case LATHE:
                return RecipeMaps.latheRecipes;
            case WIREMILL:
                return RecipeMaps.wiremillRecipes;
            case CUTTER:
                return RecipeMaps.cutterRecipes;
            case PRESS:
                return RecipeMaps.formingPressRecipes;
            case THERMAL:
                return RecipeMaps.thermalCentrifugeRecipes;
            case MAGNET:
                return RecipeMaps.electroMagneticSeparatorRecipes;
            case POLARIZER:
                return RecipeMaps.polarizerRecipes;
            case REACTOR:
                return RecipeMaps.chemicalReactorRecipes;
            case ARC:
                return RecipeMaps.arcFurnaceRecipes;
            case RECYCLER:
                return RecipeMaps.recyclerRecipes;
            case ASSEMBLER:
                return RecipeMaps.assemblerRecipes;
            case CIRCUIT:
                return RecipeMaps.circuitAssemblerRecipes;
            case ENGRAVER:
                return RecipeMaps.laserEngraverRecipes;
            case SIFTER:
                return RecipeMaps.sifterRecipes;
            case ORE_WASHER:
                return mode == 1 ? RecipeMaps.simpleWasherRecipes : RecipeMaps.oreWasherRecipes;
            case CANNER:
                return RecipeMaps.cannerRecipes;
            case PACKAGER:
                return RecipeMaps.packagerRecipes;
            case UNPACKAGER:
                return RecipeMaps.unpackagerRecipes;
            case FURNACE:
                return RecipeMaps.furnaceRecipes;
            case MACERATOR:
                return RecipeMaps.maceratorRecipes;
            case COMPRESSOR:
                return RecipeMaps.compressorRecipes;
            case EXTRACTOR:
                return mode == 1 ? RecipeMaps.fluidExtractionRecipes : RecipeMaps.extractorRecipes;
            case MIXER:
                return mode == 1 ? RecipeMaps.mixerRecipes : RecipeMaps.mixerNonCellRecipes;
            case ALLOY:
                return RecipeMaps.alloySmelterRecipes;
            case BATH:
                return RecipeMaps.chemicalBathRecipes;
            case DISTILLERY:
                return RecipeMaps.distilleryRecipes;
            case ELECTROLYZER:
                return mode == 1 ? RecipeMaps.electrolyzerRecipes : RecipeMaps.electrolyzerNonCellRecipes;
            case CENTRIFUGE:
                return mode == 1 ? RecipeMaps.centrifugeRecipes : RecipeMaps.centrifugeNonCellRecipes;
            case HEATER:
                return RecipeMaps.fluidHeaterRecipes;
            case DEHYDRATOR:
                return RecipeMaps.chemicalDehydratorRecipes;
            case COOLER:
                return RecipeMaps.fluidSolidifierRecipes;
            case HAMMER:
                return RecipeMaps.hammerRecipes;
            case PRINTER:
                return RecipeMaps.printerRecipes;
            case FERMENTER:
                return RecipeMaps.fermentingRecipes;
            case BREWER:
                return RecipeMaps.brewingRecipes;
            case FREEZER:
                return RecipeMaps.vacuumFreezerRecipes;
            case IMPLOSION:
                return RecipeMaps.implosionRecipes;
            case PLATER:
                return RecipeMaps.cableRecipes;
            case SALT_PROCESSOR:
                return RecipeMaps.reactorProcessingUnitRecipes;
            case COLD_TRAP:
                return RecipeMaps.coldTrapRecipes;
            case AUTOCLAVE:
                return RecipeMaps.autoclaveRecipes;
            default: // 2.21.0: SoloWork
                return null;
        }
    }

    /** {@code make}: its filter, for those told what to make. */
    static boolean takes(MachineKind k, ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        SoloWork w = SoloWork.of(k);
        if (w != null) return w.takes(make, mode, s);
        if (crafts(k, mode)) return craft(mode, s) != null;
        RecipeMap<?> m = map(k, mode);
        if (m == null) return false;
        if (k == SoloKind.BREWER) return m.containsInput(s) || BrewerWork.reagent(s);
        if (k == SoloKind.PRINTER && SteamRecipes.stick(s)) return true; // what to print
        return alone(k, mode) ? SteamRecipes.known(m, mode, s) : m.containsInput(s);
    }

    static boolean alone(MachineKind k, int mode) {
        return k == SoloKind.RECYCLER || k == SoloKind.FURNACE || k == GrandKind.MANUFACTORY && mode == GrandKind.SMELT || crafts(k, mode);
    }

    static boolean crafts(MachineKind k, int mode) {
        return k == SoloKind.PACKAGER && mode >= 1;
    }

    /** Four or nine of an item in a crafting grid, as GregTech's packager does it with a schematic; null: that makes nothing. */
    static GTRecipe craft(int mode, ItemStack s) {
        if (s == null || s.getItem() == null || s.hasTagCompound()) return null;
        long key = (long) mode << 48 | (long) Item.getIdFromItem(s.getItem()) << 16 | s.getItemDamage() & 0xFFFF;
        Optional<GTRecipe> known = CRAFTS.get(key);
        if (known != null) return known.orElse(null);
        if (CRAFTS.size() > 20_000) CRAFTS.clear();
        ItemStack one = s.copy();
        one.stackSize = 1;
        ItemStack out = mode == 1 ? GTModHandler.getRecipeOutput(one, one, null, one, one) : GTModHandler.getRecipeOutput(one, one, one, one, one, one, one, one, one);
        GTRecipe r = null;
        if (out != null && out.getItem() != null && out.stackSize > 0 && !s.getItem()
            .hasContainerItem(s)) {
            ItemStack in = one.copy();
            in.stackSize = mode == 1 ? 4 : 9;
            r = GTValues.RA.stdBuilder()
                .itemInputs(in)
                .itemOutputs(out.copy())
                .duration(mode == 1 ? 32 : 64)
                .eut(30)
                .build()
                .orElse(null);
        }
        CRAFTS.put(key, Optional.ofNullable(r));
        return r;
    }

    /** Why GregTech's own machine wouldn't run it here (a status of {@link TileSoloMachine}), or 0. */
    static int refuses(TileSoloMachine m, GTRecipe r) {
        if (m.kind() == SoloKind.DEHYDRATOR && m.tier() < 2) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadataOrDefault(GTRecipeConstants.COMPRESSION_TIER, 0) > 0) return TileRecipeMachine.IDLE;
        if (r.mFluidOutputs.length > m.fluidOut.length) return TileSoloMachine.TOO_MANY; // a few by pipe; in cells they fit
        int v = r.mSpecialValue;
        if (GTMod.proxy.mLowGravProcessing && (v == -100 || v == -300) && !MTEBasicMachine.isValidForLowGravity(r, m.getWorldObj().provider.dimensionId))
            return TileSoloMachine.NO_LOW_GRAVITY;
        return (v == -200 || v == -300) && cleanness(m.cleanroom) <= 0 ? TileSoloMachine.NO_CLEANROOM : 0;
    }

    /** How likely each output is to come out whole, of 10,000: in a cleanroom not yet clean, some are lost. */
    static int clean(TileSoloMachine m, GTRecipe r) {
        return r.mSpecialValue == -200 || r.mSpecialValue == -300 ? Math.min(10_000, cleanness(m.cleanroom)) : 10_000;
    }

    static int cleanness(Object room) {
        ICleanroom c = room instanceof ICleanroom ? (ICleanroom) room : null;
        return c != null && c.isValidCleanroom() ? c.getCleanness() : 0;
    }

    static void nei() {
        GrandRecipes.nei();
        for (SoloKind k : SoloKind.ALL) {
            String item = "valiertweaks:" + BlockSoloMachine.name(k.ordinal() / SoloKind.PAGE) + ":" + k.ordinal() % SoloKind.PAGE;
            SoloWork w = SoloWork.latePages(k) == null ? SoloWork.of(k) : null;
            if (SoloWork.latePages(k) != null) for (String p : SoloWork.latePages(k)) SteamRecipes.nei(p, item);
            else if (w != null) for (String p : w.pages()) SteamRecipes.nei(p, item);
            else for (int i = 0; i < Math.max(1, k.modes.length); i++) if ((i == 0 || !crafts(k, i)) && map(k, i) != null)
                SteamRecipes.nei(k == SoloKind.FURNACE ? "smelting" : map(k, i).unlocalizedName, item);
        }
    }
}
