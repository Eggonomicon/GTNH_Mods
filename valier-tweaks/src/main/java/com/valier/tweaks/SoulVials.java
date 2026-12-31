package com.valier.tweaks;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import crazypants.enderio.EnderIO;
import cpw.mods.fml.common.Loader;

/**
 * 2.28.0: a filled soul vial (EnderIO's) sets what a loot spawner makes the loot of: clicked on it, from its menu, or in an
 * Arcane Soul Vessel with the spawner as an item. The soul is used, the vial comes back empty; the spawner keeps its
 * upgrades, filters, loot and settings. Without EnderIO there are no vials.
 */
public final class SoulVials {

    private static final boolean HERE = Loader.isModLoaded("EnderIO");

    private SoulVials() {}

    /** Only loaded with EnderIO. */
    private static final class Io {

        static String mob(ItemStack s) {
            return EnderIO.itemSoulVessel.getMobTypeFromStack(s);
        }

        static ItemStack empty(int n) {
            return new ItemStack(EnderIO.itemSoulVessel, n);
        }
    }

    /** The mob in a filled soul vial, or null: for an empty one, and for anything else. */
    public static String mob(ItemStack s) {
        if (!HERE || s == null || !s.hasTagCompound()) return null;
        String m = Io.mob(s);
        return m == null || m.isEmpty() ? null : m;
    }

    public static ItemStack empty(int n) {
        return Io.empty(n);
    }

    /**
     * What makes that mob another kind of its own: a wither skeleton, a wisp of one aspect. Nothing else of the one in the
     * vial counts: not what it wore, not how big it was.
     */
    static NBTTagCompound kind(ItemStack vial) {
        NBTTagCompound k = new NBTTagCompound(), t = vial.getTagCompound();
        String mob = mob(vial);
        if ("Skeleton".equals(mob) && t.getByte("SkeletonType") != 0) k.setByte("SkeletonType", t.getByte("SkeletonType"));
        if ("Thaumcraft.Wisp".equals(mob) && !t.getString("Type").isEmpty()) k.setString("Type", t.getString("Type"));
        return k;
    }

    /** Whether it already makes the loot of exactly that. */
    static boolean same(LootSpawnerTile t, String mob, NBTTagCompound kind) {
        if (t.candidates.size() != 1 || !mob.equals(t.candidates.get(0).type)) return false;
        NBTTagCompound has = t.candidates.get(0).props;
        return kind == null || (has == null ? new NBTTagCompound() : has).equals(kind);
    }

    /** That spawner's data with another mob in it, everything else as it was. */
    static NBTTagCompound with(LootSpawnerTile t, String mob, NBTTagCompound kind) {
        NBTTagCompound nbt = new NBTTagCompound();
        t.writeAll(nbt);
        NBTTagCompound mark = (NBTTagCompound) nbt.getCompoundTag("SpawnData")
            .getCompoundTag(LootSpawnerTile.MARK)
            .copy();
        boolean plain = kind == null || kind.hasNoTags();
        mark.setBoolean("Egg", plain); // no spawn data of its own: dressed as a vanilla spawner would dress it
        NBTTagCompound data = plain ? new NBTTagCompound() : (NBTTagCompound) kind.copy();
        data.setTag(LootSpawnerTile.MARK, mark);
        nbt.setTag("SpawnData", data);
        nbt.removeTag("SpawnPotentials");
        nbt.setString("EntityId", mob);
        return nbt;
    }

    // ---- by hand ------------------------------------------------------------------------------------------------------------

    /** The vial in that place of the player's inventory, into that spawner. */
    static void use(EntityPlayer player, LootSpawnerTile t, int slot) {
        ItemStack vial = player.inventory.getStackInSlot(slot);
        String mob = mob(vial);
        if (mob == null || !LootSpawners.setMob(player, t, mob, kind(vial), "soul vial")) return;
        if (!player.capabilities.isCreativeMode) {
            if (--vial.stackSize <= 0) player.inventory.setInventorySlotContents(slot, null);
            ItemStack back = empty(1);
            if (!player.inventory.addItemStackToInventory(back)) player.dropPlayerItemWithRandomChoice(back, false);
        }
        player.inventoryContainer.detectAndSendChanges();
        if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) ((EntityPlayerMP) player).sendContainerToPlayer(player.openContainer);
    }

    /** From the menu: the first vial in the inventory whose mob it doesn't make already. */
    static void useAny(EntityPlayer player, LootSpawnerTile t) {
        boolean some = false;
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack s = player.inventory.mainInventory[i];
            String mob = mob(s);
            if (mob == null) continue;
            some = true;
            if (same(t, mob, kind(s))) continue;
            use(player, t, i);
            return;
        }
        LootSpawners.tell(player, LootSpawners.text(some ? EnumChatFormatting.GRAY : EnumChatFormatting.RED,
            some ? "It already makes the loot of the mob in your vial." : "Bring a soul vial with a mob in it: right-click the mob with an empty one."));
    }

    // ---- in an Arcane Soul Vessel -------------------------------------------------------------------------------------------

    public static boolean isSpawner(ItemStack s) {
        return s != null && ModBlocks.lootSpawner != null && s.getItem() == Item.getItemFromBlock(ModBlocks.lootSpawner);
    }

    /** One loot spawner item with the vial's mob in it; null when it isn't allowed or makes that already. */
    public static ItemStack reset(ItemStack spawner, ItemStack vial) {
        String mob = mob(vial);
        if (mob == null || !isSpawner(spawner) || !TweaksConfig.lootSpawners || MobLoot.blocked(mob)) return null;
        LootSpawnerTile t = new LootSpawnerTile();
        NBTTagCompound saved = LootSpawners.savedSpawner(spawner);
        NBTTagCompound tag = new NBTTagCompound();
        if (saved == null) t.writeAll(tag); // marks it, as when it is placed
        else tag = (NBTTagCompound) saved.copy();
        t.readFromNBT(tag);
        NBTTagCompound kind = kind(vial);
        if (saved != null && same(t, mob, kind)) return null;
        t.readFromNBT(with(t, mob, kind));
        return LootSpawners.toItem(t);
    }

    /** "Wither Skeleton": as the mob is called, kind and all. */
    static String words(String mob, NBTTagCompound kind) {
        if (kind != null && kind.getByte("SkeletonType") == 1) return "Wither Skeleton";
        String type = kind == null || !"Thaumcraft.Wisp".equals(mob) ? "" : kind.getString("Type");
        return LootSpawners.mobWords(mob) + (type.isEmpty() ? "" : " (" + Character.toUpperCase(type.charAt(0)) + type.substring(1) + ")");
    }

    /** What that spawner makes the loot of (when it is one kind of mob). */
    static String words(LootSpawnerTile t) {
        return t.candidates.size() == 1 ? words(t.candidates.get(0).type, t.candidates.get(0).props) : LootSpawners.mobWords(t.logic()
            .getEntityNameToSpawn());
    }

    static ChatComponentText comp(String mob, NBTTagCompound kind) {
        return new ChatComponentText(words(mob, kind));
    }
}
