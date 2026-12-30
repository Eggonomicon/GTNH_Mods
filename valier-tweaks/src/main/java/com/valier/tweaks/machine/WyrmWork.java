package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import kubatech.loaders.BlockLoader;
import kubatech.loaders.DEFCRecipes;
import kubatech.tileentity.gregtech.multiblock.MTEDEFusionCrafter;

/** G114. One native DEFC operation. The physical mould and selectors survive, consumed stock does not. */
final class WyrmWork extends GrandWork {
    private static final int FIRST=ComponentSlots.FIRST;
    private static final String LAST="WyrmPaid107";
    private static final UUID NONE=new UUID(0L,0L);

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }
    private static ItemStack item(ItemList id) {
        return MachineProfile.gregTech() && id.hasBeenSet() ? id.get(1L) : null;
    }
    private static boolean enabled() {
        return MachineProfile.gregTech() && Mods.DraconicEvolution.isModLoaded()
            && Mods.BloodMagic.isModLoaded() && Mods.Thaumcraft.isModLoaded();
    }
    static ItemStack donor() {
        return enabled() && kubatech.api.enums.ItemList.DraconicEvolutionFusionCrafter.hasBeenSet()
            ? kubatech.api.enums.ItemList.DraconicEvolutionFusionCrafter.get(1L):null;
    }
    static ItemStack housing() {
        return enabled() && kubatech.api.enums.ItemList.DEFCCasingBase.hasBeenSet()
            ? kubatech.api.enums.ItemList.DEFCCasingBase.get(1L):null;
    }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_UV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_UV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_UV); }
    static ItemStack inlet() { return item(ItemList.Hatch_Input_UV); }
    static ItemStack outlet() { return item(ItemList.Hatch_Output_UV); }
    static ItemStack coils() { return enabled() ? new ItemStack(GregTechAPI.sBlockCasings4,1,7):null; }
    static ItemStack core(int t) {
        return enabled() && t>=1 && t<=5 ? new ItemStack(BlockLoader.defcCasingBlock,1,7+t):null;
    }
    static ItemStack jacket(int t) {
        return enabled() && (t==1 || t==2) ? new ItemStack(GregTechAPI.sBlockCasings4,1,t==1?6:8):null;
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (!enabled()) return false;
            ItemStack cpu=donor();
            return plain(cpu) && cpu.getItemDamage()==5001 && ItemMachines.getMetaTileEntity(cpu) instanceof MTEDEFusionCrafter
                && plain(housing()) && housing().isItemEqual(new ItemStack(BlockLoader.defcCasingBlock,1,7))
                && plain(maintenance()) && plain(input()) && plain(output()) && plain(inlet()) && plain(outlet())
                && energyTier(energy())==8 && plain(coils()) && plain(core(1)) && plain(jacket(2))
                && DEFCRecipes.fusionCraftingRecipes!=null;
        } catch(RuntimeException | LinkageError unavailable) { return false; }
    }
    private static int energyTier(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return 0;
        Object actual=ItemMachines.getMetaTileEntity(s);
        if (actual==null || actual.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)actual).mTier;
        return t>=8 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static int ring(ItemStack s) {
        if(!plain(s) || s.getItemDamage()<8 || s.getItemDamage()>12) return 0;
        int tier=s.getItemDamage()-7;
        return s.isItemEqual(core(tier)) ? tier:0;
    }
    private static int fusion(ItemStack s) {
        return !plain(s)?0:s.isItemEqual(jacket(1))?1:s.isItemEqual(jacket(2))?2:0;
    }
    static boolean slot(int slot,ItemStack s) {
        if (!MachineProfile.gregTech() || !plain(s) || slot<0) return false;
        try {
            if(!enabled()) return false;
            if(slot<9) return !GTUtility.isAnyIntegratedCircuit(s) && DEFCRecipes.fusionCraftingRecipes.containsInput(s);
            if(slot==FIRST) return ring(s)>0;
            if(slot==FIRST+1) return fusion(s)>0;
            if(slot==FIRST+2) return s.isItemEqual(coils());
            return slot==FIRST+3 && energyTier(s)>8;
        } catch(RuntimeException | LinkageError unavailable) { return false; }
    }
    private static boolean power(TileGrandMachine m) {
        int t=m.tier();
        if (t<8 || t>ItemVoltageCore.MAX || m.slots.length!=ComponentSlots.SIZE || !plain(m.slots[TileSoloMachine.CORE])
            || m.slots[TileSoloMachine.CORE].stackSize!=1 || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])) return false;
        return t==8 ? m.slots[FIRST+3]==null : energyTier(m.slots[FIRST+3])==t;
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return enabled() && !m.unloaded && !m.isInvalid() && m.checkIn==0 && m.length==5
                && v>0 && v<=m.volts() && power(m);
        } catch(RuntimeException | LinkageError missing) { return false; }
    }
    private static int grade(TileGrandMachine m) {
        if (!power(m)) return 0;
        for(int i=FIRST+4;i<ComponentSlots.SIZE;i++) if (m.slots[i]!=null) return 0;
        int tier=ring(m.slots[FIRST]),metal=fusion(m.slots[FIRST+1]);
        if (tier<1 || metal<(tier>3?2:1) || m.slots[FIRST].stackSize<32 || m.slots[FIRST+1].stackSize<32
            || !slot(FIRST+2,m.slots[FIRST+2]) || m.slots[FIRST+2].stackSize<8) return 0;
        return tier;
    }
    @Override String[] pages() { return new String[]{DEFCRecipes.fusionCraftingRecipes.unlocalizedName}; }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return slot(0,s); }
    @Override boolean takes(Fluid f) { return f!=null && DEFCRecipes.fusionCraftingRecipes.containsInput(f); }
    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if(m.tier()<8) return "UV core minimum.";
        if(!supply(m,1)) return "Match tray 2 slot 4 to the core above UV.";
        if(m.why==TileSoloMachine.LACKS) return "Check fusion casings, coil and schematic.";
        return "Use NEI recipe and selector. Grades 4-5 require fusion II.";
    }
    private static boolean legal(FluidStack f) {
        return f!=null && f.getFluid()!=null && f.tag==null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP;
    }
    static int pour(TileGrandMachine m,FluidStack f,boolean real) {
        if (!enabled() || f==null || f.tag!=null || f.amount<1 || f.getFluid()==null || !MachineProfile.canRun(m)
                || !DEFCRecipes.fusionCraftingRecipes.containsInput(f.getFluid())) return 0;
        return m.add(m.fluidIn,f,f.amount,real);
    }

    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return enabled() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.isInvalid() && !m.unloaded
            && m.owner!=null && !NONE.equals(m.owner) && m.length==5 && m.checkIn==0 && m.mode==0
            && m.facing>=2 && m.facing<=5 && m.yCoord>0 && m.yCoord<=246 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean field(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] offset=Shape.offset(m.facing,0,0,2);
        int x=m.xCoord+offset[0],z=m.zCoord+offset[2],dx=2,dz=2;
        if (!w.checkChunksExist(x-dx,m.yCoord,z-dz,x+dx,m.yCoord+9,z+dz)) return false;
        if (!full) return true;
        for(int u=(x-dx)>>4;u<=((x+dx)>>4);u++)for(int v=(z-dz)>>4;v<=((z+dz)>>4);v++)
            if (!TeamScope.mayMine(m.owner,w,u<<4,v<<4)) return false;
        return w.getTileEntity(m.xCoord,m.yCoord,m.zCoord)==m && m.shape().find(w,m.xCoord,m.yCoord,m.zCoord,m.facing)==5;
    }
    private static boolean safe(TileGrandMachine m) {
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<=3
            && m.eu>=0 && m.eu<=m.euCap() && m.charge>=0 && m.charge<=m.chargeCap()
            && m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8;
    }

    private static boolean ingredient(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>=0
            && s.stackSize<=Math.min(64,s.getMaxStackSize()) && s.getItemDamage()!=32767;
    }
    private static boolean retained(TileGrandMachine m,ItemStack s) {
        for(int i=0;i<9;i++) if (plain(m.slots[i]) && m.slots[i].isItemEqual(s)) return true;
        return false;
    }
    private static int required(GTRecipe r) {
        return r.getMetadataOrDefault(GTRecipeConstants.DEFC_CASING_TIER,1);
    }
    private static boolean legalRow(TileGrandMachine m,GTRecipe r,int grade,int selector) {
        if (r==null || !r.mEnabled || r.mHidden || r.mFakeRecipe || r.mNeedsEmptyOutput || r.mSpecialItems!=null
             || r.mEUt<=0 || r.mEUt>m.volts() || r.mDuration<1 || r.mDuration>GrandWork.LONGEST
             || required(r)<1 || required(r)>grade || required(r)!=r.mSpecialValue
             || r.mInputs==null || r.mInputs.length<1 || r.mInputs.length>9 || r.mFluidInputs==null || r.mFluidInputs.length>1
             || r.mOutputs==null || r.mOutputs.length>1 || r.mFluidOutputs==null || r.mFluidOutputs.length>1
             || r.mOutputs.length+r.mFluidOutputs.length<1 || DEFCRecipes.fusionCraftingRecipes.getAmperage()!=1
             || SoloRecipes.refuses(m,r)!=0) return false;
        int circuit=0,paid=0;
        for(int i=0;i<r.mInputs.length;i++) {
            ItemStack s=r.mInputs[i];
            if (!ingredient(s) || r.getInputChance(i)!=10000) return false;
            if(GTUtility.isAnyIntegratedCircuit(s)) {
                if (circuit!=0 || s.stackSize!=0 || s.getItemDamage()<1 || s.getItemDamage()>24) return false;
                circuit=s.getItemDamage();
            } else if(s.stackSize==0) {
                if (!retained(m,s)) return false;
            } else paid+=s.stackSize;
        }
        if(circuit!=selector || paid==0) return false;
        if(r.mFluidInputs.length>0 && (!legal(r.mFluidInputs[0]) || r.getFluidInputChance(0)!=10000)) return false;
        if(r.mOutputs.length>0 && (!plain(r.mOutputs[0]) || r.getOutputChance(0)!=10000)) return false;
        if(r.mFluidOutputs.length>0 && (!legal(r.mFluidOutputs[0]) || r.getFluidOutputChance(0)!=10000)) return false;
        return true;
    }
    private static GTRecipe locate(TileGrandMachine m,ItemStack[] items,FluidStack[] fluids,int tier,int circuit) {
        GTRecipe r=SteamRecipes.find(DEFCRecipes.fusionCraftingRecipes,items,fluids,m.volts(),null);
        return legalRow(m,r,tier,circuit) && r.maxParallelCalculatedByInputs(1,fluids,items)>=1 ? r:null;
    }
    private static TileRecipeMachine.Job plan(TileGrandMachine m,GTRecipe r,int grade) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=1;
        j.out=new ItemStack[r.mOutputs.length];
        j.chance=new int[j.out.length];
        j.fluid=new FluidStack[r.mFluidOutputs.length];
        j.fluidChance=new int[j.fluid.length];
        if (j.out.length>0) {j.out[0]=r.mOutputs[0].copy();j.chance[0]=10000;}
        if (j.fluid.length>0) {j.fluid[0]=r.mFluidOutputs[0].copy();j.fluidChance[0]=10000;}
        // One heat-perfect step for each surplus ring tier. No heat discount, no free voltage.
        int perfect=grade-required(r);
        j.eut=r.mEUt;
        j.power=.9*r.mEUt;
        j.total=Math.max(1,.5*r.mDuration);
        for(long v=4L*r.mEUt;v<=m.volts() && j.total>=2 && j.power*4<=2L*m.volts();v*=4) {
            boolean heat=perfect-->0;
            double factor=heat?Math.min(4,j.total):2;
            j.total/=factor;
            j.power*=heat?factor:4;
        }
        return j;
    }
    private static NBTTagCompound ticket(TileGrandMachine m,GTRecipe r,int g,int selector) {
        NBTTagCompound t=new NBTTagCompound();
        t.setString("Owner107",m.owner.toString());
        t.setInteger("Tier107",m.tier());
        t.setInteger("Ring107",g);
        t.setInteger("Casing107",fusion(m.slots[FIRST+1]));
        t.setInteger("Program107",selector);
        t.setInteger("RawTier",required(r));
        t.setInteger("Duration",r.mDuration);
        t.setInteger("EUt",r.mEUt);
        t.setInteger("Inputs",r.mInputs.length);
        for(int i=0;i<r.mInputs.length;i++)t.setTag("In"+i,r.mInputs[i].writeToNBT(new NBTTagCompound()));
        if(r.mFluidInputs.length>0)t.setTag("Tank",r.mFluidInputs[0].writeToNBT(new NBTTagCompound()));
        return t;
    }
    private static GTRecipe restore(TileGrandMachine m,NBTTagCompound t,int g,int program) {
        int n=t.getInteger("Inputs");
        if(n<1 || n>9 || program<0 || program>24)return null;
        ItemStack[] items=new ItemStack[n];
        for (int i=0;i<n;i++) {
            ItemStack s=ItemStack.loadItemStackFromNBT(t.getCompoundTag("In"+i));
            if (!ingredient(s)) return null;
            if (s.stackSize==0 && !GTUtility.isAnyIntegratedCircuit(s)) s.stackSize=1;
            items[i]=s;
        }
        FluidStack[] f=new FluidStack[t.hasKey("Tank",10)?1:0];
        if(f.length>0) {
            f[0]=FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Tank"));
            if(!legal(f[0]))return null;
        }
        return locate(m,items,f,g,program);
    }
    private static boolean bill(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r,int g,int program) {
        if(!legalRow(m,r,g,program) || j.parallel!=1 || j.made!=0 || j.eut!=r.mEUt
           || j.out.length!=r.mOutputs.length || j.chance.length!=j.out.length
           || j.fluid.length!=r.mFluidOutputs.length || j.fluidChance.length!=j.fluid.length) return false;
        if (j.out.length>0 && (j.chance[0]!=10000 || !plain(j.out[0]) || !j.out[0].isItemEqual(r.mOutputs[0])
                || j.out[0].stackSize!=r.mOutputs[0].stackSize))return false;
        if(j.fluid.length>0 && (j.fluidChance[0]!=10000 || !legal(j.fluid[0]) || !j.fluid[0].isFluidEqual(r.mFluidOutputs[0])
                || j.fluid[0].amount!=r.mFluidOutputs[0].amount))return false;
        TileRecipeMachine.Job expected=plan(m,r,g);
        return j.total==expected.total && j.power==expected.power && ticket(m,r,g,program).equals(j.extra);
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        final int program;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r,int program) {
            job=j; row=r; this.program=program; checked=m.getWorldObj().getTotalWorldTime();
        }
    }
    private static boolean debit(TileGrandMachine m,GTRecipe r,ItemStack[] items,int[] slots,FluidStack[] tanks,int[] ids) {
        int price=0;
        for(ItemStack s:r.mInputs)price+=s.stackSize;
        int liquid=tanks.length>0 && r.mFluidInputs.length>0?r.mFluidInputs[0].amount:0;
        r.consumeInput(1,tanks,items);
        for(int i=0;i<slots.length;i++) {
            ItemStack old=m.slots[slots[i]],now=items[i];
            int remaining=now==null?0:now.stackSize;
            if(remaining<0 || remaining>old.stackSize || remaining>0 && (!plain(now) || !now.isItemEqual(old))) return false;
            price-=old.stackSize-remaining;
            if (remaining==0) items[i]=null;
        }
        for(ItemStack s:r.mInputs) if(s.stackSize==0 && !GTUtility.isAnyIntegratedCircuit(s)) {
            boolean kept=false;
            for(int i=0;i<slots.length;i++) if(items[i]!=null && s.isItemEqual(items[i])) kept=true;
            if(!kept) return false;
        }
        for(int i=0;i<tanks.length;i++) {
            FluidStack old=m.fluidIn[ids[i]],now=tanks[i];
            int remaining=now==null?0:now.amount;
            if(remaining<0 || remaining>old.amount || remaining>0 && !now.isFluidEqual(old))return false;
            liquid-=old.amount-remaining;
            if(remaining==0)tanks[i]=null;
        }
        if(price!=0 || liquid!=0)return false;
        for(int i=0;i<slots.length;i++)m.slots[slots[i]]=items[i];
        for(int i=0;i<tanks.length;i++)m.fluidIn[ids[i]]=tanks[i];
        return true;
    }
    private static TileRecipeMachine.Job begin(TileGrandMachine m) {
        if (m.job!=null || m.circuit<0 || m.circuit>24 || !safe(m))return null;
        if (m.tier()<8) {m.why=TileSoloMachine.BETTER_CORE;return null;}
        int it=0,ft=0;
        for (int i=0;i<9;i++) if(m.slots[i]!=null)it++;
        if(it==0)return null;
        int g=grade(m);
        if (g==0) {m.why=TileSoloMachine.LACKS;return null;}
        for(int i=0;i<m.fluidIn.length;i++)if(m.fluidIn[i]!=null)ft++;
        ItemStack[] items=new ItemStack[it+(m.circuit>0?1:0)];
        int[] slots=new int[it],ids=new int[ft];
        FluidStack[] fl=new FluidStack[ft];
        it=ft=0;
        for(int i=0;i<9;i++) {
            ItemStack s=m.slots[i];
            if(s==null) continue;
            if(!plain(s) || GTUtility.isAnyIntegratedCircuit(s))return null;
            for(int k=0;k<m.slots.length;k++) if(k!=i && m.slots[k]==s)return null;
            items[it]=s.copy();
            slots[it++]=i;
        }
        if(m.circuit>0) {
            ItemStack ghost=SteamRecipes.circuit(m.circuit);
            if(ghost==null || ghost.stackSize!=0 || ghost.hasTagCompound() || ghost.getItemDamage()!=m.circuit)return null;
            items[it]=ghost;
        }
        for(int i=0;i<m.fluidIn.length;i++) {
            FluidStack f=m.fluidIn[i];
            if(f==null)continue;
            if(!legal(f))return null;
            for(int k=0;k<i;k++) if(m.fluidIn[k]==f)return null;
            for(FluidStack t:m.fluidOut)if(t==f)return null;
            fl[ft]=f.copy();
            ids[ft++]=i;
        }
        GTRecipe r=locate(m,items,fl,g,m.circuit);
        if (r==null) {m.why=TileSoloMachine.LACKS;return null;}
        TileRecipeMachine.Job j=plan(m,r,g);
        if (!(j.power>0 && j.power<=2L*m.volts() && j.total>=1))return null;
        if (!m.fits(j.out,j.fluid,1)) {m.why=TileRecipeMachine.FULL;return null;}
        if (m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE) {m.why=TileRecipeMachine.NO_POWER;return null;}
        if(!field(m,true)) {m.why=TileRecipeMachine.STOPPED;return null;}
        j.extra=ticket(m,r,g,m.circuit);
        Active a=new Active(m,j,r,m.circuit);
        if(!debit(m,r,items,slots,fl,ids))return null;
        m.why=0;m.live=a;m.carry=0;m.saveSoon();
        return j;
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
            if (j==null || j.extra==null || !(j.done>=0 && j.done<j.total && j.total<=GrandWork.LONGEST && j.power>0 && j.power<=2L*m.volts())
                || m.tier()!=j.extra.getInteger("Tier107") || !m.owner.toString().equals(j.extra.getString("Owner107"))) return stopped(m);
            double left=j.total-j.done;
            double due=j.power*Math.min(1,left);
            double dust=Math.min(1e-7,16*Math.ulp(j.power*j.total));
            if (m.eu>0 && m.eu<due && due-m.eu<=dust) due=m.eu;
            double ordinary=m.eu>=due ? 0 : due/TileSoloMachine.EU_PER_CHARGE;
            if(m.charge<ordinary) {m.status=TileRecipeMachine.NO_POWER;return false;}
            int level=Math.min(m.overclock,(int)Math.ceil(left)-1);
            while (level>0 && m.charge<ordinary+m.drain(level)) level--;
            Active a=m.live instanceof Active ? (Active)m.live:null;
            if (a!=null && a.job!=j) a=null;
            boolean finalTick=left<=level+1;
            if(finalTick && !m.fits(j.out,j.fluid,1)) {m.status=TileRecipeMachine.FULL;return false;}
            boolean full=a==null || now<a.checked || now-a.checked>=20 || finalTick;
            if(!field(m,full)) return stopped(m);
            if(full) {
                int g=grade(m);
                if (g<1 || g!=j.extra.getInteger("Ring107"))return stopped(m);
                int program=a==null?j.extra.getInteger("Program107"):a.program;
                GTRecipe r=a==null?restore(m,j.extra,g,program):a.row;
                if(!bill(m,j,r,g,program))return stopped(m);
                if(a==null)m.live=new Active(m,j,r,program);
                else a.checked=now;
            }
            if (!m.pay(due,level>0 ? m.drain(level) : 0)) {m.status=TileRecipeMachine.NO_POWER;return false;}
            m.own.setLong(LAST,now);
            m.level=level;
            m.status=TileRecipeMachine.RUNNING;
            j.done=Math.min(j.total,j.done+level+1);
            j.bonus=j.done;
            if (finalTick) {
                m.live=null;
            }
            m.saveSoon();
            return finalTick;
        } catch (RuntimeException | LinkageError unavailable) { return stopped(m); }
    }
    private static boolean stopped(TileGrandMachine m) {
        m.status=TileRecipeMachine.STOPPED;
        m.used=m.level=0;
        m.onMagic=false;
        return false;
    }
}
