package com.valier.tweaks.planet;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.10.0: the new dungeons' blocks, by dungeon (meta 0 the Sunken Reliquary on Europa, 1 the Lodestone Vault on
 * Ganymede, 2 the Barrow of Stillness on Callisto, 3 the Flare Bunker on Ross 128 b, 4 the Hollow Vault in the
 * Asteroids): the wall brick (as hard as Galacticraft's dungeon bricks), the guardian's spawner (Galacticraft's dungeon
 * spawner, which acts only with a player in the room) and the treasure, which only its guardian's key opens.
 */
public final class VaultBlocks {

    static final String[] NAMES = { "reliquary", "lodestone_vault", "barrow", "flare_bunker", "hollow_vault",
        // 2.11.0: band II's
        "sunken_observatory", "storm_temple", "lantern_temple", "starless_crypt", "seam_vault", "ember_forge", "backward_spire",
        // 2.12.0: band III's (from 16 on the second set of blocks: a block's meta holds 16)
        "egg_vault", "spindle", "ember_hoard", "pressure_vault", "watchers_hall", "refraction_halls", "sunken_city",
        // 2.13.0: Amun-Ra's
        "archive_beneath", "hive_depths", "gate_below", "drowned_reliquary" };
    public static Block brick, spawner, treasure;
    /** 2.12.0: dungeons 16 and up, meta = dungeon - 16. */
    public static Block brick3, spawner3, treasure3;

    public static Block brick(int dungeon) {
        return dungeon < 16 ? brick : brick3;
    }

    public static Block spawner(int dungeon) {
        return dungeon < 16 ? spawner : spawner3;
    }

    public static Block treasure(int dungeon) {
        return dungeon < 16 ? treasure : treasure3;
    }

    /** The dungeon a vault block and meta stand for. */
    public static int dungeon(Block b, int meta) {
        return meta + (b == brick3 || b == spawner3 || b == treasure3 ? 16 : 0);
    }

    public static boolean isBrick(Block b) {
        return b == brick || b == brick3;
    }

    public static boolean isTreasure(Block b) {
        return b == treasure || b == treasure3;
    }

    private VaultBlocks() {}

    static void register(CreativeTabs tab) {
        brick = new Brick().setCreativeTab(tab);
        GameRegistry.registerBlock(brick, MetaItem.class, "vault_brick");
        spawner = new Spawner();
        GameRegistry.registerBlock(spawner, MetaItem.class, "vault_spawner");
        treasure = new Treasure().setCreativeTab(tab);
        GameRegistry.registerBlock(treasure, MetaItem.class, "vault_treasure");
        GameRegistry.registerTileEntity(TileGuardianSpawner.class, "valiertweaks.vault_spawner");
        brick3 = new Brick().from(16).setCreativeTab(tab);
        GameRegistry.registerBlock(brick3, MetaItem.class, "vault_brick3");
        spawner3 = new Spawner().from(16);
        GameRegistry.registerBlock(spawner3, MetaItem.class, "vault_spawner3");
        treasure3 = ((Treasure) new Treasure().from(16)).setCreativeTab(tab);
        GameRegistry.registerBlock(treasure3, MetaItem.class, "vault_treasure3");
    }

    public static class MetaItem extends ItemBlock {

        public MetaItem(Block b) {
            super(b);
            setHasSubtypes(true);
        }

        @Override
        public int getMetadata(int m) {
            return m;
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            int off = field_150939_a instanceof Brick ? ((Brick) field_150939_a).off : field_150939_a instanceof Spawner ? ((Spawner) field_150939_a).off : 0;
            return super.getUnlocalizedName() + "." + NAMES[Math.max(0, Math.min(NAMES.length - 1, off + s.getItemDamage()))];
        }
    }

    /** One brick per dungeon. */
    static class Brick extends Block {

        IIcon[] icons;
        final String base;
        /** 2.12.0: the dungeon its meta 0 stands for. */
        int off;

        Brick from(int off) {
            this.off = off;
            return this;
        }

        int count() {
            return Math.max(1, Math.min(16, NAMES.length - off));
        }

        Brick() {
            this(Material.rock, "vault_brick");
            setHardness(6F);
            setResistance(60F);
            setStepSound(soundTypeStone);
        }

        Brick(Material m, String base) {
            super(m);
            this.base = base;
            setBlockName(ValierTweaks.MODID + "." + base);
            setHarvestLevel("pickaxe", 2);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            icons = new IIcon[count()];
            for (int i = 0; i < icons.length; i++) icons[i] = reg.registerIcon(ValierTweaks.MODID + ":vault/" + base + "_" + NAMES[off + i]);
        }

        @Override
        public IIcon getIcon(int side, int meta) {
            return icons[Math.max(0, Math.min(icons.length - 1, meta))];
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < count(); i++) list.add(new ItemStack(item, 1, i));
        }
    }

    /** The guardian's spawner, set in the boss room's floor: unbreakable, drawn as its dungeon's brick. */
    static class Spawner extends BlockContainer {

        int off;

        Spawner from(int off) {
            this.off = off;
            return this;
        }

        Spawner() {
            super(Material.rock);
            setBlockUnbreakable();
            setResistance(6000000F);
            setBlockName(ValierTweaks.MODID + ".vault_spawner");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {}

        @Override
        public IIcon getIcon(int side, int meta) {
            return (off == 0 ? brick : brick3).getIcon(side, meta);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileGuardianSpawner();
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }
    }

    /**
     * Galacticraft's dungeon spawner, keeping its guardian by its block's meta (Galacticraft's own saves no boss
     * class, so it would make a Moon skeleton boss after a reload).
     */
    public static class TileGuardianSpawner extends micdoodle8.mods.galacticraft.core.tile.TileEntityDungeonSpawner {

        public TileGuardianSpawner() {
            super(EntityValierBoss.Rimewarden.class);
        }

        @Override
        @SuppressWarnings("unchecked")
        public void updateEntity() {
            if (worldObj != null && !worldObj.isRemote) bossClass = (Class<? extends micdoodle8.mods.galacticraft.core.entities.IBoss>) EntityValierBoss.CLASSES[BossSpec
                .guardian(dungeon(getBlockType(), getBlockMetadata())).ordinal()];
            super.updateEntity();
        }
    }

    /** The treasure: opened only with its guardian's key (used up), it turns into a chest of its dungeon's treasure. */
    static class Treasure extends Brick {

        Treasure() {
            super(Material.wood, "vault_treasure");
            setBlockUnbreakable();
            setResistance(6000000F);
            setStepSound(soundTypeWood);
            setLightLevel(0.5F);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
            if (w.isRemote) return true;
            int meta = w.getBlockMetadata(x, y, z);
            ItemStack held = p.getHeldItem();
            if (held == null || held.getItem() != BossItems.key || held.getItemDamage() != off + meta) {
                p.addChatMessage(new ChatComponentTranslation("tile." + ValierTweaks.MODID + ".vault_treasure.locked"));
                return true;
            }
            if (!p.capabilities.isCreativeMode) held.stackSize--;
            open(w, x, y, z, off + meta, w.rand);
            p.addChatMessage(new ChatComponentTranslation("tile." + ValierTweaks.MODID + ".vault_treasure.opened"));
            w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.chestopen", 1.0F, 0.6F);
            return true;
        }

        static void open(World w, int x, int y, int z, int meta, Random r) {
            w.setBlock(x, y, z, Blocks.chest, 0, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileEntityChest)) return;
            String table = "treasure:" + VaultDungeon.WORLDS[Math.max(0, Math.min(VaultDungeon.WORLDS.length - 1, meta))];
            for (int i = 0; i < 3; i++) PlanetLoot.fill((TileEntityChest) te, table, null, r);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }
    }
}
