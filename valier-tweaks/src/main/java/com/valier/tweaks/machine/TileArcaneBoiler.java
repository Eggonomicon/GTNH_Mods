package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.PipeTags;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.ChannelAccess;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.18.0: the Arcane Boiler's controller, which is the whole machine: its other blocks only point here. Against
 * Railcraft's largest boiler (36 high pressure tanks on 9 fireboxes, measured in this pack: 1,440 mB of steam a tick for
 * 19.8 burn ticks), one 5 long (50 blocks) makes 2,160 mB, burns a fifth less fuel for each mB, is hot in 4 minutes instead of hours, burns nothing while its steam
 * tank is full, and never explodes.
 * <p>
 * A tick is arithmetic on a few numbers. Its blocks are looked at when one changes, its neighbours when one of them does
 * (and every 5 seconds), its tags twice a second.
 */
public class TileArcaneBoiler extends TileMachineIO {

    public static final int FUEL_SLOTS = 4, SLOTS = 6, FILTERS = 6, LEVELS = 4;
    static final int[] ALL = { 0, 1, 2, 3, 4, 5 };
    /** mB of steam a tick for each block of length behind the front, hot, not overclocked. */
    public static final double STEAM_RATE = 540;
    /** Railcraft's largest boiler in this pack: 19.8 burn ticks for 1,440 mB. Ours: a fifth less. */
    public static final double FUEL_PER_MB = 19.8 / 1440 * 0.8;
    public static final int STEAM_PER_WATER = 160;
    public static final double MAX_HEAT = 1000, BOILING = 100, COLD = 20;
    static final double HEAT_UP = 0.2, COOL = 0.05;
    /** By overclock level: how much more steam; ordinary fuel without magic; charge a tick for each 4 blocks of length. */
    public static final int[] MULT = { 1, 2, 3, 4 };
    public static final double STOKED_FUEL = 2.5;
    public static final double[] DRAIN = { 0, 2, 4, 8 };
    public static final int CHARGE_CAP = 20_000, WATER_CAP = 32_000, LIQUID_CAP = 16_000, STEAM_PER_LENGTH = 4_000_000;
    public static final int OFF = 0, RUNNING = 1, HEATING = 2, NO_FUEL = 3, NO_WATER = 4, FULL = 5, STOPPED = 6;
    public static final int TAG_FUEL = 0, TAG_WATER = 1, TAG_STEAM = 2, TAG_MAGIC = 3, TAGS = 4;

    int facing = 2;
    /** 0: not finished. */
    int length;
    final ItemStack[] slots = new ItemStack[SLOTS];
    final ItemStack[] filter = new ItemStack[FILTERS];
    final String[] tags = { "", "", "", "" };
    double heat = COLD, burn, charge, saving;
    private double steamPart, waterPart;
    int water, steam, liquid;
    String liquidName = "", lastAspect = "";
    /** 0 always, 1 with a redstone signal, 2 without. */
    int redstone;
    int overclock;
    UUID owner;
    /** What it did last tick. */
    int status, level;
    double made;
    private int clock, checkIn = 10, scanIn = 1, turn;
    private final List<Object[]> around = new ArrayList<>();
    private String sent = "";
    private int sentComparator = -1;
    // The player's side, from the server.
    public int shownHeat, shownWater, shownSteam, shownCharge, shownLevel, shownStatus;
    public boolean shownFire;
    @SideOnly(Side.CLIENT)
    public Object look;

    // ---- the fluids it knows ------------------------------------------------------------------------------------------

    static Fluid steam() {
        return FluidRegistry.getFluid("steam");
    }

    static boolean isWater(Fluid f) {
        return f == FluidRegistry.WATER || f != null && "ic2distilledwater".equals(f.getName());
    }

    /** Burn ticks in a bucket (0: not a fuel). */
    static int liquidFuel(Fluid f) {
        return LiquidFuels.value(f);
    }

    /** Its chunk is gone while other chunks of it may still be there: nothing may go into it any more. */
    boolean unloaded;

