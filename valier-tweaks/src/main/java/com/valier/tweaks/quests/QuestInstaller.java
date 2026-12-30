package com.valier.tweaks.quests;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.DimensionManager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api.utils.NBTConverter;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.handlers.NetChapterSync;
import betterquesting.network.handlers.NetQuestSync;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestInstance;
import betterquesting.questing.QuestLine;
import betterquesting.questing.QuestLineDatabase;

/**
 * Adds Valier Tweaks' own quest line (Valier Logistics: pipes, barrels, the Valier Grid) to BetterQuesting's live database when it is missing or out of date (the user's
 * choice: the mod re-adds it itself after a pack update, behind the config option {@code questsAutoInstall} in valiertweaks.cfg, on by
 * default). The line and its quests come from {@code assets/valiertweaks/quests/bundle.json} in the jar, written by
 * {@code tools/build_quests.py}.
 * <ul>
 * <li>Two quests of the pack, on the Vending Machine and its uplink, can get our steps under their own text
 * ({@link #lessons}; {@code questsPackLessons}, off by default). Nothing else of the pack is changed.</li>
 * <li>Apart from that it only ever adds or updates the bundle's own quests and line (fixed ids: uuid5 of
 * {@code valiertweaks:quest:<key>} and {@code valiertweaks:questline:<key>}). It never removes or changes anyone
 * else's quests or lines, and never touches progress: a quest it updates keeps every player's progress.</li>
 * <li>It is idempotent: when every quest and the line already match, nothing is written.</li>
 * <li>Before any change it writes a timestamped backup of the whole quest database (quests and lines, as they are in
 * memory) to {@code <world>/betterquesting/backup/valiertweaks-<time>/QuestDatabase.json}, and it logs what it
 * did.</li>
 * <li>It runs on the server only, after BetterQuesting has loaded its database ({@link QuestAutoInstall}), marks the
 * database dirty so BetterQuesting saves it, and syncs any players online.</li>
 * </ul>
 * BetterQuesting's DefaultQuests files are never touched; {@code /valiertweaks quests install} runs it by hand.
 */
public final class QuestInstaller {

    private QuestInstaller() {}

    public static final String BUNDLE = "/assets/valiertweaks/quests/bundle.json";

    /** What a run found and did. */
    public static final class Result {

        public final String why;
        public final boolean dryRun;
        public int added, updated, unchanged, linesAdded, linesUpdated, progressRestored;
        public String version = "?", backup, error;
        public final List<String> notes = new ArrayList<>();

        Result(String why, boolean dryRun) {
            this.why = why;
            this.dryRun = dryRun;
        }

        /** Quests present whose progress a reload emptied, with kept progress to give back. */
        public int restorable;

        /** Quests of the pack that get our steps under their own text. */
        public int lessons;

        public boolean changed() {
            return added + updated + linesAdded + linesUpdated + restorable + lessons > 0;
        }

        public String summary() {
            if (error != null) return "Valier Logistics quests (" + why + "): not installed: " + error;
            String what = added + " added, "
                + updated
                + " updated, "
                + unchanged
                + " unchanged; line "
                + (linesAdded > 0 ? "added" : linesUpdated > 0 ? "updated" : "unchanged")
                + (progressRestored > 0 ? "; players' progress given back on " + progressRestored + " quests" : "");
            return "Valier Logistics quests (" + why
                + ", bundle "
                + version
                + "): "
                + (dryRun ? "would be " : "")
                + what
                + (backup != null ? "; backup " + backup : changed() || dryRun ? "" : "; nothing written");
        }
    }

    /** The last run (for {@code /valiertweaks quests} and the self-test). */
    public static volatile Result last;

    /** Backups of our own kept in a world (older ones of ours are deleted; nobody else's are touched). */
    public static final int KEEP_BACKUPS = 10;

    /**
     * Players' progress on our quests, kept just before BetterQuesting's database is replaced with DefaultQuests (a
     * pack update: {@code /bq_admin default load}, or GTNH's core mod reloading defaults at start), so the quests
     * re-added afterwards keep it. Quest id to its progress NBT.
     */
    private static final Map<UUID, NBTTagCompound> STASH = new java.util.HashMap<>();

