package com.valier.tweaks.machine;

import java.util.Arrays;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.pollution.Pollution;

/** Formed press. A job reserves through GT and VT's shared runner once.
 * Progress counts paid native recipe-ticks, independent of the hardware currently fitted. */
class ImplosionWork extends SoloWork {
    private static final String DURATION="PressDuration89", PROGRESS="PressProgress89", ID="PressMap89";
    private static final String EXHAUST="PressExhaust89";
    final RecipeMap<?> map;
    final int id, floor, inputs, depth, width;
    final ItemStack stock;

    ImplosionWork() { this(RecipeMaps.implosionRecipes,1001,1,8,3,3,steel()); }

    ImplosionWork(RecipeMap<?> map, int id, int floor, int inputs, int depth, int width, ItemStack stock) {
        this.map=map;
        this.id=id;
        this.floor=floor;
        this.inputs=inputs;
        this.depth=depth;
        this.width=width;
        this.stock=stock;
    }

    static ItemStack donor() { return item(ItemList.Machine_Multi_ImplosionCompressor); }
    static ItemStack steel() { return item(ItemList.Casing_SolidSteel); }

    static ItemStack item(ItemList part) {
        return MachineProfile.gregTech() && part.hasBeenSet() ? part.get(1L) : null;
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor();
            return plain(d) && d.getItemDamage()==1001 && plain(steel()) && RecipeMaps.implosionRecipes!=null
                && item(ItemList.Hatch_Maintenance)!=null && item(ItemList.Hatch_Energy_LV)!=null
                && item(ItemList.Hatch_Input_Bus_LV)!=null && item(ItemList.Hatch_Output_Bus_LV)!=null
                && item(ItemList.Hatch_Muffler_LV)!=null;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    static ImplosionWork ofPress(GrandKind k) {
        SoloWork w=MachineProfile.gregTech() ? GrandWork.of(k) : null;
        return w instanceof ImplosionWork ? (ImplosionWork) w : null;
    }

    static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }

    boolean acceptsStock(int i, ItemStack s) {
        return i==8 && plain(s) && stock.isItemEqual(s);
    }

    int grade(TileGrandMachine m) {
        return acceptsStock(8,m.slots[8]) && m.slots[8].stackSize>=20 ? 1 : 0;
    }

    int lanes(TileGrandMachine m,int grade) { return 1+m.tier(); }

    static int parallel(TileGrandMachine m) {
        ImplosionWork w=ofPress(m.kind());
        if (w==null || m.tier()<w.floor) return 0;
        int g=w.grade(m);
        return g==0 ? 0 : w.lanes(m,g);
    }

    static boolean slot(GrandKind k,int i,ItemStack s) {
        ImplosionWork w=ofPress(k);
        return w!=null && s!=null && i>=0 && i<9 && (i<w.inputs ? w.takes(null,0,s) : w.acceptsStock(i,s));
    }

