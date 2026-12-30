package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.MTENuclearSaltProcessingPlant;

/** Native cell-free recipe map. All consumables are fluids. The seven installed parts stay in place. */
final class NuclearSaltWork extends SoloWork {
    private static final String MARK = "Prism70";
    private static boolean plain(ItemStack s) {
        return s != null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }

    private static boolean clean(FluidStack f) {
        return f!=null && f.tag==null && f.amount>0 && f.getFluid()!=null
            && FluidRegistry.getFluid(f.getFluid().getName())==f.getFluid();
    }

    private static ItemStack get(int what) {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (what == 0) {
                if (!GregtechItemList.Nuclear_Salt_Processing_Plant.hasBeenSet()) return null;
                ItemStack s = GregtechItemList.Nuclear_Salt_Processing_Plant.get(1L);
                if (!plain(s) || s.getItemDamage()!=749) return null;
                Object raw = ItemMachines.getMetaTileEntity(s);
                return raw instanceof MTENuclearSaltProcessingPlant && RecipeMaps.nuclearSaltProcessingPlantRecipes!=null
                    && ((MTENuclearSaltProcessingPlant)raw).getRecipeMap()==RecipeMaps.nuclearSaltProcessingPlantRecipes
                    && RecipeMaps.nuclearSaltProcessingPlantRecipes.getAmperage()==1 ? s : null;
            }
            if (what == 6) {
                GregtechItemList e = GregtechItemList.Casing_SolarTower_HeatContainment;
                ItemStack s = e.hasBeenSet() ? e.get(1L) : null;
                return plain(s) && s.getItemDamage()==8 ? s : null;
            }
            ItemList e = what==1 ? ItemList.Hatch_Input_IV : what==2 ? ItemList.Hatch_Output_IV
                : what==3 ? ItemList.Hatch_Input_Bus_IV : what==4 ? ItemList.Hatch_Output_Bus_IV
                : what==5 ? ItemList.Casing_IV : what==7 ? ItemList.Hatch_Energy_IV
                : what==8 ? ItemList.Hatch_Muffler_IV : ItemList.Hatch_Maintenance;
            ItemStack s = e.hasBeenSet() ? e.get(1L) : null;
            if (!plain(s) || s.stackSize!=1) return null;
            if (what==5) return s.getItemDamage()==5 ? s : null;
            int id = what<=4 ? 45 + what*10 : what==7 ? 45 : what==8 ? 95 : 90;
            return s.getItemDamage()==id && ItemMachines.getMetaTileEntity(s)!=null ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() { return get(0); }
    static ItemStack input() { return get(1); }
    static ItemStack output() { return get(2); }
    static ItemStack inputBus() { return get(3); }
    static ItemStack outputBus() { return get(4); }

    static boolean available() {
        for (int i=0;i<=9;i++) if (get(i)==null) return false;
        return true;
    }

    static ItemStack stock(int i) {
        return i<0 || i>6 ? null : get(i==0 ? 5 : i==1 ? 6 : i<4 ? 7 : i<6 ? 8 : 9);
    }

    private static int tier(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return 0;
        Object raw = ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int tier=((MTEHatchEnergy)raw).mTier;
        return tier>=5 && tier<=ItemVoltageCore.MAX ? tier : 0;
    }

    private final ItemStack casing=stock(0), insulated=stock(1), muffler=stock(4), maintenance=stock(6);

    private boolean accepts(int i,ItemStack s) {
        if (i<0 || i>6 || !plain(s)) return false;
        if (i<2) return s.isItemEqual(i==0 ? casing : insulated);
        if (i<4) return tier(s)>0;
        return s.stackSize==1 && s.isItemEqual(i==6 ? maintenance : muffler);
    }

    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        SoloWork w=GrandWork.of(GrandKind.NUCLEAR_SALT);
        return w instanceof NuclearSaltWork && ((NuclearSaltWork)w).accepts(i,s);
    }

