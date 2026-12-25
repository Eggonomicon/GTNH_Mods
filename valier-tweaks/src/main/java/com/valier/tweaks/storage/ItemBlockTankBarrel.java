package com.valier.tweaks.storage;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/**
 * 2.14.0: a fluid or essentia barrel as an item (metadata: its tier). Picked up with a wrench or broken, it holds what
 * the barrel held, its channel ({@value TankBarrelClicks#ITEM_TAG}) and its skin; placed, it has them again.
 */
public class ItemBlockTankBarrel extends ItemBlock {

    public ItemBlockTankBarrel(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    int kind() {
        return ((BlockTankBarrel) field_150939_a).kind;
    }

    @Override
    public int getMetadata(int damage) {
        return BlockTankBarrel.tier(damage);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + BlockTankBarrel.tier(stack.getItemDamage());
    }

    /** One per stack when it holds something (so contents never merge). */
    @Override
    public int getItemStackLimit(ItemStack stack) {
        return tag(stack) != null ? 1 : 64;
    }

    static NBTTagCompound tag(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(TankBarrelClicks.ITEM_TAG) ? stack.getTagCompound()
                .getCompoundTag(TankBarrelClicks.ITEM_TAG) : null;
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy,
        float hz, int meta) {
        if (!super.placeBlockAt(stack, player, world, x, y, z, side, hx, hy, hz, meta)) return false;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileTankBarrel)) return true;
        TileTankBarrel t = (TileTankBarrel) te;
        t.skin = BarrelSkin.of(stack); // both sides: the placer's computer draws its look straight away
        if (world.isRemote) return true;
        t.tier = BlockTankBarrel.tier(stack.getItemDamage());
        t.owner = player == null ? null : player.getUniqueID();
        // If Forge undoes this placement, the block goes without dropping anything (restoringBlockSnapshots) and the
        // player keeps the item as it was: nothing is doubled.
        NBTTagCompound tag = tag(stack);
        if (tag != null) t.own.read(tag);
        t.store()
            .changed();
        if (tag != null && !tag.getString("Channel")
            .isEmpty()) {
            // Joining a channel moves what it holds into it: only once Forge can't undo the placement any more.
            if (world.captureBlockSnapshots) BarrelSync.placed(t, (NBTTagCompound) tag.copy(), player);
            else rejoin(t, tag, player);
        }
        return true;
    }

    /** A placed barrel goes back on the channel its item names (in its placer's team). */
    static void rejoin(TileTankBarrel t, NBTTagCompound tag, EntityPlayer player) {
        String channel = tag.getString("Channel"), scope = tag.getString("Scope");
        TankChannels d = TankChannels.get();
        // Its placer's team (an item carried out of another team's place doesn't open their channel).
        String in = t.owner != null || scope.isEmpty() ? t.scopeOf(null) : scope;
        String why = d == null ? "the channels aren't loaded" : d.join(t, in, channel);
        if (why != null && player != null) BarrelClicks.tell(player, EnumChatFormatting.RED, "Not linked to \"" + channel + "\": " + why);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        int t = BlockTankBarrel.tier(stack.getItemDamage());
        boolean fluid = kind() == BlockTankBarrel.FLUID;
        long cap = BarrelTier.stacks(t) * (fluid ? 1000L : 8L);
        list.add(EnumChatFormatting.GRAY + "Holds " + TankBarrelClicks.amountText(kind(), cap) + " of one "
            + (fluid ? "fluid or gas." : "aspect."));
        NBTTagCompound tag = tag(stack);
        if (tag != null) {
            String what = fluid ? fluidName(tag) : Essence.aspectName(tag.getString("Aspect"));
            long n = tag.getLong("Amount");
            if (!what.isEmpty() && n > 0) list.add(EnumChatFormatting.YELLOW + TankBarrelClicks.amountText(kind(), n) + " of " + what);
            if (tag.getBoolean("Locked")) list.add(EnumChatFormatting.AQUA + "Locked to " + (what.isEmpty() ? "its contents" : what));
            if (tag.getBoolean("Void")) list.add(EnumChatFormatting.LIGHT_PURPLE + "Voids what doesn't fit");
            if (!tag.getString("Channel")
                .isEmpty()) list.add(EnumChatFormatting.LIGHT_PURPLE + "Rejoins channel \"" + tag.getString("Channel") + "\" when placed");
        }
        int skin = BarrelSkin.of(stack);
        if (skin != BarrelSkin.CLASSIC) list.add(EnumChatFormatting.GRAY + "Look: " + BarrelSkin.NAMES[skin]);
        list.add(EnumChatFormatting.DARK_GRAY + (fluid ? "Right-click with a bucket, cell or tank: fill or empty it."
            : "Right-click with a phial: fill or empty it."));
        list.add(EnumChatFormatting.DARK_GRAY + (fluid ? "Pipes, AE2 and machines use every side." : "Tubes, AE2 and infusion use it as a jar."));
        list.add(EnumChatFormatting.DARK_GRAY + "Sneak + right-click, empty hand: its menu.");
        list.add(EnumChatFormatting.DARK_GRAY + "Sneak + mouse wheel in the hand: its look.");
    }

    static String fluidName(NBTTagCompound tag) {
        if (!tag.hasKey("Fluid", 10)) return "";
        net.minecraftforge.fluids.FluidStack f = net.minecraftforge.fluids.FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("Fluid"));
        return f == null ? "" : f.getLocalizedName();
    }
}
