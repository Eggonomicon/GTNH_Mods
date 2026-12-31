package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** 2.26.0: how a carried Far Glass is set: its magnet with a filter, and whether it fills up the hand ({@link FarHand}). */
public class FarMenu extends Container implements ValierMenu {

    /** a = the magnet's mode; b's bits: 1 all but what is shown, 2 fill up the hand. a = a place of the filter that gets what is held. */
    public static final int SET = 74, FILTER = 75;

    private final EntityPlayer player;
    final int at;
    public NBTTagCompound state = new NBTTagCompound();
    private String last;

    public FarMenu(EntityPlayer p, int at) {
        player = p;
        this.at = at;
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(p.inventory, 9 + i, 8 + i % 9 * 18, 122 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(p.inventory, i, 8 + i * 18, 180));
    }

    /** For the pictures: its magnet on, all but these. */
    public static void show(ItemStack glass, ItemStack... but) {
        FarHand.magnet(glass, FarHand.NET_BAG);
        for (int i = 0; i < but.length; i++) FarHand.filter(glass, i, but[i]);
        FarHand.tag(glass)
            .setBoolean(FarHand.EXCEPT, true);
        FarHand.tag(glass)
            .setBoolean(FarHand.REFILL, true);
    }

    /** Null when no Far Glass lies there. */
    public static FarMenu open(EntityPlayer p, int at) {
        return at < 0 || at >= 36 || glass(p, at) == null ? null : new FarMenu(p, at);
    }

    private static ItemStack glass(EntityPlayer p, int at) {
        ItemStack s = p.inventory.mainInventory[at];
        return s != null && s.getItem() instanceof ItemFarGlass ? s : null;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return p == player && (p.worldObj.isRemote || glass(p, at) != null);
    }

    /** It stays where it is while its menu is open. */
    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer p) {
        int own = at < 9 ? 27 + at : at - 9;
        return slot == own || mode == 2 && button == at ? null : super.slotClick(slot, button, mode, p);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        return null;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        ItemStack s = p.worldObj.isRemote || !canInteractWith(p) ? null : glass(p, at);
        if (s == null) return;
        if (action == SET) {
            FarHand.magnet(s, a);
            FarHand.tag(s)
                .setBoolean(FarHand.EXCEPT, (b & 1) != 0);
            FarHand.tag(s)
                .setBoolean(FarHand.REFILL, (b & 2) != 0);
        } else if (action == FILTER) FarHand.filter(s, a, p.inventory.getItemStack());
        else return;
        p.inventory.markDirty();
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        ItemStack s = player.worldObj.isRemote ? null : glass(player, at);
        if (s == null) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Magnet", FarHand.magnet(s));
        t.setBoolean("Except", FarHand.tag(s)
            .getBoolean(FarHand.EXCEPT));
        t.setBoolean("Refill", FarHand.tag(s)
            .getBoolean(FarHand.REFILL));
        t.setString("Net", ItemFarGlass.net(s));
        t.setBoolean("On", FarHand.net(s, player) != null);
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        for (ItemStack f : FarHand.filter(s)) l.appendTag(f == null ? new NBTTagCompound() : f.writeToNBT(new NBTTagCompound()));
        t.setTag("Filter", l);
        String now = t.toString();
        if (now.equals(last)) return;
        last = now;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        last = null;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        state = t;
    }
}
