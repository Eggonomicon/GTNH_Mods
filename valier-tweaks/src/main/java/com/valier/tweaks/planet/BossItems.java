package com.valier.tweaks.planet;

import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.10.0: band I's boss items (2.11.0: and band II's: diamond-tier gear). Each rare boss drops one unique item only it drops (iron-tier armour and weapons, or a
 * bauble with one small effect, never better than the GT or magic gear of its tier), a trophy that is also a craft
 * material, and band loot; each dungeon guardian drops the key of its own treasure. Every effect runs on an event
 * (hurt, attack, fall, place, harvest, an arrow joining the world) or checks only the wearer's own state, never an area.
 */
public final class BossItems {

    // the charms (boss_charm metas; BossSpec.unique codes 0 to 99)
    public static final int SALT_WARD = 0, LANTERN = 1, PENDANT = 2, HEARTWOOD_CHARM = 3, DRIFT_BELT = 4,
        // 2.11.0: band II's
        ASH_VEIL = 5, MIRROR_AMULET = 6, DEEP_PEARL = 7, KRAKENS_GRIP = 8, FROSTHEART_CHARM = 9, SHAMBLERS_CENSER = 10, CLIFF_GAUNTLETS = 11,
        STALKERS_EYE = 12,
        // 2.12.0: band III's
        HEARTGLASS_LENS = 13, SHELL_CHARM = 14, PHOENIX_FEATHER = 15, GLARE_CLOAK = 16, ABYSS_LANTERN = 17, FOG_CAPE = 18,
        // 2.13.0: Amun-Ra's
        STORM_EYE_AMULET = 19, RIDDLE_STONE = 20, LANTERN_HEART = 21, PALE_PEARL = 22;
    // the gear (BossSpec.unique codes from 100; 2.11.0: were 10 to 13)
    public static final int RIME_BOW = 100, AURORA_CLOAK = 101, WIGHT_HOOD = 102, FLARE_BOOTS = 103,
        BRIMSTONE_MAUL = 104, BASILISK_DAGGER = 105, ACID_FANG = 106, PLUME_SPEAR = 107, DOME_PLATE = 108, CROWN_HELM = 109, GEYSER_BOOTS = 110,
        // 2.12.0: band III's
        BARROW_CROWN = 111, THORNHIDE_PLATE = 112, STORM_BOOTS = 113, SHEPHERDS_CROOK = 114,
        // 2.13.0: Amun-Ra's
        ANTLER_CROWN = 115, SERPENT_BOOTS = 116, TUSK_SPEAR = 117, BARK_VEST = 118, GLASS_PLATE = 119, ICE_HORN = 120;
    /** 2.11.0: a unique that is a trophy (a craft material only that boss drops): T + its meta. */
    public static final int T = 200;
    // the trophies (boss_trophy metas)
    public static final int BRINE_HEART = 0, BALEEN = 1, RIME_ANTLER = 2, AURORA_SCALE = 3, CARAPACE = 4, RUNE_CLOTH = 5, ELDER_HEARTWOOD = 6,
        FLARE_PELT = 7, DRIFT_SCALE = 8,
        // 2.11.0: band II's
        BRIMSTONE_HEART = 9, WRAITH_ASH = 10, BASILISK_EYE = 11, MIRROR_SHARD = 12, DOME_SCUTE = 13, ACID_TOOTH = 14, QUEENS_SEED = 15, PLUME_COIL = 16,
        GLOW_TENDRIL = 17, KRAKEN_BEAK = 18, SLEEPERS_AMBER = 19, DRAKE_FROSTHEART = 20, SHAMBLER_CAP = 21, CROWN_SHARD = 22, CLIFF_CLAW = 23,
        STALKER_EYE = 24, NIGHTROOT_CORE = 25, TITANS_FROST = 26, FALLEN_STAR = 27,
        // 2.12.0: band III's
        BARROW_RUNE = 28, HEARTGLASS_CORE = 29, EGG_SHELL = 30, PRISM_SCALE = 31, SUNFIRE_ASH = 32, FIRETHORN_HIDE = 33, GLARE_LENS = 34,
        LANTERN_SCALE = 35, STORM_FEATHER = 36, FOG_HIDE = 37, SHEPHERD_STONE = 38,
        // 2.13.0: Amun-Ra's
        GOLD_ANTLER = 39, SERPENT_SCALE = 40, HEARTSEED = 41, BASALT_TUSK = 42, LIVING_BARK = 43, STORM_EYE = 44, SPHINX_EYE = 45,
        GLASS_SCALE = 46, LANTERN_STRING = 47;

    static final String[] CHARMS = { "salt_ward", "leviathans_lantern", "lodestone_pendant", "heartwood_charm", "drift_scale_belt",
        "ash_veil", "mirror_amulet", "deep_pearl", "krakens_grip", "frostheart_charm", "shamblers_censer", "cliff_claw_gauntlets", "stalkers_eye",
        "heartglass_lens", "hatchlings_shell_charm", "phoenix_feather", "glare_glass_cloak", "abyss_lantern", "fog_ray_glider_cape",
        "storm_eye_amulet", "sphinxs_riddle_stone", "lantern_heart", "pale_pearl" };
    static final String[] TROPHIES = { "brine_heart", "leviathan_baleen", "rime_antler", "aurora_scale", "lodestone_carapace", "rune_cloth",
        "elder_heartwood", "flare_pelt", "drift_scale",
        "brimstone_heart", "wraith_ash", "basilisk_eye", "mirror_shard", "dome_scute", "acid_wyrm_tooth", "queens_seed", "plume_coil", "glow_tendril",
        "kraken_beak", "sleepers_amber", "drake_frostheart", "shambler_cap", "crown_shard", "cliff_claw", "stalker_eye", "nightroot_core",
        "titans_frost", "fallen_star",
        "barrow_rune", "heartglass_core", "egg_shell_shard", "prism_scale", "sunfire_ash", "firethorn_hide", "glare_lens", "leviathan_lantern_scale",
        "storm_feather", "fog_ray_hide", "shepherd_stone",
        "gold_antler", "serpent_scale", "heartseed", "basalt_tusk", "living_bark", "storm_eye_gem", "sphinx_gold_eye", "wyrm_glass_scale",
        "lantern_string" };
    static final String[] KEYS = { "reliquary_key", "lodestone_vault_key", "barrow_key", "bunker_key", "hollow_vault_key",
        "observatory_key", "storm_temple_key", "lantern_temple_key", "starless_crypt_key", "seam_vault_key", "ember_forge_key", "backward_spire_key",
        // 2.12.0: band III's
        "egg_vault_key", "spindle_key", "ember_hoard_key", "pressure_vault_key", "watchers_hall_key", "refraction_halls_key", "sunken_city_key",
        // 2.13.0: Amun-Ra's
        "archive_beneath_key", "hive_depths_key", "gate_below_key", "drowned_reliquary_key" };

