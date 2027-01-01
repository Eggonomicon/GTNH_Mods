package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** 2.20.0: the single block machines' menu. */
public class SoloMenu extends RecipeMenu {

    public static final int ROUTE_KEY = 51, ROUTE_COUNT = 52, ROUTE_TARGET = 53;
    /** 2.32.0: the Auric Observatory's stars, by their numbers. */
    public static final int STAR_FEED = 54, STAR_JOIN = 55, STAR_TAKE = 56;

    public boolean routing() {
        return kind == SoloKind.ITEM_ROUTER || kind == SoloKind.RECIPE_FILTER;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (kind == SoloKind.BEAM && m != null && !TransferWork.mayUse(m, p)) return false;
        return (!routing() || m == null || RoutingWork.mayEdit(m, p)) && super.canInteractWith(p);
    }

    @Override
    boolean act(EntityPlayer p, int action, int a, int button, ItemStack stack, String text) {
        if (kind == SoloKind.BEAM) {
            if (m == null || p == null || p.openContainer != this || !canInteractWith(p)
                || stack != null || button != 0) return false;
            if (action == TAG && a == 0) {
                boolean ok = TransferWork.mayUse(m, p) && TransferWork.edit(m, text);
                if (!ok) p.addChatMessage(new net.minecraft.util.ChatComponentText("Invalid target. Use x,y,z or x,y,z,dimension. The previous target remains."));
                return ok;
            }
            if (action == TAG && a == 1 && text != null && text.length() <= TileMachine.MAX_TAGS_TEXT)
                return super.act(p, TAG, TileSoloMachine.TAG_MAGIC, 0, null, text);
            if (action != OVERCLOCK && action != REDSTONE || text != null) return false;
            return super.act(p, action, a, 0, null, null);
        }
        if (action >= STAR_FEED && action <= STAR_TAKE) return kind == GrandKind.OBSERVATORY && m instanceof TileGrandMachine && p != null && p.openContainer == this && canInteractWith(p) && MachineProfile.gregTech()
            && SoloWork.of(kind) != null && ObservatoryWork.act((TileGrandMachine) m, action, a, button);
        if (TesseractWork.handles(kind) && action == TAG && a == 1) return super.act(p, TAG, TileSoloMachine.TAG_MAGIC, button, stack, text);
        if (!routing()) return super.act(p, action, a, button, stack, text);
        if (m == null || m.kind() != kind || p == null || p.openContainer != this || !canInteractWith(p)
            || stack != null || !MachineProfile.gregTech()) return false;
        if (action == TAG) {
            if (a < 0 || a >= m.tags.length || text == null || text.length() > TileMachine.MAX_TAGS_TEXT
                || button != 0 || a == 2 || a == 3 || a == 1 && kind == SoloKind.ITEM_ROUTER) return false;
        } else {
            if (text != null) return false;
            switch (action) {
                case ROUTE_KEY:
                case ROUTE_COUNT:
                case ROUTE_TARGET:
                    return RoutingWork.edit(m, p, action, a, button);
                case MODE:
                    if (kind != SoloKind.RECIPE_FILTER || a != 0 || button != 0) return false;
                    break;
                case OVERCLOCK:
                    if (a < 0 || a >= TileMachine.LEVELS || button != 0) return false;
                    break;
                case REDSTONE:
                    if (a != 0 || button != 0) return false;
                    break;
                default:
                    return false;
            }
        }
        return super.act(p, action, a, button, null, text);
    }

    private static final int[][] AT = places(237, 128), LINE = line(), COMPONENT = ComponentSlots.grid(AT), WIDE = ComponentSlots.wideGrid(AT);

    private static final int[][] PROCESSION = procession();

    private static int[][] procession() {
        int[][] at = java.util.Arrays.copyOf(LINE, TileSoloMachine.SLOTS + 1);
        at[TileSoloMachine.SLOTS] = new int[] { 152, 58 };
        return at;
    }

    /** Those with a second tray of fittings: the menu's slots and tank bars follow it on both sides. */
    public static boolean usesSecondTray(MachineKind k) {
        return k == GrandKind.ORRERY || k == GrandKind.COMPONENT || k == GrandKind.EXOTHERMIC_HEARTH || k == GrandKind.SOLAR_FACTORY || k == GrandKind.MEGA_ALLOY || k == GrandKind.NANO_FORGE || k == GrandKind.MEGA_CRACKER || k == GrandKind.PRISM || k == GrandKind.WYRM || k == GrandKind.VACUUM || k == GrandKind.HTGR || k == GrandKind.COLLIDER || ComponentSlots.wide(k) || PowerRules.xl(k) > 0;
    }

