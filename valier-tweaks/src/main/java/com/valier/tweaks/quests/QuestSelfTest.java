package com.valier.tweaks.quests;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.DimensionManager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;

/**
 * {@code valiertweaks selftest quests} (2.4.1): the Valier Logistics quest line (pipes, barrels, the Valier Grid),
 * which the mod adds to BetterQuesting's live database by itself. Run it on the test server only: it changes the live
 * quest database and puts it back.
 * <ul>
 * <li>It ran by itself after BetterQuesting loaded; every quest and the line are there, the line right after GTNH's
 * "Handle Logistics with Pipes".</li>
 * <li>Every item a quest names (icons, tasks, rewards) exists in this pack, a Valier Tweaks item only with a damage
 * value it makes; every prerequisite (ours, and GTNH's tier milestones) is in the database.</li>
 * <li>Idempotent: a second run changes nothing and writes no backup.</li>
 * <li>A simulated pack update (ours taken out, as {@code /bq_admin default load} does): a backup first, then all of
 * ours back, after the same tab; every other quest and line as it was, progress too; a player's progress on ours comes
 * back.</li>
 * <li>An out-of-date quest of ours is updated and keeps its progress.</li>
 * <li>A dry run only counts; with {@code questsAutoInstall} off nothing is added by itself, switched on it is.</li>
 * </ul>
 */
public final class QuestSelfTest {

    static final UUID FAKE = UUID.nameUUIDFromBytes("ValierLogisticsQuestTest".getBytes());
    static final String AFTER = "Handle Logistics with Pipes";

    private QuestSelfTest() {}

