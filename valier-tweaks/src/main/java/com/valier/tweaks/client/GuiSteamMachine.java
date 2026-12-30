package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.machine.LongShape;
import com.valier.tweaks.machine.SteamMenu;
import com.valier.tweaks.machine.TileSteamMachine;

/** 2.19.0: the steam machines' menu: {@link GuiRecipeMachine} on steam. */
public class GuiSteamMachine extends GuiRecipeMachine {

    static final String[] STATUS = { "Not finished", "Working", "Nothing to do", "Needs steam", "Output full", "Off (redstone)", "Needs 2x2 spring" };
    static final int[] STATUS_COLOUR = { 0x9A1A1A, 0x1E7A1E, 0x606060, 0x9A1A1A, 0x9A1A1A, 0x606060, 0x9A1A1A };
    static final String[] TAG = { "Items from", "Items to", "Fluid from", "Fluid to", "Steam from", "Magic from" };
    static final String[][] TAG_TIP = { { "Item barrels holding what it works on." },
        { "Item barrels: each output goes to the barrel", "holding it, or to an empty unlocked one." }, { "Fluid barrels its recipes use, such as water." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." }, { "Fluid barrels holding steam: the Arcane", "Boiler can fill them by tag." },
        { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };
    private final boolean pump;

    public GuiSteamMachine(SteamMenu c) {
        super(c, c.kind.title, TAG, TAG_TIP, LongShape.SHAPE, TileSteamMachine.SLOTS, com.valier.tweaks.machine.MachineProfile.gregTech() ? c.kind.modes : new String[0], c.kind.colour);
        pump = c.kind == com.valier.tweaks.machine.SteamKind.WATER_PUMP;
    }

    @Override
    int slotAt(int slot, int xy) {
        return SteamMenu.at(slot, xy);
    }

    @Override
    double power() {
        return i("Steam") / (double) TileSteamMachine.STEAM_CAP;
    }

    @Override
    Fluid powerFluid() {
        return com.valier.tweaks.machine.MachineProfile.steam();
    }

    @Override
    int powerColour() {
        return 0xFFD8D8E4;
    }

    @Override
    List<String> powerTip() {
        return lines(EnumChatFormatting.WHITE + "Steam", mb(i("Steam"), TileSteamMachine.STEAM_CAP));
    }

    @Override
    String[] statusNames() {
        return STATUS;
    }

    @Override
    int statusColour(int st) {
        return STATUS_COLOUR[st];
    }

    @Override
    String using() {
        if (pump) return i("PumpRate") + " mB/t water, " + i("Used") + " mB/t steam";
        return String.format("%,d mB/t of steam, %.1f s a batch", i("Used"), i("Ticks") / 20.0);
    }

    @Override
    String fuel() {
        return "steam";
    }

    @Override
    List<String> levelTip(int k) {
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileSteamMachine.MULT[k] + "x speed";
        if (pump) return lines(head, "Pumps once per half second.", "Steam only up to x2. Magic up to x4.", "Stops when the next pulse will not fit.");
        if (k == 0) return lines(head, "Steam only.");
        String magic = p + "On magic: " + String.format("%.1f", TileSteamMachine.DRAIN[k] * i("Max") / 16) + " charge a tick,",
            saves = p + "saves up to 40% of the steam, and makes", more = p + "byproducts " + times(TileSteamMachine.BONUS[k]) + "x as likely (up to 100%).";
        if (k == 1) return lines(head, "Without magic: 2.5x the steam.", magic, saves, more);
        return lines(head, magic, saves, more, g + "Out of magic, it falls back to x2.");
    }

    @Override
    String promise(int length) {
        if (pump) return 25 * (length - 1) + " mB/t of water";
        return TileSteamMachine.PARALLEL * (length - 1) + " recipes at once";
    }
}