    /**
     * Keeps the progress of every quest of ours in the live database (call before the database is replaced). An
     * empty database (ours already gone) keeps what was kept before.
     */
    public static synchronized int stashProgress() {
        int n = 0;
        try {
            for (Entry e : readBundle().quests) {
                IQuest q = QuestDatabase.INSTANCE.get(e.id);
                if (q == null) continue;
                NBTTagCompound p = q.writeProgressToNBT(new NBTTagCompound(), null);
                if (p.hasNoTags() || p.equals(emptyProgress(e.tag))) continue; // nobody has started it
                STASH.put(e.id, p);
                n++;
            }
        } catch (Throwable t) {
            ValierTweaks.LOG.error("Valier Logistics quests: couldn't keep progress", t);
        }
        return n;
    }

    /** Quests whose progress is kept (self-test). */
    public static synchronized int stashed() {
        return STASH.size();
    }

    /** One quest or line of the bundle, as NBT. */
    static final class Entry {

        final UUID id;
        final NBTTagCompound tag;
        final String after;

        Entry(UUID id, NBTTagCompound tag, String after) {
            this.id = id;
            this.tag = tag;
            this.after = after;
        }
    }

    /** The bundle's quests and lines, read from the jar. */
    static final class Bundle {

        final List<Entry> quests = new ArrayList<>(), lines = new ArrayList<>();
        String version = "?";
    }

    static Bundle readBundle() throws Exception {
        String selected = com.valier.tweaks.machine.MachineProfile.gregTech() ? BUNDLE : "/assets/valiertweaks/quests/standalone.json";
        try (InputStream in = QuestInstaller.class.getResourceAsStream(selected)) {
            if (in == null) throw new IllegalStateException("no " + selected + " in the jar");
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
            if (!"valiertweaks-quests-1".equals(
                root.get("format")
                    .getAsString()))
                throw new IllegalStateException("unknown bundle format " + root.get("format"));
            Bundle b = new Bundle();
            if (root.has("version")) b.version = root.get("version")
                .getAsString();
            for (JsonElement e : root.getAsJsonArray("quests")) {
                NBTTagCompound t = NBTConverter.JSONtoNBT_Object(e.getAsJsonObject(), new NBTTagCompound(), true);
                b.quests.add(new Entry(new UUID(t.getLong("questIDHigh"), t.getLong("questIDLow")), t, null));
            }
            JsonArray lines = root.getAsJsonArray("lines");
            for (JsonElement e : lines) {
                JsonObject o = e.getAsJsonObject();
                NBTTagCompound t = NBTConverter.JSONtoNBT_Object(o.getAsJsonObject("line"), new NBTTagCompound(), true);
                b.lines.add(
                    new Entry(
                        new UUID(t.getLong("questLineIDHigh"), t.getLong("questLineIDLow")),
                        t,
                        o.has("after") ? o.get("after")
                            .getAsString() : null));
            }
            return b;
        }
    }

    /** The quest ids and line ids this mod owns (the bundle's). */
    public static List<UUID> ownQuestIds() throws Exception {
        List<UUID> ids = new ArrayList<>();
        for (Entry e : readBundle().quests) ids.add(e.id);
        return ids;
    }

    public static List<UUID> ownLineIds() throws Exception {
        List<UUID> ids = new ArrayList<>();
        for (Entry e : readBundle().lines) ids.add(e.id);
        return ids;
    }

    /** The progress NBT of a quest nobody has started (to tell real progress from none). */
    static NBTTagCompound emptyProgress(NBTTagCompound definition) {
        QuestInstance q = new QuestInstance();
        q.readFromNBT(definition);
        return q.writeProgressToNBT(new NBTTagCompound(), null);
    }

    /** A quest's definition as BetterQuesting writes it (no id, no progress), to compare with. */
    static NBTTagCompound canonicalQuest(NBTTagCompound tag) {
        QuestInstance q = new QuestInstance();
        q.readFromNBT(tag);
        return q.writeToNBT(new NBTTagCompound());
    }

    static NBTTagCompound canonicalLine(NBTTagCompound tag) {
        QuestLine l = new QuestLine();
        l.readFromNBT(tag, false);
        return l.writeToNBT(new NBTTagCompound());
    }

    /**
     * Same properties and the same entries (quest, position, size), whatever order the entries are listed in (a line
     * keeps them in a map, so its NBT order isn't fixed).
     */
    static boolean sameLine(NBTTagCompound a, NBTTagCompound b) {
        if (!a.getCompoundTag("properties")
            .equals(b.getCompoundTag("properties"))) return false;
        return entries(a).equals(entries(b));
    }

