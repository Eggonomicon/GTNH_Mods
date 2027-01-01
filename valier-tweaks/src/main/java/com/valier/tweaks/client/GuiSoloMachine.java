package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.machine.ItemVoltageCore;
import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.GrandShape;
import com.valier.tweaks.machine.LongShape;
import com.valier.tweaks.machine.MachineKind;
import com.valier.tweaks.machine.SoloKind;
import com.valier.tweaks.machine.SoloMenu;
import com.valier.tweaks.machine.TileGrandMachine;
import com.valier.tweaks.machine.TileSoloMachine;

/** 2.20.0: the single block machines' menu: {@link GuiRecipeMachine} on EU, or magic alone, with a slot for its voltage core. */
public class GuiSoloMachine extends GuiRecipeMachine {

    @Override
    boolean targetAddress() { return ((SoloMenu) c).kind == SoloKind.BEAM; }

    @Override
    List<String> pageTip() {
        if (targetAddress()) return lines("Set receiver coordinates and a magic channel.");
        return super.pageTip();
    }

    private boolean routing() { return ((SoloMenu)c).routing(); }
    private boolean sieve() { return ((SoloMenu)c).kind == SoloKind.RECIPE_FILTER; }

    private net.minecraft.nbt.NBTTagCompound routeSnapshot;
    private final ItemStack[] samples = new ItemStack[9];

    private ItemStack sample(int n) {
        if (routeSnapshot != c.s) {
            routeSnapshot = c.s;
            java.util.Arrays.fill(samples, null);
            net.minecraft.nbt.NBTTagList keys = c.s.getTagList("RouteKeys", 10);
            for (int i = 0; i < keys.tagCount(); i++) {
                net.minecraft.nbt.NBTTagCompound key = keys.getCompoundTagAt(i);
                int idx = key.getByte("Slot");
                if (idx >= 0 && idx < 9) samples[idx] = ItemStack.loadItemStackFromNBT(key);
            }
        }
        return samples[n];
    }

    @Override
    int visibleFilters() { return routing() ? 0 : super.visibleFilters(); }

    private List<String> routeHelp(int n) {
        ItemStack key = sample(n);
        if (sieve()) return lines(key == null ? "Recipe map sample" : key.getDisplayName(),
            "Left-click with a GT recipe machine.", "Right-click to clear. The sample stays yours.",
            "Allow or deny its inputs. + admits NBT.");
        int[] t = c.s.getIntArray("RouteTargets");
        int target = t.length == 9 ? t[n] : n;
        return lines(key == null ? "Input " + (n + 1) : key.stackSize + " " + key.getDisplayName(),
            "Input " + (n + 1) + " to rear slot " + (target + 1) + " (row-major)",
            "Left-click with a stack. Right-click clears.", "Wheel adjusts stock. Shift-click cycles target.",
            "Same owner and chunk. Single machines only.");
    }

    @Override
    public void initGui() {
        super.initGui();
        if (sky != null) sky.init();
        if (!routing()) return;
        for (int j = 0; j < (sieve() ? 1 : 9); j++) {
            final int n = j;
            Widget cell = add(62 + n * 19, 106, 18, 18, b -> {
                if (b != 0 && b != 1) return;
                if (!sieve() && shift()) send(SoloMenu.ROUTE_TARGET, n, b == 0 ? 1 : -1);
                else send(SoloMenu.ROUTE_KEY, n, b);
            });
            cell.visible = this::main;
            cell.item = () -> sample(n);
            cell.tip = () -> routeHelp(n);
            if (!sieve()) {
                cell.wheel = d -> send(SoloMenu.ROUTE_COUNT, n, d);
                cell.overlay = () -> sample(n) == null ? "" : String.valueOf(sample(n).stackSize);
            }
        }
    }


