package com.valier.tweaks.quests;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.CommandEvent;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import betterquesting.api.events.DatabaseEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;

/**
 * When {@link QuestInstaller} runs by itself ({@code questsAutoInstall} in valiertweaks.cfg, on by default): on the server tick after
 * BetterQuesting loads its database (server start), after the server has started, and after
 * {@code /bq_admin default load} (which replaces the database with DefaultQuests, as after a pack update). Only
 * registered when BetterQuesting is loaded; never runs on a client.
 */
public final class QuestAutoInstall {

    public static final QuestAutoInstall INSTANCE = new QuestAutoInstall();

    private QuestAutoInstall() {}

    /** Why the next server tick should run the installer, or null. */
    private volatile String pending;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    /** Asks for a run on the next server tick (if the config allows it). */
    public void request(String why) {
        pending = why;
    }

    public String pending() {
        return pending;
    }

    @SubscribeEvent
    public void databaseLoaded(DatabaseEvent.Load e) {
        if (FMLCommonHandler.instance()
            .getEffectiveSide() == Side.SERVER && MinecraftServer.getServer() != null) {
            // GTNH's core mod may reload DefaultQuests right after this (a pack update): keep our quests' progress
            QuestInstaller.stashProgress();
            request("BetterQuesting loaded its database");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void command(CommandEvent e) {
        if (e.isCanceled() || e.command == null || e.parameters == null) return;
        if ("bq_admin".equals(e.command.getCommandName()) && e.parameters.length >= 2
            && "default".equalsIgnoreCase(e.parameters[0])
            && "load".equalsIgnoreCase(e.parameters[1])) {
            QuestInstaller.stashProgress(); // the command replaces the database next: keep our quests' progress
            request("/bq_admin default load");
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && pending != null) runPending();
    }

    /**
     * {@code /valiertweaks quests [install|check]} (ops): with nothing, the last run; {@code check} counts what an
     * install would do; {@code install} runs it now (even with questsAutoInstall off).
     */
    public static String command(String what) {
        if ("install".equalsIgnoreCase(what)) return QuestInstaller.install("/valiertweaks quests install", false)
            .summary();
        if ("check".equalsIgnoreCase(what)) return QuestInstaller.install("/valiertweaks quests check", true)
            .summary();
        QuestInstaller.Result r = QuestInstaller.last;
        return (r == null ? "Valier Logistics quests: not run yet" : "Last run: " + r.summary())
            + (TweaksConfig.questsAutoInstall ? "" : " (questsAutoInstall is off)")
            + ". /valiertweaks quests check | install";
    }

    /** Runs a requested install now (what the next server tick does; the self-test calls it directly). */
    public void runPending() {
        if (pending == null) return;
        String why = pending;
        pending = null;
        if (!TweaksConfig.questsAutoInstall) {
            ValierTweaks.LOG
                .info("Valier Logistics quests ({}): not checked, questsAutoInstall is off in valiertweaks.cfg", why);
            return;
        }
        QuestInstaller.install(why, false);
    }
}
