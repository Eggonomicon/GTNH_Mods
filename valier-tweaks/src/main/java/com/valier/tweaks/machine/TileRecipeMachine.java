package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.pipe.PipeTags;
import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.20.0: a Valier machine that runs GregTech's recipes ({@link SteamRecipes}), big or a single block: what goes in and
 * comes out, what is being made, byproducts, circuit, sets of recipes and saving. How it is powered, and how much it does at
 * once, is its own. Taken out of 2.19.0's steam machines; saved data is the same.
 * <p>
 * Recipes are looked up only when what is in it changed.
 */
public abstract class TileRecipeMachine extends TileMachine {

    public static final int IN = 9, OUT = 9, MAGIC = 2, FILTERS = 6;
    public static final int TAG_IN = 0, TAG_OUT = 1, TAG_FLUID_IN = 2, TAG_FLUID_OUT = 3;
    public static final int UNFINISHED = 0, RUNNING = 1, IDLE = 2, NO_POWER = 3, FULL = 4, STOPPED = 5;
    public static final int[] MULT = { 1, 2, 3, 4 };
    /** How much likelier second, third... outputs are on magic, at each level. */
    public static final double[] BONUS = { 1, 1.5, 2, 3 };
    public static final int FLUID_CAP = 4_096_000, CHARGE_CAP = 20_000;

    /** What is being made. Everything it used is gone already, so it is saved whole. */
    static final class Job {

        ItemStack[] out;
        int[] chance;
        FluidStack[] fluid;
        int[] fluidChance;
        int eut, parallel;
        /** EU a tick of all of it, at no overclock (2.20.0: single blocks). */
        double power;
        /** Ticks at no overclock; those done; and those done times the bonus they were done with. */
        double total, done, bonus;
        /** 2.21.0: how many it made at once when {@link #out} is already all of it (0: {@link #parallel} says); more to give. */
        int made;
        NBTTagCompound extra;

        int count() {
            return made > 0 ? made : parallel;
        }

        /** For a screen: short jobs go together, but it still does no more than this many at a time. */
        int shown(int most) {
            return made > 0 ? made : Math.min(parallel, most);
        }
    }

    int circuit, mode;
    double carry;
    public FluidStack[] fluidIn; // the Lumen upgrade appends two sockets, never remapping old ones
    public final FluidStack[] fluidOut;
    Job job;
    /** The recipe found last (GregTech's); why the next can't start (a status; 0: nothing to do). */
    Object last;
    int why;
    boolean changed = true;
    /** Power used last tick; recipes finished (for tests and its menu). */
    double used;
    public long finished;

    TileRecipeMachine(int slots, int tags) {
        this(slots, tags, 2, 2);
    }

    TileRecipeMachine(int slots, int tags, int tanksIn, int tanksOut) {
        super(slots, FILTERS, tags);
        fluidIn = new FluidStack[tanksIn];
        fluidOut = new FluidStack[tanksOut];
    }

    /** What each of its tanks holds. */
    int fluidCap() {
        return FLUID_CAP;
    }

    // ---- what a kind of machine says ------------------------------------------------------------------------------------

    /** Its recipes take several different items, so one item may not fill every slot. */
    abstract boolean mixes();

    /** Fluids are part of its recipes. */
    abstract boolean wet();

    /** How many sets of recipes it can be switched between. */
    abstract int modes();

    /** The most recipes at once. */
    public abstract int parallel();

    /** The dearest recipe it runs, in volts. */
    public abstract long volts();

    /** How many of p recipes at once its power allows, for one of that voltage and amperage. */
    abstract int atOnce(int eut, int amps, int p);

    /** Sets how long a job takes and what it uses a tick. */
    abstract void plan(Job j, int eut, int amps, int duration);

    /** Magical charge a tick at an overclock level. */
    abstract double drain(int lvl);

    /** Pays for a tick of the job at a level; false: it can't, and nothing was used. */
    abstract boolean pay(int lvl, boolean magic);

    @Override
    int chargeCap() {
        return CHARGE_CAP;
    }

    @Override
    int magicSlot() {
        return IN + OUT;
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
        return MachineProfile.canRun(this) && passes(s) && MachineProfile.accepts(this, s) && (slots[slot] != null || holds(s) < most(s));
    }

