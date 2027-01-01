package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe;
import gregtech.common.WirelessDataStore;

/**
 * {@code valiertweaks selftest grandmachines} (2.22.0): the large machines in an empty corner of the test world: crafting,
 * every one built, broken and mended facing each way, hatches, GregTech's recipes run whole on each, and the work of those
 * that have their own.
 */
public class GrandSelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-grand".getBytes());
    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = (SelfTest.CX + 80) << 4, bz = (SelfTest.CZ + 50) << 4, x0 = bx + 16, z0 = bz + 16;
    private int y, ticks;

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    public void start() {
        keep();
        y = world.getHeightValue(x0, z0) + 12;
        clear();
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 3);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 20) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        step("crafting", this::crafting);
        step("expansion", this::expansion);
        step("geothermal25", this::geothermal25);
        step("air30", this::air30);
        step("turbines32", this::turbines32);
        step("engines33", this::engines33);
        step("liquid36", this::liquid36);
        step("refinery37", this::refinery37);
        step("bloom39", this::bloom39);
        step("wind40", this::wind40);
        step("precision41", this::precision41);
        step("pile42", this::pile42);
        step("transform44", this::transform44);
        step("fishing45", this::fishing45);
        step("digester47", this::digester47);
        step("chemical48", this::chemical48);
        step("grout51", this::grout51);
        step("prism70", this::prism70);
        step("comet85", this::comet85);
        step("trifold84", this::trifold84);
        step("plasma80", this::plasma80);
        step("gas79", this::gas79);
        step("sc78", this::sc78);
        step("hp77", this::hp77);
        step("steam76", this::steam76);
        step("gas74", this::gas74);
        step("thorium73", this::thorium73);
        step("cascade75", this::cascade75);
        step("refinery71", this::refinery71);
        step("lftr72", this::lftr72);
        step("sparge69", this::sparge69);
        step("oxide66", this::oxide66);
        step("mantle55", this::mantle55);
        step("manual65", this::manual65);
        step("lapotronic82", this::lapotronic82);
        step("active83", this::active83);
        step("ray88", this::ray88);
        step("pond91", this::pond91);
        step("vat92", this::vat92);
        step("deep97", this::deep97);
        step("matter99", this::matter99);
        step("zyngen95", this::zyngen95);
        step("quench93", this::quench93);
        step("parcel94", this::parcel94);
        step("vein96", this::vein96);
        step("cathedral102", this::cathedral102);
        step("prism105", this::prism105);
        step("wyrm107", this::wyrm107);
        step("retort98", this::retort98);
        step("orrery100", this::orrery100);
        step("nano101", this::nano101);
        step("skyfire103", this::skyfire103);
        step("procession104", this::procession104);
        step("aurora106", this::aurora106);
        step("scribe108", this::scribe108);
        step("neutral86", this::neutral86);
        step("ember87", this::ember87);
        step("press90", this::press90);
        step("press89", this::press89);
        step("solar68", this::solar68);
        step("thermal24", this::thermal24);
        step("harmony18", this::harmony18);
        step("starforge17", this::starforge17);
        step("fusion16", this::fusion16);
        step("elevator15", this::elevator15);
        step("orbit14", this::orbit14);
        step("components13", this::components13);
        step("research12", this::research12);
        step("circuits11", this::circuits11);
        step("masschain", this::masschain);
        step("gardens", this::gardens);
        step("orechain", this::orechain);
        step("rainspire", this::rainspire);
        step("power turbines", this::powerTurbines);
        step("thermal gates", this::thermalGates);
        step("kilns", this::kilns);
        step("shapes", this::shapes);
        step("hatches", this::hatches);
        step("recipes", this::recipes);
        step("ions and neutrons", this::tuned);
        step("water", this::water);
        step("beam", this::beam);
        step("air", this::air);
        step("heat", this::heat);
        step("data", this::data);
        step("cleanroom", this::cleanroom);
        step("wells", this::well);
        step("ore", this::ore);
        step("saving", this::saving);
        step("speed", this::speed);
        clear();
        SelfTest.summary();
    }

    private void step(String name, Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] grandmachines threw", t);
            check(false, name + " ran without an exception (" + t + ")");
        }
        clear();
    }

    private void clear() {
        for (int x = bx; x < bx + 34; x++) for (int z = bz; z < bz + 34; z++) for (int h = y - 2; h < y + 14; h++) if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 4, 0, bz - 4, bx + 40, 256, bz + 40))) ((net.minecraft.entity.Entity) o).setDead();
    }

    private TileGrandMachine machine(GrandKind k, int facing) {
        MachineShots.grand(world, x0, y, z0, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) world.getTileEntity(x0, y, z0);
        b.owner = OWNER;
        b.check();
        fresh(b);
        return b;
    }

    private static void fresh(TileGrandMachine b) {
        SoloSelfTest.fresh(b);
        b.own = new NBTTagCompound();
        b.live = null;
    }

    private static int out(TileSoloMachine b, Fluid f) {
        int n = 0;
        for (FluidStack s : b.fluidOut) if (s != null && s.getFluid() == f) n += s.amount;
        return n;
    }

    /** What has to be put in, big amounts too. */
    private static void put(TileSoloMachine b, ItemStack s, int n) {
        for (int i = 0; i < TileSoloMachine.IN && n > 0; i++) if (b.slots[i] == null) {
            b.slots[i] = s.copy();
            n -= b.slots[i].stackSize = Math.min(n, s.getMaxStackSize());
        }
        b.changed = true;
    }

    private static void pour(TileSoloMachine b, FluidStack f, int n) {
        for (int i = 0; i < b.fluidIn.length; i++) if (b.fluidIn[i] == null) {
            b.fluidIn[i] = new FluidStack(f.getFluid(), n);
            break;
        }
        b.changed = true;
    }

    /** Until its job is done. */
    private static boolean finish(TileSoloMachine b) {
        b.updateEntity();
        boolean any = b.job != null || b.finished > 0;
        for (int i = 0; i < 200_000 && b.job != null; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        return any && b.job == null;
    }

    // ---- blocks -------------------------------------------------------------------------------------------------------------

    private void crafting() {
        int machines = 0, parts = 0, hatches = 0;
        String names = "", none = "";
        java.util.Set<String> made = new java.util.HashSet<>();
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            Block b = out == null ? null : Block.getBlockFromItem(out.getItem());
            if (!(b instanceof BlockGrandMachine) && !(b instanceof BlockGrandPart) || !made.add(out.getUnlocalizedName())) continue;
            if (b instanceof BlockGrandMachine) machines++;
            else if (b == ModBlocks.grandHatch) hatches++;
            else parts++;
            if (out.getDisplayName()
                .contains("tile.")) names += out.getDisplayName() + "; ";
            for (Object in : ((net.minecraftforge.oredict.ShapedOreRecipe) o).getInput()) if (in instanceof List && ((List<?>) in).isEmpty()) none += out.getDisplayName() + "; ";
        }
        if (XLTurbineWork.available(GrandKind.XL_GAS)) {
            GrandKind stage = GrandKind.XL_GAS;
            ItemStack built = BlockGrandMachine.item(stage, 1);
            ItemStack[] service = { XLTurbineWork.donor(stage), XLTurbineWork.input(stage),
                XLTurbineWork.muffler(), XLTurbineWork.dynamo(stage), XLTurbineWork.maintenance(), XLTurbineWork.gearbox() };
            int[] count = { 1, 1, 4, 1, 1, 7 };
            int hits = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                hits++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 30720 && r.mInputs.length == 9, "XL_GAS assembly quote");
                for (int i = 0; i < service.length; i++) {
                    int total = 0;
                    for (ItemStack part : r.mInputs) if (part != null && service[i].isItemEqual(part)) total += part.stackSize;
                    check(total == count[i], "XL_GAS service count " + i);
                }
            }
            check(hits == 1, "XL_GAS one counted assembler route");
            if (hits == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (XLTurbineWork.available(GrandKind.XL_PLASMA)) {
            GrandKind stage = GrandKind.XL_PLASMA;
            ItemStack built = BlockGrandMachine.item(stage, 1);
            ItemStack[] service = { XLTurbineWork.donor(stage), XLTurbineWork.input(stage),
                XLTurbineWork.output(stage), XLTurbineWork.dynamo(stage), XLTurbineWork.maintenance(), XLTurbineWork.gearbox() };
            int[] count = { 1, 1, 1, 1, 1, 7 };
            int hits = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                hits++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 122880 && r.mInputs.length == 9, "XL_PLASMA assembly quote");
                for (int i = 0; i < service.length; i++) {
                    int total = 0;
                    for (ItemStack part : r.mInputs) if (part != null && service[i].isItemEqual(part)) total += part.stackSize;
                    check(total == count[i], "XL_PLASMA service count " + i);
                }
            }
            check(hits == 1, "XL_PLASMA one counted assembler route");
            if (hits == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (EmberWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.EXOTHERMIC_HEARTH, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 122880 && r.mInputs.length == 9, "Hearth assembly cost");
                ItemStack[] stock = { EmberWork.donor(), EmberWork.frame(), EmberWork.energy(), EmberWork.maintenance(),
                    EmberWork.muffler(), EmberWork.input(), EmberWork.output() };
                for (int i = 0; i < stock.length; i++) {
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && stock[i].isItemEqual(x)) total += x.stackSize;
                    check(total == (i == 1 ? 56 : 1), "Ember service parts " + i);
                }
            }
            check(matches == 1, "Unique Ember Hearth assembler recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (ElectricImplosionWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.ELECTRIC_IMPLOSION, 1);
            ItemStack[] stock = { ElectricImplosionWork.donor(), ElectricImplosionWork.pipes(),
                ElectricImplosionWork.frames(), ElectricImplosionWork.glass(), ElectricImplosionWork.energy(),
                ElectricImplosionWork.maintenance(), ElectricImplosionWork.input(), ElectricImplosionWork.output(),
                new ItemStack(com.valier.tweaks.ModBlocks.machinePart, 1, BlockMachinePart.CORE) };
            int[] counts = { 1, 10, 2, 22, 1, 1, 1, 1, 1 };
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 491520 && r.mInputs.length == 9 && r.mFluidInputs.length == 1
                    && r.mFluidInputs[0] != null && r.mFluidInputs[0].amount == 288
                    && r.mFluidInputs[0].isFluidEqual(gregtech.api.enums.Materials.Brass.getMolten(288L)),
                    "Containment assembler cost");
                for (int i = 0; i < stock.length; i++) {
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && stock[i].isItemEqual(x)) total += x.stackSize;
                    check(total == counts[i], "Containment assembler item " + i);
                }
            }
            check(matches == 1, "One containment assembler recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (ZyngenWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.ZYNGEN, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 1920 && r.mInputs.length == 9, "Alloy Spire assembly cost");
                ItemStack[] stock = { ZyngenWork.donor(), ZyngenWork.casing(), ZyngenWork.encasement(),
                    ZyngenWork.input(), ZyngenWork.output(), ZyngenWork.energy(), ZyngenWork.muffler(),
                    ZyngenWork.maintenance(), new ItemStack(com.valier.tweaks.ModBlocks.machinePart, 1, BlockMachinePart.CORE) };
                for (int i = 0; i < stock.length; i++) {
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && stock[i].isItemEqual(x)) total += x.stackSize;
                    check(total == (i == 1 ? 12 : i == 2 ? 8 : 1), "Alloy Spire stock " + i);
                }
            }
            check(matches == 1, "Unique Alloy Spire assembler recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (DeepRigWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.DEEP_RIG, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 1966080 && r.mInputs.length == 9, "Eternal Well assembly cost");
                ItemStack[] stock = { DeepRigWork.donor(), DeepRigWork.casing(), DeepRigWork.frames(), DeepRigWork.sheets(),
                    DeepRigWork.input(), DeepRigWork.output(), DeepRigWork.energy(),
                    DeepRigWork.maintenance(), new ItemStack(com.valier.tweaks.ModBlocks.machinePart, 1, BlockMachinePart.CORE) };
                for (int i = 0; i < stock.length; i++) {
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && stock[i].isItemEqual(x)) total += x.stackSize;
                    check(total == (i == 1 || i == 2 ? 38 : i == 3 ? 8 : 1), "Eternal Well stock " + i);
                }
            }
            check(matches == 1, "Unique Eternal Well assembler recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (MatterArrayWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.MASS_ARRAY, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 491520 && r.mInputs.length == 9, "Array assembly");
                ItemStack[] stock = { MatterArrayWork.donor(), MatterArrayWork.energy(), MatterArrayWork.maintenance(),
                    MatterArrayWork.muffler(), MatterArrayWork.input(), MatterArrayWork.output(), MatterArrayWork.inlet(),
                    MatterArrayWork.outlet(), new ItemStack(com.valier.tweaks.ModBlocks.machinePart, 1, BlockMachinePart.CORE) };
                for (ItemStack part : stock) {
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && part.isItemEqual(x)) total += x.stackSize;
                    check(total == 1, "Each Array input exactly once");
                }
            }
            check(matches == 1, "Unique Array recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (OrreryWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.ORRERY, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 491520 && r.mInputs.length == 9, "Orrery assembly");
                for (int i = 0; i <= 8; i++) {
                    ItemStack target = i == 8 ? new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE)
                        : OrreryWork.input(i);
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && target.isItemEqual(x)) total += x.stackSize;
                    check(total == target.stackSize, "Orrery stock " + i);
                }
            }
            check(matches == 1, "Unique Orrery recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (MegaCrackerWork.available()) {
            ItemStack built = BlockGrandMachine.item(GrandKind.MEGA_CRACKER, 1);
            int matches = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                matches++;
                check(r.mOutputs.length == 1 && r.mOutputs[0].stackSize == 1 && r.mDuration == 1200
                    && r.mEUt == 30720 && r.mInputs.length == 7, "Cathedral assembly");
                ItemStack[] stock = { MegaCrackerWork.donor(), MegaCrackerWork.energy(), MegaCrackerWork.maintenance(),
                    MegaCrackerWork.bus(), MegaCrackerWork.inlet(),
                    MegaCrackerWork.outlet(), new ItemStack(com.valier.tweaks.ModBlocks.machinePart, 1, BlockMachinePart.CORE) };
                for (int i=0; i<stock.length; i++) {
                    ItemStack part=stock[i];
                    int total = 0;
                    for (ItemStack x : r.mInputs) if (x != null && part.isItemEqual(x)) total += x.stackSize;
                    check(total == (i==1?3:i==4?2:1), "Cathedral stock "+i);
                }
            }
            check(matches == 1, "Unique Cathedral recipe");
            if (matches == 1 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        if (ProcessionWork.available()) {
            ItemStack controller104 = BlockGrandMachine.item(GrandKind.PROCESSION, 1);
            for (int stage104=0;stage104<2;stage104++) {
                ItemStack built = stage104==0 ? ItemContainment.pack(11,1) : controller104;
                ItemStack[] stock = stage104==0 ?
                    new ItemStack[]{ProcessionWork.stock(0),ProcessionWork.stock(1),ProcessionWork.stock(2),
                        ProcessionWork.stock(3),ProcessionWork.stock(4)} :
                    new ItemStack[]{ProcessionWork.donor(),ItemContainment.pack(11,1),ProcessionWork.stock(5),
                        ProcessionWork.stock(6),ProcessionWork.stock(7),ProcessionWork.stock(8),
                        new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE)};
                int[] counts104=stage104==0 ? new int[]{16,16,32,30,34} : new int[]{1,1,16,4,1,1,1};
                int matches=0;
                for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                    if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !built.isItemEqual(r.mOutputs[0])) continue;
                    matches++;
                    check(r.mOutputs.length==1 && r.mOutputs[0].stackSize==1 && r.mDuration==(stage104+1)*600
                        && r.mEUt==30720 && r.mInputs.length==stock.length && r.mFluidInputs.length==0,"Procession stage "+stage104);
                    for(int i=0;i<stock.length;i++) {
                        int total=0;
                        for(ItemStack x:r.mInputs) if(x!=null && stock[i].isItemEqual(x))total+=x.stackSize;
                        check(total==counts104[i],"Procession hardware "+stage104+"/"+i);
                    }
                }
                check(matches==1,"One Procession assembler route "+stage104);
                if(built.getDisplayName().contains("tile.") || built.getDisplayName().contains("item.valiertweaks.")) names+=built.getDisplayName()+"; ";
            }
            if(made.add(controller104.getUnlocalizedName())) machines++;
        }
        if (PrismWork.available()) {
            ItemStack built=BlockGrandMachine.item(GrandKind.PRISM,1);
            check(GrandKind.at(7,0)==GrandKind.PRISM && GrandKind.at(6,15)==GrandKind.PROCESSION
                && GrandKind.PRISM.ordinal()==112,"Prism page boundary");
            int matches=0;
            for (GTRecipe r:RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if(!r.mEnabled || r.mFakeRecipe || r.mOutputs.length==0 || !built.isItemEqual(r.mOutputs[0]))continue;
                matches++;
                check(r.mOutputs.length==1 && r.mOutputs[0].stackSize==1 && r.mDuration==1200
                    && r.mEUt==gregtech.api.enums.TierEU.RECIPE_UIV && r.mInputs.length==9 && r.mFluidInputs.length==0,
                    "Prism assembly");
                ItemStack[] stock={PrismWork.donor(),PrismWork.housing(),PrismWork.energy(),PrismWork.inlet(),
                    PrismWork.outlet(),PrismWork.input(),PrismWork.output(),PrismWork.maintenance(),
                    new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE)};
                for(int i=0;i<stock.length;i++){
                    int total=0;
                    for(ItemStack x:r.mInputs)if(x!=null && stock[i].isItemEqual(x))total+=x.stackSize;
                    check(total==1,"Prism hardware "+i);
                }
            }
            check(matches==1,"Unique Prism assembly");
            if(matches==1 && made.add(built.getUnlocalizedName()))machines++;
            if(built.getDisplayName().contains("tile."))names+=built.getDisplayName()+"; ";
        }
        if (SolarFactoryWork.available()) {
            ItemStack built=BlockGrandMachine.item(GrandKind.SOLAR_FACTORY,1);
            int matches=0;
            for (GTRecipe r:RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if(!r.mEnabled || r.mFakeRecipe || r.mOutputs.length==0 || !built.isItemEqual(r.mOutputs[0]))continue;
                matches++;
                check(r.mOutputs.length==1 && r.mOutputs[0].stackSize==1 && r.mDuration==1200
                    && r.mEUt==gregtech.api.enums.TierEU.RECIPE_HV && r.mInputs.length==7 && r.mFluidInputs.length==0,
                    "Aurora Atelier assembly");
                ItemStack[] stock={ SolarFactoryWork.donor(), SolarFactoryWork.stock(0), SolarFactoryWork.stock(1), SolarFactoryWork.stock(2), SolarFactoryWork.stock(3), SolarFactoryWork.stock(4), new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE) };
                int[] quantities={ 1,1,1,3,1,1,1 };
                for(int i=0;i<stock.length;i++){
                    int total=0;
                    for(ItemStack x:r.mInputs)if(x!=null && stock[i].isItemEqual(x))total+=x.stackSize;
                    check(total==quantities[i],"Aurora Atelier hardware "+i);
                }
            }
            check(matches==1,"Unique Aurora Atelier assembly");
            if(matches==1 && made.add(built.getUnlocalizedName()))machines++;
            if(built.getDisplayName().contains("tile."))names+=built.getDisplayName()+"; ";
        }
        if (WyrmWork.available()) {
            ItemStack built=BlockGrandMachine.item(GrandKind.WYRM,1);
            int matches=0;
            for (GTRecipe r:RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if(!r.mEnabled || r.mFakeRecipe || r.mOutputs.length==0 || !built.isItemEqual(r.mOutputs[0]))continue;
                matches++;
                check(r.mOutputs.length==1 && r.mOutputs[0].stackSize==1 && r.mDuration==1200
                    && r.mEUt==gregtech.api.enums.TierEU.RECIPE_UEV && r.mInputs.length==9 && r.mFluidInputs.length==0,
                    "Aether Wyrm Spire assembly");
                ItemStack[] stock={ WyrmWork.donor(), WyrmWork.housing(), WyrmWork.energy(), WyrmWork.input(), WyrmWork.output(), WyrmWork.inlet(), WyrmWork.outlet(), WyrmWork.maintenance(), new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE) };
                int[] quantities={ 1,43,1,1,1,1,1,1,1 };
                for(int i=0;i<stock.length;i++){
                    int total=0;
                    for(ItemStack x:r.mInputs)if(x!=null && stock[i].isItemEqual(x))total+=x.stackSize;
                    check(total==quantities[i],"Aether Wyrm Spire hardware "+i);
                }
            }
            check(matches==1,"Unique Aether Wyrm Spire assembly");
            if(matches==1 && made.add(built.getUnlocalizedName()))machines++;
            if(built.getDisplayName().contains("tile."))names+=built.getDisplayName()+"; ";
        }
        if (ScriptoriumWork.available()) {
            ItemStack built=BlockGrandMachine.item(GrandKind.SCRIPTORIUM,1);
            int matches=0;
            for (GTRecipe r:RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if(!r.mEnabled || r.mFakeRecipe || r.mOutputs.length==0 || !built.isItemEqual(r.mOutputs[0]))continue;
                matches++;
                check(r.mOutputs.length==1 && r.mOutputs[0].stackSize==1 && r.mDuration==1200
                    && r.mEUt==gregtech.api.enums.TierEU.RECIPE_MV && r.mInputs.length==8 && r.mFluidInputs.length==0,
                    "Sable Scriptorium assembly");
                ItemStack[] stock={ ScriptoriumWork.donor(), ScriptoriumWork.stock(0), ScriptoriumWork.stock(1), ScriptoriumWork.stock(2), ScriptoriumWork.stock(3), ScriptoriumWork.stock(4), ScriptoriumWork.stock(5), new ItemStack(com.valier.tweaks.ModBlocks.machinePart,1,BlockMachinePart.CORE) };
                int[] quantities={ 1,20,11,1,1,1,1,1 };
                for(int i=0;i<stock.length;i++){
                    int total=0;
                    for(ItemStack x:r.mInputs)if(x!=null && stock[i].isItemEqual(x))total+=x.stackSize;
                    check(total==quantities[i],"Sable Scriptorium hardware "+i);
                }
            }
            check(matches==1,"Unique Sable Scriptorium assembly");
            if(matches==1 && made.add(built.getUnlocalizedName()))machines++;
            if(built.getDisplayName().contains("tile."))names+=built.getDisplayName()+"; ";
        }
        for (GrandKind hall : new GrandKind[] { GrandKind.METALWORKS, GrandKind.SEPARATORIUM, GrandKind.MANUFACTORY, GrandKind.EVERBLOOM }) {
            ItemStack built = BlockGrandMachine.item(hall, 1);
            int ways = 0;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe && r.mOutputs.length == 1 && built.isItemEqual(r.mOutputs[0])
                && r == RecipeMaps.assemblerRecipes.findRecipeQuery().items(r.mInputs).fluids(r.mFluidInputs).voltage(512).find()) ways++;
            check(ways == 1, hall.title() + ": one assembler recipe, and the assembler finds it (" + ways + ")");
            if (ways > 0 && made.add(built.getUnlocalizedName())) machines++;
            if (built.getDisplayName().contains("tile.")) names += built.getDisplayName() + "; ";
        }
        ItemStack crucible = BlockGrandMachine.item(GrandKind.ALLOY_CRUCIBLE, 1);
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || !crucible.isItemEqual(r.mOutputs[0])) continue;
            boolean bank = false;
            for (ItemStack s : r.mInputs) if (s != null && s.stackSize == 16
                && s.isItemEqual(gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_Coil_BlastSmelter.get(1))) bank = true;
            if (bank && made.add(crucible.getUnlocalizedName())) machines++;
            if (crucible.getDisplayName().contains("tile.")) names += crucible.getDisplayName() + "; ";
        }
        check(com.valier.tweaks.ValierRecipes.failed.isEmpty(), "every assembler recipe of ours could be added (left out " + com.valier.tweaks.ValierRecipes.failed + ")");
        check(SoloCrafting.MISSING.isEmpty() && machines == GrandKind.ALL.length - (MachineProfile.patterns() ? 0 : 1) - (OrbitalWork.available() ? 0 : 1) - (ElevatorWork.available() ? 0 : 1) - (StarForgeWork.available() ? 0 : 1) - (HarmonyWork.available() ? 0 : 1) - (ManualWork.available() ? 0 : 1) - (OxideWork.available() ? 0 : 1) - (SolarTowerWork.available() ? 0 : 1) - (SpargeWork.available() ? 0 : 1) - (NuclearSaltWork.available() ? 0 : 1) - (FuelProcessingWork.available() ? 0 : 1) - (LFTRWork.available() ? 0 : 1) - (ThoriumWork.available() ? 0 : 1) - (GasCooledWork.available() ? 0 : 1) - (CascadeWork.available() ? 0 : 1) - (XLTurbineWork.available() ? 0 : 1) - (XLTurbineWork.available(GrandKind.XL_HP) ? 0 : 1) - (XLTurbineWork.available(GrandKind.XL_SC) ? 0 : 1) - (XLTurbineWork.available(GrandKind.XL_GAS) ? 0 : 1) - (XLTurbineWork.available(GrandKind.XL_PLASMA) ? 0 : 1) - (LapotronicWork.available() ? 0 : 1) - (ActiveWork.available() ? 0 : 1) - (UniversalWork.available() ? 0 : 1) - (RocketWork.available() ? 0 : 1) - (NeutralWork.available() ? 0 : 1) - (EmberWork.available() ? 0 : 1) - (RayVaultWork.available() ? 0 : 1) - (ImplosionWork.available() ? 0 : 1) - (ElectricImplosionWork.available() ? 0 : 1) - (PondWork.available() ? 0 : 1) - (VatWork.available() ? 0 : 1) - (QuenchWork.available() ? 0 : 1) - (PackWork.available() ? 0 : 1) - (ZyngenWork.available() ? 0 : 1) - (VoidWork.available() ? 0 : 1) - (DeepRigWork.available() ? 0 : 1) - (VacuumWork.available() ? 0 : 1) - (MatterArrayWork.available() ? 0 : 1) - (OrreryWork.available() ? 0 : 1) - (NanoWork.available() ? 0 : 1) - (MegaCrackerWork.available() ? 0 : 1) - (MegaAlloyWork.available() ? 0 : 1) - (ProcessionWork.available() ? 0 : 1) - (PrismWork.available() ? 0 : 1) - (SolarFactoryWork.available() ? 0 : 1) - (WyrmWork.available() ? 0 : 1) - (ScriptoriumWork.available() ? 0 : 1) && parts == GrandShape.KINDS && hatches == BlockGrandPart.HATCHES.length && names.isEmpty() && none.isEmpty(),
            "every controller, block and hatch can be crafted (" + machines + ", " + parts + ", " + hatches + "; missing " + SoloCrafting.MISSING + "; no name " + names + "; with a part nothing is " + none + ")");
    }

    private void expansion() {
        for (GrandKind k : new GrandKind[] { GrandKind.BASIN, GrandKind.FRACTIONATOR }) for (int f = 2; f <= 5; f++) {
            TileGrandMachine b = machine(k, f);
            SoloSelfTest.tier(b, 3);
            GrandShape s = k.shape;
            int base = k.each * 4;
            boolean ok = b.length == s.min() && b.parallel() == base;
            for (int l = s.min() + 1; l <= s.max(); l++) {
                int[] last = null;
                int kind = -1;
                for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < l; d++) for (int a = s.low(); a <= s.high(); a++) {
                    int p = s.part(a, h, d, l);
                    if (p < 0 || s.part(a, h, d, l - 1) >= 0) continue;
                    last = Shape.offset(f, a, h, d);
                    kind = p;
                    world.setBlock(x0 + last[0], y + last[1], z0 + last[2], ModBlocks.grandPart, p, 3);
                }
                b.check();
                ok &= b.length == l && b.parallel() == base + (l - s.min()) * (base / 4);
                if (last == null) { ok = false; break; }
                world.setBlockToAir(x0 + last[0], y + last[1], z0 + last[2]);
                b.check();
                ok &= b.length == l - 1;
                world.setBlock(x0 + last[0], y + last[1], z0 + last[2], ModBlocks.grandPart, kind, 3);
                b.check();
                ok &= b.length == l;
            }
            check(ok, k.title + " facing " + f + " keeps the old core and steps through both additions");
            clear();
        }
    }

    private void geothermal25() {
        TileGrandMachine m = machine(GrandKind.THERMAL_BOILER,3);
        SoloSelfTest.tier(m,4);
        check(GrandWork.of(m.kind()) instanceof ThermalBoilerWork && m.parallel()==1, "brimstone worker");
        check(m.pulls() && m.room()==0 && m.fluidCap()>=400000, "brimstone filter and fluid service");
    }

    private void air30() {
        GrandKind k=GrandKind.AIR_FILTER;
        TileGrandMachine m=machine(k,3);
        check(GrandWork.of(k) instanceof AirWork && m.parallel()==1 && !k.wet(), "dry air filter");
        check(m.length==3 && k.shape.width()==3 && k.shape.top()==4, "sanctum shell");
        check(AirWork.donor(1)!=null && AirWork.donor(2)!=null && AirWork.donor(3)!=null, "three filter grades");
    }

    private void turbines32() {
        for (GrandKind k : new GrandKind[]{GrandKind.HP_TURBINE,GrandKind.SC_TURBINE,GrandKind.PLASMA_TURBINE}) {
            TileGrandMachine b = machine(k,2);
            check(TurbineWork.donor(k)!=null && GrandWork.of(k) instanceof TurbineWork, "turbine dispatch");
            check(b.length==6 && b.parallel()==1 && k.shape.width()==3, "3 x 3 x 6");
            check(PowerRules.output(k,0,2,2) && PowerRules.packets(k,0,false)==16 && !PowerRules.input(k,0,2,3), "front EU only");
            check(ArcaneDrive.minimum(k)==TurbineWork.tier(k) && k.modes().length==2, "gate and fit");
            clear();
        }
    }

    private void engines33() {
        for (GrandKind k : new GrandKind[]{GrandKind.LARGE_ENGINE,GrandKind.EXTREME_ENGINE,GrandKind.SEMI_BURNER}) {
            TileGrandMachine b=machine(k,3);
            int depth=k==GrandKind.EXTREME_ENGINE?10:k==GrandKind.LARGE_ENGINE?8:4;
            check(EngineWork.available(k) && GrandWork.of(k) instanceof EngineWork, "engine installed");
            check(b.length==depth && !b.pulls() && b.parallel()==1, "engine dimensions and reserved slots");
            SoloSelfTest.tier(b,8);
            check(b.volts()==524288 && b.euCap()==32768.0*b.volts(), "the core's voltage, and room for 32,768 packets");
            check(b.valid(0,EngineWork.donor(k)) && b.valid(2,EngineWork.donor(k)) && !b.valid(3,EngineWork.donor(k)) && !b.valid(0,new ItemStack(net.minecraft.init.Items.stick)), "three places for more engines");
            if (depth==10) {
                net.minecraft.nbt.NBTTagCompound t=new net.minecraft.nbt.NBTTagCompound();
                b.writeToNBT(t);
                TileGrandMachine restored=new TileGrandMachine();
                restored.readFromNBT(t);
                check(restored.length==10 && restored.checkIn==1, "deep controller reload");
            }
            clear();
        }
    }

    private void liquid36() {
        GrandKind k=GrandKind.LARGE_REACTOR;
        TileGrandMachine m=machine(k,3);
        check(m.length==7 && !m.pulls() && m.parallel()==1 && k.shape.top()==11, "liquid reactor shell");
        check(LargeReactorWork.available() && GrandWork.of(k) instanceof LargeReactorWork, "liquid reactor donor");
        SoloSelfTest.tier(m,8);
        check(m.volts()==524288L && PowerRules.packets(k,0,false)==16
            && !m.inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection.UP) && !m.valid(0,LargeReactorWork.donor()),"UV front power only");
        check(ItemContainment.pack(0,3).getMaxStackSize()>=3 && !ItemContainment.pack(0,1).isItemEqual(ItemContainment.pack(1,1)),"reactor hardware");
        clear();
    }

    private void refinery37() {
        GrandKind k=GrandKind.NAQUADAH_REFINERY;
        TileGrandMachine m=machine(k,3);
        check(m.length==9 && !m.pulls() && k.shape.top()==9, "refinery frame");
        check(RefineryWork.available() && GrandWork.of(k) instanceof RefineryWork, "refinery donor");
        SoloSelfTest.tier(m,9);
        check(m.volts()==2097152L && !m.valid(7,RefineryWork.donor()) && !m.valid(8,RefineryWork.donor()), "reserved coils");
        check(!ItemContainment.pack(4,1).isItemEqual(ItemContainment.pack(3,1)), "UHV hardware");
        // Mk III plain and at x4, and Mk IV that needs better coils
        String s = "";
        net.minecraft.block.Block[] coils = { goodgenerator.loader.Loaders.FRF_Coil_1, goodgenerator.loader.Loaders.FRF_Coil_2, goodgenerator.loader.Loaders.FRF_Coil_3, goodgenerator.loader.Loaders.FRF_Coil_4 };
        int tried = 0;
        for (GTRecipe r : goodgenerator.api.recipe.GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes.getAllRecipes()) for (int level = 0; level < 4; level += 3) {
            if (!r.mEnabled || r.mFakeRecipe) continue;
            tried++;
            SoloSelfTest.fresh(m);
            SoloSelfTest.tier(m, 12);
            for (int i = 0; i < r.mInputs.length; i++) m.slots[i] = r.mInputs[i].copy();
            for (int i = 0; i < r.mFluidInputs.length; i++) m.fluidIn[i] = r.mFluidInputs[i].copy();
            FluidStack out = r.mFluidOutputs[0];
            String name = out.getFluid().getName() + " " + out.amount;
            m.overclock = level;
            m.charge = 100_000;
            if (r.mSpecialValue > 1) { // weaker coils won't do
                m.slots[7] = new ItemStack(coils[r.mSpecialValue - 2], 64);
                m.slots[8] = new ItemStack(coils[r.mSpecialValue - 2], 8);
                m.changed = true;
                for (int i = 0; i < 3; i++) m.updateEntity();
                if (m.job != null) s += name + " runs on weaker coils; ";
            }
            m.slots[7] = new ItemStack(coils[r.mSpecialValue - 1], 64);
            m.slots[8] = new ItemStack(coils[r.mSpecialValue - 1], 8);
            m.changed = true;
            double paid = 0;
            int ticks = 0;
            while (m.fluidOut[0] == null && ticks < 1000) {
                m.eu = m.euCap();
                m.updateEntity();
                paid += m.euCap() - m.eu;
                ticks++;
            }
            double theirs = (double) r.mEUt * r.mDuration;
            SelfTest.log(String.format("RIVAL Astral Fractionator %s at x%d: %d ticks, %,.0f EU; GregTech's %d and %,.0f", name, level + 1, ticks, paid, r.mDuration, theirs));
            boolean left = m.slots[7] != null && m.slots[7].stackSize == 64 && m.slots[8] != null && m.slots[8].stackSize == 8;
            for (int i = 0; i < 7; i++) left &= m.slots[i] == null;
            if (m.fluidOut[0] == null || !m.fluidOut[0].isFluidStackIdentical(out) || !left || paid > theirs * .56 || ticks > Math.max(4, r.mDuration * .5 / (level + 1) + 4))
                s += name + " x" + (level + 1) + ": " + m.fluidOut[0] + " in " + ticks + " for " + (long) paid + " of " + (long) theirs + ", " + left + ", stands at " + m.status + "; ";
        }
        check(tried > 8 && s.isEmpty(), "Astral Fractionator: all " + tried / 2 + " fuels in half the time for half the EU, in a quarter of that at x4, with the right coils, which stay (" + s + ")");
        clear();
    }

    private void bloom39() {
        GrandKind k=GrandKind.BIO_CHAMBER;
        TileGrandMachine m=machine(k,3);
        check(m.length==9 && !m.pulls() && k.shape.top()==7, "bloom frame");
        check(BioChamberWork.available() && GrandWork.of(k) instanceof BioChamberWork, "bloom donor");
        check(!m.wantsCharge(1) && m.euCap()==0 && !m.valid(0,BioChamberWork.donor()), "passive PCB companion");
        clear();
    }

    private void wind40() {
        GrandKind k=GrandKind.WINDMILL;
        TileGrandMachine m=machine(k,3);
        check(m.length==5 && !m.pulls() && k.shape.part(0,8,0,5)==-2, "manual windmill hub socket");
        check(WindWork.available() && GrandWork.of(k) instanceof WindWork, "windmill donor");
        check(m.tier()==1 && m.euCap()==0 && !m.valid(1,WindWork.donor()), "fixed kinetic input");
        clear();
    }

    private void precision41() {
        GrandKind k=GrandKind.PRECISE;
        TileGrandMachine b=machine(k,3);
        check(b.length==5 && k.shape.top()==5 && k.shape.width()==9,"precision frame");
        check(PreciseWork.available() && GrandWork.of(k) instanceof PreciseWork, "precision donor");
        check(k.shape.part(0,1,2,5)==-2 && k.shape.part(0,5,2,5)==GrandShape.SPINDLE,"precision sockets");
        SoloSelfTest.tier(b,5);
        check(b.volts()==8192 && b.parallel()==1,"precision single lane");
        clear();
    }

    private void pile42() {
        GrandKind k=GrandKind.PILE;
        TileGrandMachine m=machine(k,3);
        check(m.length==5 && !m.pulls() && k.shape.top()==5, "sealed kiln");
        check(PileWork.available() && GrandWork.of(k) instanceof PileWork, "retort donor");
        check(m.tier()==1 && m.euCap()==0 && m.parallel()==576, "sealed kiln energy and capacity");
        clear();
    }

    private void transform44() {
        GrandKind k=GrandKind.TRANSFORM;
        TileGrandMachine b=machine(k,3);
        check(b.length==7 && k.shape.top()==9 && k.shape.width()==7,"transform frame");
        check(TransformWork.available() && GrandWork.of(k) instanceof TransformWork, "transform donor");
        check(k.shape.part(0,3,1,7)==-2 && k.shape.part(0,5,3,7)==GrandShape.SPINDLE,"transform sockets");
        SoloSelfTest.tier(b,6);
        check(b.volts()==32768 && b.parallel()==1,"transform single lane");
        clear();
    }

    private void fishing45() {
        GrandKind k=GrandKind.FISHING;
        TileGrandMachine b=machine(k,3);
        check(b.length==9 && k.shape.top()==4 && k.shape.width()==9,"fishery frame");
        check(FishingWork.available() && GrandWork.of(k) instanceof FishingWork, "fishery donor");
        check(k.shape.part(0,2,1,9)==-2 && k.shape.part(0,4,2,9)==GrandShape.SPINDLE,"fishery sockets");
        SoloSelfTest.tier(b,1);
        check(!b.pulls() && b.volts()==32 && b.parallel()==4,"fishery four casts");
        clear();
    }

    private void digester47() {
        GrandKind k=GrandKind.DIGESTER;
        TileGrandMachine b=machine(k,3);
        check(b.length==7 && k.shape.top()==4 && k.shape.width()==7,"digester frame");
        check(DigesterWork.available() && GrandWork.of(k) instanceof DigesterWork, "digester donor");
        check(k.shape.part(0,2,0,7)==-2 && k.shape.part(0,1,3,7)==GrandShape.SPINDLE,"digester sockets");
        SoloSelfTest.tier(b,5);
        check(b.volts()==8192 && b.parallel()==1,"digester single lane");
        clear();
    }

    private void chemical48() {
        GrandKind k=GrandKind.CHEMICAL;
        TileGrandMachine b=machine(k,3);
        check(b.length==7 && k.shape.top()==7 && k.shape.width()==7,"chemical frame");
        check(ChemicalWork.available() && GrandWork.of(k) instanceof ChemicalWork, "chemical donor");
        check(k.shape.part(0,2,3,7)==-2 && k.shape.part(0,1,3,7)==-2,"chemical sockets");
        SoloSelfTest.tier(b,2);
        check(!b.pulls() && b.volts()==128 && b.parallel()>=1,"chemical manual catalyst");
        clear();
    }

    private void grout51() {
        GrandKind k=GrandKind.BACKFILL;
        TileGrandMachine b=machine(k,3);
        check(b.length==3 && k.shape.width()==3 && k.shape.top()==7,"grout frame");
        check(GrandWork.of(k) instanceof BackfillWork, "grout dispatch");
        check(k.shape.part(0,2,1,3)==3 && k.shape.part(0,7,1,3)==3,"grout spindle");
        SoloSelfTest.tier(b,2);
        check(!b.pulls() && b.volts()==128 && b.parallel()==1,"grout at MV");
        clear();
    }

    private void lapotronic82() {
        GrandKind k = GrandKind.LAPOTRONIC;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 4);
        b.checkIn = 0;
        LapotronicWork.formed(b);
        check(GrandWork.of(k) instanceof LapotronicWork && LapotronicWork.available()
            && LapotronicWork.donor().getItemDamage() == 13106, "genuine Lapotronic controller");
        check(b.length == 5 && k.shape.top() == 8 && k.shape.max() == 9 && !b.pulls(), "5-wide bank for 1 to 5 cell levels");
        b.slots[0] = new ItemStack(kekztech.common.Blocks.lscLapotronicEnergyUnit, 46, 0);
        b.slots[1] = new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(), 41, 0);
        b.slots[3] = new ItemStack(kekztech.common.Blocks.lscLapotronicEnergyUnit, 9, 7);
        b.slots[4] = gregtech.api.enums.ItemList.Hatch_Energy_EV.get(1L);
        b.slots[5] = gregtech.api.enums.ItemList.Hatch_Dynamo_EV.get(1L);
        check(b.euCap() == 540_000_000L && b.amps() == 16 && b.outputsEnergyTo(ForgeDirection.getOrientation(b.facing))
            && !b.inputEnergyFrom(ForgeDirection.getOrientation(b.facing)), "EV bank, native cells and directional limits");
        b.slots[3].stackSize = 8;
        check(b.euCap() == 0, "a missing cell blocks the bank");
        b.slots[3].stackSize = 9;
        check(b.euCap() == 540_000_000L && !b.valid(6, b.slots[3]), "stock recovery and spare slots");
    }

    private void active83() {
        GrandKind k = GrandKind.ACTIVE_TRANSFORMER;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        ActiveWork.formed(b);
        check(GrandWork.of(k) instanceof ActiveWork && ActiveWork.available()
            && ActiveWork.donor().getItemDamage() == 15300 && ActiveWork.coil().getItemDamage() == 15,
            "native transformer and coil");
        check(b.length == 3 && k.shape.top() == 3 && !b.pulls(), "switchyard dimensions");
        b.slots[0] = tectech.thing.CustomItemList.eM_Power.get(22L);
        b.slots[1] = gregtech.api.enums.ItemList.Hatch_Energy_LuV.get(1L);
        b.slots[2] = gregtech.api.enums.ItemList.Hatch_Dynamo_EV.get(1L);
        b.slots[3] = gregtech.api.enums.ItemList.Hatch_Dynamo_IV.get(1L);
        check(b.euCap() == 262_144L && b.amps() == 2 && !b.inputEnergyFrom(ForgeDirection.NORTH)
            && b.injectEnergyUnits(ForgeDirection.NORTH, 32, 1) == 0, "LuV input and two mixed-grade outputs on service ports only");
        b.slots[0].stackSize = 21;
        check(b.euCap() == 0 && !b.valid(4, b.slots[1]), "required casing reserve and blank slots");
        check(ActiveWork.cost(524288, 4) == 2097194L, "native loss per output");
    }

    private void ray88() {
        GrandKind k = GrandKind.MICROWAVE_GRINDER;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 3);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof RayVaultWork && RayVaultWork.available()
            && RayVaultWork.donor().getItemDamage() == 15312, "native Microwave Grinder");
        check(b.length == 5 && k.shape.width() == 5 && k.shape.top()==4 && b.ampsWanted(512) == 1
            && b.euCap()>=3200 && !b.pulls() && b.amps()==1, "Ray Vault chamber and HV input");
        ItemStack tray = new ItemStack(net.minecraft.init.Items.potato, 8);
        check(b.valid(0,tray) && !b.valid(8,tray) && b.valid(7,RayVaultWork.casing())
            && b.valid(8,RayVaultWork.casing()), "microwave and casing slot roles");
        tray.setTagCompound(new NBTTagCompound());
        check(!b.valid(0,tray), "tagged loads stay out");
    }

    private void pond91() {
        GrandKind k = GrandKind.ALGAE_POND;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 2);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof PondWork && PondWork.available()
            && PondWork.donor().getItemDamage() == 15545, "native algae farm and stock");
        check(b.length == 5 && k.shape.width() == 5 && k.shape.top()==3 && b.ampsWanted(128)==0
            && !b.pulls() && b.amps()==1, "Basin and unpowered tray");
        for (int i=4;i<7;i++) check(b.valid(i,PondWork.stock(i)), "pond stock "+i);
        b.slots[8]=PondWork.stock(8);
        check(b.ampsWanted(128)==1 && b.ampsWanted(512)==0 && b.valid(0,PondWork.compost())
            && !b.valid(7,PondWork.compost()), "one MV input and compost slot roles");
        int spaces=0;
        for (int d=1;d<=3;d++) for (int h=2;h<=3;h++) for (int a=-1;a<=1;a++)
            if (k.shape.part(a,h,d,5)==-2) spaces++;
        check(spaces==18 && !PondWork.water(b), "an empty open well cannot run");
    }

    private void vat92() {
        GrandKind k = GrandKind.CULTURE_VAT;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 3);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof VatWork && VatWork.available() && VatWork.donor().getItemDamage()==12712,
            "native vat and stock");
        check(b.length==5 && k.shape.width()==5 && k.shape.top()==4 && b.ampsWanted(512)==0
            && !b.pulls() && b.amps()==1, "Cistern and unpowered tray");
        check(b.valid(5,VatWork.stock(5)) && b.valid(7,VatWork.stock(7)), "casing and output port");
        b.slots[8]=VatWork.stock(8);
        check(b.ampsWanted(512)==1 && b.ampsWanted(2048)==0 && VatWork.multiplier(0,64000,1000)==1001
            && VatWork.multiplier(32000,64000,1000)==1001, "HV, and the full rate with any outlet");
    }

    private void deep97() {
        GrandKind k=GrandKind.DEEP_RIG;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,9);
        check(DeepRigWork.available() && DeepRigWork.donor().getItemDamage()==15567
            && GrandWork.of(k) instanceof DeepRigWork,"research donor and UHV fittings");
        check(m.length==9 && k.shape.width()==9 && k.shape.top()==14 && !k.wet()
            && m.fluidOut.length==12 && m.fluidCap()==32_768_000 && !m.pulls(),"deep rig and outlet count");
        check(m.valid(0,DeepRigWork.casing()) && m.valid(2,DeepRigWork.iridium()) && m.valid(3,DeepRigWork.computer())
            && m.valid(4,DeepRigWork.pipe()) && !m.valid(5,DeepRigWork.pipe())
            && m.wants(DeepRigWork.pipe())==0,"retained drilling stock");
        check(DeepRigWork.price(9)==33030144L && DeepRigWork.price(13)==8455716864L
            && DeepRigWork.parallel(9)==1 && DeepRigWork.parallel(13)==9
            && DeepRigWork.range(0)==8 && DeepRigWork.range(3)==1,"pulse arithmetic");
        FluidStack f=new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER,1);
        FluidStack[] plan=DeepRigWork.plan(m,f,32_768_001L);
        check(plan!=null && plan[0].amount==32_768_000 && plan[1].amount==1 && m.fluidOut[0]==null
            && DeepRigWork.plan(m,f,393_216_001L)==null,"multi-tank proof and output refusal");
    }

    private void matter99() {
        GrandKind k=GrandKind.MASS_ARRAY;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,5);
        m.checkIn=0;
        m.mode=m.overclock=0;
        m.circuit=2;
        check(k.wet() && m.length==5 && k.shape.width()==5 && k.shape.top()==4 && !m.pulls()
            && GrandWork.of(k) instanceof MatterArrayWork && MatterArrayWork.donor().getItemDamage()==799,
            "Matter array shape and native CPU");
        m.slots[6]=MatterArrayWork.casing();m.slots[6].stackSize=41;
        m.slots[7]=MatterArrayWork.containment();m.slots[7].stackSize=24;
        m.slots[8]=MatterArrayWork.coil();m.slots[8].stackSize=9;
        check(m.parallel()==40 && !m.valid(0,m.slots[6]) && m.valid(8,m.slots[8])
            && SteamRecipes.start(m)==null,"retained fittings and no amplifier fallback");
        m.fluidIn[0]=gregtech.api.enums.Materials.UUAmplifier.getFluid(80);
        m.job=SteamRecipes.start(m);
        check(m.job!=null && m.job.parallel==5 && m.job.fluid[0].amount==16 && m.fluidIn[0]==null,
            "five IV lanes, 80 mB amplifier reserved");
        m.eu=13824;
        m.clock++;
        if (m.job!=null) check(!MatterArrayWork.step(m) && m.job.extra.getLong("PressProgress89")==10
            && m.eu==0 && m.slots[8].stackSize==9,"first powered tick and retained generation coils");
    }

    private void zyngen95() {
        GrandKind k=GrandKind.ZYNGEN;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,4);
        m.checkIn=0;
        m.circuit=m.overclock=0;
        m.eu=1350;
        check(GrandWork.of(k) instanceof ZyngenWork && ZyngenWork.available()
            && ZyngenWork.donor().getItemDamage()==31023,"Zyngen and EV service parts");
        check(m.length==3 && k.shape.width()==3 && k.shape.top()==5 && !k.wet() && !m.pulls(),"alloy tower");
        m.slots[0]=gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.ingot,
            gregtech.api.enums.Materials.Copper,3L);
        m.slots[4]=gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.ingot,
            gregtech.api.enums.Materials.Tin,1L);
        ItemStack result=gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.ingot,
            gregtech.api.enums.Materials.Bronze,4L);
        ItemStack coil=ItemList.Casing_Coil_Cupronickel.get(16L);
        check(m.valid(8,coil) && !m.valid(8,m.slots[0]) && !m.valid(1,coil),"heating socket");
        m.slots[8]=coil;
        check(m.parallel()==4 && SteamRecipes.start(m)==null,"four lanes, isolated buses");
        m.slots[5]=m.slots[0];
        m.slots[0]=null;
        m.changed=true;
        m.clock++;m.work();
        check((m.job!=null ? m.eu==675 : m.finished==1 && m.eu==0) && m.slots[4]==null && m.slots[5]==null,"first alloy tick ("+m.eu+" EU left, status "+m.status+"/"+m.why+", "+m.slots[4]+" "+m.slots[5]+", "+ZyngenWork.ofPress(k).ready(m)+")");
        m.clock++;m.work();
        check(m.finished==1 && m.eu==0 && m.slots[8].stackSize==16 && m.slots[9]!=null
            && m.slots[9].stackSize==4 && result.isItemEqual(m.slots[9]), "four bronze for 1350 EU");
    }

    private void quench93() {
        GrandKind k=GrandKind.QUENCH;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,4);
        check(GrandWork.of(k) instanceof QuenchWork && QuenchWork.available()
            && QuenchWork.donor().getItemDamage()==15556,"Quench donor");
        check(k.shape.width()==7 && k.shape.top()==5 && m.length==5 && !k.wet(),"Quench shell");
        check(m.valid(6,QuenchWork.casing()) && m.valid(7,QuenchWork.frames())
            && !m.valid(8,QuenchWork.frames()),"Quench stock");
        QuenchWork w=(QuenchWork)GrandWork.of(k);
        check(w.lanes(m,1)==32 && w.rate(m,1,16,30,256)==1024 && w.divisor(16)==80,"EV quench");
        for (int i=1;i<=2;i++) {
            ItemStack s=SteamRecipes.circuit(i);
            GTRecipe r=SteamRecipes.find(RecipeMaps.multiblockRockBreakerRecipes,new ItemStack[]{s},
                new net.minecraftforge.fluids.FluidStack[0],m.volts(),null);
            check(QuenchWork.supported(r,s) && r.mOutputs.length==1 && r.mDuration==16 && r.mEUt==30
                && r.mOutputs[0].isItemEqual(new ItemStack(i==1?net.minecraft.init.Blocks.cobblestone:net.minecraft.init.Blocks.stone)),
                "Basic rock recipe "+i);
        }
    }

    private void parcel94() {
        GrandKind k = GrandKind.WAREHOUSE;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof PackWork && PackWork.available() && PackWork.donor().getItemDamage()==15513,
            "native packager and stock");
        check(b.length==3 && k.shape.width()==5 && k.shape.top()==3 && b.ampsWanted(8192)==0
            && !b.pulls() && b.amps()==1, "Parcel Loom and empty tray");
        check(b.valid(4,PackWork.stock(4)) && b.valid(7,PackWork.stock(7)), "casing and pipe");
        b.slots[8]=PackWork.stock(8);
        check(b.ampsWanted(8192)==1 && b.ampsWanted(32768)==0 && PackWork.parallel(b)==80, "IV and lane cap");
    }

    private void vein96() {
        GrandKind k = GrandKind.VOID_MINER;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof VoidWork && VoidWork.available() && VoidWork.donor().getItemDamage()==12741,
            "native void miner and stock");
        check(b.length==7 && k.shape.width()==7 && k.shape.top()==9 && b.ampsWanted(32768)==0
            && !b.pulls() && b.amps()==1, "Vein Loom and empty tray");
        check(b.valid(4,VoidWork.stock(4)) && b.valid(7,VoidWork.stock(7)), "mining and rebolted casings");
        b.slots[8]=VoidWork.stock(8);
        check(b.ampsWanted(32768)==1 && b.ampsWanted(131072)==0 && VoidWork.draws(0)==1 && VoidWork.draws(2)==16, "LuV and batch cap");
    }

    private void cathedral102() {
        GrandKind k=GrandKind.MEGA_CRACKER;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,6);
        m.checkIn=0;
        check(k.wet() && k.shape.width()==13 && k.shape.top()==8 && m.length==9 && !m.pulls()
            && GrandWork.of(k) instanceof MegaCrackerWork && MegaCrackerWork.donor().getItemDamage()==15569,
            "Mega oil cracker and native donor");
        check(m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8 && m.amps()==6
            && m.ampsWanted(32768)==0 && m.valid(0,MegaCrackerWork.stock(0))
            && m.valid(ComponentSlots.FIRST,MegaCrackerWork.stock(2))
            && !m.valid(9,MegaCrackerWork.stock(2)) && !m.valid(8,MegaCrackerWork.stock(2)),
            "separate trays, glass required");
        FluidStack feed=gregtech.api.enums.Materials.Naphtha.getFluid(1000);
        FluidStack catalyst=gregtech.api.enums.Materials.Steam.getGas(1000);
        check(m.pour(catalyst,false)==1000 && m.fluidIn[4]==null && m.pour(catalyst,true)==1000
            && m.pour(feed,true)==1000 && m.fluidIn[4].isFluidEqual(catalyst)
            && m.fluidIn[0].isFluidEqual(feed),"separate catalyst and feed banks");
    }

    private void prism105() {
        GrandKind k=GrandKind.PRISM;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,8);
        m.checkIn=0;
        check(k.wet() && k.shape.width()==7 && k.shape.top()==10 && m.length==7 && !m.pulls()
            && GrandWork.of(k) instanceof PrismWork && PrismWork.donor().getItemDamage()==31151,
            "Astral Prism and native donor");
        check(m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8 && m.amps()==2
            && m.ampsWanted(524288)==2 && m.ampsWanted(2097152)==0
            && !m.valid(ComponentSlots.FIRST,PrismWork.stock(0,1))
            && !m.valid(9,PrismWork.stock(2,1)) && !m.valid(ComponentSlots.FIRST+6,PrismWork.energy()),
            "separate fittings tray, UV cap and packet guard");
        FluidStack focus=new FluidStack(gtPlusPlus.core.material.MaterialsElements.getInstance().NEPTUNIUM.getPlasma(),40);
        check(m.pour(focus,false)==40 && m.fluidIn[6]==null && m.pour(focus,true)==40
            && m.fluidIn[6].isFluidEqual(focus) && m.fluidIn[0]==null
            && PrismWork.odds(3,0,1,false,1)==6665 && PrismWork.odds(3,0,1,false,0)==1666,
            "isolated plasma and three-way focus");
    }

    private void wyrm107() {
        if (!WyrmWork.available()) return;
        GrandKind k=GrandKind.WYRM;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,8);
        m.checkIn=0;
        check(k.wet() && k.shape.width()==5 && k.shape.top()==10 && m.length==5 && !m.pulls()
            && GrandWork.of(k) instanceof WyrmWork && WyrmWork.donor().getItemDamage()==5001, "Wyrm Spire donor");
        check(SoloMenu.usesSecondTray(k) && !SoloMenu.usesSecondTray(GrandKind.PROCESSION)
            && m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8 && m.amps()==2
            && m.ampsWanted(524288)==2 && m.ampsWanted(2097152)==0
            && m.valid(ComponentSlots.FIRST,WyrmWork.core(5))
            && m.valid(ComponentSlots.FIRST+1,WyrmWork.jacket(2))
            && m.valid(ComponentSlots.FIRST+2,WyrmWork.coils())
            && !m.valid(ComponentSlots.FIRST+3,WyrmWork.energy()) && !m.valid(9,WyrmWork.coils()),
            "trays, stock types and UV cap");
        FluidStack sun=gregtech.api.enums.Materials.Sunnarium.getMolten(1440);
        check(m.pour(sun,false)==1440 && m.fluidIn[0]==null && m.pour(sun,true)==1440
            && m.fluidIn[0].isFluidEqual(sun), "Wyrm Spire feed port");
    }

    private void retort98() {
        GrandKind k = GrandKind.VACUUM;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof VacuumWork && VacuumWork.available() && VacuumWork.donor().getItemDamage()==995,
            "native vacuum furnace and stock");
        check(b.length==3 && k.shape.width()==3 && k.shape.top()==5 && b.ampsWanted(32768)==0
            && !b.pulls() && b.amps()==4 && b.slots.length==ComponentSlots.SIZE, "Retort and empty tray");
        check(b.valid(ComponentSlots.FIRST,VacuumWork.stock(0)) && b.valid(ComponentSlots.FIRST+1,VacuumWork.stock(1)), "vacuum casings and coils");
        b.slots[ComponentSlots.FIRST+2]=VacuumWork.stock(2);
        check(b.ampsWanted(32768)==4 && b.ampsWanted(131072)==0 && VacuumWork.heat(VacuumWork.stock(1))>=7200, "LuV and heat cap");
    }

    private void orrery100() {
        GrandKind k=GrandKind.ORRERY;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,8);
        check(OrreryWork.available() && GrandWork.of(k) instanceof OrreryWork, "UV duplicator and physical repository");
        check(m.length==6 && k.shape.width()==9 && k.shape.top()==9 && m.slots.length==ComponentSlots.SIZE, "two memory trays");
        check(m.parallel()==64 && OrreryWork.address(0)==-1 && OrreryWork.address(17)==-1, "64 channels, 16 positions");
        for(int i=1;i<=16;i++) check(OrreryWork.address(i)==ComponentSlots.index(i-1+(i>8?1:0)), "memory slot "+i);
        ItemStack shell=OrreryWork.material(8);
        shell.stackSize=60;
        check(m.valid(8,shell) && m.valid(ComponentSlots.index(17),shell) && !m.valid(0,shell), "shells separated");
        m.slots[8]=shell;
        m.slots[ComponentSlots.index(17)]=shell.copy();
        ItemStack iron=ItemList.Tool_DataOrb.get(1);
        gregtech.common.items.behaviors.BehaviourDataOrb.setDataTitle(iron,"Elemental-Scan");
        gregtech.common.items.behaviors.BehaviourDataOrb.setDataName(iron,gregtech.api.enums.Materials.Iron.mElement.name());
        check(m.valid(OrreryWork.address(16),iron) && !m.valid(8,iron),"scan fits second tray only in memory");
        m.slots[OrreryWork.address(16)]=iron;
        m.fluidIn[0]=gregtech.api.enums.Materials.UUMatter.getFluid(1000);
        m.circuit=1;
        check(GrandWork.of(k).start(m)==null && m.fluidIn[0].amount==1000,"no fallback from blank address");
        m.circuit=16;
        m.job=GrandWork.of(k).start(m);
        check(m.job!=null && OrreryWork.ready(m) && (m.fluidIn[0]==null || m.fluidIn[0].amount<1000),"selected scan consumes UU");
        if(m.job!=null){
            m.circuit=7;
            check(!OrreryWork.ready(m),"pause on selector change");
            m.circuit=16;
            shell.stackSize--;
            check(!OrreryWork.ready(m),"missing shell");
            shell.stackSize++;
            check(OrreryWork.ready(m) && m.slots[OrreryWork.address(16)]==iron,"restore exact selection");
        }
    }

    private void nano101() {
        GrandKind k = GrandKind.NANO_FORGE;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 10);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof NanoWork && NanoWork.available() && NanoWork.donor().getItemDamage()==357,
            "native Nano Forge and stock");
        check(b.length==9 && k.shape.width()==9 && k.shape.top()==9 && b.ampsWanted(8388608)==0
            && !b.pulls() && b.amps()==4 && b.slots.length==ComponentSlots.SIZE, "Nanoforge and empty tray");
        check(!b.valid(ComponentSlots.FIRST,NanoWork.stock(0)) && b.valid(ComponentSlots.FIRST+3,NanoWork.stock(3)),
            "loose casing rejected, Carbon nanite accepted");
        b.slots[ComponentSlots.FIRST+4]=NanoWork.stock(6);
        check(b.ampsWanted(8388608)==0,"one missing UEV energy hatch");
        b.slots[ComponentSlots.FIRST+5]=NanoWork.stock(6);
        check(b.ampsWanted(8388608)==4 && b.ampsWanted(8388609)==0, "two UEV energy hatches");
    }

    private void skyfire103() {
        GrandKind k = GrandKind.MEGA_ALLOY;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 8);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof MegaAlloyWork && MegaAlloyWork.available() && MegaAlloyWork.donor().getItemDamage()==31150,
            "native Mega Alloy Blast Smelter and stock");
        check(b.length==9 && k.shape.width()==9 && k.shape.top()==10 && b.ampsWanted(524288)==0
            && !b.pulls() && b.amps()==4 && b.slots.length==ComponentSlots.SIZE && b.lanes()==256, "Foundry and empty tray");
        check(!b.valid(ComponentSlots.FIRST,MegaAlloyWork.stock(0)) && b.valid(ComponentSlots.FIRST+1,MegaAlloyWork.stock(1)),
            "loose casing rejected, containment coils accepted");
        b.slots[ComponentSlots.FIRST+4]=MegaAlloyWork.stock(2);
        check(b.ampsWanted(524288)==0,"one missing UV energy hatch");
        b.slots[ComponentSlots.FIRST+5]=MegaAlloyWork.stock(2);
        check(b.ampsWanted(524288)==4 && b.ampsWanted(524289)==0,"two UV energy hatches");
    }

    private void procession104() {
        GrandKind k = GrandKind.PROCESSION;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof ProcessionWork && ProcessionWork.available() && ProcessionWork.donor().getItemDamage()==13532,
            "native Advanced Assembly Line and stock");
        check(b.length==9 && k.shape.width()==5 && k.shape.top()==4 && b.ampsWanted(32768)==0
            && !b.pulls() && b.amps()==16 && b.outs()==1 && b.slots.length==TileSoloMachine.SLOTS+1 && b.lanes()==16, "16 stations and one output");
        net.minecraft.item.ItemStack h=ProcessionWork.stock(9);
        h.stackSize=7;
        check(b.valid(21,h) && !b.valid(9,h) && b.partSlot(15)==17,"tray after voltage core");
        b.slots[21]=h;
        check(b.ampsWanted(32768)==0,"eight energy hatches required");
        h.stackSize=8;
        check(b.ampsWanted(32768)==16 && b.ampsWanted(32769)==0, "16 A matched energy rack");
        net.minecraft.nbt.NBTTagCompound tag=new net.minecraft.nbt.NBTTagCompound();
        b.writeToNBT(tag);
        TileGrandMachine c=new TileGrandMachine();
        c.readFromNBT(tag);
        check(c.slots.length==22 && c.slots[21]!=null && c.slots[21].stackSize==8 && c.fluidIn.length==6, "extra socket round trip");
    }

    private void aurora106() {
        GrandKind k = GrandKind.SOLAR_FACTORY;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 3);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof SolarFactoryWork && SolarFactoryWork.available() && SolarFactoryWork.donor().getItemDamage()==367,
            "native Solar Factory and kit");
        check(b.length==7 && k.shape.width()==9 && k.shape.top()==10 && b.ampsWanted(512)==0
            && !b.pulls() && b.amps()==4 && b.slots.length==ComponentSlots.SIZE && b.lanes()==1,"three grades and empty tray");
        check(!b.valid(ComponentSlots.FIRST,SolarFactoryWork.stock(5)), "reject loose case");
        b.slots[ComponentSlots.FIRST+5]=SolarFactoryWork.stock(11);
        check(b.ampsWanted(512)==0,"one missing HV energy hatch");
        b.slots[ComponentSlots.FIRST+6]=SolarFactoryWork.stock(11);
        check(b.ampsWanted(512)==4 && b.ampsWanted(513)==0,"two HV energy hatches");
        check(SolarFactoryWork.yieldCount(5,1,2)==5 && SolarFactoryWork.yieldCount(5,2,2)==7
            && SolarFactoryWork.yieldCount(5,3,2)==10 && SolarFactoryWork.yieldCount(5,3,6)==10,"wafer slope and ceiling");
    }

    private void scribe108() {
        GrandKind k = GrandKind.SCRIPTORIUM;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 2);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof ScriptoriumWork && ScriptoriumWork.available() && ScriptoriumWork.donor().getItemDamage()==13001,
            "Research Completer and stock");
        check(b.length==5 && k.shape.width()==3 && k.shape.top()==4 && !b.pulls() && b.outs()==9 && b.lanes()==1, "the Sable Scriptorium stands");
        check(!b.valid(0,ScriptoriumWork.stock(1)) && !b.valid(4,ScriptoriumWork.stock(0)), "no loose blocks in the study");
    }

    private void neutral86() {
        GrandKind k = GrandKind.NEUTRAL_ENGINE;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        NeutralWork.formed(b);
        check(GrandWork.of(k) instanceof NeutralWork && NeutralWork.available()
            && NeutralWork.donor().getItemDamage() == 31088, "native neutralization donor and input fittings");
        check(b.length == 3 && k.shape.top() == 5 && !b.pulls() && b.amps() == 0
            && !b.inputEnergyFrom(ForgeDirection.NORTH) && b.outputsEnergyTo(ForgeDirection.SOUTH)
            && b.injectEnergyUnits(ForgeDirection.NORTH, 128, 2) == 0, "front output, no EU admission");
        b.slots[0] = gregtech.api.enums.ItemList.Casing_Strengthened_Inanimate.get(43L);
        b.slots[1] = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.frameGt,
            gregtech.api.enums.Materials.Polytetrafluoroethylene, 34L);
        b.slots[2] = gregtech.api.enums.ItemList.Casing_Pipe_Polytetrafluoroethylene.get(15L);
        b.slots[3] = gregtech.api.enums.ItemList.Hatch_Dynamo_IV.get(2L);
        check(b.euCap() == 24_575, "two IV dynamos and one partial packet");
        net.minecraftforge.fluids.FluidStack acid = gregtech.api.enums.Materials.SulfuricAcid.getFluid(400);
        check(NeutralWork.value(acid.getFluid()) == 28 && b.pour(acid,false) == 400, "native sulfuric acid");
        acid.tag = new NBTTagCompound();
        check(b.pour(acid,false) == 0 && !b.valid(5,b.slots[3]), "tag and role guards");
        b.slots[0].stackSize = 42;
        check(b.euCap() == 0, "mandatory casing reserve");
    }

    private void ember87() {
        GrandKind k=GrandKind.EXOTHERMIC_HEARTH;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,8);
        m.checkIn=0;
        m.circuit=m.mode=m.overclock=0;
        boolean trays=m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8 && m.length==9;
        check(trays && GrandWork.of(k) instanceof EmberWork && EmberWork.available(),"ember drive and hardware tray");
        if (!trays) return;
        for(int i=0;i<9;i++) {
            NBTTagCompound root=new NBTTagCompound(),tag=new NBTTagCompound(),store=new NBTTagCompound();
            store.setLong("Amount",EmberWork.NEED[i]);
            store.setTag("Item",EmberWork.stock(i).writeToNBT(new NBTTagCompound()));
            tag.setTag("Store",store);
            root.setTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG,tag);
            ItemStack barrel=new ItemStack(ModBlocks.barrel,1,0);
            barrel.setTagCompound(root);
            int index=ComponentSlots.FIRST+i;
            trays &= m.valid(index,barrel) && !m.valid(0,barrel);
            m.slots[index]=barrel;
        }
        m.slots[0]=new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock(),16,6);
        m.fluidIn[0]=gregtech.api.enums.Materials.HydrofluoricAcid.getFluid(64000);
        m.changed=true;
        m.eu=353894400;
        for(int t=0;t<50;t++){m.clock++; m.work();}
        check(trays && m.finished==16 && m.eu==0 && m.slots[0]==null && m.fluidIn[0]==null
            && m.slots[9]!=null && m.slots[9].stackSize==16
            && m.slots[9].isItemEqual(new ItemStack(bartworks.API.BorosilicateGlass.getGlassBlock2(),1,1)),
            "UV furnace clears 16 neutronium panes at full charge-free rate");
    }

    private void press90() {
        GrandKind k=GrandKind.ELECTRIC_IMPLOSION;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,10);
        m.checkIn=0;
        m.circuit=m.mode=m.overclock=0;
        NBTTagCompound root=new NBTTagCompound(),tag=new NBTTagCompound(),store=new NBTTagCompound();
        store.setLong("Amount",230);
        store.setTag("Item",ElectricImplosionWork.reinforced().writeToNBT(new NBTTagCompound()));
        tag.setTag("Store",store);
        root.setTag(com.valier.tweaks.storage.BarrelClicks.ITEM_TAG,tag);
        ItemStack bucket=new ItemStack(ModBlocks.barrel,1,0);
        bucket.setTagCompound(root);
        m.slots[7]=ElectricImplosionWork.robust();
        m.slots[7].stackSize=36;
        m.slots[8]=ElectricImplosionWork.neutronium();
        m.slots[8].stackSize=24;
        m.slots[0]=new ItemStack(goodgenerator.loader.Loaders.highDensityThoriumNugget,10,0);
        m.fluidIn[0]=gregtech.api.enums.Materials.Neutronium.getMolten(144L);
        check(GrandWork.of(k) instanceof ElectricImplosionWork && m.length==7 && !m.pulls()
            && m.valid(6,bucket) && !m.valid(0,bucket) && !m.valid(8,m.slots[0])
            && SteamRecipes.start(m)==null && m.slots[0].stackSize==10,"containment reserve gate");
        m.slots[6]=bucket;
        m.changed=true;
        m.eu=14155776;
        m.clock++;
        m.work();
        check(m.parallel()==2 && m.finished==2 && m.eu==0 && m.slots[0]==null && m.fluidIn[0]==null
            && m.slots[9]!=null && m.slots[9].stackSize==2 && m.slots[9].getItem()==goodgenerator.loader.Loaders.highDensityThorium,
            "UEV paired thorium run and exact power");
    }

    private void press89() {
        GrandKind k=GrandKind.IMPLOSION;
        TileGrandMachine m=machine(k,2);
        SoloSelfTest.tier(m,1);
        m.checkIn=0;
        m.circuit=0;
        m.overclock=0;
        m.slots[0]=ItemList.IC2_Compressed_Coal_Chunk.get(1L);
        m.slots[1]=new ItemStack(Blocks.tnt,8);
        ItemStack steel=ImplosionWork.steel();
        steel.stackSize=20;
        check(GrandWork.of(k) instanceof ImplosionWork && m.length==3 && !m.pulls()
            && m.valid(8,steel) && !m.valid(8,m.slots[0]) && !m.valid(0,steel)
            && SteamRecipes.start(m)==null && m.slots[1].stackSize==8,"sealed press hardware gate");
        m.slots[8]=steel;
        m.changed=true;
        m.eu=270;
        for(int t=0;t<10;t++){ m.clock++; m.work(); }
        boolean diamond=false;
        for(int i=9;i<18;i++) if (m.slots[i]!=null && m.slots[i].isItemEqual(ItemList.IC2_Industrial_Diamond.get(1L))) diamond=true;
        check(diamond && m.finished==1 && m.eu==0 && m.slots[8].stackSize==20 && m.slots[0]==null && m.slots[1]==null,
            "LV diamond, 270 EU, exact TNT and reusable casing stock");
    }

    private void solar68() {
        GrandKind k = GrandKind.SOLAR_TOWER;
        check(SolarTowerWork.available() && SolarTowerWork.donor().getItemDamage() == 863
            && SolarTowerWork.reflector().getItemDamage() == 864 && GrandWork.of(k) instanceof SolarTowerWork,
            "solar tower, reflector, hatches and real salt pair");
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 4);
        b.eu = 0;
        b.check();
        b.checkIn = 0;
        check(b.length == 5 && k.shape.top() == 10 && b.parallel() == 1 && !b.pulls()
            && b.euCap() == 0 && b.amps() == 0 && !b.inputEnergyFrom(ForgeDirection.SOUTH)
            && b.injectEnergyUnits(ForgeDirection.SOUTH, 32, 1) == 0, "solar field without EU inputs");
        int[] n = { 64, 64, 64, 58, 64, 2, 60, 60, 1 };
        boolean good = true;
        for (int i = 0; i < n.length; i++) {
            ItemStack retained = SolarTowerWork.stock(i);
            retained.stackSize = n[i];
            good &= b.valid(i, retained);
        }
        net.minecraftforge.fluids.FluidStack cold = new net.minecraftforge.fluids.FluidStack(SolarTowerWork.salt(false), 1000);
        good &= b.pour(cold, false) == 1000 && b.pour(new net.minecraftforge.fluids.FluidStack(SolarTowerWork.salt(true), 1), false) == 0;
        cold.tag = new net.minecraft.nbt.NBTTagCompound();
        good &= b.pour(cold, false) == 0 && b.chargeCap() >= b.drain(3) * SolarTowerWork.CYCLE;
        check(good, "retained casing stock and cold-only salt inlet");
    }

    private void manual65() {
        GrandKind k = GrandKind.MANUAL;
        check(ManualWork.available() && ManualWork.donor().getItemDamage() == 12697
            && GrandWork.of(k) instanceof ManualWork, "manual transformer donor and worker");
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 3);
        b.eu = 0; // SoloSelfTest.tier normally fills a fresh test tile
        b.check();
        b.checkIn = 0;
        check(b.length == 3 && k.shape.top() == 10 && k.shape.max() == 9 && k.shape.count(9)[GrandShape.SPINDLE] == 8
            && b.parallel() == 1 && !b.pulls() && b.euCap() == 544 && b.amps() == 2, "two to eight HV+ steps");
        b.slots[0] = new ItemStack(bartworks.common.loaders.ItemRegistry.BW_BLOCKS[2], 16, 1);
        b.slots[1] = new ItemStack(bartworks.common.loaders.ItemRegistry.BW_BLOCKS[2], 2, 0);
        b.slots[2] = ItemList.Hatch_Energy_LV.get(1);
        b.slots[3] = ItemList.Hatch_Dynamo_HV.get(1);
        b.slots[4] = ItemList.Hatch_Maintenance.get(1);
        b.slots[5] = new ItemStack(gregtech.api.GregTechAPI.sBlockCasings1, 14, 2);
        boolean ok = true;
        for (int i = 0; i < 6; i++) ok &= b.valid(i, b.slots[i]);
        TileMachinePart left = (TileMachinePart) world.getTileEntity(x0 - 1, y, z0 + 2);
        TileMachinePart right = (TileMachinePart) world.getTileEntity(x0 + 1, y, z0 + 2);
        TileMachinePart top = (TileMachinePart) world.getTileEntity(x0, y + 3, z0 + 1);
        ForgeDirection rear = ForgeDirection.SOUTH;
        ok &= !b.inputEnergyFrom(rear) && b.injectEnergyUnits(rear, 32, 1) == 0 && left.inputEnergyFrom(rear)
            && !left.inputEnergyFrom(ForgeDirection.NORTH) && top.outputsEnergyTo(ForgeDirection.UP)
            && !top.inputEnergyFrom(ForgeDirection.UP) && !top.outputsEnergyTo(ForgeDirection.DOWN);
        b.slots[0].stackSize--;
        ok &= left.injectEnergyUnits(rear, 32, 4) == 0;
        b.slots[0].stackSize++;
        ok &= left.injectEnergyUnits(rear, 128, 1) == 0 && left.injectEnergyUnits(rear, 32, 1) == 1
            && right.injectEnergyUnits(rear, 32, 20) == 1 && b.eu == 64;
        b.overclock = 3;
        b.charge = b.drain(3);
        ok &= right.injectEnergyUnits(rear, 32, 100) == 6 && b.eu == 256 && b.charge == 0
            && left.injectEnergyUnits(rear, 32, 1) == 0;
        b.mode = 1;
        b.work();
        ok &= b.eu == 256 && b.status == TileRecipeMachine.STOPPED;
        check(ok, "rear pair shares 2A, paid 8A, roof output only, stored route stays locked");
        clear();
        MachineShots.grand(world, x0, y, z0, k, 2, 6);
        b = (TileGrandMachine) world.getTileEntity(x0, y, z0);
        b.check();
        check(b.length == 9, "all eight windings and raised cap form");
        world.setBlockToAir(x0, y + 5, z0 + 1);
        b.check();
        check(b.length == 0, "broken winding centre stops the tower");
    }

    private void prism70() {
        GrandKind k = GrandKind.NUCLEAR_SALT;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        SoloWork w = GrandWork.of(k);
        check(w instanceof NuclearSaltWork && NuclearSaltWork.available() && NuclearSaltWork.donor().getItemDamage() == 749
            && b.length == 3 && k.shape.width() == 9 && k.shape.top() == 5 && !b.pulls(), "plant and native donor");
        boolean installed = true;
        for (int i = 0; i < 7; i++) {
            ItemStack s = NuclearSaltWork.stock(i);
            s.stackSize = i == 0 ? 58 : i == 1 ? 30 : 1;
            installed &= b.valid(i, s);
            b.slots[i] = s;
        }
        check(installed && b.parallel() == 10 && b.amps() == 4 && b.ampsWanted(8192L) == 4
            && b.ampsWanted(32768L) == 0, "retained hardware and sealed IV service pair");
        int tested = 0;
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.nuclearSaltProcessingPlantRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mHidden || r.mFakeRecipe || r.mInputs.length != 1 || r.mFluidInputs.length != 2
                || r.mEUt > 8192 || r.mInputs[0] == null || r.mInputs[0].stackSize != 0) continue;
            b.circuit = r.mInputs[0].getItemDamage();
            b.fluidIn[0] = r.mFluidInputs[1].copy();
            b.fluidIn[1] = r.mFluidInputs[0].copy();
            b.job = w.start(b);
            check(b.job != null && b.job.count() == 1 && b.fluidIn[0] == null && b.fluidIn[1] == null,
                "native salt row on circuit " + b.circuit);
            if (b.job == null) continue;
            b.live = null;
            check(NuclearSaltWork.ready(b), "restore the paid recipe");
            ItemStack spare = b.slots[5];
            b.slots[5] = null;
            check(!NuclearSaltWork.ready(b), "no second muffler, no further payments");
            b.slots[5] = spare;
            b.job = null;
            b.live = null;
            tested++;
        }
        check(tested > 0, "cell-free plant rows tested " + tested);
    }

    private void comet85() {
        GrandKind k = GrandKind.ROCKETDYNE;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof RocketWork && RocketWork.available()
            && RocketWork.donor().getItemDamage() == 996, "native Rocketdyne");
        check(b.length == 9 && k.shape.width() == 3 && k.shape.top()==3 && b.ampsWanted(8192) == 0
            && b.euCap()==0 && !b.pulls() && b.amps()==0, "Comet shell and power");
        for (int i=0;i<=4;i++) check(b.valid(i,RocketWork.stock(i)), "service "+i);
        check(!b.valid(2,RocketWork.stock(1)) && !b.valid(5,RocketWork.stock(4)), "intakes and spare slots");
        b.slots[4]=RocketWork.stock(4);
        check(b.amps()==1 && b.pours(gtPlusPlus.core.fluids.GTPPFluids.RP1RocketFuel)
            && b.pours(gregtech.api.enums.Materials.CarbonDioxide.getGas(1).getFluid()), "IV and CO2");
    }

    private void trifold84() {
        GrandKind k = GrandKind.UNIVERSAL_ENGINE;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof UniversalWork && UniversalWork.available()
            && UniversalWork.donor().getItemDamage() == 15535, "native universal chemical engine");
        check(b.length == 9 && k.shape.width() == 7 && k.shape.top()==7 && b.ampsWanted(32768) == 0
            && b.euCap()==0 && !b.pulls() && b.amps()==0, "Trifold shell and power");
        for (int i=2;i<=6;i++) check(b.valid(i,UniversalWork.stock(i)), "service "+i);
        check(!b.valid(1,UniversalWork.stock(1)) && !b.valid(7,UniversalWork.stock(6)), "packed frames and spare slots");
        b.slots[6]=UniversalWork.stock(6);
        check(b.amps()==1 && b.pours(net.minecraftforge.fluids.FluidRegistry.getFluid("combustionpromotor"))
            && b.pours(gregtech.api.enums.Materials.Hydrogen.getGas(1).getFluid()), "LuV and promoter");
    }

    private void plasma80() {
        GrandKind k = GrandKind.XL_PLASMA;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 7);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof XLTurbineWork && XLTurbineWork.available(k)
            && XLTurbineWork.donor(k).getItemDamage() == 15523, "native XL plasma controller");
        check(b.length == 9 && b.slots.length == ComponentSlots.SIZE && b.ampsWanted(131072) == 0
            && PowerRules.xl(k) == 7 && !b.pulls(), "plasma tray and power");
        for (int i=3;i<6;i++) check(b.valid(ComponentSlots.index(12+i), XLTurbineWork.stock(k,i)), "plasma service "+i);
        check(!b.valid(ComponentSlots.index(14),XLTurbineWork.stock(k,2)), "plasma needs packed coils");
        check(b.pours(net.minecraftforge.fluids.FluidRegistry.getFluid("plasma.helium"))
            && !b.pours(gregtech.api.enums.Materials.Benzene.getFluid(1).getFluid()), "plasma grade");
    }

    private void gas79() {
        GrandKind k = GrandKind.XL_GAS;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof XLTurbineWork && XLTurbineWork.available(k)
            && XLTurbineWork.donor(k).getItemDamage() == 15522, "native XL gas controller");
        check(b.length == 9 && b.slots.length == ComponentSlots.SIZE && b.ampsWanted(32768) == 0
            && PowerRules.xl(k) == 6 && !b.pulls(), "gas tray and power");
        for (int i=4;i<6;i++) check(b.valid(ComponentSlots.index(12+i), XLTurbineWork.stock(k,i)), "gas service "+i);
        check(!b.valid(ComponentSlots.index(14),XLTurbineWork.stock(k,2)), "gas needs packed glass");
        check(b.pours(gregtech.api.enums.Materials.Hydrogen.getGas(1).getFluid())
            && !b.pours(gregtech.api.enums.Materials.Benzene.getFluid(1).getFluid()), "gas grade");
    }

    private void sc78() {
        GrandKind k = GrandKind.XL_SC;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 7);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof XLTurbineWork && XLTurbineWork.available(k)
            && XLTurbineWork.donor(k).getItemDamage() == 15521, "native XL SC controller");
        check(b.length == 9 && b.slots.length == ComponentSlots.SIZE && b.ampsWanted(131072) == 0
            && PowerRules.xl(k) == 7 && !b.pulls(), "SC tray and power");
        for (int i = 2; i < 6; i++) check(b.valid(ComponentSlots.index(12 + i), XLTurbineWork.stock(k,i)), "SC service " + i);
        check(!b.valid(ComponentSlots.index(15), XLTurbineWork.stock(GrandKind.XL_HP,3)), "SC uses Naquadah");
        check(b.pours(net.minecraftforge.fluids.FluidRegistry.getFluid("supercriticalsteam"))
            && !b.pours(net.minecraftforge.fluids.FluidRegistry.getFluid("ic2superheatedsteam")), "SC steam grade");
    }

    private void hp77() {
        GrandKind k = GrandKind.XL_HP;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof XLTurbineWork && XLTurbineWork.available(k)
            && XLTurbineWork.donor(k).getItemDamage() == 15520, "native XL HP controller");
        check(b.length == 9 && b.slots.length == ComponentSlots.SIZE && b.ampsWanted(8192) == 0
            && PowerRules.xl(k) == 5 && !b.pulls(), "HP wide slots and power");
        for (int i = 2; i < 6; i++) check(b.valid(ComponentSlots.index(12 + i), XLTurbineWork.stock(k,i)), "HP service " + i);
        check(!b.valid(ComponentSlots.index(15), XLTurbineWork.stock(3)), "HP uses titanium");
        check(b.pours(net.minecraftforge.fluids.FluidRegistry.getFluid("ic2superheatedsteam"))
            && !b.pours(gregtech.api.enums.Materials.Steam.getGas(1).getFluid()), "HP steam grade");
    }

    private void steam76() {
        GrandKind k = GrandKind.XL_STEAM;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 4);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof XLTurbineWork && XLTurbineWork.available()
            && XLTurbineWork.donor().getItemDamage() == 15519, "native XL steam controller");
        check(b.length == 9 && k.shape.width() == 9 && k.shape.top() == 9 && b.slots.length == ComponentSlots.SIZE
            && !b.pulls() && b.amps() == 16 && b.ampsWanted(2048) == 0 && b.euCap() == 0, "wide XL tray and power");
        for (int i = 2; i < 6; i++) check(b.valid(ComponentSlots.index(12 + i), XLTurbineWork.stock(i)), "steam service " + i);
        check(!b.valid(0, XLTurbineWork.stock(3)) && !b.valid(ComponentSlots.index(12), XLTurbineWork.stock(0)),
            "rotors and barrels required");
        check(b.pours(gregtech.api.enums.Materials.Steam.getGas(1).getFluid())
            && !b.pours(gregtech.api.util.GTModHandler.getDistilledWater(1).getFluid()), "steam feed");
        check(XLTurbineWork.surge(10000, 0) == 100 && XLTurbineWork.surge(10000, 9997) == 10000, "XL spin");
    }

    private void gas74() {
        GrandKind k = GrandKind.HTGR;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        check(GrandWork.of(k) instanceof GasCooledWork && GasCooledWork.available()
            && GasCooledWork.donor().getItemDamage() == 12791, "native gas controller");
        check(b.length == 9 && k.shape.width() == 15 && k.shape.top() == 10 && b.slots.length == ComponentSlots.SIZE
            && !b.pulls() && b.amps() == 2 && b.ampsWanted(8192) == 2 && b.ampsWanted(32768) == 0, "wide gas tray and power");
        for (int i = 4; i < 17; i++) check(b.valid(ComponentSlots.index(i), GasCooledWork.stock(i)), "gas service " + i);
        GasCooledWork.Run p = new GasCooledWork.Run(10000, 0, 512000, gregtech.api.enums.Materials.Glowstone);
        check(p.valid() && p.spent == 14 && p.due == 15 && p.nativeEU == 1536 && p.total == 16528
            && p.coolant == 3966 && p.water == 793 && p.steps(3966, 793, p.retained) == 82, "registered glowstone properties");
    }

    private void thorium73() {
        GrandKind k = GrandKind.THORIUM;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 5);
        b.checkIn = 0;
        check(b.length == 11 && k.shape.width() == 11 && k.shape.top() == 12 && b.amps() == 2,
            "thorium depth, crown and IV power");
        check(GrandWork.of(k) instanceof ThoriumWork && ThoriumWork.available() && ThoriumWork.donor().getItemDamage() == 12733
            && !b.pulls() && b.parallel() == 1 && b.ampsWanted(8192) == 2 && b.ampsWanted(32768) == 0, "thorium serial grade");
        int n = 0;
        for (int i = 0; i < 8; i++) {
            ItemStack s = ThoriumWork.stock(i);
            check(b.valid(i, s) && !b.valid(8, s), "thorium casing slots");
            n += s.stackSize;
        }
        ThoriumWork.Run high = new ThoriumWork.Run(675000), low = new ThoriumWork.Run(100000);
        check(n == 500 && high.burn == 3375 && high.heat(ThoriumWork.TIME) == 3110400000L && low.burn == 5
            && low.packets() == 5 && high.packets() == 1, "thermal budget and casing count");
        clear();
    }

    private void cascade75() {
        GrandKind k = GrandKind.XL_EXCHANGER;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 6);
        b.checkIn = 0;
        check(b.length == 5 && k.shape.top() == 9 && k.shape.width() == 5
            && b.parallel() == 1 && b.amps() == 0 && b.euCap() == 0 && b.ampsWanted(32) == 0
            && !b.pulls() && b.fluidCap() == 32_768_000, "XL shell and heat-only bus");
        SoloWork w = GrandWork.of(k);
        check(w instanceof CascadeWork && CascadeWork.available() && CascadeWork.donor().getItemDamage() == 31079,
            "dedicated XL donor");
        boolean good = true;
        for (int i = 0; i < 4; i++) {
            ItemStack retained = CascadeWork.stock(i);
            good &= b.valid(i, retained);
            b.slots[i] = retained;
        }
        net.minecraftforge.fluids.FluidStack f = net.minecraftforge.fluids.FluidRegistry.getFluidStack("ic2hotcoolant", 51200);
        good &= f != null && b.pour(f, false) == 51200;
        if (f != null) {
            f.tag = new net.minecraft.nbt.NBTTagCompound();
            good &= b.pour(f, false) == 0;
        }
        check(good && !b.valid(4, CascadeWork.stock(2)) && CascadeWork.threshold(
            gregtech.api.registries.LHECoolantRegistry.getCoolant("ic2hotcoolant"), 2) == 24640,
            "retained stock, plain hot fluid and circuit threshold");
    }

    private void refinery71() {
        GrandKind k = GrandKind.FUEL_PROCESSING;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 4);
        b.checkIn = 0;
        check(b.length == 3 && k.shape.width() == 3 && k.shape.top() == 8, "fuel column and cap");
        SoloWork w = GrandWork.of(k);
        check(w instanceof FuelProcessingWork && FuelProcessingWork.available() && FuelProcessingWork.donor().getItemDamage() == 835,
            "real #835 and dedicated fuel map");
        boolean valid = true;
        for (int i = 0; i < 9; ++i) {
            ItemStack s = FuelProcessingWork.stock(i);
            valid &= b.valid(i, s);
            b.slots[i] = s;
        }
        check(valid && !b.pulls() && b.parallel() == 1 && b.amps() == 2 && b.ampsWanted(2048) == 2
            && b.ampsWanted(8192) == 0, "fixed stock and one EV energy hatch");
        int tested = 0;
        if (w instanceof FuelProcessingWork)
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.fissionFuelProcessingRecipes.getAllRecipes()) {
                if (r.mEUt > 2048 || r.mFluidInputs.length != 4) continue;
                for (int i = 0; i < 4; ++i) b.fluidIn[3 - i] = r.mFluidInputs[i].copy();
                b.slots[8] = null;
                check(w.start(b) == null && b.fluidIn[0] != null, "extra input port required");
                b.slots[8] = FuelProcessingWork.stock(8);
                TileRecipeMachine.Job j = w.start(b);
                check(j != null && j.fluid.length == 1 && j.fluid[0].amount == 1000
                    && j.fluid[0].isFluidEqual(r.mFluidOutputs[0]) && j.parallel == 1
                    && b.fluidIn[0] == null && b.fluidIn[3] == null && b.slots[0].stackSize == 17, "fuel input debit");
                tested++;
                break;
            }
        check(tested == 1, "real EV fuel row");
        clear();
    }

    private void lftr72() {
        GrandKind k = GrandKind.LFTR;
        TileGrandMachine b = machine(k, 2);
        SoloSelfTest.tier(b, 4);
        b.checkIn = b.circuit = b.mode = 0;
        b.eu = 0;
        SoloWork w = GrandWork.of(k);
        check(w instanceof LFTRWork && LFTRWork.available() && LFTRWork.donor().getItemDamage() == 751
            && b.length == 7 && k.shape.width() == 7 && k.shape.top() == 4 && !b.pulls(), "reactor and native donor");
        if (!(w instanceof LFTRWork)) return;
        boolean installed = true;
        for (int i = 0; i < 9; i++) {
            ItemStack s = LFTRWork.stock(i);
            installed &= b.valid(i, s);
            b.slots[i] = s;
        }
        check(installed && !PowerRules.input(k, 0, 2, 2) && PowerRules.output(k, 0, 2, 2)
            && !PowerRules.output(k, 0, 2, 3) && LFTRWork.outputVolts(b) == 0, "retained fittings and output face");
        check(LFTRWork.rows() == 3, "three enabled GT fuel grades");
        b.ampTick = Long.MIN_VALUE;
        b.changed = true;
        w.tick(b);
        check(b.ledger().sent == 0 && !b.onMagic && b.own.getInteger("LFTRHeat72") == 0, "empty reactor inert");
    }

    private void sparge69() {
        GrandKind k = GrandKind.SPARGE;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 5);
        check(b.length == 3 && k.shape.width() == 3 && k.shape.top() == 8, "sparge tower forms");
        SoloWork w = GrandWork.of(k);
        check(w instanceof SpargeWork && SpargeWork.available() && !b.pulls() && b.parallel() == 1,
            "sparge worker and installed stock");
        b.slots[0] = gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Casing_Sparge_Tower_Exterior.get(45L);
        b.slots[1] = gregtech.api.enums.ItemList.Hatch_Maintenance.get(1L);
        check(b.valid(0, b.slots[0]) && b.valid(1, b.slots[1]) && !b.valid(2, b.slots[1]), "sparge slots");
        java.util.Collection<gregtech.api.util.GTRecipe> rows = gregtech.api.recipe.RecipeMaps.spargeTowerRecipes.getAllRecipes();
        check(!rows.isEmpty(), "sparge recipes present");
        if (w instanceof SpargeWork && !rows.isEmpty()) {
            gregtech.api.util.GTRecipe r = rows.iterator().next();
            b.fluidIn[0] = r.mFluidInputs[1].copy();
            b.fluidIn[1] = r.mFluidInputs[0].copy();
            TileRecipeMachine.Job j = w.start(b);
            check(j != null && j.fluid.length == 7 && b.fluidIn[0] == null && b.fluidIn[1] == null, "sparge batch");
            if (j != null) {
                int amount = 0;
                for (FluidStack x : j.fluid) {
                    amount += x.amount;
                    check(b.add(b.fluidOut, x, x.amount, true) == x.amount, "sparge output tank");
                }
                check(amount == r.mFluidInputs[0].amount + 50, "carrier conservation");
                for (int i = j.fluid.length - 1; i >= 0; i--) {
                    FluidStack x = j.fluid[i];
                    FluidStack drained = b.drain(x, x.amount, true);
                    check(drained != null && drained.isFluidEqual(x) && drained.amount == x.amount, "sparge filtered outlet");
                }
            }
        }
        clear();
    }

    private void oxide66() {
        GrandKind k = GrandKind.OXIDE;
        TileGrandMachine b = machine(k, 3);
        SoloSelfTest.tier(b, 4);
        check(k.shape.width() == 3 && k.shape.top() == 3 && b.length == 5, "oxide chamber forms");
        check(GrandWork.of(k) instanceof OxideWork && OxideWork.available() && !b.pulls() && b.parallel() == 1,
            "oxide generator dispatch and sockets");
        check(!b.inputEnergyFrom(ForgeDirection.NORTH) && b.outputsEnergyTo(ForgeDirection.SOUTH)
            && !b.outputsEnergyTo(ForgeDirection.NORTH), "oxide front generator");
        check(b.valid(0, gregtech.api.enums.ItemList.Hatch_Maintenance.get(1L))
            && b.valid(1, new ItemStack(kekztech.common.Blocks.yszUnit, 1))
            && !b.valid(4, OxideWork.donor()), "oxide tier checks");
        check(OxideWork.cost(1, 512) == 80 && OxideWork.cost(2, 2000) == 122 && OxideWork.cost(2, 30000) == 0,
            "oxide native fuel threshold and free-batch refusal");
        clear();
    }

    private void mantle55() {
        GrandKind k=GrandKind.THERMAL_WELL;
        TileGrandMachine b=machine(k,3);
        check(b.length==3 && k.shape.width()==3 && k.shape.top()==7,"mantle frame");
        check(GrandWork.of(k) instanceof ThermalWellWork, "mantle dispatch");
        check(k.shape.part(0,2,1,3)==3 && k.shape.part(0,7,1,3)==3,"mantle spindle");
        SoloSelfTest.tier(b,3);
        check(b.volts()==512 && b.parallel()==1,"mantle at HV");
        clear();
    }

    private void thermal24() {
        for (GrandKind k : new GrandKind[]{GrandKind.COOLING, GrandKind.EXTREME}) {
            TileGrandMachine m = machine(k, 3);
            SoloSelfTest.tier(m, 8);
            check(GrandWork.of(k) != null && GrandWork.of(k).ticks() && m.parallel()==1, k.title + " thermal worker");
            check(!m.pulls() && m.room()==0 && m.fluidCap()>= (k==GrandKind.EXTREME ? 32768000 : 1000),
                k.title + " thermal only");
        }
    }

    private void harmony18() {
        if (!HarmonyWork.available()) return;
        TileGrandMachine m = machine(GrandKind.HARMONY, 3);
        SoloSelfTest.tier(m, 8);
        check(GrandWork.of(m.kind()) instanceof HarmonyWork && GrandWork.of(m.kind()).ticks(), "native feed clock");
        check(!m.pulls() && m.parallel() == 1, "no item pull or synthetic recipe");
    }

    private void starforge17() {
        if (!StarForgeWork.available()) return;
        TileGrandMachine m = machine(GrandKind.STAR_FORGE, 3);
        SoloSelfTest.tier(m, 12);
        check(GrandWork.of(m.kind()) instanceof StarForgeWork && GrandWork.of(m.kind()).ticks(), "native feed clock");
        check(!m.pulls() && m.parallel() == 1, "no item pull or synthetic recipe");
    }

    private void fusion16() {
        TileGrandMachine m = machine(GrandKind.FUSION, 4);
        SoloSelfTest.tier(m, 6);
        check(GrandWork.of(m.kind()) instanceof FusionWork && GrandWork.of(m.kind()).ticks(), "fusion clock");
        check(!m.pulls() && m.parallel() == 1 && m.amps() == TileGrandMachine.AMPS, "no free hatch");
        check(m.kind().shape.count(9)[GrandShape.SERVICE] == 21, "reactor service belt");
    }

    private void elevator15() {
        if (!ElevatorWork.available()) return;
        TileGrandMachine m = machine(GrandKind.ELEVATOR, 4);
        SoloSelfTest.tier(m, 5);
        check(GrandWork.of(m.kind()) instanceof ElevatorWork && GrandWork.of(m.kind()).ticks(), "module charging");
        check(!m.pulls() && m.parallel() == 1, "relay has no ingredient lane");
        check(GrandKind.at(3, 0) == m.kind() && GrandKind.at(2, 15) == GrandKind.SIPHON, "stable controller page boundary");
    }

    private void orbit14() {
        if (!OrbitalWork.available()) return;
        TileGrandMachine m = machine(GrandKind.SIPHON, 3);
        SoloSelfTest.tier(m, 4);
        check(GrandWork.of(GrandKind.SIPHON) instanceof OrbitalWork && m.parallel() == 1, "one orbital stroke");
        check(GrandWork.of(GrandKind.SIPHON).start(m) == null, "no gas from an empty stack");
    }

    private void components13() {
        TileGrandMachine a = machine(GrandKind.COMPONENT, 2);
        check(GrandWork.of(GrandKind.COMPONENT) instanceof ComponentWork && a.parallel() > 1, "component gate");
        check(GrandWork.of(GrandKind.COMPONENT).start(a) == null, "empty line");
        if (MachineProfile.patterns()) {
            TileGrandMachine m = machine(GrandKind.MOLECULAR, 3);
            check(!m.pulls() && GrandWork.of(m.kind()).ticks(), "network-only pattern admission");
            check(m.getClass() != TileGrandMachine.class, "pattern tile specialization");
        }
    }

    private void research12() {
        TileGrandMachine a = machine(GrandKind.ASSEMBLY, 5);
        TileGrandMachine r = machine(GrandKind.RESEARCH, 2);
        SoloSelfTest.tier(a, 5);
        SoloSelfTest.tier(r, 8);
        check(GrandWork.of(GrandKind.ASSEMBLY) instanceof AssemblyWork && !a.pulls(), "assembly ordered feed");
        check(GrandWork.of(GrandKind.RESEARCH) instanceof ResearchWork && !r.pulls(), "station ordered feed");
        check(GrandWork.of(GrandKind.ASSEMBLY).start(a) == null, "no empty assembly");
        check(GrandWork.of(GrandKind.RESEARCH).ticks() && r.parallel() == 1, "metered station");
    }

    private void circuits11() {
        for (GrandKind k : new GrandKind[]{GrandKind.PCB, GrandKind.CIRCUIT_LINE}) {
            TileGrandMachine m = machine(k, 2);
            check(GrandWork.of(k) instanceof CircuitWork, k.title + " ordered worker");
            check(GrandWork.of(k).start(m) == null, k.title + " no empty run");
        }
    }

    private void masschain() {
        check(SoloWork.of(SoloKind.AMPLIFAB) instanceof MassWork && SoloWork.of(SoloKind.MASSFAB) instanceof MassWork
            && GrandWork.of(GrandKind.COPIER) instanceof MassWork, "Mass chain dispatch");
        check(GrandKind.COPIER.makes() && GrandKind.COPIER.modes().length == 2
            && !RecipeMaps.amplifierRecipes.getAllRecipes().isEmpty()
            && !RecipeMaps.industrialChiselRecipes.getAllRecipes().isEmpty(), "Carving, amplifier and target filter loaded");
        TileGrandMachine m = machine(GrandKind.COPIER, 2);
        SoloSelfTest.tier(m, 3);
        check(GrandWork.of(GrandKind.COPIER).start(m) == null && m.why == TileSoloMachine.BETTER_CORE,
            "Copier rejects an HV core");
    }

    private void gardens() {
        check(GrandWork.of(GrandKind.ARBOR) instanceof ArborWork, "Tree worker is available");
        if (!FarmWork.available()) return;
        check(FarmWork.donor(0) != null && FarmWork.donor(1) != null && FarmWork.donor(2) != null,
            "Crop manager, industrial farm and greenhouse ingredients exist");
        check(SoloWork.of(SoloKind.CROP_MANAGER) instanceof FarmWork, "Crop manager dispatch");
        for (GrandKind k : new GrandKind[]{GrandKind.FARM, GrandKind.GREENHOUSE, GrandKind.ARBOR}) {
            TileGrandMachine m = machine(k, 2);
            SoloSelfTest.tier(m, 1);
            check(GrandWork.of(k).start(m) == null && m.why == TileSoloMachine.BETTER_CORE, k.title + " voltage gate");
        }
    }

    private void orechain() {
        check(GrandWork.of(GrandKind.LAPIDARY) instanceof OreLine
            && GrandWork.of(GrandKind.LAPIDARY).pages().length == 8
            && GrandWork.of(GrandKind.MILL) instanceof OreFinishing
            && GrandWork.of(GrandKind.FROTH) instanceof OreFinishing
            && SoloWork.of(SoloKind.PROSPECTOR) instanceof Prospector, "Ore chain work dispatch");
        check(!RecipeMaps.millingRecipes.getAllRecipes().isEmpty()
            && !RecipeMaps.flotationCellRecipes.getAllRecipes().isEmpty(), "Milling and flotation recipes loaded");
        for (GrandKind k : new GrandKind[]{GrandKind.LAPIDARY, GrandKind.MILL, GrandKind.FROTH}) {
            TileGrandMachine m = machine(k, 2);
            SoloSelfTest.tier(m, 3);
            check(GrandWork.of(k).start(m) == null && m.why == TileSoloMachine.BETTER_CORE,
                k.title + " rejects sub-EV cores");
        }
    }

    private void rainspire() {
        TileGrandMachine m = machine(GrandKind.RAIN, 2);
        m.overclock = 3;
        m.charge = 24;
        boolean ok = m.pour(new FluidStack(TileArcaneBoiler.steam(), 32001), true) == 32001;
        m.work();
        ok &= m.status == TileSoloMachine.BETTER_CORE && m.charge == 24;
        SoloSelfTest.tier(m, 3);
        m.work();
        ok &= m.level == 3 && m.charge == 0 && m.fluidOut[0] != null && m.fluidOut[0].amount == 200 && m.fluidIn[0].amount == 1;
        m.pour(new FluidStack(TileArcaneBoiler.steam(), 32000), true);
        m.work();
        ok &= m.level == 0 && m.fluidOut[0].amount == 350 && m.fluidIn[0].amount == 8001;
        m.work();
        ok &= m.fluidOut[0].amount == 400 && m.fluidIn[0].amount == 1;
        m.fluidOut[0].amount = m.fluidCap();
        m.pour(new FluidStack(TileArcaneBoiler.steam(), 32000), true);
        m.work();
        ok &= m.status == TileRecipeMachine.FULL && m.fluidIn[0].amount == 32001 && !m.inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection.UP) && m.injectEnergyUnits(net.minecraftforge.common.util.ForgeDirection.UP, 32, 1) == 0;
        check(ok, "Rainspire holds below HV, pays for a boosted tick, keeps the odd steam, goes on at 150 lots a tick, stops for a full tank and takes no EU");
        clear();
    }

    private void powerTurbines() {
        for (GrandKind k : new GrandKind[] { GrandKind.TEMPEST, GrandKind.STARFIRE }) {
            TileGrandMachine b = machine(k, 2);
            b.eu = 0;
            b.work();
            boolean ok = b.status == TileSoloMachine.BETTER_CORE;
            SoloSelfTest.tier(b, 3);
            b.eu = 0;
            PowerWork w = (PowerWork) GrandWork.of(k);
            net.minecraftforge.fluids.Fluid fuel = w.sample();
            ok &= fuel != null && !b.inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection.UP);
            if (fuel != null) {
                b.pour(new FluidStack(fuel, 1000), true);
                b.work();
                ok &= b.status == TileSoloMachine.ROTOR && b.fluidIn[0] != null && b.fluidIn[0].amount == 1000 && b.eu == 0;
            }
            check(ok, k.title + " checks the core and rotor before fuel payment");
            clear();
        }
    }

    private void thermalGates() {
        for (GrandKind k : new GrandKind[] { GrandKind.INFERNAL, GrandKind.RETORT }) {
            TileGrandMachine b = machine(k, 2);
            int need = k == GrandKind.RETORT ? 8 : 16;
            SoloSelfTest.tier(b, 3);
            b.eu = b.euCap();
            b.charge = 100;
            b.overclock = 3;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            b.job = j;
            j.total = 4000;
            j.power = 32;
            j.eut = 32;
            j.extra = new NBTTagCompound();
            j.extra.setInteger("PlanTier", 3);
            j.extra.setInteger("Kelvin", k == GrandKind.INFERNAL ? 2701 : 0);
            if (k == GrandKind.RETORT) j.extra.setInteger("RetortHeat", 2701);
            b.slots[0] = ItemList.Casing_Coil_Cupronickel.get(need);
            double eu = b.eu;
            b.work();
            boolean ok = b.status == TileSoloMachine.COLD && b.charge == 100 && j.done == 0 && b.eu == eu;
            b.slots[0] = ItemList.Casing_Coil_Kanthal.get(need - 1);
            b.work();
            ok &= b.status == TileSoloMachine.COILS && b.charge == 100 && j.done == 0;
            b.slots[0].stackSize++;
            b.work();
            ok &= b.job == j && j.done == 4 && b.charge == 76 && b.slots[0].stackSize == need;
            b.slots[0] = null;
            b.work();
            ok &= b.status == TileSoloMachine.COILS && j.done == 4 && b.charge == 76;
            b.job = null;
            check(ok, k.title + " rejects cold or incomplete coils and stalls without paying when the bank is removed");
            clear();
        }
    }

    private void kilns() {
        for (GrandKind k : new GrandKind[] { GrandKind.COKERY, GrandKind.BLOOM }) {
            TileGrandMachine b = machine(k, 2);
            SoloSelfTest.tier(b, 1);
            boolean ok = b.length == 3 && b.parallel() == 2 * k.each && b.euCap() == 0 && !b.inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection.UP);
            int[] at = Shape.offset(2, 0, k == GrandKind.COKERY ? 2 : 4, 1);
            world.setBlock(x0 + at[0], y + at[1], z0 + at[2], net.minecraft.init.Blocks.brick_block);
            b.check();
            ok &= b.length == 0;
            world.setBlockToAir(x0 + at[0], y + at[1], z0 + at[2]);
            b.check();
            ok &= b.length == 3;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            b.plan(j, 0, 1, 200);
            ok &= j.total == 200 * k.time && j.power == 0 && j.eut == 0;
            for (int lvl = 1; lvl <= 3; lvl++) {
                double cost = b.drain(lvl);
                ok &= GrandKilns.boost(lvl, cost - 1, cost) == 0 && GrandKilns.boost(lvl, cost, cost) == lvl;
            }
            check(ok, k.title + " has a clear shaft, no EU input and paid speed settings");
            clear();
        }
    }

    private void shapes() {
        String bad = "";
        int blocks = 0;
        for (GrandKind k : GrandKind.ALL) {
            for (int f = 2; f < 6; f++) {
                TileGrandMachine b = machine(k, f);
                if (b.length != k.shape.min() || b.kind() != k) {
                    bad += k + " facing " + f + " doesn't form; ";
                    clear();
                    continue;
                }
                List<int[]> at = new ArrayList<>();
                b.each((x, yy, z) -> at.add(new int[] { x, yy, z }));
                int own = 0;
                for (int[] p : at) if (world.getTileEntity(p[0], p[1], p[2]) instanceof TileMachinePart && ((TileMachinePart) world.getTileEntity(p[0], p[1], p[2])).machine() == b) own++;
                if (own != at.size()) bad += k + ": " + own + " of " + at.size() + " blocks know it; ";
                if (f == 2) blocks += at.size();
                // each kind of block taken out once, and put back
                java.util.Set<Integer> tried = new java.util.HashSet<>();
                b.slots[0] = new ItemStack(Items.diamond, 5);
                for (int[] p : at) {
                    int m = world.getBlockMetadata(p[0], p[1], p[2]) & 7;
                    if (!tried.add(m)) continue;
                    world.setBlockToAir(p[0], p[1], p[2]);
                    b.check();
                    boolean gone = b.length == 0;
                    world.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, m, 3);
                    b.check();
                    if (!gone || b.length == 0) bad += k + ": without its " + BlockGrandPart.PARTS[m] + (gone ? " doesn't form again; " : " is still whole; ");
                    if (!GrandShape.port(m) && f == 2) { // no hatch there
                        world.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, 0, 3);
                        b.check();
                        if (b.length > 0) bad += k + ": a hatch passes for its " + BlockGrandPart.PARTS[m] + "; ";
                        world.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, m, 3);
                        b.check();
                    }
                }
                if (b.slots[0] == null || b.slots[0].stackSize != 5) bad += k + " lost what it held; ";
                clear();
            }
        }
        check(bad.isEmpty(), GrandKind.ALL.length + " machines, facing each way: each forms, its blocks know it, it comes apart without any kind of block and forms again with it, and keeps what it holds ("
            + blocks + " blocks in all) (" + bad + ")");
    }

    private void hatches() {
        String bad = "";
        for (GrandKind k : GrandKind.ALL) {
            TileGrandMachine b = machine(k, 2);
            List<int[]> at = new ArrayList<>();
            b.each((x, yy, z) -> {
                if (GrandShape.port(world.getBlockMetadata(x, yy, z) & 7)) at.add(new int[] { x, yy, z });
            });
            if (at.size() != (k == GrandKind.BIO_CHAMBER ? 0 : k == GrandKind.PRECISE ? 7 : k == GrandKind.TRANSFORM ? 6 : k == GrandKind.FISHING ? 5 : k == GrandKind.DIGESTER ? 8 : k == GrandKind.CHEMICAL ? 2 : k == GrandKind.FUSION ? 21 : k == GrandKind.EXTREME ? 5 : k == GrandKind.THERMAL_BOILER ? 7 : PowerRules.rotating(k) ? 6 : k == GrandKind.THORIUM ? 6 : k == GrandKind.XL_EXCHANGER ? 5 : k == GrandKind.LAPOTRONIC ? 3 : k == GrandKind.ACTIVE_TRANSFORMER ? 3 : k == GrandKind.NEUTRAL_ENGINE ? 4 : k == GrandKind.EXOTHERMIC_HEARTH ? 8 : k == GrandKind.QUENCH ? 3 : k == GrandKind.ELECTRIC_IMPLOSION ? 6 : k == GrandKind.DEEP_RIG ? 4 : k == GrandKind.MEGA_CRACKER ? 8 : k == GrandKind.MASS_ARRAY ? 6 : k == GrandKind.ZYNGEN ? 5 : k == GrandKind.IMPLOSION ? 5 : k == GrandKind.FUEL_PROCESSING ? 7 : k == GrandKind.SPARGE ? 11 : (PowerRules.engine(k) || k == GrandKind.OXIDE) ? 4 : k == GrandKind.LARGE_REACTOR ? 5 : k == GrandKind.NAQUADAH_REFINERY ? 6 : 2)) bad += k + " has " + at.size() + " places for hatches; ";
            for (int h = 0; h < BlockGrandPart.HATCHES.length; h++) for (int[] p : at) {
                world.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, h, 3);
                b.check();
                if ((b.length > 0) != ((k != GrandKind.MANUAL && k != GrandKind.ACTIVE_TRANSFORMER) || h == BlockGrandPart.ENERGY)) bad += k + " with a " + BlockGrandPart.HATCHES[h] + "; ";
                world.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, k.kiln() ? GrandShape.TAP : GrandShape.SERVICE, 3);
            }
            clear();
        }
        check(bad.isEmpty(), "service positions match their hatch rules (step tower takes only energy) (" + bad + ")");
        // One way only
        TileGrandMachine b = machine(GrandKind.CRYO, 2);
        List<int[]> at = new ArrayList<>();
        b.each((x, yy, z) -> {
            if (GrandShape.port(world.getBlockMetadata(x, yy, z) & 7)) at.add(new int[] { x, yy, z });
        });
        int[] p = at.get(0), q = at.get(1);
        ItemStack hot = null;
        FluidStack cold = null;
        for (GTRecipe r : RecipeMaps.vacuumFreezerRecipes.getAllRecipes()) {
            if (hot == null && r.mEnabled && !r.mFakeRecipe && r.mInputs.length == 1 && r.mFluidInputs.length == 0 && r.mInputs[0] != null && r.mInputs[0].getItemDamage() != 32767) hot = r.mInputs[0].copy();
            if (cold == null && r.mEnabled && r.mFluidInputs.length > 0) cold = r.mFluidInputs[0].copy();
        }
        String wrong = "";
        int slot = TileSoloMachine.IN;
        for (int h = 0; h < 7; h++) {
            world.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, h, 3);
            b.check();
            TileMachineIO t = (TileMachineIO) world.getTileEntity(p[0], p[1], p[2]);
            fresh(b);
            b.eu = 0;
            b.slots[slot] = new ItemStack(Items.iron_ingot, 3);
            b.fluidOut[0] = new FluidStack(FluidRegistry.WATER, 500);
            boolean in = t.canInsertItem(0, hot, 1), give = t.getAccessibleSlotsFromSide(1).length > 0 && t.canExtractItem(slot, b.slots[slot], 1),
                fill = t.fill(ForgeDirection.UP, cold, false) > 0, drain = t.drain(ForgeDirection.UP, 100, false) != null,
                eu = ((IEnergyConnected) t).injectEnergyUnits(ForgeDirection.UP, 32, 1) > 0;
            if (in != (h == BlockGrandPart.ITEM_IN) || give != (h == BlockGrandPart.ITEM_OUT) || fill != (h == BlockGrandPart.FLUID_IN) || drain != (h == BlockGrandPart.FLUID_OUT)
                || eu != (h == BlockGrandPart.ENERGY)) wrong += BlockGrandPart.HATCHES[h] + " " + in + give + fill + drain + eu + "; ";
            if (h == BlockGrandPart.ENERGY && b.amps() != 2 * TileGrandMachine.AMPS) wrong += "amps " + b.amps() + "; ";
            if (h == BlockGrandPart.MAINTENANCE) {
                SoloSelfTest.tier(b, 9); // whatever its voltage
                b.eu = 0;
                put(b, hot, hot.stackSize);
                for (int i = 0; i < 25; i++) b.updateEntity();
                int with = world.getBlock(p[0], p[1], p[2])
                    .isProvidingWeakPower(world, p[0], p[1], p[2], 1);
                b.eu = b.euCap();
                b.slots[0] = null;
                b.job = null;
                b.changed = true;
                for (int i = 0; i < 25; i++) b.updateEntity();
                int without = world.getBlock(p[0], p[1], p[2])
                    .isProvidingWeakPower(world, p[0], p[1], p[2], 1);
                if (with != 15 || without != 0) wrong += "its signal " + with + ", " + without + " (status " + b.status + "); ";
            }
        }
        world.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, GrandShape.SERVICE, 3);
        b.check();
        TileMachineIO t = (TileMachineIO) world.getTileEntity(q[0], q[1], q[2]);
        fresh(b);
        b.ampTick = -1; // this tick's one amp went into the energy hatch
        b.slots[slot] = new ItemStack(Items.iron_ingot, 3);
        b.fluidOut[0] = new FluidStack(FluidRegistry.WATER, 500);
        b.eu = 0;
        String both = b.length + " " + (t.machine() == b) + t.canInsertItem(0, hot, 1) + t.canExtractItem(slot, b.slots[slot], 1) + (t.fill(ForgeDirection.UP, cold, false) > 0)
            + (t.drain(ForgeDirection.UP, 100, false) != null) + (((IEnergyConnected) t).injectEnergyUnits(ForgeDirection.UP, 32, 1) > 0);
        check(wrong.isEmpty() && !both.contains("false"), "a hatch lets only its own kind through, one more energy hatch is 16 more amps, a maintenance hatch signals when it can't work, and any plain block takes and gives everything ("
            + wrong + both + ")");
    }

    // ---- recipes --------------------------------------------------------------------------------------------------------------

    private static List<GTRecipe> some(RecipeMap<?> map, int n, boolean free) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : map.getAllRecipes()) {
            boolean ok = r.mEnabled && !r.mFakeRecipe && (free || r.mEUt > 0) && r.mDuration <= 200_000 && r.mEUt <= ItemVoltageCore.volts(ItemVoltageCore.MAX) && r.mFluidInputs.length <= TileGrandMachine.TANKS_IN
                && r.mFluidOutputs.length <= TileGrandMachine.TANKS_OUT && r.mSpecialItems == null && r.mInputs.length <= 9 && r.mOutputs.length <= 9
                && r.mInputs.length + r.mFluidInputs.length > 0 && r.mOutputs.length + r.mFluidOutputs.length > 0 && r.mSpecialValue > -100
                && r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.COMPRESSION_TIER, 0) == 0;
            for (ItemStack s : r.mInputs) ok &= s != null && s.stackSize * 2 <= SoloSelfTest.max(s) && s.getItemDamage() != 32767;
            for (ItemStack s : r.mOutputs) ok &= s != null && s.stackSize > 0 && s.stackSize * 2 <= SoloSelfTest.max(s);
            for (FluidStack f : r.mFluidInputs) ok &= f != null && f.amount > 0 && f.amount <= TileGrandMachine.FLUID_CAP / 2;
            for (FluidStack f : r.mFluidOutputs) ok &= f != null && f.amount > 0 && f.amount <= TileGrandMachine.FLUID_CAP / 2;
            if (ok) l.add(r);
        }
        List<GTRecipe> out = new ArrayList<>();
        n = Math.min(n, l.size());
        for (int i = 0; i < n; i++) out.add(l.get((int) ((long) i * l.size() / n)));
        return out;
    }

    /** Two of each of some of a map's recipes, whole. */
    private void run(TileGrandMachine b, String name, RecipeMap<?> map, int mode, boolean own) {
        int full = 0;
        String over = "";
        for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) {
            full++;
            if (r.mInputs.length > 9 || r.mOutputs.length > 9 && b.kind() != GrandKind.SEPARATORIUM || // a comb of 49: it goes into empty places
                 r.mFluidInputs.length > TileGrandMachine.TANKS_IN || r.mFluidOutputs.length > TileGrandMachine.TANKS_OUT)
                over += (r.mOutputs.length > 0 && r.mOutputs[0] != null ? r.mOutputs[0].getDisplayName() : "?") + " (" + r.mInputs.length + "/" + r.mOutputs.length + "/" + r.mFluidInputs.length + "/"
                    + r.mFluidOutputs.length + "); ";
        }
        List<GTRecipe> l = some(map, 30, own);
        int right = 0, other = 0;
        String bad = "";
        for (GTRecipe r : l) {
            fresh(b);
            b.mode = mode;
            int t = own ? 9 : SoloSelfTest.tierFor(r);
            if (b.kind().thermal()) t = Math.max(4, t);
            SoloSelfTest.tier(b, t);
            SoloSelfTest.load(b, r, 2);
            if (b.kind().thermal() && b.kind() != GrandKind.ALLOY_CRUCIBLE) {
                b.slots[TileRecipeMachine.IN - 1] = ItemList.Casing_Coil_Eternal.get(b.kind() == GrandKind.RETORT ? 8 : b.kind() == GrandKind.PYRO ? 12 : 16);
            }
            String what = (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + " at " + r.mEUt + " EU/t";
            b.updateEntity();
            if (!own && b.last != r) {
                other++;
                if (b.last == null) bad += "nothing for " + what + " (status " + b.status + "); ";
                continue;
            }
            finish(b);
            boolean ok = b.job == null && b.finished == 2;
            for (FluidStack f : b.fluidIn) ok &= f == null;
            for (int i = 0; i < r.mOutputs.length; i++) {
                int most = 0, least = 0;
                for (int q = 0; q < r.mOutputs.length; q++) if (r.mOutputs[q].getItem() == r.mOutputs[i].getItem()) {
                    most += 2 * r.mOutputs[q].stackSize;
                    if (r.getOutputChance(q) >= 10_000) least += 2 * r.mOutputs[q].stackSize;
                }
                int got = 0;
                for (int s = 9; s < 18; s++) if (b.slots[s] != null && b.slots[s].getItem() == r.mOutputs[i].getItem()) got += b.slots[s].stackSize;
                ok &= got >= least && got <= most;
            }
            for (int i = 0; i < r.mFluidOutputs.length; i++) if (r.getFluidOutputChance(i) >= 10_000) ok &= out(b, r.mFluidOutputs[i].getFluid()) >= 2 * r.mFluidOutputs[i].amount;
            if (ok) right++;
            else bad += what + " (" + b.finished + " done, status " + b.status + "); ";
        }
        if (full == 0 && b.kind() == GrandKind.MANUFACTORY) return; // a furnace makes its recipes when asked: see halls()
        check(right > 0 && bad.isEmpty() && right + other == l.size() && over.isEmpty(), name + ": " + right + " of GregTech's " + full + " recipes, 2 at once, use and give what they list (" + other
            + " share their inputs with another; no room for: " + over + ") (" + (bad.length() > 600 ? bad.substring(0, 600) : bad) + ")");
    }

    private void recipes() {
        for (GrandKind k : GrandKind.ALL) for (int mode = 0; mode < Math.max(1, k.modes().length); mode++) {
            RecipeMap<?> map = GrandRecipes.map(k, mode);
            if (map == null) continue;
            TileGrandMachine b = machine(k, 2);
            run(b, k.title + (k.modes().length > 0 ? " (" + k.modes()[mode] + ")" : ""), map, mode, k.kiln());
            if (mode == 0) { // how many at once
                String s = "";
                for (int t = 1; t <= ItemVoltageCore.MAX; t += 1) {
                    SoloSelfTest.tier(b, t);
                    if (b.parallel() != k.each * (1 + t) * (k == GrandKind.SEPARATORIUM ? TileGrandMachine.spun(t) : 1)) s += t + ": " + b.parallel() + "; ";
                }
                if (!s.isEmpty()) check(false, k.title + " at once " + s);
            }
            clear();
        }
    }

    private void tuned() {
        TileGrandMachine b = machine(GrandKind.CYCLOTRON, 2);
        run(b, "Cyclotron", RecipeMaps.cyclotronRecipes, 0, true);
        clear();
        b = machine(GrandKind.ACTIVATOR, 2);
        run(b, "Neutron Activator", GoodGeneratorRecipeMaps.neutronActivatorRecipes, 0, true);
        clear();
        b = machine(GrandKind.BASIN, 2);
        run(b, "Neutralization Basin", RecipeMaps.multiblockChemicalReactorRecipes, 0, true);
    }

    // ---- work of their own ------------------------------------------------------------------------------------------------------

    private void water() {
        TileGrandMachine b = machine(GrandKind.PURIFIER, 2);
        String bad = "";
        for (int n = 0; n < 8; n++) {
            fresh(b);
            b.mode = n;
            SoloSelfTest.tier(b, 11);
            GrandWater.Grade g = GrandWater.grade(n);
            pour(b, g.from, 10_000);
            b.updateEntity();
            boolean alone = b.job == null; // needs its dose, but the last lens or catalyst kinds
            if (!alone) bad += "grade " + (n + 1) + " for nothing; ";
            for (FluidStack f : g.fluids) pour(b, f, f.amount);
            for (ItemStack s : g.items) put(b, s, s.stackSize);
            if (n == 5) for (int i = 0; i < GrandWater.LENSES; i++) put(b, (ItemStack) gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitUVTreatment.LENS_ITEMS.get(i), 1);
            if (n == 7) {
                put(b, ItemList.Quark_Creation_Catalyst_Up.get(1), 1);
                put(b, ItemList.Quark_Creation_Catalyst_Charm.get(1), 1);
            }
            for (int i = 0; i < 9; i++) if (b.slots[i] != null && !b.valid(0, b.slots[i])) bad += "grade " + (n + 1) + " won't take " + b.slots[i].getDisplayName() + "; ";
            for (FluidStack f : b.fluidIn) if (f != null && !b.pours(f.getFluid())) bad += "nor " + f.getLocalizedName() + "; ";
            boolean ok = finish(b);
            if (!ok || out(b, g.to.getFluid()) != 9_000 || g.also != null && out(b, g.also.getFluid()) < g.also.amount) bad += "grade " + (n + 1) + ": " + out(b, g.to.getFluid()) + " (status " + b.status + "); ";
            int lenses = 0;
            for (int i = 0; i < 9; i++) if (b.slots[i] != null) lenses++;
            if (n == 5 && lenses != 3) bad += "it used up a lens; ";
            if (n == 7 && SoloSelfTest.out(b, ItemList.Quark_Creation_Catalyst_Unaligned.get(1)) != 2) bad += "the catalysts don't come back unaligned; ";
        }
        clear();
        b = machine(GrandKind.BASIN, 2);
        b.mode = 1;
        SoloSelfTest.tier(b, 9);
        GrandWater.Grade g = GrandWater.grade(3);
        pour(b, g.from, 5_000);
        for (FluidStack f : g.fluids) pour(b, f, f.amount);
        for (ItemStack s : g.items) put(b, s, s.stackSize);
        if (!finish(b) || out(b, g.to.getFluid()) != 4_500) bad += "the basin: " + out(b, g.to.getFluid()) + "; ";
        check(bad.isEmpty(), "Purification Array: all eight grades from the one before, 10,000 L at once for one dose, none without it; and the basin's grade 4 (" + bad + ")");
    }

    private void beam() {
        TileGrandMachine b = machine(GrandKind.BEAM, 2);
        GrandBeam w = (GrandBeam) GrandWork.of(GrandKind.BEAM);
        String bad = "";
        int right = 0;
        for (GrandBeam.Shot q : w.all()) {
            fresh(b);
            SoloSelfTest.tier(b, 10);
            put(b, q.mask, 1);
            int n = Math.min(8, Math.min(q.uses, 64 / q.wafer.stackSize));
            n = Math.min(n, 9 * 64 / Math.max(1, q.out.stackSize));
            put(b, q.wafer, n * q.wafer.stackSize);
            finish(b);
            int left = b.own.getInteger(net.minecraft.item.Item.itemRegistry.getNameForObject(q.mask.getItem()) + ":" + q.mask.getItemDamage());
            if (SoloSelfTest.out(b, q.out) == n * q.out.stackSize && left == q.uses - n && b.slots[0] == null) right++;
            else bad += q.out.getDisplayName() + " " + SoloSelfTest.out(b, q.out) + " of " + n * q.out.stackSize + ", " + left + " uses left; ";
        }
        SelfTest.log("Beam Line: " + w.all()
            .size() + " prints");
        check(right > 0 && bad.isEmpty(), "Beam Line: " + right + " wafers and masks: gives what GregTech's does for each wafer, and a mask lasts as long (" + (bad.length() > 600 ? bad.substring(0, 600) : bad) + ")");
    }

    private void air() {
        TileGrandMachine b = machine(GrandKind.COLLECTOR, 2);
        Fluid air = GrandAid.Collector.air(world);
        String s = "";
        for (int t = 1; t <= 5; t++) {
            fresh(b);
            SoloSelfTest.tier(b, t);
            b.updateEntity();
            int got = 0;
            for (int i = 0; i < 100; i++) {
                b.eu = b.euCap();
                b.updateEntity();
                got += out(b, air);
                Arrays.fill(b.fluidOut, null);
            }
            int want = 5 * 20_000 << t - 1;
            if (got != want) s += t + ": " + got + " of " + want + "; ";
        }
        check(s.isEmpty(), "Gas Collector: 20,000 L of air a second at LV, twice that each tier (" + s + ")");
    }

    private void heat() {
        TileGrandMachine b = machine(GrandKind.EXCHANGER, 2);
        pour(b, new FluidStack(FluidRegistry.LAVA, 1), 1_000_000);
        for (int i = 0; i < 40; i++) b.updateEntity();
        boolean dry = b.status == TileSoloMachine.NO_WATER && b.fluidIn[0].amount == 1_000_000;
        pour(b, new FluidStack(FluidRegistry.getFluid("ic2distilledwater"), 1), 1_000_000);
        b.eu = 0;
        for (int i = 0; i < 100; i++) b.updateEntity();
        int used = 1_000_000 - b.fluidIn[0].amount, steam = out(b, FluidRegistry.getFluid("steam")), rate = GrandAid.Exchanger.rate(b, gregtech.api.registries.LHECoolantRegistry.getCoolant("lava"));
        int cold = out(b, gregtech.api.registries.LHECoolantRegistry.getCoolant("lava")
            .getColdFluid());
        check(dry && used == rate * 5 && cold == used && steam > used * 70 && b.eu == 0, "Heat Exchanger: waits without water and does not explode; " + used / 5 + " L of lava a second to " + steam / 5 + " L of steam, on no EU ("
            + rate + ", " + cold + " cold)");
    }

    private void data() {
        TileGrandMachine b = machine(GrandKind.DATA_BANK, 2);
        SoloSelfTest.tier(b, 6);
        List<GTRecipe.RecipeAssemblyLine> all = GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes;
        GTRecipe.RecipeAssemblyLine r = all.get(all.size() / 2);
        ItemStack stick = ItemList.Tool_DataStick.get(1);
        AssemblyLineUtils.setAssemblyLineRecipeOnDataStick(stick, r);
        boolean takes = b.valid(0, stick) && !b.valid(0, ItemList.Tool_DataStick.get(1));
        b.slots[0] = stick;
        for (int i = 0; i < 40; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        boolean back = b.slots[0] == null && b.slots[TileSoloMachine.IN] != null, running = b.status == TileRecipeMachine.RUNNING;
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        TileGrandMachine c = new TileGrandMachine();
        c.readFromNBT(t);
        int saved = c.own.getIntArray("Knows").length;
        // Sent on the tick GregTech's own senders use
        WirelessDataStore.getWirelessDataSticks(OWNER);
        String note = GrandWork.of(GrandKind.DATA_BANK)
            .note(b);
        b.mode = 1;
        b.slots[0] = b.slots[TileSoloMachine.IN];
        b.slots[TileSoloMachine.IN] = null;
        for (int i = 0; i < 20; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        int left = b.own.getIntArray("Knows").length;
        check(takes && back && running && saved == 1 && left == 0 && b.status == TileRecipeMachine.IDLE, "Data Bank: learns a data stick's recipe, gives the stick back, keeps it saved, and forgets it again (" + takes + back
            + running + saved + left + ", " + note + ")");
    }

    private void cleanroom() {
        TileGrandMachine b = machine(GrandKind.CLEANROOM, 2);
        MachineShots.solo(world, x0 + 9, y, z0 - 6, SoloKind.CUTTER, 2);
        TileSoloMachine s = (TileSoloMachine) world.getTileEntity(x0 + 9, y, z0 - 6);
        for (int i = 0; i < 130; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        boolean on = s.getCleanroom() != null && s.getCleanroom()
            .isValidCleanroom() && s.getCleanroom()
                .getCleanness() == 10_000;
        b.eu = 0;
        for (int i = 0; i < 40; i++) b.updateEntity();
        boolean off = s.getCleanroom() == null || !s.getCleanroom()
            .isValidCleanroom();
        b.eu = b.euCap();
        for (int i = 0; i < 40; i++) b.updateEntity();
        boolean again = s.getCleanroom() != null && s.getCleanroom()
            .isValidCleanroom();
        world.setBlockToAir(x0, y, z0);
        check(on && off && again && s.getCleanroom() == null, "Cleanroom: a machine 9 blocks off is in one while it has power, not without, and not once it is broken (" + on + off + again + (s.getCleanroom() == null) + ")");
    }

    /** Over the nearest field with something in it. */
    private void well() {
        int cx = x0 >> 4, cz = z0 >> 4;
        FluidStack at = null;
        for (int r = 0; r < 60 && (at == null || at.getFluid() == null || at.amount <= 0); r++) {
            cx = (x0 >> 4) + r * 8;
            at = gregtech.common.UndergroundOil.undergroundOil(world, cx, cz, -1);
        }
        if (at == null || at.amount <= 0) {
            check(false, "a field of fluid within 480 chunks");
            return;
        }
        int x = (cx << 4) + 8, z = (cz << 4) + 4, h = 220;
        SelfTest.keepLoaded(world, cx - 1, cz - 1, cx + 1, cz + 1);
        MachineShots.grand(world, x, h, z, GrandKind.FLUID_RIG, 2, true);
        TileGrandMachine b = (TileGrandMachine) world.getTileEntity(x, h, z);
        b.check();
        String s = "";
        long last = 0;
        for (int t = 1; t <= 6; t++) {
            fresh(b);
            SoloSelfTest.tier(b, t);
            long got = 0;
            for (int i = 0; i < 100; i++) {
                b.eu = b.euCap();
                b.updateEntity();
                got += out(b, at.getFluid());
                Arrays.fill(b.fluidOut, null);
            }
            if (got <= last && t != 4 || got == 0) s += "at " + t + " no more than before; ";
            last = got;
            SelfTest.log("Fluid Drilling Station, core " + t + ": " + got / 5 + " L a second");
        }
        String note = GrandWork.of(GrandKind.FLUID_RIG)
            .note(b);
        for (int i = x - 8; i < x + 8; i++) for (int j = h; j < h + 6; j++) for (int l = z - 1; l < z + 8; l++) if (!world.isAirBlock(i, j, l)) world.setBlock(i, j, l, Blocks.air, 0, 2);
        TileGrandMachine d = machine(GrandKind.FLUID_RIG, 2);
        FluidStack here = gregtech.common.UndergroundOil.undergroundOil(world, x0 >> 4, z0 >> 4, -1);
        d.updateEntity();
        boolean dry = here != null && here.amount > 0 || d.status == TileSoloMachine.DRY;
        check(s.isEmpty() && dry, "Fluid Drilling Station: " + note + ", " + at.amount + " L there; more with each core, and it says so where there is nothing (" + s + dry + ")");
    }

    private void ore() {
        TileGrandMachine b = machine(GrandKind.ORE_RIG, 2);
        ItemStack kind = null;
        for (ItemStack s : net.minecraftforge.oredict.OreDictionary.getOres("oreIron")) if (kind == null && Block.getBlockFromItem(s.getItem()) != Blocks.air) {
            gregtech.common.ores.OreInfo<?> i = gregtech.common.ores.OreManager.getOreInfo(Block.getBlockFromItem(s.getItem()), s.getItemDamage());
            if (i != null && i.isNatural) kind = s;
            if (i != null) i.close();
        }
        if (kind == null) {
            check(false, "a natural iron ore to mine");
            return;
        }
        // The first chunk it looks in; a few below it
        int cx = (x0 >> 4) - 3, cz = (z0 >> 4) - 3, n = 0, oy = Math.min(40, b.yCoord - 6);
        b.updateEntity();
        boolean mud = b.status == TileSoloMachine.NO_MUD || b.status == TileSoloMachine.SEEKING;
        fresh(b);
        ((net.minecraft.world.gen.ChunkProviderServer) world.getChunkProvider()).loadChunk(cx, cz); // a server may only load on request
        for (int i = 0; i < 6; i++) world.setBlock((cx << 4) + 5, oy, (cz << 4) + 3 + i, Block.getBlockFromItem(kind.getItem()), kind.getItemDamage(), 2);
        pour(b, new FluidStack(GrandDrills.Ore.fluid(), 1), 400_000);
        int had = 400_000;
        for (int i = 0; i < 40_000 && world.getBlock((cx << 4) + 5, oy, (cz << 4) + 8) != Blocks.cobblestone && b.status != TileRecipeMachine.FULL; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        for (int i = 0; i < 6; i++) {
            Block q = world.getBlock((cx << 4) + 5, oy, (cz << 4) + 3 + i);
            if (gregtech.common.ores.OreManager.getOreInfo(q, world.getBlockMetadata((cx << 4) + 5, oy, (cz << 4) + 3 + i)) == null) n++;
            world.setBlock((cx << 4) + 5, oy, (cz << 4) + 3 + i, Blocks.stone, 0, 2);
        }
        int crushed = 0;
        String what = "";
        for (int i = 9; i < 18; i++) if (b.slots[i] != null) {
            crushed += b.slots[i].stackSize;
            what += b.slots[i].stackSize + " " + b.slots[i].getDisplayName() + ", ";
        }
        int used = had - (b.fluidIn[0] == null ? 0 : b.fluidIn[0].amount);
        String note = GrandWork.of(GrandKind.ORE_RIG)
            .note(b);
        check(mud && n > 0 && crushed > 0 && used >= n * 2000, "Ore Drilling Rig: finds ore under it, takes " + n + " of 6 so far, " + used + " L of fluid: " + what + "(" + note + ", status " + b.status + ", chunk " + cx + " " + cz + " at " + oy + ", loaded " + world.getChunkProvider().chunkExists(cx, cz) + ")");
    }

    private void saving() {
        String bad = "";
        for (GrandKind k : GrandKind.ALL) {
            TileGrandMachine b = machine(k, 3);
            SoloSelfTest.tier(b, 5);
            b.mode = 0;
            for (int i = 0; i < 5; i++) b.updateEntity();
            for (int i = 0; i < b.fluidIn.length; i++) b.fluidIn[i] = new FluidStack(FluidRegistry.WATER, 100 + i);
            for (int i = 0; i < b.fluidOut.length; i++) b.fluidOut[i] = new FluidStack(FluidRegistry.LAVA, 3_000_000 + i);
            b.setTag(TileSoloMachine.TAG_FLUID_OUT, "somewhere");
            NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
            b.writeToNBT(t);
            TileGrandMachine c = k == GrandKind.MOLECULAR && MachineProfile.patterns() ? MolecularBridge.create() : new TileGrandMachine();
            c.readFromNBT(t);
            c.writeToNBT(u);
            if (!t.equals(u) || c.tier() != 5 || c.fluidOut[11] == null || c.fluidOut[11].amount != 3_000_011) bad += k + "; ";
            clear();
        }
        check(bad.isEmpty(), "each saved and loaded: the same (" + bad + ")");
    }

    private void speed() {
        StringBuilder s = new StringBuilder();
        double all = 0, worst = 0;
        for (GrandKind k : GrandKind.ALL) {
            TileGrandMachine b = machine(k, 2);
            SoloSelfTest.tier(b, 5);
            for (int i = 0; i < 2000; i++) {
                b.eu = b.euCap();
                b.updateEntity();
            }
            long t0 = System.nanoTime();
            for (int i = 0; i < 4000; i++) {
                b.eu = b.euCap();
                b.updateEntity();
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 4000;
            all += us;
            worst = Math.max(worst, us);
            s.append(String.format("%s %.1f, ", k.id, us));
            clear();
        }
        SelfTest.log("microseconds a tick: " + s);
        check(all / GrandKind.ALL.length < 20 && worst < 200, String.format("one of each with nothing to do costs %.1f microseconds a tick, the most %.1f", all / GrandKind.ALL.length, worst));
    }
}
