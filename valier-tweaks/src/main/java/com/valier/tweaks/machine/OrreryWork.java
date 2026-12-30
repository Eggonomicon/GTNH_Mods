package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchElementalDataOrbHolder;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEElementalDuplicator;

/** A fixed pair of indexed memory trays. No ghost scans or virtual cells. */
final class OrreryWork extends GrandWork {
    static final int[] COST={1,1,24,24,24,24,20,16};
    private static final int[] BANK=new int[16];
    private static final int LEFT=8, RIGHT=ComponentSlots.index(17);
    private static final String SELECTED="OrrerySlot100", SCAN="ElementScan100", GRADE="OrreryTier100";
    static { for (int i=0;i<BANK.length;i++) BANK[i]=ComponentSlots.index(i+(i>=8?1:0)); }

    private static ItemStack block(Casings c){return new ItemStack(c.getBlock(),1,c.getBlockMeta());}
    private static boolean legal(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>0 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    static ItemStack material(int i) {
        switch(i) {
            case 0:return GregtechItemList.Controller_ElementalDuplicator.get(1);
            case 1:return GregtechItemList.Hatch_Input_Elemental_Duplicator.get(1);
            case 2:return block(Casings.ParticleContainmentCasing);
            case 3:return block(Casings.MatterFabricatorCasing);
            case 4:return block(Casings.MatterGenerationCoil);
            case 5:return block(Casings.ResonanceChamber3);
            case 6:return block(Casings.HighVoltageCurrentCapacitor);
            case 7:return block(Casings.Modulator3);
            case 8:return block(Casings.ElementalConfinementShell);
            default:return null;
        }
    }
    static ItemStack input(int i){
        ItemStack s=material(i).copy();
        s.stackSize=COST[i];
        return s;
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            for (int i=0;i<=8;i++) {
                ItemStack s=material(i);
                if(!legal(s) || s.hasTagCompound() || s.getMaxStackSize()<(i==8?60:COST[i])) return false;
                if(i==0 && (s.getItemDamage()!=31050 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEElementalDuplicator))) return false;
                if(i==1 && (s.getItemDamage()!=31051 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEHatchElementalDataOrbHolder))) return false;
            }
            return RecipeMaps.replicatorRecipes!=null && Materials.UUMatter.getFluid(1)!=null;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    // Index 1..8 selects the first tray, 9..16 selects the second. Last square in each is structural.
    static int address(int circuit) { return circuit>=1 && circuit<=16?BANK[circuit-1]:-1; }
    static boolean slot(int i,ItemStack s) {
        if(!legal(s))return false;
        if(i==LEFT || i==RIGHT)return !s.hasTagCompound()
            && s.getItem()==Item.getItemFromBlock(Casings.ElementalConfinementShell.getBlock())
            && s.getItemDamage()==Casings.ElementalConfinementShell.getBlockMeta();
        if(!(i>=0 && i<LEFT || ComponentSlots.extra(i) && i<RIGHT))return false;
        return MassWork.cell(s) || s.stackSize==1 && MassWork.orb(s);
    }
    private static boolean stock(TileGrandMachine m){
        if(m.slots.length!=ComponentSlots.SIZE)return false;
        ItemStack a=m.slots[LEFT],b=m.slots[RIGHT];
        return a!=null && b!=null && a!=b && a.stackSize==60 && b.stackSize==60 && slot(LEFT,a) && slot(RIGHT,b);
    }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s){
        return mode==0 && legal(s) && (MassWork.cell(s) || MassWork.orb(s) || slot(LEFT,s));
    }
    @Override boolean takes(Fluid f){return f!=null && f==Materials.UUMatter.getFluid(1).getFluid();}
    @Override String[] pages(){return new String[]{RecipeMaps.replicatorRecipes.unlocalizedName};}
    @Override String note(TileSoloMachine m) {
        if(m.tier()<8)return "Fit a UV core or better.";
        if(address(m.circuit)<0)return "Circuit 1-8 left or 9-16 right.";
        if(m.job!=null && m.job.extra!=null && m.job.extra.getInteger(SELECTED)!=m.circuit)
            return "Restore circuit "+m.job.extra.getInteger(SELECTED)+" and its scan.";
        if(m instanceof TileGrandMachine && !stock((TileGrandMachine)m))return "60 confinement shells per tray, last square.";
        return "Scan "+m.circuit+" | UU-Matter | spare cells in vacant squares.";
    }
    private static boolean running(TileGrandMachine m) {
        return m.kind()==GrandKind.ORRERY && m.tier()>=8 && m.tier()<=ItemVoltageCore.MAX
            && m.mode==0 && m.slots.length==ComponentSlots.SIZE && address(m.circuit)>=0;
    }
    // Keep the selected physical orb and two shell stacks present across pauses, including NBT restoration.
    static boolean ready(TileGrandMachine m){
        if(!running(m) || m.job==null || m.job.extra==null)return false;
        NBTTagCompound t=m.job.extra;
        if(t.getInteger(SELECTED)!=m.circuit || t.getInteger(GRADE)!=m.tier())return false;
        ItemStack s=m.slots[address(m.circuit)];
        if(s==null || s.stackSize!=1 || !s.hasTagCompound() || !t.getCompoundTag(SCAN).equals(s.getTagCompound()))return false;
        return MassWork.orb(s) && stock(m);
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine t) {
        if(!(t instanceof TileGrandMachine) || !MachineProfile.gregTech())return null;
        TileGrandMachine m=(TileGrandMachine)t;
        if(m.tier()<8){m.why=TileSoloMachine.BETTER_CORE;return null;}
        if(m.job!=null || m.holding || !running(m) || !stock(m)){m.why=TileSoloMachine.LACKS;return null;}
        ItemStack key=m.slots[address(m.circuit)];
        if(!legal(key) || !key.hasTagCompound() || key.stackSize!=1 || !MassWork.orb(key)){m.why=TileSoloMachine.PICK;return null;}
        for(int idx:BANK){
            ItemStack s=m.slots[idx];
            if(s==null)continue;
            if(!slot(idx,s))return null;
            for(int j=0;j<m.slots.length;j++)if(j!=idx && m.slots[j]==s)return null;
        }
        for(int i=0;i<m.fluidIn.length;i++){
            FluidStack f=m.fluidIn[i];
            if(f==null)continue;
            if(f.tag!=null || !takes(f.getFluid()) || f.amount<1 || f.amount>m.fluidCap())return null;
            for(int j=0;j<i;j++)if(f==m.fluidIn[j])return null;
        }
        NBTTagCompound receipt=new NBTTagCompound();
        receipt.setInteger(SELECTED,m.circuit);
        receipt.setInteger(GRADE,m.tier());
        receipt.setTag(SCAN,key.getTagCompound().copy());
        TileRecipeMachine.Job job=MassWork.replicate(m,key,BANK);
        if(job!=null)job.extra=receipt;
        return job;
    }
}

