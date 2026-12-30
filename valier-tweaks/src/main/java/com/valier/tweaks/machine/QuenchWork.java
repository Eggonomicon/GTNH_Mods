package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GlassTier;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;

/** G100. A closed quench pair. No fluid authority and no world edits.
 * Reuse the press runner's paid progress, inventory reservation and power ceiling. */
final class QuenchWork extends ImplosionWork {
    private static final String EXHAUST="QuenchExhaust93";
    private final ItemStack frame = frames();
    private static final FluidStack[] DRY = new FluidStack[0];

    QuenchWork() { super(RecipeMaps.multiblockRockBreakerRecipes,15556,4,6,5,7,casing()); }
    static ItemStack donor() { return item(ItemList.Boldarnator); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_EV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_EV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_EV); }
    static ItemStack muffler() { return item(ItemList.Hatch_Muffler_EV); }
    static ItemStack casing() {
        Casings c=Casings.ThermalProcessingCasing;
        return new ItemStack(c.getBlock(),1,c.getBlockMeta());
    }
    static ItemStack frames() { return GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.Tungsten,1L); }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor();
            return plain(d) && d.getItemDamage()==15556 && plain(frames()) && plain(casing())
                && plain(energy()) && plain(muffler()) && plain(maintenance()) && plain(input()) && plain(output())
                && RecipeMaps.multiblockRockBreakerRecipes!=null;
        } catch (RuntimeException | LinkageError unavailable) { return false; }
    }

    @Override boolean acceptsStock(int i,ItemStack s) {
        if (!plain(s)) return false;
        if (i==6) return stock.isItemEqual(s);
        if (i==7) return frame.isItemEqual(s);
        if (i!=8) return false;
        Block b=Block.getBlockFromItem(s.getItem());
        Integer tier=b==null?null:GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return tier!=null && tier>=1;
    }

    @Override int grade(TileGrandMachine m) {
        // 59 native positions minus maintenance, power, input, output and muffler.
        return acceptsStock(6,m.slots[6]) && m.slots[6].stackSize>=54
            && acceptsStock(7,m.slots[7]) && m.slots[7].stackSize>=36
            && acceptsStock(8,m.slots[8]) && m.slots[8].stackSize>=12 ? 1:0;
    }

    @Override boolean clear(TileGrandMachine m,World w) {
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-2*f.offsetX, z=m.zCoord-2*f.offsetZ;
        return w.blockExists(x,m.yCoord+5,z) && w.isAirBlock(x,m.yCoord+5,z);
    }
    @Override int lanes(TileGrandMachine m,int g) { return 8*m.tier(); }
    @Override long rate(TileGrandMachine m,int g,int duration,int eut,int parallel) {
        long speed=6;
        for (long v=4L*Math.max(eut,32); v<=m.volts() && speed<2L*duration; v*=4L) speed*=4;
        return Math.min(parallel,lanes(m,g))*Math.min(2L*duration,speed);
    }
    // 0.75 GT draw x 0.9 at six recipe ticks per tick. The base fraction has numerator nine.
    @Override int divisor(int duration) { return 80; }
    @Override void secondary(TileRecipeMachine.Job j,long delta,long full,int level) {
        // Store weighted recipe progress independently of subsequent changes in voltage.
        String key="QuenchYield93";
        double paid=j.extra.getDouble(key)+delta*TileRecipeMachine.BONUS[level];
        j.extra.setDouble(key,paid);
        j.bonus=paid/full;
    }
    @Override void paidTick(TileGrandMachine m) {
        if (!GTMod.proxy.mPollution) return;
        int pulses=m.own.getInteger(EXHAUST);
        if (pulses<=0 || pulses>19) {
            int smoke=PollutionConfig.pollutionPerSecondMultiIndustrialRockBreaker;
            if (smoke>0) Pollution.addPollution(m,smoke);
            pulses=20;
        }
        m.own.setInteger(EXHAUST,pulses-1);
    }

    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {
        return plain(s) && s.getItem()!=SteamRecipes.circuit(1).getItem() && map.containsInput(s);
    }
    static boolean supported(GTRecipe r,ItemStack selector) {
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mSpecialItems!=null || r.mNeedsEmptyOutput
            || r.mDuration<1 || r.mDuration>GrandWork.LONGEST || r.mEUt<1 || r.mInputs.length>3 || r.mOutputs.length<1
            || r.mOutputs.length>3 || r.mFluidInputs.length!=0 || r.mFluidOutputs.length!=0) return false;
        boolean program=false;
        for (ItemStack s:r.mInputs) {
            if (s==null || s.getItem()==null || s.stackSize<0) return false;
            if (s.getItem()==selector.getItem()) {
                if (program || !selector.isItemEqual(s) || s.stackSize!=0) return false;
                program=true;
            }
        }
        for (ItemStack s:r.mOutputs) if (!plain(s)) return false;
        return program;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.circuit<1 || m.circuit>7 || m.slots[6]==null || m.slots[7]==null || m.slots[8]==null) return null;
        int n=0;
        for (int i=0;i<inputs;i++) if (m.slots[i]!=null) {
            if (!plain(m.slots[i])) return null;
            for (int k=0;k<m.slots.length;k++) if (k!=i && m.slots[k]==m.slots[i]) return null;
            n++;
        }
        if ((n==0 && m.circuit>2) || (m.why=ready(m))!=0) return null;
        ItemStack[] in=new ItemStack[n+1];
        int at=0;
        for (int i=0;i<inputs;i++) if (m.slots[i]!=null) in[at++]=m.slots[i];
        in[n]=SteamRecipes.circuit(m.circuit);
        GTRecipe r=SteamRecipes.find(map,in,DRY,m.volts(),null);
        if (!supported(r,in[n]) || r.mEUt>m.volts() || map.getAmperage()!=1) return null;
        TileRecipeMachine.Job j=SteamRecipes.run(m,r,1,in,DRY);
        if (j==null) return null;
        j.extra=new NBTTagCompound();
        j.extra.setInteger("PressMap89",id);
        j.extra.setInteger("PressDuration89",r.mDuration);
        j.extra.setLong("PressProgress89",0L);
        m.saveSoon();
        return j;
    }
    @Override String note(TileSoloMachine m) {
        if (m.tier()<4) return "EV core or better.";
        if (grade((TileGrandMachine)m)==0) return "7-9: 54 thermal, 36 tungsten frames, 12 glass.";
        return m.circuit<1 || m.circuit>7 ? "Select 1 cobble, 2 stone or 3 obsidian. See NEI." : "Keep clear above the roof vent.";
    }
}

