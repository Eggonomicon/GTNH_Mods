package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.19.0: Valier's steam multiblocks ({@link SteamKind}), in place of GregTech's. They run GregTech's own recipes up to LV:
 * 4 at once for each block of length behind the front (8, 16 or 24 at 3, 5 or 7 long), faster than its steel machines, on
 * less steam a recipe, and with <b>every</b> output of the recipe, byproducts too (GregTech's steam macerator gives only the
 * first).
 * <p>
 * Overclock works as the Arcane Boiler's: x2 to x4 on magical charge, on no more steam a tick. On magic the chance of
 * each second, third... output also rises ({@link #BONUS}), never over 100%: no recipe gives more than it lists, so mixing
 * and separating the same thing can't make matter.
 */
public class TileSteamMachine extends TileRecipeMachine {

    public static final int SLOTS = IN + OUT + MAGIC, TAG_STEAM = 4, TAG_MAGIC = 5, TAGS = 6, NO_STEAM = NO_POWER;
    /** Recipes at once for each block of length behind the front. */
    public static final int PARALLEL = 4;
    /** Length of a recipe beside GregTech's (its steel multiblocks: 0.8). */
    public static final double TIME = 0.64;
    /** mB of steam for each EU of a recipe (GregTech's steam multiblocks: 2). */
    public static final double STEAM_PER_EU = 1.6;
    /** Magical charge a tick at each level, for each 16 recipes at once. */
    public static final double[] DRAIN = { 0, 2, 4, 8 };
    public static final int STEAM_CAP = 1_000_000;
    /** 2.25.0: the Arcane Water Pump, a tick for each block of length after the first. */
    public static final int PUMP_RATE = SteamWaterPump.RATE;

    @Override
    int fluidCap() {
        return kind() == SteamKind.WATER_PUMP ? SteamWaterPump.CAP : super.fluidCap();
    }

    boolean pumpMagic;
    int steam;
    double steamPart;
    private int kind = -1;
    public int shownSteam;

    public TileSteamMachine() {
        super(SLOTS, TAGS);
    }

    public SteamKind kind() {
        if (worldObj != null) kind = getBlockMetadata();
        return SteamKind.of(kind);
    }

    @Override
    public Shape shape() {
        return LongShape.SHAPE;
    }

    @Override
    public String title() {
        return kind().title;
    }

    @Override
    boolean mixes() {
        return kind().mixes();
    }

    @Override
    boolean wet() {
        return kind().wet();
    }

    @Override
    int modes() {
        return MachineProfile.gregTech() ? kind().modes.length : 0;
    }

    @Override
    public int parallel() {
        return PARALLEL * Math.max(0, length - 1);
    }

    @Override
    public long volts() {
        return SteamRecipes.VOLTAGE;
    }

    @Override
    int atOnce(int eut, int amps, int p) {
        return p;
    }

    @Override
    void plan(Job j, int eut, int amps, int duration) {
        j.eut = Math.max(1, eut);
        j.total = Math.max(1, duration * TIME);
    }

    // ---- fluids -------------------------------------------------------------------------------------------------------

    @Override
    boolean pours(Fluid f) {
        if (kind() == SteamKind.WATER_PUMP) return f != null && f == TileArcaneBoiler.steam();
        return f != null && MachineProfile.enabled(this)
            && (f == TileArcaneBoiler.steam() || MachineProfile.gregTech() && SteamRecipes.takes(this, f));
    }

    @Override
    int pour(FluidStack f, boolean real) {
        if (f == null || f.amount <= 0 || !pours(f.getFluid())) return 0;
        if (f.getFluid() == TileArcaneBoiler.steam()) {
            int n = Math.min(f.amount, STEAM_CAP - steam);
            if (real) steam += n;
            return n;
        }
        return add(fluidIn, f, f.amount, real);
    }

    @Override
    FluidTankInfo[] tanks() {
        Fluid st = TileArcaneBoiler.steam();
        return new FluidTankInfo[] { new FluidTankInfo(st == null || steam <= 0 ? null : new FluidStack(st, steam), STEAM_CAP), tank(fluidIn[0]),
            tank(fluidIn[1]), tank(fluidOut[0]), tank(fluidOut[1]) };
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    @Override
    void pullTags() {
        if (kind() != SteamKind.WATER_PUMP && !MachineProfile.canRun(this)) return;
        String sc = kind() == SteamKind.WATER_PUMP ? null : pullGoods();
        if (!tags[TAG_STEAM].isEmpty() && steam < STEAM_CAP * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_STEAM])) {
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> x.getFluid() == TileArcaneBoiler.steam(), STEAM_CAP - steam);
                if (f != null) steam += f.amount;
            }
        }
        pullMagic(TAG_MAGIC, sc);
    }

    // ---- a tick -------------------------------------------------------------------------------------------------------

    @Override
    boolean lazy() {
        return kind() != SteamKind.WATER_PUMP;
    }

    @Override
    void work() {
        if (kind() == SteamKind.WATER_PUMP) SteamWaterPump.work(this);
        else super.work();
    }

    /** Steam and charge a tick at a level, for a job. */
    double[] rates(Job j, int lvl, boolean magic) {
        double base = j.eut * j.parallel * STEAM_PER_EU / TIME;
        return new double[] { base * (magic ? 1 - saving : 1), magic ? drain(lvl) : 0 };
    }

    @Override
    double drain(int lvl) {
        return DRAIN[lvl] * parallel() / 16;
    }

    @Override
    boolean pay(int lvl, boolean magic) {
        double[] r = rates(job, lvl, magic);
        if (steam + steamPart < r[0]) return false;
        used = r[0];
        steamPart += steam - r[0];
        steam = (int) steamPart;
        steamPart -= steam;
        if (magic) charge = Math.max(0, charge - r[1]);
        return true;
    }

    // ---- its menu -----------------------------------------------------------------------------------------------------

    @Override
    boolean click(EntityPlayer p) {
        if (!LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)) {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "You can't change this machine: it's protected."));
            return true;
        }
        if (!BlockArcaneBoiler.bucket(this, p)) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, worldObj, xCoord, yCoord, zCoord);
        return true;
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    @Override
    void show(NBTTagCompound t) {
        t.setByte("O", (byte) (level | (level > 0 && (kind() == SteamKind.WATER_PUMP ? pumpMagic : charge >= 1) ? 8 : 0)));
        t.setBoolean("B", status == RUNNING);
        t.setByte("St", (byte) (steam / (STEAM_CAP / 50)));
    }

    @Override
    void see(NBTTagCompound t) {
        shownSteam = t.getByte("St") * 2;
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setInteger("Steam", steam);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        steam = Math.max(0, Math.min(STEAM_CAP, t.getInteger("Steam")));
    }
}
