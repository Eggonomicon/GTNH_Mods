package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeTags;
import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.19.0: Valier's steam multiblocks ({@link SteamKind}), in place of GregTech's. They run GregTech's own recipes up to LV:
 * 4 at once for each block of length behind the front (8, 16 or 24 at 3, 5 or 7 long), faster than its steel machines, on
 * less steam a recipe, and with <b>every</b> output of the recipe, byproducts too (GregTech's steam macerator gives only the
 * first).
 * <p>
 * Overclock works as the Arcane Boiler's: x2 on 2.5 times the steam, or x2 to x4 on magical charge. On magic the chance of
 * each second, third... output also rises ({@link #BONUS}), never over 100%: no recipe gives more than it lists, so mixing
 * and separating the same thing can't make matter.
 * <p>
 * Recipes are looked up only when what is in it changed.
 */
public class TileSteamMachine extends TileMachine {

    public static final int IN = 9, OUT = 9, MAGIC = 2, SLOTS = IN + OUT + MAGIC, FILTERS = 6;
    public static final int TAG_IN = 0, TAG_OUT = 1, TAG_FLUID_IN = 2, TAG_FLUID_OUT = 3, TAG_STEAM = 4, TAG_MAGIC = 5, TAGS = 6;
    public static final int UNFINISHED = 0, RUNNING = 1, IDLE = 2, NO_STEAM = 3, FULL = 4, STOPPED = 5;
    /** Recipes at once for each block of length behind the front. */
    public static final int PARALLEL = 4;
    /** Length of a recipe beside GregTech's (its steel multiblocks: 0.8). */
    public static final double TIME = 0.64;
    /** mB of steam for each EU of a recipe (GregTech's steam multiblocks: 2). */
    public static final double STEAM_PER_EU = 1.6;
    public static final double STOKED_STEAM = 2.5;
    public static final int[] MULT = { 1, 2, 3, 4 };
    /** Magical charge a tick at each level, for each 16 recipes at once. */
    public static final double[] DRAIN = { 0, 2, 4, 8 };
    /** How much likelier second, third... outputs are on magic, at each level. */
    public static final double[] BONUS = { 1, 1.5, 2, 3 };
    public static final int STEAM_CAP = 1_000_000, FLUID_CAP = 64_000, CHARGE_CAP = 20_000;

    /** What is being made. Everything it used is gone already, so it is saved whole. */
    static final class Job {

        ItemStack[] out;
        int[] chance;
        FluidStack[] fluid;
        int[] fluidChance;
        int eut, parallel;
        /** Ticks at no overclock; those done; and those done times the bonus they were done with. */
        double total, done, bonus;
    }

    int steam, circuit, mode;
    double steamPart, carry;
    public final FluidStack[] fluidIn = new FluidStack[2], fluidOut = new FluidStack[2];
    Job job;
    /** The recipe found last (GregTech's), and whether the next has no room for its outputs. */
    Object last;
    boolean blocked, changed = true;
    /** Steam used last tick; recipes finished (for tests and its menu). */
    double used;
    public long finished;
    private int kind = -1;
    public int shownSteam;

    public TileSteamMachine() {
        super(SLOTS, FILTERS, TAGS);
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
    int chargeCap() {
        return CHARGE_CAP;
    }

    @Override
    int magicSlot() {
        return IN + OUT;
    }

    public int parallel() {
        return PARALLEL * Math.max(0, length - 1);
    }

    @Override
    public boolean working() {
        return shownFire || status == RUNNING;
    }

    // ---- items --------------------------------------------------------------------------------------------------------

    @Override
    boolean valid(int slot, ItemStack s) {
        if (s == null || slot >= IN && slot < IN + OUT) return false;
        if (slot >= IN + OUT) return MagicFuels.of(s) != null;
        return SteamRecipes.ON && passes(s) && SteamRecipes.takes(kind(), mode, s) && (slots[slot] != null || holds(s) < most());
    }

    /** Slots one item may fill, so it can't shut the others out. */
    private int most() {
        return kind().mixes() ? 2 : IN;
    }

    private int holds(ItemStack s) {
        int n = 0;
        for (int i = 0; i < IN; i++) if (slots[i] != null && same(slots[i], s)) n++;
        return n;
    }

    @Override
    boolean gives(int slot, ItemStack s) {
        return slot >= IN && slot < IN + OUT;
    }

    @Override
    ItemStack take(int i, int n) {
        changed = true;
        return super.take(i, n);
    }

    @Override
    void put(int i, ItemStack s) {
        changed = true;
        super.put(i, s);
    }

    @Override
    public void markDirty() {
        changed = true;
        super.markDirty();
    }

    // ---- fluids -------------------------------------------------------------------------------------------------------

    @Override
    boolean pours(Fluid f) {
        return f != null && (f == TileArcaneBoiler.steam() || SteamRecipes.ON && SteamRecipes.takes(kind(), mode, f));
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

    /** Puts n mB of f into the tank holding it, else an empty one; returns how much went. */
    private int add(FluidStack[] tanks, FluidStack f, int n, boolean real) {
        int at = -1;
        for (int i = 0; i < tanks.length; i++) {
            if (tanks[i] != null && tanks[i].isFluidEqual(f)) {
                at = i;
                break;
            }
            if (at < 0 && (tanks[i] == null || tanks[i].amount <= 0)) at = i;
        }
        if (at < 0) return 0;
        int has = tanks[at] == null ? 0 : tanks[at].amount;
        n = Math.min(n, FLUID_CAP - has);
        if (real && n > 0) {
            FluidStack now = f.copy();
            now.amount = has + n;
            tanks[at] = now;
            changed = true;
        }
        return Math.max(0, n);
    }

    @Override
    boolean drains(Fluid f) {
        if (f == null) return true;
        for (FluidStack t : fluidOut) if (t != null && t.getFluid() == f) return true;
        return false;
    }

    @Override
    FluidStack drain(FluidStack f, int max, boolean real) {
        for (int i = 0; i < fluidOut.length; i++) {
            FluidStack t = fluidOut[i];
            if (t == null || t.amount <= 0 || f != null && !t.isFluidEqual(f)) continue;
            FluidStack got = t.copy();
            got.amount = Math.min(max, t.amount);
            if (real) {
                t.amount -= got.amount;
                if (t.amount <= 0) fluidOut[i] = null;
                changed = true;
            }
            return got;
        }
        return null;
    }

    @Override
    FluidTankInfo[] tanks() {
        Fluid st = TileArcaneBoiler.steam();
        return new FluidTankInfo[] { new FluidTankInfo(st == null || steam <= 0 ? null : new FluidStack(st, steam), STEAM_CAP), tank(fluidIn[0]),
            tank(fluidIn[1]), tank(fluidOut[0]), tank(fluidOut[1]) };
    }

    private static FluidTankInfo tank(FluidStack f) {
        return new FluidTankInfo(f == null ? null : f.copy(), FLUID_CAP);
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    @Override
    void pullTags() {
        String sc = null;
        if (!tags[TAG_IN].isEmpty() && SteamRecipes.ON) {
            sc = scope();
            for (String n : names(tags[TAG_IN])) pullItem(sc, n);
        }
        if (!tags[TAG_FLUID_IN].isEmpty() && kind().wet()) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_FLUID_IN])) {
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> x.getFluid() != TileArcaneBoiler.steam() && pour(full(x), false) >= FLUID_CAP / 4, FLUID_CAP / 4);
                if (f != null) pour(f, true);
            }
        }
        if (!tags[TAG_STEAM].isEmpty() && steam < STEAM_CAP * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_STEAM])) {
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> x.getFluid() == TileArcaneBoiler.steam(), STEAM_CAP - steam);
                if (f != null) steam += f.amount;
            }
        }
        pullMagic(TAG_MAGIC, sc);
    }

    private static FluidStack full(FluidStack f) {
        FluidStack q = f.copy();
        q.amount = FLUID_CAP;
        return q;
    }

    private void pullItem(String sc, String name) {
        ItemStack p = ChannelAccess.peekItem(sc, name);
        if (p == null || !passes(p) || !SteamRecipes.takes(kind(), mode, p)) return;
        int max = Math.min(64, p.getMaxStackSize()), may = kind().mixes() ? 2 : 4, seen = 0;
        for (int i = 0; i < IN && seen < may; i++) if (slots[i] != null && same(slots[i], p)) {
            seen++;
            pullTo(i, sc, name, max - slots[i].stackSize);
        }
        for (int i = 0; i < IN && seen < may; i++) if (slots[i] == null) {
            if (!pullTo(i, sc, name, max)) return;
            seen++;
        }
    }

    private boolean pullTo(int i, String sc, String name, int n) {
        ItemStack got = n <= 0 ? null : ChannelAccess.takeItem(sc, name, n);
        if (got == null || got.stackSize <= 0) return false;
        if (slots[i] == null) slots[i] = got;
        else slots[i].stackSize += got.stackSize;
        changed = true;
        return true;
    }

    /** What it made, to its tags. */
    private void giveOut() {
        String sc = null;
        if (!tags[TAG_OUT].isEmpty()) for (int i = IN; i < IN + OUT; i++) {
            if (slots[i] == null) continue;
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_OUT])) {
                int went = ChannelAccess.putItem(sc, n, slots[i].copy());
                if (went <= 0) continue;
                changed = true;
                slots[i].stackSize -= went;
                if (slots[i].stackSize <= 0) {
                    slots[i] = null;
                    break;
                }
            }
        }
        if (!tags[TAG_FLUID_OUT].isEmpty()) for (int i = 0; i < fluidOut.length; i++) {
            if (fluidOut[i] == null) continue;
            if (sc == null) sc = scope();
            for (String n : names(tags[TAG_FLUID_OUT])) {
                int went = ChannelAccess.putFluid(sc, n, fluidOut[i].copy());
                fluidOut[i].amount -= went;
                if (fluidOut[i].amount > 0) {
                    int more = PipeTags.push(worldObj, sc, n, fluidOut[i].copy());
                    fluidOut[i].amount -= more;
                    went += more;
                }
                if (went > 0) changed = true;
                if (fluidOut[i].amount <= 0) {
                    fluidOut[i] = null;
                    break;
                }
            }
        }
    }

    // ---- a tick -------------------------------------------------------------------------------------------------------

    /** Steam and charge a tick at a level, for a job. */
    double[] rates(Job j, int lvl, boolean magic) {
        double base = j.eut * j.parallel * STEAM_PER_EU / TIME;
        return new double[] { base * (lvl == 0 ? 1 : magic ? MULT[lvl] * (1 - saving) : STOKED_STEAM), magic ? DRAIN[lvl] * parallel() / 16 : 0 };
    }

    @Override
    void work() {
        used = 0;
        level = 0;
        if (clock % 5 == 0) giveOut();
        boolean on = allowed();
        if (job == null && on) next();
        if (job == null || !on) {
            status = !on ? STOPPED : blocked ? FULL : IDLE;
            carry = 0;
            return;
        }
        int lvl = overclock;
        boolean magic = lvl > 0 && charge >= Math.max(1, DRAIN[lvl] * parallel() / 16);
        if (!magic && lvl > 1) lvl = 1;
        double[] r = rates(job, lvl, magic);
        if (steam + steamPart < r[0]) {
            status = NO_STEAM;
            return;
        }
        status = RUNNING;
        level = lvl;
        used = r[0];
        steamPart += steam - r[0];
        steam = (int) steamPart;
        steamPart -= steam;
        if (magic) charge = Math.max(0, charge - r[1]);
        double did = MULT[lvl] + carry;
        carry = 0;
        job.done += did;
        job.bonus += did * (magic ? BONUS[lvl] : 1);
        if (job.done < job.total) return;
        carry = Math.min(MULT[lvl], job.done - job.total);
        finish();
        next();
    }

    private void next() {
        if (!changed && clock % 100 != 0 || !SteamRecipes.ON) return;
        changed = false;
        job = SteamRecipes.start(this);
    }

    private void finish() {
        Job j = job;
        job = null;
        changed = true;
        finished += j.parallel;
        double bonus = j.done <= 0 ? 1 : j.bonus / j.done;
        int nth = 0;
        for (int i = 0; i < j.out.length; i++) {
            if (j.out[i] == null) continue;
            int n = times(j.parallel, j.chance[i], nth++ == 0 ? 1 : bonus);
            if (n > 0) stow(slots, j.out[i], n * j.out[i].stackSize);
        }
        for (int i = 0; i < j.fluid.length; i++) {
            if (j.fluid[i] == null) continue;
            int n = times(j.parallel, j.fluidChance[i], nth++ == 0 ? 1 : bonus);
            if (n > 0) add(fluidOut, j.fluid[i], n * j.fluid[i].amount, true);
        }
    }

    /** How many of p recipes give an output of that chance (of 10,000): the average, its fraction left to luck. */
    int times(int p, int chance, double bonus) {
        double n = p * Math.min(10_000, chance * bonus) / 10_000;
        int whole = (int) (n + 1e-9);
        return n - whole > 1e-6 && worldObj.rand.nextDouble() < n - whole ? whole + 1 : whole;
    }

    /** Puts n of an item into the output slots of a; returns what didn't fit. */
    private static int stow(ItemStack[] a, ItemStack s, int n) {
        int max = Math.min(64, s.getMaxStackSize());
        for (int pass = 0; pass < 2; pass++) for (int i = IN; i < IN + OUT && n > 0; i++) {
            if (pass == 0 ? a[i] == null || !same(a[i], s) : a[i] != null) continue;
            int go = Math.min(n, max - (a[i] == null ? 0 : a[i].stackSize));
            if (go <= 0) continue;
            if (a[i] == null) {
                a[i] = s.copy();
                a[i].stackSize = go;
            } else a[i].stackSize += go;
            n -= go;
        }
        return n;
    }

    /** Whether all p recipes' outputs fit, even with every chance coming true. */
    boolean fits(ItemStack[] out, FluidStack[] fluid, int p) {
        ItemStack[] a = new ItemStack[SLOTS];
        for (int i = IN; i < IN + OUT; i++) a[i] = slots[i] == null ? null : slots[i].copy();
        if (out != null) for (ItemStack s : out)
            if (s != null && s.getItem() != null && s.stackSize > 0 && stow(a, s, s.stackSize * p) > 0) return false;
        if (fluid == null) return true;
        FluidStack[] f = new FluidStack[fluidOut.length];
        for (int i = 0; i < f.length; i++) f[i] = fluidOut[i] == null ? null : fluidOut[i].copy();
        boolean was = changed;
        for (FluidStack s : fluid) if (s != null && add(f, s, s.amount * p, true) < s.amount * p) {
            changed = was;
            return false;
        }
        changed = was;
        return true;
    }

    @Override
    int comparator() {
        return length > 0 && status == RUNNING ? 15 : 0;
    }

    // ---- its menu -----------------------------------------------------------------------------------------------------

    public void setMode(int m) {
        int n = Math.max(1, kind().modes.length);
        mode = Math.floorMod(m, n);
        last = null;
        changed = true;
    }

    void setCircuit(int n) {
        circuit = Math.floorMod(n, 25);
        last = null;
        changed = true;
    }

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
        t.setByte("O", (byte) (level | (level > 0 && charge >= 1 ? 8 : 0)));
        t.setBoolean("B", status == RUNNING);
        t.setByte("St", (byte) (steam / (STEAM_CAP / 50)));
    }

    @Override
    void see(NBTTagCompound t) {
        shownSteam = t.getByte("St") * 2;
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    private static NBTTagList fluids(FluidStack[] a) {
        NBTTagList l = new NBTTagList();
        for (FluidStack f : a) l.appendTag(f == null ? new NBTTagCompound() : f.writeToNBT(new NBTTagCompound()));
        return l;
    }

    private static void fluids(NBTTagList l, FluidStack[] a) {
        for (int i = 0; i < a.length; i++) a[i] = i < l.tagCount() ? FluidStack.loadFluidStackFromNBT(l.getCompoundTagAt(i)) : null;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setInteger("Steam", steam);
        t.setByte("Circuit", (byte) circuit);
        t.setByte("Mode", (byte) mode);
        t.setTag("FluidIn", fluids(fluidIn));
        t.setTag("FluidOut", fluids(fluidOut));
        if (job == null) return;
        NBTTagCompound j = new NBTTagCompound();
        j.setInteger("Items", job.out.length);
        j.setTag("Out", stacks(job.out));
        j.setIntArray("Chance", job.chance);
        j.setInteger("Fluids", job.fluid.length);
        j.setTag("Fluid", fluids(job.fluid));
        j.setIntArray("FluidChance", job.fluidChance);
        j.setInteger("EUt", job.eut);
        j.setInteger("Parallel", job.parallel);
        j.setDouble("Total", job.total);
        j.setDouble("Done", job.done);
        j.setDouble("Bonus", job.bonus);
        t.setTag("Job", j);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        steam = Math.max(0, Math.min(STEAM_CAP, t.getInteger("Steam")));
        circuit = Math.max(0, Math.min(24, t.getByte("Circuit")));
        mode = Math.max(0, t.getByte("Mode"));
        fluids(t.getTagList("FluidIn", 10), fluidIn);
        fluids(t.getTagList("FluidOut", 10), fluidOut);
        job = null;
        changed = true;
        if (!t.hasKey("Job")) return;
        NBTTagCompound j = t.getCompoundTag("Job");
        Job n = new Job();
        n.out = new ItemStack[Math.max(0, Math.min(32, j.getInteger("Items")))];
        stacks(j.getTagList("Out", 10), n.out);
        n.chance = java.util.Arrays.copyOf(j.getIntArray("Chance"), n.out.length);
        n.fluid = new FluidStack[Math.max(0, Math.min(32, j.getInteger("Fluids")))];
        fluids(j.getTagList("Fluid", 10), n.fluid);
        n.fluidChance = java.util.Arrays.copyOf(j.getIntArray("FluidChance"), n.fluid.length);
        n.eut = j.getInteger("EUt");
        n.parallel = j.getInteger("Parallel");
        n.total = j.getDouble("Total");
        n.done = j.getDouble("Done");
        n.bonus = j.getDouble("Bonus");
        job = n;
    }
}
