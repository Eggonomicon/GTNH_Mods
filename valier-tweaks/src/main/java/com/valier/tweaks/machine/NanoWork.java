package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.tileentities.machines.multi.MTENanoForge;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import net.minecraftforge.fluids.Fluid;

/** Astral Nanoforge. The first three GT tiers use a single job and no render chamber. */
final class NanoWork extends GrandWork {
    private static final String LAST="NanoAt101", OWNER="NanoOwner101";
    private static final UUID NONE=new UUID(0,0);
    private static final int BASE=ComponentSlots.FIRST, FEED=9;
    // Occupied .277 cells after the six service blocks in craft and tray.
    private static final int[] CASINGS={0,521,669,897}, FRAMES={0,170,170,254};

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    private static ItemStack take(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch (i) {
                case 0:s=ItemList.NanoForge.get(1L);break;
                case 1:s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2:s=ItemList.Hatch_Input_Bus_UV.get(1L);break;
                case 3:s=ItemList.Hatch_Output_Bus_UV.get(1L);break;
                case 4:s=ItemList.Hatch_Input_UV.get(1L);break;
                case 5:s=new ItemStack(GregTechAPI.sBlockCasings8,1,10);break;
                case 6:s=new ItemStack(GregTechAPI.sBlockFrames,1,Materials.StellarAlloy.mMetaItemSubID);break;
                case 7:s=new ItemStack(GregTechAPI.sBlockCasings2,1,5);break;
                case 8:s=Materials.Carbon.getNanite(1);break;
                case 9:s=Materials.Neutronium.getNanite(1);break;
                case 10:s=Materials.TranscendentMetal.getNanite(1);break;
                case 11:s=ItemList.Hatch_Energy_UEV.get(1L);break;
                default:return null;
            }
            if(!stack(s) || s.hasTagCompound() || s.stackSize!=1)return null;
            if(i==0 && (s.getItemDamage()!=357 || !(ItemMachines.getMetaTileEntity(s) instanceof MTENanoForge)))return null;
            return s;
        }catch(RuntimeException | LinkageError absent){return null;}
    }
    static ItemStack donor(){return take(0);}
    static ItemStack maintenance(){return take(1);}
    static ItemStack inputBus(){return take(2);}
    static ItemStack outputBus(){return take(3);}
    static ItemStack input(){return take(4);}
    static ItemStack stock(int part){return part>=0 && part<=6 ? take(5+part):null;}
    static boolean available(){
        if(!MachineProfile.gregTech())return false;
        try{
            for(int i=0;i<=11;i++)if(take(i)==null)return false;
            return map()!=null && energy(stock(6))==10 && ModBlocks.barrel!=null && net.minecraft.item.Item.getItemFromBlock(ModBlocks.barrel)!=null;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    private static int energy(ItemStack s) {
        if (!stack(s) || s.stackSize!=1 || s.hasTagCompound()) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)raw).mTier;
        return t>=10 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static RecipeMap<?> map(){
        return RecipeMaps.nanoForgeRecipes;
    }
    /** Serialize the canonical unit at comparison time. Numeric item IDs can change across saves. */
    private static long barrel(ItemStack b,ItemStack unit) {
        if(!stack(b) || !stack(unit) || b.stackSize!=1 || b.getMaxStackSize()!=1 || !b.hasTagCompound()
            || b.getItem()!=net.minecraft.item.Item.getItemFromBlock(ModBlocks.barrel)
            || b.getItemDamage()<BarrelTier.BASIC || b.getItemDamage()>=BarrelTier.COUNT) return 0;
        NBTTagCompound root=b.getTagCompound();
        if(root.func_150296_c().size()!=1 || !root.hasKey(BarrelClicks.ITEM_TAG,10))return 0;
        NBTTagCompound tag=root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if(tag.func_150296_c().size()!=1 || !tag.hasKey("Store",10))return 0;
        NBTTagCompound t=tag.getCompoundTag("Store");
        if(!t.hasKey("Item",10) || !t.hasKey("Amount",4) || t.func_150296_c().size()!=(t.hasKey("Locked",1)?3:2)
            || !unit.writeToNBT(new NBTTagCompound()).equals(t.getCompoundTag("Item")))return 0;
        long n=t.getLong("Amount");
        return n>0 && n<=(long)BarrelTier.stacks(b.getItemDamage())*unit.getMaxStackSize()?n:0;
    }
    private static int grade(ItemStack s) {
        if(!stack(s)||s.stackSize!=1||s.hasTagCompound())return 0;
        for(int i=1;i<=3;i++)if(s.isItemEqual(stock(2+i)))return i;
        return 0;
    }
    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech() || !stack(s))return false;
        try {
            if(i>=0 && i<FEED)return map().containsInput(s);
            if(i==BASE || i==BASE+1) {
                long n=barrel(s,stock(i-BASE));
                int[] required=i==BASE?CASINGS:FRAMES;
                return n==required[1] || n==required[2] || n==required[3];
            }
            if(s.hasTagCompound())return false;
            if(i==BASE+2)return s.isItemEqual(stock(2));
            if(i==BASE+3)return grade(s)>0;
            return (i==BASE+4 || i==BASE+5) && energy(s)>0;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    private static boolean pair(TileGrandMachine m){
        return m.tier()>=10 && m.slots.length==ComponentSlots.SIZE && m.slots[BASE+4]!=m.slots[BASE+5]
            && energy(m.slots[BASE+4])==m.tier() && energy(m.slots[BASE+5])==m.tier();
    }
    static boolean supply(TileGrandMachine m,long v) {
        try{
            return MachineProfile.gregTech() && m.length==9 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && pair(m);
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    private static boolean fluid(FluidStack f){
        return f!=null && f.getFluid()!=null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP && f.tag==null;
    }
    @Override String[] pages(){return new String[]{map().unlocalizedName};}
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s){return mode==0 && stack(s) && map().containsInput(s);}
    @Override boolean takes(Fluid f){return f!=null && map().containsInput(f);}
    @Override String note(TileSoloMachine t){
        if(t.status==TileSoloMachine.LACKS)return "Check both barrels, tier socket, gearboxes and shaft";
        if(t.status==TileSoloMachine.COLD)return "Insufficient forge tier or unsupported Tier 4";
        return "UEV+ | two equal energy hatches | tiers 1 to 3";
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==9 && m.checkIn==0 && m.mode==0
            && m.yCoord>=1 && m.yCoord<=247 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,4);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        if(!w.checkChunksExist(x-4,y,z-4,x+4,y+8,z+4))return false;
        if(!full)return true;
        for(int cx=(x-4)>>4;cx<=((x+4)>>4);cx++)for(int cz=(z-4)>>4;cz<=((z+4)>>4);cz++)
            if(!TeamScope.mayMine(m.owner,w,cx<<4,cz<<4))return false;
        if(w.getTileEntity(m.xCoord,y,m.zCoord)!=m)return false;
        for(int i=1;i<8;i++)if(w.getBlock(x,y+i,z)!=Blocks.air)return false;
        return true;
    }
    private static int gear(TileGrandMachine m) {
        if(!pair(m))return 0;
        int g=grade(m.slots[BASE+3]);
        if(g==0 || barrel(m.slots[BASE],stock(0))!=CASINGS[g] || barrel(m.slots[BASE+1],stock(1))!=FRAMES[g])return 0;
        ItemStack s=m.slots[BASE+2];
        if(g==1?s!=null:!slot(BASE+2,s)||s.stackSize!=16*(g-1))return 0;
        for(int i=6;i<9;i++)if(m.slots[BASE+i]!=null)return 0;
        return g;
    }
    private static boolean basic(TileGrandMachine m) {
        ItemStack c=m.slots[TileSoloMachine.CORE];
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<4 && m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap() && stack(c) && c.stackSize==1 && !c.hasTagCompound() && ItemVoltageCore.is(c)
            && m.tier()>=10 && m.tier()<=ItemVoltageCore.MAX && m.carry>=0 && m.carry<=4 && m.slots.length==ComponentSlots.SIZE
            && (!m.own.hasKey(LAST) || m.own.hasKey(LAST,4) && m.own.getLong(LAST)<m.getWorldObj().getTotalWorldTime());
    }
    private static boolean supported(GTRecipe r) {
        if(r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mEUt<=0 || r.mDuration<=0 || r.mDuration>GrandWork.LONGEST || r.mInputs==null || r.mInputs.length>9
            || r.mOutputs==null || r.mOutputs.length!=1 || r.mFluidInputs==null || r.mFluidInputs.length>3
            || r.mFluidOutputs==null || r.mFluidOutputs.length!=0 || r.mOutputs.length+r.mFluidOutputs.length==0)return false;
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
        if((long)r.mEUt>4L*m.volts()){m.why=TileSoloMachine.BETTER_CORE;return false;}
        int g=r.getMetadataOrDefault(GTRecipeConstants.NANO_FORGE_TIER,r.mSpecialValue);
        if(g<1 || g>3 || g!=r.mSpecialValue || g>grade(m.slots[BASE+3])){m.why=TileSoloMachine.COLD;return false;}
        m.why=SoloRecipes.refuses(m,r);
        return m.why==0;
    }
    private static boolean lenses(GTRecipe row,ItemStack[] physical) {
        int n=0;
        for(ItemStack lens:row.mInputs)if(lens.stackSize==0){
            boolean found=false;
            for(ItemStack s:physical)if(stack(s) && TileMachine.same(lens,s)){found=true;break;}
            if(!found)return false;
            n++;
        }
        return n>0;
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
        m.planAt(j,r.mEUt,1,r.mDuration,4L*m.volts(),m.power(),m.time());
        TileSoloMachine.wholeBatch(j);
        return j;
    }
    private static NBTTagCompound proof(TileGrandMachine m,GTRecipe r,int clean) {
        NBTTagCompound n=new NBTTagCompound();
        n.setString(OWNER,m.owner.toString());n.setInteger("Tier",m.tier());n.setInteger("Mode",m.mode);
        n.setInteger("Clean",clean);n.setInteger("Nano",r.mSpecialValue);
        n.setTag("Gear",TileMachine.stacks(java.util.Arrays.copyOfRange(m.slots,BASE,BASE+6)));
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
        for(GTRecipe r:map().getAllRecipes()){
            if(++n>128)return null;
            if(same(m,r,j))return r;
        }
        return null;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final UUID owner;
        final int mode,tier;
        final ItemStack[] parts=new ItemStack[6];
        final GTRecipe row;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r) {
            job=j;row=r;owner=m.owner;mode=m.mode;tier=m.tier();checked=m.getWorldObj().getTotalWorldTime();
            for(int i=0;i<6;i++)if(m.slots[BASE+i]!=null)parts[i]=m.slots[BASE+i].copy();
        }
        boolean matches(TileGrandMachine m){
            if(!owner.equals(m.owner) || mode!=m.mode || tier!=m.tier())return false;
            for(int i=0;i<6;i++){
                ItemStack s=m.slots[BASE+i];
                if(parts[i]==null ? s!=null : s==null || s.stackSize!=parts[i].stackSize || !TileMachine.same(parts[i],s))return false;
            }
            return true;
        }
    }
    static boolean ready(TileGrandMachine m,double assist){
        m.why=TileRecipeMachine.STOPPED;
        try{
            TileRecipeMachine.Job j=m.job;
            if(!basic(m) || j==null || j.made!=0 || j.extra==null || j.parallel!=1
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
            if(!chamber(m,full))return false;
            if(full){
                if(gear(m)==0)return false;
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
    }
    private TileRecipeMachine.Job begin(TileGrandMachine m){
        if(m.job!=null || m.holding || !local(m) || m.own==null)return null;
        if(m.own.hasKey(LAST,4)&&m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()){m.changed=true;return null;}
        if(!basic(m))return null;
        int n=0,f=0;
        for(int i=0;i<FEED;i++)if(m.slots[i]!=null)n++;
        for(FluidStack s:m.fluidIn)if(s!=null)f++;
        if(n+f==0)return null;
        if(gear(m)==0||!chamber(m,true)){m.why=TileSoloMachine.LACKS;return null;}
        ItemStack[] before=new ItemStack[FEED];
        ItemStack[] in=new ItemStack[n];
        FluidStack[] original=new FluidStack[m.fluidIn.length],fl=new FluidStack[f];
        UUID owner=m.owner;
        int mode=m.mode,grade=m.tier();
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
        GTRecipe r=map().findRecipeQuery().items(in).fluids(fl).voltage(4L*m.volts()).find();
        if(!access(m,r) || !lenses(r,in))return null;
        int clean=SoloRecipes.clean(m,r);
        if(clean<1 || clean>10000)return null;
        if(r.maxParallelCalculatedByInputs(1,fl,in)<1)return null;
        int p=1;
        if(!m.fits(r.mOutputs,r.mFluidOutputs,p)){m.why=TileRecipeMachine.FULL;return null;}
        TileRecipeMachine.Job j=quote(m,r,p,clean);
        if(!(j.power>0 && j.power<=4d*m.volts() && j.total>=1))return null;
        if(m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE){m.why=TileRecipeMachine.NO_POWER;return null;}
        r.consumeInput(p,fl,in);
        if(!lenses(r,in))return null;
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
        if(spent<p || !basic(m) || !owner.equals(m.owner) || mode!=m.mode || grade!=m.tier()
            || gear(m)==0 || !access(m,r) || m.job!=null || !m.fits(j.out,j.fluid,p)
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
