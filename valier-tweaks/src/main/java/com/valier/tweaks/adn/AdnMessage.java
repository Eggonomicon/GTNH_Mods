package com.valier.tweaks.adn;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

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
    /** An Envoy can make it. */
    boolean[] made;
    /** Null when the player's computer has it already. What a new number stands for: an ItemStack, a FluidStack or an aspect's tag. */
    Object[] items;

    public AdnMessage() {}

    AdnMessage(int window, boolean fresh, int size) {
        this.window = window;
        this.fresh = fresh;
        ids = new int[size];
        counts = new long[size];
        made = new boolean[size];
        items = new Object[size];
    }

    void add(int id, long count, Object item) {
        add(id, count, false, item);
    }

    void add(int id, long count, boolean make, Object item) {
        made[n] = make;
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
            long c = counts[i] << 1 | (made[i] ? 1 : 0);
            for (; (c & ~0x7FL) != 0; c >>>= 7) b.writeByte((int) (c & 0x7F | 0x80));
            b.writeByte((int) c);
            if (items[i] == null) continue;
            NBTTagCompound tag = null;
            if (items[i] instanceof ItemStack) {
                ItemStack s = (ItemStack) items[i];
                b.writeByte(AdnKey.ITEM);
                ByteBufUtils.writeVarInt(b, Item.getIdFromItem(s.getItem()), 5);
                b.writeShort(s.getItemDamage());
                tag = s.getTagCompound();
            } else if (items[i] instanceof FluidStack) {
                b.writeByte(AdnKey.FLUID);
                ByteBufUtils.writeUTF8String(b, ((FluidStack) items[i]).getFluid()
                    .getName());
                tag = ((FluidStack) items[i]).tag;
            } else {
                b.writeByte(AdnKey.ESSENTIA);
                ByteBufUtils.writeUTF8String(b, (String) items[i]);
            }
            b.writeBoolean(tag != null);
            if (tag != null) ByteBufUtils.writeTag(b, tag);
        }
    }

    @Override
    public void fromBytes(ByteBuf b) {
        window = b.readInt();
        fresh = b.readBoolean();
        int size = ByteBufUtils.readVarInt(b, 5);
        ids = new int[size];
        counts = new long[size];
        made = new boolean[size];
        items = new Object[size];
        for (n = 0; n < size; n++) {
            int id = ByteBufUtils.readVarInt(b, 5);
            ids[n] = id >>> 1;
            long c = 0;
            for (int shift = 0;; shift += 7) {
                byte x = b.readByte();
                c |= (long) (x & 0x7F) << shift;
                if (x >= 0) break;
            }
            counts[n] = c >>> 1;
            made[n] = (c & 1) != 0;
            if ((id & 1) == 0) continue;
            int kind = b.readByte();
            Item item = kind == AdnKey.ITEM ? Item.getItemById(ByteBufUtils.readVarInt(b, 5)) : null;
            int damage = kind == AdnKey.ITEM ? b.readShort() : 0;
            String name = kind == AdnKey.ITEM ? null : ByteBufUtils.readUTF8String(b);
            NBTTagCompound tag = b.readBoolean() ? ByteBufUtils.readTag(b) : null;
            if (item != null) {
                ItemStack s = new ItemStack(item, 1, damage);
                s.setTagCompound(tag);
                items[n] = s;
            } else if (kind == AdnKey.FLUID && FluidRegistry.getFluid(name) != null) {
                FluidStack f = new FluidStack(FluidRegistry.getFluid(name), 1000);
                f.tag = tag;
                items[n] = f;
            } else if (kind == AdnKey.ESSENTIA) items[n] = name;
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

    /** Player to server: the key for the Far Glass was pressed. */
    public static class Open implements IMessage {

        /** The network; how it is set; its magnet on or off, without a menu. */
        public static final int GLASS = 0, SETTINGS = 1, MAGNET = 2;
        int what;

        public Open() {}

        public Open(int what) {
            this.what = what;
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeByte(what);
        }

        @Override
        public void fromBytes(ByteBuf b) {
            what = b.readByte();
        }

        public static class Handler implements IMessageHandler<Open, IMessage> {

            @Override
            public IMessage onMessage(Open m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                PipeActionMessage.TASKS.add(() -> {
                    if (m.what == MAGNET) {
                        FarHand.toggle(p);
                        return;
                    }
                    int at = p.openContainer == p.inventoryContainer ? ItemFarGlass.find(p) : p.openContainer instanceof FarMenu ? ((FarMenu) p.openContainer).at
                        : p.openContainer instanceof GlassMenu ? ((GlassMenu) p.openContainer).held : -1;
                    if (at >= 0 && p.inventory.getStackInSlot(at) != null && p.inventory.getStackInSlot(at)
                        .getItem() instanceof ItemFarGlass) p.openGui(com.valier.tweaks.ValierTweaks.instance, m.what == SETTINGS ? com.valier.tweaks.ValierGui.FAR : com.valier.tweaks.ValierGui.HAND, p.worldObj, at, 0, 0);
                });
                return null;
            }
        }
    }

    /** Player to server: a recipe picked in NEI for an Envoy: its ingredients, each with what else may go there, and what it makes. */
    public static class Write implements IMessage {

        public static final int EACH = 16;
        int window;
        NBTTagCompound recipe;

        public Write() {}

        public Write(int window, NBTTagCompound recipe) {
            this.window = window;
            this.recipe = recipe;
        }

        /** An ingredient that may be any of those (the first is the one shown), n of it: 0 when it is not used up. */
        public static NBTTagCompound in(long n, Object... any) {
            NBTTagCompound t = new NBTTagCompound();
            net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
            for (Object o : any) if (o != null && l.tagCount() < EACH) l.appendTag(out(1, o));
            t.setTag("Alts", l);
            t.setLong("N", n);
            return t;
        }

        public static NBTTagCompound out(long n, Object o) {
            return AdnKey.any(o)
                .write(n);
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeInt(window);
            ByteBufUtils.writeTag(b, recipe);
        }

        @Override
        public void fromBytes(ByteBuf b) {
            window = b.readInt();
            recipe = ByteBufUtils.readTag(b);
        }

        public static class Handler implements IMessageHandler<Write, IMessage> {

            @Override
            public IMessage onMessage(Write m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                if (m.recipe != null) PipeActionMessage.TASKS.add(() -> {
                    if (p.openContainer instanceof EnvoyMenu && p.openContainer.windowId == m.window) ((EnvoyMenu) p.openContainer).write(p, m.recipe);
                });
                return null;
            }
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
