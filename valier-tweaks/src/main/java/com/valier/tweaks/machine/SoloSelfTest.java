package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.ICleanroomReceiver;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code valiertweaks selftest solomachines} (2.20.0): the 37 single block machines, in an empty corner of the test world:
 * their crafting, GregTech recipes run whole on each, tiers, time and EU, magic, voltage, cables, the cleanroom, ways in and
 * out, tags, saving, their cost a tick, and GregTech's own LV machines beside them.
 */
public class SoloSelfTest {

    static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-solo".getBytes());
    static final String CH = "selftest-solo-";
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 60) << 4, bz = (SelfTest.CZ + 50) << 4;
    int y, ticks;
    FakePlayer player;
    String scope;

    static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    public void start() {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 12;
        clear();
        ChannelRig.clear(CH);
        player = new FakePlayer(world, new GameProfile(OWNER, "SoloTester"));
        player.setPosition(bx - 5, y, bz - 5);
        scope = String.valueOf(TeamScope.of(OWNER));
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
        try {
            tests();
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] solomachines threw", t);
            check(false, "the single block machine checks ran without an exception (" + t + ")");
        }
        clear();
        ChannelRig.clear(CH);
        SelfTest.summary();
    }

    void tests() {
        blocks();
        recipes();
        special();
        tiers();
        magic();
        power();
        cleanroom();
        io();
        tags();
        saving();
        breaking();
        speed();
        compare();
    }

    void clear() {
        for (int x = bx - 2; x < bx + 44; x++) for (int z = bz - 2; z < bz + 44; z++) for (int h = y - 2; h < y + 4; h++)
            if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 8, 0, bz - 8, bx + 48, 256, bz + 48))) ((net.minecraft.entity.Entity) o).setDead();
    }

    TileSoloMachine machine(SoloKind k, int x, int z) {
        MachineShots.solo(world, x, y, z, k, 2);
        TileSoloMachine b = (TileSoloMachine) world.getTileEntity(x, y, z);
        b.owner = OWNER;
        fresh(b);
        return b;
    }

    static void fresh(TileSoloMachine b) {
        Arrays.fill(b.slots, null);
        Arrays.fill(b.filter, null);
        Arrays.fill(b.tags, "");
        Arrays.fill(b.fluidIn, null);
        Arrays.fill(b.fluidOut, null);
        b.charge = b.saving = b.carry = 0;
        b.overclock = b.redstone = b.circuit = b.mode = 0;
        b.job = null;
        b.last = null;
        b.finished = 0;
        b.changed = true;
        b.why = 0;
        b.eu = b.euCap();
        b.cleanroom = null;
        b.ledger = null;
        b.prospectAt = 0;
        b.prospectY = -1;
        b.farm = null;
        Arrays.fill(b.held, null);
        b.holding = false;
    }

    static void tier(TileSoloMachine b, int t) {
        b.slots[TileSoloMachine.CORE] = t < 2 ? null : new ItemStack(ModBlocks.voltageCore, 1, t);
        b.eu = b.euCap();
        b.changed = true;
    }

    static void run(TileSoloMachine b, int n) {
        for (int i = 0; i < n; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
    }

    // ---- blocks and crafting ------------------------------------------------------------------------------------------------

    void blocks() {
        String bad = "";
        for (SoloKind k : SoloKind.ALL) {
            if (SoloKind.genetics(k)) {
                if (FarmWork.available()) {
                    check(GeneticsWork.donor(k) != null && SoloWork.of(k) instanceof GeneticsWork, "crop donor and dispatch");
                    check(SoloWork.of(k).pages().length > 0 && !k.batches(), "crop recipe page, private batch");
                } else check(SoloWork.of(k) == null, "inactive crop route");
            }
            if (k == SoloKind.RAY_OVEN || k == SoloKind.FROST_PARLOUR) {
                check(SoloWork.of(k) instanceof KitchenWork && SoloWork.of(k).pages().length == 1, k + " kitchen page");
            }
            if (k == SoloKind.FURNACE) {
                check(SoloRecipes.map(k, 0) == gregtech.api.recipe.RecipeMaps.furnaceRecipes, "electric oven map");
            }
            if (PowerRules.solar(k)) {
                check(SoloWork.of(k) instanceof SolarWork && SoloWork.of(k).ticks(), k + " solar tick route");
                for (int face=0; face<6; face++) {
                    check(!PowerRules.input(k,0,2,face), "solar rejects EU");
                    check(PowerRules.output(k,0,2,face) == (k == SoloKind.SOLAR_PANEL && face == 2), "panel front");
                }
                check(PowerRules.voltage(k,0,8192,false) == (k == SoloKind.SOLAR_PANEL ? 8 : 0), "fixed output");
            }
            int n = k.ordinal();
            TileSoloMachine b = machine(k, bx + n % 8 * 2, bz + n / 8 * 2);
            if (RoutingWork.handles(k)) {
                check(SoloWork.of(k) instanceof RoutingWork && !b.pulls() && b.euCap() == 0, "fixed item routing");
                check(b.wants(new ItemStack(net.minecraft.init.Items.stick)) == 0, "unset ghost is closed");
                check(RoutingWork.donor(k) != null, "real routing donor");
            }
            if (k == SoloKind.GEOTHERMAL) {
                check(SoloWork.of(k) instanceof PowerWork && b.pulls(), "caldera accepts hot dust");
                check(PowerRules.source(k) && PowerRules.packets(k,0,false)==4, "caldera output");
            }
            if (k == SoloKind.AUTO_CHISEL || k == SoloKind.DRAWER_FRAMER) {
                check(FinishWork.available(k) && SoloWork.of(k) instanceof FinishWork && k.makes() == (k == SoloKind.AUTO_CHISEL), k.title + " has its mod");
                if (k == SoloKind.DRAWER_FRAMER) check(!b.pulls() && !b.valid(4, new ItemStack(net.minecraft.init.Blocks.planks)), "Inlay Bench: nothing in a fifth slot");
            }
            if (k == SoloKind.SEISMIC)
                check(b instanceof TileSurvey && TileSurvey.available() && !b.pulls() && b.machine()==null && b.room()==0 && b.getSizeInventory()==0, "owner survey");
            if (TileEngraving.handles(k)) check(b instanceof TileEngraving && TileEngraving.available(k) && !b.pulls() && b.getSizeInventory() == 0 && b.room() == 0, k.title + " is a bench without slots");
            if (PowerRules.isotope(k)) check(IsotopeWork.donor(k) != null && SoloWork.of(k) instanceof IsotopeWork && b.pulls() && b.volts() == ItemVoltageCore.volts(IsotopeWork.tier(k)), k.title + " has its own voltage");
            if (TileSignal.handles(k)) {
                check(b instanceof TileSignal && !b.pulls() && !b.burnsEssentia() && b.machine() == null && b.room() == 0 && b.euCap() == 0 && b.getSizeInventory() == 0, "signal block, no services");
                check(!((TileSignal) b).isArmed() && b.comparator() == 0, "signal off on placement");
            }
            if (PowerRules.vesper(k) != 0) {
                int t = PowerRules.vesper(k);
                check(MagicConverterWork.tier(k)==t && b.volts()==ItemVoltageCore.volts(t), "fixed Vesper voltage");
                check(SoloWork.of(k) instanceof MagicConverterWork && SoloWork.of(k).ticks(), "dedicated converter");
                check(PowerRules.source(k) && PowerRules.packets(k,0,true)==0 &&
                    PowerRules.packets(k,0,false)==4, "front output only");
                if (MagicConverterWork.available(k))
                    check(MagicConverterWork.donor(k).getItemDamage()==1122+t,"real infused generator");
            }
            if (k == SoloKind.LOCKER) {
                check(b.tier()==1 && b.volts()==32 && b.euCap()==10240 && b.room()==0,"locker LV rear only");
                check(b.amps()==16 && !b.pulls() && !b.burnsEssentia(),"locker no generic feed");
            }
            if (TesseractWork.handles(k)) {
                boolean anchor = k == SoloKind.TESSERACT_GENERATOR;
                check(b instanceof TileFold && b.tier() == 3 && b.euCap() == (anchor ? 65_536 : 0) && b.getSizeInventory() == 0 && !b.pulls(), "fold anchor and mirror");
            }
            if (k == SoloKind.BEAM) {
                check(b.tier()==3 && b.volts()==512 && b.euCap()==262144,"HV transmitter");
                check(b.amps()==20 && !b.pulls() && SoloWork.of(k) instanceof TransferWork,"beam control");
            }
            if (PowerRules.storm(k)) {
                boolean rod = k == SoloKind.LIGHTNING;
                check(rod || !b.pulls(), "no automatic enchantment feed");
                check(SoloWork.of(k) instanceof StormWork && SoloWork.of(k).ticks(), "storm tick dispatch");
                check(!b.burnsEssentia() && b.volts() == (rod ? 512 : 32) && b.euCap() == (rod ? StormWork.HV_CAP : StormWork.LV_CAP), "storm fixed storage");
                check(PowerRules.source(k) && PowerRules.packets(k, 0, true) == 0 && PowerRules.packets(k, 0, false) == (rod ? 512 : 8), "storm output only");
            }
            if (k == SoloKind.BIO_LAB)
                check(BioLabWork.available() && SoloWork.of(k) instanceof BioLabWork && b.parallel()==1,"one lab lane");
            if (GridWork.managed(k)) {
                check(SoloWork.of(k) instanceof GridWork && !b.pulls(), "grid dispatch");
                if (k == SoloKind.DIODE) {
                    check(GridWork.voltage(b, false) == 0, "unconfigured seal off");
                    b.circuit = 1;
                    check(GridWork.voltage(b, false) == 8 && GridWork.packets(b, false) == 1, "one ULV seal");
                    b.circuit = 0;
                }
                if (k == SoloKind.BUCK) check(GridWork.packets(b,true) == 0, "LV cannot run an IV converter");
                if (k == SoloKind.WET_TRANSFORMER)
                    check(GridWork.packets(b,true)==16 && GridWork.packets(b,false)==64, "full down");
            }
            if (k == SoloKind.CROP_SYNTH) check(b.amps() == 3 && b.ampsWanted(32) == 3, "seed synthesis needs 3 amps");
            ItemStack s = BlockSoloMachine.item(k, 1);
            List<ItemStack> drops = world.getBlock(b.xCoord, y, b.zCoord)
                .getDrops(world, b.xCoord, y, b.zCoord, world.getBlockMetadata(b.xCoord, y, b.zCoord), 0);
            if (b.kind() != k || b.tier() != (TesseractWork.handles(k) || k==SoloKind.BEAM ? 3 : PowerRules.vesper(k)>0 ? PowerRules.vesper(k) : k==SoloKind.LIGHTNING ? 3 : k==SoloKind.SEISMIC ? 4 : PowerRules.isotope(k) ? IsotopeWork.tier(k) : 1) || b.parallel() != (k==SoloKind.SEISMIC || k==SoloKind.BIO_LAB ? 1 : 1 + b.tier()) || b.length != 1 || drops.size() != 1 || !TileMachine.same(drops.get(0), s) || s.getDisplayName()
                .contains("tile.") || !s.getDisplayName()
                    .equals(k.title)) bad += k + " (" + s.getDisplayName() + "); ";
        }
        check(bad.isEmpty(), SoloKind.ALL.length + " machines: each placed as itself, LV with 2 recipes at once, drops itself, and has its name (" + bad + ")");
        clear();
        int made = 0, cores = 0;
        boolean[] recipeByTier = new boolean[ItemVoltageCore.MAX + 1];
        String none = "";
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out == null) continue;
            if (net.minecraft.block.Block.getBlockFromItem(out.getItem()) instanceof BlockSoloMachine) made++;
            if (out.getItem() == ModBlocks.voltageCore) {
                if (!ItemVoltageCore.is(out) || recipeByTier[out.getItemDamage()]) none += "bad core " + out.getItemDamage() + " ";
                else recipeByTier[out.getItemDamage()] = true;
                cores++;
            }
            else if (!(net.minecraft.block.Block.getBlockFromItem(out.getItem()) instanceof BlockSoloMachine)) continue;
            for (Object in : ((net.minecraftforge.oredict.ShapedOreRecipe) o).getInput()) if (in instanceof List && ((List<?>) in).isEmpty()) none += out.getDisplayName() + "; ";
        }
        check(SoloCrafting.MISSING.isEmpty() && made == SoloKind.ALL.length && cores == ItemVoltageCore.MAX - ItemVoltageCore.MIN + 1 && none.isEmpty(), "every machine and voltage core can be crafted (" + made + ", " + cores + "; missing " + SoloCrafting.MISSING + "; with a part nothing is " + none + ")");
    }

    // ---- recipes ------------------------------------------------------------------------------------------------------------

    static boolean circuit(ItemStack s) {
        return s.getItem() == ItemList.Circuit_Integrated.getItem();
    }

    /** Some of GT++'s recipes name foods that don't exist, which throw when asked. */
    static int max(ItemStack s) {
        try {
            return s.getMaxStackSize();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    static List<GTRecipe> some(RecipeMap<?> map, int n) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : map.getAllRecipes()) {
            boolean ok = r.mEnabled && !r.mFakeRecipe && r.mEUt > 0 && r.mDuration <= 100_000 && r.mEUt <= ItemVoltageCore.volts(ItemVoltageCore.MAX) && r.mFluidInputs.length <= 2 && r.mFluidOutputs.length <= 2
                && r.mSpecialItems == null && r.mInputs.length <= 9 && r.mOutputs.length <= 9 && r.mInputs.length + r.mFluidInputs.length > 0
                && r.mOutputs.length + r.mFluidOutputs.length > 0 && r.mSpecialValue > -100
                && r.getMetadataOrDefault(gregtech.api.util.GTRecipeConstants.COMPRESSION_TIER, 0) == 0;
            for (ItemStack s : r.mInputs) ok &= s != null && s.stackSize * 2 <= max(s) && s.getItemDamage() != 32767;
            for (ItemStack s : r.mOutputs) ok &= s != null && s.stackSize > 0 && s.stackSize * 2 <= max(s);
            for (FluidStack f : r.mFluidInputs) ok &= f != null && f.amount > 0 && f.amount <= 30_000;
            for (FluidStack f : r.mFluidOutputs) ok &= f != null && f.amount > 0 && f.amount <= 30_000;
            if (ok) l.add(r);
        }
        List<GTRecipe> out = new ArrayList<>();
        n = Math.min(n, l.size());
        for (int i = 0; i < n; i++) out.add(l.get((int) ((long) i * l.size() / n)));
        return out;
    }

    static int out(TileSoloMachine b, ItemStack s) {
        int n = 0;
        for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++) if (b.slots[i] != null && TileMachine.same(b.slots[i], s)) n += b.slots[i].stackSize;
        return n;
    }

    static int tierFor(GTRecipe r) {
        return ItemVoltageCore.requiredTier(r.mEUt);
    }

    /** What is needed for p of a recipe; things it doesn't use up once, a programmed circuit as its number. */
    static void load(TileSoloMachine b, GTRecipe r, int p) {
        int n = 0;
        for (ItemStack s : r.mInputs) {
            if (circuit(s)) {
                b.circuit = s.getItemDamage();
                continue;
            }
            b.slots[n] = s.copy();
            b.slots[n++].stackSize = s.stackSize == 0 ? 1 : s.stackSize * p;
        }
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            b.fluidIn[i] = r.mFluidInputs[i].copy();
            b.fluidIn[i].amount *= p;
        }
        b.changed = true;
    }

    /** Recipes of GregTech's that a machine has no room for: none should be left out. */
    static void rooms(String name, RecipeMap<?> map) {
        int n = 0, items = 0, fluids = 0, two = 0, hollow = 0, most = 0, cells = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe) continue;
            n++;
            if (r.mInputs.length > TileSoloMachine.IN || r.mOutputs.length > TileSoloMachine.OUT) items++;
            if (r.mFluidInputs.length > 2 || r.mFluidOutputs.length > 2) fluids++;
            if (r.mFluidInputs.length == 2 || r.mFluidOutputs.length == 2) two++;
            most = Math.max(most, Math.max(r.mFluidInputs.length, r.mFluidOutputs.length));
            boolean cell = false;
            for (ItemStack[] a : new ItemStack[][] { r.mInputs, r.mOutputs }) for (ItemStack s : a) {
                if (s == null) hollow++;
                else cell |= gregtech.api.util.GTUtility.getFluidForFilledItem(s, true) != null;
            }
            if (cell) cells++;
        }
        SelfTest.log(name + ": " + n + " recipes; " + items + " with too many items, " + fluids + " with too many fluids (most " + most + "), " + two + " with two, " + cells + " with cells, " + hollow
            + " empty places");
    }

    void recipes() {
        for (SoloKind k : SoloKind.ALL) for (int mode = 0; mode < Math.max(1, k.modes.length); mode++) if (SoloRecipes.map(k, mode) != null && !SoloRecipes.crafts(k, mode)) rooms(k.title + " " + mode, SoloRecipes.map(k, mode));
        int all = 0;
        for (SoloKind k : SoloKind.ALL) for (int mode = 0; mode < Math.max(1, k.modes.length); mode++) {
            if (SoloRecipes.crafts(k, mode) || SoloRecipes.map(k, mode) == null || k == SoloKind.FURNACE || k == SoloKind.RECYCLER) continue;
            RecipeMap<?> map = SoloRecipes.map(k, mode);
            String name = k.title + (k.modes.length > 0 ? " (" + k.modes[mode] + ")" : "");
            TileSoloMachine b = machine(k, bx + 10, bz + 10);
            List<GTRecipe> l = some(map, 40);
            int right = 0, other = 0;
            String bad = "";
            for (GTRecipe r : l) {
                fresh(b);
                b.mode = mode;
                tier(b, Math.max(k == SoloKind.DEHYDRATOR ? 2 : 1, tierFor(r)));
                load(b, r, 2);
                String what = (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + " at " + r.mEUt + " EU/t";
                for (ItemStack s : r.mInputs) if (!circuit(s) && !b.valid(0, s) && k.most == 0) bad += "no pipe may bring " + s.getDisplayName() + "; ";
                b.updateEntity();
                if (b.last != r) {
                    other++;
                    if (b.last == null) bad += "nothing for " + what + " (status " + b.status + "); ";
                    continue;
                }
                for (int i = 0; i < 100_000 && b.job != null; i++) {
                    b.eu = b.euCap();
                    b.updateEntity();
                }
                boolean ok = b.job == null && b.finished == 2;
                int n = 0;
                for (ItemStack s : r.mInputs) if (!circuit(s)) {
                    ok &= s.stackSize == 0 ? b.slots[n] != null && b.slots[n].stackSize == 1 : b.slots[n] == null;
                    n++;
                }
                ok &= b.fluidIn[0] == null && b.fluidIn[1] == null;
                for (int i = 0; i < r.mOutputs.length; i++) {
                    int most = 0, least = 0;
                    for (int q = 0; q < r.mOutputs.length; q++) if (TileMachine.same(r.mOutputs[q], r.mOutputs[i])) {
                        most += 2 * r.mOutputs[q].stackSize;
                        if (r.getOutputChance(q) >= 10_000) least += 2 * r.mOutputs[q].stackSize;
                    }
                    int got = out(b, r.mOutputs[i]);
                    ok &= got >= least && got <= most;
                }
                for (int i = 0; i < r.mFluidOutputs.length; i++) if (r.getFluidOutputChance(i) >= 10_000)
                    ok &= b.fluidOut[i] != null && b.fluidOut[i].amount == 2 * r.mFluidOutputs[i].amount;
                if (ok) right++;
                else bad += what + " (" + b.finished + " done, " + (b.job == null ? "idle" : "still running") + "); ";
            }
            all += right;
            check(right > 0 && bad.isEmpty() && right + other == l.size(), name + ": " + right + " GregTech recipes, 2 at once, use and give exactly what they list (" + other
                + " share their inputs with another) (" + (bad.length() > 600 ? bad.substring(0, 600) : bad) + ")");
            clear();
        }
        SelfTest.log(all + " recipes run whole on the single block machines");
    }

    /** Those whose recipes are made when asked for. */
    void special() {
        TileSoloMachine b = machine(SoloKind.FURNACE, bx + 10, bz + 10);
        b.slots[0] = new ItemStack(Blocks.iron_ore, 16);
        b.slots[1] = new ItemStack(Items.beef, 5);
        run(b, 2500);
        check(out(b, new ItemStack(Items.iron_ingot)) == 16 && out(b, new ItemStack(Items.cooked_beef)) == 5 && !b.valid(0, new ItemStack(Items.diamond)) && b.valid(0, new ItemStack(Items.porkchop)),
            "Arcane Furnace: smelts ore and food, and takes only what smelts (" + out(b, new ItemStack(Items.iron_ingot)) + ", " + out(b, new ItemStack(Items.cooked_beef)) + ")");
        clear();
        b = machine(SoloKind.RECYCLER, bx + 10, bz + 10);
        long scrap = 0;
        ItemStack junk = null;
        for (net.minecraft.block.Block q : new net.minecraft.block.Block[] { Blocks.cobblestone, Blocks.dirt, Blocks.sand, Blocks.gravel, Blocks.log, Blocks.stonebrick, Blocks.wool }) // some are blacklisted
            if (junk == null && gregtech.api.util.GTModHandler.getRecyclerOutput(new ItemStack(q), 0) != null) junk = new ItemStack(q, 64);
        if (junk == null) junk = new ItemStack(Blocks.dirt, 64);
        for (int i = 0; i < 40; i++) {
            b.slots[0] = junk.copy();
            b.changed = true;
            run(b, 400);
            for (int s = TileSoloMachine.IN; s < TileSoloMachine.IN + TileSoloMachine.OUT; s++) if (b.slots[s] != null) {
                scrap += b.slots[s].stackSize;
                b.slots[s] = null;
            }
        }
        check(b.finished > 200 && scrap > b.finished * .06 && scrap < b.finished * .2, "Arcane Recycler: " + scrap + " scrap out of " + b.finished + " " + junk.getDisplayName() + " (one in eight)");
        clear();
        b = machine(SoloKind.PACKAGER, bx + 10, bz + 10);
        String bad = "", what = "";
        for (int mode = 1; mode <= 2; mode++) {
            fresh(b);
            b.mode = mode;
            int can = 0, right = 0;
            int asked = 0; // each asks GTNH's whole crafting list
            for (Object o : net.minecraft.item.Item.itemRegistry) {
                if (can >= 20 || ++asked > 800) break;
                ItemStack in = new ItemStack((net.minecraft.item.Item) o, 36);
                GTRecipe r;
                try {
                    r = in.getMaxStackSize() == 64 ? SoloRecipes.craft(mode, in) : null;
                } catch (RuntimeException e) {
                    continue;
                }
                if (r == null) continue;
                can++;
                fresh(b);
                b.mode = mode;
                boolean takes = b.valid(0, in);
                b.slots[0] = in;
                b.changed = true;
                run(b, 1200);
                if (takes && out(b, r.mOutputs[0]) == 36 / (mode == 1 ? 4 : 9) * r.mOutputs[0].stackSize && b.slots[0] == null) right++;
                else bad += in.getDisplayName() + " to " + out(b, r.mOutputs[0]) + " " + r.mOutputs[0].getDisplayName() + "; ";
            }
            what += (mode == 1 ? "2x2" : ", 3x3") + ": " + right + " of " + can + " items";
            if (right == 0 || b.valid(0, new ItemStack(Items.saddle))) bad += "mode " + mode + "; ";
        }
        check(bad.isEmpty(), "Arcane Packaging Unit: crafting, " + what + " (" + bad + ")");
        clear();
    }

    // ---- tiers, power and magic --------------------------------------------------------------------------------------------------

    static GTRecipe bend;

    /** A plain bending recipe of up to 24 EU a tick, long enough to time. */
    static GTRecipe bending() {
        for (GTRecipe r : some(RecipeMaps.benderRecipes, 100_000)) if (r.mEUt >= 16 && r.mEUt <= 30 && r.mDuration >= 100 && r.mOutputs.length == 1) return r;
        return null;
    }

    /** {recipes, EU each} in n ticks with everything topped up. */
    static double[] measure(TileSoloMachine b, GTRecipe r, int n, boolean magic, boolean powered) {
        double eu = 0;
        long start = b.finished;
        for (int i = 0; i < n; i++) {
            load(b, r, 1);
            for (int s = 0; s < r.mInputs.length; s++) if (b.slots[s] != null && r.mInputs[s].stackSize > 0) b.slots[s].stackSize = 64;
            for (int f = 0; f < r.mFluidInputs.length; f++) b.fluidIn[f].amount = b.fluidCap();
            for (int s = TileSoloMachine.IN; s < TileSoloMachine.IN + TileSoloMachine.OUT; s++) b.slots[s] = null;
            b.eu = powered ? b.euCap() : 0;
            if (magic) b.charge = 15_000;
            double had = b.eu;
            b.updateEntity();
            eu += had - b.eu;
        }
        double did = b.finished - start;
        return new double[] { did, eu / Math.max(1, did) };
    }

    void tiers() {
        bend = bending();
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        String s = "";
        double before = 0;
        boolean ok = bend != null;
        for (int t = 1; t <= ItemVoltageCore.MAX; t++) {
            fresh(b);
            tier(b, t);
            double[] m = measure(b, bend, 4000, false, true);
            // GregTech's own machine: one recipe, half the time for each tier over the recipe's, four times the EU
            double gt = 4000 / Math.max(1, Math.ceil(bend.mDuration / Math.pow(2, t - 1)));
            s += String.format("%s %.1fx; ", ItemVoltageCore.NAME[t], m[0] / gt);
            ok &= b.parallel() == t + 1 && m[0] > gt * 1.2 && m[0] >= before && m[1] * m[0] / 4000 <= 2.01 * ItemVoltageCore.volts(t);
            before = m[0];
        }
        check(ok, "each voltage core: one more recipe at once, never over 2 amps, and always quicker than GregTech's machine of the tier (" + s + ")");
        fresh(b);
        double[] m = measure(b, bend, 20_000, false, true);
        double want = 20_000.0 * 2 / (bend.mDuration * TileSoloMachine.TIME), eu = bend.mEUt * bend.mDuration * TileSoloMachine.TIME * TileSoloMachine.POWER;
        check(Math.abs(m[0] / want - 1) < .03 && Math.abs(m[1] / eu - 1) < .03, String.format("at LV: %.0f recipes in 1,000 seconds (%.0f expected), %.0f EU each (%.0f; GregTech's: %d)", m[0], want, m[1], eu,
            bend.mEUt * bend.mDuration));
        clear();
    }

    void magic() {
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        double[] plain = measure(b, bend, 20_000, false, true);
        String s = "";
        boolean ok = true;
        for (int lvl = 1; lvl <= 3; lvl++) {
            fresh(b);
            b.overclock = lvl;
            double[] m = measure(b, bend, 20_000, true, true);
            s += String.format("x%d: %.2fx the recipes on %.2fx the EU a tick; ", lvl + 1, m[0] / plain[0], m[0] * m[1] / plain[0] / plain[1]);
            ok &= Math.abs(m[0] / plain[0] - (lvl + 1)) < .1 && Math.abs(m[0] * m[1] / plain[0] / plain[1] - 1) < .03;
        }
        fresh(b);
        b.overclock = 3;
        double[] m = measure(b, bend, 20_000, false, true);
        s += String.format("without magic: %.2fx, %.2fx the EU a tick", m[0] / plain[0], m[0] * m[1] / plain[0] / plain[1]);
        ok &= Math.abs(m[0] / plain[0] - 1) < .05 && Math.abs(m[1] / plain[1] - 1) < .03;
        check(ok, "overclock: " + s);
        fresh(b);
        m = measure(b, bend, 4000, true, false);
        check(m[0] > 0 && b.onMagic, "with no EU at all it runs on magical charge (" + (int) m[0] + " recipes)");
        fresh(b);
        b.eu = 0;
        load(b, bend, 2);
        for (int i = 0; i < 20; i++) b.updateEntity();
        check(b.status == TileSoloMachine.NO_POWER && b.finished == 0, "with neither it waits");
        clear();
    }

    void power() {
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        load(b, bend, 2);
        b.eu = 0;
        b.updateEntity();
        long none = b.injectEnergyUnits(ForgeDirection.UP, 128, 1);
        b.updateEntity();
        int why = b.status;
        long some = b.injectEnergyUnits(ForgeDirection.UP, 32, 64);
        check(none == 0 && why == TileSoloMachine.TOO_HIGH && b.eu <= 32 * 32 && some >= 1 && some <= 4 && world.getTileEntity(b.xCoord, y, b.zCoord) == b,
            "128 volts into an LV machine: refused, it says so, nothing explodes; at 32 volts it takes " + some + " amps");
        // GregTech's cable beside it; another machine, as this one had its amps for this tick
        b = machine(SoloKind.BENDER, bx + 16, bz + 10);
        load(b, bend, 2);
        b.updateEntity();
        IGregTechTileEntity c = place(gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.cableGt01, gregtech.api.enums.Materials.Tin, 1), b.xCoord + 1, b.zCoord);
        IMetaTileEntity mte = c == null ? null : c.getMetaTileEntity();
        int joined = mte instanceof MetaPipeEntity ? ((MetaPipeEntity) mte).connect(ForgeDirection.WEST) : -1;
        if (mte instanceof MetaPipeEntity) ((MetaPipeEntity) mte).mConnections |= ForgeDirection.EAST.flag;
        b.eu = 0;
        long took = 0;
        for (int i = 0; c != null && i < 5; i++) {
            ((TileEntity) c).updateEntity();
            took += c.injectEnergyUnits(ForgeDirection.EAST, 32, 1);
        }
        check(joined > 0 && took > 0 && b.eu > 0, "a GregTech tin cable connects to it and feeds it (" + joined + ", " + took + " amps, " + (int) b.eu + " EU)");
        ItemStack core = new ItemStack(ModBlocks.voltageCore, 2, 3);
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, core);
        b.click(player);
        boolean in = b.tier() == 3 && player.getHeldItem().stackSize == 1;
        player.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.voltageCore, 1, 5));
        b.click(player);
        boolean back = false;
        for (ItemStack s : player.inventory.mainInventory) back |= s != null && s.getItem() == ModBlocks.voltageCore && s.getItemDamage() == 3;
        check(in && b.tier() == 5 && back && b.volts() == 8192, "a right-click with a voltage core puts it in, and gives the old one back");
        Arrays.fill(player.inventory.mainInventory, null);
        clear();
    }

    IGregTechTileEntity place(ItemStack s, int x, int z) {
        world.setBlockToAir(x, y, z);
        ((net.minecraft.item.ItemBlock) s.getItem()).placeBlockAt(s, player, world, x, y, z, 1, .5F, 1, .5F, 0);
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof IGregTechTileEntity ? (IGregTechTileEntity) te : null;
    }

    static final class Room implements ICleanroom {

        int clean = 10_000;

        @Override
        public int getCleanness() {
            return clean;
        }

        @Override
        public boolean isValidCleanroom() {
            return clean > 0;
        }

        @Override
        public void pollute() {}
    }

    void cleanroom() {
        GTRecipe r = null;
        SoloKind k = SoloKind.CUTTER;
        for (SoloKind q : new SoloKind[] { SoloKind.CUTTER, SoloKind.ENGRAVER, SoloKind.CIRCUIT, SoloKind.REACTOR, SoloKind.AUTOCLAVE }) for (GTRecipe g : SoloRecipes.map(q, 0)
            .getAllRecipes()) {
            boolean ok = r == null && g.mEnabled && !g.mFakeRecipe && g.mSpecialValue == -200 && g.mInputs.length <= 6 && g.mFluidInputs.length <= 2 && g.mOutputs.length > 0 && g.mSpecialItems == null;
            for (ItemStack s : g.mInputs) ok &= s != null && s.getItemDamage() != 32767 && s.stackSize * 2 <= max(s);
            if (ok) {
                r = g;
                k = q;
            }
        }
        if (r == null) {
            check(false, "a cleanroom recipe to test with");
            return;
        }
        TileSoloMachine b = machine(k, bx + 10, bz + 10);
        tier(b, tierFor(r));
        load(b, r, 2);
        run(b, 3);
        boolean refused = b.job == null && b.status == TileSoloMachine.NO_CLEANROOM;
        ICleanroomReceiver in = com.gtnewhorizon.gtnhlib.capability.Capabilities.getCapability(b, ICleanroomReceiver.class);
        if (in != null) in.setCleanroom(new Room());
        run(b, 3);
        check(refused && in == b && (b.job != null || b.finished > 0), "a cleanroom recipe (" + r.mOutputs[0].getDisplayName() + " in the " + k.title + ") is refused outside, with the reason; GregTech's cleanroom finds the machine, and there it runs");
        clear();
    }

    // ---- in and out -----------------------------------------------------------------------------------------------------------

    void io() {
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        ItemStack in = bend.mInputs[0].copy();
        in.stackSize = 64;
        boolean sides = true;
        for (int s = 0; s < 6; s++) sides &= b.canInsertItem(0, in, s) && b.getAccessibleSlotsFromSide(s).length > 0;
        check(sides && b.isItemValidForSlot(0, in) && !b.isItemValidForSlot(0, new ItemStack(Items.egg)) && !b.isItemValidForSlot(TileSoloMachine.IN, in)
            && !b.isItemValidForSlot(TileSoloMachine.CORE, new ItemStack(ModBlocks.voltageCore, 1, 2)) && b.isItemValidForSlot(TileSoloMachine.IN + TileSoloMachine.OUT, new ItemStack(Items.blaze_powder)),
            "every side takes what it can use and magic, not eggs, and pipes can't touch its core");
        // Real hoppers: one on top, one under it
        world.setBlock(b.xCoord, y + 1, b.zCoord, Blocks.hopper, 0, 3);
        world.setBlock(b.xCoord, y - 1, b.zCoord, Blocks.hopper, 2, 3);
        net.minecraft.tileentity.TileEntityHopper top = (net.minecraft.tileentity.TileEntityHopper) world.getTileEntity(b.xCoord, y + 1, b.zCoord),
            low = (net.minecraft.tileentity.TileEntityHopper) world.getTileEntity(b.xCoord, y - 1, b.zCoord);
        b.circuit = 0;
        for (ItemStack s : bend.mInputs) if (circuit(s)) b.circuit = s.getItemDamage();
        ItemStack ten = in.copy();
        ten.stackSize = Math.max(8, bend.mInputs[0].stackSize * 4);
        int feed = ten.stackSize;
        top.setInventorySlotContents(0, ten);
        int got = 0;
        for (int i = 0; i < 9000; i++) {
            top.updateEntity();
            low.updateEntity();
            b.eu = b.euCap();
            b.updateEntity();
        }
        for (int i = 0; i < low.getSizeInventory(); i++) if (low.getStackInSlot(i) != null && TileMachine.same(low.getStackInSlot(i), bend.mOutputs[0])) got += low.getStackInSlot(i).stackSize;
        int want = feed / bend.mInputs[0].stackSize * bend.mOutputs[0].stackSize;
        check(got == want, "a hopper on top feeds it and a hopper below empties it (" + got + " of " + want + ")");
        clear();
    }

    void tags() {
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        for (ItemStack s : bend.mInputs) if (circuit(s)) b.circuit = s.getItemDamage();
        int x = bx + 20, z = bz + 4;
        String err = "" + ChannelRig.items(world, x, y, z, OWNER, CH + "in", bend.mInputs[0], 2000) + ChannelRig.items(world, x + 1, y, z, OWNER, CH + "out", bend.mOutputs[0], 1)
            + ChannelRig.items(world, x + 2, y, z, OWNER, CH + "blaze", new ItemStack(Items.blaze_powder), 200);
        b.setTag(TileSoloMachine.TAG_IN, CH + "in");
        b.setTag(TileSoloMachine.TAG_OUT, CH + "out");
        b.setTag(TileSoloMachine.TAG_MAGIC, CH + "blaze");
        b.overclock = 3;
        run(b, 4000);
        long in = ChannelRig.items(scope, CH + "in"), out = ChannelRig.items(scope, CH + "out") - 1, blaze = ChannelRig.items(scope, CH + "blaze");
        check("nullnullnull".equals(err) && in < 2000 && out > 0 && Math.abs(out - b.finished * bend.mOutputs[0].stackSize) <= 64 && blaze < 200 && b.level == 3,
            "tags: what it needs, what it makes and its magic go by barrel (" + (2000 - in) + " in, " + out + " out, " + (200 - blaze) + " blaze powder, x" + (b.level + 1) + ")");
        clear();
        ChannelRig.clear(CH);
    }

    void saving() {
        TileSoloMachine b = machine(SoloKind.BENDER, bx + 10, bz + 10);
        tier(b, 4);
        load(b, bend, 4);
        run(b, 2);
        b.circuit = 7;
        b.facing = 5;
        b.setTag(TileSoloMachine.TAG_OUT, "somewhere");
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
        b.writeToNBT(t);
        TileSoloMachine c = new TileSoloMachine();
        c.readFromNBT(t);
        c.writeToNBT(u);
        check(t.equals(u) && c.tier() == 4 && c.circuit == 7 && c.facing == 5 && c.eu == b.eu, "saved in the middle of a job and loaded: the same");
        clear();
    }

    /** Broken when full: every slot and the core come out once; the filter's ghosts don't. */
    void breaking() {
        TileSoloMachine b = machine(SoloKind.MACERATOR, bx + 10, bz + 10);
        for (int i = 0; i < TileSoloMachine.CORE; i++) b.slots[i] = new ItemStack(net.minecraft.init.Items.iron_ingot, i + 1);
        tier(b, 5);
        for (int i = 0; i < b.filter.length; i++) b.filter[i] = new ItemStack(net.minecraft.init.Items.diamond);
        int want = TileSoloMachine.CORE * (TileSoloMachine.CORE + 1) / 2, iron = 0, cores = 0, other = 0;
        world.setBlockToAir(bx + 10, y, bz + 10);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx + 8, y - 2, bz + 8, bx + 13, y + 3, bz + 13))) {
            if (((net.minecraft.entity.Entity) o).isDead) continue; // what earlier checks cleared stays listed until the tick ends
            ItemStack s = ((net.minecraft.entity.item.EntityItem) o).getEntityItem();
            if (s.getItem() == net.minecraft.init.Items.iron_ingot) iron += s.stackSize;
            else if (s.getItem() == com.valier.tweaks.ModBlocks.voltageCore && s.getItemDamage() == 5) cores += s.stackSize;
            else other += s.stackSize;
        }
        check(iron == want && cores == 1 && other == 0, "broken when full: all it held comes out once, its voltage core too, and nothing from the filter (" + iron + " of " + want + ", " + cores + " core, " + other + " other)");
        clear();
    }

    void speed() {
        List<TileSoloMachine> l = new ArrayList<>();
        ChannelRig.items(world, bx + 40, y, bz + 40, OWNER, CH + "many", bend.mInputs[0], 30_000);
        ChannelRig.items(world, bx + 41, y, bz + 40, OWNER, CH + "all", bend.mOutputs[0], 1);
        for (int i = 0; i < 100; i++) {
            TileSoloMachine b = machine(i < 63 ? SoloKind.BENDER : SoloKind.ALL[i - 63], bx + i % 10 * 2, bz + i / 10 * 2);
            for (ItemStack s : bend.mInputs) if (circuit(s)) b.circuit = s.getItemDamage();
            if (i < 63) {
                b.setTag(TileSoloMachine.TAG_IN, CH + "many");
                b.setTag(TileSoloMachine.TAG_OUT, CH + "all");
            }
            l.add(b);
        }
        for (TileSoloMachine b : l) run(b, 1500);
        int n = 4000;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) for (TileSoloMachine b : l) {
            b.eu = 8192;
            b.updateEntity();
        }
        double us = (System.nanoTime() - t0) / 1000.0 / n / l.size();
        long did = 0;
        for (TileSoloMachine b : l) did += b.finished;
        check(us < 5 && did > 0, String.format("100 machines, 63 of them working on tags, cost %.2f microseconds a tick each (%.3f ms a tick for all; %d recipes)", us, us * l.size() / 1000, did));
        clear();
        ChannelRig.clear(CH);
    }

    // ---- GregTech's, beside ours --------------------------------------------------------------------------------------------------

    void compare() {
        compare(SoloKind.BENDER, ItemList.Machine_LV_Bender, bend);
        GTRecipe grind = null, press = null;
        for (GTRecipe r : some(RecipeMaps.maceratorRecipes, 100_000)) if (grind == null && r.mInputs.length == 1 && r.mInputs[0].stackSize == 1 && r.mEUt <= 30 && r.mDuration >= 200 && r.mDuration <= 600
            && RecipeMaps.maceratorRecipes.findRecipeQuery()
                .items(r.mInputs)
                .find() == r) grind = r;
        for (GTRecipe r : some(RecipeMaps.compressorRecipes, 100_000)) if (press == null && r.mInputs.length == 1 && r.mEUt <= 30 && r.mDuration >= 200 && r.mDuration <= 600) press = r;
        compare(SoloKind.MACERATOR, ItemList.Machine_LV_Macerator, grind);
        compare(SoloKind.COMPRESSOR, ItemList.Machine_LV_Compressor, press);
        beside(SoloKind.SIFTER, RecipeMaps.sifterRecipes);
        beside(SoloKind.ORE_WASHER, RecipeMaps.oreWasherRecipes);
    }

    /** Beside an LV machine of GregTech's by its recipe: one at a time, in its time, at its EU. */
    void beside(SoloKind k, RecipeMap<?> map) {
        GTRecipe r = null;
        for (GTRecipe q : some(map, 100_000)) if (r == null && q.mInputs.length > 0 && q.mInputs[0] != null && q.mInputs[0].stackSize <= 2 && q.mEUt <= 30 && q.mDuration >= 200 && q.mDuration <= 600) r = q;
        if (r == null) {
            check(false, "an LV recipe for " + k.does + " to compare with");
            return;
        }
        double gt = 6000.0 / r.mDuration, each = (double) r.mEUt * r.mDuration;
        double[] ours = measure(machine(k, bx + 10, bz + 10), r, 6000, false, true);
        check(ours[0] > gt * 2 && ours[1] < each * .9, String.format("beside GregTech's LV %s: %.0f recipes against %.0f in 5 minutes (%.1fx), %.0f EU each against %.0f", k.does, ours[0], gt, ours[0] / gt, ours[1], each));
        clear();
    }

    void compare(SoloKind k, ItemList theirs, GTRecipe r) {
        IGregTechTileEntity g = r == null ? null : place(theirs.get(1), bx + 20, bz + 20);
        if (g == null || !(g.getMetaTileEntity() instanceof MTEBasicMachine)) {
            check(false, "GregTech's own " + k.does + " to compare with");
            return;
        }
        MTEBasicMachine m = (MTEBasicMachine) g.getMetaTileEntity();
        g.setFrontFacing(ForgeDirection.NORTH);
        int slot = m.getInputSlot(), done = 0, n = 6000;
        for (int i = 0; i < n; i++) {
            for (int s = 0; s < r.mInputs.length; s++) {
                ItemStack in = r.mInputs[s].copy();
                in.stackSize = circuit(in) ? 1 : 64;
                g.setInventorySlotContents(slot + s, in);
            }
            g.increaseStoredEnergyUnits(512, true);
            ((TileEntity) g).updateEntity();
            ItemStack o = g.getStackInSlot(m.getOutputSlot());
            if (o != null) {
                done += o.stackSize;
                g.setInventorySlotContents(m.getOutputSlot(), null);
            }
        }
        double gt = done / (double) r.mOutputs[0].stackSize, each = (double) r.mEUt * r.mDuration; // it doesn't overclock an LV recipe
        TileSoloMachine b = machine(k, bx + 10, bz + 10);
        double[] ours = measure(b, r, n, false, true);
        check(gt > 0 && ours[0] > gt * 2 && ours[1] < each * .9, String.format("beside GregTech's LV %s: %.0f recipes against %.0f in 5 minutes (%.1fx), %.0f EU each against %.0f", k.does, ours[0], gt, ours[0] / Math.max(1, gt),
            ours[1], each));
        clear();
    }
}
