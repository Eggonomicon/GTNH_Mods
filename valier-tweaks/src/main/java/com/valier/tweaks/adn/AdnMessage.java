package com.valier.tweaks.adn;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.tweaks.pipe.PipeActionMessage;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to player: kinds in the network an open Scrying Glass shows: a number each, with the item only the first time. */
public class AdnMessage implements IMessage {

    int window, n;
    /** Everything known is forgotten first. */
    boolean fresh;
    int[] ids;
    long[] counts;
    /** The item, or null when the player's computer has it already. */
    ItemStack[] items;

    public AdnMessage() {}

    AdnMessage(int window, boolean fresh, int size) {
        this.window = window;
        this.fresh = fresh;
        ids = new int[size];
        counts = new long[size];
        items = new ItemStack[size];
    }

    void add(int id, long count, ItemStack item) {
        ids[n] = id;
        counts[n] = count;
        items[n++] = item;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(window);
        b.writeBoolean(fresh);
        ByteBufUtils.writeVarInt(b, n, 5);
        for (int i = 0; i < n; i++) {
            ByteBufUtils.writeVarInt(b, items[i] == null ? ids[i] << 1 : ids[i] << 1 | 1, 5);
            long c = counts[i];
            for (; (c & ~0x7FL) != 0; c >>>= 7) b.writeByte((int) (c & 0x7F | 0x80));
            b.writeByte((int) c);
            if (items[i] == null) continue;
            ByteBufUtils.writeVarInt(b, Item.getIdFromItem(items[i].getItem()), 5);
            b.writeShort(items[i].getItemDamage());
            b.writeBoolean(items[i].hasTagCompound());
            if (items[i].hasTagCompound()) ByteBufUtils.writeTag(b, items[i].getTagCompound());
        }
    }

    @Override
    public void fromBytes(ByteBuf b) {
        window = b.readInt();
        fresh = b.readBoolean();
        int size = ByteBufUtils.readVarInt(b, 5);
        ids = new int[size];
        counts = new long[size];
        items = new ItemStack[size];
        for (n = 0; n < size; n++) {
            int id = ByteBufUtils.readVarInt(b, 5);
            ids[n] = id >>> 1;
            long c = 0;
            for (int shift = 0;; shift += 7) {
                byte x = b.readByte();
                c |= (long) (x & 0x7F) << shift;
                if (x >= 0) break;
            }
            counts[n] = c;
            if ((id & 1) == 0) continue;
            Item item = Item.getItemById(ByteBufUtils.readVarInt(b, 5));
            int damage = b.readShort();
            net.minecraft.nbt.NBTTagCompound tag = b.readBoolean() ? ByteBufUtils.readTag(b) : null;
            if (item == null) continue;
            items[n] = new ItemStack(item, 1, damage);
            items[n].setTagCompound(tag);
        }
    }

    /** Players' computers only. */
    public static class Handler implements IMessageHandler<AdnMessage, IMessage> {

        @Override
        public IMessage onMessage(AdnMessage m, MessageContext ctx) {
            Client.receive(m);
            return null;
        }
    }

    static final class Client {

        static void receive(AdnMessage m) {
            Minecraft mc = Minecraft.getMinecraft();
            mc.func_152344_a(() -> {
                if (mc.thePlayer != null && mc.thePlayer.openContainer instanceof GlassMenu && mc.thePlayer.openContainer.windowId == m.window)
                    ((GlassMenu) mc.thePlayer.openContainer).heard(m);
            });
        }
    }

    /** Player to server: a recipe picked in NEI: for each of the nine slots, the items that may go there. */
    public static class Recipe implements IMessage {

        static final int EACH = 12;
        int window;
        ItemStack[][] slots = new ItemStack[9][];

        public Recipe() {}

        public Recipe(int window, ItemStack[][] slots) {
            this.window = window;
            this.slots = slots;
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeInt(window);
            for (int i = 0; i < 9; i++) {
                int n = slots[i] == null ? 0 : Math.min(EACH, slots[i].length);
                b.writeByte(n);
                for (int k = 0; k < n; k++) ByteBufUtils.writeItemStack(b, slots[i][k]);
            }
        }

        @Override
        public void fromBytes(ByteBuf b) {
            window = b.readInt();
            for (int i = 0; i < 9; i++) {
                int n = b.readByte();
                if (n < 0 || n > EACH) throw new IllegalArgumentException();
                slots[i] = new ItemStack[n];
                for (int k = 0; k < n; k++) slots[i][k] = ByteBufUtils.readItemStack(b);
            }
        }

        public static class Handler implements IMessageHandler<Recipe, IMessage> {

            @Override
            public IMessage onMessage(Recipe m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                PipeActionMessage.TASKS.add(() -> {
                    if (p.openContainer instanceof GlassMenu && p.openContainer.windowId == m.window && p.openContainer.canInteractWith(p))
                        ((GlassMenu) p.openContainer).lay(p, m.slots);
                });
                return null;
            }
        }
    }
}
