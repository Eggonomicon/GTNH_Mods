package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.pipe.TeamScope;

/**
 * What a player looks into from the hand: their team's network through a Far Glass, or one folio by itself. It is never a
 * block. Its crafting grid is part of the item, so nothing in it is lost when the menu closes, however that comes about.
 */
final class HandGlass extends TileGlass {

    private final EntityPlayer player;
    final int at;
    private ItemStack opened;
    /** A folio's own network, or null: a Far Glass. */
    private final AdnNet alone;
    private final Folio book;

    private HandGlass(EntityPlayer p, int at, ItemStack s, Folio f) {
        player = p;
        this.at = at;
        opened = s;
        book = f;
        yCoord = -1;
        setWorldObj(p.worldObj);
        NBTTagCompound t = s.getTagCompound();
        if (t != null) grid(t.getTagList("Matrix", 10));
        if (f == null) {
            alone = null;
            net = ItemFarGlass.net(s);
            scope = String.valueOf(TeamScope.of(p.getUniqueID()));
            return;
        }
        net = "Folio";
        alone = new AdnNet("", net);
        alone.loom = AdnNets.place(this);
        alone.mount(f);
    }

    /** The menu of what lies in that slot of the player's inventory, or null. */
    static GlassMenu open(EntityPlayer p, int at) {
        ItemStack s = at < 0 || at >= 36 ? null : p.inventory.getStackInSlot(at);
        if (s == null) return null;
        Folio f = null;
        if (s.getItem() instanceof ItemFolio) {
            f = Folios.open(ItemFolio.id(s, true), s.getItemDamage());
            if (f.broken || f.net != null) {
                BlockAdn.tell(p, EnumChatFormatting.RED, f.broken ? "This folio's contents can't be read (see the server log)." : "This folio is open elsewhere already.");
                return null;
            }
            if (f.tier != FolioTier.clamp(s.getItemDamage())) {
                f.tier = FolioTier.clamp(s.getItemDamage());
                f.changed();
            }
        } else if (!(s.getItem() instanceof ItemFarGlass)) return null;
        return new GlassMenu(new HandGlass(p, at, s, f), p, p.worldObj, 0, -1, 0, at);
    }

    boolean folio() {
        return book != null;
    }

    /**
     * It lies where it lay. After a right-click the game puts an equal copy into the hand (NetHandlerPlayServer), so an equal
     * stack is still this one.
     */
    boolean still() {
        ItemStack now = player.inventory.getStackInSlot(at);
        if (now == null || player.isDead) return false;
        if (now != opened) {
            if (!ItemStack.areItemStacksEqual(now, opened)) return false;
            opened = now;
        }
        if (book != null) return book.net == alone;
        scope = String.valueOf(TeamScope.of(player.getUniqueID()));
        return true;
    }

    @Override
    AdnNet network() {
        return alone != null ? alone : super.network();
    }

    @Override
    public void rename(String to) {
        if (alone != null || !still()) return;
        to = clean(to);
        if (to.isEmpty() || to.equals(net)) return;
        net = to;
        ItemFarGlass.net(opened, to);
    }

    @Override
    void matrixChanged() {
        if (still()) {
            NBTTagList l = grid();
            if (opened.getTagCompound() == null) opened.setTagCompound(new NBTTagCompound());
            if (l.tagCount() > 0) opened.getTagCompound()
                .setTag("Matrix", l);
            else opened.getTagCompound()
                .removeTag("Matrix");
            player.inventory.markDirty();
        }
        super.matrixChanged();
    }

    @Override
    void saveSoon() {}

    void close() {
        if (book == null) return;
        if (book.net == alone) alone.unmount(book);
        if (still0()) ItemFolio.sum(opened);
    }

    private boolean still0() {
        ItemStack now = player.inventory.getStackInSlot(at);
        if (now != opened && !ItemStack.areItemStacksEqual(now, opened)) return false;
        opened = now;
        return now != null;
    }
}
