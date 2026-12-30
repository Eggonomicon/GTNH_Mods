package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;
import gregtech.api.GregTechAPI;
import gregtech.api.util.GlassTier;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Materials;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTESolarFactory;
import gregtech.api.recipe.metadata.SolarFactoryRecipeDataKey;
import gregtech.api.util.recipe.SolarFactoryRecipeData;
import goodgenerator.loader.Loaders;

/** Aurora Atelier. Use GT's live solar recipes and charge their separate wafer requirement exactly once. */
final class SolarFactoryWork extends GrandWork {
    private static final String LAST="AtelierAt106", OWNER="AtelierOwner106";
    private static final UUID NONE=new UUID(0,0);
    private static final int BASE=ComponentSlots.FIRST, FEED=9, LANES=64;
    private static final int[] CASES={0,33,93,132}, FRAME={0,20,75,24}, GLASS={0,24,74,67}, PRECISION={0,0,20,26};

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    static ItemStack donor(){return stock(-1);}
    static ItemStack stock(int i) {
        if(!MachineProfile.gregTech())return null;
        try{
            ItemStack s;
            switch(i){
                case -1:s=ItemList.SolarFactory.get(1L);break;
                case 0:s=ItemList.Hatch_Maintenance.get(1L);break;
                case 1:s=ItemList.Hatch_Input_Bus_HV.get(1L);break;
                case 2:s=ItemList.Hatch_Input_HV.get(1L);break;
                case 3:s=ItemList.Hatch_Output_Bus_HV.get(1L);break;
                case 4:s=GTOreDictUnificator.get(OrePrefixes.circuit,Materials.EV,1L);break;
                case 5:s=new ItemStack(GregTechAPI.sBlockCasings4,1,1);break;
                case 6:s=new ItemStack(GregTechAPI.sBlockCasings4,1,0);break;
                case 7:s=new ItemStack(GregTechAPI.sBlockCasings8,1,7);break;
                case 8:s=GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.DamascusSteel,1L);break;
                case 9:s=GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.Tungsten,1L);break;
                case 10:s=new ItemStack(GregTechAPI.sBlockCasings11,1,7);break;
                case 11:s=ItemList.Hatch_Energy_HV.get(1L);break;
                default:return null;
            }
            if(!stack(s)||s.stackSize!=1||s.hasTagCompound())return null;
            if(i==-1 && (s.getItemDamage()!=367 || !(ItemMachines.getMetaTileEntity(s) instanceof MTESolarFactory)))return null;
            return s;
        }catch(RuntimeException|LinkageError absent){return null;}
    }
    static boolean available(){
        if(!MachineProfile.gregTech())return false;
        try{
            for(int i=-1;i<=11;i++)if(stock(i)==null)return false;
            return map()!=null && energy(stock(11))==3 && ModBlocks.barrel!=null
                && net.minecraft.item.Item.getItemFromBlock(ModBlocks.barrel)!=null && MTESolarFactory.validWafers.size()==7;
        }catch(RuntimeException|LinkageError absent){return false;}
    }
    private static int energy(ItemStack s) {
        if (!stack(s) || s.stackSize!=1 || s.hasTagCompound()) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)raw).mTier;
        return t>=3 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static RecipeMap<?> map(){
        return RecipeMaps.solarFactoryRecipes;
    }
    /** Only single-material, ordinary VT barrels. Compare their canonical unit with the current registry. */
    private static ItemStack barrel(ItemStack b,int n) {
        if(!stack(b) || b.stackSize!=1 || b.getMaxStackSize()!=1 || !b.hasTagCompound()
            || b.getItem()!=net.minecraft.item.Item.getItemFromBlock(ModBlocks.barrel)
            || b.getItemDamage()<BarrelTier.BASIC || b.getItemDamage()>=BarrelTier.COUNT) return null;
        NBTTagCompound root=b.getTagCompound();
        if(root.func_150296_c().size()!=1 || !root.hasKey(BarrelClicks.ITEM_TAG,10))return null;
        NBTTagCompound tag=root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if(tag.func_150296_c().size()!=1 || !tag.hasKey("Store",10))return null;
        NBTTagCompound t=tag.getCompoundTag("Store");
        if(!t.hasKey("Item",10) || !t.hasKey("Amount",4) || t.func_150296_c().size()!=(t.hasKey("Locked",1)?3:2)
            || t.getLong("Amount")!=n)return null;
        NBTTagCompound unit=t.getCompoundTag("Item");
        if(unit.hasKey("tag"))return null;
        ItemStack s=ItemStack.loadItemStackFromNBT(unit);
        return stack(s) && s.stackSize==1 && !s.hasTagCompound() && s.writeToNBT(new NBTTagCompound()).equals(unit)
            && n<=(long)BarrelTier.stacks(b.getItemDamage())*s.getMaxStackSize()?s:null;
    }
    private static int glass(ItemStack s) {
        if(!stack(s) || s.hasTagCompound() || s.getItemDamage()<0 || s.getItemDamage()>15)return 0;
        Block b=Block.getBlockFromItem(s.getItem());
        Integer tier=b==null?null:GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return tier==null || tier<1 ? 0:tier;
    }
    private static int wafer(ItemStack s){
        if(!stack(s)||s.hasTagCompound())return 0;
        for(int i=0;i<MTESolarFactory.validWafers.size();i++){
            ItemStack ref=MTESolarFactory.validWafers.get(i).getLeft();
            if(!stack(ref)||!s.isItemEqual(ref))continue;
            int t=MTESolarFactory.validWafers.get(i).getRight();
            return t>=1 && t<=7?t:0;
        }
        return 0;
    }
    private static int unit(ItemStack s){
        return stack(s) && !s.hasTagCompound() && s.getItemDamage()>=0 && s.getItemDamage()<4
            && Loaders.preciseUnitCasing!=null && s.getItem()==net.minecraft.item.Item.getItemFromBlock(Loaders.preciseUnitCasing)
            ?s.getItemDamage():-1;
    }
    private static boolean material(int which,ItemStack s,int t){
        int count=which==0?CASES[t]:which==1?FRAME[t]:GLASS[t];
        ItemStack b=barrel(s,count);
        return b!=null && (which==2 ? glass(b)>0 : b.isItemEqual(stock(which==0?4+t:t==1?8:9)));
    }
    static boolean slot(int i,ItemStack s) {
        if(!MachineProfile.gregTech()||!stack(s))return false;
        try{
            if(i>=0&&i<FEED)return !s.hasTagCompound() && (wafer(s)>0 || map().containsInput(s));
            if(i>=BASE&&i<BASE+3){
                for(int t=1;t<=3;t++)if(material(i-BASE,s,t))return true;
                return false;
            }
            if(i==BASE+3)return unit(s)>=0;
            if(i==BASE+4)return !s.hasTagCompound()&&s.isItemEqual(stock(10));
            return (i==BASE+5 || i==BASE+6)&&energy(s)>0;
        }catch(RuntimeException|LinkageError bad){return false;}
    }
    private static boolean pair(TileGrandMachine m){
        return m.tier()>=3 && m.tier()<=ItemVoltageCore.MAX && m.slots.length==ComponentSlots.SIZE
            && m.slots[BASE+5]!=m.slots[BASE+6] && energy(m.slots[BASE+5])==m.tier() && energy(m.slots[BASE+6])==m.tier();
    }
    private static int grade(TileGrandMachine m){
        if(!pair(m) || m.slots[BASE+7]!=null || m.slots[BASE+8]!=null)return 0;
        for(int i=BASE;i<BASE+7;i++)if(m.slots[i]!=null)for(int k=0;k<i;k++)if(m.slots[i]==m.slots[k])return 0;
        for(int t=1;t<=3;t++){
            if(!material(0,m.slots[BASE],t)||!material(1,m.slots[BASE+1],t)||!material(2,m.slots[BASE+2],t))continue;
            ItemStack p=m.slots[BASE+3],h=m.slots[BASE+4];
            if(t==1 ? p!=null : unit(p)<0 || p.stackSize!=PRECISION[t])return 0;
            if(t==3 ? !slot(BASE+4,h)||h.stackSize!=6 : h!=null)return 0;
            return t;
        }
        return 0;
    }
    static int parallel(TileGrandMachine m){
        try{
            int g=grade(m);
            return g<=1?g:8<<unit(m.slots[BASE+3]);
        }catch(RuntimeException|LinkageError bad){return 0;}
    }
    static boolean supply(TileGrandMachine m,long v) {
        try{
            return MachineProfile.gregTech() && m.length==7 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && pair(m);
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    private static boolean fluid(FluidStack f){
        return f!=null && f.getFluid()!=null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP && f.tag==null;
    }
    @Override String[] pages(){return new String[]{map().unlocalizedName};}
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s){return mode>=0 && mode<=3 && slot(0,s);}
    @Override boolean takes(Fluid f){return f!=null && map().containsInput(f);}
    @Override String note(TileSoloMachine t){
        return "One wafer grade per bank | fit both hatches";
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==7 && m.checkIn==0 && m.mode>=0 && m.mode<=3
            && m.yCoord>=1 && m.yCoord<=246 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,3);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        int dx=m.facing<=3?4:3,dz=7-dx;
        if(!w.checkChunksExist(x-dx,y,z-dz,x+dx,y+9,z+dz))return false;
        if(!full)return true;
        for(int cx=(x-dx)>>4;cx<=((x+dx)>>4);cx++)for(int cz=(z-dz)>>4;cz<=((z+dz)>>4);cz++)
            if(!TeamScope.mayMine(m.owner,w,cx<<4,cz<<4))return false;
        return w.getTileEntity(m.xCoord,y,m.zCoord)==m;
    }
    private static boolean basic(TileGrandMachine m) {
        ItemStack c=m.slots[TileSoloMachine.CORE];
        return m.amps()==4 && pair(m) && local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<4 && m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap() && stack(c) && c.stackSize==1 && !c.hasTagCompound() && ItemVoltageCore.is(c)
            && m.tier()>=3 && m.tier()<=ItemVoltageCore.MAX && m.carry>=0 && m.carry<=4 && m.slots.length==ComponentSlots.SIZE
            && (!m.own.hasKey(LAST) || m.own.hasKey(LAST,4) && m.own.getLong(LAST)<m.getWorldObj().getTotalWorldTime());
    }
    /** .277 CoreMod adds each executable entry hidden, paired with a fake NEI entry.
     * A positive wafer count is appended by the machine, not by the recipe map. */
    private static boolean supported(GTRecipe r,int mark,int w) {
        if(r==null || !r.mEnabled || r.mFakeRecipe || !r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mEUt<=0 || r.mDuration<=0 || r.mDuration>GrandWork.LONGEST || r.mInputs==null || r.mInputs.length<1 || r.mInputs.length>9
            || r.mOutputs==null || r.mOutputs.length!=1 || r.mFluidInputs==null || r.mFluidInputs.length>3
            || r.mFluidOutputs==null || r.mFluidOutputs.length!=0 || mark<1 || mark>3 || w<0 || w>7)return false;
        boolean used=false;
        for(int i=0;i<r.mInputs.length;i++){
            ItemStack s=r.mInputs[i];
            if(s==null || s.getItem()==null || s.hasTagCompound() || s.stackSize<0 || s.stackSize>576 || wafer(s)>0)return false;
            if(s.stackSize>0){if(r.getInputChance(i)!=10000)return false;used=true;}
        }
        for(int i=0;i<r.mFluidInputs.length;i++){
            if(!fluid(r.mFluidInputs[i]) || r.getFluidInputChance(i)!=10000)return false;
            used=true;
        }
        if(!used || !stack(r.mOutputs[0]) || r.getOutputChance(0)!=10000)return false;
        SolarFactoryRecipeData data=r.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
        if(data==null)return w==0;
        if(data.tierRequired<0 || data.tierRequired>mark)return false;
        if(data.minimumWaferTier==0)return w==0 && data.minimumWaferCount==0;
        return data.minimumWaferTier>0 && w>=data.minimumWaferTier && data.minimumWaferCount>0
            && data.minimumWaferCount<=64 && r.mInputs.length<9;
    }
    private static boolean access(TileGrandMachine m,GTRecipe r,int mark,int w){
        if(!supported(r,mark,w))return false;
        if((long)r.mEUt>m.volts()){m.why=TileSoloMachine.BETTER_CORE;return false;}
        m.why=SoloRecipes.refuses(m,r);
        return m.why==0 && SoloRecipes.clean(m,r)==10000;
    }
    private static int lanes(TileGrandMachine m,GTRecipe r){
        return (int)Math.min(parallel(m),4L*m.volts()/r.mEUt);
    }
    private static void rate(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j) {
        m.planAt(j,r.mEUt,1,r.mDuration,m.volts(),m.power(),m.time());
    }
    private static int limit(TileGrandMachine m,GTRecipe r){
        int p=lanes(m,r);
        if(m.mode<2 || p==0)return p;
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=p;rate(m,r,j);
        if(!(j.total>=1 && j.total<128))return p;
        int max=(int)Math.floor(p*128d/j.total);
        for(FluidStack s:r.mFluidInputs)max=Math.min(max,Integer.MAX_VALUE/s.amount);
        return Math.min(576,max);
    }
    static int yieldCount(int total,int mark,int extra){
        if(total<1 || total>65536 || mark<1 || mark>3 || extra<0 || extra>6)return 0;
        return total*Math.min(8,4+(mark==3?2:mark==2?1:0)*extra)/4;
    }
    private static int amount(GTRecipe r,int p,int mark,int w){
        SolarFactoryRecipeData data=r.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
        return yieldCount(p*r.mOutputs[0].stackSize,mark,w==0?0:w-data.minimumWaferTier);
    }
    private static boolean fits(TileGrandMachine m,GTRecipe r,int p,int mark,int w){
        int n=amount(r,p,mark,w);
        ItemStack ref=r.mOutputs[0];
        int max=Math.min(64,ref.getMaxStackSize());
        if(n<=0 || n>max*9 || m.holding)return false;
        for(int i=9;i<18;i++){
            ItemStack s=m.slots[i];
            if(s==null)n-=max;
            else if(stack(s)&&TileMachine.same(s,ref))n-=max-s.stackSize;
        }
        return n<=0;
    }
    private static TileRecipeMachine.Job quote(TileGrandMachine m,GTRecipe r,int p,int mark,int w){
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=Math.min(p,lanes(m,r));
        rate(m,r,j);
        j.total*=p/(double)j.parallel;
        TileSoloMachine.wholeBatch(j);
        j.parallel=1;
        j.made=p;
        int n=amount(r,p,mark,w),max=Math.min(64,r.mOutputs[0].getMaxStackSize());
        if(n<=0 || n>max*9)return null;
        j.out=new ItemStack[(n+max-1)/max];
        j.chance=new int[j.out.length];
        for(int i=0;i<j.out.length;i++){
            j.out[i]=r.mOutputs[0].copy();
            j.out[i].stackSize=Math.min(n,max);
            n-=j.out[i].stackSize;
            j.chance[i]=10000;
        }
        j.fluid=new FluidStack[0];j.fluidChance=new int[0];
        return j;
    }
    private static NBTTagCompound proof(TileGrandMachine m,GTRecipe r,int mark,int w) {
        NBTTagCompound n=new NBTTagCompound();
        n.setString(OWNER,m.owner.toString());n.setInteger("Tier",m.tier());n.setInteger("Mode",m.mode);
        n.setInteger("Grade",mark);n.setInteger("Wafer",w);n.setInteger("Special",r.mSpecialValue);
        n.setInteger("Bearing",m.facing);
        SolarFactoryRecipeData d=r.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
        if(d!=null){
            n.setInteger("Minimum",d.minimumWaferTier);n.setInteger("Count",d.minimumWaferCount);
            n.setInteger("Requires",d.tierRequired);
        }
        n.setTag("Gear",TileMachine.stacks(java.util.Arrays.copyOfRange(m.slots,BASE,BASE+7)));
        n.setTag("Parts",TileMachine.stacks(r.mInputs));
        for(int i=0;i<r.mFluidInputs.length;i++)n.setTag("Feed"+i,r.mFluidInputs[i].writeToNBT(new NBTTagCompound()));
        return n;
    }
    private static boolean same(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j){
        int mark=j.extra.getInteger("Grade"),w=j.extra.getInteger("Wafer");
        if(!supported(r,mark,w) || j.eut!=r.mEUt || j.made>limit(m,r) || j.fluid.length!=0)return false;
        if(grade(m)!=mark || !j.extra.equals(proof(m,r,mark,w)))return false;
        TileRecipeMachine.Job q=quote(m,r,j.made,mark,w);
        if(q==null || j.total!=q.total || j.power!=q.power || !java.util.Arrays.equals(j.chance,q.chance)
            || !java.util.Arrays.equals(j.fluidChance,q.fluidChance))return false;
        for(int i=0;i<j.out.length;i++)if(!stack(j.out[i]) || !TileMachine.same(q.out[i],j.out[i])
            || j.out[i].stackSize!=q.out[i].stackSize)return false;
        return true;
    }
    private static GTRecipe restore(TileGrandMachine m,TileRecipeMachine.Job j){
        int n=0;
        for(GTRecipe r:map().getAllRecipes()){
            if(++n>512)return null;
            if(r!=null && r.mEUt==j.eut && same(m,r,j))return r;
        }
        return null;
    }
    // A removed recipe must not make a stranded save walk the whole map each tick.
    private static final class Retry {
        final TileRecipeMachine.Job job;
        final long tick;
        Retry(TileRecipeMachine.Job job,long tick){this.job=job;this.tick=tick;}
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final UUID owner;
        final int mode,tier;
        final ItemStack[] parts=new ItemStack[7];
        final GTRecipe row;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r) {
            job=j;row=r;owner=m.owner;mode=m.mode;tier=m.tier();checked=m.getWorldObj().getTotalWorldTime();
            for(int i=0;i<7;i++)if(m.slots[BASE+i]!=null)parts[i]=m.slots[BASE+i].copy();
        }
        boolean matches(TileGrandMachine m){
            if(!owner.equals(m.owner) || mode!=m.mode || tier!=m.tier())return false;
            for(int i=0;i<7;i++){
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
            if(!basic(m) || j==null || j.made<1 || j.made>576 || j.extra==null || j.parallel!=1
                || !(j.power>0 && j.power<=4d*m.volts() && j.done>=0 && j.done<j.total && j.bonus>=0
                    && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6 && assist>=1 && Double.isFinite(assist))
                || j.out==null || j.fluid==null || j.chance==null || j.fluidChance==null || j.out.length>9
                || j.fluid.length>3 || j.chance.length!=j.out.length || j.fluidChance.length!=j.fluid.length)return false;
            Active a=m.live instanceof Active?(Active)m.live:null;
            boolean load=a==null || a.job!=j;
            if(!load && !a.matches(m))return false;
            long now=m.getWorldObj().getTotalWorldTime();
            if(load && m.live instanceof Retry && !m.changed){
                Retry retry=(Retry)m.live;
                if(retry.job==j && now>=retry.tick && now-retry.tick<20)return false;
            }
            boolean last=j.total-j.done<=TileRecipeMachine.MULT[boost(m)]*assist+m.carry;
            boolean full=load || m.changed || last || now<a.checked || now-a.checked>=20
                || (m.status!=TileRecipeMachine.RUNNING && a.checked!=now);
            if(!chamber(m,full))return false;
            if(full){
                if(grade(m)!=j.extra.getInteger("Grade"))return false;
                if(load){
                    m.live=new Retry(j,now);
                    m.changed=false;
                }
                GTRecipe r=load?restore(m,j):a.row;
                if(r==null || !access(m,r,j.extra.getInteger("Grade"),j.extra.getInteger("Wafer")) || (!load && !same(m,r,j)))return false;
                if(!fits(m,r,j.made,j.extra.getInteger("Grade"),j.extra.getInteger("Wafer"))){m.why=TileRecipeMachine.FULL;return false;}
                if(load)m.live=a=new Active(m,j,r);
                a.checked=now;
            }
            if(!a.row.mEnabled || !a.row.mHidden || a.row.mFakeRecipe || (m.why=SoloRecipes.refuses(m,a.row))!=0)return false;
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
        if(grade(m)==0||!chamber(m,true)){m.why=TileSoloMachine.LACKS;return null;}
        if((m.mode&1)==0)return bank(m,0,FEED,f);
        int cursor=Math.floorMod(m.own.getInteger("AuroraBank106"),2),reason=0;
        for(int tries=0;tries<2;tries++){
            int row=(cursor+tries)%2;
            m.why=0;
            TileRecipeMachine.Job j=bank(m,row==0?0:5,row==0?5:9,f);
            if(j!=null){
                m.own.setInteger("SkyRow103",(row+1)%2);
                return j;
            }
            if(m.why!=0)reason=m.why;
        }
        m.why=reason;
        return null;
    }
    private TileRecipeMachine.Job bank(TileGrandMachine m,int lo,int hi,int f) {
        int n=0;
        for(int i=lo;i<hi;i++)if(m.slots[i]!=null)n++;
        if(n==0 && (lo!=0||f==0))return null;
        ItemStack[] before=new ItemStack[FEED];
        ItemStack[] in=new ItemStack[n];
        FluidStack[] original=new FluidStack[m.fluidIn.length],fl=new FluidStack[f];
        UUID owner=m.owner;
        int mode=m.mode,tier=m.tier(),mark=grade(m),w=0,waferSlot=-1;
        for(int i=lo,t=0;i<hi;i++){
            ItemStack s=m.slots[i];
            if(s==null)continue;
            if(!stack(s) || s.hasTagCompound() || !m.passes(s))return null;
            int wt=wafer(s);
            if(wt!=0){
                if(w!=0)return null;
                w=wt;waferSlot=t;
            }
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
        GTRecipe r=map().findRecipeQuery().items(in).fluids(fl).voltage(m.volts()).find();
        if(!access(m,r,mark,w))return null;
        int max=limit(m,r);
        int per=0;
        if(w>0){
            SolarFactoryRecipeData d=r.getMetadata(SolarFactoryRecipeDataKey.INSTANCE);
            per=d.minimumWaferCount;
            max=Math.min(max,in[waferSlot].stackSize/per);
        }
        if(max<=0)return null;
        int p=Math.min(max,(int)r.maxParallelCalculatedByInputs(max,fl,in));
        if(p<1)return null;
        // Capacity is monotone in the count. Bound the retry count for large batches.
        if(!fits(m,r,p,mark,w)){
            int low=0, high=p;
            while(high-low>1){
                int mid=(low+high)>>>1;
                if(fits(m,r,mid,mark,w))low=mid;
                else high=mid;
            }
            p=low;
        }
        if(p<=0){m.why=TileRecipeMachine.FULL;return null;}
        TileRecipeMachine.Job j=quote(m,r,p,mark,w);
        if(j==null || !(j.power>0 && j.power<=4d*m.volts() && j.total>=1))return null;
        if(m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE){m.why=TileRecipeMachine.NO_POWER;return null;}
        r.consumeInput(p,fl,in);
        if(w>0){
            ItemStack wafer=in[waferSlot];
            if(wafer==null || wafer(wafer)!=w || wafer.stackSize<p*per)return null;
            wafer.stackSize-=p*per;
        }
        long expectedItems=per,expectedFluid=0;
        for(ItemStack req:r.mInputs)expectedItems+=req.stackSize;
        for(FluidStack req:r.mFluidInputs)expectedFluid+=req.amount;
        long spent=0,drained=0;
        for(int i=lo,t=0;i<hi;i++){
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
            drained+=s.amount-(left==null?0:left.amount);
        }
        if(spent!=expectedItems*p || drained!=expectedFluid*p || !basic(m) || !owner.equals(m.owner) || mode!=m.mode
            || tier!=m.tier() || mark!=grade(m) || !access(m,r,mark,w) || !chamber(m,true)
            || m.job!=null || !fits(m,r,p,mark,w)
            || m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE)return null;
        j.extra=proof(m,r,mark,w);
        Active active=new Active(m,j,r);
        for(int i=lo,t=0;i<hi;i++)if(before[i]!=null){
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
