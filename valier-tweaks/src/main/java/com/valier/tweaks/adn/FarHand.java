package com.valier.tweaks.adn;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerPickupXpEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.tweaks.pipe.TeamScope;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 2.26.0: what a carried Far Glass does by itself: its magnet takes in what lies round its holder, and it fills up the stack in
 * the hand as that is used. Both are off until the player switches them on; how they are set is written on the item.
 */
public final class FarHand {

    /** What lies there goes into the network and what has no room there into the bag; into the network only; into the bag only. */
    public static final int OFF = 0, NET_BAG = 1, NET = 2, BAG = 3, MODES = 4, FILTER = 9;
    /** Blocks to every side, and ticks between two looks. */
    static final int REACH = 16, EVERY = 5;
    static final String MAGNET = "Magnet", LAST = "MagnetLast", REFILL = "Refill", EXCEPT = "Except", LIST = "MagnetFilter";

    static NBTTagCompound tag(ItemStack s) {
        if (s.getTagCompound() == null) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    static int magnet(ItemStack s) {
        return s.getTagCompound() == null ? OFF : s.getTagCompound()
            .getByte(MAGNET);
    }

    static void magnet(ItemStack s, int mode) {
        mode = Math.floorMod(mode, MODES);
        if (mode != OFF) tag(s).setByte(LAST, (byte) mode);
        tag(s).setByte(MAGNET, (byte) mode);
    }

    static ItemStack[] filter(ItemStack s) {
        ItemStack[] out = new ItemStack[FILTER];
        NBTTagList l = s.getTagCompound() == null ? new NBTTagList() : s.getTagCompound()
            .getTagList(LIST, 10);
        for (int i = 0; i < l.tagCount(); i++) {
            int at = l.getCompoundTagAt(i)
                .getByte("Slot");
            if (at >= 0 && at < FILTER) out[at] = ItemStack.loadItemStackFromNBT(l.getCompoundTagAt(i));
        }
        return out;
    }

    static void filter(ItemStack s, int at, ItemStack what) {
        if (at < 0 || at >= FILTER) return;
        ItemStack[] now = filter(s);
        now[at] = what == null ? null : new ItemStack(what.getItem(), 1, what.getItemDamage());
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < FILTER; i++) if (now[i] != null) {
            NBTTagCompound t = now[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        tag(s).setTag(LIST, l);
    }

    /** Its key: on as it was last, or off. */
    static void toggle(EntityPlayer p) {
        int at = ItemFarGlass.find(p);
        if (at < 0) return;
        ItemStack s = p.inventory.mainInventory[at];
        int last = tag(s).getByte(LAST);
        magnet(s, magnet(s) != OFF ? OFF : last == OFF ? NET_BAG : last);
        BlockAdn.tell(p, EnumChatFormatting.AQUA, "Far Glass: " + WORDS[magnet(s)] + ".");
    }

    public static final String[] WORDS = { "magnet off", "magnet on, into the network, the rest into your bag", "magnet on, into the network only", "magnet on, into your bag only" };

    /** The network a Far Glass looks into in that player's hands, when it works. */
    static AdnNet net(ItemStack glass, EntityPlayer p) {
        AdnNet n = AdnNets.of(String.valueOf(TeamScope.of(p.getUniqueID())), ItemFarGlass.net(glass));
        return n.on() ? n : null;
    }

    // ---- the magnet --------------------------------------------------------------------------------------------------------

    /** Every tick while it is carried: off, it looks at one number. */
    static void carried(ItemStack glass, World w, Entity e) {
        if (w.isRemote || magnet(glass) == OFF || e.ticksExisted % EVERY != 0 || !(e instanceof EntityPlayerMP) || e.isSneaking() || e.isDead) return;
        pull(glass, w, (EntityPlayer) e);
    }

    /** Looks through the chunks' own lists; nothing else is asked until something lies there. */
    static int pull(ItemStack glass, World w, EntityPlayer p) {
        int mode = magnet(glass), took = 0;
        double x = p.posX, y = p.posY, z = p.posZ;
        int from = Math.max(0, (int) Math.floor(y - REACH) - 2 >> 4), to = (int) Math.floor(y + REACH) + 2 >> 4;
        ItemStack[] filter = null;
        AdnNet n = null;
        for (int cx = (int) Math.floor(x - REACH) >> 4; cx <= (int) Math.floor(x + REACH) >> 4; cx++) for (int cz = (int) Math.floor(z - REACH) >> 4; cz <= (int) Math.floor(z + REACH) >> 4; cz++) {
            if (!w.blockExists(cx << 4, 64, cz << 4)) continue;
            List<?>[] l = w.getChunkFromChunkCoords(cx, cz).entityLists;
            Boolean may = null;
            for (int s = from; s <= to && s < l.length; s++) for (int i = l[s].size() - 1; i >= 0; i--) {
                if (i >= l[s].size()) continue;
                Entity e = (Entity) l[s].get(i);
                boolean orb = e instanceof EntityXPOrb;
                if (!orb && !(e instanceof EntityItem) || e.isDead || Math.abs(e.posX - x) > REACH || Math.abs(e.posY - y) > REACH || Math.abs(e.posZ - z) > REACH) continue;
                if (orb ? ((EntityXPOrb) e).field_70532_c > 0 : ((EntityItem) e).delayBeforeCanPickup > 0) continue;
                if (w.playerEntities.size() > 1 && nearer(w, e, p)) continue;
                if (may == null) may = TeamScope.mayUse(p.getUniqueID(), w, cx << 4, cz << 4);
                if (!may) break;
                if (orb) {
                    orb((EntityXPOrb) e, p);
                    continue;
                }
                if (e.getEntityData()
                    .getBoolean("PreventRemoteMovement") || e.getClass()
                        .getName()
                        .startsWith("appeng.")) continue; // what other mods show floating
                if (filter == null) {
                    filter = filter(glass);
                    n = mode == BAG ? null : net(glass, p);
                }
                if (take((EntityItem) e, p, mode, n, filter, tag(glass).getBoolean(EXCEPT))) took++;
            }
        }
        if (took > 0) w.playSoundAtEntity(p, "random.pop", .15F, 1.4F + w.rand.nextFloat() * .4F);
        return took;
    }

    private static boolean nearer(World w, Entity e, EntityPlayer p) {
        double d = e.getDistanceSqToEntity(p);
        for (Object o : w.playerEntities) if (o != p && !((EntityPlayer) o).isDead && ((EntityPlayer) o).getDistanceSqToEntity(e) < d) return true;
        return false;
    }

    private static boolean wanted(ItemStack s, ItemStack[] filter, boolean except) {
        boolean any = false, named = false;
        for (ItemStack f : filter) if (f != null) {
            any = true;
            if (f.getItem() == s.getItem() && (f.getItemDamage() == s.getItemDamage() || f.isItemStackDamageable())) named = true;
        }
        return !any || named != except;
    }

    private static boolean take(EntityItem e, EntityPlayer p, int mode, AdnNet n, ItemStack[] filter, boolean except) {
        ItemStack s = e.getEntityItem();
        if (s == null || s.getItem() == null || s.stackSize <= 0 || !wanted(s, filter, except)) return false;
        if (mode == NET && (n == null || n.insert(s, 1, true) <= 0)) return false;
        int had = s.stackSize;
        if (MinecraftForge.EVENT_BUS.post(new EntityItemPickupEvent(p, e))) return false; // another mod says no
        if (e.isDead) return true;
        s = e.getEntityItem(); // a bag may have taken some of it
        ItemStack left = s == null || s.stackSize <= 0 ? null : s.copy();
        if (left != null && n != null) left.stackSize -= (int) n.insert(left, left.stackSize, false);
        if (left != null && left.stackSize > 0 && mode != NET) p.inventory.addItemStackToInventory(left);
        if (left == null || left.stackSize <= 0) {
            e.setDead();
            return true;
        }
        if (left.stackSize == had) return false;
        e.setEntityItemStack(left);
        return true;
    }

    private static void orb(EntityXPOrb e, EntityPlayer p) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerPickupXpEvent(p, e))) return;
        p.worldObj.playSoundAtEntity(p, "random.orb", .1F, .5F * ((p.worldObj.rand.nextFloat() - p.worldObj.rand.nextFloat()) * .7F + 1.8F));
        p.addExperience(e.xpValue);
        e.setDead();
    }

    // ---- filling up the hand ------------------------------------------------------------------------------------------------

    /** After a block was set or food eaten; at the end of the tick, when the stack is what it will be. */
    private static void used(EntityPlayer p, ItemStack what) {
        if (!(p instanceof EntityPlayerMP) || p.capabilities.isCreativeMode || what == null || what.getItem() == null) return;
        int glass = refills(p);
        if (glass < 0) return;
        int slot = p.inventory.currentItem;
        AdnKey k = AdnKey.of(what)
            .kept();
        AdnNets.later(() -> refill(p, slot, k));
    }

    private static int refills(EntityPlayer p) {
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (s != null && s.getItem() instanceof ItemFarGlass && s.getTagCompound() != null && s.getTagCompound()
                .getBoolean(REFILL)) return i;
        }
        return -1;
    }

    /** The stack in that slot is full again, if it is still that thing (or was used up) and the network has more. */
    static int refill(EntityPlayer p, int slot, AdnKey k) {
        int glass = p.isDead ? -1 : refills(p);
        if (glass < 0 || glass == slot) return 0;
        ItemStack now = p.inventory.mainInventory[slot];
        if (now != null && !AdnKey.of(now)
            .equals(k)) return 0;
        int have = now == null ? 0 : now.stackSize, need = k.stack(1)
            .getMaxStackSize() - have;
        AdnNet n = need <= 0 ? null : net(p.inventory.mainInventory[glass], p);
        int got = n == null ? 0 : (int) n.take(k, need, false);
        if (got > 0) p.inventory.mainInventory[slot] = k.stack(have + got);
        return got;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void placed(BlockEvent.PlaceEvent e) {
        if (!e.world.isRemote) used(e.player, e.itemInHand);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void eaten(PlayerUseItemEvent.Finish e) {
        if (!e.entityPlayer.worldObj.isRemote) used(e.entityPlayer, e.item);
    }
}