    private static java.util.Map<String, NBTTagCompound> entries(NBTTagCompound line) {
        java.util.Map<String, NBTTagCompound> m = new java.util.HashMap<>();
        NBTTagList list = line.getTagList("quests", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound e = list.getCompoundTagAt(i);
            m.put(e.getLong("questIDHigh") + ":" + e.getLong("questIDLow"), e);
        }
        return m;
    }

    /**
     * Adds or updates the bundle's quests and line where they differ; {@code dryRun} only counts. Runs on the server
     * thread. Never throws: a problem is logged and kept in the result.
     */
    public static synchronized Result install(String why, boolean dryRun) {
        Result r = new Result(why, dryRun);
        try {
            Bundle b = readBundle();
            r.version = b.version;
            QuestDatabase qdb = QuestDatabase.INSTANCE;
            QuestLineDatabase ldb = QuestLineDatabase.INSTANCE;
            List<Entry> add = new ArrayList<>(), update = new ArrayList<>(), addLines = new ArrayList<>(),
                updateLines = new ArrayList<>();
            for (Entry e : b.quests) {
                IQuest have = qdb.get(e.id);
                if (have == null) add.add(e);
                else if (!have.writeToNBT(new NBTTagCompound())
                    .equals(canonicalQuest(e.tag))) update.add(e);
                else r.unchanged++;
            }
            for (Entry e : b.lines) {
                IQuestLine have = ldb.get(e.id);
                if (have == null) addLines.add(e);
                else if (!sameLine(have.writeToNBT(new NBTTagCompound()), canonicalLine(e.tag))) updateLines.add(e);
            }
            r.added = add.size();
            r.updated = update.size();
            r.linesAdded = addLines.size();
            r.linesUpdated = updateLines.size();
            // quests of ours still there whose progress a reload emptied, while we kept it
            List<UUID> restore = new ArrayList<>();
            for (Entry e : b.quests) {
                IQuest have = qdb.get(e.id);
                if (have == null || !STASH.containsKey(e.id)) continue;
                NBTTagCompound now = have.writeProgressToNBT(new NBTTagCompound(), null);
                if (now.hasNoTags() || now.equals(emptyProgress(e.tag))) restore.add(e.id);
            }
            r.restorable = restore.size();
            r.lessons = TweaksConfig.questsPackLessons ? lessons(true) : 0;
            if (dryRun) return finish(r);
            if (!r.changed()) {
                STASH.clear(); // nothing was taken out: the kept progress isn't needed
                return finish(r);
            }

            r.backup = backup();
            for (Entry e : add) {
                IQuest q = qdb.createNew(e.id);
                q.readFromNBT(e.tag);
                NBTTagCompound kept = STASH.remove(e.id); // a pack update took it out: its progress comes back
                if (kept != null) {
                    q.readProgressFromNBT(kept, false);
                    r.progressRestored++;
                }
            }
            for (Entry e : update) {
                // the definition changes, every player's progress stays
                IQuest q = qdb.get(e.id);
                NBTTagCompound progress = q.writeProgressToNBT(new NBTTagCompound(), null);
                q.readFromNBT(e.tag);
                q.readProgressFromNBT(progress, false);
            }
            for (Entry e : updateLines) ldb.get(e.id)
                .readFromNBT(e.tag, false);
            for (Entry e : addLines) {
                IQuestLine l = ldb.createNew(e.id);
                l.readFromNBT(e.tag, false);
                int after = e.after == null ? -1 : orderOf(e.after);
                if (after >= 0) ldb.setOrderIndex(e.id, after + 1);
                else if (e.after != null) r.notes.add("line \"" + e.after + "\" not found: ours goes last");
            }
            for (UUID id : restore) {
                qdb.get(id)
                    .readProgressFromNBT(STASH.get(id), false);
                r.progressRestored++;
            }
            if (TweaksConfig.questsPackLessons) lessons(false);
            STASH.clear(); // what wasn't given back stays where it is: nothing to bring back later
            SaveLoadHandler.INSTANCE.markDirty();
            MinecraftServer server = MinecraftServer.getServer();
            if (server != null && server.getCurrentPlayerCount() > 0) {
                NetQuestSync.quickSync(null, true, true);
                NetChapterSync.sendSync(null, null);
            }
        } catch (Throwable t) {
            r.error = t.toString();
            ValierTweaks.LOG.error("Valier Logistics quests: install failed", t);
        }
        return finish(r);
    }

