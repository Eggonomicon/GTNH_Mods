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
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchAirIntake;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTELargeRocketEngine;
import toxiceverglades.dimension.DimensionEverglades;

/** #996. Real intake throughput and a liquid-hydrogen option distinct from
 * paid magic. Only an accepted packet spends a batch. */
final class RocketWork extends GrandWork {
    private static final int[] STOCK={62,8,12,4};
    private static final int AIR=12*5000/20;
    private static final int MAX_RATING=AIR*50+49;
    private static final String LAST="CometAt85", CREDIT="CometCredit85", HEAT="CometHeat85";
    private static final String OIL="CometCO285", COLD="CometCO2Cool85";
    private final ItemStack[] parts=new ItemStack[STOCK.length];
    private final MTEHatchMuffler filter;
    private final Fluid oil,coolant;

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }

    private static ItemStack pick(ItemList part) {
        ItemStack s=part.hasBeenSet()?part.get(1L):null;
        return plain(s) && s.stackSize==1?s:null;
    }

    static ItemStack input() { return pick(ItemList.Hatch_Input_IV); }
    static ItemStack maintenance() { return pick(ItemList.Hatch_Maintenance); }
    static ItemStack muffler() {
        ItemStack s=pick(ItemList.Hatch_Muffler_IV);
        return s!=null && ItemMachines.getMetaTileEntity(s) instanceof MTEHatchMuffler ? s:null;
    }

    private static ItemStack pick(GregtechItemList part) {
        ItemStack s=part.hasBeenSet()?part.get(1L):null;
        return plain(s) && s.stackSize==1?s:null;
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s=pick(GregtechItemList.Controller_RocketEngine);
            return s!=null && MetaTileEntityIDs.Controller_RocketEngine.ID==996 && s.getItemDamage()==996
                && ItemMachines.getMetaTileEntity(s) instanceof MTELargeRocketEngine?s:null;
        } catch (RuntimeException | LinkageError missing) { return null; }
    }

    static ItemStack stock(int i) {
        if (!MachineProfile.gregTech()) return null;
        switch (i) {
            case 0:return pick(GregtechItemList.Casing_RocketEngine);
            case 1:return new ItemStack(Casings.InconelReinforcedCasing.getBlock(),1,Casings.InconelReinforcedCasing.getBlockMeta());
            case 2:return pick(GregtechItemList.Hatch_Air_Intake);
            case 3:return input();
            case 4:return pick(ItemList.Hatch_Dynamo_IV);
            default:return null;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (donor()==null || maintenance()==null || muffler()==null || dynamo(stock(4))==null
                || RecipeMaps.rocketFuels==null || Materials.CarbonDioxide.getGas(1)==null
                || GTPPFluids.LiquidHydrogen==null || GTPPFluids.LiquidHydrogen==Materials.CarbonDioxide.getGas(1).getFluid()) return false;
            for (int i=0;i<STOCK.length;i++) {
                ItemStack s=stock(i);
                if (!plain(s) || s.getMaxStackSize()<STOCK[i]) return false;
            }
            Object a=ItemMachines.getMetaTileEntity(stock(2));
            if (!(a instanceof MTEHatchAirIntake)) return false;
            MTEHatchAirIntake intake=(MTEHatchAirIntake)a;
            return intake.getAmountOfFluidToGenerate()==5000 && intake.getMaxTickTime()==20;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    RocketWork() {
        oil=Materials.CarbonDioxide.getGas(1).getFluid();
        coolant=GTPPFluids.LiquidHydrogen;
        filter=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler());
        for (int i=0;i<parts.length;i++) parts[i]=stock(i);
    }

    private static MTEHatchDynamo dynamo(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return null;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchDynamo.class
            && !raw.getClass().getName().equals("tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti")) return null;
        MTEHatchDynamo d=(MTEHatchDynamo)raw;
        long a=d.maxAmperesOut();
        return d.mTier>=5 && d.mTier<=ItemVoltageCore.MAX && d.maxEUOutput()==ItemVoltageCore.volts(d.mTier)
            && (a==1 || a==4 || a==16 || a==64) ? d:null;
    }

    static int amps(TileGrandMachine m) {
        MTEHatchDynamo d=dynamo(m.slots[4]);
        return d!=null && d.mTier==m.tier()?(int)Math.min(16,d.maxAmperesOut()):0;
    }

    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech() || !plain(s) || i<0 || i>4) return false;
        try {
            return i==4 ? dynamo(s)!=null:s.isItemEqual(stock(i));
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private boolean ready(TileGrandMachine m) {
        for (int i=0;i<parts.length;i++) {
            ItemStack s=m.slots[i];
            if (!plain(s) || s.stackSize!=STOCK[i] || !s.isItemEqual(parts[i])) return false;
        }
        for (int i=5;i<TileRecipeMachine.IN;i++) if (m.slots[i]!=null) return false;
        return true;
    }

    private static int fuel(Fluid f) {
        if (f==null || f==FluidRegistry.WATER || f!=FluidRegistry.getFluid(f.getName())) return 0;
        GTRecipe r=RecipeMaps.rocketFuels.getBackend().findFuel(new FluidStack(f,1));
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialValue<=0 || r.mSpecialItems!=null
            || r.mFluidOutputs.length!=0 || r.mOutputs.length!=0 || r.mInputs.length!=0 || r.mFluidInputs.length!=1) return 0;
        FluidStack s=r.mFluidInputs[0];
        return s!=null && s.getFluid()==f && s.amount>0 && s.tag==null?r.mSpecialValue:0;
    }

    static boolean intake(TileGrandMachine m,FluidStack s) {
        if (s==null || s.tag!=null || s.amount<=0 || !m.pours(s.getFluid())) return false;
        Fluid p=Materials.CarbonDioxide.getGas(1).getFluid(), c=GTPPFluids.LiquidHydrogen;
        if (s.getFluid()==p || s.getFluid()==c) return true;
        for (FluidStack f:m.fluidIn) if (f!=null && f.getFluid()!=p && f.getFluid()!=c && f.getFluid()!=s.getFluid()) return false;
        return true;
    }

    @Override boolean ticks() { return true; }
    @Override boolean takes(Fluid f) { return f!=null && (f==oil || f==coolant || fuel(f)>0); }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {return false;}
    @Override String[] pages() {return new String[]{RecipeMaps.rocketFuels.unlocalizedName};}
    @Override String note(TileSoloMachine m) {
        if (m.status==TileRecipeMachine.UNFINISHED) return "Check stock, twelve side intakes and rear vent";
        if (m.status==TileSoloMachine.BETTER_CORE) return "Match an IV+ core and dynamo";
        if (m.status==TileRecipeMachine.FULL) return "Needs a rated front receiver";
        if (m.status==TileSoloMachine.LACKS) return "Spooling to ignition. Hold this fuel supply";
        return "GT rocket fuel, carbon dioxide and optional liquid hydrogen";
    }

    // Same two breakpoints and pre-coolant curve as .277. Long products
    // prevent overflow on full VT tanks. A zero increment cannot ignite.
    static int rating(int cv,int n,boolean cool) {
        if (n<5 || n>4_000_000 || cv<1) return 0;
        long base=(long)cv*3*n/20;
        double result=base;
        if (base>30000) {
            double root=Math.cbrt(base),factor=31.072325/root;
            if (base>=80000) factor*=43.0886938/root;
            result=factor*base;
        }
        return result>Integer.MAX_VALUE/3?Integer.MAX_VALUE:(int)result*(cool?3:1);
    }

    private static final class Lot {
        final Fluid fluid;
        final int amount,cv,rated,heat,cost;
        final boolean cool;
        final long rate;
        Lot(Fluid f,int value,int n,boolean chilled,int start) {
            fluid=f;cv=value;amount=n;cool=chilled;
            rated=rating(cv,n,cool);
            heat=Math.min(start,rated);
            cost=cool?Math.max(1,(3*rated)/1000):0;
            long ordinary=16384L*heat/10000;
            rate=ordinary*22/10;
        }
        NBTTagCompound receipt() {
            NBTTagCompound t=new NBTTagCompound();
            t.setString("Fuel",fluid.getName());
            t.setInteger("N",amount);t.setInteger("Start",heat);t.setInteger("CV",cv);
            t.setBoolean("Cold",cool);t.setLong("Left",rate*10);
            return t;
        }
    }

    private static Lot paid(TileGrandMachine m,NBTTagCompound t) {
        int n=t.getInteger("N"), start=t.getInteger("Start");
        if (!t.hasKey("N",3) || !t.hasKey("Start",3) || !t.hasKey("Fuel",8) || !t.hasKey("CV",3)
            || !t.hasKey("Cold",1) || !t.hasKey("Left",4) || n<5 || n>4_000_000 || start<2000 || start>MAX_RATING) return null;
        Lot a=m.live instanceof Lot?(Lot)m.live:null;
        if (a==null) {
            Fluid f=FluidRegistry.getFluid(t.getString("Fuel"));
            int cv=fuel(f);
            if (cv<=0) return null;
            a=new Lot(f,cv,n,t.getBoolean("Cold"),start);
        }
        if (a.amount!=n || a.heat!=start || !a.fluid.getName().equals(t.getString("Fuel"))
            || a.cv!=t.getInteger("CV") || a.cool!=t.getBoolean("Cold") || a.rated>MAX_RATING) return null;
        long left=t.getLong("Left");
        return left>0 && left<=a.rate*10?a:null;
    }

    private static int service(NBTTagCompound own,boolean cold) {
        int credit=own.getInteger(cold?COLD:OIL);
        return credit>=20?0:cold?3:1;
    }

    private Lot select(Fluid f,int cv,int qty,boolean chilled,int start) {
        int n=(int)(qty*(chilled?.3:.9));
        // Keep the feed local to twelve standard air intakes. Bound the
        // search by the size of an int, never by the number of mB.
        if (rating(cv,n,chilled)>MAX_RATING) {
            int lo=0,hi=n;
            while (lo<hi) {
                int mid=(lo+hi+1)>>>1;
                if (rating(cv,mid,chilled)>MAX_RATING) hi=mid-1;
                else lo=mid;
            }
            n=lo;
        }
        Lot a=new Lot(f,cv,n,chilled,start);
        return a.rated>=2000 && a.rated<=MAX_RATING?a:null;
    }

    private Lot next(TileGrandMachine m,int start) {
        Fluid type=null;
        int n=0,oilCount=0,coolCount=0;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack s=m.fluidIn[i];
            if (s==null) continue;
            for (int j=0;j<i;j++) if (m.fluidIn[j]==s) return null;
            Fluid f=s.getFluid();
            if (f==null || s.amount<=0 || s.amount>m.fluidCap() || s.tag!=null) return null;
            if (f==oil) oilCount+=s.amount;
            else if (f==coolant) coolCount+=s.amount;
            else {
                if (type!=null && f!=type) return null;
                type=f;
                n+=Math.min(4_000_000-n,s.amount);
            }
        }
        int cv=fuel(type);
        if (cv==0) return null;
        if (coolCount>0 && oilCount>=service(m.own,true)) {
            Lot cold=select(type,cv,n,true,start);
            if (cold!=null && coolCount>=cold.cost) return cold;
        }
        return oilCount<service(m.own,false)?null:select(type,cv,n,false,start);
    }

    private static void debit(TileGrandMachine m,Fluid fuel,int n) {
        for (int i=0;i<m.fluidIn.length && n>0;i++) {
            FluidStack s=m.fluidIn[i];
            if (s==null || s.getFluid()!=fuel) continue;
            int used=Math.min(n,s.amount);
            n-=used;
            s.amount-=used;
            if (s.amount==0) m.fluidIn[i]=null;
        }
    }

    private static long maxPackets(TileEntity te,long packets) {
        if (te instanceof IGregTechTileEntity) {
            Object a=((IGregTechTileEntity)te).getMetaTileEntity();
            if (a instanceof MTECable) return Math.min(packets,((MTECable)a).mAmperage);
        }
        return te instanceof IBasicEnergyContainer
            ? Math.min(packets,((IBasicEnergyContainer)te).getInputAmperage()) : packets;
    }

    private static boolean loaded(TileGrandMachine m,World w,ForgeDirection d,boolean look) {
        int y=m.yCoord,x=m.xCoord-4*d.offsetX,z=m.zCoord-4*d.offsetZ;
        if (m.length!=9 || m.checkIn!=0 || m.unloaded || y<0 || y+2>=w.getActualHeight()
            || w.provider==null || w.provider.dimensionId==-1 || w.provider.dimensionId==DimensionEverglades.DIMID) return false;
        // Two blocks outside the centre line for intake air. Extend through
        // the rear exhaust and both possible neighbours of the power test.
        int dx=2+4*Math.abs(d.offsetX),dz=2+4*Math.abs(d.offsetZ);
        if (!w.checkChunksExist(x-dx,y,z-dz,x+dx,y+2,z+dz)) return false;
        if (!look) return true;
        if (!w.isAirBlock(m.xCoord-9*d.offsetX,y+1,m.zCoord-9*d.offsetZ)) return false;
        for (int h=2;h<=7;h++) for (int a=-2;a<=2;a+=4) {
            int xx=m.xCoord-h*d.offsetX+a*d.offsetZ,zz=m.zCoord-h*d.offsetZ-a*d.offsetX;
            if (!w.isAirBlock(xx,y+1,zz)) return false;
        }
        return true;
    }

    @Override void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m=(TileGrandMachine)t;
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.isInvalid() || m.kind()!=GrandKind.ROCKETDYNE) return;
        long now=w.getTotalWorldTime();
        NBTTagCompound own=m.own;
        if (m.ampTick==now || own.hasKey(LAST,4) && own.getLong(LAST)==now) return;
        m.ampTick=now;
        int status=m.status;
        m.level=0;m.used=0;m.onMagic=false;
        PowerLedger ledger=m.ledger();
        ledger.sent=ledger.rotorLimit=0;
        if (!m.changed && m.clock%20!=0 && (status==TileRecipeMachine.IDLE || status==TileRecipeMachine.FULL
            || status==TileRecipeMachine.UNFINISHED || status==TileSoloMachine.BETTER_CORE)) return;
        boolean look=m.changed || m.clock%20==0 || status!=TileRecipeMachine.RUNNING; // its parts and its air, once a second
        m.changed=false;
        m.status=TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || !MachineProfile.canRun(m) || m.job!=null || m.holding
            || m.facing<2 || m.facing>5 || m.mode!=0 || m.redstone<0 || m.redstone>2
            || m.overclock<0 || m.overclock>3 || m.slots.length!=TileSoloMachine.SLOTS
            || !Double.isFinite(m.charge) || m.charge<0 || m.charge>m.chargeCap()) return;
        m.status=TileRecipeMachine.IDLE;
        boolean active=own.hasKey(CREDIT);
        if (!active) {
            boolean any=false;
            for (FluidStack stack:m.fluidIn) if (stack!=null && stack.getFluid()!=oil && stack.getFluid()!=coolant) {any=true;break;}
            if (!any) return;
        }
        m.status=TileSoloMachine.BETTER_CORE;
        int amps=amps(m);
        long voltage=m.volts(),cap=voltage*amps;
        if (amps<=0 || voltage!=ItemVoltageCore.volts(m.tier()) || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])
            || m.slots[TileSoloMachine.CORE].stackSize!=1) return;
        m.status=TileRecipeMachine.IDLE;
        if (active && !own.hasKey(CREDIT,10)) return;
        NBTTagCompound receipt=active?own.getCompoundTag(CREDIT):null;
        if (own.getInteger(OIL)<0 || own.getInteger(OIL)>=72 || own.getInteger(COLD)<0 || own.getInteger(COLD)>=72) return;
        int heat=own.hasKey(LAST,4) && own.getLong(LAST)==now-1?own.getInteger(HEAT):0;
        if (heat<0 || heat>MAX_RATING) return;
        Lot lot=active?paid(m,receipt):next(m,heat);
        if (lot==null) return;
        m.status=TileRecipeMachine.UNFINISHED;
        ForgeDirection d=ForgeDirection.getOrientation(m.facing);
        if (look && !ready(m) || !loaded(m,w,d,look) || !m.allowed()) return;
        int x=m.xCoord+d.offsetX,y=m.yCoord,z=m.zCoord+d.offsetZ;
        m.status=TileRecipeMachine.FULL;
        TileEntity te=com.valier.tweaks.grid.PowerTag.front(m,w,x,y,z);
        if (te==null || te==m || te.isInvalid() || te.getWorldObj()!=w || te.xCoord!=x || te.yCoord!=y || te.zCoord!=z
            || TileSoloMachine.of(te)==m || maxPackets(te,1)<1) return;
        // A cold shaft cannot request power yet. Do not spend fuel or charge
        // before a sink actually accepts energy. Priming never earns credit.
        if (!active && lot.heat<2000) {
            own.setInteger(HEAT,Math.min(2000,lot.heat+2*(lot.rated/2000)));
            own.setLong(LAST,now);
            m.status=TileSoloMachine.LACKS;
            m.saveSoon();
            return;
        }
        long left=active?receipt.getLong("Left"):lot.rate*10;
        long budget=Math.min(left,Math.min(cap,lot.rate));
        long lane=1+(budget-1)/voltage,v=budget/lane,base=lane*v;
        int level=PowerRules.boost(m.overclock,m.charge,m.drain(m.overclock));
        long packets=maxPackets(te,lane*(1+level));
        if (packets<1) return;
        long sent=Math.min(v*packets,GridEnergy.pushRated(te,d,v*packets,v,packets));
        if (sent<=0) return;
        if (!active) {
            int service=service(own,lot.cool);
            String key=lot.cool?COLD:OIL;
            debit(m,lot.fluid,lot.amount*(lot.cool?3:1));
            debit(m,oil,service);
            debit(m,coolant,lot.cost);
            own.setInteger(key,own.getInteger(key)+(service==0?0:72)-20);
            receipt=lot.receipt();
            own.setTag(CREDIT,receipt);
        }
        long due=Math.min(base,sent);
        if (left==due) {
            own.removeTag(CREDIT);
            own.setInteger(HEAT,Math.min(lot.rated,lot.heat+20*(lot.rated/2000)));
        } else receipt.setLong("Left",left-due);
        m.live=left==due?null:lot;
        own.setLong(LAST,now);
        int paid=(int)((sent-1)/base);
        if (paid>0) m.charge=Math.max(0,m.charge-m.drain(paid));
        m.level=paid;m.onMagic=paid>0;m.status=TileRecipeMachine.RUNNING;
        ledger.sent=sent;
        m.saveSoon();
        if (!active && GTMod.proxy.mPollution) {
            int p=filter.calculatePollutionReduction(1500*(lot.rated/10000));
            if (p>0) Pollution.addPollution(w,m.xCoord>>4,m.zCoord>>4,p);
        }
    }
}