    public static void run() {
        List<UUID> ours = null, lines = null;
        UUID other = null, first = null;
        boolean was = TweaksConfig.questsAutoInstall;
        try {
            QuestDatabase qdb = QuestDatabase.INSTANCE;
            QuestLineDatabase ldb = QuestLineDatabase.INSTANCE;
            ours = QuestInstaller.ownQuestIds();
            lines = QuestInstaller.ownLineIds();
            first = ours.get(0);

            // BetterQuesting loads (and GTNH's pack-update reload runs) while the server starts; the install that asks
            // for runs at the end of the server's first tick. Console commands run inside that same tick, so a self-test
            // typed right after "Done" can come just before it: let it finish first, as the tick's end would.
            String due = QuestAutoInstall.INSTANCE.pending();
            if (QuestInstaller.last == null && due != null) {
                SelfTest.log("quests: the install it asked for by itself (" + due + ") is due at this tick's end; running it now");
                QuestAutoInstall.INSTANCE.runPending();
            }
            QuestInstaller.Result start = QuestInstaller.last;
            SelfTest.check(start != null && start.error == null && !start.why.startsWith("self-test") && !start.why.startsWith("/valiertweaks"),
                "quests: it ran by itself after BetterQuesting loaded (" + (start == null ? "no run" : start.summary()) + ")");
            SelfTest.check(present(ours) == ours.size() && linesPresent(lines) == lines.size(),
                "quests: all " + ours.size() + " Valier quests and their " + lines.size() + " lines are in the live database");
            int after = QuestInstaller.orderOf(AFTER);
            SelfTest.check(after >= 0 && ldb.getOrderIndex(lines.get(0)) == after + 1,
                "quests: the line comes right after \"" + AFTER + "\" (" + ldb.getOrderIndex(lines.get(0)) + " after " + after + ")");
            boolean inOrder = lines.size() == 4;
            for (int i = 0; i < lines.size(); i++) inOrder &= ldb.getOrderIndex(lines.get(i)) == after + 1 + i;
            SelfTest.check(inOrder, "quests: and Valier Machines, Single Machines and Multiblocks right after that, in order");

            // every item and prerequisite is real
            List<String> bad = new ArrayList<>();
            int items = checkItems(bad);
            SelfTest.check(bad.isEmpty() && items > 100,
                "quests: every item they name exists (" + items + " checked)" + (bad.isEmpty() ? "" : ": missing " + bad));
            int prereqs = 0;
            List<String> missing = new ArrayList<>();
            for (UUID id : ours) {
                if (qdb.get(id) == null) continue; // counted as missing above
                for (UUID p : qdb.get(id).getRequirements()) {
                    prereqs++;
                    if (qdb.get(p) == null) missing.add(p.toString());
                }
            }
            SelfTest.check(missing.isEmpty() && prereqs >= ours.size(),
                "quests: every prerequisite (" + prereqs + ", GTNH's tier quests included) is in the database"
                    + (missing.isEmpty() ? "" : ": missing " + missing));
            IQuest intro = qdb.get(first);
            if (intro == null) throw new IllegalStateException("the first quest isn't in the database; the rest needs it");
            SelfTest.check(intro.getRequirements().isEmpty() && "Valier Logistics".equals(strip(intro.getProperty(NativeProps.NAME))),
                "quests: the first quest, \"Valier Logistics\", needs nothing (" + strip(intro.getProperty(NativeProps.NAME)) + ")");

            // idempotent
            int backups = backups();
            QuestInstaller.Result again = QuestInstaller.install("self-test: a second run", false);
            SelfTest.check(!again.changed() && again.unchanged == ours.size() && again.backup == null && backups() == backups,
                "quests: a second run changes nothing and writes no backup (" + again.summary() + ")");

            // a simulated pack update
            for (UUID id : qdb.keySet()) if (!ours.contains(id)) {
                other = id;
                break;
            }
            int others = qdb.size() - present(ours), otherLines = ldb.size() - linesPresent(lines);
            NBTTagCompound otherBefore = qdb.get(other).writeToNBT(new NBTTagCompound());
            qdb.get(other).setComplete(FAKE, 1L);
            qdb.get(first).setComplete(FAKE, 3L);
            int kept = QuestInstaller.stashProgress();
            for (UUID id : ours) qdb.remove(id);
            for (UUID id : lines) ldb.remove(id);
            QuestInstaller.Result re = QuestInstaller.install("self-test: after a pack update", false);
            SelfTest.check(re.error == null && re.added == ours.size() && re.linesAdded == lines.size()
                && present(ours) == ours.size() && linesPresent(lines) == lines.size(),
                "quests: after a simulated pack update it adds them all back (" + re.summary() + ")");
            SelfTest.check(ldb.getOrderIndex(lines.get(0)) == QuestInstaller.orderOf(AFTER) + 1,
                "quests: the line is back right after \"" + AFTER + "\"");
            File backup = re.backup == null ? null : new File(re.backup, "QuestDatabase.json");
            SelfTest.check(backup != null && backup.length() > 1000 && backups() <= QuestInstaller.KEEP_BACKUPS,
                "quests: a backup of the whole quest database came first ("
                    + (backup == null ? "none" : backup.getPath() + ", " + backup.length() / 1024 + " KB") + ")");
            SelfTest.check(qdb.size() - present(ours) == others && ldb.size() - linesPresent(lines) == otherLines
                && qdb.get(other).writeToNBT(new NBTTagCompound()).equals(otherBefore) && qdb.get(other).isComplete(FAKE),
                "quests: every other quest (" + others + ") and line (" + otherLines + ") is as it was, progress too");
            SelfTest.check(kept >= 1 && re.progressRestored >= 1 && qdb.get(first).isComplete(FAKE) && QuestInstaller.stashed() == 0,
                "quests: a player's progress on a quest of ours comes back with it (" + re.progressRestored + ")");

            // out of date
            IQuest q = qdb.get(first);
            String name = q.getProperty(NativeProps.NAME);
            q.setComplete(FAKE, 2L);
            q.setProperty(NativeProps.NAME, "An older name");
            QuestInstaller.Result up = QuestInstaller.install("self-test: an older version", false);
            SelfTest.check(up.updated == 1 && up.added == 0 && name.equals(qdb.get(first).getProperty(NativeProps.NAME))
                && qdb.get(first).isComplete(FAKE),
                "quests: an out-of-date quest is brought up to date and keeps its progress (" + up.summary() + ")");

            // dry run, and the switch
            qdb.remove(first);
            QuestInstaller.Result dry = QuestInstaller.install("self-test: dry run", true);
            IQuest coins = qdb.get(java.util.UUID.fromString("31c9a88c-6249-4b79-bc7d-2e9ce2894999"));
            if (coins != null) {
                String mark = "\n\n§eBuild your first counter§r", own = coins.getProperty(NativeProps.DESC);
                if (own.contains(mark)) own = own.substring(0, own.indexOf(mark));
                coins.setProperty(NativeProps.DESC, own);
                NBTTagCompound done = coins.writeProgressToNBT(new NBTTagCompound(), null);
                boolean wanted = TweaksConfig.questsPackLessons;
                TweaksConfig.questsPackLessons = false;
                QuestInstaller.install("self-test: the pack's quests left alone", false);
                boolean alone = own.equals(coins.getProperty(NativeProps.DESC));
                TweaksConfig.questsPackLessons = true;
                int left = QuestInstaller.lessons(true);
                QuestInstaller.install("self-test: steps under the pack's quests", false);
                TweaksConfig.questsPackLessons = wanted;
                String full = coins.getProperty(NativeProps.DESC);
                SelfTest.check(alone && left > 0 && own.startsWith("Finally, a use for all of these coins!") && full.startsWith(own + mark)
                    && full.indexOf(mark) == full.lastIndexOf(mark) && QuestInstaller.lessons(true) == 0
                    && done.equals(coins.writeProgressToNBT(new NBTTagCompound(), null)),
                    "quests: the pack's Vending Machine quest is left alone unless switched on; then it keeps its text and progress, with our steps under it once (" + alone + ", " + left + ")");
                IQuest drone = qdb.get(java.util.UUID.fromString("a6b28fc1-5360-4a03-84d4-d18f884105fa"));
                String link = "\n\n§eLink one machine first§r", says = drone == null ? "" : drone.getProperty(NativeProps.DESC);
                SelfTest.check(says.indexOf(link) > 0 && says.indexOf(link) == says.lastIndexOf(link), "quests: the pack's Drone Centre quest has our steps under its own text, once");
                coins.setProperty(NativeProps.DESC, own);
                qdb.remove(first);
            }
            SelfTest.check(dry.added == 1 && qdb.get(first) == null, "quests: a dry run counts 1 to add and adds nothing");
            TweaksConfig.questsAutoInstall = false;
            QuestAutoInstall.INSTANCE.request("self-test, switched off");
            QuestAutoInstall.INSTANCE.runPending();
            SelfTest.check(qdb.get(first) == null && QuestAutoInstall.INSTANCE.pending() == null,
                "quests: with questsAutoInstall off, nothing is added by itself");
            TweaksConfig.questsAutoInstall = true;
            QuestAutoInstall.INSTANCE.request("self-test, switched on");
            QuestAutoInstall.INSTANCE.runPending();
            SelfTest.check(qdb.get(first) != null && present(ours) == ours.size(),
                "quests: switched on, it adds it back (" + QuestInstaller.last.summary() + ")");
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] quests threw", t);
            SelfTest.check(false, "quests ran without an exception (" + t + ")");
        } finally {
            TweaksConfig.questsAutoInstall = was;
            try {
                if (other != null && QuestDatabase.INSTANCE.get(other) != null) QuestDatabase.INSTANCE.get(other).resetUser(FAKE, true);
                if (ours != null && (present(ours) < ours.size() || linesPresent(lines) < lines.size()))
                    QuestInstaller.install("self-test cleanup", false);
                if (first != null && QuestDatabase.INSTANCE.get(first) != null) QuestDatabase.INSTANCE.get(first).resetUser(FAKE, true);
            } catch (Exception e) {
                ValierTweaks.LOG.error("quests self-test cleanup", e);
            }
        }
    }

    /** Checks every {"id:8", "Damage:2"} in the bundle; returns how many. */
    static int checkItems(List<String> bad) throws Exception {
        try (InputStream in = QuestSelfTest.class.getResourceAsStream(QuestInstaller.BUNDLE)) {
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            int[] n = { 0 };
            walk(root, bad, n);
            return n[0];
        }
    }

    private static void walk(JsonElement e, List<String> bad, int[] n) {
        if (e.isJsonArray()) {
            for (JsonElement c : e.getAsJsonArray()) walk(c, bad, n);
            return;
        }
        if (!e.isJsonObject()) return;
        JsonObject o = e.getAsJsonObject();
        if (o.has("id:8") && o.has("Damage:2")) {
            n[0]++;
            String id = o.get("id:8").getAsString();
            int dmg = o.get("Damage:2").getAsInt();
            Item item = (Item) Item.itemRegistry.getObject(id);
            if (item == null) bad.add(id);
            else if (id.startsWith(ValierTweaks.MODID + ":") && dmg > maxDamage(id)) bad.add(id + "@" + dmg);
        }
        for (Map.Entry<String, JsonElement> c : o.entrySet()) walk(c.getValue(), bad, n);
    }

    /** The highest damage value each Valier Tweaks item in the quests makes. */
    static int maxDamage(String id) {
        String name = id.substring(id.indexOf(':') + 1);
        int page = name.matches(".*_\\d+") ? Integer.parseInt(name.substring(name.lastIndexOf('_') + 1)) - 1 : 0;
        if (name.startsWith("arcane_machine")) return Math.min(com.valier.tweaks.machine.SoloKind.PAGE, com.valier.tweaks.machine.SoloKind.ALL.length - page * com.valier.tweaks.machine.SoloKind.PAGE) - 1;
        if (name.startsWith("grand_machine")) return Math.min(com.valier.tweaks.machine.GrandKind.PAGE, com.valier.tweaks.machine.GrandKind.ALL.length - page * com.valier.tweaks.machine.GrandKind.PAGE) - 1;
        switch (name) {
            case "adn": // 2.25.0
                return com.valier.tweaks.adn.BlockAdn.KINDS - 1;
            case "folio":
                return com.valier.tweaks.adn.FolioTier.COUNT - 1;
            case "item_pipe":
            case "fluid_pipe":
            case "essentia_pipe":
            case "conduit":
                return com.valier.tweaks.pipe.PipeTier.COUNT - 1;
            case "barrel":
                return com.valier.tweaks.storage.BarrelTier.UXV;
            case "barrel_upgrade":
                return com.valier.tweaks.storage.BarrelTier.UXV;
            case "grid_plug":
            case "grid_point":
            case "grid_cell":
                return com.valier.tweaks.grid.GridTier.COUNT - 1;
            case "machine_part":
                return com.valier.tweaks.machine.BlockMachinePart.NAMES.length - 1;
            case "magic_source":
                return 1;
            case "voltage_core":
                return com.valier.tweaks.machine.ItemVoltageCore.MAX;
            case "grand_part":
                return com.valier.tweaks.machine.GrandShape.KINDS - 1;
            case "grand_hatch":
                return com.valier.tweaks.machine.BlockGrandPart.HATCHES.length - 1;
            case "steam_machine":
                return com.valier.tweaks.machine.SteamKind.ALL.length - 1;
            default:
                return 0;
        }
    }

    static String strip(String s) {
        return s == null ? null : s.replaceAll("(?i)§[0-9a-fk-or]", "");
    }

    static int present(List<UUID> ids) {
        int n = 0;
        for (UUID id : ids) if (QuestDatabase.INSTANCE.get(id) != null) n++;
        return n;
    }

    static int linesPresent(List<UUID> ids) {
        int n = 0;
        for (UUID id : ids) if (QuestLineDatabase.INSTANCE.get(id) != null) n++;
        return n;
    }

    /** Valier Tweaks' backup folders in this world. */
    static int backups() {
        File dir = new File(DimensionManager.getCurrentSaveRootDirectory(), "betterquesting/backup");
        String[] names = dir.list();
        int n = 0;
        if (names != null) for (String s : names) if (s.startsWith("valiertweaks-")) n++;
        return n;
    }
}
