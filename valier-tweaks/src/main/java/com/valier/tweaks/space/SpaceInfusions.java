package com.valier.tweaks.space;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import com.kentington.thaumichorizons.common.ThaumicHorizons;
import com.kentington.thaumichorizons.common.lib.EntityInfusionProperties;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.registry.GameRegistry;
import micdoodle8.mods.galacticraft.api.galaxies.CelestialBody;
import micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

/**
 * Space infusions (2.7.0): three Thaumic Horizons self-infusions, made in its Vat, that protect on planets alongside
 * suits. <b>Void Lungs</b> stops suffocation, <b>Thermal Hide</b> stops heat and cold (as Galacticraft's padding, and as
 * GalaxySpace's tier-2 padding from tier II), <b>Star Skin</b> stops GalaxySpace's pressure (from tier II) and radiation
 * (tier III). Each tier covers the planets of its band and below: band I is rocket tier 1 to 3, II is 4 to 6, III is 7
 * and up ({@link #band}).
 * <p>
 * They are Thaumic Horizons self-infusion IDs ({@code spaceInfusionIdBase} + 1 to + 9) in its own player data, so they
 * sync, save and are lost on death (and kept by a Soul Beacon) exactly as its own are. A higher tier needs the one below
 * it and takes its place. The checks are one scan of the player's twelve infusion slots, inside checks Galacticraft and
 * GalaxySpace already make; no new ticks.
 */
public final class SpaceInfusions {

    /** The three lines; a tier's ID is base + first + tier. */
    public enum Line {

        VOID_LUNGS("voidLungs", 0, 1),
        THERMAL_HIDE("thermalHide", 3, 1),
        STAR_SKIN("starSkin", 6, 2);

        public final String key;
        final int first;
        /** The lowest tier there is (Star Skin starts at II). */
        public final int minTier;

        Line(String key, int first, int minTier) {
            this.key = key;
            this.first = first;
            this.minTier = minTier;
        }

        public int id(int tier) {
            return TweaksConfig.spaceInfusionIdBase + first + tier;
        }

        /** The tier of this line an infusion ID is, or 0. */
        public int tierOf(int id) {
            int t = id - TweaksConfig.spaceInfusionIdBase - first;
            return t >= minTier && t <= 3 ? t : 0;
        }

        public String research(int tier) {
            return "valier." + key + tier;
        }
    }

    public static final String[] ROMAN = { "", "I", "II", "III" };
    private static final Map<Integer, Integer> bandOverride = new HashMap<>();
    private static boolean on;
    /** The recipes made, for the self-test. */
    public static final List<SpaceInfusionRecipe> recipes = new ArrayList<>();

    private SpaceInfusions() {}

    public static boolean on() {
        return on;
    }

    // ---- who is protected ----

    /** The player's highest tier of a line (0: none). On the server, lower tiers and repeats of it are cleared. */
    public static int level(EntityPlayer p, Line line) {
        if (!on || p == null) return 0;
        Object o = p.getExtendedProperties(EntityInfusionProperties.EXT_PROP_NAME);
        if (!(o instanceof EntityInfusionProperties)) return 0;
        int[] inf = ((EntityInfusionProperties) o).playerInfusions;
        if (inf == null) return 0;
        int best = 0, count = 0;
        for (int id : inf) {
            int t = line.tierOf(id);
            if (t > 0) {
                count++;
                best = Math.max(best, t);
            }
        }
        if (count > 1 && !p.worldObj.isRemote) {
            boolean kept = false;
            for (int i = 0; i < inf.length; i++) {
                int t = line.tierOf(inf[i]);
                if (t == 0) continue;
                if (t == best && !kept) kept = true;
                else inf[i] = 0;
            }
        }
        return best;
    }

    /**
     * The world's band: 0 for a world without space hazards (not Galacticraft's), else 1 to 3 by its rocket tier or
     * {@code spaceBands}.
     */
    public static int band(World w) {
        if (w == null || !(w.provider instanceof IGalacticraftWorldProvider)) return 0;
        Integer o = bandOverride.get(w.provider.dimensionId);
        if (o != null) return o;
        CelestialBody body = ((IGalacticraftWorldProvider) w.provider).getCelestialBody();
        return bandOfTier(body == null ? 0 : body.getTierRequirement());
    }

    public static int bandOfTier(int tier) {
        return tier <= 3 ? 1 : tier <= 6 ? 2 : 3;
    }