    public static Item charm, trophy, key, rimeBow, auroraCloak, wightHood, flareBoots;
    public static Block saltdelverLamp;
    // 2.11.0: band II's gear and what its craft materials make
    public static Item brimstoneMaul, basiliskDagger, acidFang, plumeSpear, domePlate, crownHelm, geyserBoots, nightrootBow, starCompass;
    public static Block cinderbloomLantern, amberLamp, sleeperStatue, nightrootLantern, starLantern;
    // 2.12.0: band III's gear and what the Prism Scale makes
    public static Item barrowCrown, thornhidePlate, stormBoots, shepherdsCrook;
    public static Block prismLamp, prismGlass;
    // 2.13.0: Amun-Ra's gear and what the Heartseed makes
    public static Item antlerCrown, serpentBoots, tuskSpear, barkVest, glassPlate, iceHorn;
    public static Block starseedLamp;
    static final boolean BAUBLES = Loader.isModLoaded("Baubles") || Loader.isModLoaded("Baubles|Expanded");

    private BossItems() {}

    public static void register(CreativeTabs tab) {
        charm = new ItemCharm().setCreativeTab(tab);
        GameRegistry.registerItem(charm, "boss_charm");
        trophy = new ItemMeta("boss_trophy", TROPHIES).setCreativeTab(tab);
        GameRegistry.registerItem(trophy, "boss_trophy");
        key = new ItemMeta("vault_key", KEYS).setMaxStackSize(1).setCreativeTab(tab);
        GameRegistry.registerItem(key, "vault_key");
        rimeBow = new ItemRimeBow().setCreativeTab(tab);
        GameRegistry.registerItem(rimeBow, "rime_antler_bow");
        auroraCloak = new ItemBossArmor("aurora_scale_cloak", 1).setCreativeTab(tab);
        GameRegistry.registerItem(auroraCloak, "aurora_scale_cloak");
        wightHood = new ItemBossArmor("wights_hood", 0).setCreativeTab(tab);
        GameRegistry.registerItem(wightHood, "wights_hood");
        flareBoots = new ItemBossArmor("flare_pelt_boots", 3).setCreativeTab(tab);
        GameRegistry.registerItem(flareBoots, "flare_pelt_boots");
        saltdelverLamp = new Block(Material.glass) {}.setHardness(0.4F).setLightLevel(1.0F).setStepSound(Block.soundTypeGlass)
            .setBlockName(ValierTweaks.MODID + ".saltdelver_lamp").setBlockTextureName(ValierTweaks.MODID + ":planet/saltdelver_lamp").setCreativeTab(tab);
        GameRegistry.registerBlock(saltdelverLamp, "saltdelver_lamp");
        // the Brine Heart makes the Saltdelver Lamp, a light that never ticks
        GameRegistry.addShapedRecipe(new ItemStack(saltdelverLamp, 4), "GSG", "SHS", "GSG", 'G', PlanetBlocks.glowSalt, 'S', PlanetBlocks.saltBrick, 'H',
            new ItemStack(trophy, 1, BRINE_HEART));
        registerBandTwo(tab);
        registerBandThree(tab);
        registerBandFour(tab);
        VaultBlocks.register(tab);
    }