    /** Slots one item may fill, so it can't shut the others out. */
    int most() {
        return mixes() ? 2 : IN;
    }

    int most(ItemStack s) {
        return most();
    }

    int holds(ItemStack s) {
        int n = 0;
        for (int i = 0; i < IN; i++) if (slots[i] != null && same(slots[i], s)) n++;
        return n;
    }

    @Override
    boolean gives(int slot, ItemStack s) {
        return slot >= IN && slot < IN + outs();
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

    /** Puts n mB of f into the tank holding it, else an empty one; returns how much went. */
    int add(FluidStack[] tanks, FluidStack f, int n, boolean real) {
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
        n = Math.min(n, fluidCap() - has);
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

    FluidTankInfo tank(FluidStack f) {
        return new FluidTankInfo(f == null ? null : f.copy(), fluidCap());
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    /** Items and fluids from its tags; returns the team's scope when it had to be looked up. */
    String pullGoods() {
        if (!EAGER && stocked()) {
            misses = 0;
            return null;
        }
        if (misses >= 60 && clock % 40 != 0) return null; // nothing for half a minute: a look every two seconds will do
        String sc = null;
        boolean was = changed;
        changed = false;
        if (!tags[TAG_IN].isEmpty() && MachineProfile.canRun(this)) {
            sc = scope();
            for (String n : names(tags[TAG_IN])) pullItem(sc, n);
        }
        if (!tags[TAG_FLUID_IN].isEmpty() && wet()) {
            if (sc == null) sc = scope();
            int cap = fluidCap(), soft = pullCap(), want = draws() ? Math.min(cap, soft) : cap;
            for (String n : names(tags[TAG_FLUID_IN])) {
                FluidStack is = ChannelAccess.peekFluid(sc, n);
                if (is == null || is.getFluid() == TileArcaneBoiler.steam() && !drawsSteam()) continue;
                int room = pour(full(is), false), has = cap - room;
                if (room <= 0 || has >= want / 2) continue;
                // all it has room for, but of a barrel that runs low only a quarter: the others that share it want some too
                long most = Math.max(soft / 4, ChannelAccess.fluidHeld(sc, n) / 4);
                FluidStack f = ChannelAccess.takeFluid(sc, n, x -> true, (int) Math.min(want - has, most));
                if (f != null) pour(f, true);
            }
        }
        misses = changed ? 0 : Math.min(60, misses + 1);
        changed |= was;
        return sc;
    }

    /** For the test that compares: a look every half second, however full it is. */
    static boolean EAGER;

    private int misses;

    /** 2.30.0: its jobs start from its tagged barrels themselves ({@link Draw}); its slots and tanks only show it what there is. */
    boolean draws() {
        return true;
    }

    /** All its tags name is there and none below half: no look at the barrels is needed. */
    private boolean stocked() {
        if (!tags[TAG_IN].isEmpty()) {
            if (!draws()) return false;
            int n = 0;
            for (int i = 0; i < IN; i++) if (slots[i] != null) {
                if (slots[i].stackSize * 2 < Math.min(64, slots[i].getMaxStackSize())) return false;
                n++;
            }
            if (n < count(tags[TAG_IN])) return false;
        }
        if (!tags[TAG_FLUID_IN].isEmpty() && wet()) {
            int half = (draws() ? Math.min(fluidCap(), pullCap()) : fluidCap()) / 2, n = 0;
            for (FluidStack f : fluidIn) if (f != null) {
                if (f.amount < half) return false;
                n++;
            }
            if (n < Math.min(fluidIn.length, count(tags[TAG_FLUID_IN]))) return false;
        }
        return true;
    }

    private static int count(String names) {
        int n = 1;
        for (int i = names.indexOf(','); i >= 0; i = names.indexOf(',', i + 1)) n++;
        return n;
    }

    boolean drawsSteam() {
        return false;
    }

    /** How much of a fluid its tags bring while that keeps it busy: a tank for a thousand million would empty your barrels. */
    int pullCap() {
        return Math.min(fluidCap(), 256_000);
    }

    private FluidStack full(FluidStack f) {
        FluidStack q = f.copy();
        q.amount = fluidCap();
        return q;
    }

    /** Its job starts from what is in its slots, so its tags fill them. */
    boolean pulls() {
        return true;
    }

    /** One with drawers fills them from a barrel itself. */
    boolean draw(String scope, String barrel) {
        return false;
    }

    /** To the barrels for what it makes, at once; how many went. */
    int away(ItemStack s) {
        int went = 0;
        if (!tags[TAG_OUT].isEmpty()) for (String n : ChannelAccess.forItem(scope(), names(tags[TAG_OUT]), s)) if (s.stackSize > went) {
            ItemStack left = s.copy();
            left.stackSize -= went;
            went += ChannelAccess.putItem(scope(), n, left);
        }
        return went;
    }

    private void pullItem(String sc, String name) {
        if (draw(sc, name)) return;
        ItemStack p = ChannelAccess.peekItem(sc, name);
        if (!pulls()) {
            int to = p == null || !passes(p) ? 0 : wants(p);
            for (int k = 0; to != 0; k++, to >>= 1) if ((to & 1) != 0) {
                int i = partSlot(k), max = p.getMaxStackSize();
                if (slots[i] == null || same(slots[i], p)) pullTo(i, sc, name, max - (slots[i] == null ? 0 : slots[i].stackSize));
            }
            return;
        }
        if (p == null || !passes(p) || !MachineProfile.accepts(this, p)) return;
        int max = Math.min(64, p.getMaxStackSize()), may = draws() ? 1 : Math.min(4, most(p)), seen = 0;
        for (int i = 0; i < IN && seen < may; i++) if (slots[i] != null && same(slots[i], p)) {
            seen++;
            pullTo(i, sc, name, max - slots[i].stackSize);
        }
        for (int i = 0; i < IN && seen < may; i++) if (slots[i] == null) {
            if (!pullTo(i, sc, name, max)) return;
            seen++;
        }
    }

    /** For a machine whose parts have their own places: a bit for each place an item belongs in now. */
    int wants(ItemStack s) {
        return 0;
    }

    int partSlot(int part) {
        return part;
    }

    /** How many of the output slots take what it makes. */
    int outs() {
        return OUT;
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
    void giveOut() {
        String sc = null;
        if (!tags[TAG_OUT].isEmpty()) for (int i = IN; i < IN + outs(); i++) {
            if (slots[i] == null) continue;
            if (sc == null) sc = scope();
            for (String n : ChannelAccess.forItem(sc, names(tags[TAG_OUT]), slots[i])) {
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
            for (String n : ChannelAccess.forFluid(sc, names(tags[TAG_FLUID_OUT]), fluidOut[i])) {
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

    @Override
    boolean dozes() {
        return job == null && status == IDLE && !changed && !holding && clock % 5 != 0 && lazy();
    }

    /** It does nothing on its own while it has no job. */
    boolean lazy() {
        return false;
    }

    @Override
    void work() {
        used = 0;
        level = 0;
        // Retry a blocked 64-stack spill on the normal output cadence.
        // An extraction or inventory change wakes it on the next tick.
        if (clock % 5 == 0 || flows && holding) {
            handOut();
        }
        spill();
        boolean on = MachineProfile.canRun(this) && allowed();
        if (job == null && on) next();
        if (job == null || !on) {
            status = !on ? STOPPED : why != 0 ? why : IDLE;
            carry = 0;
            return;
        }
        // Older large paid seed-bed jobs rely on their nine visible outputs as well as the spill buffer.
        // Let normal extraction run before retrying. A jam must not charge the next tick or lose credit.
        if (!roomForBed()) {
            status = FULL;
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.PROCESSION) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (ProcessionWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.EXOTHERMIC_HEARTH) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (EmberWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.MEGA_CRACKER) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (MegaCrackerWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.PRISM) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (PrismWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.WYRM) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (WyrmWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.MASS_ARRAY) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (MatterArrayWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        if (this instanceof TileGrandMachine && (((TileGrandMachine)this).kind()==GrandKind.IMPLOSION
            || ((TileGrandMachine)this).kind()==GrandKind.ELECTRIC_IMPLOSION || ((TileGrandMachine)this).kind()==GrandKind.QUENCH || ((TileGrandMachine)this).kind()==GrandKind.ZYNGEN)) {
            if (!MachineProfile.gregTech()) { status=STOPPED; return; }
            if (ImplosionWork.step((TileGrandMachine)this)) {
                finish();
                next();
            }
            return;
        }
        int lvl = overclock;
        boolean pond91 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.ALGAE_POND;
        if (pond91) {
            TileGrandMachine basin=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !PondWork.ready(basin)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=PondWork.boost(basin);
        }
        boolean vat92 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.CULTURE_VAT;
        if (vat92) {
            TileGrandMachine basin=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !VatWork.ready(basin)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=VatWork.boost(basin);
        }
        boolean parcel94 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.WAREHOUSE;
        if (parcel94) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !PackWork.ready(rack)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=PackWork.boost(rack);
        }
        boolean vein96 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.VOID_MINER;
        if (vein96) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !VoidWork.ready(rack,clock < helpUntil ? 1 + help : 1)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=VoidWork.boost(rack);
        }
        boolean retort98 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.VACUUM;
        if (retort98) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !VacuumWork.ready(rack,clock < helpUntil ? 1 + help : 1)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=VacuumWork.boost(rack);
        }
        boolean nano101 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.NANO_FORGE;
        if (nano101) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !NanoWork.ready(rack,clock < helpUntil ? 1 + help : 1)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=NanoWork.boost(rack);
        }
        boolean skyfire103 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.MEGA_ALLOY;
        if (skyfire103) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !MegaAlloyWork.ready(rack,clock < helpUntil ? 1 + help : 1)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=MegaAlloyWork.boost(rack);
        }
        boolean aurora106 = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.SOLAR_FACTORY;
        if (aurora106) {
            TileGrandMachine rack=(TileGrandMachine)this;
            if (!MachineProfile.gregTech() || !SolarFactoryWork.ready(rack,clock < helpUntil ? 1 + help : 1)) {
                status = why == 0 ? STOPPED : why;
                return;
            }
            lvl=SolarFactoryWork.boost(rack);
        }
        boolean magic = lvl > 0 && charge >= Math.max(1, drain(lvl));
        if (!magic) lvl = 0; // 2.24.0: an overclock is paid in magic, never in more EU or steam
        if (!pay(lvl, magic)) {
            status = this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.WINDMILL
                ? TileSoloMachine.ROTOR :
                this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.PILE ? STOPPED : NO_POWER;
            return;
        }
        status = RUNNING;
        level = lvl;
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.PCB && MachineProfile.gregTech())
            BioChamberWork.paid((TileGrandMachine)this);
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.PRECISE && MachineProfile.gregTech())
            PreciseWork.paid((TileGrandMachine)this);
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.TRANSFORM && MachineProfile.gregTech())
            TransformWork.paid((TileGrandMachine)this);
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.FISHING && MachineProfile.gregTech())
            FishingWork.paid((TileGrandMachine)this);
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.DIGESTER && MachineProfile.gregTech())
            DigesterWork.paid((TileGrandMachine)this);
        if (pond91) {
            PondWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (vat92) {
            VatWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (parcel94) {
            PackWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (vein96) {
            VoidWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (retort98) {
            VacuumWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (nano101) {
            NanoWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (skyfire103) {
            MegaAlloyWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (aurora106) {
            SolarFactoryWork.paid((TileGrandMachine)this);
            if (magic) ((TileGrandMachine)this).onMagic = true;
        }
        if (this instanceof TileGrandMachine && ((TileGrandMachine)this).kind()==GrandKind.NUCLEAR_SALT && MachineProfile.gregTech())
            NuclearSaltWork.paid((TileGrandMachine)this);
        double did = MULT[lvl] * (clock < helpUntil ? 1 + help : 1) + carry;
        if (this instanceof TileGrandMachine && ((TileGrandMachine) this).kind() == GrandKind.PCB) did = CoolingWork.cool((TileGrandMachine) this, did - carry, MULT[lvl]) + carry;
        carry = 0;
        job.done += did;
        job.bonus += did * (magic ? BONUS[lvl] : 1);
        if (job.done < job.total) return;
        carry = Math.min(MULT[lvl], job.done - job.total);
        finish();
        if (!tags[TAG_OUT].isEmpty() || !tags[TAG_FLUID_OUT].isEmpty()) handOut(); // so the next job has all the room
        if (!draws() && (!tags[TAG_IN].isEmpty() || !tags[TAG_FLUID_IN].isEmpty())) pullGoods(); // 2.30.0: short jobs don't wait for the next look
        next();
    }

    private void handOut() {
        giveOut();
        boolean was = changed;
        changed |= holding;
        for (int i = 0; holding && changed && i <= HOLD / OUT; i++) { // 2.25.0: what waits follows at once while the barrels take it
            changed = false;
            unload();
            giveOut();
        }
        changed |= was;
        flows = !holding && !tags[TAG_OUT].isEmpty(); // its barrels took it all: the next load goes at once too
    }

    /** 2.21.0, a Temperature Regulator beside it: so much faster, for so many ticks. */
    private double help;
    /** By its own {@link #clock}. */
    private int helpUntil;

    void help(double faster, int ticks) {
        help = clock < helpUntil ? Math.max(help, faster) : faster;
        helpUntil = clock + ticks;
    }

    /** A job is done, before what it made is put away. */
    void done(Job j) {}

    private void next() {
        if (holding) {
            why = FULL;
            return;
        }
        if (!changed && clock % 100 != 0) return;
        changed = false;
        job = MachineProfile.gregTech() ? SteamRecipes.start(this) : MachineProfile.smelt(this);
    }

    /** 2.24.0: what a large job made beyond its nine slots. It follows as they empty, and the next job waits for that. */
    static final int HOLD = 64;
    final ItemStack[] held = new ItemStack[HOLD];
    boolean holding;
    private boolean flows;

    /** What is made and paid for comes out, whatever stops the next job. */
    final void spill() {
        if (!holding || !changed && clock % 5 != 0) return;
        changed = false;
        unload();
    }

    private void unload() {
        boolean left = false;
        for (int i = 0; i < HOLD; i++) {
            if (held[i] == null) continue;
            int n = stow(slots, held[i], held[i].stackSize);
            if (n != held[i].stackSize) saveSoon();
            if (n <= 0) held[i] = null;
            else {
                held[i].stackSize = n;
                left = true;
            }
        }
        holding = left;
        if (!left) changed = true;
    }

    @Override
    void dropAll() {
        super.dropAll();
        for (int i = 0; i < HOLD; i++) if (held[i] != null) {
            worldObj.spawnEntityInWorld(new net.minecraft.entity.item.EntityItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, held[i]));
            held[i] = null;
        }
        holding = false;
    }

    private void finish() {
        Job j = job;
        job = null;
        changed = true;
        finished += j.count();
        done(j);
        double bonus = j.done <= 0 ? 1 : j.bonus / j.done;
        int nth = 0;
        for (int i = 0; i < j.out.length; i++) {
            if (j.out[i] == null) continue;
            int n = times(j.parallel, j.chance[i], nth++ == 0 ? 1 : bonus);
            int left = n > 0 ? stow(slots, j.out[i], n * j.out[i].stackSize) : 0;
            if (left > 0) {
                stow(held, j.out[i], left, 0, HOLD);
                holding = true;
            }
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
    private int stow(ItemStack[] a, ItemStack s, int n) {
        return stow(a, s, n, IN, IN + outs());
    }

    private static int stow(ItemStack[] a, ItemStack s, int n, int from, int to) {
        int max = Math.min(64, s.getMaxStackSize());
        for (int pass = 0; pass < 2; pass++) for (int i = from; i < to && n > 0; i++) {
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

    /** Whether all p recipes' outputs fit, even with every chance coming true: some of each into the slots, the rest into {@link #held}. */
    private static int kinds(ItemStack[] out) {
        int n = 0;
        for (int i = 0; i < out.length; i++) {
            boolean seen = out[i] == null || out[i].getItem() == null || out[i].stackSize <= 0;
            for (int k = 0; k < i && !seen; k++) seen = out[k] != null && same(out[k], out[i]);
            if (!seen) n++;
        }
        return n;
    }

    boolean fits(ItemStack[] out, FluidStack[] fluid, int p) {
        if (holding) return false;
        ItemStack[] a = new ItemStack[IN + OUT + HOLD];
        for (int i = IN; i < IN + OUT; i++) a[i] = slots[i] == null ? null : slots[i].copy();
        boolean crowd = out != null && out.length > OUT && kinds(out) > OUT; // more kinds than places: into empty ones, and the rest waits
        for (int i = IN; crowd && i < IN + OUT; i++) if (slots[i] != null) return false;
        if (out != null) {
            for (int i = 0; i < out.length && !crowd; i++) { // one stack of each kind at least
                ItemStack s = out[i];
                boolean seen = s == null || s.getItem() == null || s.stackSize <= 0;
                for (int k = 0; k < i && !seen; k++) seen = out[k] != null && same(out[k], s);
                if (!seen && stow(a, s, Math.min(s.stackSize, s.getMaxStackSize())) > 0) return false;
            }
            for (int i = IN; i < IN + OUT; i++) a[i] = slots[i] == null ? null : slots[i].copy();
            for (ItemStack s : out) if (s != null && s.getItem() != null && s.stackSize > 0) {
                int left = (int) Math.min(Integer.MAX_VALUE, (long) s.stackSize * p);
                if (left > 0) left = stow(a, s, left);
                if (left > 0 && stow(a, s, left, IN + OUT, a.length) > 0) return false;
            }
        }
        if (fluid == null) return true;
        FluidStack[] f = new FluidStack[fluidOut.length];
        for (int i = 0; i < f.length; i++) f[i] = fluidOut[i] == null ? null : fluidOut[i].copy();
        boolean was = changed;
        for (FluidStack s : fluid) if (s != null && add(f, s, (int) Math.min(Integer.MAX_VALUE, (long) s.amount * p), true) < (long) s.amount * p) {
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
        mode = Math.floorMod(m, Math.max(1, modes()));
        last = null;
        changed = true;
    }

    void setCircuit(int n) {
        circuit = Math.floorMod(n, 25);
        last = null;
        changed = true;
    }

    /** A CropsNH seed bed commits up to 9 + 64 - 1 output stacks. All other jobs retain their old cap. */
    private static int savedOutputs(NBTTagCompound j) {
        int n = j.getInteger("Items");
        if (n > HOLD && n <= HOLD + OUT - 1 && j.hasKey("Extra", 10)) {
            NBTTagCompound extra = j.getCompoundTag("Extra");
            if (extra.hasKey("BedTier", 3) && !extra.hasKey("GardenPlant") && !extra.hasKey("MixedGarden63")
                && j.getInteger("Parallel") == 1 && j.getIntArray("Chance").length == n) return n;
        }
        return Math.max(0, Math.min(HOLD, n));
    }

    private boolean roomForBed() {
        if (job.out == null || job.out.length <= HOLD) return true;
        if (holding) return false;
        int needed = job.out.length - HOLD;
        for (int i = IN; i < IN + outs(); i++) if (slots[i] == null && --needed == 0) return true;
        return fits(job.out, job.fluid, job.parallel);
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
        if (holding) t.setTag("Held", stacks(held));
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
        if (job.power > 0) j.setDouble("Power", job.power);
        if (job.made > 0) j.setInteger("Made", job.made);
        if (job.extra != null) j.setTag("Extra", job.extra);
        j.setDouble("Total", job.total);
        j.setDouble("Done", job.done);
        j.setDouble("Bonus", job.bonus);
        t.setTag("Job", j);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        stacks(t.getTagList("Held", 10), held);
        holding = t.hasKey("Held");
        circuit = Math.max(0, Math.min(24, t.getByte("Circuit")));
        mode = Math.max(0, t.getByte("Mode"));
        fluids(t.getTagList("FluidIn", 10), fluidIn);
        fluids(t.getTagList("FluidOut", 10), fluidOut);
        job = null;
        changed = true;
        if (!t.hasKey("Job")) return;
        NBTTagCompound j = t.getCompoundTag("Job");
        Job n = new Job();
        n.out = new ItemStack[savedOutputs(j)];
        stacks(j.getTagList("Out", 10), n.out);
        n.chance = java.util.Arrays.copyOf(j.getIntArray("Chance"), n.out.length);
        n.fluid = new FluidStack[Math.max(0, Math.min(32, j.getInteger("Fluids")))];
        fluids(j.getTagList("Fluid", 10), n.fluid);
        n.fluidChance = java.util.Arrays.copyOf(j.getIntArray("FluidChance"), n.fluid.length);
        n.eut = j.getInteger("EUt");
        n.parallel = j.getInteger("Parallel");
        n.power = j.getDouble("Power");
        n.made = j.getInteger("Made");
        if (j.hasKey("Extra")) n.extra = j.getCompoundTag("Extra");
        n.total = j.getDouble("Total");
        n.done = j.getDouble("Done");
        n.bonus = j.getDouble("Bonus");
        job = n;
    }
}