    static final String LESSONS = "/assets/valiertweaks/quests/packlessons.json";

    /**
     * Puts our steps under the pack's own text of the quests listed in {@link #LESSONS}: once, and only where the quest still asks for
     * that machine. What the pack wrote stays as it is, and so does everybody's progress. Gives how many differ.
     */
    static int lessons(boolean dryRun) throws Exception {
        if (!com.valier.tweaks.machine.MachineProfile.gregTech()) return 0;
        int n = 0;
        try (InputStream in = QuestInstaller.class.getResourceAsStream(LESSONS)) {
            for (JsonElement e : new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                IQuest q = QuestDatabase.INSTANCE.get(UUID.fromString(o.get("quest").getAsString()));
                if (q == null || !asks(q, o.get("damage").getAsInt())) continue;
                String was = q.getProperty(NativeProps.DESC), mark = "\n\n" + o.get("mark").getAsString();
                if (was == null) continue;
                int at = was.indexOf(mark);
                String now = (at < 0 ? was : was.substring(0, at)) + mark + "\n" + o.get("text").getAsString();
                if (now.equals(was)) continue;
                n++;
                if (!dryRun) q.setProperty(NativeProps.DESC, now);
            }
        }
        return n;
    }

    /** Does one of its tasks ask for this machine of GregTech's? */
    private static boolean asks(IQuest q, int damage) {
        NBTTagList tasks = q.writeToNBT(new NBTTagCompound()).getTagList("tasks", 10);
        for (int i = 0; i < tasks.tagCount(); i++) {
            NBTTagList items = tasks.getCompoundTagAt(i).getTagList("requiredItems", 10);
            for (int k = 0; k < items.tagCount(); k++) {
                NBTTagCompound s = items.getCompoundTagAt(k);
                if (s.getString("id").equals("gregtech:gt.blockmachines") && s.getInteger("Damage") == damage) return true;
            }
        }
        return false;
    }

    private static Result finish(Result r) {
        last = r;
        ValierTweaks.LOG.info(r.summary());
        for (String n : r.notes) ValierTweaks.LOG.info("Valier Logistics quests: {}", n);
        return r;
    }

    /** Order index of the line with this name, or -1. */
    static int orderOf(String name) {
        for (Map.Entry<UUID, IQuestLine> e : QuestLineDatabase.INSTANCE.getOrderedEntries()) {
            String n = e.getValue()
                .getProperty(NativeProps.NAME);
            if (name.equals(n)) return QuestLineDatabase.INSTANCE.getOrderIndex(e.getKey());
        }
        return -1;
    }

    /**
     * Writes the whole quest database as it is in memory (quests and lines, BetterQuesting's own JSON form) to
     * {@code <world>/betterquesting/backup/valiertweaks-<time>/QuestDatabase.json}; returns that folder's path.
     */
    static String backup() throws Exception {
        File world = DimensionManager.getCurrentSaveRootDirectory();
        if (world == null) throw new IllegalStateException("no world folder for the backup");
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS").format(new Date());
        File dir = new File(world, "betterquesting/backup/valiertweaks-" + stamp);
        if (!dir.mkdirs() && !dir.isDirectory()) throw new IllegalStateException("can't make " + dir);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("questDatabase", QuestDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));
        root.setTag("questLines", QuestLineDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));
        JsonObject json = NBTConverter.NBTtoJSON_Compound(root, new JsonObject(), true);
        Gson gson = new GsonBuilder().setPrettyPrinting()
            .create();
        File out = new File(dir, "QuestDatabase.json");
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(out.toPath()), StandardCharsets.UTF_8)) {
            gson.toJson(json, w);
        }
        prune(dir.getParentFile());
        return dir.getPath();
    }

    /** Deletes our own backups past the newest {@link #KEEP_BACKUPS} (folders named valiertweaks-*, nothing else). */
    static void prune(File backups) {
        File[] ours = backups.listFiles(
            f -> f.isDirectory() && f.getName()
                .startsWith("valiertweaks-"));
        if (ours == null || ours.length <= KEEP_BACKUPS) return;
        java.util.Arrays.sort(ours, java.util.Comparator.comparing(File::getName)); // the names sort by time
        for (int i = 0; i < ours.length - KEEP_BACKUPS; i++) {
            File[] files = ours[i].listFiles();
            if (files != null) for (File f : files) f.delete();
            ours[i].delete();
        }
    }
}
