package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.core.material.nuclear.MaterialsFluorides;
import gtPlusPlus.core.material.nuclear.MaterialsNuclides;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTENuclearReactor;

/** Aether Salt Reactor, GT #751. Only the GT-loaded grand factory constructs this worker.
 * Every machine owns its credit, never this shared worker. Charge buys bandwidth only. */
final class LFTRWork extends GrandWork {
    private static final String KEY="LFTR72", HEAT="LFTRHeat72", LAST="LFTRLast72";
    private static final int WARM=5000, AMPS=32, LASTS=1100; // GregTech's: 16 A for 2,000 ticks. Twice the power, a tenth more in all
    private static final ItemStack[] NONE=new ItemStack[0];

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>0 && s.stackSize<=s.getMaxStackSize()
            && !s.hasTagCompound();
    }

    private static ItemStack get(int n) {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (n<3) {
                GregtechItemList e=n==0 ? GregtechItemList.ThoriumReactor
                    : n==1 ? GregtechItemList.Casing_Reactor_I : GregtechItemList.Casing_Reactor_II;
                ItemStack s=e.hasBeenSet() ? e.get(1L) : null;
                if (!plain(s) || s.stackSize!=1) return null;
                if (n!=0) return s.getItemDamage()==11+n ? s : null;
                if (s.getItemDamage()!=751 || RecipeMaps.liquidFluorineThoriumReactorRecipes==null) return null;
                Object raw=ItemMachines.getMetaTileEntity(s);
                return raw instanceof MTENuclearReactor && ((MTENuclearReactor)raw).getRecipeMap()
                    ==RecipeMaps.liquidFluorineThoriumReactorRecipes ? s : null;
            }
            ItemList e=n==3 ? ItemList.Hatch_Input_IV : n==4 ? ItemList.Hatch_Output_IV
                : n==5 ? ItemList.Hatch_Muffler_IV : n==6 ? ItemList.Hatch_Maintenance
                : n==7 ? ItemList.Hatch_Dynamo_EV : n==8 ? ItemList.Hatch_Dynamo_IV : ItemList.Hatch_Dynamo_LuV;
            int id=n==3 ? 55 : n==4 ? 65 : n==5 ? 95 : n==6 ? 90 : n+27;
            ItemStack s=e.hasBeenSet() ? e.get(1L) : null;
            if (!plain(s) || s.stackSize!=1 || s.getItemDamage()!=id) return null;
            Object raw=ItemMachines.getMetaTileEntity(s);
            if (raw==null || n==5 && !(raw instanceof MTEHatchMuffler)) return null;
            if (n>=7 && (raw.getClass()!=MTEHatchDynamo.class || ((MTEHatchDynamo)raw).mTier!=n-3)) return null;
            return s;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() { return get(0); }
    static ItemStack input() { return get(3); }
    static ItemStack output() { return get(4); }

    static boolean available() {
        for (int i=0;i<=9;i++) if (get(i)==null) return false;
        return true;
    }

    static ItemStack stock(int i) {
        if (i<0 || i>8) return null;
        ItemStack s=get(i<2 ? 1 : i==2 ? 2 : i<7 ? 7 : i==7 ? 5 : 6);
        if (s!=null) s.stackSize=count(i);
        return s;
    }

    private static int count(int i) { return i==0 ? 64 : i==1 ? 18 : i==2 ? 48 : i==7 ? 4 : 1; }

    private final ItemStack[] hardware={get(1),get(2),get(5),get(6),get(7),get(8),get(9)};

    private int dynamo(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return 0;
        for (int i=4;i<=6;i++) if (s.isItemEqual(hardware[i])) return i;
        return 0;
    }

    private boolean accept(int i, ItemStack s) {
        if (!plain(s) || i<0 || i>8) return false;
        return i>=3 && i<=6 ? dynamo(s)>0 : s.isItemEqual(hardware[i<2 ? 0 : i==2 ? 1 : i-5]);
    }

    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        SoloWork w=GrandWork.of(GrandKind.LFTR);
        return w instanceof LFTRWork && ((LFTRWork)w).accept(i,s);
    }

    private int rating(TileGrandMachine m) {
        if (m.slots[TileSoloMachine.CORE]==null || m.slots[TileSoloMachine.CORE].stackSize!=1
            || m.tier()<4 || m.tier()>ItemVoltageCore.MAX) return 0;
        int t=dynamo(m.slots[3]);
        if (t==0) return 0;
        for (int i=0;i<9;i++) {
            ItemStack s=m.slots[i];
            if (!accept(i,s) || s.stackSize<count(i) || i>=4 && i<=6 && !s.isItemEqual(m.slots[3])) return 0;
            for (int j=0;j<i;j++) if (s==m.slots[j]) return 0;
        }
        return Math.min(t,m.tier());
    }

    private static Fluid feed(int tier) {
        return tier==4 ? MaterialsNuclides.LiFBeF2ZrF4U235.getFluid()
            : tier==5 ? MaterialsNuclides.LiFBeF2ZrF4UF4.getFluid()
            : tier==6 ? MaterialsNuclides.LiFBeF2ThF4UF4.getFluid() : null;
    }

    private static int grade(Fluid f) {
        if (f!=null) for (int t=4;t<=6;t++) if (feed(t)==f) return t;
        return 0;
    }

    private static boolean clean(FluidStack s) {
        return s!=null && s.tag==null && s.amount>0 && s.getFluid()!=null
            && FluidRegistry.getFluid(s.getFluid().getName())==s.getFluid();
    }

    private static boolean exact(FluidStack s,Fluid f,int n) {
        return clean(s) && s.getFluid()==f && s.amount==n;
    }

    static boolean intake(TileGrandMachine m, FluidStack f) {
        if (!clean(f)) return false;
        if (f.getFluid()==MaterialsNuclides.Li2BeF4.getFluid()) return true;
        if (grade(f.getFluid())==0) return false;
        for (FluidStack s:m.fluidIn)
            if (s!=null && grade(s.getFluid())!=0 && !s.isFluidEqual(f)) return false;
        return true;
    }

    @Override boolean takes(Fluid f) {
        return f!=null && (f==MaterialsNuclides.Li2BeF4.getFluid() || grade(f)!=0);
    }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return false; }
    @Override boolean ticks() { return true; }
    @Override String[] pages() { return new String[]{RecipeMaps.liquidFluorineThoriumReactorRecipes.unlocalizedName}; }

    private static boolean valid(GTRecipe r,int t) {
        if (t<4 || t>6 || r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialItems!=null
            || r.mDuration!=2000 || r.mEUt!=0 || r.mInputs.length!=0 || r.mOutputs.length!=0
            || r.mFluidInputs.length!=2 || r.mFluidOutputs.length!=4
            || r.getMetadataOrDefault(GTRecipeConstants.LFTR_OUTPUT_POWER,0)!=4*ItemVoltageCore.volts(t)
            || !exact(r.mFluidInputs[0],feed(t),100)
            || !exact(r.mFluidInputs[1],MaterialsNuclides.Li2BeF4.getFluid(),200)) return false;
        FluidStack[] out=r.mFluidOutputs;
        int last=t==4 ? 2 : t==5 ? 5 : 10;
        Fluid hex=MaterialsFluorides.URANIUM_HEXAFLUORIDE.getFluid();
        return exact(out[0],MaterialsNuclides.LiFBeF2UF4FP.getFluid(),25<<(t-4))
            && exact(out[1],t==4 ? MaterialsNuclides.LiFThF4.getFluid() : MaterialsNuclides.LiFBeF2ThF4.getFluid(),50<<(t-4))
            && exact(out[2],hex,2*last) && exact(out[3],hex,last);
    }

    private static GTRecipe recipe(int t) {
        GTRecipe match=null;
        for (GTRecipe r:RecipeMaps.liquidFluorineThoriumReactorRecipes.getAllRecipes()) if (valid(r,t)) {
            if (match!=null) return null;
            match=r;
        }
        return match;
    }

    static int rows() {
        int count=0;
        for (int t=4;t<=6;t++) if (recipe(t)!=null) count++;
        return count;
    }

    private static boolean open(TileGrandMachine m, World w, ForgeDirection d) {
        int x=m.xCoord,y=m.yCoord,z=m.zCoord;
        int a=x+d.offsetX-3*d.offsetZ,b=z+d.offsetZ+3*d.offsetX;
        int c=x-6*d.offsetX+3*d.offsetZ,e=z-6*d.offsetZ-3*d.offsetX;
        if (y<0 || y+4>=w.getActualHeight() || !w.checkChunksExist(Math.min(a,c),y,Math.min(b,e),
            Math.max(a,c),y+4,Math.max(b,e))) return false;
        for (int depth=2;depth<=4;depth+=2) {
            int dx=x-depth*d.offsetX,dz=z-depth*d.offsetZ;
            if (!w.isAirBlock(dx-d.offsetZ,y+4,dz+d.offsetX) || !w.isAirBlock(dx+d.offsetZ,y+4,dz-d.offsetX))
                return false;
        }
        return true;
    }

    private static long maxPackets(TileEntity te, long packets) {
        if (te instanceof IGregTechTileEntity) {
            Object raw=((IGregTechTileEntity)te).getMetaTileEntity();
            if (raw instanceof MTECable) return Math.min(packets,((MTECable)raw).mAmperage);
        }
        return te instanceof IBasicEnergyContainer
            ? Math.min(packets,((IBasicEnergyContainer)te).getInputAmperage()) : packets;
    }

    // Inputs are debited once, on the first accepted packet. Validate GT's own matcher and
    // debit against two private copies before calling an external receiver.
    private static boolean purchase(GTRecipe r,FluidStack a,FluidStack b) {
        FluidStack[] test={a.copy(),b.copy()};
        if (r.maxParallelCalculatedByInputs(1,test,NONE)<1) return false;
        r.consumeInput(1,test,NONE);
        return (test[0]==null ? 0 : test[0].amount)==a.amount-100
            && (test[1]==null ? 0 : test[1].amount)==b.amount-200;
    }

    private static void debit(TileGrandMachine m,int i,int n) {
        if ((m.fluidIn[i].amount-=n)==0) m.fluidIn[i]=null;
    }

    private static final class Trace {
        static final FluidStack DROP=MaterialsElements.getInstance().URANIUM233.getFluidStack(1);
    }

    // Room for all distinct outputs including BOTH GT entries of the same fluid and
    // worst-case trace rolls. No allocation or speculative additions to real tanks.
    private static boolean room(TileGrandMachine m,FluidStack[] out,int rolls) {
        if (!clean(Trace.DROP)) return false;
        int free=0, need=0, cap=m.fluidCap();
        for (FluidStack s:m.fluidOut) {
            if (s==null) free++;
            else if (!clean(s) || s.amount>cap) return false;
        }
        for (int j=0;j<4;j++) {
            FluidStack f=j==3 ? Trace.DROP : out[j];
            int n=j==3 ? rolls*10 : j==2 ? f.amount+out[3].amount : f.amount;
            if (n<=0) continue;
            boolean found=false;
            for (FluidStack s:m.fluidOut) if (s!=null && s.isFluidEqual(f)) {
                if (n>cap-s.amount) return false;
                found=true;
                break;
            }
            if (!found && (++need>free || n>cap)) return false;
        }
        return true;
    }

    private static void exhaust(TileGrandMachine m, World w,PowerLedger l) {
        if (++l.exhaust<20) return;
        l.exhaust=0;
        if (!GTMod.proxy.mPollution) return;
        MTEHatchMuffler h=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(m.slots[7]);
        int n=4*Math.max(0,h.calculatePollutionReduction(1000));
        if (n>0) Pollution.addPollution(w,m.xCoord>>4,m.zCoord>>4,n);
    }

    static long outputVolts(TileGrandMachine m) {
        return m.status==TileRecipeMachine.RUNNING && m.ledger!=null && m.ledger.sent>0
            ? m.ledger.rotorLimit/AMPS : 0;
    }

    @Override String note(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return "";
        TileGrandMachine m=(TileGrandMachine)tile;
        if (m.status==TileRecipeMachine.UNFINISHED) return "Check fittings, open all four roof vents and load the front.";
        if (m.status==TileRecipeMachine.FULL) return "Check the front receiver and return tanks.";
        if (m.status==TileSoloMachine.BETTER_CORE) return "Match four dynamos and the core to the fuel grade.";
        if (m.status==TileRecipeMachine.STOPPED) return "Check the program, machine and saved credit.";
        if (m.status==TileRecipeMachine.IDLE) return "Supply one LFTR fuel (100 mB) and LFTB (200 mB).";
        int heat=m.own.getInteger(HEAT);
        if (heat<WARM || m.ledger==null || m.ledger.sent==0) return "Warming up "+heat+" / "+WARM;
        return "Front: "+m.ledger.sent+" EU/t, "+outputVolts(m)+" V grade";
    }

    // Per-tile cache lives only while the body is loaded.
    private static final class Cache {
        int tier, facing, rating;
        long last=Long.MIN_VALUE;
        GTRecipe recipe;
    }

    private static boolean chamber(TileGrandMachine m, World w, ForgeDirection d,int from,int to) {
        for (int row=from;row<to;row++) {
            int depth=1+row%5;
            int x=m.xCoord-depth*d.offsetX, y=m.yCoord+1+row/5, z=m.zCoord-depth*d.offsetZ;
            for (int a=-2;a<=2;a++)
                if (!w.isAirBlock(x-a*d.offsetZ,y,z+a*d.offsetX)) return false;
        }
        return true;
    }

    @Override void stopped(TileSoloMachine tile) {
        tile.onMagic=false;
        tile.level=0;
        tile.used=0;
        if (tile.ledger!=null) tile.ledger.sent=tile.ledger.rotorLimit=0;
    }

    @Override void tick(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return;
        TileGrandMachine m=(TileGrandMachine)tile;
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.isInvalid() || m.kind()!=GrandKind.LFTR) return;
        long now=w.getTotalWorldTime();
        if (m.ampTick==now) return;
        m.ampTick=now;
        stopped(m);
        if (m.own.hasKey(LAST) && m.own.getLong(LAST)==now) return;
        if (!m.changed && m.clock%20!=0 && (m.status==TileRecipeMachine.IDLE || m.status==TileRecipeMachine.FULL
            || m.status==TileRecipeMachine.UNFINISHED || m.status==TileSoloMachine.BETTER_CORE)) return;
        Cache cache=m.live instanceof Cache ? (Cache)m.live : new Cache();
        m.live=cache;
        boolean look=m.changed || m.clock%20==0 || cache.last!=now-1 || cache.facing!=m.facing; // once a second is enough
        m.changed=false;
        m.status=TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || !MachineProfile.canRun(m) || m.job!=null || m.holding || m.mode!=0
            || m.redstone<0 || m.redstone>2) return;
        m.status=TileRecipeMachine.UNFINISHED;
        if (m.length!=7 || m.facing<2 || m.facing>5 || m.checkIn!=0 || m.unloaded) return;
        ForgeDirection d=ForgeDirection.getOrientation(m.facing);
        if (look && !open(m,w,d)) return;
        if (!m.allowed()) { m.status=TileRecipeMachine.STOPPED; return; }
        int rating=look ? cache.rating=rating(m) : cache.rating;
        if (rating==0) return;
        boolean fresh=!m.own.hasKey(KEY);
        NBTTagCompound ticket=fresh ? null : m.own.getCompoundTag(KEY);
        int a=-1,b=-1,t=0;
        m.status=TileRecipeMachine.STOPPED;
        if (fresh) {
            for (int i=0;i<m.fluidIn.length;i++) {
                FluidStack s=m.fluidIn[i];
                if (s==null) continue;
                if (!clean(s) || s.amount>m.fluidCap()) return;
                if (s.getFluid()==MaterialsNuclides.Li2BeF4.getFluid()) {
                    if (b!=-1) return;
                    b=i;
                } else {
                    if (a!=-1 || (t=grade(s.getFluid()))==0) return;
                    a=i;
                }
            }
            if (a<0 || b<0 || m.fluidIn[a].amount<100 || m.fluidIn[b].amount<200) {
                m.status=TileRecipeMachine.IDLE;
                if (m.own.hasKey(HEAT)) { m.own.removeTag(HEAT); m.saveSoon(); }
                return;
            }
        } else t=ticket.getInteger("Grade");
        if (t<4 || t>6) return;
        if (rating<t) { m.status=TileSoloMachine.BETTER_CORE; return; }
        boolean resume=look || cache.tier!=t;
        if (resume || cache.recipe==null) cache.recipe=recipe(t);
        GTRecipe r=cache.recipe;
        if (r==null || !r.mEnabled || r.mHidden || r.mFakeRecipe) return;
        long voltage=ItemVoltageCore.volts(t);
        long rate=AMPS*voltage, total=rate*LASTS, left=fresh ? total : ticket.getLong("Left");
        int heat=m.own.getInteger(HEAT);
        if (heat<0 || heat>WARM || !fresh && (left<=0 || left>=total || heat!=WARM
            || ticket.getLong("Total")!=total || ticket.getLong("Rate")!=rate)) return;
        if (resume && !chamber(m,w,d,0,10)) {
            m.status=TileRecipeMachine.UNFINISHED;
            return;
        }
        cache.tier=t;
        cache.facing=m.facing;
        cache.last=now;
        PowerLedger l=m.ledger();
        if (heat<WARM) {
            m.own.setLong(LAST,now);
            m.own.setInteger(HEAT,Math.min(WARM,heat+2));
            m.status=TileRecipeMachine.RUNNING;
            exhaust(m,w,l);
            m.saveSoon();
            return;
        }
        int x=m.xCoord+d.offsetX, z=m.zCoord+d.offsetZ, y=m.yCoord;
        m.status=TileRecipeMachine.FULL;
        if (!w.blockExists(x,y,z)) return;
        TileEntity te=com.valier.tweaks.grid.PowerTag.front(m,w,x,y,z);
        if (te==null || te==m || te.isInvalid() || te.getWorldObj()!=w || te.xCoord!=x || te.yCoord!=y || te.zCoord!=z
            || TileSoloMachine.of(te)==m) return;
        int oc=m.overclock>=1 && m.overclock<=3 && Double.isFinite(m.charge)
            ? PowerRules.boost(m.overclock,m.charge,m.drain(m.overclock)) : 0;
        long v=Math.min(voltage,left);
        long packets=maxPackets(te,Math.min(left/v,AMPS*(1L+oc)));
        if (packets<=0) return;
        long offer=v*packets;
        long sold=total-left;
        int rolls=(int)((sold+offer)/rate-sold/rate);
        if (!room(m,r.mFluidOutputs,rolls)) return;
        if (fresh && !purchase(r,m.fluidIn[a],m.fluidIn[b])) { m.status=TileRecipeMachine.STOPPED; return; }
        long sent=Math.min(offer,GridEnergy.pushRated(te,d,offer,v,packets));
        if (sent<=0) return;
        m.own.setLong(LAST,now);
        if (fresh) {
            debit(m,a,100);
            debit(m,b,200);
            ticket=new NBTTagCompound();
            ticket.setInteger("Grade",t);
            ticket.setLong("Total",total);
            ticket.setLong("Rate",rate);
            m.own.setTag(KEY,ticket);
        }
        left-=sent;
        ticket.setLong("Left",left);
        // A partial packet spends only its exact EU, never another portion of the fuel.
        int paid=(int)((sent-1)/rate);
        if (paid>0) m.charge=Math.max(0,m.charge-m.drain(paid));
        m.onMagic=paid>0;
        m.level=paid;
        int trace=0;
        for (long n=(sold+sent)/rate-sold/rate;n>0;n--)
            if (w.rand.nextInt(300*LASTS)<r.mDuration) trace+=1+w.rand.nextInt(10);
        if (trace>0) m.add(m.fluidOut,Trace.DROP,trace,true);
        if (left==0) {
            for (FluidStack f:r.mFluidOutputs) m.add(m.fluidOut,f,f.amount,true);
            m.own.removeTag(KEY);
        }
        l.sent=sent;
        l.rotorLimit=rate;
        m.status=TileRecipeMachine.RUNNING;
        exhaust(m,w,l);
        m.saveSoon();
    }
}
