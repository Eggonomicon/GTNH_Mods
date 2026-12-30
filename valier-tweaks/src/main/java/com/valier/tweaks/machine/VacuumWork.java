package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.MTEIndustrialDehydrator;
import net.minecraftforge.fluids.Fluid;

/** Aether Retort. Vacuum furnace and non-cell dehydrator with a separate retained fitting tray. */
final class VacuumWork extends GrandWork {
    private static final String LAST="RetortAt98", OWNER="RetortOwner98";
    private static final UUID NONE=new UUID(0,0);
    private static final int BASE=ComponentSlots.FIRST, FEED=9;
    private static final int[] COUNTS={10,24,1};
    /** Twice GregTech's, on four amps. */
    static final int LANES=8;

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    private static ItemStack take(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch (i) {
                case 0:s=GregtechItemList.Controller_Vacuum_Furnace.get(1L);break;
                case 1:s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2:s=ItemList.Hatch_Input_Bus_LuV.get(1L);break;
                case 3:s=ItemList.Hatch_Output_Bus_LuV.get(1L);break;
                case 4:s=ItemList.Hatch_Input_LuV.get(1L);break;
                case 5:s=ItemList.Hatch_Output_LuV.get(1L);break;
                case 6:s=ItemList.Hatch_Muffler_LuV.get(1L);break;
                case 7:s=new ItemStack(Casings.VacuumCasing.getBlock(),1,Casings.VacuumCasing.getBlockMeta());break;
                case 8:s=ItemList.Casing_Coil_Naquadah.get(1L);break;
                case 9:s=ItemList.Hatch_Energy_LuV.get(1L);break;
                default:return null;
            }
            if(!stack(s) || s.hasTagCompound() || s.stackSize!=1)return null;
            if(i==0 && (s.getItemDamage()!=995 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEIndustrialDehydrator)))return null;
            if(i==6 && !(ItemMachines.getMetaTileEntity(s) instanceof MTEHatchMuffler))return null;
            return s;
        }catch(RuntimeException | LinkageError absent){return null;}
    }
    static ItemStack donor(){return take(0);}
    static ItemStack maintenance(){return take(1);}
    static ItemStack inputBus(){return take(2);}
    static ItemStack outputBus(){return take(3);}
    static ItemStack input(){return take(4);}
    static ItemStack output(){return take(5);}
    static ItemStack muffler(){return take(6);}
    static ItemStack stock(int part){return part>=0 && part<3 ? take(7+part):null;}
    static boolean available(){
        if(!MachineProfile.gregTech())return false;
        try{
            for(int i=0;i<10;i++)if(take(i)==null)return false;
            return map(0)!=null && map(1)!=null && energy(stock(2))==6 && heat(stock(1))>=7200;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    static int heat(ItemStack s){
        if(!stack(s)||s.hasTagCompound()||s.getItemDamage()<0||s.getItemDamage()>15)return 0;
        Block block=Block.getBlockFromItem(s.getItem());
        if(!(block instanceof IHeatingCoil))return 0;
        HeatingCoilLevel tier=((IHeatingCoil)block).getCoilHeat(s.getItemDamage());
        return tier!=null && tier.getHeat()>=1801?(int)tier.getHeat():0;
    }
    private static int energy(ItemStack s) {
        if (!stack(s) || s.stackSize!=1 || s.hasTagCompound()) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)raw).mTier;
        return t>=6 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static RecipeMap<?> map(int mode){
        return mode==0?RecipeMaps.vacuumFurnaceRecipes:mode==1?RecipeMaps.chemicalDehydratorNonCellRecipes:null;
    }
    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech() || !stack(s))return false;
        try {
            if(i>=0 && i<FEED)return map(0).containsInput(s) || map(1).containsInput(s);
            if(s.hasTagCompound())return false;
            if(i==BASE)return s.isItemEqual(stock(0));
            if(i==BASE+1)return heat(s)>0;
            return i==BASE+2 && energy(s)>0;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    static boolean supply(TileGrandMachine m,long v) {
        try{
            return MachineProfile.gregTech() && m.length==3 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && m.tier()>=6 && m.slots.length>=ComponentSlots.SIZE && energy(m.slots[BASE+2])==m.tier();
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    private static boolean fluid(FluidStack f){
        return f!=null && f.getFluid()!=null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP && f.tag==null;
    }
    @Override String[] pages(){return new String[]{map(0).unlocalizedName,map(1).unlocalizedName};}
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s){return map(mode)!=null && stack(s) && map(mode).containsInput(s);}
    @Override boolean takes(Fluid f){return f!=null && (map(0).containsInput(f) || map(1).containsInput(f));}
    @Override String note(TileSoloMachine t){
        if(t.status==TileSoloMachine.LACKS)return "Check the right tray and the air shaft";
        if(t.status==TileSoloMachine.COLD)return "Coils below the required heat";
        return "LuV+ | 8 lanes | 10 vacuum, 24 matching coils, rated energy hatch";
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==3 && m.checkIn==0 && (m.mode==0 || m.mode==1)
            && m.yCoord>=1 && m.yCoord<=250 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,1);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        if(!w.checkChunksExist(x-1,y,z-1,x+1,y+5,z+1))return false;
        if(full)for(int cx=(x-1)>>4;cx<=((x+1)>>4);cx++)for(int cz=(z-1)>>4;cz<=((z+1)>>4);cz++)
            if(!TeamScope.mayMine(m.owner,w,cx<<4,cz<<4))return false;
        return (!full||w.getTileEntity(m.xCoord,y,m.zCoord)==m)
            && w.getBlock(x,y+1,z)==Blocks.air && w.getBlock(x,y+2,z)==Blocks.air
            && w.getBlock(x,y+3,z)==Blocks.air && w.getBlock(x,y+5,z)==Blocks.air;
    }
    private static boolean basic(TileGrandMachine m) {
        ItemStack c=m.slots[TileSoloMachine.CORE];
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<4 && m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap() && stack(c) && c.stackSize==1 && !c.hasTagCompound() && ItemVoltageCore.is(c)
            && m.tier()>=6 && m.tier()<=ItemVoltageCore.MAX && m.carry>=0 && m.carry<=4 && m.slots.length==ComponentSlots.SIZE
            && (!m.own.hasKey(LAST) || m.own.hasKey(LAST,4) && m.own.getLong(LAST)<m.getWorldObj().getTotalWorldTime());
    }
    private static boolean gear(TileGrandMachine m) {
        for(int i=0;i<9;i++){
            ItemStack s=m.slots[BASE+i];
            if(i<3 ? !slot(BASE+i,s) || s.stackSize!=COUNTS[i] : s!=null)return false;
        }
        return energy(m.slots[BASE+2])==m.tier();
    }
    private static boolean supported(GTRecipe r) {
        if(r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mEUt<=0 || r.mDuration<=0 || r.mDuration>GrandWork.LONGEST || r.mInputs==null || r.mInputs.length>9
            || r.mOutputs==null || r.mOutputs.length>9 || r.mFluidInputs==null || r.mFluidInputs.length>3
            || r.mFluidOutputs==null || r.mFluidOutputs.length>3 || r.mOutputs.length+r.mFluidOutputs.length==0)return false;
        boolean used=false;
        for(int i=0;i<r.mInputs.length;i++){
            ItemStack s=r.mInputs[i];
            if(s==null || s.getItem()==null || s.stackSize<0 || s.stackSize>64)return false;
            if(s.stackSize>0){if(r.getInputChance(i)!=10000)return false;used=true;}
        }
        for(int i=0;i<r.mFluidInputs.length;i++){
            if(!fluid(r.mFluidInputs[i]) || r.getFluidInputChance(i)!=10000)return false;
            used=true;
        }
        for(int i=0;i<r.mOutputs.length;i++)if(!stack(r.mOutputs[i]) || r.getOutputChance(i)<1 || r.getOutputChance(i)>10000)return false;
        for(int i=0;i<r.mFluidOutputs.length;i++)if(!fluid(r.mFluidOutputs[i]) || r.getFluidOutputChance(i)<1 || r.getFluidOutputChance(i)>10000)return false;
        return used;
    }
    private static boolean access(TileGrandMachine m, GTRecipe r) {
        if(!supported(r))return false;
        if(r.mEUt>m.volts()){m.why=TileSoloMachine.BETTER_CORE;return false;}
        if(r.mSpecialValue>heat(m.slots[BASE+1])){m.why=TileSoloMachine.COLD;return false;}
        m.why=SoloRecipes.refuses(m,r);
        return m.why==0;
    }
    private static double rate(TileGrandMachine m,GTRecipe r) {
        int spare=Math.max(0,heat(m.slots[BASE+1])-Math.max(0,r.mSpecialValue));
        return m.power()*Math.pow(.95,spare/900);
    }
    private static TileRecipeMachine.Job quote(TileGrandMachine m,GTRecipe r,int p,int clean){
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=p;
        j.out=new ItemStack[r.mOutputs.length];j.chance=new int[j.out.length];
        for(int i=0;i<j.out.length;i++){
            j.out[i]=r.mOutputs[i].copy();
            j.chance[i]=(int)((long)r.getOutputChance(i)*clean/10000);
        }
        j.fluid=new FluidStack[r.mFluidOutputs.length];j.fluidChance=new int[j.fluid.length];
        for(int i=0;i<j.fluid.length;i++){
            j.fluid[i]=r.mFluidOutputs[i].copy();
            j.fluidChance[i]=r.getFluidOutputChance(i);
        }
        m.planAt(j,r.mEUt,1,r.mDuration,m.volts(),rate(m,r),m.time());
        TileSoloMachine.wholeBatch(j);
        return j;
    }
    private static NBTTagCompound proof(TileGrandMachine m,GTRecipe r,int clean) {
        NBTTagCompound n=new NBTTagCompound();
        n.setString(OWNER,m.owner.toString());n.setInteger("Tier",m.tier());n.setInteger("Mode",m.mode);
        n.setInteger("Clean",clean);n.setInteger("Heat",r.mSpecialValue);
        n.setTag("Gear",TileMachine.stacks(java.util.Arrays.copyOfRange(m.slots,BASE,BASE+3)));
        n.setTag("Parts",TileMachine.stacks(r.mInputs));
        for(int i=0;i<r.mFluidInputs.length;i++)n.setTag("Feed"+i,r.mFluidInputs[i].writeToNBT(new NBTTagCompound()));
        return n;
    }
    private static boolean same(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j){
        if(!supported(r) || j.eut!=r.mEUt || j.out.length!=r.mOutputs.length || j.fluid.length!=r.mFluidOutputs.length)return false;
        int clean=j.extra.getInteger("Clean");
        if(clean<1 || clean>10000 || !j.extra.equals(proof(m,r,clean)))return false;
        TileRecipeMachine.Job q=quote(m,r,j.parallel,clean);
        if(j.total!=q.total || j.power!=q.power || !java.util.Arrays.equals(j.chance,q.chance)
            || !java.util.Arrays.equals(j.fluidChance,q.fluidChance))return false;
        for(int i=0;i<j.out.length;i++)if(!stack(j.out[i]) || !TileMachine.same(q.out[i],j.out[i])
            || j.out[i].stackSize!=q.out[i].stackSize)return false;
        for(int i=0;i<j.fluid.length;i++)if(!fluid(j.fluid[i]) || !q.fluid[i].isFluidEqual(j.fluid[i])
            || j.fluid[i].amount!=q.fluid[i].amount)return false;
        return true;
    }
    private static GTRecipe restore(TileGrandMachine m,TileRecipeMachine.Job j){
        int n=0;
        for(GTRecipe r:map(m.mode).getAllRecipes()){
            if(++n>8192)return null;
            if(same(m,r,j))return r;
        }
        return null;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final UUID owner;
        final int mode,tier;
        final ItemStack[] parts=new ItemStack[3];
        final GTRecipe row;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r) {
            job=j;row=r;owner=m.owner;mode=m.mode;tier=m.tier();checked=m.getWorldObj().getTotalWorldTime();
            for(int i=0;i<3;i++)parts[i]=m.slots[BASE+i].copy();
        }
        boolean matches(TileGrandMachine m){
            if(!owner.equals(m.owner) || mode!=m.mode || tier!=m.tier())return false;
            for(int i=0;i<3;i++){
                ItemStack s=m.slots[BASE+i];
                if(s==null || s.stackSize!=COUNTS[i] || !TileMachine.same(parts[i],s))return false;
            }
            return true;
        }
    }
    static boolean ready(TileGrandMachine m,double assist){
        m.why=TileRecipeMachine.STOPPED;
        try{
            TileRecipeMachine.Job j=m.job;
            if(!basic(m) || j==null || j.made!=0 || j.extra==null || j.parallel<1 || j.parallel>LANES
                || !(j.power>0 && j.power<=4d*m.volts() && j.done>=0 && j.done<j.total && j.bonus>=0
                    && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6 && assist>=1 && Double.isFinite(assist))
                || j.out==null || j.fluid==null || j.chance==null || j.fluidChance==null || j.out.length>9
                || j.fluid.length>3 || j.chance.length!=j.out.length || j.fluidChance.length!=j.fluid.length)return false;
            Active a=m.live instanceof Active?(Active)m.live:null;
            boolean load=a==null || a.job!=j;
            if(!load && !a.matches(m))return false;
            long now=m.getWorldObj().getTotalWorldTime();
            boolean last=j.total-j.done<=TileRecipeMachine.MULT[boost(m)]*assist+m.carry;
            boolean full=load || m.changed || last || now<a.checked || now-a.checked>=20
                || (m.status!=TileRecipeMachine.RUNNING && a.checked!=now);
            if(full && !chamber(m,true))return false;
            if(full){
                if(!gear(m))return false;
                GTRecipe r=load?restore(m,j):a.row;
                if(r==null || !access(m,r) || (!load && !same(m,r,j)))return false;
                if(!m.fits(j.out,j.fluid,j.parallel)){m.why=TileRecipeMachine.FULL;return false;}
                if(load)m.live=a=new Active(m,j,r);
                a.checked=now;
            }
            if(!a.row.mEnabled || a.row.mHidden || a.row.mFakeRecipe || (m.why=SoloRecipes.refuses(m,a.row))!=0)return false;
            m.why=0;m.changed=false;
            return true;
        } catch(RuntimeException | LinkageError absent){return false;}
    }
    static int boost(TileGrandMachine m) {
        int lvl=Math.min(m.overclock,Math.max(0,(int)Math.ceil(m.job.total-m.job.done)-1));
        return lvl>0 && m.charge>=m.drain(lvl)+(m.eu>=m.job.power?0:m.job.power/TileSoloMachine.EU_PER_CHARGE)?lvl:0;
    }
    static void paid(TileGrandMachine m) {
        m.own.setLong(LAST,m.getWorldObj().getTotalWorldTime());
        if(!GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondMultiIndustrialDehydrator<=0)return;
        PowerLedger meter=m.ledger();
        if(++meter.exhaust<20)return;
        meter.exhaust=0;
        MTEHatchMuffler hatch=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler());
        int released=hatch.calculatePollutionReduction(PollutionConfig.pollutionPerSecondMultiIndustrialDehydrator);
        int[] pos=Shape.offset(m.facing,0,1,1);
        if(released>0)Pollution.addPollution(m.getWorldObj(),(m.xCoord+pos[0])>>4,(m.zCoord+pos[2])>>4,released);
    }
    private TileRecipeMachine.Job begin(TileGrandMachine m){
        if(m.job!=null || m.holding || !local(m) || m.own==null || m.circuit<0 || m.circuit>24)return null;
        if(m.own.hasKey(LAST,4)&&m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()){m.changed=true;return null;}
        if(!basic(m))return null;
        int n=0,f=0;
        for(int i=0;i<FEED;i++)if(m.slots[i]!=null)n++;
        for(FluidStack s:m.fluidIn)if(s!=null)f++;
        if(n+f==0)return null;
        if(!gear(m)||!chamber(m,true)){m.why=TileSoloMachine.LACKS;return null;}
        ItemStack[] before=new ItemStack[FEED];
        ItemStack[] in=new ItemStack[n+(m.circuit!=0?1:0)];
        FluidStack[] original=new FluidStack[m.fluidIn.length],fl=new FluidStack[f];
        UUID owner=m.owner;
        int mode=m.mode,grade=m.tier(),program=m.circuit;
        for(int i=0,t=0;i<FEED;i++){
            ItemStack s=m.slots[i];
            if(s==null)continue;
            if(!stack(s) || !m.passes(s))return null;
            for(int x=0;x<m.slots.length;x++)if(x!=i && m.slots[x]==s)return null;
            before[i]=s.copy();in[t++]=s.copy();
        }
        for(int i=0,t=0;i<m.fluidIn.length;i++){
            FluidStack s=m.fluidIn[i];
            if(s==null)continue;
            if(!fluid(s))return null;
            for(int x=0;x<i;x++)if(s==m.fluidIn[x])return null;
            for(FluidStack other:m.fluidOut)if(s==other)return null;
            original[i]=s.copy();fl[t++]=s.copy();
        }
        if(program!=0)in[n]=SteamRecipes.circuit(program);
        int ghost=program==0?0:in[n].stackSize;
        GTRecipe r=map(mode).findRecipeQuery().items(in).fluids(fl).voltage(m.volts()).find();
        if(!access(m,r))return null;
        int clean=SoloRecipes.clean(m,r);
        if(clean<1 || clean>10000)return null;
        int max=Math.min(LANES,(int)(4d*m.volts()/(r.mEUt*rate(m,r))));
        int p=Math.min(max,(int)r.maxParallelCalculatedByInputs(max,fl,in));
        if(p<1)return null;
        while(p>0 && !m.fits(r.mOutputs,r.mFluidOutputs,p))p--;
        if(p<=0){m.why=TileRecipeMachine.FULL;return null;}
        TileRecipeMachine.Job j=quote(m,r,p,clean);
        if(!(j.power>0 && j.power<=4d*m.volts() && j.total>=1))return null;
        if(m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE){m.why=TileRecipeMachine.NO_POWER;return null;}
        r.consumeInput(p,fl,in);
        if(program!=0 && (in[n]==null||in[n].stackSize!=ghost))return null;
        long spent=0;
        for(int i=0,t=0;i<FEED;i++){
            ItemStack s=before[i],now=m.slots[i];
            if(s==null){if(now!=null)return null;continue;}
            ItemStack left=in[t++];
            if(now==null || !TileMachine.same(s,now) || s.stackSize!=now.stackSize
                || left!=null && (left.stackSize<0 || left.stackSize>s.stackSize || !TileMachine.same(s,left)))return null;
            spent+=s.stackSize-(left==null?0:left.stackSize);
        }
        for(int i=0,t=0;i<original.length;i++){
            FluidStack s=original[i],now=m.fluidIn[i];
            if(s==null){if(now!=null)return null;continue;}
            FluidStack left=fl[t++];
            if(now==null || !s.isFluidEqual(now) || now.amount!=s.amount || left!=null
                && (left.amount<0 || left.amount>s.amount || !s.isFluidEqual(left)))return null;
            spent+=s.amount-(left==null?0:left.amount);
        }
        if(spent<p || !basic(m) || !owner.equals(m.owner) || mode!=m.mode || grade!=m.tier() || program!=m.circuit
            || !gear(m) || !access(m,r) || m.job!=null || !m.fits(j.out,j.fluid,p)
            || m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE)return null;
        j.extra=proof(m,r,clean);
        Active active=new Active(m,j,r);
        for(int i=0,t=0;i<before.length;i++)if(before[i]!=null){
            ItemStack s=in[t++];m.slots[i]=s!=null&&s.stackSize>0?s:null;
        }
        for(int i=0,t=0;i<original.length;i++)if(original[i]!=null){
            FluidStack s=fl[t++];m.fluidIn[i]=s!=null&&s.amount>0?s:null;
        }
        m.live=active;
        m.saveSoon();
        return j;
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!(m instanceof TileGrandMachine) || !MachineProfile.gregTech()) return null;
        try { return begin((TileGrandMachine)m); }
        catch (RuntimeException | LinkageError unsupported) { m.why=TileRecipeMachine.STOPPED;return null; }
    }
}