    static int grade(TileGrandMachine m) {
        if (!MachineProfile.gregTech() || m.tier()<5 || m.tier()>ItemVoltageCore.MAX
            || m.slots[TileSoloMachine.CORE]==null || m.slots[TileSoloMachine.CORE].stackSize!=1) return 0;
        int a=tier(m.slots[2]);
        return a!=0 && m.slots[2]!=m.slots[3] && a==tier(m.slots[3]) ? Math.min(a,m.tier()) : 0;
    }

    static boolean supply(TileGrandMachine m,long voltage) {
        int t=grade(m);
        return t>=5 && voltage>0 && voltage<=ItemVoltageCore.volts(t) && m.length==3 && !m.unloaded && !m.isInvalid();
    }

    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return false; }

    @Override boolean takes(Fluid f) {
        return f!=null && FluidRegistry.getFluid(f.getName())==f && RecipeMaps.nuclearSaltProcessingPlantRecipes.containsInput(f);
    }

    static boolean intake(TileGrandMachine m,FluidStack f) {
        if (!clean(f)) return false;
        SoloWork w=GrandWork.of(GrandKind.NUCLEAR_SALT);
        if (!(w instanceof NuclearSaltWork) || !w.takes(f.getFluid())) return false;
        FluidStack prior=null;
        for (FluidStack t : m.fluidIn) if (t!=null) {
            if (t.isFluidEqual(f)) return true;
            if (prior!=null) return false;
            prior=t;
        }
        if (prior==null) return true;
        for (GTRecipe r : RecipeMaps.nuclearSaltProcessingPlantRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mHidden || r.mFakeRecipe || r.mFluidInputs.length!=2) continue;
            FluidStack a=r.mFluidInputs[0], b=r.mFluidInputs[1];
            if (a==null || b==null) continue;
            if (a.isFluidEqual(prior) && b.isFluidEqual(f) || b.isFluidEqual(prior) && a.isFluidEqual(f)) return true;
        }
        return false;
    }

    @Override String[] pages() { return new String[]{RecipeMaps.nuclearSaltProcessingPlantRecipes.unlocalizedName}; }

    private static boolean program(int n) { return n==1 || n==7 || n==8 || n==17 || n==18; }

    @Override String note(TileSoloMachine m) {
        if (m.job==null && !program(m.circuit)) return "Set circuit 1, 7, 8, 17 or 18.";
        if (m.tier()<5) return "Fit an IV core or better.";
        if (grade((TileGrandMachine)m)==0) return "Match IV+ energy hatches in slots 3-4.";
        if (m.status==TileSoloMachine.LACKS) return "Check retained parts and both roof vents.";
        if (m.status==TileRecipeMachine.FULL) return "Make room for all products.";
        return "Two fluids, no cells. Keep both vents clear.";
    }

    private static boolean open(TileGrandMachine m) {
        World w=m.getWorldObj();
        if (w==null || w.isRemote || w.provider==null || m.facing<2 || m.facing>5 || m.yCoord<0
            || m.yCoord+5>=w.getActualHeight() || m.length!=3 || m.checkIn!=0 || m.unloaded || m.isInvalid()) return false;
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-f.offsetX,z=m.zCoord-f.offsetZ,y=m.yCoord;
        int rx=4*Math.abs(f.offsetZ)+Math.abs(f.offsetX),rz=4*Math.abs(f.offsetX)+Math.abs(f.offsetZ);
        if (!w.blockExists(x-rx,y,z-rz) || !w.blockExists(x-rx,y,z+rz) || !w.blockExists(x+rx,y,z-rz)
            || !w.blockExists(x+rx,y,z+rz) || w.getTileEntity(m.xCoord,y,m.zCoord)!=m) return false;
        int a=3*f.offsetZ,b=3*f.offsetX;
        return w.isAirBlock(x+a,y+5,z+b) && w.isAirBlock(x-a,y+5,z-b);
    }

    private int setup(TileGrandMachine m) {
        m.why=TileRecipeMachine.STOPPED;
        if (m.kind()!=GrandKind.NUCLEAR_SALT || m.mode!=0 || m.overclock<0 || m.overclock>3
            || m.redstone<0 || m.redstone>2 || !MachineProfile.canRun(m)) return 0;
        int t=grade(m);
        if (t==0) { m.why=TileSoloMachine.BETTER_CORE; return 0; }
        m.why=TileSoloMachine.LACKS;
        if (!accepts(0,m.slots[0]) || m.slots[0].stackSize<58 || !accepts(1,m.slots[1]) || m.slots[1].stackSize<30
            || !accepts(4,m.slots[4]) || !accepts(5,m.slots[5]) || m.slots[4]==m.slots[5] || !accepts(6,m.slots[6])
            || m.slots[7]!=null || m.slots[8]!=null || !open(m)) return 0;
        if (!m.allowed()) { m.why=TileRecipeMachine.STOPPED; return 0; }
        m.why=0;
        return t;
    }

    /** Map generated by GT after loading the two compact maps. No reconstruction from cell recipes. */
    private static boolean route(GTRecipe r,ItemStack dial,long voltage) {
        if (r==null || r.mHidden || !r.mEnabled || r.mFakeRecipe || r.mSpecialItems!=null || r.mNeedsEmptyOutput
            || r.mSpecialValue!=0 || r.mDuration<1 || r.mEUt<1 || r.mEUt>voltage || r.mInputs.length!=1
            || r.mFluidInputs.length!=2 || r.mFluidOutputs.length<1 || r.mFluidOutputs.length>3 || r.mOutputs.length>6
            || r.getMetadata(GTRecipeConstants.RESEARCH_ITEM)!=null || r.getMetadata(GTRecipeConstants.SCANNING)!=null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA)!=null
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return false;
        ItemStack selector=r.mInputs[0];
        if (selector==null || selector.stackSize!=0 || selector.hasTagCompound() || dial==null
            || !selector.isItemEqual(dial) || r.getInputChance(0)!=10000) return false;
        for (int i=0;i<2;i++) if (!clean(r.mFluidInputs[i]) || r.getFluidInputChance(i)!=10000) return false;
        if (r.mFluidInputs[0].isFluidEqual(r.mFluidInputs[1])) return false;
        for (int i=0;i<r.mOutputs.length;i++)
            if (!plain(r.mOutputs[i]) || r.getOutputChance(i)<0 || r.getOutputChance(i)>10000) return false;
        for (int i=0;i<r.mFluidOutputs.length;i++)
            if (!clean(r.mFluidOutputs[i]) || r.mFluidOutputs[i].amount>4_000_000 || r.getFluidOutputChance(i)<0
                || r.getFluidOutputChance(i)>10000) return false;
        return true;
    }

    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        long paidAt=Long.MIN_VALUE;
        Active(TileRecipeMachine.Job j,GTRecipe r) { job=j; row=r; }
    }

    private static boolean same(GTRecipe r, TileRecipeMachine.Job j) {
        NBTTagCompound e=j.extra;
        if (r.mEUt!=j.eut || r.mDuration!=e.getInteger("Duration") || r.mOutputs.length!=j.out.length
            || r.mFluidOutputs.length!=j.fluid.length) return false;
        for (int i=0;i<2;i++)
            if (!r.mFluidInputs[i].getFluid().getName().equals(e.getString("Feed"+i))
                || r.mFluidInputs[i].amount!=e.getInteger("Volume"+i)) return false;
        for (int i=0;i<j.out.length;i++)
            if (!plain(j.out[i]) || !j.out[i].isItemEqual(r.mOutputs[i]) || j.out[i].stackSize!=r.mOutputs[i].stackSize
                || j.chance[i]!=r.getOutputChance(i)) return false;
        for (int i=0;i<j.fluid.length;i++)
            if (!clean(j.fluid[i]) || !j.fluid[i].isFluidEqual(r.mFluidOutputs[i]) || j.fluid[i].amount!=r.mFluidOutputs[i].amount
                || j.fluidChance[i]!=r.getFluidOutputChance(i)) return false;
        return true;
    }

    static boolean ready(TileGrandMachine m) {
        SoloWork base=GrandWork.of(GrandKind.NUCLEAR_SALT);
        if (!(base instanceof NuclearSaltWork) || m.overclock<0 || m.overclock>3) return false;
        TileRecipeMachine.Job j=m.job;
        if (j==null) return true;
        if (m.live instanceof Active && ((Active) m.live).job == j && m.status == TileRecipeMachine.RUNNING && !m.changed && m.clock % 20 != 0 && j.total - j.done > 10 && m.allowed()) {
            m.why = 0; // all of the below once a second is enough
            return true;
        }
        int current=((NuclearSaltWork)base).setup(m);
        if (current==0) return false;
        m.why=TileRecipeMachine.STOPPED;
        NBTTagCompound e=j.extra;
        if (e==null || !e.getBoolean(MARK) || j.eut<1 || j.made!=0 || j.parallel<1 || j.parallel!=e.getInteger("Orders")
            || j.chance.length!=j.out.length || j.fluidChance.length!=j.fluid.length || !Double.isFinite(j.power)
            || !Double.isFinite(j.total) || !Double.isFinite(j.done) || j.done<0 || j.done>=j.total
            || j.power!=e.getDouble("Rate") || j.total!=e.getDouble("Ticks") || j.power<=0 || j.total<1) return false;
        int t=e.getInteger("Grade");
        if (t<5 || current<t) { m.why=TileSoloMachine.BETTER_CORE; return false; }
        long v=ItemVoltageCore.volts(t);
        if (j.parallel>2*t || (long)j.parallel*j.eut>v*4L || j.power>v*4L) return false;
        Active a=m.live instanceof Active ? (Active)m.live : null;
        boolean restore=a==null || a.job!=j;
        if (restore) {
            ItemStack dial=SteamRecipes.circuit(e.getInteger("Dial")); // what it was set to then
            for (GTRecipe row : RecipeMaps.nuclearSaltProcessingPlantRecipes.getAllRecipes()) {
                if (route(row,dial,v) && same(row,j) && SoloRecipes.refuses(m,row)==0) {
                    m.live=a=new Active(j,row);
                    break;
                }
            }
            if (a==null || a.job!=j) return false;
        }
        if (!a.row.mEnabled || a.row.mFakeRecipe || a.row.mHidden) return false;
        boolean commit=GrandWork.last(m,j);
        if (restore || commit || m.status==TileRecipeMachine.FULL || m.changed && m.clock%20==0) {
            if (commit && !same(a.row,j)) return false;
            if (!m.fits(j.out,j.fluid,j.parallel)) { m.why=TileRecipeMachine.FULL; return false; }
        }
        m.why=0;
        return true;
    }

    /** Called once on each successfully paid tick, before the host advances its ordinary job. */
    static void paid(TileGrandMachine m) {
        if (!(m.live instanceof Active) || m.job==null || m.status!=TileRecipeMachine.RUNNING || !(m.used>0)
            || !GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondNuclearSaltProcessingPlant<=0) return;
        Active a=(Active)m.live;
        World w=m.getWorldObj();
        if (a.job!=m.job || a.paidAt==w.getTotalWorldTime()) return;
        a.paidAt=w.getTotalWorldTime();
        PowerLedger l=m.ledger();
        if (++l.exhaust<20) return;
        l.exhaust=0;
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int total=PollutionConfig.pollutionPerSecondNuclearSaltProcessingPlant;
        for (int i=0;i<2;i++) {
            int d=i==0 ? -3 : 3;
            int x=m.xCoord-f.offsetX+d*f.offsetZ, z=m.zCoord-f.offsetZ+d*f.offsetX;
            MTEHatchMuffler muffler=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(m.slots[4+i]);
            int n=muffler.calculatePollutionReduction(i==0 ? total/2 : total-total/2);
            if (n>0) Pollution.addPollution(w,x>>4,z>>4,n);
        }
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine) || !MachineProfile.gregTech() || tile.job!=null || tile.holding) return null;
        TileGrandMachine m=(TileGrandMachine)tile;
        int[] pos={-1,-1};
        int n=0;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack f=m.fluidIn[i];
            if (f==null) continue;
            if (!clean(f) || f.amount>m.fluidCap() || n==2) return null;
            for (FluidStack out : m.fluidOut) if (f==out) return null;
            pos[n++]=i;
        }
        if (n!=2 || m.fluidIn[pos[0]].isFluidEqual(m.fluidIn[pos[1]])) return null;
        if (!program(m.circuit)) { m.why=TileSoloMachine.PICK; return null; }
        int t=setup(m);
        if (t==0) return null;
        long v=ItemVoltageCore.volts(t);
        FluidStack[] in={m.fluidIn[pos[0]].copy(),m.fluidIn[pos[1]].copy()};
        ItemStack[] items={SteamRecipes.circuit(m.circuit)};
        GTRecipe r=SteamRecipes.find(RecipeMaps.nuclearSaltProcessingPlantRecipes,items,in,v,null);
        if (!route(r,items[0],v) || SoloRecipes.refuses(m,r)!=0) return null;
        int[] each=new int[2];
        int max=(int)Math.min(2L*t,4L*v/r.mEUt);
        for (int i=0;i<2;i++) {
            for (FluidStack cost : r.mFluidInputs) if (in[i].isFluidEqual(cost)) each[i]=cost.amount;
            if (each[i]<=0) return null;
            max=Math.min(max,in[i].amount/each[i]);
        }
        if (max<1) return null;
        int p=Math.min(max,(int)r.maxParallelCalculatedByInputs(max,in,items));
        if (p<1) return null;
        if (!m.fits(r.mOutputs,r.mFluidOutputs,p)) {
            int lo=0,hi=p;
            while (lo+1<hi) {
                int test=(lo+hi)/2;
                if (m.fits(r.mOutputs,r.mFluidOutputs,test)) lo=test;
                else hi=test;
            }
            if (lo==0) { m.why=TileRecipeMachine.FULL; return null; }
            p=lo;
        }
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=p;
        j.out=new ItemStack[r.mOutputs.length];
        j.chance=new int[j.out.length];
        for (int i=0;i<j.out.length;i++) {
            j.out[i]=r.mOutputs[i].copy();
            j.chance[i]=r.getOutputChance(i);
        }
        j.fluid=new FluidStack[r.mFluidOutputs.length];
        j.fluidChance=new int[j.fluid.length];
        for (int i=0;i<j.fluid.length;i++) {
            j.fluid[i]=r.mFluidOutputs[i].copy();
            j.fluidChance[i]=r.getFluidOutputChance(i);
        }
        // A larger core cannot raise the voltage or the four-amp budget of a smaller hatch pair.
        double rate=m.power();
        long limit=Math.min(v,(long)(4.0*v/(p*rate)));
        m.planAt(j,r.mEUt,1,r.mDuration,limit,rate,m.time());
        TileSoloMachine.wholeBatch(j);
        if (j.power<=0 || j.power>4.0*v || j.total<1 || !Double.isFinite(j.power) || !Double.isFinite(j.total)) return null;
        NBTTagCompound e=j.extra=new NBTTagCompound();
        e.setBoolean(MARK,true);
        e.setInteger("Grade",t);
        e.setInteger("Dial",m.circuit);
        e.setInteger("Orders",p);
        e.setInteger("Duration",r.mDuration);
        e.setDouble("Rate",j.power);
        e.setDouble("Ticks",j.total);
        for (int i=0;i<2;i++) {
            e.setString("Feed"+i,r.mFluidInputs[i].getFluid().getName());
            e.setInteger("Volume"+i,r.mFluidInputs[i].amount);
        }
        r.consumeInput(p,in,items);
        for (int i=0;i<2;i++) {
            FluidStack was=m.fluidIn[pos[i]];
            if (in[i]==null || !in[i].isFluidEqual(was) || in[i].amount!=was.amount-p*each[i]) return null;
        }
        for (int i=0;i<2;i++) m.fluidIn[pos[i]]=in[i].amount==0 ? null : in[i];
        m.live=new Active(j,r);
        m.saveSoon();
        return j;
    }

    @Override void done(TileSoloMachine tile,TileRecipeMachine.Job j) {
        ((TileGrandMachine)tile).live=null;
    }
}