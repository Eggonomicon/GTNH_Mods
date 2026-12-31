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
public class TileArcaneBoiler extends TileMachine {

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
    public static final double[] DRAIN = { 0, 2, 4, 8 };
    public static final int CHARGE_CAP = 20_000, WATER_CAP = 1_024_000, LIQUID_CAP = 1_024_000, PULL = 64_000, STEAM_PER_LENGTH = 4_000_000;
    public static final int OFF = 0, RUNNING = 1, HEATING = 2, NO_FUEL = 3, NO_WATER = 4, FULL = 5, STOPPED = 6;
    public static final int TAG_FUEL = 0, TAG_WATER = 1, TAG_STEAM = 2, TAG_MAGIC = 3, TAGS = 4;

    double heat = COLD, burn;
    private double steamPart, waterPart;
    int water, steam, liquid;
    String liquidName = "";
    /** Steam of the last tick. */
    double made;
    private int turn;
    // The player's side, from the server.
    public int shownHeat, shownWater, shownSteam;

    public TileArcaneBoiler() {
        super(SLOTS, FILTERS, TAGS);
    }

    @Override
    public Shape shape() {
        return BoilerShape.SHAPE;
    }

    @Override
    public String title() {
        return "Arcane Boiler";
    }

    @Override
    TileArcaneBoiler machine() {
        return length > 0 ? this : null;
    }

    @Override
    int chargeCap() {
        return CHARGE_CAP;
    }

    @Override
    int magicSlot() {
        return FUEL_SLOTS;
    }

    @Override
    void formed() {
        water = Math.min(water, WATER_CAP);
        steam = Math.min(steam, steamCap());
    }

    @Override
    public boolean working() {
        return shownFire || status == RUNNING || status == HEATING;
    }

    @Override
    boolean click(EntityPlayer p) {
        return BlockArcaneBoiler.click(this, p);
    }

    // ---- the fluids it knows ------------------------------------------------------------------------------------------

    static Fluid steam() {
        return MachineProfile.steam();
    }

    static boolean isWater(Fluid f) {
        return f == FluidRegistry.WATER || f != null && "ic2distilledwater".equals(f.getName());
    }

    /** Burn ticks in a bucket (0: not a fuel). */
    static int liquidFuel(Fluid f) {
        return LiquidFuels.value(f);
    }

    // ---- items and fluids in ------------------------------------------------------------------------------------------

    int steamCap() {
        return STEAM_PER_LENGTH * Math.max(1, length - 1);
    }

    /** An ordinary fuel its filter lets in. */
    boolean fuel(ItemStack s) {
        return s != null && s.getItem() != null && passes(s) && TileEntityFurnace.getItemBurnTime(s) > 0;
    }

    /** Only what is left of a fuel (an empty bucket) comes out. */
    @Override
    boolean gives(int slot, ItemStack s) {
        return !valid(slot, s);
    }

    @Override
    boolean valid(int slot, ItemStack s) {
        if (slot < 0 || slot >= SLOTS || s == null) return false;
        return slot < FUEL_SLOTS ? fuel(s) : MagicFuels.of(s) != null;
    }

    @Override
    boolean pours(Fluid f) {
        return isWater(f) || liquidFuel(f) > 0;
    }

    @Override
    boolean drains(Fluid f) {
        return f == null || f == steam();
    }

    @Override
    FluidStack drain(FluidStack f, int max, boolean real) {
        return f != null && f.getFluid() != steam() ? null : drainSteam(max, real);
    }

    @Override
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

    @Override
    FluidTankInfo[] tanks() {
        Fluid st = steam(), lq = liquid > 0 ? FluidRegistry.getFluid(liquidName) : null;
        return new FluidTankInfo[] {
            new FluidTankInfo(st == null || steam <= 0 ? null : new FluidStack(st, steam), steamCap()),
            new FluidTankInfo(water <= 0 ? null : new FluidStack(FluidRegistry.WATER, water), WATER_CAP),
            new FluidTankInfo(lq == null ? null : new FluidStack(lq, liquid), LIQUID_CAP) };
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    @Override
    void pullTags() {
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
                } else if (liquid < PULL / 2) {
                    FluidStack f = ChannelAccess.takeFluid(sc, n, x -> liquidFuel(x.getFluid()) > 0 && pour(x, false) > 0, PULL - liquid);
                    if (f != null) pour(f, true);
                }
            }
        }
        if (!tags[TAG_WATER].isEmpty() && water < WATER_CAP * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_WATER])) {
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> isWater(x.getFluid()),
                    Math.min(WATER_CAP - water, (int) Math.max(PULL - water, ChannelAccess.fluidHeld(sc, n) / 4))); // the others that share it come first;
                if (f != null) water += f.amount;
            }
        }
        pullMagic(TAG_MAGIC, sc);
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

    // ---- a tick -------------------------------------------------------------------------------------------------------

    @Override
    void work() {
        step();
        if (clock % 5 == 0 && steam > 0) pushSteam();
    }

    @Override
    void idle() {
        heat = Math.max(COLD, heat - COOL);
    }

    /** Burn ticks and steam of a tick at full heat, for the menu and tests: {burn, steam, charge}. */
    double[] rates(int lvl, boolean magic) {
        int n = Math.max(0, length - 1);
        double steamMade = STEAM_RATE * n * MULT[lvl];
        double fuel = STEAM_RATE * n * FUEL_PER_MB * (magic ? 1 - saving : 1);
        return new double[] { fuel, steamMade, magic ? DRAIN[lvl] * n / 4 : 0 };
    }

    private void step() {
        made = 0;
        int lvl = overclock;
        boolean magic = lvl > 0 && charge >= DRAIN[lvl] * (length - 1) / 4;
        if (!magic) lvl = 0;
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

    @Override
    int comparator() {
        return length <= 0 || steam <= 0 ? 0 : 1 + (int) (14.0 * steam / steamCap());
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    /** 2.24.3: its steam tank is full and it is still hot: it waits with a low fire. */
    private boolean banked() {
        return status == FULL && heat >= BOILING;
    }

    /** The same, as a player's client knows it. */
    public boolean shownBanked() {
        return shownStatus == FULL && shownHeat * 10 >= BOILING;
    }

    @Override
    void show(NBTTagCompound t) {
        t.setByte("O", (byte) (made > 0 || status == HEATING || status == RUNNING || banked() ? level + (charge > 0 && level > 0 ? 8 : 0) : 0));
        t.setBoolean("B", status == RUNNING || status == HEATING);
        t.setByte("H", (byte) (heat / 10));
        t.setByte("W", (byte) (water * 50L / WATER_CAP));
        t.setByte("St", (byte) (steam * 50L / steamCap()));
    }

    @Override
    void see(NBTTagCompound t) {
        shownHeat = t.getByte("H");
        shownWater = t.getByte("W") * 2;
        shownSteam = t.getByte("St") * 2;
    }

    // ---- saving ---------------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setDouble("Heat", heat);
        t.setDouble("Burn", burn);
        t.setInteger("Water", water);
        t.setInteger("Steam", steam);
        t.setInteger("Liquid", liquid);
        t.setString("LiquidName", liquidName);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        heat = Math.max(COLD, Math.min(MAX_HEAT, t.getDouble("Heat")));
        burn = t.getDouble("Burn");
        water = t.getInteger("Water");
        steam = t.getInteger("Steam");
        liquid = t.getInteger("Liquid");
        liquidName = t.getString("LiquidName");
    }
}