    /** 2.11.0: band II's gear (diamond-tier, one small effect each) and the blocks its craft materials make. */
    static void registerBandTwo(CreativeTabs tab) {
        brimstoneMaul = sword("brimstone_maul", tab);
        basiliskDagger = sword("basilisk_fang_dagger", tab);
        acidFang = sword("acid_fang", tab);
        plumeSpear = sword("plume_fang_spear", tab);
        domePlate = new ItemBossArmor("dome_scute_plate", 1, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(domePlate, "dome_scute_plate");
        crownHelm = new ItemBossArmor("crown_shard_helm", 0, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(crownHelm, "crown_shard_helm");
        geyserBoots = new ItemBossArmor("geyser_boots", 3, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(geyserBoots, "geyser_boots");
        nightrootBow = new ItemRimeBow("nightroot_bow", 600).setCreativeTab(tab);
        GameRegistry.registerItem(nightrootBow, "nightroot_bow");
        starCompass = new ItemStarCompass().setCreativeTab(tab);
        GameRegistry.registerItem(starCompass, "star_compass");
        cinderbloomLantern = lamp("cinderbloom_lantern", tab, Material.glass, Block.soundTypeGlass);
        amberLamp = lamp("amber_lamp", tab, Material.glass, Block.soundTypeGlass);
        nightrootLantern = lamp("nightroot_lantern", tab, Material.wood, Block.soundTypeWood);
        starLantern = lamp("star_lantern", tab, Material.glass, Block.soundTypeGlass);
        sleeperStatue = new Block(Material.rock) {}.setHardness(1.5F).setResistance(10F).setStepSound(Block.soundTypeStone)
            .setBlockName(ValierTweaks.MODID + ".sleeper_statue").setBlockTextureName(ValierTweaks.MODID + ":planet/sleeper_statue").setCreativeTab(tab);
        GameRegistry.registerBlock(sleeperStatue, "sleeper_statue");
        ItemStack seed = new ItemStack(trophy, 1, QUEENS_SEED), amber = new ItemStack(trophy, 1, SLEEPERS_AMBER), core = new ItemStack(trophy, 1, NIGHTROOT_CORE),
            star = new ItemStack(trophy, 1, FALLEN_STAR);
        // each craft material makes its lights (none of them tick)
        GameRegistry.addShapedRecipe(new ItemStack(cinderbloomLantern, 4), "GCG", "CQC", "GCG", 'G', BandTwoBlocks.fulguriteGlass, 'C', BandTwoBlocks.cinderbloom, 'Q', seed);
        GameRegistry.addShapedRecipe(new ItemStack(amberLamp, 4), "AGA", "GSG", "AGA", 'A', BandTwoBlocks.amberSpire, 'G', net.minecraft.init.Blocks.glass, 'S', amber);
        GameRegistry.addShapedRecipe(new ItemStack(sleeperStatue, 2), " A ", "ASA", "AAA", 'A', BandTwoBlocks.amberSpire, 'S', amber);
        GameRegistry.addShapedRecipe(new ItemStack(nightrootLantern, 4), "NLN", "LCL", "NLN", 'N', BandTwoBlocks.nightroot, 'L', BandTwoBlocks.sapLamp, 'C', core);
        GameRegistry.addShapedRecipe(new ItemStack(nightrootBow), " NS", "C S", " NS", 'N', BandTwoBlocks.nightroot, 'S', net.minecraft.init.Items.string, 'C', core);
        GameRegistry.addShapedRecipe(new ItemStack(starLantern, 4), "GSG", "SFS", "GSG", 'G', net.minecraft.init.Blocks.glass, 'S', BandTwoBlocks.starStone, 'F', star);
        GameRegistry.addShapedRecipe(new ItemStack(starCompass), " S ", "SCS", " F ", 'S', BandTwoBlocks.starStone, 'C', net.minecraft.init.Items.compass, 'F', star);
    }

    /** 2.12.0: band III's gear (diamond-tier, one small effect each) and the Prism Scale's lamp and glass. */
    static void registerBandThree(CreativeTabs tab) {
        barrowCrown = new ItemBossArmor("barrow_crown", 0, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(barrowCrown, "barrow_crown");
        thornhidePlate = new ItemBossArmor("thornhide_plate", 1, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(thornhidePlate, "thornhide_plate");
        stormBoots = new ItemBossArmor("storm_feather_boots", 3, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(stormBoots, "storm_feather_boots");
        shepherdsCrook = sword("shepherds_crook", tab);
        prismLamp = lamp("prism_lamp", tab, Material.glass, Block.soundTypeGlass);
        prismGlass = new net.minecraft.block.BlockGlass(Material.glass, false) {

            @Override
            @SideOnly(Side.CLIENT)
            public int getRenderBlockPass() {
                return 1;
            }
        }.setHardness(0.3F).setStepSound(Block.soundTypeGlass).setBlockName(ValierTweaks.MODID + ".prism_glass")
            .setBlockTextureName(ValierTweaks.MODID + ":planet/prism_glass").setCreativeTab(tab);
        GameRegistry.registerBlock(prismGlass, "prism_glass");
        ItemStack scale = new ItemStack(trophy, 1, PRISM_SCALE);
        GameRegistry.addShapedRecipe(new ItemStack(prismGlass, 8), "GGG", "GSG", "GGG", 'G', net.minecraft.init.Blocks.glass, 'S', scale);
        GameRegistry.addShapedRecipe(new ItemStack(prismLamp, 4), "GCG", "CSC", "GCG", 'G', prismGlass, 'C', BandThreeBlocks.prismCrystal, 'S', scale);
    }

    /** 2.13.0: Amun-Ra's gear (diamond-tier, one small effect each) and the Heartseed's lamp and starseeds. */
    static void registerBandFour(CreativeTabs tab) {
        antlerCrown = new ItemBossArmor("gold_antler_crown", 0, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(antlerCrown, "gold_antler_crown");
        serpentBoots = new ItemBossArmor("serpent_scale_boots", 3, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(serpentBoots, "serpent_scale_boots");
        barkVest = new ItemBossArmor("living_bark_vest", 1, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(barkVest, "living_bark_vest");
        glassPlate = new ItemBossArmor("glass_scale_plate", 1, ItemArmor.ArmorMaterial.DIAMOND).setCreativeTab(tab);
        GameRegistry.registerItem(glassPlate, "glass_scale_plate");
        tuskSpear = sword("basalt_tusk_spear", tab);
        iceHorn = sword("ice_breaker_horn", tab);
        starseedLamp = lamp("starseed_lamp", tab, Material.glass, Block.soundTypeGlass);
        ItemStack seed = new ItemStack(trophy, 1, HEARTSEED);
        GameRegistry.addShapedRecipe(new ItemStack(starseedLamp, 4), "GSG", "SHS", "GSG", 'G', net.minecraft.init.Blocks.glass, 'S', BandFourBlocks.starseed, 'H', seed);
        GameRegistry.addShapedRecipe(new ItemStack(BandFourBlocks.starseed, 8), "LLL", "LHL", "LLL", 'L', BandFourBlocks.silverbarkLeaves, 'H', seed);
    }

    static Item sword(String name, CreativeTabs tab) {
        Item i = new ItemBossSword(name).setCreativeTab(tab);
        GameRegistry.registerItem(i, name);
        return i;
    }

    static Block lamp(String name, CreativeTabs tab, Material m, Block.SoundType sound) {
        Block b = new Block(m) {}.setHardness(0.4F).setLightLevel(1.0F).setStepSound(sound).setBlockName(ValierTweaks.MODID + "." + name)
            .setBlockTextureName(ValierTweaks.MODID + ":planet/" + name).setCreativeTab(tab);
        GameRegistry.registerBlock(b, name);
        return b;
    }

    public static ItemStack unique(int code) {
        if (code < 0) return null;
        if (code < 100) return new ItemStack(charm, 1, code);
        if (code >= T) return new ItemStack(trophy, 1, code - T);
        switch (code) {
            case RIME_BOW: return new ItemStack(rimeBow);
            case AURORA_CLOAK: return new ItemStack(auroraCloak);
            case WIGHT_HOOD: return new ItemStack(wightHood);
            case BRIMSTONE_MAUL: return new ItemStack(brimstoneMaul);
            case BASILISK_DAGGER: return new ItemStack(basiliskDagger);
            case ACID_FANG: return new ItemStack(acidFang);
            case PLUME_SPEAR: return new ItemStack(plumeSpear);
            case DOME_PLATE: return new ItemStack(domePlate);
            case CROWN_HELM: return new ItemStack(crownHelm);
            case GEYSER_BOOTS: return new ItemStack(geyserBoots);
            case BARROW_CROWN: { // 2.12.0: with Unbreaking
                ItemStack s = new ItemStack(barrowCrown);
                s.addEnchantment(net.minecraft.enchantment.Enchantment.unbreaking, 2);
                return s;
            }
            case THORNHIDE_PLATE: return new ItemStack(thornhidePlate);
            case STORM_BOOTS: return new ItemStack(stormBoots);
            case SHEPHERDS_CROOK: return new ItemStack(shepherdsCrook);
            case ANTLER_CROWN: return new ItemStack(antlerCrown); // 2.13.0
            case SERPENT_BOOTS: return new ItemStack(serpentBoots);
            case TUSK_SPEAR: return new ItemStack(tuskSpear);
            case BARK_VEST: return new ItemStack(barkVest);
            case GLASS_PLATE: return new ItemStack(glassPlate);
            case ICE_HORN: return new ItemStack(iceHorn);
            default: return new ItemStack(flareBoots);
        }
    }

    /** Whether a player wears a charm (in any bauble slot). */
    public static boolean wears(EntityLivingBase e, int meta) {
        if (!(e instanceof EntityPlayer) || !BAUBLES) return false;
        IInventory inv = Baubles.of((EntityPlayer) e);
        if (inv == null) return false;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == charm && s.getItemDamage() == meta) return true;
        }
        return false;
    }

    static boolean holds(Entity e, Item item) {
        return e instanceof EntityLivingBase && ((EntityLivingBase) e).getHeldItem() != null && ((EntityLivingBase) e).getHeldItem().getItem() == item;
    }

    static boolean wearsArmour(EntityLivingBase e, Item item) {
        for (int i = 1; i <= 4; i++) {
            ItemStack s = e.getEquipmentInSlot(i);
            if (s != null && s.getItem() == item) return true;
        }
        return false;
    }

    static final class Baubles {

        static IInventory of(EntityPlayer p) {
            return baubles.api.BaublesApi.getBaubles(p);
        }
    }

    static void lore(ItemStack s, List<String> tip, String name) {
        String k = "item." + ValierTweaks.MODID + "." + name + ".lore";
        if (StatCollector.canTranslate(k)) tip.add("§7§o" + StatCollector.translateToLocal(k));
        String e = "item." + ValierTweaks.MODID + "." + name + ".effect";
        if (StatCollector.canTranslate(e)) tip.add("§9" + StatCollector.translateToLocal(e));
    }

    // ---- the items ------------------------------------------------------------------------------------------------

    /** Items told apart by meta: trophies and keys. */
    static class ItemMeta extends Item {

        final String[] names;
        final String base;
        IIcon[] icons;

        ItemMeta(String base, String[] names) {
            this.base = base;
            this.names = names;
            setHasSubtypes(true);
            setMaxDamage(0);
            setUnlocalizedName(ValierTweaks.MODID + "." + base);
        }

        String name(ItemStack s) {
            return names[Math.max(0, Math.min(names.length - 1, s.getItemDamage()))];
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return "item." + ValierTweaks.MODID + "." + name(s);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            icons = new IIcon[names.length];
            for (int i = 0; i < names.length; i++) icons[i] = reg.registerIcon(ValierTweaks.MODID + ":boss/" + names[i]);
        }

        @Override
        public IIcon getIconFromDamage(int meta) {
            return icons[Math.max(0, Math.min(icons.length - 1, meta))];
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < names.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
            lore(s, tip, name(s));
        }
    }

    /** The five charms, worn as baubles: a ring, two charms, an amulet and a belt. */
    @Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles|Expanded", striprefs = true)
    public static class ItemCharm extends ItemMeta implements baubles.api.expanded.IBaubleExpanded {

        static final String[] TYPES = { "ring", "charm", "amulet", "charm", "belt", "charm", "amulet", "amulet", "gloves", "charm", "charm", "gloves", "charm",
            "amulet", "charm", "charm", "cape", "charm", "cape", "amulet", "charm", "charm", "ring" };

        ItemCharm() {
            super("boss_charm", CHARMS);
            setMaxStackSize(1);
        }

        @Override
        public String[] getBaubleTypes(ItemStack s) {
            return new String[] { TYPES[Math.max(0, Math.min(TYPES.length - 1, s.getItemDamage()))] };
        }

        @Override
        @Optional.Method(modid = "Baubles|Expanded")
        public baubles.api.BaubleType getBaubleType(ItemStack s) {
            int m = s.getItemDamage();
            return m == SALT_WARD || m == KRAKENS_GRIP || m == CLIFF_GAUNTLETS || m == PALE_PEARL ? baubles.api.BaubleType.RING
                : m == DRIFT_BELT ? baubles.api.BaubleType.BELT : baubles.api.BaubleType.AMULET;
        }

        /** The Lantern (every 2 s) and the Belt (every 1 s) look at the wearer's own state, nothing round it. */
        @Override
        public void onWornTick(ItemStack s, EntityLivingBase e) {
            if (s.getItemDamage() == LANTERN && e.ticksExisted % 40 == 0 && !e.worldObj.isRemote && e.isInsideOfMaterial(Material.water))
                e.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
            if (!e.worldObj.isRemote) switch (s.getItemDamage()) { // 2.11.0: band II's, each on its wearer's own state
                case DEEP_PEARL: // water breathing (its own air; no oxygen in space)
                    if (e.ticksExisted % 40 == 0 && e.isInsideOfMaterial(Material.water)) e.setAir(300);
                    break;
                case SHAMBLERS_CENSER:
                    if (e.ticksExisted % 20 == 0 && e.isPotionActive(Potion.confusion)) e.removePotionEffect(Potion.confusion.id);
                    break;
                case FROSTHEART_CHARM: // slowness from mobs halved (a long one cut in half, once)
                    if (e.ticksExisted % 40 == 0 && e.isPotionActive(Potion.moveSlowdown)) {
                        PotionEffect pe = e.getActivePotionEffect(Potion.moveSlowdown);
                        if (pe.getDuration() > 40 && !e.getEntityData().getBoolean("vtFrostHalved")) {
                            e.removePotionEffect(Potion.moveSlowdown.id);
                            e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, pe.getDuration() / 2, pe.getAmplifier()));
                            e.getEntityData().setBoolean("vtFrostHalved", true);
                        }
                    } else if (e.ticksExisted % 40 == 0) e.getEntityData().removeTag("vtFrostHalved");
                    break;
                // 2.12.0: band III's
                case HEARTGLASS_LENS: // night vision in the dark (the light where the wearer stands), and no slowness
                    if (e.ticksExisted % 40 == 0 && e.worldObj.getBlockLightValue((int) Math.floor(e.posX), (int) Math.floor(e.posY + e.getEyeHeight()),
                        (int) Math.floor(e.posZ)) < 7) e.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
                    if (e.ticksExisted % 20 == 0 && e.isPotionActive(Potion.moveSlowdown)) e.removePotionEffect(Potion.moveSlowdown.id);
                    break;
                case STORM_EYE_AMULET: // 2.13.0: no blindness
                    if (e.ticksExisted % 20 == 0 && e.isPotionActive(Potion.blindness)) e.removePotionEffect(Potion.blindness.id);
                    break;
                case LANTERN_HEART:
                case ABYSS_LANTERN: // water breathing and night vision under water (its own air; no oxygen in space)
                    if (e.ticksExisted % 40 == 0 && e.isInsideOfMaterial(Material.water)) {
                        e.setAir(300);
                        e.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
                    }
                    break;
                case GLARE_CLOAK: { // still for 3 s: invisible until it moves
                    if (e.ticksExisted % 20 != 0) break;
                    net.minecraft.nbt.NBTTagCompound d = e.getEntityData();
                    double dx = e.posX - d.getDouble("vtGlareX"), dz = e.posZ - d.getDouble("vtGlareZ"), dy = e.posY - d.getDouble("vtGlareY");
                    d.setDouble("vtGlareX", e.posX);
                    d.setDouble("vtGlareY", e.posY);
                    d.setDouble("vtGlareZ", e.posZ);
                    if (dx * dx + dy * dy + dz * dz < 0.0025) {
                        int still = d.getInteger("vtGlare") + 1;
                        d.setInteger("vtGlare", still);
                        if (still >= 3) e.addPotionEffect(new PotionEffect(Potion.invisibility.id, 30, 0, true));
                    } else {
                        if (d.getInteger("vtGlare") >= 3 && e.isPotionActive(Potion.invisibility)) e.removePotionEffect(Potion.invisibility.id);
                        d.setInteger("vtGlare", 0);
                    }
                    break;
                }
                default:
            }
            if (s.getItemDamage() == FOG_CAPE && e.isSneaking() && !e.onGround && e.motionY < -0.15) { // 2.12.0: a slow glide while sneaking
                e.motionY = -0.15;
                e.fallDistance = 0;
            }
            if (s.getItemDamage() == KRAKENS_GRIP && e.isInWater() && (e.motionX * e.motionX + e.motionZ * e.motionZ) < 0.09) { // faster swimming
                e.motionX *= 1.12;
                e.motionZ *= 1.12;
            }
            if (s.getItemDamage() == DRIFT_BELT) {
                net.minecraft.nbt.NBTTagCompound d = e.getEntityData();
                int t = d.getInteger("vtDrift");
                if (e.ticksExisted % 20 == 0 && t == 0 && e.fallDistance > 10 && !e.onGround) t = 40;
                if (t > 0) {
                    if (e.motionY < -0.3) e.motionY = -0.3; // a short slow fall
                    if (e.onGround) t = 1;
                    d.setInteger("vtDrift", t - 1);
                }
            }
        }

        @Override
        public void onEquipped(ItemStack s, EntityLivingBase e) {}

        @Override
        public void onUnequipped(ItemStack s, EntityLivingBase e) {}

        @Override
        public boolean canEquip(ItemStack s, EntityLivingBase e) {
            return true;
        }

        @Override
        public boolean canUnequip(ItemStack s, EntityLivingBase e) {
            return true;
        }
    }

    /** Iron-tier armour with one effect each. */
    static class ItemBossArmor extends ItemArmor {

        final String name;

        ItemBossArmor(String name, int slot) {
            this(name, slot, ArmorMaterial.IRON);
        }

        ItemBossArmor(String name, int slot, ArmorMaterial m) {
            super(m, 0, slot);
            this.name = name;
            setUnlocalizedName(ValierTweaks.MODID + "." + name);
            setTextureName(ValierTweaks.MODID + ":boss/" + name);
        }

        @Override
        public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
            return ValierTweaks.MODID + ":textures/models/armor/" + name + ".png";
        }

        /** The Wight's Hood: wither cannot stay on its wearer. */
        @Override
        public void onArmorTick(World w, EntityPlayer p, ItemStack s) {
            if (this == wightHood && !w.isRemote && p.isPotionActive(Potion.wither)) p.removePotionEffect(Potion.wither.id);
            if (w.isRemote) return;
            if (this == serpentBoots && p.isPotionActive(Potion.poison)) p.removePotionEffect(Potion.poison.id); // 2.13.0
            if (this == barkVest && p.ticksExisted % 600 == 0 && p.ticksExisted - p.func_142015_aE() > 200 && p.getHealth() < p.getMaxHealth()) p.heal(2F);
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
            lore(s, tip, name);
        }
    }

    /** An iron-tier bow (the vanilla bow's damage) whose arrows slow what they hit for 2 s. */
    static class ItemRimeBow extends ItemBow {

        IIcon[] pull;
        final String name;

        ItemRimeBow() {
            this("rime_antler_bow", 300);
        }

        /** 2.11.0: the Nightroot Bow too (diamond-tier: a little more damage; its arrows root what they hit for 1 s). */
        ItemRimeBow(String name, int uses) {
            this.name = name;
            setMaxDamage(uses);
            setUnlocalizedName(ValierTweaks.MODID + "." + name);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            itemIcon = reg.registerIcon(ValierTweaks.MODID + ":boss/" + name);
            pull = new IIcon[3];
            for (int i = 0; i < 3; i++) pull[i] = reg.registerIcon(ValierTweaks.MODID + ":boss/" + name + "_pull_" + i);
        }

        @Override
        public IIcon getIcon(ItemStack s, int pass, EntityPlayer p, ItemStack using, int useLeft) {
            if (using == null || using.getItem() != this) return itemIcon;
            int j = getMaxItemUseDuration(s) - useLeft;
            return j >= 18 ? pull[2] : j > 13 ? pull[1] : j > 0 ? pull[0] : itemIcon;
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
            lore(s, tip, name);
        }
    }

    /** 2.11.0: a diamond-tier sword with one effect on a hit (set alight, slowed, or 2 points of armour ignored). */
    static class ItemBossSword extends net.minecraft.item.ItemSword {

        final String name;

        ItemBossSword(String name) {
            super(ToolMaterial.EMERALD);
            this.name = name;
            setUnlocalizedName(ValierTweaks.MODID + "." + name);
            setTextureName(ValierTweaks.MODID + ":boss/" + name);
        }

        @Override
        public boolean hitEntity(ItemStack s, EntityLivingBase target, EntityLivingBase by) {
            if (this == brimstoneMaul) target.setFire(4);
            if (this == basiliskDagger || this == plumeSpear) target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1));
            if (this == tuskSpear && by.isSprinting()) { // 2.13.0
                float yaw = by.rotationYaw * (float) Math.PI / 180F;
                target.addVelocity(-Math.sin(yaw) * 1.6, 0.4, Math.cos(yaw) * 1.6);
            }
            return super.hitEntity(s, target, by);
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
            lore(s, tip, name);
        }
    }

    /** 2.11.0: the Star Compass: used, it works out once where the nearest Nixie village is (Triton and Proteus) and says so. */
    static class ItemStarCompass extends Item {

        ItemStarCompass() {
            setMaxStackSize(1);
            setUnlocalizedName(ValierTweaks.MODID + ".star_compass");
            setTextureName(ValierTweaks.MODID + ":boss/star_compass");
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (w.isRemote) return s;
            int[] v = nearestVillage(w, (int) Math.floor(p.posX) >> 4, (int) Math.floor(p.posZ) >> 4, 48);
            String msg;
            if (v == null) msg = StatCollector.translateToLocal(w.provider.dimensionId == Planet.TRITON.dim || w.provider.dimensionId == Planet.PROTEUS.dim
                ? "item.valiertweaks.star_compass.none" : "item.valiertweaks.star_compass.sky");
            else {
                double dx = (v[0] << 4) + 8 - p.posX, dz = (v[1] << 4) + 8 - p.posZ;
                String[] dirs = { "south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east" };
                int dir = (int) Math.floor((Math.toDegrees(Math.atan2(-dx, dz)) + 360 + 22.5) % 360 / 45) % 8;
                msg = StatCollector.translateToLocalFormatted("item.valiertweaks.star_compass.found", (int) Math.sqrt(dx * dx + dz * dz), dirs[dir]);
            }
            p.addChatMessage(new net.minecraft.util.ChatComponentText(msg));
            return s;
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
            lore(s, tip, "star_compass");
        }
    }

    /** The nearest village chunk within r chunks on a Nixie world (by its generator's own rule), or null. */
    static int[] nearestVillage(World w, int cx, int cz, int r) {
        if (w.provider.dimensionId != Planet.TRITON.dim && w.provider.dimensionId != Planet.PROTEUS.dim || !(w instanceof net.minecraft.world.WorldServer))
            return null;
        Object g = ((net.minecraft.world.WorldServer) w).theChunkProviderServer.currentChunkProvider;
        PlanetVillages.Gen gen;
        try {
            java.lang.reflect.Field f = g.getClass().getDeclaredField("villages");
            f.setAccessible(true);
            gen = (PlanetVillages.Gen) f.get(g);
        } catch (Exception e) {
            return null;
        }
        if (gen == null) return null;
        for (int d = 0; d <= r; d++) for (int i = -d; i <= d; i++) for (int k = -d; k <= d; k++)
            if (Math.max(Math.abs(i), Math.abs(k)) == d && gen.villageAt(cx + i, cz + k)) return new int[] { cx + i, cz + k };
        return null;
    }

    // ---- the effects ------------------------------------------------------------------------------------------------

    public static final class Events {

        private final Random rand = new Random();

        /** The Salt Ward blinds (10%) what hits its wearer; Rime Antler arrows slow what they hit. */
        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (e.entityLiving.worldObj.isRemote) return;
            Entity by = e.source.getEntity();
            if (by instanceof EntityLivingBase && by != e.entityLiving && e.source.getSourceOfDamage() == by && wears(e.entityLiving, SALT_WARD)
                && rand.nextInt(10) == 0) ((EntityLivingBase) by).addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0));
            if (e.source.getSourceOfDamage() instanceof EntityArrow && e.source.getSourceOfDamage().getEntityData().getBoolean("vtRime"))
                e.entityLiving.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 1));
            // 2.11.0: band II's
            if (e.source.getSourceOfDamage() instanceof EntityArrow && e.source.getSourceOfDamage().getEntityData().getBoolean("vtRoot"))
                e.entityLiving.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 20, 5)); // rooted, 1 s
            if (by != null && e.source.getSourceOfDamage() == by && holds(by, acidFang)) { // 2 points of the target's armour ignored
                int armour = Math.min(24, e.entityLiving.getTotalArmorValue());
                if (armour > 0) e.ammount *= (25F - Math.max(0, armour - 2)) / (25F - armour);
            }
            if (wearsArmour(e.entityLiving, domePlate) && e.entityLiving.isSneaking()) e.ammount *= 0.7F;
            if (by instanceof EntityLivingBase && by != e.entityLiving && e.source.getSourceOfDamage() == by && wearsArmour(e.entityLiving, crownHelm))
                by.attackEntityFrom(DamageSource.causeThornsDamage(e.entityLiving), e.ammount * 0.1F);
            // 2.13.0: the Riddle-Stone slows what its wearer hits for 2 s
            if (by instanceof EntityLivingBase && by != e.entityLiving && e.source.getSourceOfDamage() == by && wears((EntityLivingBase) by, RIDDLE_STONE))
                e.entityLiving.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 1));
            // 2.12.0: band III's
            if (by instanceof EntityLivingBase && by != e.entityLiving && e.source.getSourceOfDamage() == by && wearsArmour(e.entityLiving, thornhidePlate))
                by.attackEntityFrom(DamageSource.causeThornsDamage(e.entityLiving), 2F);
            if (e.entityLiving instanceof net.minecraft.entity.passive.EntityWolf && ((net.minecraft.entity.passive.EntityWolf) e.entityLiving).isTamed()) {
                EntityLivingBase owner = ((net.minecraft.entity.passive.EntityWolf) e.entityLiving).getOwner();
                if (owner != null && wearsArmour(owner, barrowCrown)) e.ammount *= 0.7F;
            }
            String type = e.source.getDamageType().toLowerCase(java.util.Locale.ROOT);
            if ((type.contains("frost") || type.contains("cold") || type.contains("freez")) && wears(e.entityLiving, FROSTHEART_CHARM) && rand.nextInt(5) == 0)
                e.setCanceled(true);
        }

        /** Flare Pelt Boots: fire blocks walked through do not set the wearer alight. */
        @SubscribeEvent
        public void attack(LivingAttackEvent e) {
            if (e.source == DamageSource.inFire && wearsArmour(e.entityLiving, flareBoots)) {
                e.setCanceled(true);
                e.entityLiving.extinguish();
            }
            if (e.entityLiving.worldObj.isRemote || e.isCanceled()) return;
            if (e.source == DamageSource.lava && wearsArmour(e.entityLiving, glassPlate)) { // 2.13.0
                long now = e.entityLiving.worldObj.getTotalWorldTime(), at = e.entityLiving.getEntityData().getLong("vtLava");
                if (at == 0 || now < at || now - at > 660) e.entityLiving.getEntityData().setLong("vtLava", at = now);
                if (now - at < 60) {
                    e.setCanceled(true);
                    return;
                }
            }
            // 2.12.0: the Hatchling's Shell Charm (15% of melee hits) and the Shepherd's Crook (endermen calm before they strike)
            Entity by = e.source.getEntity();
            if (by instanceof EntityLivingBase && by != e.entityLiving && e.source.getSourceOfDamage() == by && !e.source.isProjectile()
                && wears(e.entityLiving, SHELL_CHARM) && rand.nextInt(100) < 15) {
                e.setCanceled(true);
                return;
            }
            if (by instanceof net.minecraft.entity.monster.EntityEnderman && holds(e.entityLiving, shepherdsCrook)) {
                ((net.minecraft.entity.EntityCreature) by).setTarget(null);
                e.setCanceled(true);
                return;
            }
            // 2.11.0: the Ash Veil (a quarter of fire's hits) and the Mirror Amulet (15% of projectiles, turned back)
            if (e.source.isFireDamage() && wears(e.entityLiving, ASH_VEIL) && rand.nextInt(4) == 0) e.setCanceled(true);
            else if (e.source.isProjectile() && e.source.getSourceOfDamage() != null && wears(e.entityLiving, MIRROR_AMULET) && rand.nextInt(100) < 15) {
                Entity pr = e.source.getSourceOfDamage();
                pr.motionX = -pr.motionX;
                pr.motionY = -pr.motionY;
                pr.motionZ = -pr.motionZ;
                if (pr instanceof EntityArrow) ((EntityArrow) pr).shootingEntity = e.entityLiving;
                e.setCanceled(true);
            }
        }

        /** 2.11.0: Geyser Boots: a sneak-jump is one high jump, every 10 s. */
        @SubscribeEvent
        public void jump(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) {
            if (!e.entityLiving.isSneaking() || !wearsArmour(e.entityLiving, geyserBoots)) return;
            long now = e.entityLiving.worldObj.getTotalWorldTime(), last = e.entityLiving.getEntityData().getLong("vtGeyser");
            if (last != 0 && now - last < 200 && now >= last) return;
            e.entityLiving.getEntityData().setLong("vtGeyser", now);
            e.entityLiving.motionY += 0.6;
        }

        /** 2.11.0: Stalker's Eye: sneaking at night, mobs more than 8 blocks off lose track of you. */
        @SubscribeEvent
        public void target(net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent e) {
            EntityLivingBase t = e.target;
            if (t != null && e.entityLiving instanceof net.minecraft.entity.EntityLiving && e.entityLiving.getDistanceSqToEntity(t) > 36
                && t.isInsideOfMaterial(Material.water) && wears(t, PALE_PEARL)) { // 2.13.0
                ((net.minecraft.entity.EntityLiving) e.entityLiving).setAttackTarget(null);
                return;
            }
            if (t == null || !(e.entityLiving instanceof net.minecraft.entity.EntityLiving) || !t.isSneaking() || t.worldObj.isDaytime()
                || e.entityLiving.getDistanceSqToEntity(t) <= 64 || !wears(t, STALKERS_EYE)) return;
            ((net.minecraft.entity.EntityLiving) e.entityLiving).setAttackTarget(null);
        }

        /** The Aurora Scale Cloak and the Drift-Scale Belt each halve fall damage. */
        @SubscribeEvent
        public void fall(LivingFallEvent e) {
            if (e.distance <= 3) return;
            if (wearsArmour(e.entityLiving, auroraCloak)) e.distance = 3 + (e.distance - 3) / 2;
            if (wears(e.entityLiving, DRIFT_BELT)) e.distance = 3 + (e.distance - 3) / 2;
            if (e.distance < 8 && wears(e.entityLiving, CLIFF_GAUNTLETS)) e.distance = 0; // 2.11.0
            if (wearsArmour(e.entityLiving, stormBoots) || e.entityLiving.isSneaking() && wears(e.entityLiving, FOG_CAPE)) e.distance = 0; // 2.12.0
        }

        /** 2.12.0: Storm Feather Boots: lightning does not touch the wearer. */
        @SubscribeEvent
        public void lightning(net.minecraftforge.event.entity.EntityStruckByLightningEvent e) {
            if (e.entity instanceof EntityLivingBase && wearsArmour((EntityLivingBase) e.entity, stormBoots)) e.setCanceled(true);
        }

        /** 2.12.0: the Phoenix Feather saves its wearer once from death, leaving 4 hearts, then burns away. */
        @SubscribeEvent
        public void death(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
            if (e.entityLiving.worldObj.isRemote || !(e.entityLiving instanceof EntityPlayer) || !BAUBLES) return;
            IInventory inv = Baubles.of((EntityPlayer) e.entityLiving);
            if (inv == null) return;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null || s.getItem() != charm || s.getItemDamage() != PHOENIX_FEATHER) continue;
                inv.setInventorySlotContents(i, null);
                e.setCanceled(true);
                e.entityLiving.setHealth(8F);
                e.entityLiving.extinguish();
                e.entityLiving.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 200, 0));
                e.entityLiving.worldObj.playSoundAtEntity(e.entityLiving, "mob.blaze.death", 1.0F, 1.4F);
                return;
            }
        }

        /** 2.13.0: the Gold Antler Crown: food its wearer eats heals 1 more heart. */
        @SubscribeEvent
        public void eat(net.minecraftforge.event.entity.player.PlayerUseItemEvent.Finish e) {
            if (!e.entityPlayer.worldObj.isRemote && e.item != null && e.item.getItem() instanceof net.minecraft.item.ItemFood
                && wearsArmour(e.entityPlayer, antlerCrown)) e.entityPlayer.heal(2F);
        }

        /** 2.13.0: the Ice-Breaker Horn breaks ice and packed ice at once, nothing else faster. */
        @SubscribeEvent
        public void breakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
            if ((e.block == net.minecraft.init.Blocks.ice || e.block == net.minecraft.init.Blocks.packed_ice) && holds(e.entityPlayer, iceHorn)) e.newSpeed = 1000F;
        }

        /**
         * 2.13.0: the Storm-Eye Amulet: an explosion does its wearer its usual damage (vanilla's sum) but does not throw it. Its wearer is taken out of
         * the explosion's list, so vanilla neither hurts nor pushes it (nor sends a player the push), and is hurt here instead.
         */
        @SubscribeEvent
        public void detonate(net.minecraftforge.event.world.ExplosionEvent.Detonate e) {
            if (e.world.isRemote) return;
            net.minecraft.world.Explosion x = e.explosion;
            for (Iterator<Entity> it = e.getAffectedEntities().iterator(); it.hasNext();) {
                Entity t = it.next();
                if (!(t instanceof EntityLivingBase) || !wears((EntityLivingBase) t, STORM_EYE_AMULET)) continue;
                it.remove();
                float f = x.explosionSize * 2F;
                double d = t.getDistance(x.explosionX, x.explosionY, x.explosionZ) / f;
                if (d > 1) continue;
                double dens = e.world.getBlockDensity(net.minecraft.util.Vec3.createVectorHelper(x.explosionX, x.explosionY, x.explosionZ), t.boundingBox);
                double k = (1 - d) * dens;
                t.attackEntityFrom(DamageSource.setExplosionSource(x), (float) (int) ((k * k + k) / 2 * 8 * f + 1));
            }
        }

        /** Arrows from the Rime Antler Bow are marked as they leave it. */
        @SubscribeEvent
        public void join(EntityJoinWorldEvent e) {
            if (!(e.entity instanceof EntityArrow) || e.world.isRemote) return;
            Entity s = ((EntityArrow) e.entity).shootingEntity;
            if (s instanceof EntityLivingBase && ((EntityLivingBase) s).getHeldItem() != null && ((EntityLivingBase) s).getHeldItem().getItem() == rimeBow)
                e.entity.getEntityData().setBoolean("vtRime", true);
            if (holds(s, nightrootBow)) { // 2.11.0
                e.entity.getEntityData().setBoolean("vtRoot", true);
                ((EntityArrow) e.entity).setDamage(((EntityArrow) e.entity).getDamage() + 0.5);
            }
        }

        /** The Heartwood Charm: a sapling its wearer plants grows one stage at once. */
        @SubscribeEvent
        public void place(BlockEvent.PlaceEvent e) {
            if (e.world.isRemote || !(e.block instanceof BlockSapling || e.block instanceof BlockPlanetDeco && ((BlockPlanetDeco) e.block).shape == BlockPlanetDeco.Shape.SAPLING))
                return;
            if (!wears(e.player, HEARTWOOD_CHARM) || !(e.block instanceof net.minecraft.block.IGrowable)) return;
            ((net.minecraft.block.IGrowable) e.block).func_149853_b(e.world, e.world.rand, e.x, e.y, e.z);
        }

        /** The Lodestone Pendant: drops of blocks its wearer breaks go straight to the inventory. */
        @SubscribeEvent
        public void harvest(BlockEvent.HarvestDropsEvent e) {
            if (e.harvester == null || e.world.isRemote || e.harvester instanceof net.minecraftforge.common.util.FakePlayer && !"VTBossTester".equals(e.harvester.getCommandSenderName()))
                return;
            if (!wears(e.harvester, PENDANT)) return;
            for (Iterator<ItemStack> it = e.drops.iterator(); it.hasNext();) {
                ItemStack s = it.next();
                if (s != null && e.harvester.inventory.addItemStackToInventory(s) && s.stackSize <= 0) it.remove();
            }
        }
    }
}
