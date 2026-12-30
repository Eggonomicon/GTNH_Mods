package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import bartworks.common.configs.Configuration;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTEMegaOilCracker;

/** G109. Separate catalyst and feed tank banks. The native cracking map already includes the yield adjustment. */
final class MegaCrackerWork extends GrandWork {
    private static final int FIRST=ComponentSlots.FIRST, MAX=4096;
    private static final int[] NEED={64,64,23,64,20,64,64,34,0,64,16,14,9};
    private static final String LAST="CathedralPaid102";
    private static final UUID NONE=new UUID(0L,0L);

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }
    private static ItemStack item(ItemList id) {
        return MachineProfile.gregTech() && id.hasBeenSet() ? id.get(1L) : null;
    }
    static ItemStack donor() { return item(ItemList.MegaOilCracker); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_LuV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack bus() { return item(ItemList.Hatch_Input_Bus_LuV); }
    static ItemStack inlet() { return item(ItemList.Hatch_Input_LuV); }
    static ItemStack outlet() { return item(ItemList.Hatch_Output_LuV); }
    private static ItemStack casing(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }
    static ItemStack stock(int index) {
        if (!MachineProfile.gregTech()) return null;
        switch(index) {
            case 0: return casing(Casings.NaquadahReinforcedDistillationCasing);
            case 1: return casing(Casings.CleanStainlessSteelMachineCasing);
            case 2: return item(ItemList.Casing_Coil_Cupronickel);
            case 3: return GTOreDictUnificator.get(OrePrefixes.sheetmetal,Materials.Naquadah,1L);
            case 4: return casing(Casings.SteelPipeCasing);
            default: return null;
        }
    }
    static int parallel() { return Math.max(0,Math.min(MAX,Configuration.Multiblocks.megaMachinesMax)); }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack cpu=donor();
            if (!plain(cpu) || cpu.getItemDamage()!=15569 || !(ItemMachines.getMetaTileEntity(cpu) instanceof MTEMegaOilCracker)
                || !plain(maintenance()) || !plain(bus()) || !plain(inlet()) || !plain(outlet()) || energyTier(energy())!=6
                || parallel()==0 || RecipeMaps.crackingRecipes==null || RecipeMaps.crackingRecipes.getBackend()==null) return false;
            for(int i=0;i<5;i++) if (!plain(stock(i))) return false;
            return coil(stock(2))==1;
        } catch(RuntimeException | LinkageError missing) { return false; }
    }

    private static int energyTier(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return 0;
        Object actual=ItemMachines.getMetaTileEntity(s);
        if (actual==null || actual.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)actual).mTier;
        return t>=6 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static int glass(ItemStack s) {
        if (!plain(s) || s.getItemDamage()<0 || s.getItemDamage()>15) return 0;
        Block b=Block.getBlockFromItem(s.getItem());
        Integer t=b==null ? null : GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return t==null ? 0 : t;
    }
    private static int coil(ItemStack s) {
        if (!plain(s) || s.getItemDamage()<0 || s.getItemDamage()>15) return 0;
        Block b=Block.getBlockFromItem(s.getItem());
        if (!(b instanceof IHeatingCoil)) return 0;
        HeatingCoilLevel h=((IHeatingCoil)b).getCoilHeat(s.getItemDamage());
        return h==null || h.getTier()<0 || h.getTier()>13 ? 0 : h.getTier()+1;
    }
    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech() || !plain(s) || i<0) return false;
        try {
            if (i<=2) return s.isItemEqual(stock(0));
            if (i<=4) return s.isItemEqual(stock(1));
            if (i<=7) return glass(s)>=6;
            if (i<FIRST) return false;
            if (i<=FIRST+1) return coil(s)>0;
            if (i<=FIRST+3) return s.isItemEqual(stock(i-FIRST+1));
            return i<=FIRST+6 && energyTier(s)>6;
        } catch(RuntimeException | LinkageError missing) { return false; }
    }

    private static boolean matchedPower(TileGrandMachine m) {
        int t=m.tier();
        if (t<6 || t>ItemVoltageCore.MAX || m.slots.length!=ComponentSlots.SIZE || !plain(m.slots[TileSoloMachine.CORE])
            || m.slots[TileSoloMachine.CORE].stackSize!=1 || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])) return false;
        for(int i=5;i<=7;i++) {
            ItemStack s=m.slots[i];
            if (!plain(s) || s.stackSize<NEED[i] || (i==5 ? glass(s)<t : !m.slots[5].isItemEqual(s))) return false;
        }
        // Three LuV hatches are paid at assembly. Raising the core requires three matching physical upgrades.
        for(int i=FIRST+4;i<=FIRST+6;i++)
            if (t==6 ? m.slots[i]!=null : energyTier(m.slots[i])!=t) return false;
        return true;
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return MachineProfile.gregTech() && !m.unloaded && !m.isInvalid() && m.checkIn==0 && m.length==9
                && v>0 && v<=m.volts() && matchedPower(m);
        } catch(RuntimeException | LinkageError missing) { return false; }
    }
    private static int grade(TileGrandMachine m) {
        if (!matchedPower(m)) return 0;
        for(int i=0;i<ComponentSlots.COUNT;i++) {
            int pos=ComponentSlots.index(i);
            ItemStack s=m.slots[pos];
            if (s!=null) for (int j=0;j<m.slots.length;j++) if (j!=pos && m.slots[j]==s) return 0;
            if (i==8 || i>15) {
                if (s!=null) return 0;
            } else if (i<13 && (!slot(pos,s) || s.stackSize<NEED[i])) return 0;
        }
        return m.slots[FIRST].isItemEqual(m.slots[FIRST+1]) ? coil(m.slots[FIRST]) : 0;
    }

    @Override String[] pages() { return new String[]{RecipeMaps.crackingRecipes.unlocalizedName}; }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return false; }
    @Override boolean takes(Fluid f) { return f!=null && RecipeMaps.crackingRecipes.containsInput(f); }
    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<6) return "Fit a LuV or higher core.";
        if (!supply(m,1)) return "Check glass and three hatch grades.";
        if (m.why==TileSoloMachine.LACKS) return "Check both fittings trays.";
        return "1-4 feed, 5-8 catalyst. NEI circuit. Up to "+parallel()+" lanes.";
    }
    private static boolean catalyst(FluidStack f) {
        return RecipeMaps.crackingRecipes.getBackend().isValidCatalystFluid(f);
    }
    private static boolean legal(FluidStack f) {
        return f!=null && f.getFluid()!=null && f.tag==null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP;
    }
    static int pour(TileGrandMachine m,FluidStack f,boolean real) {
        if (f==null || f.tag!=null || f.amount<1 || f.getFluid()==null || m.fluidIn.length!=8
            || !MachineProfile.gregTech() || !MachineProfile.canRun(m) || !RecipeMaps.crackingRecipes.containsInput(f.getFluid())) return 0;
        int first=catalyst(f)?4:0;
        int found=-1;
        for(int i=first;i<first+4;i++) {
            FluidStack q=m.fluidIn[i];
            if (q==null) { if (found<0) found=i; }
            else if (q.isFluidEqual(f)) { found=i; break; }
        }
        if (found<0) return 0;
        FluidStack old=m.fluidIn[found];
        int current=old==null ? 0 : old.amount;
        if (current<0 || current>=m.fluidCap()) return 0;
        int n=Math.min(m.fluidCap()-current,f.amount);
        if (real) {
            FluidStack result=f.copy();
            result.amount=current+n;
            m.fluidIn[found]=result;
            m.changed=true;
            m.saveSoon();
        }
        return n;
    }

    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.isInvalid() && !m.unloaded
            && m.owner!=null && !NONE.equals(m.owner) && m.length==9 && m.checkIn==0 && m.mode==0
            && m.facing>=2 && m.facing<=5 && m.yCoord>0 && m.yCoord<=248 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean field(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] offset=Shape.offset(m.facing,0,0,4);
        int x=m.xCoord+offset[0],z=m.zCoord+offset[2],dx=m.facing<4 ? 6:4,dz=10-dx;
        if (!w.checkChunksExist(x-dx,m.yCoord,z-dz,x+dx,m.yCoord+7,z+dz)) return false;
        if (!full) return true;
        for(int u=(x-dx)>>4;u<=((x+dx)>>4);u++)for(int v=(z-dz)>>4;v<=((z+dz)>>4);v++)
            if (!TeamScope.mayMine(m.owner,w,u<<4,v<<4)) return false;
        return w.getTileEntity(m.xCoord,m.yCoord,m.zCoord)==m;
    }
    private static boolean safe(TileGrandMachine m) {
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<=3
            && m.eu>=0 && m.eu<=m.euCap() && m.charge>=0 && m.charge<=m.chargeCap()
            && m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8;
    }
    private static GTRecipe lookup(TileGrandMachine m,int circuit,FluidStack feed,FluidStack gas) {
        ItemStack selector=SteamRecipes.circuit(circuit);
        if (selector==null || selector.stackSize!=0 || selector.getItemDamage()!=circuit || selector.hasTagCompound()) return null;
        GTRecipe r=SteamRecipes.find(RecipeMaps.crackingRecipes,new ItemStack[]{selector},
            new FluidStack[]{feed.copy(),gas.copy()},6L*m.volts(),null);
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mSpecialValue!=0 || r.mEUt<1 || r.mEUt>6L*m.volts() || r.mDuration<=0 || r.mDuration>GrandWork.LONGEST
            || r.mInputs==null || r.mInputs.length!=1 || r.mInputs[0]==null || r.mInputs[0].hasTagCompound()
            || !selector.isItemEqual(r.mInputs[0]) || r.mInputs[0].stackSize!=0 || r.mOutputs==null || r.mOutputs.length!=0
            || r.mFluidInputs==null || r.mFluidInputs.length!=2 || r.mFluidOutputs==null || r.mFluidOutputs.length!=1
            || !legal(r.mFluidInputs[0]) || !legal(r.mFluidInputs[1]) || !legal(r.mFluidOutputs[0])
            || !feed.isFluidEqual(r.mFluidInputs[0]) || !gas.isFluidEqual(r.mFluidInputs[1])
            || feed.amount<r.mFluidInputs[0].amount || gas.amount<r.mFluidInputs[1].amount
            || r.getFluidInputChance(0)!=10000 || r.getFluidInputChance(1)!=10000 || r.getFluidOutputChance(0)!=10000
            || RecipeMaps.crackingRecipes.getAmperage()!=1 || SoloRecipes.refuses(m,r)!=0 || SoloRecipes.clean(m,r)!=10000) return null;
        return r;
    }

    private static int width(TileGrandMachine m,GTRecipe r,int g) {
        double cost=r.mEUt*Math.pow(.9,g);
        return (int)Math.min(parallel(),6L*m.volts()/cost);
    }
    private static TileRecipeMachine.Job plan(TileGrandMachine m,GTRecipe r,int grade,int n) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=n;
        j.out=new ItemStack[0];
        j.chance=new int[0];
        j.fluid=new FluidStack[]{r.mFluidOutputs[0].copy()};
        j.fluidChance=new int[]{10000};
        m.planAt(j,r.mEUt,1,r.mDuration,6L*m.volts(),.9*Math.pow(.9,grade),.5);
        return j;
    }
    private static NBTTagCompound receipt(TileGrandMachine m,GTRecipe r,int g) {
        NBTTagCompound t=new NBTTagCompound();
        t.setString("Owner102",m.owner.toString());
        t.setInteger("Tier102",m.tier());
        t.setInteger("Coil102",g);
        t.setInteger("Program102",m.circuit);
        for(int i=0;i<2;i++) {
            FluidStack f=r.mFluidInputs[i];
            t.setString("Fluid102_"+i,f.getFluid().getName());
            t.setInteger("Amount102_"+i,f.amount);
        }
        return t;
    }
    private static GTRecipe restore(TileGrandMachine m,TileRecipeMachine.Job j) {
        FluidStack[] in=new FluidStack[2];
        int c=j.extra.getInteger("Program102");
        if (c<1 || c>24) return null;
        for (int i=0;i<2;i++) {
            Fluid f=FluidRegistry.getFluid(j.extra.getString("Fluid102_"+i));
            if (f==null) return null;
            in[i]=new FluidStack(f,j.extra.getInteger("Amount102_"+i));
            if (!legal(in[i]) || catalyst(in[i])!=(i==1)) return null;
        }
        GTRecipe r=lookup(m,c,in[0],in[1]);
        return r!=null && r.mFluidInputs[0].amount==in[0].amount && r.mFluidInputs[1].amount==in[1].amount ? r:null;
    }
    private static boolean bill(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r,int g) {
        if (r==null || !r.mEnabled || r.mFakeRecipe || j.parallel<1 || j.parallel>width(m,r,g)
            || j.fluid==null || j.fluid.length!=1 || !legal(j.fluid[0]) || !j.fluid[0].isFluidEqual(r.mFluidOutputs[0])
            || j.fluid[0].amount!=r.mFluidOutputs[0].amount || j.out==null || j.out.length!=0
            || j.chance==null || j.chance.length!=0 || j.fluidChance==null || j.fluidChance.length!=1
            || j.fluidChance[0]!=10000 || j.made!=0 || j.eut!=r.mEUt) return false;
        TileRecipeMachine.Job expect=plan(m,r,g,j.parallel);
        return j.power==expect.power && j.total==expect.total && j.total>=1 && j.power>0 && j.power<=6L*m.volts();
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        final UUID owner;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r) {
            job=j; row=r; owner=m.owner; checked=m.getWorldObj().getTotalWorldTime();
        }
    }

    private static void consume(TileGrandMachine m,int i,int n) {
        if ((m.fluidIn[i].amount-=n)==0) m.fluidIn[i]=null;
    }
    private static TileRecipeMachine.Job begin(TileGrandMachine m) {
        if (m.job!=null || m.circuit<=0 || m.circuit>24 || !safe(m)) return null;
        if (m.tier()<6) {m.why=TileSoloMachine.BETTER_CORE;return null;}
        boolean feed=false,gas=false;
        for (int i=0;i<8;i++) {
            FluidStack f=m.fluidIn[i];
            if (f==null) continue;
            if (!legal(f) || catalyst(f)!=(i>=4)) return null;
            for(int k=0;k<i;k++) if(m.fluidIn[k]==f) return null;
            for(FluidStack t:m.fluidOut) if (t==f) return null;
            if (i<4) feed=true; else gas=true;
        }
        if (!feed || !gas) return null;
        int g=grade(m);
        if (g==0) { m.why=TileSoloMachine.LACKS; return null; }
        if (!field(m,true)) { m.why=TileRecipeMachine.STOPPED; return null; }
        for(int i=0;i<4;i++) if (m.fluidIn[i]!=null) for(int k=4;k<8;k++) if (m.fluidIn[k]!=null) {
            FluidStack a=m.fluidIn[i],b=m.fluidIn[k];
            GTRecipe r=lookup(m,m.circuit,a,b);
            if (r==null) continue;
            int x=r.mFluidInputs[0].amount,y=r.mFluidInputs[1].amount;
            int hi=Math.min(width(m,r,g),Math.min(a.amount/x,b.amount/y)),lo=0;
            while (lo<hi) {
                int n=(hi+lo+1)>>>1;
                if ((long)n*r.mFluidOutputs[0].amount<=m.fluidCap() && m.fits(null,r.mFluidOutputs,n)) lo=n;
                else hi=n-1;
            }
            if (lo==0) { m.why=TileRecipeMachine.FULL; continue; }
            TileRecipeMachine.Job j=plan(m,r,g,lo);
            if (!(j.power>0 && j.power<=6L*m.volts() && j.total>=1)) continue;
            if (m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE) { m.why=TileRecipeMachine.NO_POWER;continue; }
            j.extra=receipt(m,r,g);
            Active active=new Active(m,j,r);
            consume(m,i,x*lo);
            consume(m,k,y*lo);
            m.why=0;
            m.live=active;
            m.carry=0;
            m.saveSoon();
            return j;
        }
        return null;
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!(m instanceof TileGrandMachine) || !MachineProfile.gregTech()) return null;
        try { return begin((TileGrandMachine)m); }
        catch (RuntimeException | LinkageError unavailable) { m.why=TileRecipeMachine.STOPPED; return null; }
    }

    static boolean step(TileGrandMachine m) {
        try {
            if (!safe(m)) return stopped(m);
            long now=m.getWorldObj().getTotalWorldTime();
            if (m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4) || m.own.getLong(LAST)>=now)) return false;
            m.used=m.level=0; m.onMagic=false; m.carry=0;
            TileRecipeMachine.Job j=m.job;
            if (j==null || j.extra==null || !(j.done>=0 && j.done<j.total) || m.tier()!=j.extra.getInteger("Tier102")
                || !m.owner.toString().equals(j.extra.getString("Owner102"))) return stopped(m);
            double left=j.total-j.done;
            Active a=m.live instanceof Active ? (Active)m.live : null;
            boolean load=a==null || a.job!=j;
            if (!load && !a.owner.equals(m.owner)) return stopped(m);
            boolean near=left<=m.overclock+1;
            boolean full=load || m.changed || now<a.checked || now-a.checked>=20 || near;
            if (!field(m,full)) return stopped(m);
            if (full) {
                int g=grade(m);
                if (g<=0 || g!=j.extra.getInteger("Coil102")) return stopped(m);
                GTRecipe row=load ? restore(m,j) : a.row;
                if (!bill(m,j,row,g)) return stopped(m);
                if (load) m.live=a=new Active(m,j,row);
                a.checked=now;
                m.changed=false;
            }
            if (near && !m.fits(j.out,j.fluid,j.parallel)) {
                m.status=TileRecipeMachine.FULL;
                return false;
            }
            double due=j.power*Math.min(1,left);
            // Exact funding can miss the final subtraction by a few binary ULPs. Never spend more than is buffered.
            double dust=Math.min(1e-7,16*Math.ulp(j.power*j.total));
            if (near && m.eu>0 && m.eu<due && due-m.eu<=dust) due=m.eu;
            double ordinary=m.eu>=due ? 0 : due/TileSoloMachine.EU_PER_CHARGE;
            int level=Math.min(m.overclock,(int)Math.ceil(left)-1);
            while (level>0 && m.charge<ordinary+m.drain(level)) level--;
            if (!m.pay(due,level>0 ? m.drain(level) : 0)) {
                m.status=TileRecipeMachine.NO_POWER;
                return false;
            }
            m.own.setLong(LAST,now);
            m.level=level;
            m.status=TileRecipeMachine.RUNNING;
            j.done=Math.min(j.total,j.done+level+1);
            j.bonus=j.done;
            m.saveSoon();
            return j.done>=j.total;
        } catch (RuntimeException | LinkageError unavailable) { return stopped(m); }
    }
    private static boolean stopped(TileGrandMachine m) {
        m.status=TileRecipeMachine.STOPPED;
        m.used=m.level=0;
        m.onMagic=false;
        return false;
    }
}