    public boolean wideTanks() {
        return ComponentSlots.wide(kind);
    }

    private static int[][] layout(World w, int x, int y, int z) {
        if (!(w.getBlock(x, y, z) instanceof BlockGrandMachine)) return AT;
        GrandKind k = BlockGrandMachine.kind(w, x, y, z);
        return ComponentSlots.wide(k) ? WIDE : usesSecondTray(k) ? COMPONENT : k == GrandKind.PROCESSION ? PROCESSION : k == GrandKind.ASSEMBLY ? LINE : AT;
    }

    /** The assembly line: sixteen parts in rows of six, the data stick after them, and one place for what it makes. */
    private static int[][] line() {
        int[][] at = places(237, 128);
        for (int i = 0; i < AssemblyWork.PARTS; i++) at[AssemblyWork.slotOf(i)] = new int[] { 80 + i % 6 * 18, 22 + i / 6 * 18 };
        at[8] = new int[] { 170, 58 };
        at[9] = new int[] { 198, 40 };
        return at;
    }

    /** For its pictures. */
    private static final boolean DEMO = System.getenv("VALIER_PICTURES") != null;

    private final TileSoloMachine m;
    public final MachineKind kind;

    SoloMenu(EntityPlayer p, TileSoloMachine b, World w, int x, int y, int z) {
        super(p, b, w, x, y, z, layout(w, x, y, z));
        m = b;
        kind = w.getBlock(x, y, z) instanceof BlockGrandMachine ? BlockGrandMachine.kind(w, x, y, z) : BlockSoloMachine.kind(w, x, y, z);
    }

    public int at(int slot, int xy) {
        return (ComponentSlots.wide(kind) ? WIDE : usesSecondTray(kind) ? COMPONENT : kind == GrandKind.PROCESSION ? PROCESSION : kind == GrandKind.ASSEMBLY ? LINE : AT)[slot][xy];
    }

    @Override
    boolean takes(int mode, ItemStack st) {
        return SoloRecipes.takes(kind, m != null ? m.filter : make(), mode, st);
    }

    /** On the player's side: what it was told to make. */
    private ItemStack[] make() {
        ItemStack[] a = new ItemStack[TileRecipeMachine.FILTERS];
        for (int i = 0; i < a.length; i++) if (s.hasKey("Filter" + i)) a[i] = ItemStack.loadItemStackFromNBT(s.getCompoundTag("Filter" + i));
        return a;
    }

    @Override
    boolean filters(ItemStack st) {
        if (routing()) return false;
        SoloWork w = kind.makes() ? SoloWork.of(kind) : null;
        return kind.makes() ? w != null && w.makes(st) : super.filters(st);
    }