    @Override
    public void onChunkUnload() {
        unloaded = true;
        super.onChunkUnload();
    }

    @Override
    public void validate() {
        unloaded = false;
        super.validate();
    }

    /** A neighbour found by {@link #scan} is still the one in the world (not from a chunk that was unloaded since). */
    private boolean there(TileEntity te) {
        if (!te.isInvalid() && worldObj.blockExists(te.xCoord, te.yCoord, te.zCoord)
            && worldObj.getTileEntity(te.xCoord, te.yCoord, te.zCoord) == te) return true;
        scanIn = 1;
        return false;
    }

    // ---- its blocks -------------------------------------------------------------------------------------------------

    @Override
    TileArcaneBoiler machine() {
        return length > 0 ? this : null;
    }

    /** A machine block was placed at x, y, z: unfinished boilers near it look again. */
    static void changedNear(World w, int x, int y, int z) {
        if (w.isRemote) return;
        int r = BoilerShape.MAX;
        for (int cx = x - r >> 4; cx <= x + r >> 4; cx++) for (int cz = z - r >> 4; cz <= z + r >> 4; cz++) {
            if (!w.blockExists(cx << 4, 0, cz << 4)) continue;
            for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                if (!(o instanceof TileArcaneBoiler)) continue;
                TileArcaneBoiler b = (TileArcaneBoiler) o;
                if (Math.abs(b.xCoord - x) <= r && Math.abs(b.zCoord - z) <= r && Math.abs(b.yCoord - y) <= 4) b.checkIn = 2;
            }
        }
    }

    void partGone() {
        if (length > 0) {
            unform();
            checkIn = 2;
        }
    }

    void lookAround() {
        if (scanIn > 3) scanIn = 3;
    }

    private void check() {
        int[] far = BoilerShape.offset(facing, 0, 1, BoilerShape.MAX - 1);
        if (!worldObj.checkChunksExist(Math.min(xCoord, xCoord + far[0]) - 1, yCoord, Math.min(zCoord, zCoord + far[2]) - 1,
            Math.max(xCoord, xCoord + far[0]) + 1, yCoord, Math.max(zCoord, zCoord + far[2]) + 1)) {
            checkIn = 40;
            return;
        }
        int l = BoilerShape.find(worldObj, xCoord, yCoord, zCoord, facing);
        if (l != length && length > 0) unform();
        if (l > 0) form(l);
    }

    private void form(int l) {
        boolean fresh = length != l;
        length = l;
        each((x, y, z) -> {
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileMachinePart) ((TileMachinePart) te).owner = this;
            int m = worldObj.getBlockMetadata(x, y, z);
            if (!BlockMachinePart.formed(m)) worldObj.setBlockMetadataWithNotify(x, y, z, m | BlockMachinePart.FORMED, 3);
        });
        water = Math.min(water, WATER_CAP);
        steam = Math.min(steam, steamCap());
        scanIn = 1;
        if (fresh) {
            sent = "";
            saveSoon();
        }
    }

    void unform() {
        each((x, y, z) -> {
            if (worldObj.getBlock(x, y, z) != ModBlocks.machinePart) return;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileMachinePart) ((TileMachinePart) te).owner = null;
            worldObj.setBlockMetadataWithNotify(x, y, z, worldObj.getBlockMetadata(x, y, z) & 7, 3);
        });
        length = 0;
        status = OFF;
        around.clear();
        sync();
        saveSoon();
    }

    interface At {

        void go(int x, int y, int z);
    }

    void each(At f) {
        int l = length;
        for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) {
            if (BoilerShape.part(a, h, d, l) < 0) continue;
            int[] o = BoilerShape.offset(facing, a, h, d);
            f.go(xCoord + o[0], yCoord + o[1], zCoord + o[2]);
        }
    }

    /**
     * Places missing blocks of a length from the player's inventory (creative: for nothing), as if by hand; returns how
     * many are still missing.
     */
    int build(EntityPlayer p, int l) {
        for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) {
            int k = BoilerShape.part(a, h, d, l);
            if (k < 0) continue;
            int[] o = BoilerShape.offset(facing, a, h, d);
            int x = xCoord + o[0], y = yCoord + o[1], z = zCoord + o[2];
            if (BoilerShape.is(worldObj, x, y, z, k) || y < 1 || y > 254 || !worldObj.blockExists(x, y, z)) continue;
            if (!worldObj.getBlock(x, y, z)
                .isReplaceable(worldObj, x, y, z) || !LootSpawners.mayChange(p, worldObj, x, y, z)) continue;
            if (!worldObj.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1))) continue;
            if (!p.capabilities.isCreativeMode && !takeFrom(p, k)) continue;
            worldObj.setBlock(x, y, z, ModBlocks.machinePart, k, 3);
        }
        p.inventoryContainer.detectAndSendChanges();
        checkIn = 1;
        return BoilerShape.missing(worldObj, xCoord, yCoord, zCoord, facing, l, null);
    }

    private static boolean takeFrom(EntityPlayer p, int kind) {
        for (int i = 0; i < p.inventory.mainInventory.length; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (s == null || s.getItem() != net.minecraft.item.Item.getItemFromBlock(ModBlocks.machinePart) || s.getItemDamage() != kind) continue;
            p.inventory.decrStackSize(i, 1);
            return true;
        }
        return false;
    }

    // ---- items and fluids in ------------------------------------------------------------------------------------------

    int steamCap() {
        return STEAM_PER_LENGTH * Math.max(1, length - 1);
    }

    /** An ordinary fuel its filter lets in. */
    boolean fuel(ItemStack s) {
        return s != null && s.getItem() != null && passes(s) && TileEntityFurnace.getItemBurnTime(s) > 0;
    }

    boolean passes(ItemStack s) {
        boolean any = false;
        for (ItemStack f : filter) {
            if (f == null) continue;
            any = true;
            if (f.getItem() == s.getItem() && f.getItemDamage() == s.getItemDamage()) return true;
        }
        return !any;
    }

    boolean valid(int slot, ItemStack s) {
        if (slot < 0 || slot >= SLOTS || s == null) return false;
        return slot < FUEL_SLOTS ? fuel(s) : MagicFuels.of(s) != null;
    }

    ItemStack take(int i, int n) {
        if (i < 0 || i >= SLOTS || slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        saveSoon();
        return out;
    }

    void put(int i, ItemStack s) {
        if (i < 0 || i >= SLOTS) return;
        slots[i] = s;
        saveSoon();
    }

    int pour(FluidStack f, boolean real) {
        if (f == null || f.amount <= 0 || f.getFluid() == null) return 0;
        if (isWater(f.getFluid())) {
            int n = Math.min(f.amount, WATER_CAP - water);
            if (real) water += Math.max(0, n);
            return Math.max(0, n);
        }
        if (liquidFuel(f.getFluid()) <= 0 || liquid > 0 && !f.getFluid()
            .getName()
            .equals(liquidName)) return 0;
        int n = Math.max(0, Math.min(f.amount, LIQUID_CAP - liquid));
        if (real && n > 0) {
            liquid += n;
            liquidName = f.getFluid()
                .getName();
        }
        return n;
    }

    FluidStack drainSteam(int max, boolean real) {
        int n = Math.min(max, steam);
        if (n <= 0 || steam() == null) return null;
        if (real) steam -= n;
        return new FluidStack(steam(), n);
    }

    FluidTankInfo[] tanks() {
        Fluid st = steam(), lq = liquid > 0 ? FluidRegistry.getFluid(liquidName) : null;
        return new FluidTankInfo[] {
            new FluidTankInfo(st == null || steam <= 0 ? null : new FluidStack(st, steam), steamCap()),
            new FluidTankInfo(water <= 0 ? null : new FluidStack(FluidRegistry.WATER, water), WATER_CAP),
            new FluidTankInfo(lq == null ? null : new FluidStack(lq, liquid), LIQUID_CAP) };
    }

    // ---- magic in -----------------------------------------------------------------------------------------------------

    boolean wantsCharge(double n) {
        return charge + n <= CHARGE_CAP;
    }

    /** Charge of a saving: the saving of the whole is the mean of what is in it. */
    void addCharge(double n, double save) {
        double total = charge + n;
        if (total <= 0) return;
        saving = (saving * charge + save * n) / total;
        charge = Math.min(CHARGE_CAP, total);
    }

    int addEssentia(String tag, int n) {
        MagicFuels.Fuel f = MagicFuels.ofAspect(tag);
        if (f == null) return 0;
        int k = (int) Math.min(n, (CHARGE_CAP - charge) / f.charge);
        if (k <= 0) return 0;
        addCharge(k * f.charge, f.saving);
        lastAspect = tag;
        return k;
    }

    void eatMagicNow() {
        for (int i = FUEL_SLOTS; i < SLOTS; i++) {
            MagicFuels.Fuel f = MagicFuels.of(slots[i]);
            while (f != null && slots[i] != null && wantsCharge(f.charge)) {
                addCharge(f.charge, f.saving);
                take(i, 1);
            }
        }
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    String scope() {
        return String.valueOf(TeamScope.of(owner));
    }

    /** A tag may name several channels: "charcoal, coal". */
    static String[] names(String tag) {
        return tag.isEmpty() ? new String[0] : tag.split("\\s*,\\s*");
    }

    private void pullTags() {
        String sc = null;
        if (!tags[TAG_FUEL].isEmpty()) {
            sc = scope();
            for (String n : names(tags[TAG_FUEL])) {
                ItemStack p = ChannelAccess.peekItem(sc, n);
                if (p != null && fuel(p)) {
                    int room = 0;
                    int at = -1;
                    for (int i = 0; i < FUEL_SLOTS && at < 0; i++) {
                        int r = slots[i] == null ? p.getMaxStackSize()
                            : same(slots[i], p) ? p.getMaxStackSize() - slots[i].stackSize : 0;
                        if (r > 0) {
                            at = i;
                            room = r;
                        }
                    }
                    if (at < 0 || at > 0 && slots[0] != null && slots[at] == null) continue; // one stack from tags is enough
                    ItemStack got = ChannelAccess.takeItem(sc, n, room);
                    if (got == null) continue;
                    if (slots[at] == null) slots[at] = got;
                    else slots[at].stackSize += got.stackSize;
                } else if (liquid < LIQUID_CAP / 2) {
                    FluidStack f = ChannelAccess.takeFluid(sc, n, x -> liquidFuel(x.getFluid()) > 0 && pour(x, false) > 0, LIQUID_CAP - liquid);
                    if (f != null) pour(f, true);
                }
            }
        }
        if (!tags[TAG_WATER].isEmpty() && water < WATER_CAP * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_WATER])) {
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> isWater(x.getFluid()), WATER_CAP - water);
                if (f != null) water += f.amount;
            }
        }
        if (!tags[TAG_MAGIC].isEmpty() && charge < CHARGE_CAP * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_MAGIC])) {
                MagicFuels.Fuel f = MagicFuels.of(ChannelAccess.peekItem(sc, n));
                if (f != null) {
                    ItemStack got = ChannelAccess.takeItem(sc, n, (int) ((CHARGE_CAP - charge) / f.charge));
                    if (got != null) addCharge((double) got.stackSize * f.charge, f.saving);
                    continue;
                }
                String a = ChannelAccess.peekEssentia(sc, n);
                MagicFuels.Fuel e = MagicFuels.ofAspect(a);
                if (e != null) addEssentia(a, ChannelAccess.takeEssentia(sc, n, (int) ((CHARGE_CAP - charge) / e.charge)));
            }
        }
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage() && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** Steam out: its steam tag's barrels and Wireless pipes first, then what touches its two upper rows and tanks. */
    private void pushSteam() {
        Fluid st = steam();
        if (st == null) return;
        if (!tags[TAG_STEAM].isEmpty()) {
            String sc = scope();
            for (String n : names(tags[TAG_STEAM])) {
                if (steam <= 0) return;
                steam -= ChannelAccess.putFluid(sc, n, new FluidStack(st, steam));
                if (steam > 0) steam -= PipeTags.push(worldObj, sc, n, new FluidStack(st, steam));
            }
        }
        int n = around.size();
        for (int i = 0; i < n && steam > 0; i++) {
            Object[] o = around.get((i + turn) % n);
            TileEntity te = (TileEntity) o[0];
            if (!there(te)) continue;
            if (te instanceof IFluidHandler && (Boolean) o[2])
                steam -= Math.max(0, Math.min(steam, ((IFluidHandler) te).fill((ForgeDirection) o[1], new FluidStack(st, steam), true)));
        }
        turn++;
    }

    /** What touches it: {tile, its side towards us, steam may go there}. */
    private void scan() {
        around.clear();
        int l = length;
        for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) {
            if (BoilerShape.part(a, h, d, l) == -2) continue;
            int[] o = BoilerShape.offset(facing, a, h, d);
            for (ForgeDirection s : ForgeDirection.VALID_DIRECTIONS) {
                int x = xCoord + o[0] + s.offsetX, y = yCoord + o[1] + s.offsetY, z = zCoord + o[2] + s.offsetZ;
                if (!worldObj.blockExists(x, y, z)) continue;
                TileEntity te = worldObj.getTileEntity(x, y, z);
                if (te == null || te instanceof TileMachineIO) continue;
                boolean essentia = Loader.isModLoaded("Thaumcraft") && Tc.is(te);
                if (te instanceof IFluidHandler || essentia) around.add(new Object[] { te, s.getOpposite(), h >= 1, essentia });
            }
        }
    }

    /** Thaumcraft's tubes don't push: like a jar, it draws. */
    private static final class Tc {

        static boolean is(TileEntity te) {
            return te instanceof thaumcraft.api.aspects.IEssentiaTransport;
        }

        static void draw(TileArcaneBoiler b) {
            for (Object[] o : b.around) {
                if (!(Boolean) o[3] || !b.there((TileEntity) o[0])) continue;
                thaumcraft.api.aspects.IEssentiaTransport t = (thaumcraft.api.aspects.IEssentiaTransport) o[0];
                ForgeDirection s = (ForgeDirection) o[1];
                if (!t.canOutputTo(s) || t.getEssentiaAmount(s) <= 0 || t.getSuctionAmount(s) >= 64 || t.getMinimumSuction() > 64) continue;
                thaumcraft.api.aspects.Aspect a = t.getEssentiaType(s);
                MagicFuels.Fuel f = a == null ? null : MagicFuels.ofAspect(a.getTag());
                if (f == null || !b.wantsCharge(f.charge)) continue;
                int got = t.takeEssentia(a, 1, s);
                if (got > 0) b.addEssentia(a.getTag(), got);
            }
        }
    }

    // ---- a tick -------------------------------------------------------------------------------------------------------

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            com.valier.tweaks.ValierTweaks.proxy.boilerTick(this);
            return;
        }
        clock++;
        if (checkIn > 0 && --checkIn == 0) check();
        if (length > 0) {
            if (--scanIn <= 0) {
                scan();
                scanIn = 100;
            }
            if (clock % 10 == 0) {
                pullTags();
                eatMagicNow();
                if (wantsCharge(50) && Loader.isModLoaded("Thaumcraft")) Tc.draw(this);
            }
            step();
            if (clock % 5 == 0 && steam > 0) pushSteam();
        } else heat = Math.max(COLD, heat - COOL);
        if (clock % 20 == 0) {
            sync();
            if (length > 0) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            int c = comparator();
            if (c != sentComparator) {
                sentComparator = c;
                worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
            }
        }
    }

    boolean allowed() {
        if (redstone == 0) return true;
        return worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord) == (redstone == 1);
    }

    /** Burn ticks and steam of a tick at full heat, for the menu and tests: {burn, steam, charge}. */
    double[] rates(int lvl, boolean magic) {
        int n = Math.max(0, length - 1);
        double steamMade = STEAM_RATE * n * MULT[lvl];
        double fuel = STEAM_RATE * n * FUEL_PER_MB * (lvl == 0 ? 1 : magic ? MULT[lvl] * (1 - saving) : STOKED_FUEL);
        return new double[] { fuel, steamMade, magic ? DRAIN[lvl] * n / 4 : 0 };
    }

    private void step() {
        made = 0;
        int lvl = overclock;
        boolean magic = lvl > 0 && charge >= DRAIN[lvl] * (length - 1) / 4;
        if (!magic && lvl > 1) lvl = 1;
        level = lvl;
        double[] r = rates(lvl, magic);
        boolean dry = water <= 0, full = steam >= steamCap();
        int want = !allowed() ? STOPPED : dry ? NO_WATER : full ? FULL : RUNNING;
        // Full or dry, it burns only to get hot; it stays hot for a while without.
        boolean fire = want == RUNNING || want != STOPPED && heat < MAX_HEAT * 0.98;
        if (fire && burn < r[0] && !addFuel(r[0])) {
            fire = false;
            if (want == RUNNING) want = NO_FUEL;
        }
        if (!fire) {
            heat = Math.max(COLD, heat - COOL);
            status = want;
            return;
        }
        burn -= r[0];
        if (magic) charge = Math.max(0, charge - r[2]);
        heat = Math.min(MAX_HEAT, heat + HEAT_UP * MULT[lvl]);
        if (heat >= BOILING && !dry && !full) {
            made = r[1] * heat / MAX_HEAT;
            steamPart += made;
            int whole = (int) Math.min(steamPart, steamCap() - steam);
            whole = (int) Math.min(whole, (water + waterPart) * STEAM_PER_WATER);
            steamPart = Math.min(steamPart - whole, 1);
            steam += whole;
            waterPart -= (double) whole / STEAM_PER_WATER;
            if (waterPart < 0) {
                int w = (int) Math.ceil(-waterPart);
                water = Math.max(0, water - w);
                waterPart += w;
            }
        }
        status = want == RUNNING && heat < MAX_HEAT * 0.98 ? HEATING : want;
    }

    /** Lights more: a fuel item, else liquid fuel; false when there isn't enough. */
    private boolean addFuel(double need) {
        for (int tries = 0; burn < need && tries < 64; tries++) {
            boolean got = false;
            for (int i = 0; i < FUEL_SLOTS && !got; i++) {
                ItemStack s = slots[i];
                int v = fuel(s) ? TileEntityFurnace.getItemBurnTime(s) : 0;
                if (v <= 0) continue;
                ItemStack left = s.getItem()
                    .getContainerItem(s);
                if (left != null && s.stackSize > 1) continue; // nowhere for its bucket
                take(i, 1);
                if (left != null) slots[i] = left.copy();
                burn += v;
                got = true;
            }
            if (!got && liquid > 0) {
                double per = liquidFuel(FluidRegistry.getFluid(liquidName)) / 1000.0;
                int n = per <= 0 ? 0 : (int) Math.min(liquid, Math.max(50, Math.ceil((need - burn) / per)));
                liquid -= n;
                burn += n * per;
                got = n > 0;
            }
            if (!got) return false;
        }
        return burn >= need;
    }

    int comparator() {
        return length <= 0 || steam <= 0 ? 0 : 1 + (int) (14.0 * steam / steamCap());
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    void setTag(int i, String text) {
        if (i < 0 || i >= TAGS) return;
        tags[i] = cleanTags(text);
        saveSoon();
    }

    public static final int MAX_TAGS_TEXT = 120;

    /** Several names with commas between, each cleaned as any tag. */
    static String cleanTags(String text) {
        StringBuilder out = new StringBuilder();
        for (String n : text == null ? new String[0] : text.split(",")) {
            n = FaceConfig.cleanTag(n);
            if (n.isEmpty() || out.length() + n.length() + 2 > MAX_TAGS_TEXT) continue;
            if (out.length() > 0) out.append(", ");
            out.append(n);
        }
        return out.toString();
    }

    void saveSoon() {
        if (worldObj != null) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    private NBTTagCompound shown() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("F", (byte) facing);
        t.setByte("L", (byte) length);
        t.setByte("S", (byte) status);
        t.setByte("O", (byte) (made > 0 || status == HEATING || status == RUNNING ? level + (charge > 0 && level > 0 ? 8 : 0) : 0));
        t.setBoolean("B", status == RUNNING || status == HEATING);
        t.setByte("H", (byte) (heat / 10));
        t.setByte("W", (byte) (water * 50L / WATER_CAP));
        t.setByte("St", (byte) (steam * 50L / steamCap()));
        t.setByte("C", (byte) (charge * 50 / CHARGE_CAP));
        return t;
    }

    private void sync() {
        String s = shown().toString();
        if (s.equals(sent)) return;
        sent = s;
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public Packet getDescriptionPacket() {
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, shown());
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        facing = t.getByte("F");
        length = t.getByte("L");
        shownStatus = t.getByte("S");
        shownLevel = t.getByte("O");
        shownFire = t.getBoolean("B");
        shownHeat = t.getByte("H");
        shownWater = t.getByte("W") * 2;
        shownSteam = t.getByte("St") * 2;
        shownCharge = t.getByte("C") * 2;
    }

    public int facing() {
        return facing;
    }

    public int length() {
        return length;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        int r = BoilerShape.MAX + 1;
        return AxisAlignedBB.getBoundingBox(xCoord - r, yCoord - 1, zCoord - r, xCoord + r + 1, yCoord + 6, zCoord + r + 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 160 * 160;
    }

    void dropAll() {
        for (int i = 0; i < SLOTS; i++) {
            if (slots[i] != null) worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, slots[i]));
            slots[i] = null;
        }
    }

    // ---- saving ---------------------------------------------------------------------------------------------------------

    private static NBTTagList stacks(ItemStack[] a) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < a.length; i++) if (a[i] != null) {
            NBTTagCompound t = a[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        return l;
    }

    private static void stacks(NBTTagList l, ItemStack[] a) {
        java.util.Arrays.fill(a, null);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int s = t.getByte("Slot");
            if (s >= 0 && s < a.length) a[s] = ItemStack.loadItemStackFromNBT(t);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Facing", (byte) facing);
        t.setByte("Length", (byte) length);
        t.setTag("Items", stacks(slots));
        t.setTag("Filter", stacks(filter));
        for (int i = 0; i < TAGS; i++) if (!tags[i].isEmpty()) t.setString("Tag" + i, tags[i]);
        t.setDouble("Heat", heat);
        t.setDouble("Burn", burn);
        t.setDouble("Charge", charge);
        t.setDouble("Saving", saving);
        t.setInteger("Water", water);
        t.setInteger("Steam", steam);
        t.setInteger("Liquid", liquid);
        t.setString("LiquidName", liquidName);
        t.setByte("Redstone", (byte) redstone);
        t.setByte("Overclock", (byte) overclock);
        if (owner != null) t.setString("Owner", owner.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        facing = t.getByte("Facing");
        if (facing < 2 || facing > 5) facing = 2;
        length = Math.max(0, Math.min(BoilerShape.MAX, t.getByte("Length")));
        stacks(t.getTagList("Items", 10), slots);
        stacks(t.getTagList("Filter", 10), filter);
        for (int i = 0; i < TAGS; i++) tags[i] = t.getString("Tag" + i);
        heat = Math.max(COLD, Math.min(MAX_HEAT, t.getDouble("Heat")));
        burn = t.getDouble("Burn");
        charge = Math.max(0, Math.min(CHARGE_CAP, t.getDouble("Charge")));
        saving = Math.max(0, Math.min(0.5, t.getDouble("Saving")));
        water = t.getInteger("Water");
        steam = t.getInteger("Steam");
        liquid = t.getInteger("Liquid");
        liquidName = t.getString("LiquidName");
        redstone = t.getByte("Redstone");
        overclock = Math.max(0, Math.min(LEVELS - 1, t.getByte("Overclock")));
        try {
            owner = t.hasKey("Owner") ? UUID.fromString(t.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
    }
}
