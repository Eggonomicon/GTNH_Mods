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
    private static final String[] FLUID = { "In0", "In1", "Out0", "Out1" };

    private final String[] modes;
    private final int colour;

    GuiRecipeMachine(RecipeMenu c, String title, String[] tag, String[][] tagTip, Shape shape, int own, String[] modes, int colour) {
        super(c, title, "Back", tag, tagTip, shape, own, 62, 106);
        this.modes = modes;
        this.colour = colour;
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
        circuit.visible = this::main;
        circuit.text = () -> i("Circuit") == 0 ? "-" : String.valueOf(i("Circuit"));
        circuit.wheel = d -> send(MachineMenu.CIRCUIT, d, 0);
        circuit.tip = () -> lines(EnumChatFormatting.WHITE + (i("Circuit") == 0 ? "No programmed circuit" : "Programmed circuit " + i("Circuit")),
            "As if that circuit were in it.", EnumChatFormatting.GRAY + "Click or wheel: next. Right-click: back.");
        if (modes.length == 0) return;
        Widget mode = add(178, 106, 36, 18, b -> send(MachineMenu.MODE, 0, 0));
        mode.visible = this::main;
        mode.text = () -> modeName().split(" ")[0];
        mode.tip = () -> lines(EnumChatFormatting.WHITE + modeName(), EnumChatFormatting.GRAY + "Click for the next set of recipes.");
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

    private FluidStack fluid(int n) {
        return c.s.hasKey(FLUID[n]) ? FluidStack.loadFluidStackFromNBT(c.s.getCompoundTag(FLUID[n])) : null;
    }

    @Override
    void drawMain(int mx, int my) {
        gauge(8, power(), powerFluid(), powerColour());
        gauge(27, i("Charge") / (double) TileRecipeMachine.CHARGE_CAP, null, 0xFFC860FF);
        for (int n = 0; n < 4; n++) {
            FluidStack f = fluid(n);
            gauge(FLUID_X[n], f == null ? 0 : f.amount / (double) TileRecipeMachine.FLUID_CAP, f == null ? null : f.getFluid(), 0xFF3A6AE0);
        }
        // How far it is: an arrow from what goes in to what comes out
        int x = guiLeft + 137, y = guiTop + 44, done = i("Done") * 21 / 1000;
        for (int pass = 0; pass < 2; pass++) {
            int to = pass == 0 ? 21 : done, col = pass == 0 ? 0xFF8B8B8B : 0xFF000000 | colour;
            drawRect(x, y, x + Math.min(to, 13), y + 6, col);
            for (int k = 0; k < 8; k++) if (13 + k < to) drawRect(x + 13 + k, y - 5 + k * 8 / 8, x + 14 + k, y + 11 - k, col);
        }
    }

    @Override
    void drawMainText() {
        String[] names = statusNames();
        int st = Math.max(0, Math.min(names.length - 1, i("Status")));
        String s = names[st] + (st == TileRecipeMachine.RUNNING ? ", " + i("At") + " of " + i("Max") + " at once" : "");
        fontRendererObj.drawString("Magic", 219, 78, 0x7A2AA0);
        fontRendererObj.drawString(s, 80, 77, statusColour(st));
        fontRendererObj.drawString("Overclock", 8, 89, TEXT);
        fontRendererObj.drawString(filterName(), 8, 111, TEXT);
        if (i("Overclock") > i("Level") && st == TileRecipeMachine.RUNNING)
            fontRendererObj.drawString("No magic left: running at x" + TileRecipeMachine.MULT[i("Level")], 8, 130, 0x9A1A1A);
        else if (st == TileRecipeMachine.RUNNING)
            fontRendererObj.drawString(using(), 8, 130, 0x606060);
        else fontRendererObj.drawString("Up to " + i("Max") + " recipes at once", 8, 130, 0x606060);
    }

    private static String percent(int chance) {
        return chance % 100 == 0 ? chance / 100 + "%" : String.format("%.1f%%", chance / 100.0);
    }

    @Override
    List<String> mainTip(int gx, int gy) {
        String w = EnumChatFormatting.WHITE.toString(), g = EnumChatFormatting.GRAY.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString();
        if (gx >= 136 && gx < 160 && gy >= 36 && gy < 58 && c.s.hasKey("Making")) {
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
        if (gx >= 27 && gx < 41) return lines(w + "Magical charge", String.format("%,d of %,d", i("Charge"), TileRecipeMachine.CHARGE_CAP),
            p + "Saves " + i("Saving") + "% of the " + fuel() + " when overclocked", g + "Ember, shards, wisp essence, blaze powder,", g + "essentia tubes, or an ember receptor on it.");
        for (int n = 0; n < 4; n++) if (gx >= FLUID_X[n] && gx < FLUID_X[n] + 14) {
            FluidStack f = fluid(n);
            return lines(w + (f == null ? n < 2 ? "Fluid in" : "Fluid out" : f.getLocalizedName()), mb(f == null ? 0 : f.amount, TileRecipeMachine.FLUID_CAP));
        }
        return null;
    }
}