    @Override
    void power(NBTTagCompound t) {
        if (kind == SoloKind.BEAM || TesseractWork.handles(kind)) {
            t.setString("Tag1", m.tags[TileSoloMachine.TAG_MAGIC]);
            t.setBoolean("PowerFlow", true);
            t.setBoolean("ArcaneProcess", true);
        }
        if (routing() && m.routing != null) m.routing.write(t);
        t.setLong("Volts", m.volts());
        t.setInteger("Amps", GridWork.managed(kind) ? GridWork.packets(m, false) : m.amps());
        t.setBoolean("ArcaneProcess", kind == GrandKind.RAIN || routing());
        if (kind == GrandKind.ECLIPSE || kind == GrandKind.XL_EXCHANGER || kind == GrandKind.DEEP_RIG) t.setBoolean("PowerFlow", true);
        if (kind == GrandKind.SOLAR_TOWER || kind == GrandKind.RAIN || routing() || kind == GrandKind.THERMAL_BOILER || kind == GrandKind.COOLING || kind == GrandKind.EXTREME) t.setBoolean("PowerFlow", true);
        if (PowerRules.managed(kind)) {
            t.setBoolean("PowerFlow", true);
            t.setLong("SentEU", m.ledger == null ? 0 : m.ledger.sent);
            if (kind == SoloKind.TRANSFORMER) {
                t.setInteger("Amps", TransformerFlow.packets(m.mode, false));
                t.setInteger("DryIn", TransformerFlow.packets(m.mode, true));
                t.setBoolean("DryFront", TransformerFlow.port(m.mode, m.facing, m.facing, true));
            }
            t.setLong("OutV", GridWork.managed(kind) ? GridWork.voltage(m, false) : PowerRules.voltage(kind, m.mode, m.volts(), false));
            if (kind == GrandKind.LFTR && MachineProfile.gregTech() && m instanceof TileGrandMachine)
                t.setLong("OutV", LFTRWork.outputVolts((TileGrandMachine)m));
            t.setLong("InV", GridWork.managed(kind) ? GridWork.voltage(m, true) : PowerRules.voltage(kind, m.mode, m.volts(), true));
        }
        if (kind == GrandKind.LAPOTRONIC) {
            t.setBoolean("PowerFlow", true);
            t.setDouble("BankRate82", m.drain(1));
        }
        if (kind == GrandKind.ACTIVE_TRANSFORMER) {
            t.setBoolean("PowerFlow", true);
            t.setDouble("PassRate83", m.drain(1));
        }
        if (kind == GrandKind.NEUTRAL_ENGINE) {
            t.setBoolean("PowerFlow", true);
            t.setDouble("AcidRate86", m.drain(1));
        }
        t.setDouble("EU", m.eu);
        t.setDouble("Cap", m.euCap());
        t.setInteger("Tier", m.tier());
        t.setBoolean("OnMagic", m.onMagic);
        SoloWork w = SoloWork.of(kind);
        String note = w == null || m.length <= 0 ? null : w.note(m);
        if (m instanceof TileGrandMachine && MachineProfile.gregTech()
            && (kind == GrandKind.ENGRAVER || kind == GrandKind.POLARIZER)) note = FocusWork.note((TileGrandMachine) m);
        if (note != null) t.setString("Note", note);
        if (kind == GrandKind.OBSERVATORY && w == null && DEMO) t.setTag("Sky", MachineShots.sky());
        if (kind == GrandKind.OBSERVATORY && w != null && m.length > 0) t.setTag("Sky", ObservatoryWork.state((TileGrandMachine) m));
        if (m.essentia.isEmpty()) return;
        NBTTagCompound e = new NBTTagCompound();
        for (java.util.Map.Entry<String, Integer> a : m.essentia.entrySet()) e.setInteger(a.getKey(), a.getValue());
        t.setTag("Essentia", e);
    }