    // Channel tags feed only process inputs. Keep at most two stacks of each type.
    static int wants(TileGrandMachine m, ItemStack s) {
        ImplosionWork w=ofPress(m.kind());
        if (w==null || !w.takes(null,0,s)) return 0;
        int matching=0, mask=0;
        for (int i=0;i<w.inputs;i++) {
            ItemStack a=m.slots[i];
            if (a!=null && s.isItemEqual(a) && ItemStack.areItemStackTagsEqual(s,a)) {
                if (matching++<2 && a.stackSize<a.getMaxStackSize()) mask|=1<<i;
            }
        }
        for (int i=0;i<w.inputs && matching<2;i++) if (m.slots[i]==null) { matching++; mask|=1<<i; }
        return mask;
    }

    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>0 && s.stackSize<=Math.min(64,s.getMaxStackSize())
            && map.containsInput(s);
    }

    @Override boolean takes(Fluid f) { return f!=null && map.containsInput(f); }
    @Override String[] pages() { return new String[]{map.unlocalizedName}; }

    // The near and far corners cover at most two chunk columns per dimension.
    private boolean loaded(TileGrandMachine m,World w) {
        if (w==null || w.isRemote || m.length!=depth || m.checkIn!=0 || m.facing<2 || m.facing>5) return false;
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        for (int a=-(width/2); a<=width/2; a+=width-1) for (int d=0; d<depth; d+=depth-1)
            if (!w.blockExists(m.xCoord-f.offsetX*d-f.offsetZ*a,m.yCoord,m.zCoord-f.offsetZ*d+f.offsetX*a)) return false;
        return true;
    }

    boolean clear(TileGrandMachine m, World w) {
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-f.offsetX, z=m.zCoord-f.offsetZ;
        return w.blockExists(x,m.yCoord+3,z) && w.isAirBlock(x,m.yCoord+1,z) && w.isAirBlock(x,m.yCoord+3,z);
    }

    int ready(TileGrandMachine m) {
        if (!MachineProfile.canRun(m) || m.getWorldObj()==null || !m.allowed()) return TileRecipeMachine.STOPPED;
        if (m.tier()<floor) return TileSoloMachine.BETTER_CORE;
        if (!loaded(m,m.getWorldObj()) || !clear(m,m.getWorldObj()) || grade(m)==0) return TileRecipeMachine.STOPPED;
        return 0;
    }

    boolean validRecipe(GTRecipe r) {
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mEUt<1 || r.mDuration<1 || r.mDuration>GrandWork.LONGEST || r.mInputs.length>inputs
            || r.mOutputs.length>2 || r.mFluidInputs.length>1 || r.mFluidOutputs.length>1) return false;
        boolean item=false, output=false;
        for (ItemStack a:r.mInputs) if (a!=null && a.stackSize>0) item=true;
        for (ItemStack a:r.mOutputs) if (a!=null) {
            if (a.stackSize<=0 || a.stackSize>64) return false;
            output=true;
        }
        for (FluidStack f:r.mFluidOutputs) if (f!=null && (f.amount<=0 || f.amount>TileGrandMachine.FLUID_CAP)) return false;
        // The UXV nanite route has only molten material as its output.
        if (id==15563 && !output) for (FluidStack f:r.mFluidOutputs) if (f!=null) output=true;
        return item && output;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        ItemStack[] buf=new ItemStack[inputs+1];
        int n=0;
        for (int i=0;i<inputs;i++) if (m.slots[i]!=null) {
            ItemStack a=m.slots[i];
            if (a.stackSize<1 || a.stackSize>Math.min(64,a.getMaxStackSize())) return null;
            buf[n++]=a;
        }
        if (n==0 || (m.why=ready(m))!=0) return null;
        if (m.circuit>0) buf[n++]=SteamRecipes.circuit(m.circuit);
        ItemStack[] in=Arrays.copyOf(buf,n);
        FluidStack[] fl=SteamRecipes.fluids(m);
        GTRecipe r=SteamRecipes.find(map,in,fl,m.volts(),m.last);
        if (!validRecipe(r) || r.mEUt>m.volts() || map.getAmperage()!=1) return null;
        // A ghost circuit must never pay for a consumable.
        if (m.circuit>0) for (ItemStack a:r.mInputs)
            if (a!=null && a.stackSize>0 && a.getItem()==in[n-1].getItem()) return null;
        TileRecipeMachine.Job j=SteamRecipes.run(m,r,1,in,fl);
        if (j==null) return null;
        j.extra=new NBTTagCompound();
        j.extra.setInteger(ID,id);
        j.extra.setInteger(DURATION,r.mDuration);
        j.extra.setLong(PROGRESS,0);
        m.saveSoon();
        return j;
    }

    /** Native work units per real tick. For LV: ten ticks at 27 EU/t per lane.
     * Upgrade perfect steps only to the recipe's one-tick floor. */
    long rate(TileGrandMachine m,int g,int duration,int eut,int parallel) {
        long speed=Math.min(2,duration);
        for (long v=Math.max(eut,32)*4L; v<=m.volts() && speed<duration; v*=4)
            speed=Math.min(duration,speed*4L);
        return Math.min(lanes(m,g),parallel)*speed;
    }

    private static final class Stroke {
        int clock, looked, stop, grade;
        boolean paid, seen;
    }

    /** True is returned once only, when the stock runner can safely deliver all outputs. */
    static boolean step(TileGrandMachine m) {
        m.carry=0;
        if (m.live instanceof Stroke && ((Stroke)m.live).paid && ((Stroke)m.live).clock==m.clock) return false;
        m.used=m.level=0;
        m.onMagic=false;
        ImplosionWork w=ofPress(m.kind());
        if (w==null || m.job==null) { m.status=TileRecipeMachine.STOPPED; return false; }
        return w.advance(m,m.job);
    }

    int divisor(int duration) { return duration==1 ? 10:20; }
    void paidTick(TileGrandMachine m) { if (id==1001) exhaust(m); }

    void secondary(TileRecipeMachine.Job j,long delta,long full,int level) { j.bonus=j.done; }

    private boolean advance(TileGrandMachine m,TileRecipeMachine.Job j) {
        if (!(m.live instanceof Stroke)) m.live=new Stroke();
        Stroke stroke=(Stroke)m.live;
        // Its chamber and its fittings: once a second.
        if (!stroke.seen || m.changed || stroke.stop!=0 || m.clock<stroke.looked || m.clock-stroke.looked>=20) {
            m.changed=false;
            stroke.seen=true;
            stroke.looked=m.clock;
            stroke.stop=ready(m);
            stroke.grade=stroke.stop==0 ? grade(m) : 0;
        }
        int stop=stroke.stop!=0 ? stroke.stop : m.allowed() && MachineProfile.canRun(m) ? 0 : TileRecipeMachine.STOPPED;
        if (stop!=0) { m.status=stop; return false; }
        if (j.eut>m.volts()) { m.status=TileSoloMachine.BETTER_CORE; return false; }
        m.status=TileRecipeMachine.STOPPED;
        if (j.extra==null || j.extra.getInteger(ID)!=id || !j.extra.hasKey(PROGRESS,4)
            || j.eut<=0 || j.parallel<1 || j.parallel>100000 || j.made!=0) return false;
        int duration=j.extra.getInteger(DURATION);
        long progress=j.extra.getLong(PROGRESS), total=(long)duration*j.parallel;
        if (duration<1 || duration>GrandWork.LONGEST || progress<0 || progress>=total) return false;
        int grade=stroke.grade;
        long remaining=total-progress;
        long ceiling=(long)(m.amps()*m.volts()*(long)divisor(duration)/(9.0*j.eut));
        long full=Math.min(Math.min(rate(m,grade,duration,j.eut,j.parallel),ceiling),total);
        if (full<1) { m.status=TileSoloMachine.BETTER_CORE; return false; }
        long ordinary=Math.min(full,remaining);
        if (remaining<=4*ordinary && !m.fits(j.out,j.fluid,j.parallel)) {
            m.status=TileRecipeMachine.FULL;
            return false;
        }
        double cost=(double)ordinary*j.eut*9/divisor(duration);
        if (!Double.isFinite(m.eu) || !Double.isFinite(m.charge) || m.eu<0 || m.charge<0) return false;
        double fuel=m.eu>=cost ? 0 : cost/TileSoloMachine.EU_PER_CHARGE;
        int level=Math.min(Math.min(3,m.overclock),(int)((remaining-1)/ordinary));
        while (level>0 && m.charge<fuel+m.drain(level)) level--;
        long delta=Math.min(remaining,ordinary*(level+1L));
        if (delta==remaining && stroke.looked!=m.clock) {
            int check=ready(m);
            if (check!=0 || grade(m)!=stroke.grade) {
                stroke.seen=false;
                m.status=check!=0?check:TileRecipeMachine.STOPPED;
                return false;
            }
        }
        if (level<0 || m.charge<fuel || !m.pay(cost,level==0?0:m.drain(level))) {
            m.status=TileRecipeMachine.NO_POWER;
            return false;
        }
        stroke.paid=true;
        stroke.clock=m.clock;
        m.level=level;
        m.status=TileRecipeMachine.RUNNING;
        progress+=delta;
        j.extra.setLong(PROGRESS,progress);
        j.power=cost;
        j.total=(double)total/full;
        j.done=(double)progress/full;
        secondary(j,delta,full,level);
        paidTick(m);
        m.saveSoon();
        return progress==total;
    }

    private static void exhaust(TileGrandMachine m) {
        // Prepay an entire second at a time, with the remaining paid ticks saved on the controller.
        int credit=m.own.getInteger(EXHAUST);
        if (credit<=0 || credit>19) {
            int amount=GTMod.proxy.mPollutionImplosionCompressorPerSecond;
            if (amount>0) Pollution.addPollution(m,amount);
            credit=20;
        }
        m.own.setInteger(EXHAUST,credit-1);
    }

    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<floor) return "Fit "+ItemVoltageCore.NAME[floor]+" or better.";
        if (grade(m)==0) return "Slot 9: 20 solid steel casings.";
        return "Air at centre and above vent. "+parallel(m)+" lanes.";
    }
}
