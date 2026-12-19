package com.valier.tweaks.space;

import static com.valier.tweaks.SelfTest.check;
import static com.valier.tweaks.SelfTest.log;

import java.io.File;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

import com.kentington.thaumichorizons.common.ThaumicHorizons;
import com.kentington.thaumichorizons.common.lib.EntityInfusionProperties;
import com.kentington.thaumichorizons.common.lib.SelfInfusionRecipe;
import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.space.SpaceInfusions.Line;

import cpw.mods.fml.common.Loader;
import galaxyspace.core.handler.GSEventHandler;
import galaxyspace.core.handler.api.IHostileBody;
import galaxyspace.core.register.GSItems;
import galaxyspace.core.register.GSPotions;
import micdoodle8.mods.galacticraft.api.event.oxygen.GCCoreOxygenSuffocationEvent;
import micdoodle8.mods.galacticraft.api.galaxies.CelestialBody;
import micdoodle8.mods.galacticraft.api.galaxies.GalaxyRegistry;
import micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerHandler;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategoryList;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.research.ResearchManager;

/**
 * {@code valiertweaks selftest space} (2.7.0): the space infusions on the test server, with a fake player on real
 * planets. Writes the planet bands it found to {@code valier-space-bands.txt} in the server folder.
 */
public final class SpaceSelfTest {

    private FakePlayer p;

    public void run() {
        try {
            go();
        } catch (Throwable t) {
            t.printStackTrace();
            check(false, "space test threw " + t);
        }
        SelfTest.summary();
    }