    /** Void Lungs covers breathing here. */
    public static boolean breathes(EntityPlayer p) {
        int b = band(p.worldObj);
        return b > 0 && level(p, Line.VOID_LUNGS) >= b;
    }

    /** Thermal Hide covers heat and cold here, as Galacticraft's padding. */
    public static boolean thermal(EntityPlayer p) {
        int b = band(p.worldObj);
        return b > 0 && level(p, Line.THERMAL_HIDE) >= b;
    }

    /** Thermal Hide counts as GalaxySpace's tier-2 padding (tier II and up, and the world's band). */
    public static boolean thermalTier2(EntityPlayer p) {
        int b = band(p.worldObj);
        return b > 0 && level(p, Line.THERMAL_HIDE) >= Math.max(2, b);
    }

    /** Star Skin covers GalaxySpace's atmospheric pressure (tier II and up, and the world's band). */
    public static boolean pressure(EntityPlayer p) {
        int b = band(p.worldObj);
        return b > 0 && level(p, Line.STAR_SKIN) >= Math.max(2, b);
    }

    /** Star Skin III covers GalaxySpace's solar radiation. */
    public static boolean radiation(EntityPlayer p) {
        return band(p.worldObj) > 0 && level(p, Line.STAR_SKIN) >= 3;
    }

    // ---- recipes and research (post-init, after Thaumic Horizons) ----

    public static void postInit() {
        if (!TweaksConfig.spaceInfusions) return;
        bandOverride.clear();
        for (String s : TweaksConfig.spaceBands) {
            String[] kv = s.split("=");
            try {
                int b = Integer.parseInt(kv[1].trim());
                if (b >= 1 && b <= 3) bandOverride.put(Integer.parseInt(kv[0].trim()), b);
                else ValierTweaks.LOG.warn("spaceBands: band must be 1 to 3: " + s);
            } catch (RuntimeException e) {
                ValierTweaks.LOG.warn("spaceBands: not \"dimension=band\": " + s);
            }
        }
        ItemStack tankHeavy = item("GalacticraftCore", "item.oxygenTankHeavyFull", 32767), tankSuper = item("GalacticraftCore",
            "item.oxygenTankSuperHeavyFull", 32767), tankUltra = item("GalacticraftCore", "item.oxygenTankUltraHeavyFull", 32767),
            gear = item("GalacticraftCore", "item.oxygenGear", 0), mask = item("GalacticraftCore", "item.oxygenMask", 0);
        ItemStack[] pad1 = new ItemStack[4], pad2 = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            pad1[i] = item("GalacticraftMars", "item.thermalPadding", i);
            pad2[i] = item("GalaxySpace", "item.ThermalPaddingT2", i);
        }
        ItemStack cloth2 = item("GalaxySpace", "item.ThermalClothT2", 32767);
        ItemStack hv = ore("circuitAdvanced"), iv = ore("circuitElite"), zpm = ore("circuitUltimate"), ti = ore("plateTitanium"),
            tungsten = ore("plateTungstenSteel"), naq = ore("plateNaquadahAlloy"), iridium = ore("plateIridium"),
            lead = ore("plateDenseLead"), star = new ItemStack(Items.nether_star);

