package com.valier.tweaks.quests;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.valier.tweaks.SelfTest;

import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;

/** The quests of a server without GregTech, for {@code selftest standalone}; only loaded with BetterQuesting. */
public final class StandaloneQuestTest {

    static final UUID FAKE = UUID.nameUUIDFromBytes("ValierSteamworksQuestTest".getBytes());

    private StandaloneQuestTest() {}

    /** {@code after}: after a restart; the first run left a player's progress on the first quest. */
    public static void run(boolean after) throws Exception {
        List<UUID> ours = QuestInstaller.ownQuestIds(), lines = QuestInstaller.ownLineIds();
        if (QuestInstaller.last == null && QuestAutoInstall.INSTANCE.pending() != null) QuestAutoInstall.INSTANCE.runPending();
        QuestInstaller.Result r = QuestInstaller.last;
        SelfTest.check(r != null && r.error == null && (after ? !r.changed() && r.unchanged == 7 : true),
            "quests: " + (after ? "nothing is installed a second time" : "they installed by themselves") + " (" + (r == null ? "no run" : r.summary()) + ")");
        int named = 0, inLines = 0;
        for (UUID id : QuestLineDatabase.INSTANCE.keySet()) if ("Valier Steamworks".equals(QuestLineDatabase.INSTANCE.get(id)
            .getProperty(NativeProps.NAME))) {
                named++;
                inLines += QuestLineDatabase.INSTANCE.get(id)
                    .size();
            }
        int valier = 0;
        for (UUID id : QuestDatabase.INSTANCE.keySet()) if (ours.contains(id)) valier++;
        SelfTest.check(ours.size() == 7 && lines.size() == 1 && valier == 7 && named == 1 && inLines == 7,
            "quests: 7 quests in one line, once (" + valier + " quests, " + named + " lines with " + inLines + "; " + QuestDatabase.INSTANCE.size() + " quests in all)");
        List<String> gt = new ArrayList<>();
        try (java.io.InputStream in = QuestInstaller.class.getResourceAsStream(QuestInstaller.BUNDLE)) {
            com.google.gson.JsonObject root = new com.google.gson.JsonParser().parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject();
            for (com.google.gson.JsonElement e : root.getAsJsonArray("quests")) {
                UUID id = new UUID(e.getAsJsonObject()
                    .get("questIDHigh:4")
                    .getAsLong(),
                    e.getAsJsonObject()
                        .get("questIDLow:4")
                        .getAsLong());
                if (QuestDatabase.INSTANCE.get(id) != null) gt.add(id.toString());
            }
        }
        SelfTest.check(gt.isEmpty(), "quests: none of the quests that need GregTech is here (" + gt.size() + ")");
        String order = "";
        for (int i = 0; i < ours.size(); i++) {
            IQuest q = QuestDatabase.INSTANCE.get(ours.get(i));
            boolean ok = i == 0 ? q.getRequirements()
                .isEmpty()
                : q.getRequirements()
                    .size() == 1
                    && q.getRequirements()
                        .contains(ours.get(i - 1));
            if (!ok) order += q.getProperty(NativeProps.NAME) + "; ";
        }
        SelfTest.check(order.isEmpty(), "quests: each opens the next (" + order + ")");
        IQuest first = QuestDatabase.INSTANCE.get(ours.get(0));
        if (after) SelfTest.check(first.isComplete(FAKE), "quests: a player's progress is there after the restart");
        else {
            first.setComplete(FAKE, 5L);
            QuestInstaller.Result again = QuestInstaller.install("self-test: a second run", false);
            betterquesting.handlers.SaveLoadHandler.INSTANCE.markDirty();
            SelfTest.check(!again.changed() && first.isComplete(FAKE), "quests: a second install changes nothing and keeps progress (" + again.summary() + ")");
        }
    }
}
