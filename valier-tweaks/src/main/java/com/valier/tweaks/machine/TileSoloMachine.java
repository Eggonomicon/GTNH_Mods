package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.20.0: Valier's single block machines ({@link SoloKind}), in place of GregTech's. LV as they come, up to UXV with a
 * {@link ItemVoltageCore} in them. Beside GregTech's of the same tier: 2 recipes at once at LV and one more each tier, each
 * in 4/5 of the time on 4/5 of the EU a tick. Running more at once comes before running them faster, as that wastes no EU;
 * both together never use more than two amps.
 * <p>
 * They run on EU, or on magical charge by itself ({@link #EU_PER_CHARGE}) when there is no EU. Overclock: x2 to x4 on magical charge at the same EU a tick,
 * or x2 to x4 on charge, which costs no EU at all; byproducts get likelier on it as in the steam machines.
 * <p>
 * Nothing explodes: too high a voltage is refused.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "gregtech.api.interfaces.tileentity.IEnergyConnected", modid = "gregtech"),
    @Optional.Interface(iface = "gregtech.api.interfaces.ICleanroomReceiver", modid = "gregtech") })
public class TileSoloMachine extends TileRecipeMachine
    implements gregtech.api.interfaces.tileentity.IEnergyConnected, gregtech.api.interfaces.ICleanroomReceiver {

    RoutingWork.Plan routing;

    public static final int CORE = IN + OUT + MAGIC, SLOTS = CORE + 1, TAG_MAGIC = 4, TAG_POWER = 5, TAGS = 6;
    public static final int NO_CLEANROOM = 6, NO_LOW_GRAVITY = 7, TOO_HIGH = 8, TOO_MANY = 9, PICK = 10, NO_ESSENTIA = 11, NO_RESEARCH = 12, BETTER_CORE = 13, NO_MAGIC = 14;
    /** 2.22.0, the large machines': the last is a part of its batch missing. */
    public static final int NO_WATER = 15, SEEKING = 16, DRY = 17, NO_MUD = 18, LACKS = 19, COILS = 20, COLD = 21, ROTOR = 22, FILTER = 23, POLLUTION_OFF = 24;

    /** Something keeps it from working. */
    public static boolean trouble(int status) {
        return status == NO_POWER || status == FULL || status > STOPPED && status != SEEKING;
    }

    /** Length of a recipe, and its EU a tick, beside GregTech's machines. */
    public static final double TIME = 0.8, POWER = 0.8;
    /** 2.24.0: a job shorter than this many ticks takes more recipes instead: as fast, for far less of the server's time. */
    static final int BATCH = 64;
    /** Magical charge a tick at each overclock level, for each tier. */
    public static final double[] DRAIN = { 0, 0.5, 1, 2 };
    /** What a charge is worth when it runs on magic alone. */
    public static final double EU_PER_CHARGE = 32;
    /** Amps it works with; ticks of its voltage it stores. */
    static final int AMPS = 2, STORE = 256;

    /** One block. */
    private static final Shape ONE = new Shape() {

        @Override
        public int part(int a, int h, int d, int length) {
            return a == 0 && h == 1 && d == 0 ? -1 : -2;
        }

        /** One block, never longer: no "Make it longer" in its menu. */
        @Override
        public int min() {
            return 1;
        }

        @Override
        public int max() {
            return 1;
        }
    };

    int prospectY = -1, prospectAt;
    /** What a Crop Manager remembers of its field. */
    Object farm;
    PowerLedger ledger;

    TransferWork.Link beam;

    // The four suit pieces are not part of any inventory exposed to a pipe or a GUI.
    private LockerWork.Rack rack;
    private static final int[] NO_LOCKER_SLOTS = new int[0];

    boolean lockerGuarded() {
        return rack != null && rack.guarded();
    }

    boolean useLocker(EntityPlayer p, int side) {
        if (rack == null) rack = new LockerWork.Rack();
        return LockerWork.click(this, rack, p, side);
    }

    @Override
    void dropAll() {
        if (rack != null) rack.drop(this);
        super.dropAll();
    }

    @Override
    boolean lets(int what) {
        return kind() != SoloKind.LOCKER && super.lets(what);
    }

    @Override
    public int getSizeInventory() {
        return kind() == SoloKind.LOCKER ? 0 : super.getSizeInventory();
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return kind() == SoloKind.LOCKER ? NO_LOCKER_SLOTS : super.getAccessibleSlotsFromSide(side);
    }

    @Override
    void put(int i, ItemStack s) {
        if (kind() != SoloKind.LOCKER) super.put(i, s);
    }

    @Override
    boolean wantsCharge(double n) {
        return kind() != SoloKind.LOCKER && super.wantsCharge(n);
    }

    @Override
    void eatMagicNow() {
        if (kind() != SoloKind.LOCKER) super.eatMagicNow();
    }
    GridWork.State gridState;
    long gridBand;
    TransformerFlow.State dryFlow;

    PowerLedger ledger() {
        if (ledger == null) ledger = new PowerLedger();
        return ledger;
    }

    @Override
    boolean drawsSteam() {
        return kind() == SoloKind.STEAM_TURBINE || kind() == GrandKind.TEMPEST || kind() == GrandKind.OIL || kind() == GrandKind.RAIN
            || SoloWork.of(kind()) == null && SteamRecipes.takes(this, TileArcaneBoiler.steam()); // 2.30.0: a recipe's own
    }

    @Override
    int comparator() {
        if (kind() == SoloKind.POLLUTION_DETECTOR) return length > 0 && status == RUNNING && ledger != null ? ledger.signal : 0;
        if (kind() == SoloKind.ACCUMULATOR) return (int) Math.min(15, Math.floor(15 * eu / euCap()));
        return super.comparator();
    }

    double eu;
    /** The last tick ran on magic by itself. */
    boolean onMagic;
    private int tooHigh;
    long ampTick = Long.MIN_VALUE;
    private long ampsIn;
    /** The GregTech cleanroom it stands in. */
    Object cleanroom;
    private SoloKind kind;
    /** Essentia it made that is still in it (the Transposer), by aspect. */
    final java.util.Map<String, Integer> essentia = new java.util.LinkedHashMap<>();

    public TileSoloMachine() {
        super(SLOTS, TAGS);
        length = 1;
    }

    /** 2.22.0: for the multiblocks that work as these do ({@link TileGrandMachine}). */
    TileSoloMachine(int tanksIn, int tanksOut) {
        super(SLOTS, TAGS, tanksIn, tanksOut);
    }

    /** The machine on EU that a block is, or belongs to; null for anything else. */
    public static TileSoloMachine of(TileEntity te) {
        TileMachine m = te instanceof TileMachineIO ? ((TileMachineIO) te).machine() : null;
        return m instanceof TileSoloMachine ? (TileSoloMachine) m : null;
    }

    /** 2.30.0: its kind, read off its block once: a tick asks some twenty times. The game says when the block is another. */
    MachineKind known;

    @Override
    public void updateContainingBlockInfo() {
        super.updateContainingBlockInfo();
        known = null;
    }

    public MachineKind kind() {
        if (known != null) return known;
        if (worldObj != null) {
            Block b = getBlockType();
            SoloKind k = b instanceof BlockSoloMachine ? SoloKind.at(((BlockSoloMachine) b).page, getBlockMetadata()) : null;
            if (k != null) known = kind = k;
        }
        return kind == null ? SoloKind.BENDER : kind;
    }

    public int tier() {
        if (kind()==SoloKind.BEAM) return slots[CORE] == null ? 3 : Math.max(3, ItemVoltageCore.tier(slots[CORE]));
        if (kind()==SoloKind.LOCKER) return slots[CORE] == null ? 1 : ItemVoltageCore.tier(slots[CORE]);
        int fixedVesper = PowerRules.vesper(kind());
        if (fixedVesper != 0) return fixedVesper;
        if (kind() == SoloKind.ABSORBER) return 1;
        if (kind() == SoloKind.LIGHTNING) return 3;
        return PowerRules.isotope(kind) ? PowerRules.isotopeTier(kind) : ItemVoltageCore.tier(slots[CORE]);
    }

    @Override
    public Shape shape() {
        return ONE;
    }

    @Override
    void check() {
        length = 1;
    }

    @Override
    public String title() {
        return kind().title();
    }

    @Override
    boolean mixes() {
        return kind().most() > 0;
    }

    @Override
    int most() {
        return kind().most() > 0 ? kind().most() : IN;
    }

    @Override
    boolean wet() {
        return kind().wet();
    }

    @Override
    int modes() {
        return kind().modes().length;
    }

    @Override
    boolean valid(int slot, ItemStack s) {
        if (kind() == SoloKind.BEAM && (slot < IN + OUT || slot >= CORE)) return false;
        if (kind() == SoloKind.LOCKER) return false;
        if (slot < IN && RoutingWork.handles(kind())) return RoutingWork.slot(this, slot, s);
        if (slot == CORE || !super.valid(slot, s)) return false; // pipes leave its core alone
        if (slot < IN && kind() == GrandKind.LIBRARIUM) return !MachineProfile.gregTech() || LibraryWork.slot((TileGrandMachine) this, s);
        if (slot < IN && kind() == GrandKind.OBSERVATORY) return MachineProfile.gregTech() && SoloWork.of(kind()) != null && ObservatoryWork.lets((TileGrandMachine) this, s);
        if (slot < IN && kind() == SoloKind.PAINTER) return SoulWork.slot(this, slot, s);
        if (slot < IN && kind() == SoloKind.DRAWER_FRAMER) return MachineProfile.gregTech() && FinishWork.slot(slot, s);
        if (slot < IN && SoloKind.genetics(kind()))
            return MachineProfile.gregTech() && FarmWork.available() && GeneticsWork.slot(this, slot, s);
        if (kind() != SoloKind.APIARY || slot >= IN || slots[slot] != null || s.getMaxStackSize() == 1) return true;
        int free = 0; // drones leave room for a queen
        for (int i = 0; i < IN; i++) if (slots[i] == null) free++;
        return free > 2;
    }

    /** An infusion may have more parts than it has slots: it takes those straight from the barrels. */
    @Override
    boolean pulls() {
        if (kind() == GrandKind.COMPONENT) return false;
        if (kind() instanceof GrandKind && ((GrandKind) kind()).focus58(mode)) return false;
        if (kind() == SoloKind.BEAM) return false;
        if (kind() == SoloKind.LOCKER) return false;
        if (kind()==GrandKind.FISHING) return false;
        if (kind()==SoloKind.ABSORBER) return false;
        if (kind()==GrandKind.CHEMICAL) return false;
        if (kind()==GrandKind.BACKFILL) return false;
        if (kind()==GrandKind.THERMAL_WELL) return false;
        if (kind() == GrandKind.NAQUADAH_REFINERY) return false;
        if (kind() == GrandKind.LARGE_REACTOR) return false;
        if (kind() == GrandKind.BIO_CHAMBER) return false;
        if (kind() == GrandKind.PILE || kind() == GrandKind.WINDMILL) return false;
        if (PowerRules.engine(kind())) return false; // spare controllers go in by hand
        if (RoutingWork.handles(kind()) || kind() == SoloKind.DRAWER_FRAMER) return false; // each of its slots has its own part
        return !SoloKind.genetics(kind()) && !GridWork.managed(kind()) && !PowerRules.solar(kind()) && kind() != SoloKind.INFUSER && kind() != GrandKind.CIRCUIT_LINE
            && kind() != GrandKind.RESEARCH && kind() != GrandKind.ASSEMBLY && kind() != GrandKind.MOLECULAR && kind() != GrandKind.ELEVATOR && kind() != GrandKind.FUSION && kind() != GrandKind.STAR_FORGE && kind() != GrandKind.HARMONY && kind() != GrandKind.COOLING && kind() != GrandKind.EXTREME;
    }

    @Override
    boolean passes(ItemStack s) {
        return kind().makes() || super.passes(s); // those hold what to make there
    }

    @Override
    int most(ItemStack s) {
        return kind().makes() && s.getMaxStackSize() == 1 ? Math.max(kind() == SoloKind.INFUSER ? 6 : 3, most()) : most();
    }

    // ---- power --------------------------------------------------------------------------------------------------------

    @Override
    public long volts() {
        if (kind()==SoloKind.LOCKER) return LockerWork.volts(this);
        if (kind() == SoloKind.SOLAR_PANEL) return 8;
        return ItemVoltageCore.volts(tier());
    }

    @Override
    public int parallel() {
        if (kind()==SoloKind.BIO_LAB) return 1;
        if (kind()==SoloKind.SEISMIC) return 1;
        return 1 + tier();
    }

    // ---- 2.30.0: its power tag --------------------------------------------------------------------------------------------

    /** Made when it first has one. */
    private com.valier.tweaks.grid.PowerTag power;
    /** The side a small generator's power went last; -1: its front. */
    int gaveTo = -1;

    public com.valier.tweaks.grid.PowerTag link() {
        return power;
    }

    /** The Grid network named, "" for none. */
    public String powerTag() {
        String[] n = names(tags[TAG_POWER]);
        return n.length == 0 ? "" : n[0];
    }

    public int mode() {
        return mode;
    }

    public String team() {
        return scope();
    }

    public java.util.UUID owner() {
        return owner;
    }

    @Override
    boolean single() {
        return shape() == ONE;
    }

    @Override
    void turned() {
        gaveTo = -1;
        plug();
    }

    /** Built, and not switched off. */
    public boolean ready() {
        return length > 0 && !isInvalid() && !unloaded && allowed();
    }

    /** What was on its way when its tag was taken off; what it has no room for waits. */
    public long takeBack(long left) {
        long n = (long) Math.min(left, euCap() - eu);
        if (n <= 0) return left;
        eu += n;
        return left - n;
    }

    /** Amps it takes a tick at its core's voltage. */
    public long wantedAmps() {
        return Math.max(1, ampsWanted(volts()));
    }

    void plug() {
        if (power == null) {
            if (tags[TAG_POWER].isEmpty() || !MachineProfile.gregTech()) return;
            power = new com.valier.tweaks.grid.PowerTag(this);
        }
        power.look();
    }

    public void unplug() {
        if (power != null) power.drop();
    }

    @Override
    void setTag(int i, String text) {
        super.setTag(i, text);
        if (i == TAG_POWER) plug();
    }

    @Override
    public void invalidate() {
        unplug();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        unplug();
        super.onChunkUnload();
    }

    @Override
    public void updateEntity() {
        if (!worldObj.isRemote && clock % 20 == 7) plug();
        super.updateEntity();
    }

    double euCap() {
        if (kind()==SoloKind.BEAM) return TransferWork.cap(this);
        if (kind()==SoloKind.LOCKER) return LockerWork.cap(this);
        if (kind()==SoloKind.ABSORBER) return StormWork.LV_CAP;
        if (kind()==SoloKind.LIGHTNING) return StormWork.HV_CAP;
        if (RoutingWork.handles(kind())) return 0;
        if (PowerRules.solar(kind())) return kind() == SoloKind.SOLAR_PANEL ? 4096 : 0;
        if (PowerRules.store(kind()) > 0) return volts() * (double) PowerRules.store(kind());
        if (kind() == SoloKind.TRANSFORMER) return volts() * 256.0;
        if (kind() == SoloKind.POLLUTION_DETECTOR) return 0;
        if (PowerRules.source(kind())) return volts() * 64.0;
        return volts() * (double) STORE * (kind() == SoloKind.CHARGER || kind() == SoloKind.MASSFAB ? 4 : 1);
    }

    /** How long a recipe takes and the EU a tick it uses, beside GregTech's machines; the most amps it works with. */
    double time() {
        return SoloKind.oneLane(kind()) ? .4 : TIME; // these have no recipes at once to make up for it
    }

    double power() {
        return POWER;
    }

    int amps() {
        if (kind()==SoloKind.BEAM) return TransferWork.AMPS;
        if (kind()==SoloKind.LOCKER) return LockerWork.AMPS;
        return kind() == SoloKind.MASSFAB ? 8 : kind() == SoloKind.CROP_SYNTH ? 3 : AMPS; // as GregTech's and CropsNH's
    }

    /** How many of its overclocks cost no more EU a recipe. */
    int perfect() {
        return 99; // 2.24.0: a better core costs no more EU a recipe
    }

    @Override
    int atOnce(int eut, int amps, int p) {
        double each = Math.max(1, eut) * power(), may = amps() * (double) volts();
        return Math.min(p, Math.max(1, (int) (may / each)));
    }

    @Override
    void plan(Job j, int eut, int amps, int duration) {
        planAt(j, eut, amps, duration, volts(), power(), time());
    }

    /** 2.25.0: room for the thirstiest recipe of each core's voltage, and plenty for the small ones. */
    @Override
    int fluidCap() {
        if (PowerRules.source(kind())) return room(80);
        return tier() < 12 ? FLUID_CAP : 1_024_000_000;
    }

    /** 2.30.0: a generator holds what it burns in a second: so many mB for each volt (steam is the thinnest, 2 mB an EU). */
    final int room(int each) {
        return (int) Math.max(this instanceof TileGrandMachine ? TileGrandMachine.FLUID_CAP : FLUID_CAP, Math.min(2_000_000_000, volts() * 4 * each));
    }

    /** Not those with a work of their own, which use what is in their slots and tanks; nor the Brewery: it brews what a tank holds. */
    @Override
    boolean draws() {
        SoloWork w = SoloWork.of(kind());
        return w != null ? w.draws() : kind() != SoloKind.BREWER && !(kind() instanceof GrandKind && ((GrandKind) kind()).focus58(mode));
    }

    /** The greatest generators empty a tank in half a second. */
    @Override
    boolean gulps() {
        return PowerRules.source(kind()) && tier() >= 11;
    }

    /** By tag it brings no more than its voltage needs, so it doesn't empty your barrels. */
    @Override
    int pullCap() {
        int t = tier();
        return t < 5 ? 128_000 : t < 8 ? 256_000 : 4_096_000;
    }

    /** What recipes it may start: the best core there is does those of the highest voltage too, on its four amps. */
    long reach() {
        return tier() >= ItemVoltageCore.MAX ? Integer.MAX_VALUE : volts();
    }

    /** Limit process voltage independently of the electrical inlet. */
    final void planAt(Job j, int eut, int amps, int duration, long limit, double rate, double speed) {
        eut = Math.max(1, eut);
        double power = eut * rate * j.count(), may = amps() * (double) volts(), time = Math.max(1, duration * speed);
        int good = perfect();
        // Four times the EU for a quarter of the time (GregTech: half), and nothing counts as less than LV
        for (long v = Math.max(eut, ItemVoltageCore.volts(1)) * 4L; v > 0 && v <= limit && power * 4 <= may && time >= 2; v *= 4) {
            // A final 2-3 tick perfect step cannot spend four ticks of
            // power in one tick. Move exactly the remaining work instead.
            boolean precise = good-- > 0;
            double factor = precise ? Math.min(4, time) : 2;
            power *= precise ? factor : 4;
            time /= factor;
        }
        j.eut = eut;
        j.power = power * Math.max(1, amps);
        j.total = time;
    }

    /** After the last partial batch has been sized, settle its fractional
     * tick into the rate. Keep the exact planned EU and no unpaid carry. */
    static void wholeBatch(Job j) {
        if (j.total > 0) {
            double ticks = Math.ceil(j.total);
            if (ticks > j.total) {
                j.power *= j.total / ticks;
                j.total = ticks;
            }
        }
    }

    @Override
    double drain(int lvl) {
        return DRAIN[lvl] * tier();
    }

    /** EU a tick of the job at a level. */
    double needs(int lvl, boolean magic) {
        return job == null ? 0 : job.power * (magic ? 1 - saving : 1);
    }

    @Override
    boolean pay(int lvl, boolean magic) {
        return pay(needs(lvl, magic), magic ? drain(lvl) : 0);
    }

    /** Work that is paid in discrete intervals. Keep the paid display until the next interval. */
    private static int aidPeriod(MachineKind k) {
        if (k == SoloKind.CHARGER || k == GrandKind.EXCHANGER) return 5;
        if (k == SoloKind.REGULATOR) return 10;
        if (k == SoloKind.STATION || k == SoloKind.WARD || k == GrandKind.CLEANROOM) return 20;
        return 0;
    }

    /** Reserve the whole boost cost, including any charge needed instead of ordinary EU. */
    final double aidFee(int ticks, double ordinary) {
        if (overclock < 1 || overclock > 3 || ticks <= 0 || !Double.isFinite(ordinary) || ordinary < 0
            || !Double.isFinite(eu) || eu < 0 || !Double.isFinite(charge)) return 0;
        double fee = drain(overclock) * ticks;
        double bill = fee + (eu >= ordinary ? 0 : ordinary / EU_PER_CHARGE);
        return fee > 0 && Double.isFinite(fee) && charge >= bill ? fee : 0;
    }

    /** Its overclock has the magic for it. */
    boolean stoked() {
        return overclock > 0 && charge >= Math.max(1, drain(overclock));
    }

    /** Pays that much EU, or its worth in charge without any; and the charge an overclock takes. */
    boolean pay(double need, double drain) {
        if (eu >= need) {
            eu -= need;
            onMagic = false;
        } else if (charge >= need / EU_PER_CHARGE + drain) {
            drain += need / EU_PER_CHARGE;
            onMagic = true;
        } else return false;
        used = need;
        charge = Math.max(0, charge - drain);
        return true;
    }

    @Override
    void work() {
        if (posed()) return;
        MachineKind type = kind();
        tickWork();
        if ((clock & 3) == 0 && worldObj != null && (aidPeriod(type) > 0 || type == SoloKind.BEAM || type == SoloKind.LOCKER || type == GrandKind.RAIN || type == GrandKind.THERMAL_BOILER || type == GrandKind.COOLING || type == GrandKind.EXTREME || PowerRules.managed(type) || RoutingWork.handles(type))) {
            int display = status == RUNNING ? level + 1 + (kind() == SoloKind.POLLUTION_DETECTOR ? 4 * comparator() : 0) : 0;
            if (display != lastDisplay) {
                lastDisplay = display;
                sync();
            }
        }
    }

    private int lastDisplay;
    /** What the Frost Parlour has left today, and the part it asks for. */
    NBTTagCompound parlour;

    final boolean posed() {
        if (!MachineProfile.POSED) return false;
        status = job == null ? IDLE : RUNNING;
        level = job == null ? 0 : overclock;
        int display = job == null ? 0 : level + 1;
        if (display != lastDisplay || clock % 40 == 0) {
            lastDisplay = display;
            sync();
        }
        return true;
    }

    @Override
    int wants(ItemStack s) {
        if (kind() == SoloKind.LOCKER) return 0;
        if (RoutingWork.handles(kind())) return RoutingWork.wants(this, s);
        return SoloKind.genetics(kind()) && MachineProfile.gregTech() && FarmWork.available() ? GeneticsWork.wants(this, s) : super.wants(s);
    }

    /** 1: lazy, -1: not. */
    private byte lazy;

    @Override
    boolean lazy() {
        if (lazy == 0) {
            SoloWork w = SoloWork.of(kind());
            lazy = (byte) ((getClass() == TileSoloMachine.class || getClass() == TileGrandMachine.class) && kind() != SoloKind.BEAM && kind() != SoloKind.LOCKER && kind() != GrandKind.CONDENSER
                && !PowerRules.managed(kind()) && !RoutingWork.handles(kind()) && (w == null || !w.ticks()) ? 1 : -1);
        }
        return lazy > 0 && tooHigh == 0;
    }

    private void tickWork() {
        if (kind() == SoloKind.BEAM && (!TransferWork.available() || !allowed() || SoloWork.of(kind()) == null)) {
            level = 0;
            onMagic = false;
            used = 0;
            status = STOPPED;
            return;
        }
        if (kind() == SoloKind.LOCKER) {
            LockerWork.tick(this, rack);
            return;
        }
        if (kind()==SoloKind.BIO_LAB && (!MachineProfile.gregTech() || !BioLabWork.available()
            || job!=null && !BioLabWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            level = 0;
            onMagic = false;
            used = 0;
            return;
        }
        if (SoloKind.genetics(kind()) && (!MachineProfile.gregTech() || !FarmWork.available() || job != null && !GeneticsWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            level = 0;
            used = 0;
            return;
        }
        if (kind() == SoloKind.FROST_PARLOUR && job != null && tier() < 2) {
            status = BETTER_CORE;
            level = 0;
            used = 0;
            return;
        }
        if (tooHigh > 0) tooHigh--;
        SoloWork w = SoloWork.of(kind());
        if (w != null && w.ticks() && MachineProfile.gregTech()) {
            int period = aidPeriod(kind());
            if (clock % 5 == 0) {
                if (period == 0 || clock % period == 0) {
                    level = 0;
                    used = 0;
                    if (period != 0) onMagic = false;
                }
                if (!GridWork.managed(kind()) && kind() != GrandKind.STAR_FORGE && kind() != GrandKind.HARMONY) giveOut();
            }
            if (!allowed()) {
                if (period != 0) {
                    if (kind() == GrandKind.CLEANROOM && status != STOPPED) w.stopped(this);
                    level = 0;
                    used = 0;
                    onMagic = false;
                }
                status = STOPPED;
                if (kind() == GrandKind.FUSION && this instanceof TileGrandMachine) FusionWork.quench((TileGrandMachine) this);
                if (PowerRules.managed(kind()) || kind() == GrandKind.RESEARCH || kind() == GrandKind.MOLECULAR || kind() == GrandKind.ELEVATOR || kind() == GrandKind.STAR_FORGE || kind() == GrandKind.HARMONY || kind() == GrandKind.BIO_CHAMBER || kind() == GrandKind.COOLING || kind() == GrandKind.EXTREME || kind() == GrandKind.THERMAL_BOILER || kind() == GrandKind.AIR_FILTER) {
                    level = 0;
                    used = 0;
                    if (ledger != null) {
                        ledger.sent = 0;
                        ledger.lastLevel = 0;
                        ledger.lastState = IDLE;
                    }
                }
            }
            else w.tick(this);
        } else super.work();
        if (status == NO_POWER && tooHigh > 0) status = TOO_HIGH;
    }

    /** Between the ticks its work is done on. */
    void keep() {
        if (status == STOPPED) status = IDLE;
    }

    @Override
    void done(Job j) {
        SoloWork w = SoloWork.of(kind());
        if (w != null) w.done(this, j);
    }

    @Override
    void giveOut() {
        if (kind() == SoloKind.BEAM) return;
        if (kind() == SoloKind.LOCKER) return;
        if (RoutingWork.handles(kind()) && (!RoutingWork.here(this) || !allowed())) return;
        super.giveOut();
        if (!essentia.isEmpty() && !brews() && SoloWork.of(SoloKind.TRANSPOSER) != null) SoloThaum.Transposer.push(this);
    }

    int essentiaHeld() {
        int n = 0;
        for (int k : essentia.values()) n += k;
        return n;
    }

    @Override
    int thirst() {
        if (kind() == GrandKind.MOONSHADE || kind() == GrandKind.LIBRARIUM || kind() == GrandKind.OBSERVATORY) return thirst(null);
        return kind() == GrandKind.LEYHEART ? Math.max(0, LeyWork.HOLD - essentiaHeld()) : 0;
    }

    @Override
    int thirst(String aspect) {
        if (kind() != GrandKind.MOONSHADE && kind() != GrandKind.LIBRARIUM && kind() != GrandKind.OBSERVATORY) return thirst();
        SoloWork w = SoloWork.of(kind());
        if (kind() == GrandKind.OBSERVATORY) return w == null ? 0 : ObservatoryWork.thirst((TileGrandMachine) this, aspect);
        if (w instanceof LibraryWork) return ((LibraryWork) w).thirst((TileGrandMachine) this, aspect);
        return w instanceof MoonshadeWork ? ((MoonshadeWork) w).thirst(this, aspect) : 0;
    }

    @Override
    boolean takesVis() {
        return kind() != GrandKind.OBSERVATORY;
    }

    /** Its essentia is for its own work. */
    private boolean brews() {
        return kind() == SoloKind.INFUSER || kind() == GrandKind.LEYHEART || kind() == GrandKind.MOONSHADE || kind() == GrandKind.LIBRARIUM || kind() == GrandKind.OBSERVATORY;
    }

    @Override
    int addEssentia(String tag, int n) {
        if (kind() == GrandKind.OBSERVATORY) { // the stars' food first, then fuel
            int food = Math.max(0, Math.min(n, thirst(tag)));
            if (food > 0) essentia.merge(tag, food, Integer::sum);
            return food + (n > food ? Math.max(0, super.addEssentia(tag, n - food)) : 0);
        }
        if (kind() == GrandKind.MOONSHADE || kind() == GrandKind.LIBRARIUM ? thirst(tag) <= 0 : kind() != GrandKind.LEYHEART) return super.addEssentia(tag, n);
        n = Math.min(n, thirst(tag));
        if (n > 0) essentia.merge(tag, n, Integer::sum);
        return Math.max(0, n);
    }

    /** The two that work with essentia don't burn it as magical fuel. */
    @Override
    boolean burnsEssentia() {
        if (kind() == SoloKind.LOCKER) return false;
        if (PowerRules.vesper(kind()) != 0 || PowerRules.storm(kind())) return false;
        return kind() != SoloKind.TRANSPOSER && kind() != SoloKind.INFUSER && kind() != GrandKind.SMELTERY;
    }

    @Override
    String givesEssentia() {
        return essentia.isEmpty() || brews() ? null // an Infuser's is for its own work
            : essentia.keySet()
                .iterator()
                .next();
    }

    /** How much of {@link #givesEssentia}. */
    int essentiaFirst() {
        String a = givesEssentia();
        return a == null ? 0 : essentia.get(a);
    }

    @Override
    int takeEssentia(String tag, int n) {
        Integer has = essentia.get(tag);
        if (has == null || n <= 0) return 0;
        n = Math.min(n, has);
        if (n == has) essentia.remove(tag);
        else essentia.put(tag, has - n);
        changed = true;
        return n;
    }

    /** Amps it asks for at a voltage: what it uses, and one more to fill up. */
    long ampsWanted(long volts) {
        if (kind()==SoloKind.BEAM) return eu < euCap() ? TransferWork.AMPS : 0;
        if (kind()==SoloKind.LOCKER) return eu < euCap() ? LockerWork.AMPS : 0;
        if (RoutingWork.handles(kind())) return 0;
        double need = needs(charge < Math.max(1, drain(overclock)) ? Math.min(1, overclock) : overclock, charge >= Math.max(1, drain(overclock)) && overclock > 0);
        if (kind() == SoloKind.CROP_SYNTH) return 3;
        if (kind() == SoloKind.CHARGER) return SoloAid.Charger.AMPS_IN * MULT[overclock];
        return Math.min(32 * amps() / AMPS, 1 + (long) Math.ceil(need / volts));
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long volts, long amps) {
        if (RoutingWork.handles(kind())) return 0;
        if (volts <= 0 || amps <= 0 || worldObj == null || worldObj.isRemote) return 0;
        if (kind() == SoloKind.BEAM) {
            long tick = worldObj.getTotalWorldTime();
            long taken = ampTick == tick ? ampsIn : 0;
            long accepted = TransferWork.accept(this, volts, amps, taken);
            if (accepted > 0) {
                ampTick = tick;
                ampsIn = taken + accepted;
                eu += accepted * volts;
                saveSoon();
            }
            return accepted;
        }
        if (kind() == SoloKind.LOCKER) {
            long tick = worldObj.getTotalWorldTime();
            long taken = ampTick == tick ? ampsIn : 0;
            long accepted = LockerWork.accept(this, rack, side, volts, amps, taken);
            if (accepted > 0) {
                if (rack == null) rack = new LockerWork.Rack();
                ampTick = tick;
                ampsIn = taken + accepted;
                eu += accepted * volts;
                saveSoon();
            }
            return accepted;
        }
        if (PowerRules.managed(kind())) {
            if (!inputEnergyFrom(side) || !allowed() || length <= 0) return 0;
            long tick = worldObj.getTotalWorldTime();
            if (ampTick != tick) {
                ampTick = tick;
                ampsIn = 0;
            }
            long accepted;
            if (kind() == SoloKind.TRANSFORMER) {
                accepted = TransformerFlow.accept(this, volts, amps, ampsIn);
            } else if (GridWork.managed(kind())) {
                accepted = GridWork.accept(this, volts, amps, ampsIn);
            } else {
                int boost = PowerRules.boost(overclock, charge, drain(overclock));
                long packets = PowerRules.packets(kind(), mode, true) * (1L + boost);
                long limit = PowerRules.voltage(kind(), mode, volts(), true);
                accepted = PowerRules.accept(volts, amps, limit, ampsIn, packets, euCap() - eu);
            }
            if (accepted > 0) {
                ampsIn += accepted;
                eu += accepted * volts;
                saveSoon();
            }
            return accepted;
        }
        if (volts > volts()) {
            tooHigh = 40;
            return 0;
        }
        long now = worldObj.getTotalWorldTime();
        if (now != ampTick) {
            ampTick = now;
            ampsIn = 0;
        }
        // A complete GT packet must fit. Do not round a partial gap up to an extra amp.
        long n = PowerRules.accept(volts, amps, volts(), ampsIn, ampsWanted(volts), euCap() - eu);
        if (n <= 0) return 0;
        ampsIn += n;
        eu += n * volts;
        return n;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        if (kind() == SoloKind.BEAM) return side != null && side.ordinal() < 6 && MachineProfile.gregTech();
        if (kind() == SoloKind.LOCKER) return LockerWork.rear(this, side);
        if (RoutingWork.handles(kind())) return false;
        if (PowerRules.managed(kind())) return MachineProfile.gregTech() && side != null
            && PowerRules.input(kind(), mode, facing, side.ordinal());
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return side != null && MachineProfile.gregTech() && PowerRules.output(kind(), mode, facing, side.ordinal());
    }

    @Override
    public byte getColorization() {
        return -1;
    }

    @Override
    public byte setColorization(byte c) {
        return -1;
    }

    /** For Valier's own grid: EU it has room for. */
    public double room() {
        if (kind()==SoloKind.LOCKER) return 0;
        if (PowerRules.source(kind())) return 0;
        return Math.max(0, euCap() - eu);
    }

    // ---- cleanroom ------------------------------------------------------------------------------------------------------

    @Override
    @Optional.Method(modid = "gregtech")
    public gregtech.api.interfaces.ICleanroom getCleanroom() {
        return (gregtech.api.interfaces.ICleanroom) cleanroom;
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public void setCleanroom(gregtech.api.interfaces.ICleanroom room) {
        if (cleanroom != room) changed = true;
        cleanroom = room;
    }

    // ---- fluids -------------------------------------------------------------------------------------------------------

    @Override
    boolean pours(Fluid f) {
        return f != null && MachineProfile.gregTech() && SteamRecipes.takes(this, f);
    }

    @Override
    int pour(FluidStack f, boolean real) {
        if (kind() == GrandKind.NAQUADAH_REFINERY && f != null && f.tag != null) return 0;
        if (kind() == GrandKind.LARGE_REACTOR && f != null && f.tag != null) return 0;
        if (PowerRules.engine(kind()) && f != null && f.tag != null) return 0;
        return f == null || f.amount <= 0 || !pours(f.getFluid()) ? 0 : add(fluidIn, f, f.amount, real);
    }

    @Override
    FluidTankInfo[] tanks() {
        FluidTankInfo[] t = new FluidTankInfo[fluidIn.length + fluidOut.length];
        for (int i = 0; i < t.length; i++) t[i] = tank(i < fluidIn.length ? fluidIn[i] : fluidOut[i - fluidIn.length]);
        return t;
    }

    @Override
    void pullTags() {
        if (kind() == SoloKind.BEAM) {
            pullMagic(TAG_MAGIC, null);
            return;
        }
        if (kind() == SoloKind.LOCKER) return;
        if (RoutingWork.handles(kind()) && (!RoutingWork.here(this) || !allowed())) return;
        if (!MachineProfile.gregTech()) return;
        pullMagic(TAG_MAGIC, pullGoods());
    }

    // ---- its menu -----------------------------------------------------------------------------------------------------

    @Override
    boolean click(EntityPlayer p) {
        if (kind() == SoloKind.BEAM) {
            if (!TransferWork.mayUse(this, p)) return true;
        }
        if (kind() == SoloKind.LOCKER) return true;
        if (RoutingWork.handles(kind()) && !RoutingWork.mayEdit(this, p)) return true;
        if (!LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)) {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "You can't change this machine: it's protected."));
            return true;
        }
        ItemStack held = p.getHeldItem();
        if (RoutingWork.handles(kind()) && ItemVoltageCore.is(held)) {
            p.addChatMessage(new ChatComponentText("No core required. Magic pays for extra transfers."));
            return true;
        }
        if (kind()==GrandKind.PILE && ItemVoltageCore.is(held)) {
            p.addChatMessage(new ChatComponentText("The retort runs without a voltage core."));
            return true;
        }
        if (kind()==GrandKind.WINDMILL && ItemVoltageCore.is(held)) {
            p.addChatMessage(new ChatComponentText("This mill takes wind power. Fit a rotor above."));
            return true;
        }
        if (ItemVoltageCore.is(held)) { // swaps it with the one in there
            if (kind()==GrandKind.BIO_CHAMBER) {
                p.addChatMessage(new ChatComponentText("Install the voltage core on the PCB Factory."));
                return true;
            }
            if (PowerRules.vesper(kind()) != 0 || PowerRules.storm(kind())) {
                p.addChatMessage(new ChatComponentText("This generator has fixed voltage."));
                return true;
            }
            if (PowerRules.isotope(kind())) {
                p.addChatMessage(new ChatComponentText("Its fuel sets the voltage: it needs no core."));
                return true;
            }
            if (PowerRules.solar(kind())) {
                p.addChatMessage(new ChatComponentText("Fixed solar rating. Supply magic to boost collection."));
                return true;
            }
            ItemStack old = slots[CORE], one = held.splitStack(1);
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            put(CORE, one);
            if (old != null) LootSpawners.give(p, old);
            p.inventoryContainer.detectAndSendChanges();
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.LIGHT_PURPLE + title() + ": now " + ItemVoltageCore.NAME[tier()] + ", " + parallel() + " recipes at once."));
            return true;
        }
        if (!BlockArcaneBoiler.bucket(this, p)) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, worldObj, xCoord, yCoord, zCoord);
        return true;
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    /** Its state goes to the players watching its chunk by itself, so they needn't draw the chunk again each time it starts or stops. */
    @Override
    void tell() {
        if (!(worldObj instanceof WorldServer)) return;
        net.minecraft.network.Packet pkt = null;
        for (Object o : worldObj.playerEntities) {
            if (!(o instanceof EntityPlayerMP) || !((WorldServer) worldObj).getPlayerManager()
                .isPlayerWatchingChunk((EntityPlayerMP) o, xCoord >> 4, zCoord >> 4)) continue;
            if (((EntityPlayerMP) o).playerNetServerHandler == null) continue;
            if (pkt == null) pkt = getDescriptionPacket();
            ((EntityPlayerMP) o).playerNetServerHandler.sendPacket(pkt);
        }
    }

    @Override
    void show(NBTTagCompound t) {
        t.removeTag("C"); // drawn nowhere
        t.setByte("O", aidPeriod(kind()) > 0 || kind() == SoloKind.BEAM || kind()==GrandKind.BIO_CHAMBER || PowerRules.managed(kind()) || RoutingWork.handles(kind()) || kind() == GrandKind.RAIN || kind() == GrandKind.THERMAL_BOILER || kind() == GrandKind.BIO_CHAMBER || kind() == GrandKind.COOLING || kind() == GrandKind.EXTREME ? PowerRules.shown(status == RUNNING, level)
            : (byte) (level | (level > 0 && charge >= 1 || onMagic && status == RUNNING ? 8 : 0)));
        if (kind() == SoloKind.POLLUTION_DETECTOR) t.setByte("Dial", (byte) comparator());
        t.setBoolean("B", status == RUNNING);
    }

    @Override
    void see(NBTTagCompound t) {
        shownSignal = Math.max(0, Math.min(15, t.getByte("Dial")));
    }

    public int shownSignal;

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int was = facing;
        super.onDataPacket(net, pkt);
        if (was != facing && worldObj != null) worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - .5, yCoord, zCoord - .5, xCoord + 1.5, yCoord + 1.5, zCoord + 1.5);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 48 * 48; // only its moving parts: the rest is part of the chunk
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (prospectY >= 0) t.setInteger("ProspectBelow", prospectY);
        if (prospectAt > 0) t.setInteger("ProspectAt", prospectAt);
        if (routing != null) routing.write(t);
        if (beam != null) {
            beam.write(t);
        }
        if (rack != null) {
            rack.write(t);
            t.setLong("RackAmpTick", ampTick);
            t.setLong("RackAmps", ampsIn);
        }
        if (parlour != null) t.setTag("ParlourTicket", parlour.copy());
        if (ledger != null) t.setTag("ArcanePower", ledger.write());
        t.setDouble("EU", eu);
        if (power != null && power.kept() > 0) t.setLong("TagEU", power.kept());
        if (dryFlow != null || kind() == SoloKind.TRANSFORMER)
            TransformerFlow.write(this, t, ampTick, ampsIn);
        if (eu > 0 && gridBand > 0) t.setLong("GridBand", gridBand);
        if (essentia.isEmpty()) return;
        NBTTagCompound e = new NBTTagCompound();
        for (java.util.Map.Entry<String, Integer> a : essentia.entrySet()) e.setInteger(a.getKey(), a.getValue());
        t.setTag("Essentia", e);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        if (shape() == ONE) length = 1;
        prospectAt = Math.max(0, t.getInteger("ProspectAt"));
        prospectY = t.hasKey("ProspectBelow") ? Math.max(0, t.getInteger("ProspectBelow")) : -1;
        routing = RoutingWork.Plan.read(t);
        beam = TransferWork.Link.read(t);
        rack = LockerWork.Rack.read(t);
        if (rack != null) {
            ampTick = t.getLong("RackAmpTick");
            ampsIn = Math.min(LockerWork.AMPS, Math.max(0L, t.getLong("RackAmps")));
        }
        parlour = t.hasKey("ParlourTicket", 10) ? t.getCompoundTag("ParlourTicket") : null;
        ledger = null;
        if (t.hasKey("ArcanePower")) ledger().read(t.getCompoundTag("ArcanePower"));
        double stored = t.getDouble("EU");
        eu = Double.isFinite(stored) ? Math.max(0, stored) : 0;
        if (t.getLong("TagEU") > 0) {
            power = new com.valier.tweaks.grid.PowerTag(this);
            power.keep(t.getLong("TagEU"));
        }
        gridState = null;
        gridBand = eu > 0 ? t.getLong("GridBand") : 0;
        NBTTagCompound dry = TransformerFlow.read(this, t);
        if (dry != null) {
            ampTick = dry.hasKey("IntakeAt", 4) ? dry.getLong("IntakeAt") : Long.MIN_VALUE;
            ampsIn = Math.max(0, Math.min(64L, dry.getLong("Accepted")));
        }
        essentia.clear();
        NBTTagCompound e = t.getCompoundTag("Essentia");
        for (Object k : e.func_150296_c()) if (e.getInteger((String) k) > 0) essentia.put((String) k, e.getInteger((String) k));
    }
}
