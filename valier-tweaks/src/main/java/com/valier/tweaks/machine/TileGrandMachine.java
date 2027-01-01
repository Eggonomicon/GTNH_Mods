package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;

import com.valier.tweaks.ModBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.22.0: Valier's large machines ({@link GrandKind}): multiblocks that work as the single blocks do (EU or magic alone, a
 * voltage core for each tier, overclock, tags, filter), many more recipes at once, on up to 16 amps, and 16 more for each
 * energy hatch in it. Every block of one takes pipes, hoppers, AE2 and cables; hatches are for those who want one way only.
 * <p>
 * The finished one is drawn whole by its controller.
 */
public class TileGrandMachine extends TileSoloMachine {
    transient CoolingWork.Link cooling;

    public static final int TANKS_IN = 6, TANKS_OUT = 12, FLUID_CAP = 32_768_000, CHARGE_CAP = 200_000;
    public static final int AMPS = 16;
    public static final int COMPONENT_SLOTS = ComponentSlots.SIZE;
    public static final int COMPONENT_TANKS = ComponentSlots.TANKS, WIDE_TANKS = ComponentSlots.WIDE_TANKS;
    /** Magical charge a tick at each overclock level, for each tier. */
    public static final double[] DRAIN = { 0, 2, 4, 8 };

    private GrandKind kind;
    int energyHatches;
    /** The kelvin its coils have over the recipe being started, as in GregTech's blast furnaces: 5% less EU for each 900 K, a perfect overclock for each 1,800 K. */
    int spare;
    /** Its maintenance hatches; whether they give their signal. */
    private final List<int[]> alarms = new ArrayList<>(2);
    private boolean alarm;
    /** What a machine with work of its own keeps, saved with it (see {@link GrandWork}). */
    NBTTagCompound own = new NBTTagCompound();
    /** The same while it is loaded: anything, not saved. */
    Object live;
    /** 2.26.0, for its light: when a star was called or a rider went up, its colour, and how many. */
    long star;
    int tint, many;
    /** 2.27.0: the crops in its beds, by their own ids. */
    String rows = "";
    public String shownRows = "";
    public long shownStar;
    public int shownTint, shownMany;

    public TileGrandMachine() {
        super(TANKS_IN, TANKS_OUT);
    }

    /** Slots and tanks it had when its kind was last looked up: older saves get theirs then. */
    private int knownSlots, knownTanks;

    @Override
    public GrandKind kind() {
        if (known != null && slots.length == knownSlots && fluidIn.length == knownTanks) return kind;
        boolean found = false;
        if (worldObj != null) {
            Block b = getBlockType();
            GrandKind k = b instanceof BlockGrandMachine ? GrandKind.at(((BlockGrandMachine) b).page, getBlockMetadata()) : null;
            if (k != null) {
                kind = k;
                found = true;
            }
        }
        if (kind == GrandKind.PROCESSION && slots.length == TileSoloMachine.SLOTS) ComponentSlots.procession(this);
        // Older tile data has no extension marker. Grow in place once its actual block is known.
        if ((kind == GrandKind.ORRERY || kind == GrandKind.COMPONENT || kind == GrandKind.EXOTHERMIC_HEARTH || kind == GrandKind.SOLAR_FACTORY || kind == GrandKind.MEGA_ALLOY || kind == GrandKind.NANO_FORGE || kind == GrandKind.MEGA_CRACKER || kind == GrandKind.PRISM || kind == GrandKind.WYRM || kind == GrandKind.VACUUM || kind == GrandKind.HTGR || kind == GrandKind.COLLIDER || PowerRules.xl(kind) > 0) && slots.length == ComponentSlots.FIRST) ComponentSlots.prepare(this);
        if (ComponentSlots.wide(kind) && fluidIn.length < ComponentSlots.WIDE_TANKS) ComponentSlots.wide(this);
        if (found) {
            known = kind;
            knownSlots = slots.length;
            knownTanks = fluidIn.length;
        }
        return kind == null ? GrandKind.SIFTER : kind;
    }

    @Override
    public Shape shape() {
        return kind().shape;
    }

    /** The assembly line has one output slot; its others hold parts. */
    @Override
    int outs() {
        return (kind() == GrandKind.ASSEMBLY || kind() == GrandKind.PROCESSION) ? 1 : OUT;
    }

    @Override
    boolean pulls() {
        if (kind() == GrandKind.SOLAR_TOWER) return false;
        if (kind() == GrandKind.MANUAL) return false;
        if (kind() == GrandKind.NUCLEAR_SALT) return false;
        if (kind() == GrandKind.UNIVERSAL_ENGINE) return false;
        if (kind() == GrandKind.ROCKETDYNE) return false;
        if (kind() == GrandKind.MICROWAVE_GRINDER) return false;
        if (kind() == GrandKind.ALGAE_POND) return false;
        if (kind() == GrandKind.CULTURE_VAT) return false;
        if (kind() == GrandKind.WAREHOUSE) return false;
        if (kind() == GrandKind.VOID_MINER) return false;
        if (kind()==GrandKind.MEGA_CRACKER) return false;
        if (kind()==GrandKind.PRISM) return false;
        if (kind()==GrandKind.WYRM) return false;
        if (kind() == GrandKind.VACUUM) return false;
        if (kind() == GrandKind.NANO_FORGE) return false;
        if (kind() == GrandKind.MEGA_ALLOY) return false;
        if (kind() == GrandKind.PROCESSION) return false;
        if (kind() == GrandKind.SOLAR_FACTORY) return false;
        if (kind() == GrandKind.SCRIPTORIUM || kind() == GrandKind.QUANTUM || kind() == GrandKind.ARENA) return false;
        if (kind() == GrandKind.LFTR) return false;
        if (kind() == GrandKind.SPARGE) return false;
        if (PowerRules.xl(kind()) > 0) return false;
        if (kind() == GrandKind.HTGR) return false;
        if (kind() == GrandKind.THORIUM) return false;
        if (kind() == GrandKind.FUEL_PROCESSING) return false;
        if (kind() == GrandKind.DEEP_RIG) return false;
        if (kind() == GrandKind.XL_EXCHANGER) return false;
        if (kind() == GrandKind.LAPOTRONIC) return false;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return false;
        if (kind() == GrandKind.NEUTRAL_ENGINE) return false;
        if (kind() == GrandKind.IMPLOSION || kind() == GrandKind.ELECTRIC_IMPLOSION || kind() == GrandKind.QUENCH || kind() == GrandKind.ZYNGEN || kind() == GrandKind.MASS_ARRAY) return false;
        if (kind() == GrandKind.OXIDE) return false;
        return kind() == GrandKind.GREENHOUSE && mode == MixedGarden.MODE ? false : super.pulls();
    }

    @Override
    boolean drawsSteam() {
        return kind()==GrandKind.MEGA_CRACKER || super.drawsSteam();
    }

    @Override
    boolean pours(net.minecraftforge.fluids.Fluid f) {
        if (kind() == GrandKind.NEUTRAL_ENGINE) return MachineProfile.gregTech() && NeutralWork.value(f) > 0;
        if (kind() == GrandKind.SOLAR_TOWER) return MachineProfile.gregTech() && f != null && f == SolarTowerWork.salt(false);
        if (kind() == GrandKind.GREENHOUSE && mode == MixedGarden.MODE)
            return f == net.minecraftforge.fluids.FluidRegistry.WATER && MachineProfile.gregTech() && FarmWork.available();
        return super.pours(f);
    }

