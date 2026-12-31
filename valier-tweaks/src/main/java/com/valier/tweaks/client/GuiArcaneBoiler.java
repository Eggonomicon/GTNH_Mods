package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.machine.BoilerMenu;
import com.valier.tweaks.machine.BoilerShape;
import com.valier.tweaks.machine.TileArcaneBoiler;

/** 2.18.0: the Arcane Boiler's menu: gauges, fuel, overclock and filter; the rest is {@link GuiMachine}'s. */
public class GuiArcaneBoiler extends GuiMachine {

    static final String[] STATUS = { "Not finished", "Making steam", "Heating up", "Needs fuel", "Needs water", "Steam tank full", "Off (redstone)" };
    static final int[] STATUS_COLOUR = { 0x9A1A1A, 0x1E7A1E, 0xA05A00, 0x9A1A1A, 0x9A1A1A, 0x2A5AA0, 0x606060 };
    static final String[] TAG = { "Fuel from", "Water from", "Steam to", "Magic from" };
    static final String[][] TAG_TIP = {
        { "Item barrels with charcoal, coal...", "or fluid barrels with a boiler fuel." }, { "Fluid barrels holding water." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." },
        { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };
    private static final int[][] AT = { { 116, 22 }, { 134, 22 }, { 116, 40 }, { 134, 40 }, { 160, 22 }, { 160, 40 } };

    public GuiArcaneBoiler(BoilerMenu c) {
        super(c, "Arcane Boiler", "Boiler", TAG, TAG_TIP, BoilerShape.SHAPE, TileArcaneBoiler.SLOTS, 62, 106);
        xSize = 212;
        ySize = 236;
    }

    @Override
    int slotAt(int slot, int xy) {
        return AT[slot][xy];
    }

    @Override
    boolean magicSlot(int slot) {
        return slot >= TileArcaneBoiler.FUEL_SLOTS;
    }

    @Override
    public void initGui() {
        super.initGui();
        levels(62, 86);
        redstone(184, 106);
    }

    @Override
    List<String> pageTip() {
        return lines(EnumChatFormatting.WHITE + "Tags", "Feed it from Valier barrels, and send", "its steam to them, with no pipes.");
    }

    @Override
    List<String> filterTip(ItemStack f) {
        return f == null ? lines(EnumChatFormatting.WHITE + "Fuel filter", "Click with a fuel, or drag one from NEI.", "With any set, it burns only those.")
            : lines(EnumChatFormatting.WHITE + f.getDisplayName(), EnumChatFormatting.GRAY + "Right-click to clear.");
    }

    @Override
    List<String> levelTip(int k) {
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileArcaneBoiler.MULT[k] + "x steam";
        if (k == 0) return lines(head, "Ordinary fuel only.");
        double d = TileArcaneBoiler.DRAIN[k] * (i("Length") - 1) / 4;
        String magic = p + "On magic: " + String.format("%.1f", d) + " charge a tick,", saves = p + "on no more fuel, or up to 40% less.";
        return lines(head, magic, saves, g + "Out of magic, it goes on at x1.");
    }

    @Override
    String promise(int length) {
        return String.format("Makes %,d mB/t", (int) TileArcaneBoiler.STEAM_RATE * (length - 1));
    }

    @Override
    void drawMain(int mx, int my) {
        gauge(8, i("Water") / (double) TileArcaneBoiler.WATER_CAP, FluidRegistry.WATER, 0xFF3A6AE0);
        gauge(27, i("Steam") / (double) Math.max(1, i("SteamCap")), com.valier.tweaks.machine.MachineProfile.steam(), 0xFFD8D8E4);
        gauge(46, i("Heat") / TileArcaneBoiler.MAX_HEAT, null, 0xFFFF8A20);
        gauge(65, i("Charge") / (double) TileArcaneBoiler.CHARGE_CAP, null, 0xFFC860FF);
        gauge(84, i("Liquid") / (double) TileArcaneBoiler.LIQUID_CAP, FluidRegistry.getFluid(c.s.getString("LiquidName")), 0xFF6A4A20);
    }

    @Override
    void drawMainText() {
        int st = Math.max(0, Math.min(STATUS.length - 1, i("Status")));
        fontRendererObj.drawString("Fuel", 116, 10, 0x505050);
        fontRendererObj.drawString("Magic", 139, 10, 0x7A2AA0);
        fontRendererObj.drawString(STATUS[st], 106, 62, STATUS_COLOUR[st]);
        fontRendererObj.drawString(String.format("%,d mB/t", (int) c.s.getDouble("Made")), 106, 73, 0x303030);
        fontRendererObj.drawString("Overclock", 8, 89, TEXT);
        fontRendererObj.drawString("Burn only", 8, 111, TEXT);
        if (i("Overclock") > i("Level")) fontRendererObj.drawString("No magic left: running at x" + TileArcaneBoiler.MULT[i("Level")], 8, 130, 0x9A1A1A);
        else fontRendererObj.drawString(String.format("Up to %,d mB/t for %.1f burn ticks/t", i("Rate"), i("Fuel") / 100.0), 8, 130, 0x606060);
    }

    @Override
    List<String> mainTip(int gx, int gy) {
        if (gy < GAUGE_Y || gy >= GAUGE_Y + GAUGE_H) return null;
        String w = EnumChatFormatting.WHITE.toString();
        if (gx >= 8 && gx < 22) return lines(w + "Water", mb(i("Water"), TileArcaneBoiler.WATER_CAP),
            EnumChatFormatting.GRAY + String.format("Uses %.1f mB/t while it makes steam", i("Rate") / (double) TileArcaneBoiler.STEAM_PER_WATER));
        if (gx >= 27 && gx < 41) return lines(w + "Steam", mb(i("Steam"), i("SteamCap")));
        if (gx >= 46 && gx < 60) return lines(w + "Heat", i("Heat") + " of 1,000", EnumChatFormatting.GRAY + "Hotter makes more steam.");
        if (gx >= 65 && gx < 79) return lines(w + "Magical charge", String.format("%,d of %,d", i("Charge"), TileArcaneBoiler.CHARGE_CAP),
            EnumChatFormatting.LIGHT_PURPLE + "Saves " + i("Saving") + "% of the fuel when overclocked", EnumChatFormatting.GRAY + "Ember, shards, wisp essence, blaze powder,",
            EnumChatFormatting.GRAY + "essentia tubes, or an ember receptor on it.");
        if (gx < 84 || gx >= 98) return null;
        Fluid f = FluidRegistry.getFluid(c.s.getString("LiquidName"));
        return lines(w + "Liquid fuel" + (f != null && i("Liquid") > 0 ? ": " + new FluidStack(f, 1).getLocalizedName() : ""), mb(i("Liquid"), TileArcaneBoiler.LIQUID_CAP));
    }
}
