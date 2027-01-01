package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.22.0: the large machines' controllers, sixteen of {@link GrandKind} to a block. */
public class BlockGrandMachine extends BlockArcaneBoiler {

    public final int page;

    public BlockGrandMachine(int page) {
        super(name(page));
        this.page = page;
    }

    public static String name(int page) {
        return "grand_machine" + (page == 0 ? "" : "_" + (page + 1));
    }

    public static GrandKind kind(IBlockAccess w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        GrandKind k = b instanceof BlockGrandMachine ? GrandKind.at(((BlockGrandMachine) b).page, w.getBlockMetadata(x, y, z)) : null;
        return k == null ? GrandKind.SIFTER : k;
    }

    public static ItemStack item(GrandKind k, int n) {
        return new ItemStack(ModBlocks.grandMachines[k.ordinal() / GrandKind.PAGE], n, k.ordinal() % GrandKind.PAGE);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        if (GrandKind.at(page, meta) == GrandKind.MOLECULAR && MachineProfile.patterns()) return MolecularBridge.create();
        TileGrandMachine machine = new TileGrandMachine();
        if (GrandKind.at(page, meta) == GrandKind.ORRERY || GrandKind.at(page, meta) == GrandKind.COMPONENT || GrandKind.at(page, meta) == GrandKind.EXOTHERMIC_HEARTH || GrandKind.at(page, meta) == GrandKind.SOLAR_FACTORY || GrandKind.at(page, meta) == GrandKind.MEGA_ALLOY || GrandKind.at(page, meta) == GrandKind.NANO_FORGE || GrandKind.at(page, meta) == GrandKind.VACUUM || GrandKind.at(page, meta) == GrandKind.HTGR || PowerRules.xl(GrandKind.at(page, meta)) > 0) ComponentSlots.prepare(machine);
        if (ComponentSlots.wide(GrandKind.at(page, meta))) ComponentSlots.wide(machine);
        if (GrandKind.at(page, meta) == GrandKind.PROCESSION) ComponentSlots.procession(machine);
        return machine;
    }

    @Override
    public int getRenderType() {
        return BlockGrandPart.renderId;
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
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        return true;
    }