    @Override
    int pour(net.minecraftforge.fluids.FluidStack f, boolean real) {
        if (kind() == GrandKind.ELECTRIC_IMPLOSION && (!MachineProfile.gregTech()
            || f == null || f.tag != null || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.SOLAR_TOWER && (f == null || f.tag != null || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.NUCLEAR_SALT && (!MachineProfile.gregTech() || !NuclearSaltWork.intake(this, f))) return 0;
        if (PowerRules.xl(kind()) > 0 && (!MachineProfile.gregTech() || f == null || f.tag != null
            || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.UNIVERSAL_ENGINE && (!MachineProfile.gregTech() || !UniversalWork.intake(this, f))) return 0;
        if (kind() == GrandKind.ROCKETDYNE && (!MachineProfile.gregTech() || !RocketWork.intake(this, f))) return 0;
        if (kind() == GrandKind.CULTURE_VAT && (!MachineProfile.gregTech() || !VatWork.intake(this, f) || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.WAREHOUSE) return 0;
        if (kind() == GrandKind.VOID_MINER && (!MachineProfile.gregTech() || !VoidWork.intake(this,f))) return 0;
        if (kind() == GrandKind.MASS_ARRAY && (!MachineProfile.gregTech() || f == null || f.tag != null || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind()==GrandKind.MEGA_CRACKER) return MachineProfile.gregTech() ? MegaCrackerWork.pour(this,f,real) : 0;
        if (kind()==GrandKind.PRISM) return MachineProfile.gregTech() ? PrismWork.pour(this,f,real) : 0;
        if (kind()==GrandKind.WYRM) return MachineProfile.gregTech() ? WyrmWork.pour(this,f,real) : 0;
        if (kind() == GrandKind.VACUUM && (!MachineProfile.gregTech() || f == null || f.amount <= 0 || f.tag != null || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.NANO_FORGE && (!MachineProfile.gregTech() || f == null || f.amount <= 0 || f.tag != null || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.MEGA_ALLOY && (!MachineProfile.gregTech() || f == null || f.amount <= 0 || f.tag != null || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.SOLAR_FACTORY && (!MachineProfile.gregTech() || f == null || f.amount <= 0 || f.tag != null || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.LFTR && (!MachineProfile.gregTech() || !LFTRWork.intake(this, f))) return 0;
        if (kind() == GrandKind.SPARGE && f != null && f.tag != null) return 0;
        if (kind() == GrandKind.EXOTHERMIC_HEARTH && (!MachineProfile.gregTech() || f == null
            || f.tag != null || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.HTGR && (!MachineProfile.gregTech() || mode != 0 || f == null || f.tag != null || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.THORIUM && (mode != 0 || f == null || f.tag != null)) return 0;
        if (kind() == GrandKind.FUEL_PROCESSING && (!MachineProfile.gregTech() || !FuelProcessingWork.intake(this, f))) return 0;
        if (kind() == GrandKind.XL_EXCHANGER && (!MachineProfile.gregTech() || !CascadeWork.intake(this, f))) return 0;
        if (kind() == GrandKind.NEUTRAL_ENGINE && (f == null || f.tag != null || f.amount <= 0 || !pours(f.getFluid()))) return 0;
        if (kind() == GrandKind.OXIDE && f != null && f.tag != null) return 0;
        if (kind() == GrandKind.GREENHOUSE && mode == MixedGarden.MODE && !GardenWork.ordinaryWater(f)) return 0;
        return super.pour(f, real);
    }

    @Override
    int partSlot(int part) {
        if (kind() == GrandKind.ORRERY || kind() == GrandKind.COMPONENT || kind() == GrandKind.EXOTHERMIC_HEARTH || kind() == GrandKind.SOLAR_FACTORY || kind() == GrandKind.MEGA_ALLOY || kind() == GrandKind.NANO_FORGE || kind() == GrandKind.MEGA_CRACKER || kind() == GrandKind.PRISM || kind() == GrandKind.WYRM || kind() == GrandKind.VACUUM || kind() == GrandKind.HTGR || PowerRules.xl(kind()) > 0) return ComponentSlots.index(part);
        return (kind() == GrandKind.ASSEMBLY || kind() == GrandKind.PROCESSION) ? AssemblyWork.slotOf(part) : part;
    }

    @Override
    int wants(net.minecraft.item.ItemStack s) {
        if (!MachineProfile.gregTech()) return 0;
        GrandKind k = kind();
        if (k == GrandKind.DEEP_RIG) return 0;
        if (k == GrandKind.ARENA) return ArenaWork.wants(this, s);
        if (k == GrandKind.SCRIPTORIUM) return ScriptoriumWork.wants(this, s);
        if (k == GrandKind.MASS_ARRAY) return MachineProfile.gregTech() ? MatterArrayWork.wants(this,s) : 0;
        if (k == GrandKind.ZYNGEN) return MachineProfile.gregTech() ? ZyngenWork.wants(this,s) : 0;
        if (k == GrandKind.IMPLOSION || k == GrandKind.ELECTRIC_IMPLOSION || k == GrandKind.QUENCH) return ImplosionWork.wants(this,s);
        if (k == GrandKind.COMPONENT) return ComponentWork.wants(this, s);
        if (k.focus58(mode)) return FocusWork.wants(this, s);
        if (k == GrandKind.GREENHOUSE && mode == MixedGarden.MODE) return MixedGarden.wants(this, s);
        if (k==GrandKind.CHEMICAL) return MachineProfile.gregTech() ? ChemicalWork.wants(this,s) : 0;
        if (k == GrandKind.NAQUADAH_REFINERY) return RefineryWork.wants(this,s);
        if (k==GrandKind.WINDMILL)
            return cpw.mods.fml.common.Loader.isModLoaded("IC2") ? WindWork.wants(this,s) : 0;
        return (k == GrandKind.ASSEMBLY || k == GrandKind.PROCESSION) ? AssemblyWork.wants(this, s) : k == GrandKind.CIRCUIT_LINE ? CircuitWork.wants(this, s) : k == GrandKind.RESEARCH ? ResearchWork.wants(this, s) : 0;
    }

    @Override
    void check() {
        find();
        // Removing an obstruction in the centre need not notify the controller.
        if ((kind().kiln() || kind() == GrandKind.AIR_FILTER) && length == 0 && checkIn == 0 && !kind().shape.clearFlue(worldObj, xCoord, yCoord, zCoord, facing)) checkIn = 40;
    }

    @Override
    boolean valid(int slot, net.minecraft.item.ItemStack s) {
        if (kind()==GrandKind.ORRERY && (slot>=0 && slot<IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot<slots.length
                && OrreryWork.slot(slot,s) && (slot==8 || slot==ComponentSlots.SIZE-1 || passes(s));
        if (kind() == GrandKind.SOLAR_TOWER && slot >= 0 && slot < IN)
            return MachineProfile.gregTech() && MachineProfile.canRun(this)
                && SolarTowerWork.slot(this, slot, s) && passes(s);
        if (kind() == GrandKind.MANUAL && slot >= 0 && slot < IN)
            return MachineProfile.gregTech() && MachineProfile.canRun(this)
                && ManualWork.slot(this, slot, s) && passes(s);
        if (kind() == GrandKind.EXOTHERMIC_HEARTH && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length
                && s != null && (ComponentSlots.extra(slot) || passes(s)) && EmberWork.slot(slot,s);
        if (kind() == GrandKind.HTGR && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null
                && (slot != ComponentSlots.SIZE - 1 || job == null) && passes(s) && GasCooledWork.slot(slot, s);
        if (PowerRules.xl(kind()) > 0 && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null
                && passes(s) && XLTurbineWork.slot(kind(), slot, s);
        if (kind()==GrandKind.MEGA_CRACKER && (slot>=0 && slot<IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot<slots.length && MegaCrackerWork.slot(slot,s);
        if (kind()==GrandKind.PRISM && (slot>=0 && slot<IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot<slots.length && PrismWork.slot(slot,s);
        if (kind()==GrandKind.WYRM && (slot>=0 && slot<IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot<slots.length && WyrmWork.slot(slot,s);
        if (kind() == GrandKind.VACUUM && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null && (ComponentSlots.extra(slot) || passes(s)) && VacuumWork.slot(slot, s);
        if (kind() == GrandKind.NANO_FORGE && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null && (ComponentSlots.extra(slot) || passes(s)) && NanoWork.slot(slot, s);
        if (kind() == GrandKind.MEGA_ALLOY && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null && (ComponentSlots.extra(slot) || passes(s)) && MegaAlloyWork.slot(slot, s);
        if (kind() == GrandKind.PROCESSION && (slot >= 0 && slot < IN + OUT || slot == TileSoloMachine.SLOTS))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length
                && s != null && (slot == TileSoloMachine.SLOTS || passes(s)) && ProcessionWork.slot(slot, s);
        if (kind() == GrandKind.SOLAR_FACTORY && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && s != null && (ComponentSlots.extra(slot) || passes(s)) && SolarFactoryWork.slot(slot, s);
        if (ComponentSlots.drawers(kind()) && (slot >= 0 && slot < IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && slot < slots.length && DrawerWork.slot(this, slot) && DrawerWork.lets(this, s) && (slots[slot] != null || slot >= IN || holds(s) < most(s));
        if (kind() == GrandKind.COLLIDER && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && MachineProfile.canRun(this) && CollideWork.slot(s);
        if (kind() == GrandKind.PLASMA && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && MachineProfile.canRun(this) && PlasmaWork.slot(slot, s);
        if (kind() == GrandKind.QUANTUM && slot >= 0 && slot < IN) return MachineProfile.canRun(this) && passes(s) && QuantumWork.slot(s);
        if (kind() == GrandKind.ARENA && slot >= 0 && slot < IN) return MachineProfile.gregTech() && MachineProfile.canRun(this) && passes(s) && ArenaWork.slot(slot, s);
        if (kind() == GrandKind.SCRIPTORIUM && slot >= 0 && slot < IN)
            return MachineProfile.gregTech() && MachineProfile.canRun(this)
                && s != null && passes(s) && ScriptoriumWork.slot(slot, s);
        if (slot >= ComponentSlots.FIRST)
            return kind() == GrandKind.COMPONENT && ComponentSlots.extra(slot) && slot < slots.length
                && MachineProfile.gregTech() && s != null && s.getItem() != null && s.stackSize > 0
                && s.stackSize <= Math.min(64, s.getMaxStackSize()) && MachineProfile.canRun(this)
                && passes(s) && MachineProfile.accepts(this, s);
        if (slot >= 5 && slot < IN && kind().focus58(mode))
            return MachineProfile.gregTech() && s != null && MachineProfile.canRun(this) && passes(s)
                && FocusWork.slot(kind(), mode, slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.NUCLEAR_SALT)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && NuclearSaltWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.UNIVERSAL_ENGINE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && UniversalWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.ROCKETDYNE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && RocketWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.MICROWAVE_GRINDER)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && (slot >= 7 || passes(s)) && RayVaultWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.ALGAE_POND)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && (slot >= 4 || passes(s)) && PondWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.CULTURE_VAT)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && (slot >= 4 || passes(s)) && VatWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.WAREHOUSE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && (slot >= 4 || passes(s)) && PackWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.VOID_MINER)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && (slot >= 4 || passes(s)) && VoidWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.LFTR)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && LFTRWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.SPARGE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && SpargeWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.THORIUM)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && (slot != 8 || job == null)
                && s != null && passes(s) && ThoriumWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.FUEL_PROCESSING)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && FuelProcessingWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.DEEP_RIG)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s!=null && passes(s) && DeepRigWork.slot(slot,s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.XL_EXCHANGER)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && CascadeWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.LAPOTRONIC)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && LapotronicWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.ACTIVE_TRANSFORMER)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && ActiveWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.NEUTRAL_ENGINE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && NeutralWork.slot(slot, s);
        if (slot>=0 && slot<IN && kind()==GrandKind.MASS_ARRAY)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s!=null && (slot>=6 || passes(s))
                && MatterArrayWork.slot(this,slot,s);
        if (slot >= 0 && slot < IN && (kind() == GrandKind.IMPLOSION || kind() == GrandKind.ELECTRIC_IMPLOSION || kind() == GrandKind.QUENCH || kind() == GrandKind.ZYNGEN))
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s!=null && passes(s)
                && ImplosionWork.slot(kind(),slot,s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.OXIDE)
            return MachineProfile.gregTech() && MachineProfile.canRun(this) && s != null && passes(s) && OxideWork.slot(slot, s);
        if (slot >= 0 && slot < IN && PowerRules.engine(kind())) return EngineWork.slot(kind(), slot, s);
        if (kind() == GrandKind.ASSEMBLY && slot >= 0 && slot < IN + OUT)
            return s != null && MachineProfile.canRun(this) && passes(s) && AssemblyWork.slot(this, slot, s);
        if (kind() == GrandKind.LARGE_REACTOR && slot >= 0 && slot < IN) return false;
        if (kind()==GrandKind.BIO_CHAMBER) return false;
        if (kind()==GrandKind.WINDMILL && slot>=0 && slot<IN)
            return slot==0 && super.valid(slot,s) && MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("IC2")
                && WindWork.wants(this,s)!=0;
        if (kind()==GrandKind.FISHING && slot>=0 && slot<IN) return false;
        if (!super.valid(slot, s)) return false;
        if (kind()==GrandKind.CHEMICAL && slot>=0 && slot<IN)
            return MachineProfile.gregTech() && ChemicalWork.slot(this,slot,s);
        if (kind() == GrandKind.NAQUADAH_REFINERY && slot >= 0 && slot < IN)
            return MachineProfile.gregTech() && RefineryWork.slot(this,slot,s);
        if (slot >= 0 && slot < IN && (kind() == GrandKind.MOLECULAR || kind() == GrandKind.ELEVATOR)) return false;
        if (slot >= 0 && slot < IN && kind() == GrandKind.FUSION)
            return MachineProfile.gregTech() && FusionWork.slot(slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.STAR_FORGE) return false;
        if (slot >= 0 && slot < IN && (kind() == GrandKind.BIO_CHAMBER || kind() == GrandKind.COOLING || kind() == GrandKind.EXTREME)) return false;
        if (slot >= 0 && slot < IN && kind() == GrandKind.THERMAL_BOILER) return ThermalBoilerWork.filter(s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.HARMONY) return false;
        if (slot >= 0 && slot < IN && kind() == GrandKind.RESEARCH)
            return MachineProfile.gregTech() && ResearchWork.slot(this, slot, s);
        if (slot >= 0 && slot < IN && kind() == GrandKind.CIRCUIT_LINE)
            return MachineProfile.gregTech() && CircuitWork.slot(this, slot, s);
        return true;
    }

    @Override
    public boolean wantsCharge(double n) {
        return kind()!=GrandKind.BIO_CHAMBER && super.wantsCharge(n);
    }

    @Override
    public int tier() {
        return kind()==GrandKind.PILE || kind()==GrandKind.WINDMILL ? 1 : super.tier();
    }

    @Override
    boolean pay(int lvl, boolean magic) {
        if (kind() == GrandKind.FUEL_PROCESSING) return MachineProfile.gregTech() && FuelProcessingWork.pay(this, lvl, magic);
        if (kind()==GrandKind.PILE) return MachineProfile.gregTech() && PileWork.pay(this,lvl,magic);
        if (kind()!=GrandKind.WINDMILL) return super.pay(lvl,magic);
        return MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("IC2") && WindWork.pay(this,lvl,magic);
    }

    @Override
    public int parallel() {
        if (kind().focus58(mode)) return MachineProfile.gregTech() ? Math.max(1, FocusWork.parallel(this)) : 1;
        return lanes();
    }

    /** What it does at once without a second setting's parts. */
    int lanes() {
        if (kind()==GrandKind.ORRERY) return Math.max(1,8*tier());
        if (kind() == GrandKind.SOLAR_TOWER) return 1;
        if (kind()==GrandKind.NUCLEAR_SALT)
            return MachineProfile.gregTech() ? 2 * NuclearSaltWork.grade(this) : 0;
        if (kind()==GrandKind.UNIVERSAL_ENGINE) return 1;
        if (kind()==GrandKind.ROCKETDYNE) return 1;
        if (kind()==GrandKind.MICROWAVE_GRINDER) return 1;
        if (kind()==GrandKind.ALGAE_POND) return 1;
        if (kind()==GrandKind.CULTURE_VAT) return 1;
        if (kind()==GrandKind.WAREHOUSE) return MachineProfile.gregTech() ? PackWork.parallel(this) : 0;
        if (kind()==GrandKind.VOID_MINER) return 1;
        if (kind()==GrandKind.MEGA_CRACKER) return MachineProfile.gregTech() ? MegaCrackerWork.parallel() : 0;
        if (kind()==GrandKind.PRISM) return MachineProfile.gregTech() ? PrismWork.parallel(this) : 0;
        if (kind()==GrandKind.WYRM) return 1;
        if (kind()==GrandKind.VACUUM) return 8;
        if (kind()==GrandKind.NANO_FORGE) return 1;
        if (kind()==GrandKind.MEGA_ALLOY) return 256;
        if (kind()==GrandKind.PROCESSION) return 16;
        if (kind()==GrandKind.SOLAR_FACTORY) return MachineProfile.gregTech() ? Math.max(1, SolarFactoryWork.parallel(this)) : 1;
        if (kind()==GrandKind.SCRIPTORIUM || kind()==GrandKind.QUANTUM) return 1;
        if (kind()==GrandKind.SMELTERY) return MachineProfile.gregTech() ? SmelteryWork.LOAD : 1;
        if (kind()==GrandKind.DECAY) return MachineProfile.gregTech() ? DecayWork.LANES : 1;
        if (ComponentSlots.drawers(kind())) return MachineProfile.gregTech() ? DrawerWork.LANES : 1;
        if (kind() == GrandKind.EVERBLOOM) return 1;
        if (kind()==GrandKind.COLLIDER) return MachineProfile.gregTech() ? CollideWork.LANES : 1;
        if (kind()==GrandKind.PLASMA) return MachineProfile.gregTech() ? PlasmaWork.lanes(mode) : 1;
        if (kind()==GrandKind.ARENA) return MachineProfile.gregTech() ? ArenaWork.kills(this) : 1;
        if (kind()==GrandKind.LFTR) return 1;
        if (kind()==GrandKind.SPARGE) return 1;
        if (PowerRules.xl(kind()) > 0) return 1;
        if (kind()==GrandKind.EXOTHERMIC_HEARTH) return MachineProfile.gregTech() ? EmberWork.parallel(this) : 1;
        if (kind()==GrandKind.HTGR) return 1;
        if (kind()==GrandKind.THORIUM) return 1;
        if (kind()==GrandKind.FUEL_PROCESSING) return 1;
        if (kind()==GrandKind.DEEP_RIG) return 1;
        if (kind()==GrandKind.XL_EXCHANGER) return 1;
        if (kind()==GrandKind.LAPOTRONIC) return 1;
        if (kind()==GrandKind.ACTIVE_TRANSFORMER) return 1;
        if (kind()==GrandKind.NEUTRAL_ENGINE) return 1;
        if (kind()==GrandKind.IMPLOSION || kind()==GrandKind.ELECTRIC_IMPLOSION || kind()==GrandKind.QUENCH || kind()==GrandKind.ZYNGEN || kind()==GrandKind.MASS_ARRAY) return MachineProfile.gregTech() ? Math.max(1,ImplosionWork.parallel(this)) : 1;
        if (kind()==GrandKind.OXIDE) return 1;
        if (kind()==GrandKind.THERMAL_WELL) return 1;
        if (kind()==GrandKind.BACKFILL) return 1;
        if (kind()==GrandKind.CHEMICAL) return MachineProfile.gregTech() ? ChemicalWork.parallel(this) : 1;
        if (kind()==GrandKind.DIGESTER) return 1;
        if (kind()==GrandKind.FISHING) return MachineProfile.gregTech() ? FishingWork.parallel(this) : 1;
        if (kind()==GrandKind.TRANSFORM) return 1;
        if (kind()==GrandKind.PRECISE) return MachineProfile.gregTech() ? PreciseWork.parallel(this) : 1;
        if (kind()==GrandKind.PILE) return IN * 64;
        if (kind()==GrandKind.WINDMILL) return 16;
        GrandKind k = kind();
        if (k == GrandKind.NAQUADAH_REFINERY)
            return MachineProfile.gregTech() ? RefineryWork.parallel(this) : 1;
        if (k == GrandKind.LARGE_REACTOR) return 1;
        if (k == GrandKind.RESEARCH || k == GrandKind.SIPHON || k == GrandKind.ELEVATOR || k == GrandKind.FUSION || k == GrandKind.STAR_FORGE || k == GrandKind.HARMONY || PowerRules.rotating(k) || PowerRules.engine(k) || k == GrandKind.AIR_FILTER || k == GrandKind.THERMAL_BOILER || k == GrandKind.BIO_CHAMBER || k == GrandKind.COOLING || k == GrandKind.EXTREME) return 1;
        if (k == GrandKind.MOLECULAR) return MachineProfile.patterns() ? MolecularBridge.parallel(tier()) : 1;
        int base = Math.max(1, k.each * (1 + tier()));
        if (spins()) base *= spun(tier());
        return base + base / 4 * k.shape.sections(length);
    }

    @Override
    void plan(Job j, int eut, int amps, int duration) {
        if (kind().kiln()) GrandKilns.plan(j, duration * time());
        else super.plan(j, eut, amps, duration);
    }

    @Override
    int atOnce(int eut, int amps, int p) {
        return kind().kiln() ? p : super.atOnce(eut, amps, p);
    }

    @Override
    long ampsWanted(long voltage) {
        if (kind() == GrandKind.MICROWAVE_GRINDER) return MachineProfile.gregTech() && tier() >= 3 && length == 5 && checkIn == 0 && job == null ? 1 : 0;
        if (kind() == GrandKind.NEUTRAL_ENGINE) return 0;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return 0;
        if (kind() == GrandKind.LAPOTRONIC) return MachineProfile.gregTech() ? LapotronicWork.requested(this, voltage) : 0;
        if (kind() == GrandKind.UNIVERSAL_ENGINE || kind() == GrandKind.DAYSTAR || kind().ley()) return 0;
        if (kind() == GrandKind.ROCKETDYNE) return 0;
        if (PowerRules.xl(kind()) > 0) return 0;
        if (kind() == GrandKind.HTGR) return MachineProfile.gregTech() && GasCooledWork.supply(this, voltage) ? amps() : 0;
        if (kind() == GrandKind.THORIUM) return MachineProfile.gregTech() && ThoriumWork.supply(this, voltage) ? amps() : 0;
        if (kind() == GrandKind.XL_EXCHANGER) return 0;
        if (kind() == GrandKind.FUEL_PROCESSING) return MachineProfile.gregTech() && FuelProcessingWork.supply(this, voltage) ? 2 : 0;
        if (kind() == GrandKind.ALGAE_POND) return MachineProfile.gregTech() && PondWork.supply(this, voltage) ? 1 : 0;
        if (kind() == GrandKind.CULTURE_VAT) return MachineProfile.gregTech() && VatWork.supply(this, voltage) ? 1 : 0;
        if (kind() == GrandKind.WAREHOUSE) return MachineProfile.gregTech() && PackWork.supply(this, voltage) ? 1 : 0;
        if (kind() == GrandKind.VOID_MINER) return MachineProfile.gregTech() && VoidWork.supply(this, voltage) ? 1 : 0;
        if (kind()==GrandKind.MEGA_CRACKER) return MachineProfile.gregTech() && MegaCrackerWork.supply(this,voltage) ? 6 : 0;
        if (kind()==GrandKind.PRISM) return MachineProfile.gregTech() && PrismWork.supply(this,voltage) ? 2 : 0;
        if (kind()==GrandKind.WYRM) return MachineProfile.gregTech() && WyrmWork.supply(this,voltage) ? 2 : 0;
        if (kind() == GrandKind.VACUUM) return MachineProfile.gregTech() && VacuumWork.supply(this, voltage) ? 4 : 0;
        if (kind() == GrandKind.NANO_FORGE) return MachineProfile.gregTech() && NanoWork.supply(this, voltage) ? 4 : 0;
        if (kind() == GrandKind.MEGA_ALLOY) return MachineProfile.gregTech() && MegaAlloyWork.supply(this, voltage) ? 4 : 0;
        if (kind() == GrandKind.PROCESSION) return MachineProfile.gregTech() && ProcessionWork.supply(this, voltage) ? 16 : 0;
        if (kind() == GrandKind.SOLAR_FACTORY) return MachineProfile.gregTech() && SolarFactoryWork.supply(this, voltage) ? 4 : 0;
        if (kind() == GrandKind.NUCLEAR_SALT) return MachineProfile.gregTech() && NuclearSaltWork.supply(this, voltage) ? 4 : 0;
        return super.ampsWanted(voltage);
    }

    @Override
    public long injectEnergyUnits(net.minecraftforge.common.util.ForgeDirection side, long volts, long amps) {
        if (kind() == GrandKind.NEUTRAL_ENGINE) return 0;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return 0;
        if (kind() == GrandKind.LAPOTRONIC) return MachineProfile.gregTech() && GrandWork.of(kind()) != null
            ? LapotronicWork.accept(this, side, volts, amps) : 0;
        if (kind() == GrandKind.XL_EXCHANGER) return 0;
        if (kind() == GrandKind.SOLAR_TOWER) return 0;
        if (kind() == GrandKind.PROCESSION && (!MachineProfile.gregTech() || !ProcessionWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.SOLAR_FACTORY && (!MachineProfile.gregTech() || !SolarFactoryWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.NUCLEAR_SALT && (!MachineProfile.gregTech() || !NuclearSaltWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.UNIVERSAL_ENGINE || kind() == GrandKind.DAYSTAR || kind().ley()) return 0;
        if (kind() == GrandKind.ROCKETDYNE) return 0;
        if (PowerRules.xl(kind()) > 0) return 0;
        if (kind() == GrandKind.HTGR && (!MachineProfile.gregTech() || !GasCooledWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.THORIUM && (!MachineProfile.gregTech() || !ThoriumWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.FUEL_PROCESSING && (!MachineProfile.gregTech() || !FuelProcessingWork.supply(this, volts))) return 0;
        if (kind() == GrandKind.MANUAL) return 0; // only the service pair can inject
        return kind()==GrandKind.PILE || kind()==GrandKind.WINDMILL || kind().kiln() || kind() == GrandKind.THERMAL_BOILER || kind() == GrandKind.BIO_CHAMBER || kind() == GrandKind.COOLING || kind() == GrandKind.EXTREME || kind() == GrandKind.RAIN ? 0 : super.injectEnergyUnits(side, volts, amps);
    }

    @Override
    public boolean inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection side) {
        if (kind() == GrandKind.NEUTRAL_ENGINE) return false;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return false;
        if (kind() == GrandKind.LAPOTRONIC) return MachineProfile.gregTech() && LapotronicWork.port(this, side, true);
        if (kind() == GrandKind.XL_EXCHANGER) return false;
        if (kind() == GrandKind.SOLAR_TOWER) return false;
        if (kind() == GrandKind.MANUAL) return false;
        return kind()!=GrandKind.PILE && kind()!=GrandKind.WINDMILL && !kind().kiln() && kind() != GrandKind.THERMAL_BOILER && kind() != GrandKind.BIO_CHAMBER && kind() != GrandKind.COOLING && kind() != GrandKind.EXTREME && kind() != GrandKind.RAIN && super.inputEnergyFrom(side);
    }

    @Override
    public boolean outputsEnergyTo(net.minecraftforge.common.util.ForgeDirection side) {
        if (kind() == GrandKind.LAPOTRONIC) return MachineProfile.gregTech() && LapotronicWork.port(this, side, false);
        return super.outputsEnergyTo(side);
    }

    @Override
    double time() {
        return (kind().time) / (spins() ? spin(tier()) : 1);
    }

    @Override
    double power() {
        return (spins() ? .65 : kind().power) * Math.pow(.95, spare / 900);
    }

    /** How many times its other work a tower spins at once: the Spinmatron it stands beside overclocks further with every tier. */
    static int spun(int tier) {
        return tier < 7 ? 1 : tier < 10 ? 3 : 4;
    }

    /** And how much faster: more at once would find no room for what they make. */
    static int spin(int tier) {
        return tier < 11 ? 1 : tier == 11 ? 2 : 8; // from core 12 a full load of 64 stacks takes one tick
    }

    private boolean spins() {
        return kind() == GrandKind.SEPARATORIUM && mode == 0;
    }

    @Override
    int amps() {
        if (kind() == GrandKind.MICROWAVE_GRINDER) return 1;
        if (kind() == GrandKind.NEUTRAL_ENGINE) return 0;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return MachineProfile.gregTech() ? ActiveWork.inputAmps(this) : 0;
        if (kind() == GrandKind.LAPOTRONIC) return mode == 2 ? 0 : 16;
        if (kind() == GrandKind.XL_EXCHANGER) return 0;
        if (kind() == GrandKind.SOLAR_TOWER) return 0;
        if (kind() == GrandKind.ALGAE_POND) return 1;
        if (kind() == GrandKind.CULTURE_VAT) return 1;
        if (kind() == GrandKind.WAREHOUSE) return 1;
        if (kind() == GrandKind.VOID_MINER) return 1;
        if (kind()==GrandKind.MEGA_CRACKER) return 6;
        if (kind()==GrandKind.PRISM) return 2;
        if (kind()==GrandKind.WYRM) return 2;
        if (kind() == GrandKind.VACUUM) return 4;
        if (kind() == GrandKind.NANO_FORGE) return 4;
        if (kind() == GrandKind.MEGA_ALLOY) return 4;
        if (kind() == GrandKind.PROCESSION) return 16;
        if (kind() == GrandKind.SOLAR_FACTORY) return 4;
        if (kind() == GrandKind.NUCLEAR_SALT) return 4;
        if (kind() == GrandKind.UNIVERSAL_ENGINE) return MachineProfile.gregTech() ? UniversalWork.amps(this) : 0;
        if (kind() == GrandKind.ROCKETDYNE) return MachineProfile.gregTech() ? RocketWork.amps(this) : 0;
        if (PowerRules.xl(kind()) > 0) return 16;
        if (kind() == GrandKind.HTGR) return 2 * (1 + energyHatches);
        if (kind() == GrandKind.THORIUM) return 2 * (1 + energyHatches);
        if (kind() == GrandKind.FUEL_PROCESSING) return 2;
        if (kind() == GrandKind.MANUAL) return 2;
        if (kind() == GrandKind.STILLPOINT || kind() == GrandKind.CROWN || kind() == GrandKind.EVERBLOOM) return 16 * AMPS * (1 + energyHatches); // GregTech's take lasers
        if (kind() == GrandKind.STARDOCK) return MachineProfile.gregTech() ? DockWork.amps(tier()) * (1 + energyHatches) : 0;
        return AMPS * (1 + energyHatches);
    }

    @Override
    double euCap() {
        if (kind() == GrandKind.NEUTRAL_ENGINE) return MachineProfile.gregTech() ? NeutralWork.capacity(this) : 0;
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) return MachineProfile.gregTech() ? ActiveWork.capacity(this) : 0;
        if (kind() == GrandKind.LAPOTRONIC) return MachineProfile.gregTech() ? LapotronicWork.capacity(this) : 0;
        if (kind() == GrandKind.UNIVERSAL_ENGINE || kind() == GrandKind.DAYSTAR || kind().ley()) return 0;
        if (kind() == GrandKind.ROCKETDYNE) return 0;
        if (PowerRules.xl(kind()) > 0) return 0;
        if (kind() == GrandKind.LFTR) return 0;
        if (kind() == GrandKind.XL_EXCHANGER) return 0;
        if (kind() == GrandKind.SOLAR_TOWER) return 0;
        if (kind() == GrandKind.MANUAL) return MachineProfile.gregTech() ? ManualWork.capacity(this) : 0;
        if (PowerRules.store(kind()) > 0) return volts() * (double) PowerRules.store(kind());
        if (PowerRules.source(kind())) return volts() * 256.0;
        if (kind()==GrandKind.PILE || kind()==GrandKind.WINDMILL || kind().kiln() || kind() == GrandKind.THERMAL_BOILER || kind() == GrandKind.BIO_CHAMBER || kind() == GrandKind.COOLING || kind() == GrandKind.EXTREME || kind() == GrandKind.RAIN) return 0;
        if (kind() == GrandKind.STILLPOINT || kind() == GrandKind.STARDOCK || kind() == GrandKind.CROWN || kind() == GrandKind.EVERBLOOM) return volts() * 32.0 * amps(); // eight ticks at x4
        return volts() * (double) STORE * AMPS / 2;
    }

    @Override
    double drain(int lvl) {
        return DRAIN[lvl] * tier() * (1 + .25 * kind().shape.sections(length));
    }

    @Override
    int pullCap() {
        GrandKind k = kind();
        if (k == GrandKind.EXTREME || k == GrandKind.PLASMA) return fluidCap();
        return k == GrandKind.HARMONY || k == GrandKind.THERMAL_BOILER || k == GrandKind.THERMAL_WELL || k == GrandKind.XL_EXCHANGER || k == GrandKind.DEEP_RIG || k == GrandKind.FUSION ? 32_768_000 : 4_096_000;
    }

    @Override
    int fluidCap() {
        if (PowerRules.source(kind())) return room(320);
        if (kind() == GrandKind.FRACTIONATOR) return 128_000_000; // liquid air comes by the hundred million
        if (kind() == GrandKind.CONDENSER) return Integer.MAX_VALUE; // and water for its singularity by two thousand
        if (kind() == GrandKind.STARDOCK || kind() == GrandKind.CROWN) return 2_000_000_000;
        if (kind() == GrandKind.PLASMA) return 1_024_000_000;
        if (kind() == GrandKind.SEPARATORIUM && tier() >= 11) return 1_024_000_000;
        return kind() == GrandKind.EXTREME ? 256_000_000 : FLUID_CAP;
    }

    @Override
    int chargeCap() {
        return CHARGE_CAP;
    }

    // ---- its blocks -----------------------------------------------------------------------------------------------------

    @Override
    void formed() {
        if (kind() == GrandKind.NEUTRAL_ENGINE && MachineProfile.gregTech()) NeutralWork.formed(this);
        if (kind() == GrandKind.ACTIVE_TRANSFORMER && MachineProfile.gregTech()) ActiveWork.formed(this);
        if (kind() == GrandKind.LAPOTRONIC && MachineProfile.gregTech()) LapotronicWork.formed(this);
        if (kind() == GrandKind.SOLAR_TOWER && MachineProfile.gregTech()) SolarTowerWork.formed(this);
        if (kind() == GrandKind.MANUAL && MachineProfile.gregTech()) ManualWork.formed(this);
        energyHatches = 0;
        alarms.clear();
        alarm = false;
        each((x, y, z) -> {
            if (worldObj.getBlock(x, y, z) != ModBlocks.grandHatch) return;
            int k = worldObj.getBlockMetadata(x, y, z) & 7;
            if (k == BlockGrandPart.ENERGY) energyHatches++;
            if (k == BlockGrandPart.MAINTENANCE) alarms.add(new int[] { x, y, z });
        });
        changed = true;
    }

    @Override
    void unform() {
        if (kind() == GrandKind.CONDENSER) {
            used = level = 0;
            onMagic = false;
        }
        if (kind() == GrandKind.FUSION && MachineProfile.gregTech() && worldObj != null && !worldObj.isRemote)
            FusionWork.quench(this);
        super.unform();
        SoloWork w = SoloWork.of(kind());
        if (w != null) w.stopped(this);
        live = null;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        gone();
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        gone();
    }

    private void gone() {
        if (worldObj == null || worldObj.isRemote || length <= 0) return;
        SoloWork w = SoloWork.of(kind());
        if (w != null) w.stopped(this);
        live = null;
    }

    /** Something keeps it from working. */
    boolean stuck() {
        return length > 0 && trouble(status);
    }

    @Override
    void pullTags() {
        if (kind() == GrandKind.CONDENSER && MachineProfile.gregTech() && CondenserWork.linked(this)) {
            CondenserWork.service(this);
            pullMagic(TAG_MAGIC, null);
            return;
        }
        super.pullTags();
    }

    @Override
    boolean click(net.minecraft.entity.player.EntityPlayer p) {
        if (kind() == GrandKind.CONDENSER && MachineProfile.gregTech() && CondenserWork.click(this, p))
            return true;
        return super.click(p);
    }

    @Override
    boolean draw(String scope, String barrel) {
        return ComponentSlots.drawers(kind()) && MachineProfile.gregTech() && DrawerWork.draw(this, scope, barrel);
    }

    @Override
    void dropAll() {
        // The block may already be air. Use only the marker on this server tile.
        if (job != null && job.extra != null && job.extra.hasKey("ValierHeat73", 10) && MachineProfile.gregTech())
            ThoriumWork.broken(this);
        if (job != null && job.extra != null && job.extra.hasKey("ValierGas74", 10) && MachineProfile.gregTech()) GasCooledWork.broken(this);
        if (kind() == GrandKind.SCRIPTORIUM && MachineProfile.gregTech()) {
            net.minecraft.item.ItemStack note = ScriptoriumWork.broken(this);
            if (note != null) worldObj.spawnEntityInWorld(new net.minecraft.entity.item.EntityItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, note));
            job = null;
        }
        if ((ComponentSlots.drawers(kind()) || kind() == GrandKind.EVERBLOOM) && MachineProfile.gregTech()) DrawerWork.broken(this, DrawerWork.PARTS, "Nanites", "Haul", CrownWork.OFFER);
        if (kind() == GrandKind.LIBRARIUM && MachineProfile.gregTech()) { // all it has read, in one book
            net.minecraft.item.ItemStack tome = LibraryWork.tome(this);
            if (tome != null) DrawerWork.drop(this, tome);
        }
        if (own.hasKey("Reserve49") && MachineProfile.gregTech()) CondenserWork.broken(this);
        if (kind() == GrandKind.OBSERVATORY && MachineProfile.gregTech() && GrandWork.of(kind()) != null) ObservatoryWork.broken(this);
        if (kind() == GrandKind.DAYSTAR && MachineProfile.gregTech()) DaystarWork.broken(this);
        if (kind() == GrandKind.ECLIPSE && MachineProfile.gregTech()) EclipseWork.broken(this);
        super.dropAll();
    }

    @Override
    void work() {
        if (posed()) return;
        spill();
        if (clock % 5 == 0 && ComponentSlots.drawers(kind()) && MachineProfile.gregTech()) DrawerWork.sweep(this);
        if (kind() == GrandKind.OBSERVATORY && MachineProfile.gregTech() && GrandWork.of(kind()) != null) {
            if (clock % 5 == 0) ObservatoryWork.sweep(this);
            if (clock % 20 == 0) {
                ObservatoryWork.pull(this);
                ObservatoryWork.look(this, clock % 40 == 0);
            }
        }
        if (kind() == GrandKind.EVERBLOOM && own.hasKey(EverbloomWork.HAUL) && GrandWork.of(kind()) instanceof DrawerWork) ((DrawerWork) GrandWork.of(kind())).swept(this);
        if (kind() == GrandKind.XL_EXCHANGER || kind() == GrandKind.DEEP_RIG) {
            SoloWork w = MachineProfile.gregTech() && MachineProfile.canRun(this) ? GrandWork.of(kind()) : null;
            if (w == null) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
            } else w.tick(this);
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastCoilDisplay) {
                lastCoilDisplay = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.LAPOTRONIC) {
            int before = status == RUNNING ? level + 1 : 0;
            SoloWork bank = MachineProfile.gregTech() && MachineProfile.canRun(this) ? GrandWork.of(kind()) : null;
            if (bank == null) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
            } else bank.tick(this);
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastCoilDisplay || display != before) {
                lastCoilDisplay = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.ACTIVE_TRANSFORMER) {
            int before = status == RUNNING ? level + 1 : 0;
            SoloWork passBus = MachineProfile.gregTech() && MachineProfile.canRun(this) ? GrandWork.of(kind()) : null;
            if (passBus == null) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
            } else passBus.tick(this);
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastCoilDisplay || display != before) {
                lastCoilDisplay = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.MICROWAVE_GRINDER || kind() == GrandKind.NEUTRAL_ENGINE) {
            int before = status == RUNNING ? level + 1 : 0;
            SoloWork passBus = MachineProfile.gregTech() && MachineProfile.canRun(this) ? GrandWork.of(kind()) : null;
            if (passBus == null) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
            } else passBus.tick(this);
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastCoilDisplay || display != before) {
                lastCoilDisplay = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.EXOTHERMIC_HEARTH) {
            if (MachineProfile.gregTech() && MachineProfile.canRun(this) && GrandWork.of(kind())!=null) {
                onMagic=false;
                super.work();
            } else {
                status=STOPPED;
                used=level=0;
                onMagic=false;
            }
            int display=status==RUNNING ? level+1 : 0;
            if (display!=lastCoilDisplay) {
                lastCoilDisplay=display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.IMPLOSION || kind() == GrandKind.ELECTRIC_IMPLOSION || kind() == GrandKind.QUENCH || kind() == GrandKind.ZYNGEN || kind() == GrandKind.MASS_ARRAY) {
            if (MachineProfile.gregTech() && MachineProfile.canRun(this) && ImplosionWork.ofPress(kind())!=null) {
                onMagic=false;
                super.work();
            } else {
                status=STOPPED;
                used=level=0;
                onMagic=false;
            }
            int display=status==RUNNING ? level+1 : 0;
            if (display!=lastCoilDisplay) {
                lastCoilDisplay=display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.SOLAR_TOWER) {
            SoloWork solar = MachineProfile.gregTech() ? SoloWork.of(kind()) : null;
            if (solar == null || job != null || !SolarTowerWork.enabled(this)) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
            } else {
                if (clock % 5 == 0) giveOut();
                solar.tick(this);
            }
            if ((clock & 3) == 0 && lastCoilDisplay != (status == RUNNING ? 1 + level : 0)) {
                lastCoilDisplay = status == RUNNING ? 1 + level : 0;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.MANUAL) {
            SoloWork coil = MachineProfile.gregTech() ? SoloWork.of(kind()) : null;
            if (coil == null || job != null || redstone < 0 || redstone > 2 || !allowed()) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
                if (ledger != null) ledger.sent = 0;
            } else coil.tick(this);
            if ((clock & 3) == 0 && lastCoilDisplay != (status == RUNNING ? 1 + level : 0)) {
                lastCoilDisplay = status == RUNNING ? 1 + level : 0;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.ALGAE_POND) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !PondWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.CULTURE_VAT) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !VatWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.WAREHOUSE) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !PackWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.VOID_MINER) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !VoidWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind()==GrandKind.MEGA_CRACKER) {
            onMagic=false;
            if (MachineProfile.gregTech() && MegaCrackerWork.local(this) && GrandWork.of(kind())!=null) super.work();
            else { status=STOPPED; used=level=0; }
            int display=status==RUNNING ? level+1 : 0;
            if (display!=lastMist) {
                lastMist=display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind()==GrandKind.PRISM) {
            onMagic=false;
            if (MachineProfile.gregTech() && PrismWork.local(this) && GrandWork.of(kind())!=null) super.work();
            else { status=STOPPED; used=level=0; }
            int display=status==RUNNING ? level+1 : 0;
            if (display!=lastMist) {
                lastMist=display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind()==GrandKind.WYRM) {
            onMagic=false;
            if (MachineProfile.gregTech() && WyrmWork.local(this) && GrandWork.of(kind())!=null) super.work();
            else { status=STOPPED; used=level=0; }
            int display=status==RUNNING ? level+1 : 0;
            if (display!=lastMist) {
                lastMist=display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.VACUUM) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !VacuumWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.NANO_FORGE) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !NanoWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.MEGA_ALLOY) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !MegaAlloyWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.PROCESSION) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !ProcessionWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.SOLAR_FACTORY) {
            onMagic = false;
            if (!MachineProfile.gregTech() || !SolarFactoryWork.local(this) || GrandWork.of(kind()) == null) {
                status = STOPPED;
                level = 0;
                used = 0;
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.NUCLEAR_SALT) {
            if (!MachineProfile.gregTech() || !NuclearSaltWork.ready(this)) {
                status = why == 0 ? STOPPED : why;
                level = 0;
                used = 0;
                onMagic = false;
                if (status == FULL && clock % 5 == 0) giveOut();
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.ROCKETDYNE || kind() == GrandKind.UNIVERSAL_ENGINE || kind() == GrandKind.LFTR || kind() == GrandKind.DAYSTAR || kind() == GrandKind.ECLIPSE || kind().ley() || kind() == GrandKind.PILLAR || PowerRules.xl(kind()) > 0) {
            SoloWork reactor = MachineProfile.gregTech() ? SoloWork.of(kind()) : null;
            if (reactor == null || job != null) {
                status = STOPPED;
                used = level = 0;
                onMagic = false;
                if (ledger != null) ledger.sent = ledger.rotorLimit = 0;
            } else {
                if (clock % 5 == 0) giveOut();
                reactor.tick(this);
            }
            if ((clock & 3) == 0 && lastCoilDisplay != (status == RUNNING ? 1 + level : 0)) {
                lastCoilDisplay = status == RUNNING ? 1 + level : 0;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.SPARGE) {
            if (!MachineProfile.gregTech() || !SpargeWork.ready(this)) {
                status = why == 0 ? STOPPED : why;
                level = 0;
                used = 0;
                onMagic = false;
                if (status == FULL && clock % 5 == 0) giveOut();
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.THORIUM || kind() == GrandKind.HTGR) {
            SoloWork w = MachineProfile.gregTech() ? GrandWork.of(kind()) : null;
            if (w == null || redstone < 0 || redstone > 2 || !allowed()) {
                status = STOPPED;
                level = 0;
                used = 0;
                onMagic = false;
            } else {
                if (clock % 5 == 0) giveOut();
                w.tick(this);
            }
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.FUEL_PROCESSING) {
            if (!MachineProfile.gregTech() || !FuelProcessingWork.ready(this)) {
                status = why == 0 ? STOPPED : why;
                level = 0;
                used = 0;
                onMagic = false;
                if (status == FULL && clock % 5 == 0) giveOut();
            } else super.work();
            int display = status == RUNNING ? level + 1 : 0;
            if (display != lastMist) {
                lastMist = display;
                sync();
            }
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.OXIDE && (job != null || !MachineProfile.gregTech() || GrandWork.of(kind()) == null)) {
            status = STOPPED;
            level = 0;
            used = 0;
            onMagic = false;
            if (ledger != null) ledger.sent = 0;
            updateAlarm();
            return;
        }
        if (job != null && job.extra != null && job.extra.hasKey("Focus58")
            && (!MachineProfile.gregTech() || !FocusWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (kind() == GrandKind.CONDENSER && MachineProfile.gregTech() && CondenserWork.tick(this)) {
            updateAlarm();
            return;
        }
        // A saved ticket must never run through the ordinary finisher in a different profile.
        if (job != null && job.extra != null && job.extra.hasKey("Reserve49")) {
            status = STOPPED;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind() == GrandKind.GREENHOUSE && (!MachineProfile.gregTech() || !GardenWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind() == GrandKind.NAQUADAH_REFINERY && (!MachineProfile.gregTech() || !RefineryWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind()==GrandKind.PRECISE && (!MachineProfile.gregTech() || !PreciseWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind()==GrandKind.TRANSFORM && (!MachineProfile.gregTech() || !TransformWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind()==GrandKind.FISHING && (!MachineProfile.gregTech() || !FishingWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind()==GrandKind.DIGESTER && (!MachineProfile.gregTech() || !DigesterWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind()==GrandKind.CHEMICAL && (!MachineProfile.gregTech() || !ChemicalWork.ready(this))) {
            status = why==0 ? STOPPED : why;
            used = level = 0;
            onMagic = false;
            updateAlarm();
            return;
        }
        if (job != null && kind() == GrandKind.SIPHON && (!MachineProfile.gregTech() || !OrbitalWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            updateAlarm();
            return;
        }
        if (job!=null && kind()==GrandKind.ORRERY && (!MachineProfile.gregTech() || !OrreryWork.ready(this))) {
            status=LACKS;
            used=level=0;
            onMagic=false;
            updateAlarm();
            return;
        }
        if (job != null && kind() == GrandKind.COMPONENT && (!MachineProfile.gregTech() || !ComponentWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            updateAlarm();
            return;
        }
        if (job != null && (kind() == GrandKind.PCB || kind() == GrandKind.CIRCUIT_LINE)
            && (!MachineProfile.gregTech() || !CircuitWork.ready(this))) {
            status = why == 0 ? STOPPED : why;
            used = level = 0;
            updateAlarm();
            return;
        }
        if (job != null && kind() != GrandKind.FUSION && ArcaneDrive.minimum(kind()) > 0 && tier() < ArcaneDrive.required(kind(), job)) {
            status = BETTER_CORE;
            used = level = 0;
            updateAlarm();
            return;
        }
        if (OreKinds.contains(kind()) && job != null && tier() < 4) {
            status = BETTER_CORE;
            used = level = 0;
            updateAlarm();
            return;
        }
        if (kind().thermal() && job != null && MachineProfile.gregTech()) {
            int lock = GrandThermal.hold(this);
            if (lock != 0) {
                if (clock % 5 == 0) giveOut();
                status = lock;
                used = level = 0;
                updateAlarm();
                return;
            }
        }
        if (kind() == GrandKind.AIR_FILTER && clock % 20 == 0
            && !kind().shape.clearFlue(worldObj, xCoord, yCoord, zCoord, facing)) {
            check();
            level = 0;
            used = 0;
            status = UNFINISHED;
            return;
        }
        if (kind().kiln()) {
            // No free electric fallback on a fuel-fired machine. Preserve the requested setting across ticks.
            if (clock % 20 == 0 && !kind().shape.clearFlue(worldObj, xCoord, yCoord, zCoord, facing)) {
                check();
                if (length == 0) { // else its middle is only in a chunk that isn't loaded
                    level = 0;
                    status = UNFINISHED;
                    return;
                }
            }
            int requested = overclock;
            overclock = GrandKilns.boost(requested, charge, drain(requested));
            try {
                super.work();
            } finally {
                overclock = requested;
            }
        } else super.work();
        updateAlarm();
    }

    private transient int lastMist;
    private transient int lastCoilDisplay;

    private void updateAlarm() {
        if (alarms.isEmpty() || clock % 10 != 0 || stuck() == alarm) return;
        alarm = !alarm;
        for (int[] p : alarms) worldObj.notifyBlocksOfNeighborChange(p[0], p[1], p[2], ModBlocks.grandHatch);
    }

    /** Its light is out until it is whole again. */
    @Override
    void idle() {
        status = UNFINISHED;
        level = 0;
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    @Override
    void show(NBTTagCompound t) {
        if (star != 0) t.setLong("Star", star);
        if (tint != 0) t.setInteger("Tint", tint);
        if (many > 1) t.setShort("Many", (short) Math.min(many, 1000));
        if (!rows.isEmpty()) t.setString("Rows", rows);
        super.show(t);
        if (status != RUNNING) t.setByte("O", (byte) 0);
        else if (PowerRules.xl(kind()) > 0) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.UNIVERSAL_ENGINE || kind() == GrandKind.DAYSTAR || kind().ley() || kind() == GrandKind.PILLAR) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.ROCKETDYNE) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.MICROWAVE_GRINDER) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.ALGAE_POND) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.CULTURE_VAT) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.WAREHOUSE) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.VOID_MINER) t.setByte("O", PowerRules.shown(true, level));
        else if (kind()==GrandKind.MEGA_CRACKER) t.setByte("O",PowerRules.shown(true,level));
        else if (kind()==GrandKind.PRISM) t.setByte("O",PowerRules.shown(true,level));
        else if (kind()==GrandKind.WYRM) t.setByte("O",PowerRules.shown(true,level));
        else if (kind() == GrandKind.VACUUM) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.NANO_FORGE) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.MEGA_ALLOY) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.PROCESSION) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.SOLAR_FACTORY) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.LFTR) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.XL_EXCHANGER || kind() == GrandKind.DEEP_RIG) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.LAPOTRONIC) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.ACTIVE_TRANSFORMER) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.NEUTRAL_ENGINE) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.EXOTHERMIC_HEARTH) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.IMPLOSION || kind() == GrandKind.ELECTRIC_IMPLOSION || kind() == GrandKind.QUENCH || kind() == GrandKind.ZYNGEN || kind() == GrandKind.MASS_ARRAY) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.SOLAR_TOWER || kind() == GrandKind.MANUAL || kind() == GrandKind.SPARGE || kind() == GrandKind.NUCLEAR_SALT || kind() == GrandKind.FUEL_PROCESSING || kind() == GrandKind.THORIUM || kind() == GrandKind.HTGR || kind().focus58(mode)) t.setByte("O", PowerRules.shown(true, level));
        else if (kind() == GrandKind.CONDENSER && level > 0) t.setByte("O", (byte) (level | 8));
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int was = length;
        long fell = shownStar;
        super.onDataPacket(net, pkt);
        NBTTagCompound n = pkt.func_148857_g();
        shownStar = n.getLong("Star");
        shownTint = n.getInteger("Tint");
        shownMany = n.getShort("Many");
        shownRows = n.getString("Rows");
        if (shownStar != fell && shownStar != 0 && worldObj != null) com.valier.tweaks.ValierTweaks.proxy.starCalled(this);
        if (was != length && worldObj != null) {
            worldObj.func_147479_m(xCoord, yCoord, zCoord);
            worldObj.func_147451_t(xCoord, yCoord, zCoord);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB b = bounds();
        int up = com.valier.tweaks.client.HallFx.height(kind());
        return up == 0 ? b : b.expand(up > 60 ? 34 : 4, 0, up > 60 ? 34 : 4).addCoord(0, up, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return com.valier.tweaks.client.HallFx.height(kind()) > 60 ? 320 * 320 : 160 * 160;
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (slots.length == TileSoloMachine.SLOTS + 1) t.setBoolean("ProcessionWide104", true);
        else t.removeTag("ProcessionWide104");
        if (fluidIn.length == ComponentSlots.WIDE_TANKS) t.setBoolean(ComponentSlots.WIDE, true);
        else t.removeTag(ComponentSlots.WIDE);
        if (slots.length == ComponentSlots.SIZE) t.setBoolean(ComponentSlots.MARKER, true);
        else t.removeTag(ComponentSlots.MARKER);
        if (length == 11) t.setBoolean("Tall73", true);
        else t.removeTag("Tall73");
        if (length == 10) t.setString("LongEngine", "wyrmheart_engine");
        else t.removeTag("LongEngine");
        if (live != null && MachineProfile.gregTech()) SolarTowerWork.save(this);
        if (!own.hasNoTags()) t.setTag("Own", own);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        // Chunk loading may call this before the tile has a world. Restore capacity BEFORE decoding.
        if (t.getBoolean(ComponentSlots.MARKER)) ComponentSlots.prepare(this);
        else if (t.getBoolean("ProcessionWide104")) ComponentSlots.procession(this);
        if (t.getBoolean(ComponentSlots.WIDE)) ComponentSlots.wide(this);
        super.readFromNBT(t);
        if (t.getBoolean("ProcessionWide104")) {
            live = null;
            checkIn = 1;
        }
        // The last occupied depth of a 10-block body is offset nine. Recheck before use.
        if (t.getByte("Length") == 10 && "wyrmheart_engine".equals(t.getString("LongEngine"))) {
            length = 10;
            checkIn = 1;
        }
        if (t.getByte("Length") == 11 && t.getBoolean("Tall73")) {
            length = 11;
            checkIn = 1;
        }
        // Revalidate the actual structure before any bank IO, even if deserializing into an existing tile.
        if (t.getCompoundTag("Own").hasKey("BankTick82") || t.getCompoundTag("Own").hasKey("BankRan82")) {
            live = null;
            checkIn = 1;
        }
        // Revalidate the actual structure before any power transfer, even if deserializing into an existing tile.
        if (t.getCompoundTag("Own").hasKey("PassAt83") || t.getCompoundTag("Own").hasKey("PassRan83")) {
            live = null;
            checkIn = 1;
        }
        // Revalidate the actual structure before any power transfer, even if deserializing into an existing tile.
        if (t.getCompoundTag("Own").hasKey("AcidAt86") || t.getCompoundTag("Own").hasKey("Toxic86")) {
            live = null;
            checkIn = 1;
        }
        own = t.getCompoundTag("Own");
        if (own.hasKey("StepInput65") || own.hasKey("HelioAge68")) {
            live = null;
            checkIn = 1;
        }
    }
}
