package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;

import bartworks.API.BorosilicateGlass;
import bartworks.common.configs.Configuration;
import gregtech.GTMod;
import gregtech.common.blocks.ItemMachines;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.Pollution;
import gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids;

/** Native blast recipes with a paid, per-furnace thermal reservoir.
 * The nine extra slots are physical hardware, never recipe inputs. */
final class EmberWork extends SoloWork {
    private final int smoke=((MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler())).calculatePollutionReduction(102400);
    static final int[] NEED={1800,937,864,780,428,332,308,280,131};
    private static final String HEAT="EmberWarm87", LAST="EmberAt87", PYRO="EmberPyro87", FUME="EmberFume87";
    private static final String K="EmberKelvin87", DURATION="EmberDuration87", PAID="EmberPaid87";
    static final int FLOOR=7;
    private static final int HOT=36000;

    static ItemStack item(ItemList v) { return MachineProfile.gregTech() && v.hasBeenSet()?v.get(1L):null; }
    static ItemStack donor() { return item(ItemList.ExothermicHearth); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_ZPM); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_ZPM); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_ZPM); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack muffler() { return item(ItemList.Hatch_Muffler_ZPM); }
    static ItemStack frame() { return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.PrismaticNaquadah.mMetaItemSubID); }
    static Fluid pyro() {
        if (!MachineProfile.gregTech()) return null;
        try {
            Fluid f=TFFluids.fluidPyrotheum;
            return f!=null && f==FluidRegistry.getFluid("pyrotheum") ? f : null;
        } catch (RuntimeException | LinkageError absent) { return null; }
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (ModBlocks.barrel==null || donor()==null || donor().getItemDamage()!=15517 || !plain(frame())
                || energy()==null || input()==null || output()==null || maintenance()==null || muffler()==null
                || !(ItemMachines.getMetaTileEntity(muffler()) instanceof MTEHatchMuffler)
                || RecipeMaps.blastFurnaceRecipes==null || Configuration.Multiblocks.megaMachinesMax<=0) return false;
            for (int i=0;i<9;i++) if (!plain(stock(i))) return false;
            return true;
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private static ItemStack casing(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }
    // Reference coils and glass for the example. The sockets accept other compatible grades.
    static ItemStack stock(int i) {
        switch (i) {
            case 0:return casing(Casings.HearthCasing);
            case 1:return casing(Casings.HeatProofMachineCasing);
            case 2:return item(ItemList.Casing_Coil_Trinium);
            case 3:return casing(Casings.ThermalContainmentCasing);
            case 4:return casing(Casings.RadiantNaquadahAlloyCasing);
            case 5:return new ItemStack(BorosilicateGlass.getGlassBlock(),1,5);
            case 6:return casing(Casings.BlackPlutoniumItemPipeCasing);
            case 7:return casing(Casings.BlastSmelterHeatContainmentCoil);
            case 8:return casing(Casings.TungstensteelPipeCasing);
            default:return null;
        }
    }

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize==1;
    }

    private static NBTTagCompound payload(ItemStack s,int i) {
        if (s==null || s.stackSize!=1 || s.getItem()!=Item.getItemFromBlock(ModBlocks.barrel)
            || s.getMaxStackSize()!=1 || !s.hasTagCompound()
            || s.getItemDamage()<BarrelTier.BASIC || s.getItemDamage()>=BarrelTier.COUNT) return null;
        NBTTagCompound root=s.getTagCompound();
        if (!root.hasKey(BarrelClicks.ITEM_TAG,10) || root.func_150296_c().size()!=(root.hasKey(BarrelSkin.TAG,1)?2:1)) return null;
        NBTTagCompound tag=root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (tag.func_150296_c().size()!=1 || !tag.hasKey("Store",10)) return null;
        NBTTagCompound t=tag.getCompoundTag("Store");
        if (!t.hasKey("Item",10) || !t.hasKey("Amount",4) || t.getLong("Amount")!=NEED[i]
            || t.func_150296_c().size()!=(t.hasKey("Locked",1)?3:2)) return null;
        return t.getCompoundTag("Item");
    }

    // Resolve game IDs after world load. Never compare a startup serialization from a previous world.
    private static int rating(ItemStack s,int i) {
        NBTTagCompound unit=payload(s,i);
        if (unit==null) return 0;
        ItemStack a=ItemStack.loadItemStackFromNBT(unit);
        if (!plain(a) || NEED[i]>BarrelTier.stacks(s.getItemDamage())*a.getMaxStackSize()
            || !unit.equals(a.writeToNBT(new NBTTagCompound()))) return 0;
        if (i==2) {
            Block b=Block.getBlockFromItem(a.getItem());
            if (!(b instanceof IHeatingCoil) || a.getItemDamage()<0 || a.getItemDamage()>15) return 0;
            HeatingCoilLevel level=((IHeatingCoil)b).getCoilHeat(a.getItemDamage());
            return level!=null && level.getHeat()>=1801 ? (int)level.getHeat() : 0;
        }
        if (i==5) {
            Block b=Block.getBlockFromItem(a.getItem());
            if (b!=BorosilicateGlass.getGlassBlock() && b!=BorosilicateGlass.getGlassBlock2()) return 0;
            BorosilicateGlass.hasGlassInTier(FLOOR);
            return Math.max(0,BorosilicateGlass.getTier(b,a.getItemDamage()));
        }
        return stock(i).isItemEqual(a)?1:0;
    }

    static boolean slot(int i,ItemStack s) {
        if (s==null || !MachineProfile.gregTech()) return false;
        try {
            if (ComponentSlots.extra(i)) return rating(s,i-ComponentSlots.FIRST)>0;
            return i>=0 && i<9 && s.getItem()!=null && RecipeMaps.blastFurnaceRecipes.containsInput(s);
        } catch (RuntimeException | LinkageError badData) { return false; }
    }

    @Override boolean takes(ItemStack[] filter,int mode,ItemStack s) { return slot(0,s); }
    @Override boolean takes(Fluid f) { return f!=null && (f==pyro() || RecipeMaps.blastFurnaceRecipes.containsInput(f)); }
    @Override String[] pages() { return new String[]{RecipeMaps.blastFurnaceRecipes.unlocalizedName}; }

    static final class Bed {
        final ItemStack[] stocks=new ItemStack[9];
        final NBTTagCompound[] tags=new NBTTagCompound[9];
        boolean valid,seen,paid;
        int checked,billed,coils,glass,bad;
    }
    private static Bed bed(TileGrandMachine m) {
        if (!(m.live instanceof Bed)) m.live=new Bed();
        return (Bed)m.live;
    }

    private static boolean sameBank(TileGrandMachine m,Bed b) {
        for (int i=0;i<9;i++) {
            ItemStack s=m.slots[ComponentSlots.FIRST+i];
            if (s==null || s!=b.stocks[i] || s.stackSize!=1 || s.getTagCompound()!=b.tags[i]) return false;
        }
        return true;
    }

    private static boolean inspect(TileGrandMachine m,Bed b,World w) {
        b.valid=false;
        b.seen=true;
        b.checked=m.clock;
        b.bad=0;
        if (m.shape().find(w,m.xCoord,m.yCoord,m.zCoord,m.facing)!=9) return false;
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-f.offsetX*4, z=m.zCoord-f.offsetZ*4;
        if (!w.blockExists(x,m.yCoord+9,z) || !w.isAirBlock(x,m.yCoord+9,z)) return false;
        for (int i=0;i<9;i++) {
            ItemStack s=m.slots[ComponentSlots.FIRST+i];
            b.bad=i+1;
            int grade;
            try { grade=rating(s,i); } catch (RuntimeException | LinkageError badData) { return false; }
            if (grade==0) return false;
            if (i==2) b.coils=grade;
            if (i==5) b.glass=grade;
            b.stocks[i]=s;
            b.tags[i]=s.getTagCompound();
        }
        b.bad=0;
        return b.valid=true;
    }

    private static int hardware(TileGrandMachine m) {
        World w=m.getWorldObj();
        if (m.length!=9 || m.facing<2 || m.facing>5 || m.checkIn!=0 || m.slots.length!=ComponentSlots.SIZE
            || w==null || w.isRemote || !m.allowed() || !MachineProfile.canRun(m)) return TileRecipeMachine.STOPPED;
        if (m.tier()<FLOOR) return TileSoloMachine.BETTER_CORE;
        Bed b=bed(m);
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        for (int a=-4;a<=4;a+=8) for (int d=0;d<=8;d+=8)
            if (!w.blockExists(m.xCoord-f.offsetX*d-f.offsetZ*a,m.yCoord,m.zCoord-f.offsetZ*d+f.offsetX*a))
                return TileRecipeMachine.STOPPED;
        // Occupancy and identities are cheap. Heavy chamber and NBT checks occur once per second.
        if (!b.seen || Integer.compareUnsigned(m.clock-b.checked,20)>=0) inspect(m,b,w);
        if (!b.valid || !sameBank(m,b)) return TileRecipeMachine.STOPPED;
        if (b.glass<m.tier()) return TileSoloMachine.COILS;
        return 0;
    }

    static int capacity(TileGrandMachine m) {
        return ThermalLimit.capacity(bed(m).coils,GTUtility.getTierExtended(m.volts()*m.amps()));
    }

    static int heat(TileGrandMachine m) {
        int value=Math.max(0,Math.min(HOT,m.own.getInteger(HEAT)));
        if (value<100 || m.getWorldObj()==null || !m.own.hasKey(LAST,4)) return value;
        long gap=m.getWorldObj().getTotalWorldTime()-m.own.getLong(LAST);
        return gap<20 ? value : value-(int)Math.min(value/100,gap/20)*100;
    }
    static int parallel(TileGrandMachine m) {
        int base=Math.max(1,Math.min(1_000_000,Configuration.Multiblocks.megaMachinesMax));
        return (int)((long)base*(360+heat(m)/100)/360);
    }
    static int dose(TileGrandMachine m) { return 250*(360+heat(m)/100)/360; }
    private static int left(TileGrandMachine m,String key) {
        int n=m.own.getInteger(key);
        return n>=0 && n<=19?n:0;
    }
    private static boolean enough(TileGrandMachine m,int n,boolean drain) {
        if (n<=0) return true;
        Fluid f=pyro();
        if (f==null) return false;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack s=m.fluidIn[i];
            if (s==null || s.getFluid()!=f || s.tag!=null || s.amount<=0) continue;
            int take=Math.min(s.amount,n);
            if (drain && (s.amount-=take)==0) m.fluidIn[i]=null;
            if ((n-=take)==0) return true;
        }
        return false;
    }
    private static int pyroBill(TileGrandMachine m) {
        return m.mode==1 && left(m,PYRO)==0?dose(m):0;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        ItemStack[] in=SteamRecipes.items(m);
        if (in.length<=(m.circuit>0?1:0)) return null;
        if ((m.why=hardware(m))!=0) return null;
        FluidStack[] fl=SteamRecipes.fluids(m);
        for (FluidStack f:fl) if (f.tag!=null) return null;
        GTRecipe r=SteamRecipes.find(RecipeMaps.blastFurnaceRecipes,in,fl,m.volts(),m.last);
        if (r==null || r.mFakeRecipe || !r.mEnabled || r.mSpecialItems!=null || r.mNeedsEmptyOutput
            || r.mEUt<=0 || r.mEUt>m.volts() || r.mDuration<1 || r.mDuration>GrandWork.LONGEST
            || r.mInputs.length>9 || r.mOutputs.length>9 || r.mFluidOutputs.length>m.fluidOut.length
            || r.mSpecialValue<0 || r.mOutputs.length+r.mFluidOutputs.length==0) return null;
        boolean real=false;
        for (ItemStack a:r.mInputs) if (a!=null && a.stackSize>0) {
            if (m.circuit>0 && a.getItem()==in[in.length-1].getItem()) return null;
            real=true;
        }
        if (!real) return null;
        for (ItemStack s:r.mOutputs) if (s!=null && (s.stackSize<=0 || s.stackSize>64)) return null;
        for (FluidStack s:r.mFluidOutputs) if (s!=null && (s.amount<=0 || s.amount>TileGrandMachine.FLUID_CAP)) return null;
        int surplus=capacity(m)-r.mSpecialValue;
        if (surplus<0) {m.why=TileSoloMachine.COLD;return null;}
        if (!enough(m,pyroBill(m),false)) {m.why=TileRecipeMachine.STOPPED;return null;}
        TileRecipeMachine.Job j;
        m.spare=surplus;
        try { j=SteamRecipes.run(m,r,1,in,fl); }
        finally { m.spare=0; }
        if (j==null) return null;
        j.extra=new NBTTagCompound();
        j.extra.setInteger(K,r.mSpecialValue);
        j.extra.setInteger(DURATION,r.mDuration);
        j.extra.setLong(PAID,0);
        m.saveSoon();
        return j;
    }

    // One in-order paid stroke. Completion is delivered by TileRecipeMachine.finish().
    static boolean step(TileGrandMachine m) {
        SoloWork handler=GrandWork.of(m.kind());
        if (!(handler instanceof EmberWork)) {m.status=TileRecipeMachine.STOPPED;return false;}
        EmberWork worker=(EmberWork)handler;
        Bed b=bed(m);
        if (b.paid && b.billed==m.clock) return false;
        m.used=m.level=0;
        m.onMagic=false;
        m.carry=0;
        TileRecipeMachine.Job j=m.job;
        if ((m.status=hardware(m))!=0) return false;
        m.status=TileRecipeMachine.STOPPED;
        if (j==null || j.extra==null || !j.extra.hasKey(PAID,4) || !j.extra.hasKey(K,3)
            || j.eut<=0 || j.parallel<=0 || j.parallel>100000 || j.made!=0 || m.mode<0 || m.mode>1) return false;
        if (j.eut>m.volts()) {m.status=TileSoloMachine.BETTER_CORE;return false;}
        int duration=j.extra.getInteger(DURATION),kelvin=j.extra.getInteger(K);
        long progress=j.extra.getLong(PAID),total=(long)duration*j.parallel;
        if (duration<1 || duration>GrandWork.LONGEST || progress<0 || progress>=total || kelvin<0) return false;
        int surplus=capacity(m)-kelvin;
        if (surplus<0) {m.status=TileSoloMachine.COLD;return false;}
        // VT224 perfect clock steps. Reserve actual combined watts and apply the native 5% heat discounts.
        double perTick=j.eut*.9*Math.pow(.95,surplus/900);
        long budget=m.amps()*m.volts();
        long lanes=Math.min(j.parallel,Math.min(parallel(m),(long)(budget/perTick)));
        if (lanes<1) {m.status=TileSoloMachine.BETTER_CORE;return false;}
        long speed=Math.min(2,duration);
        for (long watts=Math.max(j.eut,32)*lanes; speed<duration && watts<=budget/4 && perTick*lanes*4<=budget; watts*=4) {
            long next=Math.min(duration,speed*4);
            perTick*= (double)next/speed;
            speed=next;
        }
        long full=lanes*speed, remaining=total-progress, ordinary=Math.min(remaining,full);
        if (remaining<=4*ordinary && !m.fits(j.out,j.fluid,j.parallel)) {m.status=TileRecipeMachine.FULL;return false;}
        int bill=pyroBill(m);
        if (!enough(m,bill,false) || !Double.isFinite(m.eu) || !Double.isFinite(m.charge) || m.eu<0 || m.charge<0)
            return false;
        double cost=perTick*lanes*((double)ordinary/full);
        double base=m.eu>=cost?0:cost/TileSoloMachine.EU_PER_CHARGE;
        int level=Math.min(Math.min(3,m.overclock),(int)Math.min(3,(remaining-1)/ordinary));
        while (level>0 && m.charge<base+m.drain(level)) level--;
        if (level<0 || m.charge<base || !m.pay(cost,level==0?0:m.drain(level))) {
            m.status=TileRecipeMachine.NO_POWER;
            return false;
        }
        b.paid=true;
        b.billed=m.clock;
        // Wall time, not work units, governs temperature, exhaust and optional Pyrotheum.
        int heat=heat(m);
        if (m.mode==1) {
            enough(m,bill,true);
            m.own.setInteger(PYRO,bill==0?left(m,PYRO)-1:19);
        }
        int ticks=left(m,FUME);
        if (ticks==0 && GTMod.proxy.mPollution) Pollution.addPollution(m,worker.smoke);
        m.own.setInteger(FUME,ticks==0?19:ticks-1);
        m.own.setInteger(HEAT,Math.min(HOT,heat+(m.mode==1?6:1)));
        m.own.setLong(LAST,m.getWorldObj().getTotalWorldTime());
        progress+=Math.min(remaining,ordinary*(level+1L));
        j.extra.setLong(PAID,progress);
        j.power=cost;
        j.total=(double)total/full;
        j.bonus=j.done=(double)progress/full;
        m.level=level;
        m.status=TileRecipeMachine.RUNNING;
        m.saveSoon();
        return progress==total;
    }

    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<FLOOR) return "Fit ZPM or better.";
        Bed b=bed(m);
        if (b.bad>0) return "Bank "+b.bad+": pack "+NEED[b.bad-1]+" units.";
        if (b.valid && b.glass<m.tier()) return "Match the glass to the voltage core.";
        if (m.mode==1 && !enough(m,pyroBill(m),false)) return "Need "+dose(m)+" mB Pyrotheum.";
        if (b.seen && !b.valid) return "Check shell and top centre vent.";
        return (b.valid?capacity(m)+" K, ":"")+parallel(m)+" lanes"+(m.mode==1?", "+dose(m)+" mB/s":"");
    }
}
