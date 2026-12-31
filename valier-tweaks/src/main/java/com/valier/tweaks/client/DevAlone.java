package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.Vec3;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.MachineProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.22.0: {@code -PvalierDevClient=alone}: a survival player without GregTech on a real server (run with
 * {@code selftest standalonerig}): what is listed, both menus and their gauges, sand smelted by hand, the quests.
 */
public final class DevAlone {

    static final boolean ENABLED = "alone".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));

    private int t, passed, x, y, z, steam0;
    private final List<String> failed = new ArrayList<>();
    private String gauge = "";

    static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevAlone());
    }

    private static void log(String s) {
        ValierTweaks.LOG.info("[DevAlone] " + s);
    }

    private void check(boolean ok, String what) {
        if (ok) passed++;
        else failed.add(what);
        log((ok ? "PASS " : "FAIL ") + what);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, "alone-" + name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }

    private void open(int dx) {
        int z = dx == 0 ? this.z + 1 : this.z;
        Minecraft mc = Minecraft.getMinecraft();
        mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem(), x + dx, y + 1, z + 2, 2,
            Vec3.createVectorHelper(x + dx + 0.5, y + 1.5, z + 2));
    }

    private static MachineMenu menu() {
        return Minecraft.getMinecraft().thePlayer.openContainer instanceof MachineMenu ? (MachineMenu) Minecraft.getMinecraft().thePlayer.openContainer : null;
    }

    private static int has(Item what) {
        int n = 0;
        for (ItemStack s : Minecraft.getMinecraft().thePlayer.inventory.mainInventory) if (s != null && s.getItem() == what) n += s.stackSize;
        return n;
    }

    /** Shift-clicks the first slot from..to of the open menu that holds it. */
    private static void quick(Item what, boolean mine) {
        Minecraft mc = Minecraft.getMinecraft();
        MachineMenu m = menu();
        for (int i = 0; m != null && i < m.inventorySlots.size(); i++) {
            net.minecraft.inventory.Slot s = (net.minecraft.inventory.Slot) m.inventorySlots.get(i);
            if (!s.getHasStack() || s.getStack()
                .getItem() != what || s.inventory == mc.thePlayer.inventory != mine) continue;
            mc.playerController.windowClick(m.windowId, i, 0, 1, mc.thePlayer);
            return;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        mc.gameSettings.pauseOnLostFocus = false;
        try {
            step(mc, t++);
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[DevAlone]", e);
            check(false, "it ran to its end (" + e + ")");
            t = 100_000;
        }
        if (t == 1180 || t > 100_000) {
            log("DONE: " + passed + " passed, " + failed.size() + " failed " + failed);
            mc.shutdown();
        }
    }

    private void step(Minecraft mc, int now) {
        if (now == 100) {
            x = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posX);
            y = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.boundingBox.minY + 0.1);
            z = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posZ);
            check(!mc.isSingleplayer() && !mc.playerController.isInCreativeMode() && !MachineProfile.gregTech(),
                "a survival player on a dedicated server, no GregTech; steam is \"" + MachineProfile.steam()
                    .getName() + "\"" + (Loader.isModLoaded("Railcraft") ? " (Railcraft here)" : ""));
            check(mc.theWorld.getBlock(x - 5, y + 1, z + 2) == ModBlocks.arcaneBoiler && mc.theWorld.getBlock(x + 5, y + 1, z + 2) == ModBlocks.steamMachine,
                "both machines are in front of the player");
            check(MachineProfile.steam()
                .getIcon() != null, "the steam has a picture (" + MachineProfile.steam()
                    .getIcon() + ")");
            listed();
            if (Loader.isModLoaded("NotEnoughItems")) Nei.load();
        }
        if (now == 130) look(mc, 0, 12);
        if (now == 140) shot("1-machines");
        if (now == 150) open(-5);
        if (now == 190) {
            MachineMenu m = menu();
            steam0 = m == null ? -1 : m.s.getInteger("Steam");
            check(mc.currentScreen instanceof GuiArcaneBoiler && m != null && m.s.getInteger("Length") == 5 && steam0 > 0 && m.s.getInteger("Water") > 0,
                "the boiler's menu: " + (m == null ? "closed" : m.s.toString()));
            org.lwjgl.input.Mouse.setCursorPosition(10, 10);
        }
        if (now == 200) shot("2-boiler");
        if (now == 230) {
            MachineMenu m = menu();
            check(m != null && m.s.getInteger("Steam") != steam0, "its steam gauge moves (" + steam0 + ", then " + (m == null ? -1 : m.s.getInteger("Steam")) + " mB)");
            mc.thePlayer.closeScreen();
        }
        if (now == 240) open(5);
        if (now == 270) {
            MachineMenu m = menu();
            check(mc.currentScreen instanceof GuiSteamMachine && m != null && m.s.getInteger("Length") == 5 && m.s.getInteger("Steam") > 1280,
                "the furnace's menu: " + (m == null ? "closed" : m.s.toString()));
            gauge = m == null ? "" : m.s.getInteger("Steam") + "";
            check(has(Item.getItemFromBlock(Blocks.sand)) == 3, "3 sand to smelt");
            quick(Item.getItemFromBlock(Blocks.sand), true);
        }
        if (now == 300) shot("3-furnace-working");
        if (now == 720) {
            MachineMenu m = menu();
            int glass = 0;
            for (Object o : m.inventorySlots) {
                net.minecraft.inventory.Slot s = (net.minecraft.inventory.Slot) o;
                if (s.inventory != mc.thePlayer.inventory && s.getHasStack() && s.getStack()
                    .getItem() == Item.getItemFromBlock(Blocks.glass)) glass += s.getStack().stackSize;
            }
            check(glass == 3 && has(Item.getItemFromBlock(Blocks.sand)) == 0, "3 sand became " + glass + " glass");
            shot("4-furnace-done");
            quick(Item.getItemFromBlock(Blocks.glass), false);
        }
        if (now == 750) {
            check(has(Item.getItemFromBlock(Blocks.glass)) == 3, "taken by a shift-click: " + has(Item.getItemFromBlock(Blocks.glass)) + " glass");
            mc.thePlayer.closeScreen();
        }
        if (now == 780) open(0); // 2.23.0: the water pump, a block further on
        if (now == 820) {
            MachineMenu m = menu();
            check(mc.currentScreen instanceof GuiSteamMachine && m != null && m.s.getBoolean("Pump") && m.s.getInteger("Length") == 3 && m.s.getInteger("PumpRate") == 500 && m.s.getInteger("Used") == 8,
                "the pump's menu: " + (m == null ? "closed" : m.s.toString()));
        }
        if (now == 830) shot("6-pump");
        if (now == 840) mc.thePlayer.closeScreen();
        if (now == 760 && Loader.isModLoaded("NotEnoughItems")) check(Nei.listed()
            .equals(expected()), "NEI lists " + Nei.listed());
        if (Loader.isModLoaded("betterquesting")) Quests.step(this, now);
        else if (now == 770) log("BetterQuesting isn't here");
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        mc.thePlayer.rotationYaw = mc.thePlayer.prevRotationYaw = yaw;
        mc.thePlayer.rotationPitch = mc.thePlayer.prevRotationPitch = pitch;
    }

    private static TreeSet<String> expected() {
        TreeSet<String> l = new TreeSet<>();
        for (int i = 0; i < 5; i++) l.add("machine_part@" + i);
        l.add("arcane_boiler@0");
        l.add("steam_machine@6");
        l.add("steam_machine@8"); // 2.23.0
        return l;
    }

    static boolean machine(ItemStack s) {
        String id = s == null || s.getItem() == null ? null : Item.itemRegistry.getNameForObject(s.getItem());
        return id != null && id.startsWith(ValierTweaks.MODID + ":")
            && (id.contains("machine") || id.contains("grand_") || id.contains("arcane_boiler") || id.contains("magic_source") || id.contains("voltage"));
    }

    static String name(ItemStack s) {
        return Item.itemRegistry.getNameForObject(s.getItem())
            .substring(ValierTweaks.MODID.length() + 1) + "@" + s.getItemDamage();
    }

    @SuppressWarnings("unchecked")
    private void listed() {
        TreeSet<String> l = new TreeSet<>();
        for (Object o : Item.itemRegistry) {
            List<ItemStack> all = new ArrayList<>();
            Item it = (Item) o;
            if (it.getCreativeTab() != null) it.getSubItems(it, it.getCreativeTab(), all);
            for (ItemStack s : all) if (machine(s)) l.add(name(s));
        }
        check(l.equals(expected()), "creative lists the five blocks, the boiler, the steam furnace and the pump: " + l);
    }

    void quests(boolean ok, String what) {
        check(ok, what);
    }

    /** By itself: only loaded with NEI. */
    static final class Nei {

        static void load() {
            codechicken.nei.ItemList.loadItems.restart();
        }

        static TreeSet<String> listed() {
            TreeSet<String> l = new TreeSet<>();
            for (ItemStack s : codechicken.nei.ItemList.items) if (machine(s)) l.add(name(s));
            return l;
        }
    }

    /** By itself: only loaded with BetterQuesting. */
    static final class Quests {

        static String last = "";

        static void step(DevAlone d, int now) {
            Minecraft mc = Minecraft.getMinecraft();
            if (now < 100 || now % 5 != 0) return;
            java.util.UUID me = betterquesting.api.api.QuestingAPI.getQuestingUUID(mc.thePlayer);
            StringBuilder b = new StringBuilder();
            int done = 0, all = 0;
            java.util.UUID line = null;
            for (java.util.UUID id : betterquesting.questing.QuestLineDatabase.INSTANCE.keySet()) if ("Valier Steamworks".equals(betterquesting.questing.QuestLineDatabase.INSTANCE.get(id)
                .getProperty(betterquesting.api.properties.NativeProps.NAME))) line = id;
            for (java.util.UUID id : betterquesting.questing.QuestDatabase.INSTANCE.keySet()) {
                betterquesting.api.questing.IQuest q = betterquesting.questing.QuestDatabase.INSTANCE.get(id);
                all++;
                if (!q.isComplete(me)) continue;
                done++;
                b.append(q.getProperty(betterquesting.api.properties.NativeProps.NAME))
                    .append("; ");
            }
            if (!b.toString()
                .equals(last)) {
                last = b.toString();
                log("quests done at " + now + ": " + done + " of " + all + ": " + last);
            }
            if (now == 800) {
                d.quests(line != null && all == 6, "the player sees one line, Valier Steamworks, with " + all + " quests");
                mc.displayGuiScreen(new betterquesting.client.gui2.GuiQuestLines(null));
            }
            if (now == 860) shot("5-quests");
            if (now == 870) mc.displayGuiScreen(null);
            if (now == 1150) d.quests(done == 6, "all six quests were finished by having what they ask for (" + done + ")");
        }
    }
}