    /** The same at work or not, so starting and stopping lights nothing anew. */
    @Override
    public int getLightValue(IBlockAccess w, int x, int y, int z) {
        TileMachine b = at(w, x, y, z);
        return b != null && b.length > 0 ? 12 : 6;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (!MachineProfile.gregTech()) return;
        for (int i = 0; i < GrandKind.PAGE; i++) if (GrandKind.at(page, i) != null
            && (GrandKind.at(page, i) != GrandKind.MANUAL || !MachineProfile.loaded() || ManualWork.available())
            && (GrandKind.at(page, i) != GrandKind.OXIDE || !MachineProfile.loaded() || OxideWork.available())
            && (GrandKind.at(page, i) != GrandKind.SOLAR_TOWER || !MachineProfile.loaded() || SolarTowerWork.available())
            && (GrandKind.at(page, i) != GrandKind.SPARGE || !MachineProfile.loaded() || SpargeWork.available())
            && (GrandKind.at(page, i) != GrandKind.NUCLEAR_SALT || !MachineProfile.loaded() || NuclearSaltWork.available())
            && (GrandKind.at(page, i) != GrandKind.FUEL_PROCESSING || !MachineProfile.loaded() || FuelProcessingWork.available())
            && (GrandKind.at(page, i) != GrandKind.LFTR || !MachineProfile.loaded() || LFTRWork.available())
            && (GrandKind.at(page, i) != GrandKind.THORIUM || !MachineProfile.loaded() || ThoriumWork.available())
            && (GrandKind.at(page, i) != GrandKind.HTGR || !MachineProfile.loaded() || GasCooledWork.available())
            && (GrandKind.at(page, i) != GrandKind.XL_EXCHANGER || !MachineProfile.loaded() || CascadeWork.available())
            && (GrandKind.at(page, i) != GrandKind.XL_STEAM || !MachineProfile.loaded() || XLTurbineWork.available())
            && (GrandKind.at(page, i) != GrandKind.XL_HP || !MachineProfile.loaded() || XLTurbineWork.available(GrandKind.XL_HP))
            && (GrandKind.at(page, i) != GrandKind.XL_SC || !MachineProfile.loaded() || XLTurbineWork.available(GrandKind.XL_SC))
            && (GrandKind.at(page, i) != GrandKind.XL_GAS || !MachineProfile.loaded() || XLTurbineWork.available(GrandKind.XL_GAS))
            && (GrandKind.at(page, i) != GrandKind.XL_PLASMA || !MachineProfile.loaded() || XLTurbineWork.available(GrandKind.XL_PLASMA))
            && (GrandKind.at(page, i) != GrandKind.LAPOTRONIC || !MachineProfile.loaded() || LapotronicWork.available())
            && (GrandKind.at(page, i) != GrandKind.ACTIVE_TRANSFORMER || !MachineProfile.loaded() || ActiveWork.available())
            && (GrandKind.at(page, i) != GrandKind.UNIVERSAL_ENGINE || !MachineProfile.loaded() || UniversalWork.available())
            && (GrandKind.at(page, i) != GrandKind.ROCKETDYNE || !MachineProfile.loaded() || RocketWork.available())
            && (GrandKind.at(page, i) != GrandKind.NEUTRAL_ENGINE || !MachineProfile.loaded() || NeutralWork.available())
            && (GrandKind.at(page, i) != GrandKind.EXOTHERMIC_HEARTH || !MachineProfile.loaded() || EmberWork.available())
            && (GrandKind.at(page, i) != GrandKind.MICROWAVE_GRINDER || !MachineProfile.loaded() || RayVaultWork.available())
            && (GrandKind.at(page, i) != GrandKind.IMPLOSION || !MachineProfile.loaded() || ImplosionWork.available())
            && (GrandKind.at(page, i) != GrandKind.ELECTRIC_IMPLOSION || !MachineProfile.loaded() || ElectricImplosionWork.available())
            && (GrandKind.at(page, i) != GrandKind.ALGAE_POND || !MachineProfile.loaded() || PondWork.available())
            && (GrandKind.at(page, i) != GrandKind.CULTURE_VAT || !MachineProfile.loaded() || VatWork.available())
            && (GrandKind.at(page, i) != GrandKind.QUENCH || !MachineProfile.loaded() || QuenchWork.available())
            && (GrandKind.at(page, i) != GrandKind.WAREHOUSE || !MachineProfile.loaded() || PackWork.available())
            && (GrandKind.at(page, i) != GrandKind.ZYNGEN || !MachineProfile.loaded() || ZyngenWork.available())
            && (GrandKind.at(page, i) != GrandKind.VOID_MINER || !MachineProfile.loaded() || VoidWork.available())
            && (GrandKind.at(page, i) != GrandKind.DEEP_RIG || !MachineProfile.loaded() || DeepRigWork.available())
            && (GrandKind.at(page, i) != GrandKind.VACUUM || !MachineProfile.loaded() || VacuumWork.available())
            && (GrandKind.at(page, i) != GrandKind.MASS_ARRAY || !MachineProfile.loaded() || MatterArrayWork.available())
            && (GrandKind.at(page, i) != GrandKind.ORRERY || !MachineProfile.loaded() || OrreryWork.available())
            && (GrandKind.at(page, i) != GrandKind.NANO_FORGE || !MachineProfile.loaded() || NanoWork.available())
            && (GrandKind.at(page, i) != GrandKind.MEGA_CRACKER || !MachineProfile.loaded() || MegaCrackerWork.available())
            && (GrandKind.at(page, i) != GrandKind.MEGA_ALLOY || !MachineProfile.loaded() || MegaAlloyWork.available())
            && (GrandKind.at(page, i) != GrandKind.PROCESSION || !MachineProfile.loaded() || ProcessionWork.available())
            && (GrandKind.at(page, i) != GrandKind.PRISM || !MachineProfile.loaded() || PrismWork.available())
            && (GrandKind.at(page, i) != GrandKind.SOLAR_FACTORY || !MachineProfile.loaded() || SolarFactoryWork.available())
            && (GrandKind.at(page, i) != GrandKind.WYRM || !MachineProfile.loaded() || WyrmWork.available())
            && (GrandKind.at(page, i) != GrandKind.DECAY || !MachineProfile.loaded() || DecayWork.available())
            && (GrandKind.at(page, i) != GrandKind.SMELTERY || !MachineProfile.loaded() || SmelteryWork.available())
            && (GrandKind.at(page, i) != GrandKind.PLASMA || !MachineProfile.loaded() || PlasmaWork.available())
            && (GrandKind.at(page, i) != GrandKind.STILLPOINT || !MachineProfile.loaded() || StillWork.available())
            && (GrandKind.at(page, i) == null || !GrandKind.at(page, i).ley() || !MachineProfile.loaded() || LeyWork.available())
            && (GrandKind.at(page, i) != GrandKind.PILLAR || !MachineProfile.loaded() || PillarWork.available())
            && (GrandKind.at(page, i) != GrandKind.EVERBLOOM || !MachineProfile.loaded() || EverbloomWork.available())
            && (GrandKind.at(page, i) != GrandKind.LIBRARIUM || !MachineProfile.loaded() || LibraryWork.available())
            && (GrandKind.at(page, i) != GrandKind.OBSERVATORY || !MachineProfile.loaded() || ObservatoryWork.available())
            && (GrandKind.at(page, i) != GrandKind.GROVE || !MachineProfile.loaded() || GroveWork.available())
            && (GrandKind.at(page, i) != GrandKind.CHALICE || !MachineProfile.loaded() || ChaliceWork.available())
            && (GrandKind.at(page, i) != GrandKind.MOONSHADE || !MachineProfile.loaded() || MoonshadeWork.available())
            && (GrandKind.at(page, i) != GrandKind.STARFALL || !MachineProfile.loaded() || StarfallWork.available())
            && (GrandKind.at(page, i) != GrandKind.CROWN || !MachineProfile.loaded() || CrownWork.available())
            && (GrandKind.at(page, i) != GrandKind.ECLIPSE || !MachineProfile.loaded() || EclipseWork.available())
            && (GrandKind.at(page, i) != GrandKind.DAYSTAR || !MachineProfile.loaded() || DaystarWork.available())
            && (GrandKind.at(page, i) != GrandKind.STARDOCK || !MachineProfile.loaded() || DockWork.available())
            && (GrandKind.at(page, i) != GrandKind.CHIPWORKS || !MachineProfile.loaded() || ChipWork.available())
            && (GrandKind.at(page, i) != GrandKind.COLLIDER || !MachineProfile.loaded() || CollideWork.available())
            && (GrandKind.at(page, i) != GrandKind.ARENA || !MachineProfile.loaded() || ArenaWork.available())
            && (GrandKind.at(page, i) != GrandKind.SCRIPTORIUM || !MachineProfile.loaded() || ScriptoriumWork.available())
            && (GrandKind.at(page, i) != GrandKind.QUANTUM || !MachineProfile.loaded() || QuantumWork.available())
            && (GrandKind.at(page, i) != GrandKind.MOLECULAR || MachineProfile.patterns())) list.add(new ItemStack(item, 1, i));
    }
}
