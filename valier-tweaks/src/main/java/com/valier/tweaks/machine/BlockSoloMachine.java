package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.20.0: the single block machines, sixteen of {@link SoloKind} to a block. */
public class BlockSoloMachine extends BlockArcaneBoiler {

    /** Its look ({@code client/RenderSoloMachine}); set there. */
    public static int renderId;
    /** Textures of the models, by name; client only. */
    public static final String[] SKIN = { "hull", "hull_dark", "gold", "stud", "steel", "copper", "belt", "glow", "rune", "vent", "board", "parcel", "swirl", "side",
        "fire", "timber", "lens" };
    @SideOnly(Side.CLIENT)
    public static IIcon[] skin, glyph;

    public final int page;

    public BlockSoloMachine(int page) {
        super(name(page));
        this.page = page;
    }

    public static String name(int page) {
        return "arcane_machine" + (page == 0 ? "" : "_" + (page + 1));
    }

    public static SoloKind kind(IBlockAccess w, int x, int y, int z) {
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        SoloKind k = b instanceof BlockSoloMachine ? SoloKind.at(((BlockSoloMachine) b).page, w.getBlockMetadata(x, y, z)) : null;
        return k == null ? SoloKind.BENDER : k;
    }

    public static ItemStack item(SoloKind k, int n) {
        return new ItemStack(ModBlocks.soloMachines[k.ordinal() / SoloKind.PAGE], n, k.ordinal() % SoloKind.PAGE);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        if (TileSignal.handles(SoloKind.at(page, meta))) return new TileSignal();
        if (TesseractWork.handles(SoloKind.at(page, meta))) return new TileFold();
        if (TileEngraving.handles(SoloKind.at(page,meta))) return new TileEngraving();
        if (SoloKind.at(page,meta) == SoloKind.SEISMIC) return new TileSurvey();
        return new TileSoloMachine();
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        if (page == 0) {
            skin = new IIcon[SKIN.length];
            for (int i = 0; i < SKIN.length; i++) skin[i] = r.registerIcon(ValierTweaks.MODID + ":solo/" + SKIN[i]);
            glyph = new IIcon[SoloKind.ALL.length];
            for (SoloKind k : SoloKind.ALL) glyph[k.ordinal()] = r.registerIcon(ValierTweaks.MODID + ":solo/glyph_" + k.id);
        }
        blockIcon = skin[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        return true;
    }

    /** Always the same, so starting and stopping lights nothing anew. */
    @Override
    public int getLightValue(IBlockAccess w, int x, int y, int z) {
        if (TileSignal.matches(page, w, x, y, z)) {
            TileSignal t = TileSignal.at(w, x, y, z);
            return t == null ? 0 : t.light();
        }
        return 8;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (!MachineProfile.gregTech()) return;
        for (int i = 0; i < SoloKind.PAGE; i++) if (SoloKind.at(page, i) != null) list.add(new ItemStack(item, 1, i));
    }

    private static boolean lockerGuarded(IBlockAccess w, int x, int y, int z) {
        TileMachine t = at(w, x, y, z);
        return t instanceof TileSoloMachine && ((TileSoloMachine) t).lockerGuarded();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, net.minecraft.entity.player.EntityPlayer p,
        int side, float hx, float hy, float hz) {
        if (SoloKind.at(page, w.getBlockMetadata(x, y, z)) != SoloKind.LOCKER)
            return super.onBlockActivated(w, x, y, z, p, side, hx, hy, hz);
        if (w.isRemote) return true;
        TileMachine t = at(w, x, y, z);
        return !(t instanceof TileSoloMachine) || ((TileSoloMachine) t).useLocker(p, side);
    }

    // Both Forge removal overloads end here. Never create a second copy in the dropped block.
    @Override
    public boolean removedByPlayer(World w, net.minecraft.entity.player.EntityPlayer p, int x, int y, int z) {
        if (!w.isRemote && lockerGuarded(w, x, y, z)) {
            if (p != null) p.addChatMessage(new net.minecraft.util.ChatComponentText("Retrieve the armour before dismantling."));
            w.markBlockForUpdate(x, y, z);
            return false;
        }
        return super.removedByPlayer(w, p, x, y, z);
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess w, int x, int y, int z, net.minecraft.entity.Entity entity) {
        return !lockerGuarded(w, x, y, z) && super.canEntityDestroy(w, x, y, z, entity);
    }

    @Override
    public float getExplosionResistance(net.minecraft.entity.Entity e, World w, int x, int y, int z, double a, double b, double c) {
        return lockerGuarded(w, x, y, z) ? 3600000F : super.getExplosionResistance(e, w, x, y, z, a, b, c);
    }

    /** Wrenches turn it. */
    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection axis) {
        TileMachine b = at(w, x, y, z);
        if (b == null || w.isRemote) return false;
        if (b instanceof TileSoloMachine && ((TileSoloMachine) b).lockerGuarded()) return false;
        b.facing = axis.offsetY == 0 && axis != ForgeDirection.UNKNOWN && axis.ordinal() != b.facing ? axis.ordinal() : new int[] { 0, 0, 5, 4, 2, 3 }[b.facing];
        b.saveSoon();
        w.markBlockForUpdate(x, y, z);
        return true;
    }

    @Override
    public ForgeDirection[] getValidRotations(World w, int x, int y, int z) {
        return new ForgeDirection[] { ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST };
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, net.minecraft.entity.EntityLivingBase who, ItemStack stack) {
        super.onBlockPlacedBy(w, x, y, z, who, stack);
        if (!w.isRemote && TileSignal.matches(page, w, x, y, z)) {
            TileSignal t = TileSignal.at(w, x, y, z);
            if (t != null) t.placed(who);
        }
    }

    @Override
    public boolean canConnectRedstone(IBlockAccess w, int x, int y, int z, int side) {
        return TileSignal.matches(page, w, x, y, z) || super.canConnectRedstone(w, x, y, z, side);
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockAccess w, int x, int y, int z, int side) {
        return !TileSignal.matches(page, w, x, y, z) && super.shouldCheckWeakPower(w, x, y, z, side);
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess w, int x, int y, int z, int side) {
        if (!TileSignal.matches(page, w, x, y, z)) return super.isProvidingWeakPower(w, x, y, z, side);
        TileSignal t = TileSignal.at(w, x, y, z);
        return t == null ? 0 : t.comparator();
    }

    @Override
    public int isProvidingStrongPower(IBlockAccess w, int x, int y, int z, int side) {
        if (!TileSignal.matches(page, w, x, y, z)) return super.isProvidingStrongPower(w, x, y, z, side);
        TileSignal t = TileSignal.at(w, x, y, z);
        return t == null ? 0 : t.comparator();
    }
}
