package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

/** 2.20.0: the single block machines' items, with what they do. */
public class ItemBlockSoloMachine extends ItemBlock {

    private final int page;

    public ItemBlockSoloMachine(Block b) {
        super(b);
        page = ((BlockSoloMachine) b).page;
        setHasSubtypes(true);
    }

    public SoloKind kind(int damage) {
        SoloKind k = SoloKind.at(page, damage);
        return k == null ? SoloKind.ALL[page * SoloKind.PAGE] : k;
    }

    @Override
    public int getMetadata(int damage) {
        return kind(damage).ordinal() % SoloKind.PAGE;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "tile." + ValierTweaks.MODID + "." + kind(s.getItemDamage()).id;
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString(), l = EnumChatFormatting.LIGHT_PURPLE.toString();
        SoloKind k = kind(s.getItemDamage());
        tip.add(EnumChatFormatting.WHITE + k.tip());
        if (SoloKind.genetics(k)) {
            tip.add(l + "CropsNH. Keep planting stock in place. Magic pays for speed.");
            return;
        }
        if (k == SoloKind.RAY_OVEN || k == SoloKind.FROST_PARLOUR) {
            tip.add(g + (k == SoloKind.RAY_OVEN ? "LV. Plain microwave inputs." : "MV. Check service first. Two Greg gold credits."));
            tip.add(l + "Magic pays for speed. Clear an outlet before starting.");
            return;
        }
        if (k == SoloKind.ITEM_ROUTER || k == SoloKind.RECIPE_FILTER) {
            tip.add(g + k.tip());
            tip.add(l + "Only a paid transfer shows the violet ring.");
            return;
        }
        if (k == SoloKind.BUCK || k == SoloKind.DIODE || k == SoloKind.WET_TRANSFORMER) {
            tip.add(g + k.tip());
            tip.add(l + "Drain before changing voltage. Paid magic fills a shortfall within capacity.");
            return;
        }
        if (k == SoloKind.GEOTHERMAL) {
            tip.add(g + k.tip());
            tip.add(l + "Insert hot dust or pipe lava. Match the front load to the voltage core.");
            return;
        }
        if (TileEngraving.handles(k)) {
            tip.add(g + k.tip());
            tip.add(l + "Click with an empty hand to choose what it does, then with the item. It needs no power.");
            return;
        }
        if (k == SoloKind.AUTO_CHISEL || k == SoloKind.DRAWER_FRAMER) {
            tip.add(g + k.tip());
            tip.add(l + "Two at once at LV, one more with each better core. 20% less EU than GregTech's.");
            return;
        }
        if (PowerRules.isotope(k)) {
            tip.add(g + k.tip());
            tip.add(l + "4 A out of the front, up to 16 A on magic. Use wire that carries it.");
            return;
        }
        if (k == SoloKind.SEISMIC) {
            tip.add(g + k.tip());
            tip.add(l + "Click with one blank data stick, with the TNT in the hotbar slot to its right. It needs no EU.");
            return;
        }
        if (TileSignal.handles(k)) {
            tip.add(g + k.tip());
            tip.add(l + (k == SoloKind.OWNER_DETECTOR ? "Redstone 15 while its owner is there. Others can see it." : "Shines as strongly as the redstone beside it. No core."));
            return;
        }
        if (PowerRules.vesper(k) != 0) {
            tip.add(g + k.tip());
            tip.add(l + "Fixed voltage. Front output up to 16 A with magic. Leave space for returns.");
            return;
        }
        if (k == SoloKind.LOCKER) {
            tip.add(g + k.tip());
            tip.add(l + "A voltage core lets it charge better armour, 16 A at its back. Take the suit out before breaking it.");
            return;
        }
        if (k == SoloKind.TESSERACT_GENERATOR || k == SoloKind.TESSERACT_TERMINAL) {
            tip.add(g + k.tip());
            tip.add(l + (k == SoloKind.TESSERACT_GENERATOR ? "Takes 164 EU/t for each mirror in use, four times that to another dimension." : "Needs no power itself. The anchor pays."));
            return;
        }
        if (k == SoloKind.BEAM) {
            tip.add(g + k.tip());
            tip.add(l + "HV as crafted, a voltage core for more. Set the receiver's coordinates in Tags.");
            return;
        }
        if (PowerRules.storm(k)) {
            tip.add(g + k.tip());
            tip.add(l + (k==SoloKind.LIGHTNING ? "Front output up to 512 A HV. Never feed a weak circuit." :
                "Front output 2 A LV, up to 8 A on boost. Removes all enchants."));
            return;
        }
        if (PowerRules.solar(k)) {
            tip.add(g + (k == SoloKind.SOLAR_PANEL ? "Daylight to EU. Front emits at 8V."
                : k == SoloKind.SOLAR_ADVANCED ? "Daylight + water. Clean rate 396 mB/s steam." : "Daylight + water. Clean rate 132 mB/s steam."));
            tip.add(l + "Keep the sky clear. Fixed rating. Magic pays for 2x to 4x.");
            return;
        }
        if (PowerRules.managed(k)) {
            if (PowerRules.source(k)) tip.add(g + "EU leaves the front. Other sides accept fuel or equipment.");
            else if (k == SoloKind.TRANSFORMER) tip.add(g + "4:16 or 2:8 A. Front out unless set to Front in.");
        else if (PowerRules.link(k)) tip.add(g + "Front out. Other sides in. A core sets the rated voltage.");
            tip.add(l + "2x / 3x / 4x on magical charge. Empty charge returns to 1x.");
            return;
        }
        if (k == SoloKind.AMPLIFAB || k == SoloKind.MASSFAB) {
            tip.add(g + (k == SoloKind.AMPLIFAB ? "Scrap in, UU-Amplifier out." : "Makes UU-Matter from power. UU-Amplifier makes it four times as fast."));
            tip.add(l + "Magic makes it 2x, 3x or 4x as fast for no more EU.");
            return;
        }
        if (k == SoloKind.CROP_MANAGER) {
            tip.add(g + "Harvests, waters, feeds and weeds CropsNH sticks all round it.");
            tip.add(l + "Magic makes the crops grow faster and give more.");
            return;
        }
        if (k == SoloKind.PROSPECTOR) {
            tip.add(g + "12 blocks each way at LV, 8 more a tier, up to 40. Leaves other teams' land alone.");
            tip.add(l + "2x / 3x / 4x on magical charge.");
            return;
        }
        if (k == SoloKind.DEHYDRATOR) {
            tip.add(g + "MV or better. Select the circuit in the menu.");
            tip.add(l + "Use magical fuel for 2x to 4x. Empty returns to 1x.");
            return;
        }
        if (k.batches()) tip.add(g + "LV: 2 recipes at once, each faster and on less EU.");
        tip.add(g + "Compatible Voltage Cores reach UXV.");
        tip.add(g + "Takes EU, items and fluids through any side, or by tag.");
        tip.add(l + "Runs on magic alone too: ember, shards, essentia.");
        tip.add(l + "Overclocks on it, up to x4, with likelier byproducts.");
    }
}
