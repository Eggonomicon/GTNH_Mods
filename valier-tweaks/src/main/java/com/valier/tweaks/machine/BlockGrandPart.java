package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.22.0: what the large machines are built of ({@link GrandShape}), and their hatches; metadata as {@link BlockMachinePart}'s.
 * A hatch goes where a service casing does, and lets only its own kind of thing through ({@link TileMachineHatch}).
 */
public class BlockGrandPart extends BlockMachinePart {

    public static final String[] PARTS = { "grand_casing", "grand_frame", "grand_sight_frame", "grand_spindle", "grand_service_casing", "coke_lining", "firebrick_lining", "kiln_tap" };
    public static final String[] HATCHES = { "hatch_item_input", "hatch_item_output", "hatch_fluid_input", "hatch_fluid_output", "hatch_essentia", "hatch_energy",
        "hatch_maintenance" };
    /** Their models' names. */
    public static final String[] PART_ART = { "arcane_casing", "reinforced_brass_frame", "arcane_sight_frame", "spindle_housing", "service_casing", "coke_lining", "firebrick_lining", "kiln_tap" };
    public static final int ITEM_IN = 0, ITEM_OUT = 1, FLUID_IN = 2, FLUID_OUT = 3, ESSENTIA = 4, ENERGY = 5, MAINTENANCE = 6;

    /** Their look ({@code client/RenderGrandMachine}); set there. */
    public static int renderId;

    public final boolean hatches;

    public BlockGrandPart(boolean hatches) {
        super(hatches ? "grand_hatch" : "grand_part");
        this.hatches = hatches;
    }

    public String[] names() {
        return hatches ? HATCHES : PARTS;
    }

    public String art(int meta) {
        String[] a = hatches ? HATCHES : PART_ART;
        return a[Math.min(a.length - 1, meta & 7)];
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return hatches ? new TileMachineHatch() : new TileMachinePart();
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon(ValierTweaks.MODID + ":solo/hull");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (!MachineProfile.gregTech()) return;
        for (int i = 0; i < names().length; i++) list.add(new ItemStack(item, 1, i));
    }

    /** A hatch turns its face to who places it. */
    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileMachineHatch) ((TileMachineHatch) te).face(new int[] { 2, 5, 3, 4 }[MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3]);
    }

    // ---- the maintenance hatch: a redstone signal while its machine is stopped by something --------------------------------

    @Override
    public boolean canProvidePower() {
        return hatches;
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess w, int x, int y, int z, int side) {
        if (!hatches || w.getBlockMetadata(x, y, z) != (MAINTENANCE | FORMED)) return 0;
        TileMachine m = machine(w, x, y, z);
        return m instanceof TileGrandMachine && ((TileGrandMachine) m).stuck() ? 15 : 0;
    }
}
