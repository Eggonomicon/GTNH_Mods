package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.machine.LongShape;
import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.SteamKind;
import com.valier.tweaks.machine.SteamMenu;
import com.valier.tweaks.machine.TileSteamMachine;

/** 2.19.0: the steam machines' menu: steam, magic and fluids, what goes in and comes out, overclock, circuit and filter. */
public class GuiSteamMachine extends GuiMachine {

    static final String[] STATUS = { "Not finished", "Working", "Nothing to do", "Needs steam", "Output full", "Off (redstone)" };
    static final int[] STATUS_COLOUR = { 0x9A1A1A, 0x1E7A1E, 0x606060, 0x9A1A1A, 0x9A1A1A, 0x606060 };
    static final String[] TAG = { "Items from", "Items to", "Fluid from", "Fluid to", "Steam from", "Magic from" };
    static final String[][] TAG_TIP = { { "Item barrels holding what it works on." },
        { "Item barrels: each output goes to the barrel", "holding it, or to an empty unlocked one." }, { "Fluid barrels its recipes use, such as water." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." }, { "Fluid barrels holding steam: the Arcane", "Boiler can fill them by tag." },
        { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };
    private static final int[] FLUID_X = { 46, 61, 222, 237 };
    private static final String[] FLUID = { "In0", "In1", "Out0", "Out1" };

    private final SteamKind kind;

    public GuiSteamMachine(SteamMenu c) {
        super(c, c.kind.title, "Back", TAG, TAG_TIP, LongShape.SHAPE, TileSteamMachine.SLOTS, 62, 106);
        kind = c.kind;
        xSize = 260;
        ySize = 236;
    }

    @Override
    int slotAt(int slot, int xy) {
        return SteamMenu.at(slot, xy);
    }

    @Override
    boolean magicSlot(int slot) {
        return slot >= TileSteamMachine.IN + TileSteamMachine.OUT;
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
        if (kind.modes.length == 0) return;
        Widget mode = add(178, 106, 36, 18, b -> send(MachineMenu.MODE, 0, 0));
        mode.visible = this::main;
        mode.text = () -> modeName().split(" ")[0];
        mode.tip = () -> lines(EnumChatFormatting.WHITE + modeName(), EnumChatFormatting.GRAY + "Click for the next set of recipes.");
    }

    private String modeName() {
        return kind.modes[Math.min(kind.modes.length - 1, i("Mode"))];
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

    private static String times(double d) {
        return d == (int) d ? String.valueOf((int) d) : String.valueOf(d);
    }

    @Override
    List<String> levelTip(int k) {
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileSteamMachine.MULT[k] + "x speed";
        if (k == 0) return lines(head, "Steam only.");
        String magic = p + "On magic: " + String.format("%.1f", TileSteamMachine.DRAIN[k] * i("Max") / 16) + " charge a tick,",
            saves = p + "saves up to 40% of the steam, and makes", more = p + "byproducts " + times(TileSteamMachine.BONUS[k]) + "x as likely (up to 100%).";
        if (k == 1) return lines(head, "Without magic: 2.5x the steam.", magic, saves, more);
        return lines(head, magic, saves, more, g + "Out of magic, it falls back to x2.");
    }

    @Override
    String promise(int length) {
        return TileSteamMachine.PARALLEL * (length - 1) + " recipes at once";
    }

    private FluidStack fluid(int n) {
        return c.s.hasKey(FLUID[n]) ? FluidStack.loadFluidStackFromNBT(c.s.getCompoundTag(FLUID[n])) : null;
    }

    @Override
    void drawMain(int mx, int my) {
        gauge(8, i("Steam") / (double) TileSteamMachine.STEAM_CAP, FluidRegistry.getFluid("steam"), 0xFFD8D8E4);
        gauge(27, i("Charge") / (double) TileSteamMachine.CHARGE_CAP, null, 0xFFC860FF);
        for (int n = 0; n < 4; n++) {
            FluidStack f = fluid(n);
            gauge(FLUID_X[n], f == null ? 0 : f.amount / (double) TileSteamMachine.FLUID_CAP, f == null ? null : f.getFluid(), 0xFF3A6AE0);
        }
        // How far it is: an arrow from what goes in to what comes out
        int x = guiLeft + 137, y = guiTop + 44, done = i("Done") * 21 / 1000;
        for (int pass = 0; pass < 2; pass++) {
            int to = pass == 0 ? 21 : done, col = pass == 0 ? 0xFF8B8B8B : 0xFF000000 | kind.colour;
            drawRect(x, y, x + Math.min(to, 13), y + 6, col);
            for (int k = 0; k < 8; k++) if (13 + k < to) drawRect(x + 13 + k, y - 5 + k * 8 / 8, x + 14 + k, y + 11 - k, col);
        }
    }

    @Override
    void drawMainText() {
        int st = Math.max(0, Math.min(STATUS.length - 1, i("Status")));
        String s = STATUS[st] + (st == TileSteamMachine.RUNNING ? ", " + i("At") + " of " + i("Max") + " at once" : "");
        fontRendererObj.drawString("Magic", 219, 78, 0x7A2AA0);
        fontRendererObj.drawString(s, 80, 77, STATUS_COLOUR[st]);
        fontRendererObj.drawString("Overclock", 8, 89, TEXT);
        fontRendererObj.drawString("Take only", 8, 111, TEXT);
        if (i("Overclock") > i("Level") && st == TileSteamMachine.RUNNING)
            fontRendererObj.drawString("No magic left: running at x" + TileSteamMachine.MULT[i("Level")], 8, 130, 0x9A1A1A);
        else if (st == TileSteamMachine.RUNNING)
            fontRendererObj.drawString(String.format("%,d mB/t of steam, %.1f s a batch", i("Used"), i("Ticks") / 20.0), 8, 130, 0x606060);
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
        if (gx >= 8 && gx < 22) return lines(w + "Steam", mb(i("Steam"), TileSteamMachine.STEAM_CAP));
        if (gx >= 27 && gx < 41) return lines(w + "Magical charge", String.format("%,d of %,d", i("Charge"), TileSteamMachine.CHARGE_CAP),
            p + "Saves " + i("Saving") + "% of the steam when overclocked", g + "Ember, shards, wisp essence, blaze powder,", g + "essentia tubes, or an ember receptor on it.");
        for (int n = 0; n < 4; n++) if (gx >= FLUID_X[n] && gx < FLUID_X[n] + 14) {
            FluidStack f = fluid(n);
            return lines(w + (f == null ? n < 2 ? "Fluid in" : "Fluid out" : f.getLocalizedName()), mb(f == null ? 0 : f.amount, TileSteamMachine.FLUID_CAP));
        }
        return null;
    }
}