    @Override
    boolean mayGo(int slot, ItemStack st) {
        if (kind == GrandKind.COMPONENT && ComponentSlots.extra(slot))
            return MachineProfile.gregTech() && st != null && takes(0, st);
        if (kind instanceof GrandKind && slot >= 5 && slot < TileRecipeMachine.IN
            && ((GrandKind) kind).focus58(m == null ? s.getInteger("Mode") : m.mode)) {
            if (!MachineProfile.gregTech()) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st)
                : FocusWork.slot((GrandKind) kind, s.getInteger("Mode"), slot, st);
        }
        if ((kind == SoloKind.BEAM || TesseractWork.handles(kind)) && (slot < TileRecipeMachine.IN + TileRecipeMachine.OUT || slot >= TileSoloMachine.CORE)) return false;
        if (kind == GrandKind.SOLAR_TOWER && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : SolarTowerWork.slot(null, slot, st);
        }
        if (kind == GrandKind.MANUAL && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : ManualWork.slot(null, slot, st);
        }
        if (kind==GrandKind.CHEMICAL && slot>=0 && slot<TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st==null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot,st) : ChemicalWork.slot(null,slot,st);
        }
        if (kind == GrandKind.NAQUADAH_REFINERY && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            if (m instanceof TileGrandMachine) return m.valid(slot,st);
            return slot >= 7 ? RefineryWork.coil(st)>0 : RefineryWork.coil(st)==0;
        }
        if (kind == GrandKind.NUCLEAR_SALT && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : NuclearSaltWork.slot(slot, st);
        }
        if (kind == GrandKind.UNIVERSAL_ENGINE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : UniversalWork.slot(slot, st));
        if (kind == GrandKind.ROCKETDYNE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : RocketWork.slot(slot, st));
        if (kind == GrandKind.MICROWAVE_GRINDER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : RayVaultWork.slot(slot, st));
        if (kind == GrandKind.ALGAE_POND && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : PondWork.slot(slot, st));
        if (kind == GrandKind.CULTURE_VAT && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VatWork.slot(slot, st));
        if (kind == GrandKind.WAREHOUSE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : PackWork.slot(slot, st));
        if (kind == GrandKind.VOID_MINER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VoidWork.slot(slot, st));
        if (kind==GrandKind.MEGA_CRACKER && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : MegaCrackerWork.slot(slot,st));
        if (kind==GrandKind.PRISM && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : PrismWork.slot(slot,st));
        if (kind==GrandKind.WYRM && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : WyrmWork.slot(slot,st));
        if (kind == GrandKind.VACUUM && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VacuumWork.slot(slot, st));
        if (kind == GrandKind.NANO_FORGE && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : NanoWork.slot(slot, st));
        if (kind == GrandKind.MEGA_ALLOY && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : MegaAlloyWork.slot(slot, st));
        if (kind == GrandKind.PROCESSION && (slot >= 0 && slot < 18 || slot == TileSoloMachine.SLOTS))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot, st) : ProcessionWork.slot(slot, st));
        if (kind == GrandKind.SOLAR_FACTORY && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : SolarFactoryWork.slot(slot, st));
        if (kind == GrandKind.COLLIDER && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && CollideWork.slot(st);
        if ((kind == GrandKind.CHIPWORKS || kind == GrandKind.CROWN) && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && DrawerWork.slot(kind, slot) && takes(0, st);
        if (kind == GrandKind.PLASMA && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && PlasmaWork.slot(slot, st);
        if (kind == GrandKind.QUANTUM && slot >= 0 && slot < TileRecipeMachine.IN) return QuantumWork.slot(st);
        if (kind == GrandKind.ARENA && slot >= 0 && slot < TileRecipeMachine.IN) return MachineProfile.gregTech() && ArenaWork.slot(slot, st);
        if (kind == GrandKind.SCRIPTORIUM && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot, st) : ScriptoriumWork.slot(slot, st));
        if (kind == GrandKind.LFTR && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : LFTRWork.slot(slot, st));
        if (kind == GrandKind.SPARGE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && SpargeWork.slot(slot, st);
        if (PowerRules.xl(kind) > 0 && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : XLTurbineWork.slot(kind, slot, st);
        }
        if (kind==GrandKind.ORRERY && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st==null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : OrreryWork.slot(slot, st);
        }
        if (kind == GrandKind.EXOTHERMIC_HEARTH && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : EmberWork.slot(slot, st);
        }
        if (kind == GrandKind.HTGR && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : GasCooledWork.slot(slot, st);
        }
        if (kind == GrandKind.THORIUM && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : ThoriumWork.slot(slot, st);
        }
        if (kind == GrandKind.FUEL_PROCESSING && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && FuelProcessingWork.slot(slot, st);
        if (kind == GrandKind.DEEP_RIG && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : DeepRigWork.slot(slot,st));
        if (kind == GrandKind.XL_EXCHANGER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && CascadeWork.slot(slot, st);
        if (kind == GrandKind.LAPOTRONIC && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && LapotronicWork.slot(slot, st);
        if (kind == GrandKind.ACTIVE_TRANSFORMER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && ActiveWork.slot(slot, st);
        if (kind == GrandKind.NEUTRAL_ENGINE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && NeutralWork.slot(slot, st);
        if (kind == GrandKind.MASS_ARRAY && slot>=0 && slot<TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : MatterArrayWork.slot((TileGrandMachine)null,slot,st));
        if ((kind == GrandKind.IMPLOSION || kind == GrandKind.ELECTRIC_IMPLOSION || kind == GrandKind.QUENCH || kind == GrandKind.ZYNGEN) && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && ImplosionWork.slot((GrandKind)kind,slot,st);
        if (kind == GrandKind.OXIDE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && OxideWork.slot(slot, st);
        if (PowerRules.engine(kind) && slot >= 0 && slot < TileRecipeMachine.IN) return EngineWork.slot((GrandKind) kind, slot, st);
        if (kind==GrandKind.BIO_CHAMBER) return false;
        if (kind == GrandKind.FISHING && slot>=0 && slot<TileRecipeMachine.IN) return false;
        if (kind == GrandKind.PILE && slot == TileSoloMachine.CORE) return false;
        if (kind == GrandKind.WINDMILL && (slot == TileSoloMachine.CORE || slot>0 && slot<TileRecipeMachine.IN)) return false;
        if (routing() && slot == TileSoloMachine.CORE) return false;
        if (routing() && slot < TileRecipeMachine.IN) return st != null; // the server knows its samples
        if (kind == GrandKind.ASSEMBLY && slot < 18) return slot != 9 && takes(0, st);
        if (kind == SoloKind.DRAWER_FRAMER && slot >= 0 && slot < TileRecipeMachine.IN) return MachineProfile.gregTech() && FinishWork.slot(slot, st);
        return slot == TileSoloMachine.CORE ? !PowerRules.solar(kind) && PowerRules.vesper(kind) == 0 && !PowerRules.storm(kind) && !PowerRules.isotope(kind) && ItemVoltageCore.is(st) : super.mayGo(slot, st);
    }

    @Override
    boolean fits(int slot, ItemStack st) {
        if ((kind == SoloKind.BEAM || TesseractWork.handles(kind)) && (slot < TileRecipeMachine.IN + TileRecipeMachine.OUT || slot >= TileSoloMachine.CORE)) return false;
        if (kind == GrandKind.SOLAR_TOWER && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : SolarTowerWork.slot(null, slot, st);
        }
        if (kind == GrandKind.MANUAL && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : ManualWork.slot(null, slot, st);
        }
        if (kind==GrandKind.CHEMICAL && slot>=0 && slot<TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st==null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot,st) : ChemicalWork.slot(null,slot,st);
        }
        if (kind == GrandKind.NAQUADAH_REFINERY && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            if (m instanceof TileGrandMachine) return m.valid(slot,st);
            return slot >= 7 ? RefineryWork.coil(st)>0 : RefineryWork.coil(st)==0;
        }
        if (kind == GrandKind.NUCLEAR_SALT && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : NuclearSaltWork.slot(slot, st);
        }
        if (kind == GrandKind.UNIVERSAL_ENGINE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : UniversalWork.slot(slot, st));
        if (kind == GrandKind.ROCKETDYNE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : RocketWork.slot(slot, st));
        if (kind == GrandKind.MICROWAVE_GRINDER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : RayVaultWork.slot(slot, st));
        if (kind == GrandKind.ALGAE_POND && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : PondWork.slot(slot, st));
        if (kind == GrandKind.CULTURE_VAT && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VatWork.slot(slot, st));
        if (kind == GrandKind.WAREHOUSE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : PackWork.slot(slot, st));
        if (kind == GrandKind.VOID_MINER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VoidWork.slot(slot, st));
        if (kind==GrandKind.MEGA_CRACKER && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : MegaCrackerWork.slot(slot,st));
        if (kind==GrandKind.PRISM && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : PrismWork.slot(slot,st));
        if (kind==GrandKind.WYRM && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : WyrmWork.slot(slot,st));
        if (kind == GrandKind.VACUUM && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : VacuumWork.slot(slot, st));
        if (kind == GrandKind.NANO_FORGE && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : NanoWork.slot(slot, st));
        if (kind == GrandKind.MEGA_ALLOY && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : MegaAlloyWork.slot(slot, st));
        if (kind == GrandKind.PROCESSION && (slot >= 0 && slot < 18 || slot == TileSoloMachine.SLOTS))
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot, st) : ProcessionWork.slot(slot, st));
        if (kind == GrandKind.SOLAR_FACTORY && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot)))
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : SolarFactoryWork.slot(slot, st));
        if (kind == GrandKind.COLLIDER && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && CollideWork.slot(st);
        if ((kind == GrandKind.CHIPWORKS || kind == GrandKind.CROWN) && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && DrawerWork.slot(kind, slot) && takes(0, st);
        if (kind == GrandKind.PLASMA && ComponentSlots.extra(slot)) return MachineProfile.gregTech() && PlasmaWork.slot(slot, st);
        if (kind == GrandKind.QUANTUM && slot >= 0 && slot < TileRecipeMachine.IN) return QuantumWork.slot(st);
        if (kind == GrandKind.ARENA && slot >= 0 && slot < TileRecipeMachine.IN) return MachineProfile.gregTech() && ArenaWork.slot(slot, st);
        if (kind == GrandKind.SCRIPTORIUM && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot, st) : ScriptoriumWork.slot(slot, st));
        if (kind == GrandKind.LFTR && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && st != null && (m instanceof TileGrandMachine ? m.valid(slot, st) : LFTRWork.slot(slot, st));
        if (kind == GrandKind.SPARGE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && SpargeWork.slot(slot, st);
        if (PowerRules.xl(kind) > 0 && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : XLTurbineWork.slot(kind, slot, st);
        }
        if (kind==GrandKind.ORRERY && (slot>=0 && slot<TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st==null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : OrreryWork.slot(slot, st);
        }
        if (kind == GrandKind.EXOTHERMIC_HEARTH && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : EmberWork.slot(slot, st);
        }
        if (kind == GrandKind.HTGR && (slot >= 0 && slot < TileRecipeMachine.IN || ComponentSlots.extra(slot))) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : GasCooledWork.slot(slot, st);
        }
        if (kind == GrandKind.THORIUM && slot >= 0 && slot < TileRecipeMachine.IN) {
            if (!MachineProfile.gregTech() || st == null) return false;
            return m instanceof TileGrandMachine ? m.valid(slot, st) : ThoriumWork.slot(slot, st);
        }
        if (kind == GrandKind.FUEL_PROCESSING && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && FuelProcessingWork.slot(slot, st);
        if (kind == GrandKind.DEEP_RIG && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : DeepRigWork.slot(slot,st));
        if (kind == GrandKind.XL_EXCHANGER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && CascadeWork.slot(slot, st);
        if (kind == GrandKind.LAPOTRONIC && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && LapotronicWork.slot(slot, st);
        if (kind == GrandKind.ACTIVE_TRANSFORMER && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && ActiveWork.slot(slot, st);
        if (kind == GrandKind.NEUTRAL_ENGINE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && NeutralWork.slot(slot, st);
        if (kind == GrandKind.MASS_ARRAY && slot>=0 && slot<TileRecipeMachine.IN)
            return MachineProfile.gregTech() && (m instanceof TileGrandMachine ? m.valid(slot,st) : MatterArrayWork.slot((TileGrandMachine)null,slot,st));
        if ((kind == GrandKind.IMPLOSION || kind == GrandKind.ELECTRIC_IMPLOSION || kind == GrandKind.QUENCH || kind == GrandKind.ZYNGEN) && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && ImplosionWork.slot((GrandKind)kind,slot,st);
        if (kind == GrandKind.OXIDE && slot >= 0 && slot < TileRecipeMachine.IN)
            return MachineProfile.gregTech() && OxideWork.slot(slot, st);
        if (PowerRules.engine(kind) && slot >= 0 && slot < TileRecipeMachine.IN) return EngineWork.slot((GrandKind) kind, slot, st);
        if (kind==GrandKind.BIO_CHAMBER) return false;
        if (kind == GrandKind.FISHING && slot>=0 && slot<TileRecipeMachine.IN) return false;
        if (kind == GrandKind.PILE && slot == TileSoloMachine.CORE) return false;
        if (kind == GrandKind.WINDMILL && (slot == TileSoloMachine.CORE || slot>0 && slot<TileRecipeMachine.IN)) return false;
        if (routing() && slot == TileSoloMachine.CORE) return false;
        if (kind == SoloKind.DRAWER_FRAMER && slot >= 0 && slot < TileRecipeMachine.IN) return MachineProfile.gregTech() && FinishWork.slot(slot, st);
        return slot == TileSoloMachine.CORE ? !PowerRules.solar(kind) && PowerRules.vesper(kind) == 0 && !PowerRules.storm(kind) && !PowerRules.isotope(kind) && ItemVoltageCore.is(st) : super.fits(slot, st);
    }

    /** The number of a programmed circuit; -1: it isn't one. */
    public static int number(ItemStack s) {
        return s != null && MachineProfile.gregTech() ? SteamRecipes.circuit(s) : -1;
    }

    /** GregTech's circuit of that number, to show; null without GregTech. */
    public static ItemStack circuit(int n) {
        if (!MachineProfile.gregTech()) return null;
        ItemStack s = SteamRecipes.circuit(Math.max(1, n));
        if (s != null) s.setItemDamage(n);
        return s;
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileSoloMachine && ((TileSoloMachine) te).kind() == SoloKind.BEAM
            && !TransferWork.mayUse((TileSoloMachine) te, p)) return null;
        if (te instanceof TileSurvey || te instanceof TileSoloMachine && ((TileSoloMachine)te).kind()==SoloKind.SEISMIC) return null;
        if (te instanceof TileEngraving) return null; // they have no menu
        if (te instanceof TileSoloMachine && RoutingWork.handles(((TileSoloMachine) te).kind()) && !RoutingWork.mayEdit((TileSoloMachine) te, p)) return null;
        return te instanceof TileSoloMachine ? new SoloMenu(p, (TileSoloMachine) te, w, x, y, z) : null;
    }

    public static SoloMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new SoloMenu(p, null, w, x, y, z);
    }
}
