package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.machine.ItemVoltageCore;
import com.valier.tweaks.machine.LongShape;
import com.valier.tweaks.machine.SoloMenu;
import com.valier.tweaks.machine.TileSoloMachine;

/** 2.20.0: the single block machines' menu: {@link GuiRecipeMachine} on EU, or magic alone, with a slot for its voltage core. */
public class GuiSoloMachine extends GuiRecipeMachine {

    static final String[] STATUS = { "Not finished", "Working", "Nothing to do", "Needs EU or magic", "Output full", "Off (redstone)", "Needs a cleanroom",
        "Needs low gravity", "Voltage too high", "Needs the cell setting" };
    static final String[] TAG = { "Items from", "Items to", "Fluid from", "Fluid to", "Magic from" };
    static final String[][] TAG_TIP = { { "Item barrels holding what it works on." },
        { "Item barrels: each output goes to the barrel", "holding it, or to an empty unlocked one." }, { "Fluid barrels its recipes use." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." }, { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };

    public GuiSoloMachine(SoloMenu c) {
        super(c, c.kind.title, TAG, TAG_TIP, LongShape.SHAPE, TileSoloMachine.SLOTS, c.kind.modes, c.kind.colour);
    }

    @Override
    boolean formed() {
        return true;
    }

    @Override
    int slotAt(int slot, int xy) {
        return SoloMenu.at(slot, xy);
    }

    private int tier() {
        return Math.max(1, i("Tier"));
    }

    private String tierName() {
        return ItemVoltageCore.NAME[tier()];
    }

    @Override
    double power() {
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
        String g = EnumChatFormatting.GRAY.toString();
        return lines(EnumChatFormatting.WHITE + "Power", String.format("%,.0f of %,.0f EU", c.s.getDouble("EU"), c.s.getDouble("Cap")),
            String.format("Takes up to %,d V (%s), and lower.", ItemVoltageCore.volts(tier()), tierName()), g + "Too high a voltage is refused: it can't explode.",
            EnumChatFormatting.LIGHT_PURPLE + "Without EU it runs on magic: " + (int) TileSoloMachine.EU_PER_CHARGE + " EU a charge.");
    }

    @Override
    String[] statusNames() {
        return STATUS;
    }

    @Override
    int statusColour(int st) {
        return st == TileSoloMachine.RUNNING ? 0x1E7A1E : st == TileSoloMachine.IDLE || st == TileSoloMachine.STOPPED ? 0x606060 : 0x9A1A1A;
    }

    @Override
    String using() {
        if (c.s.getBoolean("OnMagic")) return String.format("On magic alone, %.1f s", i("Ticks") / 20.0);
        return String.format("%,d EU/t, %.1f A, %.1f s", i("Used"), i("Used") / (double) ItemVoltageCore.volts(tier()), i("Ticks") / 20.0);
    }

    @Override
    String fuel() {
        return "EU";
    }

    @Override
    List<String> levelTip(int k) {
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileSoloMachine.MULT[k] + "x speed";
        if (k == 0) return lines(head, "On EU, or on magic without any.");
        String magic = p + "On magic: " + times(TileSoloMachine.DRAIN[k] * tier()) + " charge a tick,", saves = p + "no more EU a tick (up to 40% less), and",
            more = p + "byproducts " + times(TileSoloMachine.BONUS[k]) + "x as likely (up to 100%).";
        if (k == 1) return lines(head, "Without magic: 2.5x the EU.", magic, saves, more);
        return lines(head, magic, saves, more, g + "Out of magic, it falls back to x2.");
    }

    @Override
    String promise(int length) {
        return "";
    }

    @Override
    void drawMainText() {
        super.drawMainText();
        fontRendererObj.drawString("Core " + tierName(), 233 - fontRendererObj.getStringWidth("Core " + tierName()), 133, TEXT);
    }

    @Override
    List<String> mainTip(int gx, int gy) {
        ItemStack core = ((net.minecraft.inventory.Slot) inventorySlots.inventorySlots.get(TileSoloMachine.CORE)).getStack();
        if (core == null && gx >= 236 && gx < 254 && gy >= 127 && gy < 145) return lines(EnumChatFormatting.WHITE + "Voltage Core", "None: it is LV.",
            EnumChatFormatting.GRAY + "One in here makes it MV to UMV.");
        return super.mainTip(gx, gy);
    }
}
