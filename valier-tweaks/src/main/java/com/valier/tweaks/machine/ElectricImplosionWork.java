package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;

import bartworks.API.BorosilicateGlass;
import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.common.tileentities.machines.multi.MTEElectricImplosionCompressor;

/** The containment bank occupies the last three slots. Its items are never part of a recipe. */
final class ElectricImplosionWork extends ImplosionWork {
    private final ItemStack shell=reinforced();

    ElectricImplosionWork() {
        super(BartWorksRecipeMaps.electricImplosionCompressorRecipes,15563,10,6,7,15,robust());
    }

    static ItemStack donor() { return item(ItemList.ElectricImplosionCompressor); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_UEV); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_UV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_UV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    private static ItemStack casing(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }
    static ItemStack pipes() { return casing(Casings.PTFEPipeCasing); }
    static ItemStack frames() { return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.Naquadah.mMetaItemSubID); }
    static ItemStack glass() { return new ItemStack(BorosilicateGlass.getGlassBlock(),1,5); }
    static ItemStack reinforced() { return casing(Casings.NaquadahReinforcedBlock); }
    static ItemStack robust() { return casing(Casings.RobustTungstenSteelMachineCasing); }
    static ItemStack neutronium() { return new ItemStack(GregTechAPI.sBlockMetal5,1,2); }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor();
            return d!=null && d.getItemDamage()==15563 && ModBlocks.barrel!=null && Item.getItemFromBlock(ModBlocks.barrel)!=null
                && plain(energy()) && plain(input()) && plain(output()) && plain(maintenance())
                && plain(frames()) && plain(glass()) && plain(pipes()) && plain(robust()) && plain(reinforced())
                && BorosilicateGlass.hasGlassInTier(8) && BorosilicateGlass.getTier(BorosilicateGlass.getGlassBlock(),5)==8
                && piston(neutronium())==1 && BartWorksRecipeMaps.electricImplosionCompressorRecipes!=null;
        } catch (RuntimeException | LinkageError unavailable) { return false; }
    }

    // Match the GT donor's own table, including whether Infinity is registered in the current pack.
    static int piston(ItemStack a) {
        if (!plain(a)) return 0;
        try {
            Integer tier=MTEElectricImplosionCompressor.getTierBlock(Block.getBlockFromItem(a.getItem()),a.getItemDamage());
            return tier!=null && tier>=1 && tier<=5 ? tier : 0;
        } catch (RuntimeException | LinkageError unavailable) { return 0; }
    }

    /** Exact plain hardware only. Compare the unit ID in the active registry, never a bootstrap tag. */
    private boolean barrel(ItemStack s) {
        if (s==null || s.getItem()!=Item.getItemFromBlock(ModBlocks.barrel) || s.getMaxStackSize()!=1
            || s.stackSize!=1 || s.getItemDamage()<BarrelTier.BASIC || s.getItemDamage()>=BarrelTier.COUNT
            || !s.hasTagCompound() || BarrelTier.stacks(s.getItemDamage())*shell.getMaxStackSize()<230) return false;
        NBTTagCompound root=s.getTagCompound();
        if (!root.hasKey(BarrelClicks.ITEM_TAG,10) || root.func_150296_c().size()!=(root.hasKey(BarrelSkin.TAG,1)?2:1)) return false;
        NBTTagCompound data=root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (!data.hasKey("Store",10) || data.func_150296_c().size()!=1) return false;
        NBTTagCompound t=data.getCompoundTag("Store");
        if (!t.hasKey("Item",10) || !t.hasKey("Amount",4) || t.getLong("Amount")!=230
            || t.func_150296_c().size()!=(t.hasKey("Locked",1)?3:2)) return false;
        NBTTagCompound unit=t.getCompoundTag("Item");
        int id=Item.getIdFromItem(shell.getItem());
        return id>0 && unit.func_150296_c().size()==3 && unit.hasKey("id",2) && unit.getShort("id")==id
            && unit.hasKey("Damage",2) && unit.getShort("Damage")==shell.getItemDamage()
            && unit.hasKey("Count",1) && unit.getByte("Count")==1;
    }

    @Override boolean acceptsStock(int i,ItemStack s) {
        if (i==6) return barrel(s);
        if (i==7) return plain(s) && s.isItemEqual(stock);
        return i==8 && piston(s)>0;
    }

    @Override int grade(TileGrandMachine m) {
        ItemStack s=m.slots[7], a=m.slots[8];
        if (!barrel(m.slots[6]) || !acceptsStock(7,s) || s.stackSize<36 || a==null || a.stackSize<24) return 0;
        return piston(a);
    }

    @Override int lanes(TileGrandMachine m,int tier) {
        return 2*MTEElectricImplosionCompressor.getMaxParallelRecipes(tier);
    }

    // Native layout uses unassigned spaces and has no required air shaft, flue or muffler.
    @Override boolean clear(TileGrandMachine m,World w) { return true; }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        for (FluidStack f:solo.fluidIn) if (f!=null && (f.amount<=0 || f.tag!=null)) return null;
        return super.start(solo);
    }

    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<10) return "UEV core or better.";
        if (!barrel(m.slots[6])) return "7: Pack 230 reinforced Naquadah.";
        if (!acceptsStock(7,m.slots[7]) || m.slots[7].stackSize<36) return "8: Fit 36 robust tungstensteel.";
        int tier=grade(m);
        return tier==0?"9: Fit 24 matching piston blocks.":"Tier "+tier+", up to "+lanes(m,tier)+" lanes.";
    }
}