    private void go() throws Exception {
        check(SpaceInfusions.on(), "space infusions are on (Thaumic Horizons and Galacticraft loaded)");
        if (!SpaceInfusions.on()) return;

        // ---- recipes and research ----
        int ours = 0;
        for (SelfInfusionRecipe r : ThaumicHorizons.selfRecipes) if (r instanceof SpaceInfusionRecipe) ours++;
        check(ours == 8, "8 Vat recipes are in Thaumic Horizons' list (" + ours + ")");
        int standIns = 0;
        for (SpaceInfusionRecipe r : SpaceInfusions.recipes) {
            List<String> parts = new ArrayList<>();
            for (ItemStack s : r.getComponents()) parts.add(s.getDisplayName());
            log("space: " + r.getResearch() + " (ID " + r.getID() + ", instability " + r.getInstability() + "): " + parts + ", "
                + r.getAspects().aspects.entrySet().stream().map(e -> e.getKey().getTag() + " " + e.getValue()).reduce((a, b) -> a + ", " + b).orElse(""));
            for (ItemStack s : r.getComponents()) if (s.getItem() == net.minecraft.init.Items.nether_star && !(r.line == Line.STAR_SKIN && r.tier == 3))
                standIns++;
        }
        check(standIns == 0, "every recipe part was found (stand-ins: " + standIns + ")");
        ResearchCategoryList cat = ResearchCategories.getResearchList("ThaumicHorizons");
        Map<String, String> spots = new HashMap<>();
        int clash = 0, missingParent = 0;
        for (ResearchItem r : cat.research.values()) {
            String old = spots.put(r.displayColumn + "," + r.displayRow, r.key);
            if (old != null && (r.key.startsWith("valier.") || old.startsWith("valier."))) {
                clash++;
                log("space: research " + r.key + " and " + old + " share the spot " + r.displayColumn + "," + r.displayRow);
            }
        }
        for (SpaceInfusionRecipe r : SpaceInfusions.recipes) {
            ResearchItem ri = ResearchCategories.getResearch(r.getResearch());
            check(ri != null, "research " + r.getResearch() + " is in the Thaumonomicon");
            if (ri != null && ri.parents != null) for (String par : ri.parents) if (ResearchCategories.getResearch(par) == null) {
                missingParent++;
                log("space: " + ri.key + "'s parent " + par + " is missing");
            }
        }
        check(clash == 0, "the research has free spots in Thaumic Horizons' tab");
        check(missingParent == 0, "the research's parents exist (Amphibious Breath, the Vat)");

        // ---- planet bands ----
        Map<Integer, String> bands = new TreeMap<>();
        List<CelestialBody> bodies = new ArrayList<>();
        bodies.addAll(GalaxyRegistry.getRegisteredPlanets().values());
        bodies.addAll(GalaxyRegistry.getRegisteredMoons().values());
        bodies.addAll(GalaxyRegistry.getRegisteredSatellites().values());
        int band1 = 0, band2 = 0, band3 = 0;
        for (CelestialBody b : bodies) {
            if (!b.getReachable() || b.getDimensionID() == 0 || !DimensionManager.isDimensionRegistered(b.getDimensionID())) continue;
            int band = SpaceInfusions.bandOfTier(b.getTierRequirement());
            if (band == 1) band1++;
            else if (band == 2) band2++;
            else band3++;
            bands.put(b.getDimensionID(), b.getLocalizedName() + " (" + b.getName() + "): rocket tier " + b.getTierRequirement() + ", band "
                + SpaceInfusions.ROMAN[band]);
        }
        check(band1 > 0 && band2 > 0 && band3 > 0, "planets in all three bands (I " + band1 + ", II " + band2 + ", III " + band3 + ")");

        // ---- the fake player on the Moon (band I) ----
        WorldServer moon = world(28);
        check(SpaceInfusions.band(moon) == 1, "the Moon is band I (" + SpaceInfusions.band(moon) + ")");
        p = FakePlayerFactory.get(moon, new GameProfile(UUID.fromString("00000000-0000-4000-8000-00000000a1b2"), "SpaceInfusionTester"));
        if (p.playerNetServerHandler == null) // potion effects and Galacticraft's packets go to a handler with no connection
            new net.minecraft.network.NetHandlerPlayServer(net.minecraft.server.MinecraftServer.getServer(), new net.minecraft.network.NetworkManager(false), p);
        place(moon);
        EntityInfusionProperties prop = (EntityInfusionProperties) p.getExtendedProperties(EntityInfusionProperties.EXT_PROP_NAME);
        check(prop != null, "the player has Thaumic Horizons' infusion data");
        prop.resetPlayerInfusions();

        check(!suffocates(false), "without Void Lungs, Galacticraft's suffocation goes ahead on the Moon");
        prop.addPlayerInfusion(Line.VOID_LUNGS.id(1));
        check(suffocates(true), "with Void Lungs I, suffocation is called off on the Moon");

        // ---- tier limits on a band II and band III world ----
        WorldServer w2 = worldOfBand(2), w3 = worldOfBand(3);
        check(w2 != null && w3 != null, "a band II and a band III world load (" + name(w2) + ", " + name(w3) + ")");
        if (w2 != null && w3 != null) {
            place(w2);
            check(!suffocates(false), "Void Lungs I does not help on " + name(w2) + " (band II)");
            prop.addPlayerInfusion(Line.VOID_LUNGS.id(2));
            check(suffocates(true), "Void Lungs II does on " + name(w2));
            check(SpaceInfusions.level(p, Line.VOID_LUNGS) == 2 && count(prop, Line.VOID_LUNGS) == 1,
                "Void Lungs II took Void Lungs I's slot (" + Arrays.toString(prop.playerInfusions) + ")");
            place(w3);
            check(!suffocates(false), "Void Lungs II does not help on " + name(w3) + " (band III)");
            prop.addPlayerInfusion(Line.VOID_LUNGS.id(3));
            check(suffocates(true), "Void Lungs III does on " + name(w3));
            place(moon);
            check(suffocates(true), "Void Lungs III still does on the Moon (band I)");
        }

        // ---- thermal ----
        WorldServer hot = thermalWorld();
        check(hot != null, "a world with heat or cold loads (" + name(hot) + ", band " + SpaceInfusions.band(hot) + ")");
        if (hot != null) {
            place(hot);
            int need = SpaceInfusions.band(hot);
            int base = thermalAfter();
            check(base != 0, "without Thermal Hide or padding, the thermal level moves on " + name(hot) + " (to " + base + ")");
            for (int t = 1; t <= need; t++) prop.addPlayerInfusion(Line.THERMAL_HIDE.id(t));
            check(thermalAfter() == 0, "with Thermal Hide " + SpaceInfusions.ROMAN[need] + ", the thermal level stays normal on " + name(hot));
            clear(prop, Line.THERMAL_HIDE);
        }

        // ---- GalaxySpace pressure and radiation ----
        if (Loader.isModLoaded("GalaxySpace")) {
            WorldServer pres = hostile(true, false), rad = hostile(false, true);
            check(pres != null, "a world with high pressure loads (" + name(pres) + ")");
            check(rad != null, "a world with solar radiation loads (" + name(rad) + ")");
            if (pres != null) {
                place(pres);
                check(gsHarm(Potion.blindness), "without Star Skin or a suit, " + name(pres) + "'s pressure blinds the player");
                p.setCurrentItemOrArmor(4, new ItemStack(GSItems.SpacesuitHelmet));
                p.setCurrentItemOrArmor(3, new ItemStack(GSItems.SpacesuitPlate));
                p.setCurrentItemOrArmor(2, new ItemStack(GSItems.SpacesuitLeg));
                p.setCurrentItemOrArmor(1, new ItemStack(GSItems.SpacesuitBoots));
                check(!gsHarm(Potion.blindness), "a GalaxySpace space suit alone still stops the pressure");
                for (int i = 1; i <= 4; i++) p.setCurrentItemOrArmor(i, null);
                int need = Math.max(2, SpaceInfusions.band(pres));
                for (int t = 2; t <= need; t++) prop.addPlayerInfusion(Line.STAR_SKIN.id(t));
                check(!gsHarm(Potion.blindness), "with Star Skin " + SpaceInfusions.ROMAN[need] + ", the pressure does not blind the player");
                clear(prop, Line.STAR_SKIN);
            }
            if (rad != null) {
                place(rad);
                check(gsHarm(GSPotions.radiation), "without Star Skin III or padding, " + name(rad) + "'s radiation reaches the player");
                prop.addPlayerInfusion(Line.STAR_SKIN.id(2));
                check(gsHarm(GSPotions.radiation), "Star Skin II does not stop radiation");
                prop.addPlayerInfusion(Line.STAR_SKIN.id(3));
                check(!gsHarm(GSPotions.radiation), "Star Skin III stops radiation on " + name(rad));
                clear(prop, Line.STAR_SKIN);
            }
        }

        // ---- the Vat recipes need the research and the tier below ----
        place(moon);
        prop.resetPlayerInfusions();
        SpaceInfusionRecipe vl1 = find(Line.VOID_LUNGS, 1), vl2 = find(Line.VOID_LUNGS, 2);
        check(ThaumicHorizons.getSelfInfusion(parts(vl1), p) == null, "without the research, the Vat refuses Void Lungs I");
        ResearchManager.completeResearchUnsaved(p.getCommandSenderName(), vl1.getResearch());
        ResearchManager.completeResearchUnsaved(p.getCommandSenderName(), vl2.getResearch());
        check(ThaumicHorizons.getSelfInfusion(parts(vl1), p) == vl1, "with it, the Vat takes Void Lungs I");
        check(ThaumicHorizons.getSelfInfusion(parts(vl2), p) == null, "Void Lungs II needs Void Lungs I first");
        prop.addPlayerInfusion(vl1.getID());
        check(ThaumicHorizons.getSelfInfusion(parts(vl1), p) == null, "Void Lungs I is not made twice");
        check(ThaumicHorizons.getSelfInfusion(parts(vl2), p) == vl2, "with Void Lungs I, the Vat takes Void Lungs II");

        // ---- death: as Thaumic Horizons' own self-infusions ----
        prop.addPlayerInfusion(Line.THERMAL_HIDE.id(1));
        prop.addPlayerInfusion(7); // Thaumic Horizons' Amphibious Breath
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(p, DamageSource.generic));
        boolean ownGone = !prop.hasPlayerInfusion(7), oursGone = SpaceInfusions.level(p, Line.VOID_LUNGS) == 0
            && SpaceInfusions.level(p, Line.THERMAL_HIDE) == 0;
        log("space: after death, Thaumic Horizons' own self-infusion is " + (ownGone ? "lost" : "kept") + ", ours are "
            + (oursGone ? "lost" : "kept"));
        check(ownGone == oursGone, "on death, space infusions go the way Thaumic Horizons' own do (" + (ownGone ? "lost" : "kept") + ")");
        prop.resetPlayerInfusions();

