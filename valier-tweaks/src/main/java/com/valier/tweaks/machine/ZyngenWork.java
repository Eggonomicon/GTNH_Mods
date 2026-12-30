package com.valier.tweaks.machine;

import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** G102. Two dry feeds with a retained coil bank and the common paid work-unit runner. */
final class ZyngenWork extends ImplosionWork {
    private static final String EXHAUST="ZyngenExhaust95";
    private static final FluidStack[] DRY=new FluidStack[0];

    ZyngenWork() { super(RecipeMaps.alloySmelterRecipes,31023,4,8,3,3,item(ItemList.Casing_Coil_Cupronickel)); }
    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        GregtechItemList z=GregtechItemList.Industrial_AlloySmelter;
        return z.hasBeenSet() ? z.get(1L) : null;
    }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_EV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_EV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_EV); }
    static ItemStack muffler() { return item(ItemList.Hatch_Muffler_EV); }
    static ItemStack casing() {
        Casings c=Casings.InconelReinforcedCasing;
        return new ItemStack(c.getBlock(),1,c.getBlockMeta());
    }
    static ItemStack encasement() {
        Casings c=Casings.IntegralEncasementEV;
        return new ItemStack(c.getBlock(),1,c.getBlockMeta());
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor(), coil=item(ItemList.Casing_Coil_Cupronickel);
            return plain(d) && d.getItemDamage()==31023 && plain(casing()) && plain(encasement())
                && plain(coil) && gradeOf(coil,coil)==1 && plain(input()) && plain(output())
                && plain(energy()) && plain(maintenance()) && plain(muffler()) && RecipeMaps.alloySmelterRecipes!=null;
        } catch (RuntimeException | LinkageError unavailable) { return false; }
    }

    // In .277 these fourteen inactive coils share one registered block item. The metadata is NOT heat order.
    private static int gradeOf(ItemStack a,ItemStack anchor) {
        if (!plain(a) || anchor==null || a.getItem()!=anchor.getItem()) return 0;
        int meta=a.getItemDamage();
        if (meta<0 || meta>13) return 0;
        Block b=Block.getBlockFromItem(a.getItem());
        if (!(b instanceof IHeatingCoil)) return 0;
        HeatingCoilLevel coil=((IHeatingCoil)b).getCoilHeat(meta);
        if (coil==null || coil==HeatingCoilLevel.None) return 0;
        int g=coil.getTier()+1;
        return g>=1 && g<=14 && coil.getHeat()/900==g+1 ? g : 0;
    }
    @Override boolean acceptsStock(int i,ItemStack s) { return i==8 && gradeOf(s,stock)>0; }
    @Override int grade(TileGrandMachine m) {
        ItemStack a=m.slots[8];
        return a!=null && a.stackSize>=16 ? gradeOf(a,stock) : 0;
    }
    @Override int lanes(TileGrandMachine m,int g) { return m.tier()*g; }
    @Override boolean clear(TileGrandMachine m,World w) {
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-f.offsetX,z=m.zCoord-f.offsetZ;
        return w.blockExists(x,m.yCoord+5,z) && w.isAirBlock(x,m.yCoord+1,z)
            && w.isAirBlock(x,m.yCoord+2,z) && w.isAirBlock(x,m.yCoord+3,z) && w.isAirBlock(x,m.yCoord+5,z);
    }

    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {
        return fed(s) && s.getItem()!=stock.getItem() && map.containsInput(s);
    }

    /** Like {@link #plain}, but tool parts come with their material in NBT, as GregTech's own takes them. */
    private static boolean fed(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>0 && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }
    static boolean slot(int i,ItemStack s) {
        return ImplosionWork.slot(GrandKind.ZYNGEN,i,s);
    }

    // Channel tags have one destination only. A busy first bus cannot strand a stack on the second.
    static int wants(TileGrandMachine m,ItemStack s) {
        ImplosionWork w=ofPress(m.kind());
        if (!(w instanceof ZyngenWork) || !w.takes(null,0,s)) return 0;
        int mask=0,matching=0;
        for (int i=0;i<4;i++) {
            ItemStack a=m.slots[i];
            if (a!=null && s.isItemEqual(a) && ItemStack.areItemStackTagsEqual(s,a)
                && matching++<2 && a.stackSize<a.getMaxStackSize()) mask|=1<<i;
        }
        for (int i=0;i<4 && matching<2;i++) if (m.slots[i]==null) { matching++; mask|=1<<i; }
        return mask;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.job!=null || m.circuit<0 || m.circuit>24) return null;
        boolean any=false;
        for (int i=0;i<8;i++) if (m.slots[i]!=null) {
            any=true;
            for (int k=0;k<m.slots.length;k++) if (k!=i && m.slots[i]==m.slots[k]) return null;
        }
        if (!any || (m.why=ready(m))!=0) return null;
        int reason=0;
        for (int first=0;first<8;first+=4) {
            m.why=0;
            TileRecipeMachine.Job j=group(m,first);
            if (j!=null) return j;
            if (m.why!=0) reason=m.why;
        }
        m.why=reason;
        return null;
    }

    private TileRecipeMachine.Job group(TileGrandMachine m,int first) {
        ItemStack[] buffer=new ItemStack[5];
        int n=0;
        for (int i=first;i<first+4;i++) if (m.slots[i]!=null) {
            if (!fed(m.slots[i]) || m.slots[i].getItem()==stock.getItem()) return null;
            buffer[n++]=m.slots[i];
        }
        if (n==0) return null;
        if (m.circuit>0) {
            ItemStack ghost=SteamRecipes.circuit(m.circuit);
            if (ghost==null || ghost.getItem()==null) return null;
            buffer[n++]=ghost;
        }
        ItemStack[] in=Arrays.copyOf(buffer,n);
        GTRecipe r=SteamRecipes.find(map,in,DRY,m.volts(),null);
        if (!validRecipe(r) || r.mEUt>m.volts() || map.getAmperage()!=1 || r.mInputs.length>2
            || r.mFluidInputs.length!=0 || r.mFluidOutputs.length!=0 || r.mOutputs.length!=1) return null;
        if (m.circuit>0) for (ItemStack a:r.mInputs)
            if (a!=null && a.stackSize>0 && a.getItem()==in[n-1].getItem()) return null;
        TileRecipeMachine.Job j=SteamRecipes.run(m,r,1,in,DRY);
        if (j==null) return null;
        m.last=null;
        j.extra=new NBTTagCompound();
        j.extra.setInteger("PressMap89",id);
        j.extra.setInteger("PressDuration89",r.mDuration);
        j.extra.setLong("PressProgress89",0L);
        m.saveSoon();
        return j;
    }

    /** Only lane counts at a power threshold can improve the result. The ordinary hatch models one native
     * processing amp. Extra hatches raise that budget. Heat buys one perfect step per full 900 K. */
    @Override long rate(TileGrandMachine m,int g,int duration,int eut,int parallel) {
        int limit=Math.min(lanes(m,g),parallel);
        long budget=m.volts()*(m.amps()>2 ? (long)m.amps() : 1L);
        int ticks=(int)((long)duration*20/(20+g));
        long best=0;
        for (int oc=0;budget>=Math.max(32,eut) && oc<32;oc++,budget/=4) {
            long width=Math.min(limit,budget/eut);
            int target=Math.max(1,ticks/2);
            best=Math.max(best,((long)duration*width+target-1)/target);
            if (target==1) break;
            ticks/=oc<g+1 ? 4 : 2;
        }
        return best;
    }

    @Override void paidTick(TileGrandMachine m) {
        int credit=m.own.getInteger(EXHAUST);
        if (credit<=0 || credit>19) {
            int amount=PollutionConfig.pollutionPerSecondMultiIndustrialAlloySmelter;
            if (amount>0) Pollution.addPollution(m,amount);
            credit=20;
        }
        m.own.setInteger(EXHAUST,credit-1);
    }
    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<4) return "EV core or better.";
        int g=grade(m);
        if (g==0) return "Slot 9 needs 16 matching heating coils.";
        return lanes(m,g)+" lanes. Separate 1-4 / 5-8. Clear shaft and vent.";
    }
}