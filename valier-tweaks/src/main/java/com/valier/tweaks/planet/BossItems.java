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
 * 2.10.0: band I's boss items. Each rare boss drops one unique item only it drops (iron-tier armour and weapons, or a
 * bauble with one small effect, never better than the GT or magic gear of its tier), a trophy that is also a craft
 * material, and band loot; each dungeon guardian drops the key of its own treasure. Every effect runs on an event
 * (hurt, attack, fall, place, harvest, an arrow joining the world) or checks only the wearer's own state, never an area.
 */
public final class BossItems {

    // the charms (boss_charm metas)
    public static final int SALT_WARD = 0, LANTERN = 1, PENDANT = 2, HEARTWOOD_CHARM = 3, DRIFT_BELT = 4;
    // the gear (BossSpec.unique codes from 10)
    public static final int RIME_BOW = 10, AURORA_CLOAK = 11, WIGHT_HOOD = 12, FLARE_BOOTS = 13;
    // the trophies (boss_trophy metas)
    public static final int BRINE_HEART = 0, BALEEN = 1, RIME_ANTLER = 2, AURORA_SCALE = 3, CARAPACE = 4, RUNE_CLOTH = 5, ELDER_HEARTWOOD = 6,
        FLARE_PELT = 7, DRIFT_SCALE = 8;

    static final String[] CHARMS = { "salt_ward", "leviathans_lantern", "lodestone_pendant", "heartwood_charm", "drift_scale_belt" };
    static final String[] TROPHIES = { "brine_heart", "leviathan_baleen", "rime_antler", "aurora_scale", "lodestone_carapace", "rune_cloth",
        "elder_heartwood", "flare_pelt", "drift_scale" };
    static final String[] KEYS = { "reliquary_key", "lodestone_vault_key", "barrow_key", "bunker_key", "hollow_vault_key" };

    public static Item charm, trophy, key, rimeBow, auroraCloak, wightHood, flareBoots;
    public static Block saltdelverLamp;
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
        VaultBlocks.register(tab);
    }

    public static ItemStack unique(int code) {
        if (code < 0) return null;
        if (code < 10) return new ItemStack(charm, 1, code);
        switch (code) {
            case RIME_BOW: return new ItemStack(rimeBow);
            case AURORA_CLOAK: return new ItemStack(auroraCloak);
            case WIGHT_HOOD: return new ItemStack(wightHood);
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

        static final String[] TYPES = { "ring", "charm", "amulet", "charm", "belt" };

        ItemCharm() {
            super("boss_charm", CHARMS);
            setMaxStackSize(1);
        }

        @Override
        public String[] getBaubleTypes(ItemStack s) {
            return new String[] { TYPES[Math.max(0, Math.min(4, s.getItemDamage()))] };
        }

        @Override
        @Optional.Method(modid = "Baubles|Expanded")
        public baubles.api.BaubleType getBaubleType(ItemStack s) {
            int m = s.getItemDamage();
            return m == SALT_WARD ? baubles.api.BaubleType.RING : m == DRIFT_BELT ? baubles.api.BaubleType.BELT : baubles.api.BaubleType.AMULET;
        }

        /** The Lantern (every 2 s) and the Belt (every 1 s) look at the wearer's own state, nothing round it. */
        @Override
        public void onWornTick(ItemStack s, EntityLivingBase e) {
            if (s.getItemDamage() == LANTERN && e.ticksExisted % 40 == 0 && !e.worldObj.isRemote && e.isInsideOfMaterial(Material.water))
                e.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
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
            super(ArmorMaterial.IRON, 0, slot);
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

        ItemRimeBow() {
            setMaxDamage(300);
            setUnlocalizedName(ValierTweaks.MODID + ".rime_antler_bow");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            itemIcon = reg.registerIcon(ValierTweaks.MODID + ":boss/rime_antler_bow");
            pull = new IIcon[3];
            for (int i = 0; i < 3; i++) pull[i] = reg.registerIcon(ValierTweaks.MODID + ":boss/rime_antler_bow_pull_" + i);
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
            lore(s, tip, "rime_antler_bow");
        }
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
        }

        /** Flare Pelt Boots: fire blocks walked through do not set the wearer alight. */
        @SubscribeEvent
        public void attack(LivingAttackEvent e) {
            if (e.source == DamageSource.inFire && wearsArmour(e.entityLiving, flareBoots)) {
                e.setCanceled(true);
                e.entityLiving.extinguish();
            }
        }

        /** The Aurora Scale Cloak and the Drift-Scale Belt each halve fall damage. */
        @SubscribeEvent
        public void fall(LivingFallEvent e) {
            if (e.distance <= 3) return;
            if (wearsArmour(e.entityLiving, auroraCloak)) e.distance = 3 + (e.distance - 3) / 2;
            if (wears(e.entityLiving, DRIFT_BELT)) e.distance = 3 + (e.distance - 3) / 2;
        }

        /** Arrows from the Rime Antler Bow are marked as they leave it. */
        @SubscribeEvent
        public void join(EntityJoinWorldEvent e) {
            if (!(e.entity instanceof EntityArrow) || e.world.isRemote) return;
            Entity s = ((EntityArrow) e.entity).shootingEntity;
            if (s instanceof EntityLivingBase && ((EntityLivingBase) s).getHeldItem() != null && ((EntityLivingBase) s).getHeldItem().getItem() == rimeBow)
                e.entity.getEntityData().setBoolean("vtRime", true);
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