        recipes.clear();
        add(Line.VOID_LUNGS, 1, 6, new AspectList().add(Aspect.AIR, 64).add(Aspect.VOID, 48).add(Aspect.LIFE, 32).add(Aspect.MAN, 32),
            tankHeavy, hv, mask, tankHeavy, hv, gear);
        add(Line.VOID_LUNGS, 2, 9, new AspectList().add(Aspect.AIR, 128).add(Aspect.VOID, 96).add(Aspect.LIFE, 64).add(Aspect.MAN, 48),
            tankSuper, iv, tungsten, tankSuper, iv, tungsten);
        add(Line.VOID_LUNGS, 3, 12, new AspectList().add(Aspect.AIR, 192).add(Aspect.VOID, 160).add(Aspect.LIFE, 96).add(Aspect.MAN, 64)
            .add(Aspect.ELDRITCH, 32), tankUltra, zpm, naq, tankUltra, zpm, naq);
        add(Line.THERMAL_HIDE, 1, 6, new AspectList().add(Aspect.FIRE, 64).add(Aspect.COLD, 64).add(Aspect.ARMOR, 32).add(Aspect.MAN, 32),
            pad1[0], pad1[1], hv, pad1[2], pad1[3], ti);
        add(Line.THERMAL_HIDE, 2, 9, new AspectList().add(Aspect.FIRE, 128).add(Aspect.COLD, 128).add(Aspect.ARMOR, 64).add(Aspect.MAN, 48),
            pad2[0], pad2[1], iv, pad2[2], pad2[3], tungsten);
        add(Line.THERMAL_HIDE, 3, 12, new AspectList().add(Aspect.FIRE, 192).add(Aspect.COLD, 192).add(Aspect.ARMOR, 96).add(Aspect.MAN, 64)
            .add(Aspect.ELDRITCH, 32), cloth2, iridium, zpm, cloth2, iridium, naq);
        add(Line.STAR_SKIN, 2, 9, new AspectList().add(Aspect.ARMOR, 128).add(Aspect.ORDER, 64).add(Aspect.VOID, 64).add(Aspect.MAN, 48),
            lead, tungsten, iv, lead, tungsten, cloth2);
        add(Line.STAR_SKIN, 3, 12, new AspectList().add(Aspect.ARMOR, 192).add(Aspect.ORDER, 96).add(Aspect.VOID, 96).add(Aspect.ELDRITCH, 64)
            .add(Aspect.MAN, 64), lead, naq, zpm, lead, naq, star);
        on = true;
        ValierTweaks.LOG.info("Space infusions: " + recipes.size() + " Vat recipes and research, IDs " + Line.VOID_LUNGS.id(1) + " to "
            + Line.STAR_SKIN.id(3));
    }

    /** Research column and row per line and tier, in Thaumic Horizons' tab, right of its self-infusions (column 19). */
    private static final int[][] SPOT = { { 21, 22, 23 }, { 0, 1, 2 } };

    private static void add(Line line, int tier, int instability, AspectList aspects, ItemStack... parts) {
        for (int i = 0; i < parts.length; i++) if (parts[i] == null) {
            ValierTweaks.LOG.warn("Space infusions: " + line.key + " " + ROMAN[tier] + " part " + i + " is missing; a nether star stands in");
            parts[i] = new ItemStack(Items.nether_star);
        }
        String key = line.research(tier);
        SpaceInfusionRecipe recipe = new SpaceInfusionRecipe(key, instability, aspects, parts, line.id(tier), line, tier);
        ThaumicHorizons.selfRecipes.add(recipe);
        recipes.add(recipe);

        AspectList cost = new AspectList().add(Aspect.MAN, 3 * tier).add(Aspect.VOID, 2 * tier).add(Aspect.EXCHANGE, 2 * tier)
            .add(line == Line.VOID_LUNGS ? Aspect.AIR : line == Line.THERMAL_HIDE ? Aspect.FIRE : Aspect.ARMOR, 3 * tier);
        ResearchItem r = new ResearchItem(key, "ThaumicHorizons", cost, SPOT[0][tier - 1], SPOT[1][line.ordinal()], tier + 1,
            new ResourceLocation(ValierTweaks.MODID, "textures/research/" + line.key + ".png"));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("infName", "selfInfusions.valier." + line.key + tier);
        ItemStack shown = new ItemStack(ThaumicHorizons.itemDummy, 1, 15);
        shown.setTagCompound(tag);
        r.setPages(new ResearchPage("valier." + line.key + tier + ".1"), new ResearchPage(new InfusionRecipe(key, shown, instability,
            aspects, new ItemStack(ThaumicHorizons.itemDummy, 1, 15), parts)));
        if (tier == line.minTier) r.setParents(line == Line.STAR_SKIN ? Line.THERMAL_HIDE.research(1) : "amphibious", "incarnationVat");
        else r.setParents(line.research(tier - 1));
        if (tier >= 2) r.setConcealed();
        ResearchCategories.addResearch(r);
        if (tier >= 2) ThaumcraftApi.addWarpToResearch(key, 2 * (tier - 1));
    }

    private static ItemStack item(String mod, String name, int meta) {
        Item i = GameRegistry.findItem(mod, name);
        return i == null ? null : new ItemStack(i, 1, meta);
    }

    private static ItemStack ore(String name) {
        List<ItemStack> l = OreDictionary.getOres(name);
        return l.isEmpty() ? null : l.get(0).copy();
    }
}
