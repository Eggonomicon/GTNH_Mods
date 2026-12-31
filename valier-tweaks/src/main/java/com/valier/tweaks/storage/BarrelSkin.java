package com.valier.tweaks.storage;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.pipe.PipeActionMessage;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Barrel skins (2.4.4): the same Valier Barrel or Barrel Controller in another look. Picked with the Look button in its
 * menu once placed, or before placing: sneak + mouse wheel with the barrel or controller in the hand ({@link Scroll}).
 * Only the look: a skin changes nothing else. It is saved in the block ({@code Skin} in its tile) and in its item when
 * picked up with a wrench or broken ({@value #TAG} at the top of the item's tag, beside what it holds, so empty barrels
 * of one skin still stack). It costs nothing while the game runs: the block's faces pick their textures from it when
 * the chunk is drawn, as they already do for the facing; nothing ticks and nothing more is drawn per frame.
 * Textures: {@code tools/gen_textures.py} ({@code BARREL_SKINS}, same order) and, for Sci-fi (32x32, drawn by Codex),
 * {@code tools/codex_skins.py}; Arcane (2.28.0): {@code tools/arcane_look.py}, its seals of light drawn by {@code
 * client.RenderBarrelBlock}.
 */
public final class BarrelSkin {

    public static final int CLASSIC = 0, DARK = 1, HULL = 2, GILDED = 3, SCIFI = 4, ARCANE = 5, COUNT = 6;
    public static final String[] NAMES = { "Classic", "Dark oak", "Machine hull", "Gilded", "Sci-fi", "Arcane" };
    /** Each skin's part of its texture names: Classic's textures keep their first names. */
    public static final String[] KEYS = { "", "dark_", "hull_", "gilded_", "scifi_", "arcane_" };
    /** The tag holding the skin, in a tile and at the top of an item's tag. */
    public static final String TAG = "Skin";

    private BarrelSkin() {}

    /** A skin this build knows (an unknown one, from a newer build, shows as Classic). */
    public static int clamp(int skin) {
        return skin >= 0 && skin < COUNT ? skin : CLASSIC;
    }

    /** The next skin (step 1) or the one before (step -1), round the list. */
    public static int step(int skin, int step) {
        return Math.floorMod(clamp(skin) + step, COUNT);
    }

    /**
     * Whether a skin's front has the big layout: the item drawn larger and the count on a dark strip low on the face,
     * no label panel (Sci-fi). The others have the recessed label panel.
     */
    public static boolean bigFront(int skin) {
        return skin == SCIFI;
    }

    /** An item's skin (Classic when it has none). */
    public static int of(ItemStack s) {
        return s != null && s.hasTagCompound() ? clamp(
            s.getTagCompound()
                .getByte(TAG))
            : CLASSIC;
    }

    /**
     * Gives an item a skin (Classic takes the tag off, and the whole tag when nothing else is in it); the item back.
     */
    public static ItemStack set(ItemStack s, int skin) {
        skin = clamp(skin);
        if (skin != CLASSIC) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound()
                .setByte(TAG, (byte) skin);
        } else if (s.hasTagCompound()) {
            s.getTagCompound()
                .removeTag(TAG);
            if (s.getTagCompound()
                .hasNoTags()) s.setTagCompound(null);
        }
        return s;
    }

    /** Whether an item is a barrel or a Barrel Controller (the items that have skins). */
    public static boolean skinned(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (s.getItem() == Item.getItemFromBlock(ModBlocks.barrel) || s.getItem() == Item.getItemFromBlock(ModBlocks.barrelController)) return true;
        net.minecraft.block.Block b = net.minecraft.block.Block.getBlockFromItem(s.getItem());
        return b instanceof BlockTankBarrel || b instanceof BlockTankController; // 2.14.0, 2.15.0
    }

    /**
     * Sneak + mouse wheel with a barrel or controller in the hand (server): the whole held stack takes the next skin
     * (dir 1) or the one before (dir -1). Anything else in the hand: nothing. True when it changed.
     */
    public static boolean scrollHeld(EntityPlayerMP p, int dir) {
        ItemStack held = p.getHeldItem();
        if (!skinned(held) || dir == 0) return false;
        set(held, step(of(held), dir < 0 ? -1 : 1));
        p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    /** Writes a skin to a tile's tag (nothing for Classic: old saves and new ones read the same). */
    static void write(NBTTagCompound nbt, int skin) {
        if (skin != CLASSIC) nbt.setByte(TAG, (byte) skin);
    }

    static int read(NBTTagCompound nbt) {
        return clamp(nbt.getByte(TAG));
    }

    /** Sneak + mouse wheel with a barrel or controller in the hand: its look, before it is placed (client to server). */
    public static final class Scroll implements IMessage {

        int dir;

        public Scroll() {}

        public Scroll(int dir) {
            this.dir = dir;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            dir = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(dir);
        }

        public static final class Handler implements IMessageHandler<Scroll, IMessage> {

            @Override
            public IMessage onMessage(Scroll m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                PipeActionMessage.TASKS.add(() -> scrollHeld(p, m.dir)); // on the server's thread
                return null;
            }
        }
    }
}