        // ---- cost ----
        prop.addPlayerInfusion(1);
        prop.addPlayerInfusion(Line.VOID_LUNGS.id(1));
        long t0 = System.nanoTime();
        int n = 0;
        for (int i = 0; i < 1_000_000; i++) if (SpaceInfusions.breathes(p)) n++;
        double ns = (System.nanoTime() - t0) / 1e6;
        check(n == 1_000_000 && ns < 1000, String.format("a check costs %.0f ns", ns));
        prop.resetPlayerInfusions();

        File f = new File(DimensionManager.getCurrentSaveRootDirectory().getAbsoluteFile().getParentFile(), "valier-space-bands.txt");
        try (PrintWriter pw = new PrintWriter(f, "UTF-8")) {
            for (Map.Entry<Integer, String> e : bands.entrySet()) pw.println("DIM" + e.getKey() + " " + e.getValue() + hazards(e.getKey()));
        }
        log("space: bands written to " + f);
    }

    // ---- helpers ----

    private static WorldServer world(int dim) {
        if (DimensionManager.getWorld(dim) == null) DimensionManager.initDimension(dim);
        return DimensionManager.getWorld(dim);
    }

    private static String name(WorldServer w) {
        if (w == null) return "none";
        CelestialBody b = ((IGalacticraftWorldProvider) w.provider).getCelestialBody();
        return (b == null ? w.provider.getDimensionName() : b.getLocalizedName()) + " (DIM" + w.provider.dimensionId + ")";
    }

    private List<CelestialBody> bodies() {
        List<CelestialBody> l = new ArrayList<>();
        l.addAll(GalaxyRegistry.getRegisteredPlanets().values());
        l.addAll(GalaxyRegistry.getRegisteredMoons().values());
        l.sort((a, b) -> a.getTierRequirement() - b.getTierRequirement());
        return l;
    }

    private WorldServer worldOfBand(int band) {
        for (CelestialBody b : bodies()) {
            if (!b.getReachable() || SpaceInfusions.bandOfTier(b.getTierRequirement()) != band || !DimensionManager.isDimensionRegistered(b.getDimensionID()))
                continue;
            WorldServer w = load(b.getDimensionID());
            if (w != null && SpaceInfusions.band(w) == band && !((IGalacticraftWorldProvider) w.provider).hasBreathableAtmosphere()) return w;
        }
        return null;
    }

    private WorldServer thermalWorld() {
        for (CelestialBody b : bodies()) {
            if (!b.getReachable() || !DimensionManager.isDimensionRegistered(b.getDimensionID())) continue;
            WorldServer w = load(b.getDimensionID());
            if (w != null && Math.abs(((IGalacticraftWorldProvider) w.provider).getThermalLevelModifier()) >= 1) return w;
        }
        return null;
    }

    private WorldServer hostile(boolean pressure, boolean radiation) {
        for (CelestialBody b : bodies()) {
            if (!b.getReachable() || !DimensionManager.isDimensionRegistered(b.getDimensionID())) continue;
            WorldServer w = load(b.getDimensionID());
            if (w == null || !(w.provider instanceof IHostileBody)) continue;
            IHostileBody h = (IHostileBody) w.provider;
            if (pressure && h.AtmosphericPressure() > 20 || radiation && h.SolarRadiation()) return w;
        }
        return null;
    }

    private static WorldServer load(int dim) {
        if (dim == 0) return null;
        try {
            WorldServer w = world(dim);
            return w != null && w.provider instanceof IGalacticraftWorldProvider ? w : null;
        } catch (Throwable t) {
            log("space: DIM" + dim + " did not load: " + t);
            return null;
        }
    }

    private static String hazards(int dim) {
        WorldServer w = DimensionManager.getWorld(dim);
        if (w == null || !(w.provider instanceof IGalacticraftWorldProvider)) return "";
        IGalacticraftWorldProvider g = (IGalacticraftWorldProvider) w.provider;
        String s = "; air " + (g.hasBreathableAtmosphere() ? "yes" : "no") + ", thermal " + g.getThermalLevelModifier();
        if (Loader.isModLoaded("GalaxySpace") && w.provider instanceof IHostileBody)
            s += ", pressure " + ((IHostileBody) w.provider).AtmosphericPressure() + ", radiation " + ((IHostileBody) w.provider).SolarRadiation();
        return s;
    }

    private void place(WorldServer w) {
        p.worldObj = w;
        p.dimension = w.provider.dimensionId;
        p.setPosition(8.5, 120, 8.5);
        p.capabilities.isCreativeMode = false;
        p.clearActivePotions();
    }

    /** Posts Galacticraft's suffocation event; true if it was called off. */
    private boolean suffocates(boolean ignored) {
        GCCoreOxygenSuffocationEvent e = new GCCoreOxygenSuffocationEvent.Pre(p);
        MinecraftForge.EVENT_BUS.post(e);
        return e.isCanceled();
    }

    /** Galacticraft's thermal check, 400 ticks, from a thermal level of 0; the level after. */
    private int thermalAfter() throws Exception {
        GCPlayerStats stats = GCPlayerStats.get(p);
        stats.thermalLevel = 0;
        Method m = GCPlayerHandler.class.getDeclaredMethod("checkThermalStatus", EntityPlayerMP.class, GCPlayerStats.class);
        m.setAccessible(true);
        GCPlayerHandler h = new GCPlayerHandler();
        for (int i = 0; i < 400; i++) {
            p.ticksExisted = i + 1;
            try {
                m.invoke(h, p, stats);
            } catch (java.lang.reflect.InvocationTargetException e) {
                // the thermal level packet cannot reach a fake player; the level was set before it was sent
            }
        }
        return stats.thermalLevel;
    }

    /** GalaxySpace's player update once (at a radiation tick); whether the player now has the effect. */
    private boolean gsHarm(Potion effect) {
        p.clearActivePotions();
        p.ticksExisted = 40;
        new GSEventHandler().onEntityUpdate(new LivingEvent.LivingUpdateEvent(p));
        return p.isPotionActive(effect);
    }

    private static int count(EntityInfusionProperties prop, Line line) {
        int c = 0;
        for (int id : prop.playerInfusions) if (line.tierOf(id) > 0) c++;
        return c;
    }

    private static void clear(EntityInfusionProperties prop, Line line) {
        for (int i = 0; i < prop.playerInfusions.length; i++) if (line.tierOf(prop.playerInfusions[i]) > 0) prop.playerInfusions[i] = 0;
    }

    private static SpaceInfusionRecipe find(Line line, int tier) {
        for (SpaceInfusionRecipe r : SpaceInfusions.recipes) if (r.line == line && r.tier == tier) return r;
        return null;
    }

    private static ArrayList<ItemStack> parts(SpaceInfusionRecipe r) {
        ArrayList<ItemStack> l = new ArrayList<>();
        for (ItemStack s : r.getComponents()) {
            ItemStack c = s.copy();
            if (c.getItemDamage() == 32767) c.setItemDamage(0);
            l.add(c);
        }
        return l;
    }

    static {
        Thaumcraft.class.getName(); // Thaumcraft's research manager is used above
    }
}
