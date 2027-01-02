package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/**
 * 2.15.0: a fluid or essentia controller's menu, as a Barrel Controller's ({@link BarrelControllerMenu}): how many
 * barrels it reaches, how full they are in all, what they hold most of, "fill empty barrels" and its look. The state
 * goes out at most twice a second while it is open.
 */
public class TankControllerMenu extends Container implements ValierMenu, SideMenu {

    final TileTankController tile;
    final World world;
    public final int x, y, z;
    // What the screen shows (from the server).
    public int kind, barrels, kinds, empties, max, range, skin;
    public long amount, capacity;
    public boolean fillEmpty, capped;
    /** The kinds held most of: a fluid (FluidStack) or an aspect's tag (String), and how much. */
    public final List<Object> top = new ArrayList<>();
    public final List<Long> topCount = new ArrayList<>();
    private String lastSent;
    private int ticks;

    public TankControllerMenu(TileTankController tile, World world, int x, int y, int z) {
        this.tile = tile;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    boolean server() {
        return tile != null && !world.isRemote;
    }

    private int[] sides = new int[0];

    @Override
    public int[] sides() {
        return sides;
    }

    @Override
    public int[] at() {
        return new int[] { x, y, z };
    }

    @Override
    public int sideKinds() {
        return kind == BlockTankBarrel.FLUID ? StoreSides.FLUIDS : 0;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > 64.0) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public void apply(EntityPlayer player, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !LootSpawners.mayChange(player, world, x, y, z)) return;
        if (action == BarrelControllerMenu.SKIN) tile.setSkin(BarrelSkin.step(tile.skin, a < 0 ? -1 : 1));
        else if (action == StoreSides.SET && tile.sides() != null) tile.sides()
            .set(a, b);
        else if (action == BarrelControllerMenu.FILL) {
            tile.fillEmpty = !tile.fillEmpty;
            tile.markDirty();
            ValierTweaks.LOG.info("{} turned fill empty barrels {} on the {} controller at {} {} {}", player.getCommandSenderName(),
                tile.fillEmpty ? "on" : "off", BlockTankBarrel.KINDS[tile.kind()], x, y, z);
        } else return;
        ticks = 0;
        lastSent = null;
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server() || ticks++ % 10 != 0) return;
        NBTTagCompound t = state();
        String s = t.toString();
        if (s.equals(lastSent)) return;
        lastSent = s;
        for (Object o : crafters) {
            if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
        }
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        ticks = 0;
        detectAndSendChanges();
    }

    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        tile.menuState(t);
        t.setInteger("Kind", tile.kind());
        t.setInteger("Max", TweaksConfig.barrelControllerMax);
        t.setInteger("Range", TweaksConfig.barrelControllerRange);
        t.setBoolean("Fill", tile.fillEmpty);
        t.setBoolean("Capped", tile.capped);
        t.setInteger("Skin", tile.skin);
        if (tile.sides() != null) t.setIntArray("Sides", tile.sides()
            .shown());
        return t;
    }

    @Override
    public void receive(NBTTagCompound t) {
        sides = t.getIntArray("Sides");
        kind = t.getInteger("Kind");
        barrels = t.getInteger("Barrels");
        kinds = t.getInteger("Kinds");
        empties = t.getInteger("Empties");
        amount = t.getLong("Amount");
        capacity = t.getLong("Capacity");
        max = t.getInteger("Max");
        range = t.getInteger("Range");
        fillEmpty = t.getBoolean("Fill");
        capped = t.getBoolean("Capped");
        skin = BarrelSkin.clamp(t.getInteger("Skin"));
        top.clear();
        topCount.clear();
        NBTTagList list = t.getTagList("Top", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound e = list.getCompoundTagAt(i);
            Object what = e.hasKey("Aspect") ? e.getString("Aspect") : FluidStack.loadFluidStackFromNBT(e);
            if (what == null) continue;
            top.add(what);
            topCount.add(e.getLong("Total"));
        }
    }

    public static Object server(EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileTankController) || !LootSpawners.mayChange(player, world, x, y, z)) return null;
        return new TankControllerMenu((TileTankController) te, world, x, y, z);
    }

    public static TankControllerMenu client(EntityPlayer player, World world, int x, int y, int z) {
        return new TankControllerMenu(null, world, x, y, z);
    }
}