    static final String[] STATUS = { "Not finished", "Working", "Nothing to do", "Needs EU or magic", "Output full", "Off (redstone)", "Needs a cleanroom",
        "Needs low gravity", "Voltage too high", "Needs the cell setting", "Choose what to make", "Needs essentia",
        "Not researched yet", "Needs a better core", "Needs magic: radiation", "Out of water", "Looking for ore", "Nothing left below", "Needs drilling fluid", "Needs more for a batch", "Check the coil stack", "Needs more heat", "Fit one turbine rotor", "Needs an air filter", "Pollution disabled" };
    static final String[] TAG = { "Items from", "Items to", "Fluid from", "Fluid to", "Magic from" };
    static final String[][] TAG_TIP = { { "Item barrels holding what it works on." },
        { "Item barrels: each output goes to the barrel", "holding it, or to an empty unlocked one." }, { "Fluid barrels its recipes use." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." }, { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };

    public GuiSoloMachine(SoloMenu c) {
        super(c, c.kind.title(), tags(c.kind), tips(c.kind), c.kind instanceof GrandKind ? ((GrandKind) c.kind).shape : LongShape.SHAPE, SoloMenu.usesSecondTray(c.kind) ? TileGrandMachine.COMPONENT_SLOTS : c.kind == GrandKind.PROCESSION ? TileSoloMachine.SLOTS + 1 : TileSoloMachine.SLOTS,
            c.kind.modes(), c.kind.colour());
        if (large()) tanks(c.wideTanks() ? TileGrandMachine.WIDE_TANKS : SoloMenu.usesSecondTray(c.kind) ? TileGrandMachine.COMPONENT_TANKS : TileGrandMachine.TANKS_IN, TileGrandMachine.TANKS_OUT);
        if (routing() || targetAddress()) tanks(0, 0);
        if (c.kind == GrandKind.OBSERVATORY) {
            sky = new SkyPage(this);
            tanks(0, 0);
        }
    }

    /** 2.32.0: the Auric Observatory's stars. */
    private SkyPage sky;

    private boolean stars() {
        return ((SoloMenu) c).kind == GrandKind.OBSERVATORY;
    }

    @Override
    String thirdName() {
        return stars() ? "Sky" : null;
    }

    @Override
    List<String> thirdNameTip() {
        return lines(EnumChatFormatting.WHITE + "Sky", "Its stars: what each is, which one to feed,", "which two to join, and taking one out.");
    }

    @Override
    void drawThird(int mx, int my) {
        sky.draw(mx, my);
    }

    @Override
    void drawThirdText() {
        sky.text();
    }

    @Override
    List<String> thirdTip(int gx, int gy) {
        return sky.tip(gx, gy);
    }

    @Override
    boolean grows() {
        return large();
    }

    @Override
    boolean hasSides() {
        MachineKind k = ((SoloMenu) c).kind;
        return !targetAddress() && k != SoloKind.LOCKER && k != SoloKind.TESSERACT_GENERATOR && k != SoloKind.TESSERACT_TERMINAL;
    }

    @Override
    boolean arrow() {
        return ((SoloMenu) c).kind != GrandKind.ASSEMBLY && ((SoloMenu) c).kind != GrandKind.PROCESSION;
    }

    private boolean rain() {
        return ((SoloMenu) c).kind == GrandKind.RAIN;
    }

    private boolean energyWork() {
        return com.valier.tweaks.machine.PowerRules.managed(((SoloMenu) c).kind);
    }

    private boolean kiln() {
        return large() && ((GrandKind) ((SoloMenu) c).kind).kiln();
    }

    private boolean large() {
        return ((SoloMenu) c).kind instanceof GrandKind;
    }

    @Override
    String also(int kind) {
        return large() && GrandShape.port(kind) ? " (or any hatch)" : "";
    }

    private static boolean uses(MachineKind k) {
        return k == SoloKind.INFUSER;
    }

    /** Three of them deal in essentia rather than fluids. */
    private static String[] tags(MachineKind k) {
        if (k == SoloKind.BEAM) return new String[] { "Send EU to", "Magic from" };
        if (k == SoloKind.TESSERACT_GENERATOR) return new String[] { "Name", "Magic from" };
        if (k == SoloKind.TESSERACT_TERMINAL) return new String[] { "Anchor's name" };
        String[] t = TAG.clone();
        if (uses(k) || k == GrandKind.OBSERVATORY) t[2] = "Essentia from";
        if (k == GrandKind.OBSERVATORY) t[3] = "Vis to";
        if (k == SoloKind.TRANSPOSER || k == com.valier.tweaks.machine.GrandKind.SMELTERY) t[3] = "Essentia to";
        int power = com.valier.tweaks.machine.PowerRules.tagged(k, 0); // 2.30.0
        if (power == 0) return t;
        t = java.util.Arrays.copyOf(t, 6);
        t[5] = bank(k) ? "Power tag" : power == 2 ? "Power to" : "Power from";
        return t;
    }

    private static boolean bank(MachineKind k) {
        return k == SoloKind.ACCUMULATOR || k == GrandKind.LAPOTRONIC;
    }

    private static String[][] tips(MachineKind k) {
        if (k == SoloKind.TESSERACT_GENERATOR) return new String[][] { { "Any name. Mirrors of your team with", "this name reach the block behind it." }, TAG_TIP[4] };
        if (k == SoloKind.TESSERACT_TERMINAL) return new String[][] { { "The name of the anchor it opens to." } };
        if (k == SoloKind.BEAM) return new String[][] {
            { "The place of the block to power: x, y, z.", "A fourth number is another dimension, which", "needs a block of osmiridium under this one.", "Empty: it sends nothing." }, TAG_TIP[4] };
        String[][] t = TAG_TIP.clone();
        if (k == GrandKind.OBSERVATORY) {
            t[0] = new String[] { "Barrels of shards, and of nodes in jars." };
            t[2] = new String[] { "Essentia barrels of aer, ignis, aqua, terra,", "ordo and perditio: food for its stars." };
            t[3] = new String[] { "A name of your own. Any machine of your team", "with this name under Magic from runs on its", "vis, however far. 1 vis is 10 charge." };
        }
        if (uses(k)) t[2] = new String[] { "Essentia barrels, one for each aspect:", "\"ignis, ordo, vitreus\"." };
        if (uses(k)) t[0] = new String[] { "Barrels its parts are in. It takes them straight", "from there, so an infusion may have any number." };
        if (k == SoloKind.TRANSPOSER || k == com.valier.tweaks.machine.GrandKind.SMELTERY) t[3] = new String[] { "Essentia barrels: each aspect goes to the one", "holding it, or to an empty one." };
        int power = com.valier.tweaks.machine.PowerRules.tagged(k, 0);
        if (power == 0) return t;
        t = java.util.Arrays.copyOf(t, 6);
        t[5] = bank(k) ? new String[] { "On Supply it gives its power to the machines", "with this name, else it is filled by them." }
            : power == 2 ? new String[] { "Every machine with this name gets its power,", "however far, with no plug and no wire.", "It leaves by the tag then, not by its sides." }
            : new String[] { "Power from the generators with this name, and", "from plugs of a Grid network called that.", "No point and no wire." };
        return t;
    }

    @Override
    String filterName() {
        if (routing()) return sieve() ? "GT map" : "Stock";
        return ((SoloMenu) c).kind.makes() ? "Make" : super.filterName();
    }

    @Override
    List<String> filterTip(ItemStack f) {
        if (targetAddress()) return lines("Set the receiver in Tags. No item filters.");
        if (!((SoloMenu) c).kind.makes()) return super.filterTip(f);
        return f == null
            ? lines(EnumChatFormatting.WHITE + "What to make", "Click with an item, or drag one from NEI.", "It makes whichever it has the parts for,", "the first in this row first.")
            : lines(EnumChatFormatting.WHITE + "Makes " + f.getDisplayName(), EnumChatFormatting.GRAY + "Right-click to clear.");
    }

    private int essentia() {
        int n = 0;
        net.minecraft.nbt.NBTTagCompound e = c.s.getCompoundTag("Essentia");
        for (Object k : e.func_150296_c()) n += e.getInteger((String) k);
        return n;
    }

    @Override
    void drawMain(int mx, int my) {
        super.drawMain(mx, my);
        if (sky != null) sky.gauges();
        if (((SoloMenu) c).kind == SoloKind.TRANSPOSER) gauge(FLUID_X[2], essentia() / 4096.0, null, 0xFFB050FF);
    }

    @Override
    boolean formed() {
        return !large() || super.formed();
    }

    @Override
    int slotAt(int slot, int xy) {
        return ((SoloMenu) c).at(slot, xy);
    }

    private int tier() {
        return Math.min(ItemVoltageCore.MAX, Math.max(1, i("Tier")));
    }

    private String tierName() {
        return ItemVoltageCore.NAME[tier()];
    }

    @Override
    double power() {
        if (((SoloMenu)c).kind == GrandKind.NEUTRAL_ENGINE) {
            double cap = c.s.getDouble("Cap");
            return cap <= 0 ? 0 : Math.min(1, c.s.getDouble("EU") / cap);
        }
        if (((SoloMenu)c).kind == GrandKind.ACTIVE_TRANSFORMER) {
            double cap = c.s.getDouble("Cap");
            return cap <= 0 ? 0 : Math.min(1, c.s.getDouble("EU") / cap);
        }
        if (((SoloMenu)c).kind == GrandKind.LAPOTRONIC) {
            double cap = c.s.getDouble("Cap");
            return cap <= 0 ? 0 : Math.min(1, c.s.getDouble("EU") / cap);
        }
        if (routing()) return i("Status") == TileSoloMachine.RUNNING ? 1 : 0;
        if (rain()) return i("Status") == TileSoloMachine.RUNNING ? 1 : 0;
        if (kiln()) return i("Status") == TileSoloMachine.RUNNING ? 1 : 0;
        double cap = c.s.getDouble("Cap");
        return cap <= 0 ? 0 : c.s.getDouble("EU") / cap;
    }

    @Override
    Fluid powerFluid() {
        return null;
    }

    @Override
    int powerColour() {
        return 0xFFFFD040;
    }

    @Override
    List<String> powerTip() {
        if (((SoloMenu)c).kind == GrandKind.NEUTRAL_ENGINE)
            return lines(String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")),
                "EU out at the front.", "Fitted dynamos cap output.", c.s.getString("Note"));
        if (((SoloMenu)c).kind == GrandKind.ACTIVE_TRANSFORMER)
            return lines(String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")),
                "Rear in. Left and right out.", "Charge above half to transmit.", c.s.getString("Note"));
        if (((SoloMenu)c).kind == GrandKind.LAPOTRONIC)
            return lines(String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")),
                "Front out. Other faces in.", "Base 4 A in, 2 A out.", c.s.getString("Note"));
        if (targetAddress()) return lines("HV input, up to 512 V and 3 A.",
            String.format("%,.0f of 131,072 EU", c.s.getDouble("EU")),
            "Needs over 8,192 EU and redstone.", "Distance loss and standby apply.",
            "Magic pays for additional packets only.", c.s.getString("Note"));
        if (routing()) return lines("No EU. One transfer per tick.", "Magic pays only for extra transfers.");
        String g = EnumChatFormatting.GRAY.toString();
        if (energyWork()) {
            MachineKind k = ((SoloMenu) c).kind;
            if (k == SoloKind.POLLUTION_DETECTOR) return lines("Reads this chunk. No EU needed.", "Signal scales with the selected range.");
            if (k == SoloKind.SCRUBBER) return lines("EU or magic, one air filter.", "Removes pollution from this chunk.");
            if (k == SoloKind.TRANSFORMER) {
                boolean front = c.s.getBoolean("DryFront");
                return lines((front ? "Front" : "Other faces") + " in: " + c.s.getLong("InV") + " V, " + i("DryIn") + " A",
                    (front ? "Other faces" : "Front") + " out: " + c.s.getLong("OutV") + " V, " + i("Amps") + " A",
                    "Base limits shared by all faces.",
                    String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")));
            }
            String input = com.valier.tweaks.machine.PowerRules.link(k) ? "Other faces: " + c.s.getLong("InV") + " V in." : "Fuel only. No EU input.";
            return lines("Front: " + c.s.getLong("OutV") + " V out.", input,
                String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")));
        }
        if (rain()) return lines("Passive cooling, HV or higher.", "160 steam returns 1 distilled water.");
        if (kiln()) return lines(EnumChatFormatting.WHITE + "Firing", "Lit during a recipe. No EU required.",
            g + "The shaft must be empty. Hatches can replace either tap.");
        return lines(EnumChatFormatting.WHITE + "Power", String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")),
            String.format("Takes up to %,d V (%s), and lower.", ItemVoltageCore.volts(tier()), tierName()), "Works with up to " + i("Amps") + " A.", g + "Too high a voltage is refused: it can't explode.",
            EnumChatFormatting.LIGHT_PURPLE + "Without EU it runs on magic: " + (int) TileSoloMachine.EU_PER_CHARGE + " EU a charge.");
    }

    @Override
    String[] statusNames() {
        if (targetAddress()) {
            String[] state = STATUS.clone();
            state[3] = "Needs EU";
            state[4] = "Target full";
            state[5] = "Inactive";
            return state;
        }
        if (brimming()) {
            String[] state = STATUS.clone();
            state[4] = "Power full";
            return state;
        }
        return STATUS;
    }

    private boolean brimming() {
        return com.valier.tweaks.machine.PowerRules.brimming(((SoloMenu) c).kind, i("Status"), c.s.getDouble("EU"), c.s.getDouble("Cap"));
    }

    @Override
    int statusColour(int st) {
        return st == TileSoloMachine.RUNNING || brimming() ? 0x1E7A1E : TileSoloMachine.trouble(st) ? 0x9A1A1A : 0x606060;
    }

    @Override
    String using() {
        if (((SoloMenu)c).kind == GrandKind.ECLIPSE) return c.s.getString("Note");
        if (((SoloMenu)c).kind == GrandKind.LAPOTRONIC) return c.s.getString("Note");
        if (((SoloMenu)c).kind == GrandKind.ACTIVE_TRANSFORMER) return c.s.getString("Note");
        if (((SoloMenu)c).kind == GrandKind.NEUTRAL_ENGINE) return c.s.getString("Note");
        if (((SoloMenu)c).kind == GrandKind.EXOTHERMIC_HEARTH) return c.s.getString("Note");
        if (targetAddress()) return c.s.getString("Note");
        if (routing()) return c.s.getString("Note");
        if (energyWork()) {
            MachineKind k = ((SoloMenu) c).kind;
            if (k == SoloKind.POLLUTION_DETECTOR) return c.s.getString("Note");
            if (k == SoloKind.SCRUBBER) return c.s.getString("Note");
            if (k instanceof GrandKind && ((GrandKind) k).ley()) return c.s.getString("Note") + (c.s.getLong("SentEU") > 0 ? String.format(", %,d EU/t", c.s.getLong("SentEU")) : "");
            if (k == GrandKind.DAYSTAR) return c.s.getString("Note") + (c.s.getLong("SentEU") > 0 ? String.format(", %.1f GEU/t", c.s.getLong("SentEU") / 1e9) : "");
            return String.format("%,d EU sent", c.s.getLong("SentEU"));
        }
        if (rain()) return "Passive condensation";
        if (kiln()) return String.format("Firing, %.1f s", i("Ticks") / 20.0);
        if (c.s.getBoolean("OnMagic")) return String.format("On magic alone, %.1f s", i("Ticks") / 20.0);
        long used = com.valier.tweaks.machine.RecipeMenu.usage(c.s);
        return String.format("%,d EU/t, %.1f A, %.1f s", used, used / (double) ItemVoltageCore.volts(tier()), i("Ticks") / 20.0);
    }

    @Override
    String magicBenefit() {
        if (((SoloMenu)c).kind == GrandKind.NEUTRAL_ENGINE) return "Boost consumes acid faster.";
        if (((SoloMenu)c).kind == GrandKind.ACTIVE_TRANSFORMER) return "Extra hatches raise the amp limit.";
        if (((SoloMenu)c).kind == GrandKind.LAPOTRONIC) return "Charge raises accepted amps only.";
        if (c.s.getBoolean("ArcaneProcess")) return "Magic boosts work up to x4. Empty returns to x1.";
        if (energyWork()) return "Charge raises the work rate. Empty returns to x1.";
        if (((SoloMenu)c).kind == GrandKind.EXOTHERMIC_HEARTH) return "Faster smelting, same heat and Pyrotheum per tick.";
        return kiln() ? "Boosts firing speed. Recipe fuel is still required." : super.magicBenefit();
    }

    @Override
    String fuel() {
        return "EU";
    }

    @Override
    List<String> levelTip(int k) {
        if (((SoloMenu)c).kind == GrandKind.NEUTRAL_ENGINE)
            return lines((2 + 2*k) + " acid passes per tick.",
                k == 0 ? "No charge required." : "Up to " + times(c.s.getDouble("AcidRate86") * (1 << (k - 1))) + " charge per tick.",
                "Charge applies only to extra passes.");
        if (((SoloMenu)c).kind == GrandKind.ACTIVE_TRANSFORMER)
            return lines((1 + k) + " matched hatch(es) per socket.",
                k == 0 ? "No charge required." : "Up to " + times(c.s.getDouble("PassRate83") * (1 << (k - 1))) + " charge per tick.",
                "Only additional transferred amps cost charge.");
        if (((SoloMenu)c).kind == GrandKind.LAPOTRONIC)
            return lines((4 * (1 + k)) + " A in, " + (2 * (1 + k)) + " A out.",
                k == 0 ? "No charge required." : "Up to " + times(c.s.getDouble("BankRate82") * (1 << (k - 1))) + " charge per tick.",
                "Only additional transferred amps cost charge.");
        if (targetAddress()) return lines("Up to " + (k + 1) + " packets per tick.",
            k == 0 ? "No magic required." : "Up to " + times(TileSoloMachine.DRAIN[k] * 3) + " charge per tick.",
            "Only extra accepted packets cost magic.", "Each packet also costs EU and distance loss.");
        if (routing()) return lines("Up to " + (k + 1) + " transfers per tick.",
            k == 0 ? "Base transfer is free." : "Up to " + times(TileSoloMachine.DRAIN[k]) + " charge per productive tick.",
            "Only successful extra transfers cost magic.");
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileSoloMachine.MULT[k] + "x speed";
        if (energyWork()) {
            if (k == 0) return lines(head, "Base rate. No boost cost.");
            double cost = (large() ? TileGrandMachine.DRAIN : TileSoloMachine.DRAIN)[k] * tier();
            boolean sample = ((SoloMenu) c).kind == SoloKind.POLLUTION_DETECTOR || ((SoloMenu) c).kind == SoloKind.SCRUBBER;
            return lines(head, times(cost) + (sample ? " charge per operation." : " charge per boosted tick."), "Without charge: x1. No extra yield.");
        }
        if (kiln()) {
            if (k == 0) return lines(head, "Recipe ingredients supply the heat. No EU.");
            return lines(head, "On magic: " + times(TileGrandMachine.DRAIN[k] * tier()) + " charge per tick.",
                "Without enough charge, it runs at base speed.");
        }
        if (c.s.getBoolean("ArcaneProcess")) {
            if (k == 0) return lines(head, "Passive cooling. No EU.");
            double rate = (large() ? TileGrandMachine.DRAIN : TileSoloMachine.DRAIN)[k] * tier();
            return lines(head, times(rate) + " charge per boosted tick.", "Without enough charge, returns to x1.");
        }
        if (k == 0) return lines(head, "On EU, or on magic without any.");
        String magic = p + "On magic: " + times((large() ? TileGrandMachine.DRAIN : TileSoloMachine.DRAIN)[k] * tier()) + " charge a tick,", saves = p + "no more EU a tick (up to 40% less), and",
            more = p + "byproducts " + times(TileSoloMachine.BONUS[k]) + "x as likely (up to 100%).";
        return lines(head, magic, saves, more, g + "Out of magic, it goes on at x1.");
    }

    @Override
    String promise(int length) {
        return "";
    }

    /** What is written beside the core's place. */
    private String coreName() {
        MachineKind k = ((SoloMenu) c).kind;
        return targetAddress() ? "Fixed HV" : routing() || k == GrandKind.PILE || k == GrandKind.WINDMILL ? "No core" : "Core " + tierName();
    }

    /** Up to that. */
    @Override
    int statusRoom() {
        return 233 - fontRendererObj.getStringWidth(coreName()) - 4 - 8;
    }

    @Override
    void drawMainText() {
        super.drawMainText();
        write(coreName(), 233 - fontRendererObj.getStringWidth(coreName()), 133, TEXT);
    }

    @Override
    List<String> mainTip(int gx, int gy) {
        if (targetAddress() && gx >= 236 && gx < 254 && gy >= 127 && gy < 145)
            return lines("Fixed HV. No voltage core.");
        if (routing() && gx >= 236 && gx < 254 && gy >= 127 && gy < 145)
            return lines("No core needed. No EU input.");
        if ((((SoloMenu) c).kind == GrandKind.PILE || ((SoloMenu) c).kind == GrandKind.WINDMILL) && gx >= 236 && gx < 254 && gy >= 127 && gy < 145)
            return lines("No core and no EU needed.");
        ItemStack core = ((net.minecraft.inventory.Slot) inventorySlots.inventorySlots.get(TileSoloMachine.CORE)).getStack();
        if (core == null && gx >= 236 && gx < 254 && gy >= 127 && gy < 145) return lines(EnumChatFormatting.WHITE + "Voltage Core", "None: it is LV.",
            EnumChatFormatting.GRAY + "MV to UXV on compatible machines.");
        if (((SoloMenu) c).kind == SoloKind.TRANSPOSER && gx >= FLUID_X[2] && gx < FLUID_X[2] + 14 && gy >= GAUGE_Y && gy < GAUGE_Y + GAUGE_H) {
            List<String> l = lines(EnumChatFormatting.WHITE + "Essentia", String.format("%,d of 4,096", essentia()));
            net.minecraft.nbt.NBTTagCompound e = c.s.getCompoundTag("Essentia");
            for (Object k : e.func_150296_c()) if (l.size() < 14) l.add(EnumChatFormatting.GRAY + Character.toString(Character.toUpperCase(((String) k).charAt(0))) + ((String) k).substring(1) + " " + e.getInteger((String) k));
            return l;
        }
        List<String> own = sky == null ? null : sky.gaugeTip(gx, gy);
        return own != null ? own : super.mainTip(gx, gy);
    }
}
