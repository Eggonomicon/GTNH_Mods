package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.RecipeMenu;
import com.valier.tweaks.machine.Shape;
import com.valier.tweaks.machine.TileRecipeMachine;

/**
 * 2.20.0: the screen of a machine that runs recipes: its power, magic and fluids, what goes in and comes out, overclock,
 * circuit and filter. Taken out of 2.19.0's {@link GuiSteamMachine}.
 */
abstract class GuiRecipeMachine extends GuiMachine {

    static final int[] FLUID_X = { 46, 61, 222, 237 };

    /** A tank's gauge: where it is, and its name in the state. */
    private static final class Gauge {

        final int x, y, w, h;
        final String key;

        Gauge(int x, int y, int w, int h, String key) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.key = key;
        }
    }

    private final List<Gauge> tanks = new ArrayList<>();
    private boolean componentGrid;

    /** Its tanks; without this, two each way. */
    void tanks(int in, int out) {
        tanks.clear();
        boolean wide = in == com.valier.tweaks.machine.TileGrandMachine.WIDE_TANKS;
        componentGrid = wide || in == com.valier.tweaks.machine.TileGrandMachine.COMPONENT_TANKS;
        if (wide) for (int i = 8; i < in; i++) tanks.add(new Gauge(116 + (i - 8) % 6 * 9, GAUGE_Y + 1 + (i - 8) / 6 * 18, 7, 16, "In" + i));
        if (componentGrid) for (int i = 0; i < Math.min(8, in); i++) tanks.add(new Gauge(43 + i % 2 * 8, GAUGE_Y + i / 2 * 14, 6, 12, "In" + i));
        else if (in <= 2) for (int i = 0; i < in; i++) tanks.add(new Gauge(FLUID_X[i], GAUGE_Y, 14, GAUGE_H, "In" + i));
        else for (int i = 0; i < in; i++) tanks.add(new Gauge(46 + 11 * (i % 3), GAUGE_Y + i / 3 * 30, 9, 28, "In" + i));
        if (out <= 2) for (int i = 0; i < out; i++) tanks.add(new Gauge(FLUID_X[2 + i], GAUGE_Y, 14, GAUGE_H - 5, "Out" + i));
        else for (int i = 0; i < out; i++) tanks.add(new Gauge(222 + i % 3 * 10, GAUGE_Y + i / 3 * 14, 8, 12, "Out" + i));
    }

    @Override
    boolean hasSides() {
        return true;
    }

    private final String[] modes;
    private final int colour;

    GuiRecipeMachine(RecipeMenu c, String title, String[] tag, String[][] tagTip, Shape shape, int own, String[] modes, int colour) {
        super(c, title, "Back", tag, tagTip, shape, own, 62, 106);
        this.modes = modes;
        this.colour = colour;
        tanks(2, 2);
        xSize = 260;
        ySize = 236;
    }

    /** Its power, 0 to 1; how it is drawn; and what the mouse over it says. */
    abstract double power();

    abstract Fluid powerFluid();

    abstract int powerColour();

    abstract List<String> powerTip();

    abstract String[] statusNames();

    abstract int statusColour(int st);

    /** While it runs, what it uses and how long a batch takes. */
    abstract String using();

    /** What magic saves: "steam" or "EU". */
    String magicBenefit() {
        return "Saves " + i("Saving") + "% of the " + fuel() + " when overclocked";
    }

    abstract String fuel();

    @Override
    boolean magicSlot(int slot) {
        return slot >= TileRecipeMachine.IN + TileRecipeMachine.OUT && slot < TileRecipeMachine.IN + TileRecipeMachine.OUT + TileRecipeMachine.MAGIC;
    }

    @Override
    public void initGui() {
        super.initGui();
        levels(62, 86);
        redstone(236, 106);
        Widget circuit = add(215, 106, 18, 18, b -> send(MachineMenu.CIRCUIT, b == 0 ? 1 : b == 1 ? -1 : 0, 0));
        circuit.visible = () -> main() && visibleFilters() > 0;
        // 2.30.0: a real circuit's picture, with its number
        if (com.valier.tweaks.machine.SoloMenu.circuit(1) != null) {
            circuit.item = () -> com.valier.tweaks.machine.SoloMenu.circuit(i("Circuit"));
            circuit.overlay = () -> i("Circuit") == 0 ? "" : String.valueOf(i("Circuit"));
        } else circuit.text = () -> i("Circuit") == 0 ? "-" : String.valueOf(i("Circuit"));
        circuit.wheel = d -> send(MachineMenu.CIRCUIT, d, 0);
        circuit.tip = () -> lines(EnumChatFormatting.WHITE + (i("Circuit") == 0 ? "No programmed circuit" : "Programmed circuit " + i("Circuit")),
            "NEI shows the circuit a recipe wants: set its", "number here. It takes no slot and no item.", EnumChatFormatting.GRAY + "Click or wheel: next. Right-click: back. Middle: none.",
            EnumChatFormatting.GRAY + "Or click with a circuit in your hand.");
        if (modes.length == 0) return;
        Widget mode = add(178, 106, 36, 18, b -> send(MachineMenu.MODE, 0, 0));
        mode.visible = this::main;
        mode.text = () -> brief(modeName().split(" ")[0], 32);
        mode.tip = () -> lines(EnumChatFormatting.WHITE + modeName(), visibleFilters() == 0 ? "Allow or deny recipe inputs. + admits NBT." : EnumChatFormatting.GRAY + "Click for the next set of recipes.");
    }

    /** A word cut to what the button holds; its tip has all of it. */
    private String brief(String s, int wide) {
        return fontRendererObj.getStringWidth(s) <= wide ? s : fontRendererObj.trimStringToWidth(s, wide - fontRendererObj.getCharWidth('.')) + ".";
    }

    private String modeName() {
        return modes[Math.min(modes.length - 1, i("Mode"))];
    }

    @Override
    List<String> pageTip() {
        return lines(EnumChatFormatting.WHITE + "Tags", "Feed it from Valier barrels, and send what", "it makes to them, with no pipes.");
    }

    @Override
    List<String> filterTip(ItemStack f) {
        return f == null
            ? lines(EnumChatFormatting.WHITE + "Filter", "Click with an item, or drag one from NEI.", "With any set, only those go in by pipe or tag.")
            : lines(EnumChatFormatting.WHITE + f.getDisplayName(), EnumChatFormatting.GRAY + "Right-click to clear.");
    }

    /** What its row of set items is called. */
    String filterName() {
        return "Take only";
    }

    static String times(double d) {
        return d == (int) d ? String.valueOf((int) d) : String.valueOf(d);
    }

    private FluidStack fluid(String key) {
        return c.s.hasKey(key) ? FluidStack.loadFluidStackFromNBT(c.s.getCompoundTag(key)) : null;
    }

    /** Whether its way from in to out is an arrow. */
    boolean arrow() {
        return true;
    }

    @Override
    void drawMain(int mx, int my) {
        gauge(8, power(), powerFluid(), powerColour());
        gauge(27, i("Charge") / (double) Math.max(1, i("ChargeCap")), null, 0xFFC860FF);
        for (Gauge g : tanks) {
            FluidStack f = fluid(g.key);
            gauge(g.x, g.y, g.w, g.h, f == null ? 0 : f.amount / (double) Math.max(1, i("FluidCap")), f == null ? null : f.getFluid(), 0xFF3A6AE0);
        }
        if (componentGrid) {
            rect(guiLeft + 60, guiTop + 74, guiLeft + 220, guiTop + 76, 0xFF443942);
            rect(guiLeft + 60, guiTop + 74, guiLeft + 60 + i("Done") * 160 / 1000, guiTop + 76, 0xFF000000 | colour);
            return;
        }
        if (!arrow()) { // a bar under what comes out
            rect(guiLeft + 198, guiTop + 59, guiLeft + 214, guiTop + 62, 0xFF8B8B8B);
            rect(guiLeft + 198, guiTop + 59, guiLeft + 198 + i("Done") * 16 / 1000, guiTop + 62, 0xFF000000 | colour);
            return;
        }
        // How far it is: an arrow from what goes in to what comes out
        int x = guiLeft + 137, y = guiTop + 44, done = i("Done") * 21 / 1000;
        for (int pass = 0; pass < 2; pass++) {
            int to = pass == 0 ? 21 : done, col = pass == 0 ? 0xFF8B8B8B : 0xFF000000 | colour;
            rect(x, y, x + Math.min(to, 13), y + 6, col);
            for (int k = 0; k < 8; k++) if (13 + k < to) rect(x + 13 + k, y - 5 + k * 8 / 8, x + 14 + k, y + 11 - k, col);
        }
    }

    @Override
    void drawMainText() {
        String[] names = statusNames();
        int st = Math.max(0, Math.min(names.length - 1, i("Status")));
        String s = names[st] + (st == TileRecipeMachine.RUNNING && !c.s.getBoolean("Pump") && !c.s.getBoolean("PowerFlow") ? ", " + i("At") + " of " + i("Max") + " at once" : "");
        write("Magic", 219, 76, 0x7A2AA0);
        write(s, Math.min(80, 214 - fontRendererObj.getStringWidth(s)), 77, statusColour(st));
        write("Overclock", 8, 89, TEXT);
        write(filterName(), 8, 111, TEXT);
        if (!c.s.getBoolean("PowerFlow") && !c.s.getBoolean("ArcaneProcess") && i("Overclock") > i("Level") && st == TileRecipeMachine.RUNNING)
            write("No magic left: running at x" + TileRecipeMachine.MULT[i("Level")], 8, 130, 0x9A1A1A);
        else if (st == TileRecipeMachine.RUNNING)
            write(using(), 8, 130, 0x606060);
        else {
            String note = c.s.getString("Note");
            write(note.isEmpty() ? "Up to " + i("Max") + " recipes at once" : note, 8, 130, 0x606060);
        }
    }

    private static String percent(int chance) {
        return chance % 100 == 0 ? chance / 100 + "%" : String.format("%.1f%%", chance / 100.0);
    }

    @Override
    List<String> mainTip(int gx, int gy) {
        String w = EnumChatFormatting.WHITE.toString(), g = EnumChatFormatting.GRAY.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString();
        if ((componentGrid ? gx >= 60 && gx < 220 && gy >= 74 && gy < 77 : arrow() ? gx >= 136 && gx < 160 && gy >= 36 && gy < 58 : gx >= 197 && gx < 215 && gy >= 57 && gy < 64) && c.s.hasKey("Making")) {
            List<String> l = new ArrayList<>();
            l.add(w + "Making, " + i("At") + " at once:");
            NBTTagList t = c.s.getTagList("Making", 10);
            for (int n = 0; n < t.tagCount(); n++) {
                NBTTagCompound o = t.getCompoundTagAt(n);
                int chance = o.getInteger("Chance"), now = o.getInteger("Now");
                l.add(g + o.getString("Name") + (chance < 10_000 ? ": " + percent(chance) : "") + (now > chance ? p + " now " + percent(now) : ""));
            }
            return l;
        }
        if (gy < GAUGE_Y || gy >= GAUGE_Y + GAUGE_H) return null;
        if (gx >= 8 && gx < 22) return powerTip();
        if (gx >= 27 && gx < 41) return lines(w + "Magical charge", String.format("%,d of %,d", i("Charge"), i("ChargeCap")),
            p + magicBenefit(), g + "Ember, shards, wisp essence, blaze powder,", g + "essentia tubes, or an ember receptor on it.");
        for (Gauge t : tanks) if (gx >= t.x && gx < t.x + t.w + 1 && gy >= t.y && gy < t.y + t.h + 1) {
            FluidStack f = fluid(t.key);
            return lines(w + (f == null ? t.key.startsWith("In") ? "Fluid in" : "Fluid out" : f.getLocalizedName()), mb(f == null ? 0 : f.amount, i("FluidCap")));
        }
        return null;
    }
}
