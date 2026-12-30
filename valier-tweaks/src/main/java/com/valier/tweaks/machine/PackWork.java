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
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.multi.MTEIndustrialPackager;

/** Arcane Parcel Loom. Both native maps and the physical schematic grids. */
final class PackWork extends GrandWork {
    private static final String LAST="LoomAt94", OWNER="LoomOwner94";
    private static final UUID NONE=new UUID(0,0);
    private static final int[] COUNTS={15,3,2,3,1};
    private static final int FEED=4;
    private static final FluidStack[] DRY=new FluidStack[0];

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    private static ItemStack take(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch (i) {
                case 0: s=ItemList.IndustrialPackager.get(1L);break;
                case 1: s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2: s=ItemList.Hatch_Input_Bus_IV.get(1L);break;
                case 3: s=ItemList.Hatch_Output_Bus_IV.get(1L);break;
                case 4: s=ItemList.Hatch_Muffler_IV.get(1L);break;
                case 5: s=new ItemStack(Casings.SupplyDepotCasing.getBlock(),1,Casings.SupplyDepotCasing.getBlockMeta());break;
                case 6: s=GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.Iron,1L);break;
                case 7: s=new ItemStack(GregTechAPI.sBlockCasings11,1,0);break;
                case 8: s=ItemList.Hatch_Energy_IV.get(1L);break;
                default: return null;
            }
            if (!stack(s) || s.hasTagCompound() || s.stackSize!=1) return null;
            if (i==0 && (s.getItemDamage()!=15513 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEIndustrialPackager))) return null;
            if (i==4 && !(ItemMachines.getMetaTileEntity(s) instanceof MTEHatchMuffler)) return null;
            return s;
        } catch (LinkageError | RuntimeException absent) {return null;}
    }
    static ItemStack donor() {return take(0);}
    static ItemStack maintenance() {return take(1);}
    static ItemStack inputBus() {return take(2);}
    static ItemStack outputBus() {return take(3);}
    static ItemStack muffler() {return take(4);}
    static ItemStack stock(int i) {return i==4?take(5):i>=6?take(i):null;}
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            for(int i=0;i<=8;i++) if(take(i)==null)return false;
            return RecipeMaps.packagerRecipes!=null && RecipeMaps.unpackagerRecipes!=null && energy(take(8))==5;
        } catch (LinkageError | RuntimeException absent) {return false;}
    }
    private static int glass(ItemStack s) {
        Block b=Block.getBlockFromItem(s.getItem());
        Integer t=b==null?null:GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return t==null || t<1?0:t;
    }
    private static int energy(ItemStack s) {
        if (!stack(s) || s.stackSize!=1 || s.hasTagCompound()) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)raw).mTier;
        return t>=5 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static int pipe(ItemStack s) {
        if(!stack(s) || s.hasTagCompound() || Block.getBlockFromItem(s.getItem())!=GregTechAPI.sBlockCasings11)return 0;
        int meta=s.getItemDamage();
        return meta>=0 && meta<=7 ? meta+1:0;
    }
    static int parallel(TileGrandMachine m) {
        int t=m.tier();
        return t>=5 && t<=ItemVoltageCore.MAX ? 16*t:0;
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return MachineProfile.gregTech() && m.length==3 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && m.tier()>=5 && energy(m.slots[8])==m.tier();
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    static boolean slot(int i,ItemStack s) {
        if (i<0 || i>=9 || !MachineProfile.gregTech() || !stack(s)) return false;
        try {
            if (i<FEED) return true; // schematics can package any matching crafting-grid input
            if (s.hasTagCompound()) return false;
            if (i==5) return glass(s)>0;
            if (i==7) return pipe(s)>0;
            if (i==8) return energy(s)>0;
            return s.isItemEqual(stock(i));
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    @Override String[] pages() {return new String[]{RecipeMaps.packagerRecipes.unlocalizedName,RecipeMaps.unpackagerRecipes.unlocalizedName};}
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s) {
        return slot(0,s) && (mode==0 || mode==1 && RecipeMaps.unpackagerRecipes.containsInput(s));
    }
    @Override String note(TileSoloMachine t) {
        if (t.status==TileSoloMachine.LACKS)return "Check depot casings, glass, frames, pipes, energy and roof vent";
        if (t.job!=null)return "Lanes "+t.job.parallel+" | pipe speed x"+(1+pipe(t.slots[7]));
        return "IV+ | Optional schematic in 1-4 | 5-9 retain hardware";
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==3 && m.checkIn==0 && (m.mode==0 || m.mode==1)
            && m.yCoord>=1 && m.yCoord<=252 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,1);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        for (int cx=(x-2)>>4;cx<=((x+2)>>4);cx++) for (int cz=(z-2)>>4;cz<=((z+2)>>4);cz++)
            if (!w.blockExists(cx<<4,y,cz<<4) || !TeamScope.mayMine(m.owner,w,cx<<4,cz<<4)) return false;
        if (w.getTileEntity(m.xCoord,y,m.zCoord)!=m) return false;
        return w.getBlock(x,y+3,z)==Blocks.air;
    }
    private static boolean hardware(TileGrandMachine m) {
        ItemStack core=m.slots[TileSoloMachine.CORE];
        if (!local(m) || !m.allowed() || m.own==null || m.overclock<0 || m.overclock>3 || !(m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap()) || !ItemVoltageCore.is(core) || !stack(core)
            || core.hasTagCompound() || core.stackSize!=1 || parallel(m)==0 || m.volts()!=ItemVoltageCore.volts(m.tier())
            || !chamber(m)) return false;
        for (int i=0;i<5;i++) {
            ItemStack s=m.slots[4+i];
            if (!stack(s) || s.hasTagCompound() || s.stackSize!=COUNTS[i] || !slot(4+i,s))return false;
        }
        return energy(m.slots[8])==m.tier();
    }
    private static boolean empty(TileGrandMachine m) {
        for(int i=9;i<9+TileRecipeMachine.OUT;i++) if(m.slots[i]!=null)return false;
        for(ItemStack s:m.held)if(s!=null)return false;
        return !m.holding;
    }
    private static int grid(ItemStack s) {
        if (ItemList.Schematic_1by1.isStackEqual(s))return 1;
        if (ItemList.Schematic_2by2.isStackEqual(s))return 2;
        if (ItemList.Schematic_3by3.isStackEqual(s))return 3;
        return 0;
    }
    private static GTRecipe schematic(ItemStack[] inputs) {
        ItemStack pattern=null;
        int dim=0;
        for(ItemStack s:inputs) if((dim=grid(s))>0){pattern=s;break;}
        if(pattern==null)return null;
        for(ItemStack s:inputs) {
            if(s==pattern || grid(s)!=0 || GTUtility.getContainerItem(s.copy(),true)!=null)continue;
            ItemStack x=s.copy();x.stackSize=1;
            ItemStack result=dim==1 ? GTModHandler.getRecipeOutput(x)
                : dim==2?GTModHandler.getRecipeOutput(x,x,null,x,x):GTModHandler.getRecipeOutput(x,x,x,x,x,x,x,x,x);
            if(!stack(result))continue;
            ItemStack a=s.copy(), b=pattern.copy();a.stackSize=dim*dim;b.stackSize=0;
            return GTValues.RA.stdBuilder().itemInputs(a,b).itemOutputs(result.copy())
                .duration(16<<(dim-1)).eut(30).nbtSensitive().build().orElse(null);
        }
        return null;
    }
    private static boolean valid(GTRecipe r) {
        if(r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialItems!=null || r.mEUt<=0
            || r.mDuration<1 || r.mDuration>GrandWork.LONGEST || r.mFluidInputs==null || r.mFluidInputs.length!=0
            || r.mFluidOutputs==null || r.mFluidOutputs.length!=0 || r.mInputs==null || r.mInputs.length<1
            || r.mInputs.length>FEED+1 || r.mOutputs==null || r.mOutputs.length<1 || r.mOutputs.length>9)return false;
        boolean uses=false;
        for(int i=0;i<r.mInputs.length;i++){
            ItemStack s=r.mInputs[i];
            if(s==null || s.getItem()==null || s.stackSize<0 || s.stackSize>64)return false;
            if(s.stackSize>0) {
                if(r.getInputChance(i)!=10000)return false;
                uses=true;
            }
        }
        for(int i=0;i<r.mOutputs.length;i++)if(!stack(r.mOutputs[i]) || r.getOutputChance(i)<=0 || r.getOutputChance(i)>10000)return false;
        return uses;
    }
    private static TileRecipeMachine.Job quote(TileGrandMachine m,GTRecipe r,int p,int cleanliness) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=p;j.fluid=DRY;j.fluidChance=new int[0];
        j.out=new ItemStack[r.mOutputs.length];j.chance=new int[j.out.length];
        for(int i=0;i<j.out.length;i++){
            j.out[i]=r.mOutputs[i].copy();
            j.chance[i]=(int)((long)r.getOutputChance(i)*cleanliness/10000);
        }
        m.planAt(j,r.mEUt,1,r.mDuration,m.volts(),.75*m.power(),m.time()/(1+pipe(m.slots[7])));
        TileSoloMachine.wholeBatch(j);
        return j;
    }
    // A paid ticket holds its exact roll. Never query a random unpack recipe again on load.
    private static NBTTagCompound proof(TileGrandMachine m,TileRecipeMachine.Job j,boolean empty) {
        NBTTagCompound n=new NBTTagCompound();
        n.setInteger("Empty",empty?1:0);n.setInteger("Mode",m.mode);n.setInteger("Tier",m.tier());
        n.setInteger("Parallel",j.parallel);n.setInteger("EUt",j.eut);
        n.setLong("Power",Double.doubleToLongBits(j.power));n.setLong("Duration",Double.doubleToLongBits(j.total));
        n.setString(OWNER,m.owner.toString());
        n.setTag("Stock",TileMachine.stacks(java.util.Arrays.copyOfRange(m.slots,4,9)));
        n.setTag("Out",TileMachine.stacks(j.out));
        for(int i=0;i<j.chance.length;i++)n.setInteger("Chance"+i,j.chance[i]);
        return n;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final UUID owner;
        final int mode,tier;
        final boolean empty;
        final ItemStack[] parts=new ItemStack[5];
        int looked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j) {
            looked=m.clock;job=j;owner=m.owner;mode=m.mode;tier=m.tier();empty=j.extra.getInteger("Empty")==1;
            for(int i=0;i<parts.length;i++)parts[i]=m.slots[4+i].copy();
        }
        boolean valid(TileGrandMachine m) {
            if(mode!=m.mode || tier!=m.tier() || !owner.equals(m.owner))return false;
            for(int i=0;i<parts.length;i++){
                ItemStack s=m.slots[4+i];
                if(s==null||s.stackSize!=COUNTS[i]||!TileMachine.same(s,parts[i]))return false;
            }
            return true;
        }
    }
    static boolean ready(TileGrandMachine m) {
        m.why=TileRecipeMachine.STOPPED;
        try {
            TileRecipeMachine.Job j=m.job;
            if(!local(m) || !m.allowed() || m.own==null || m.overclock<0 || m.overclock>3
                || !(m.charge>=0 && m.charge<=m.chargeCap() && m.eu>=0 && m.eu<=m.euCap())
                || !(m.carry>=0 && m.carry<=4) || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])
                || m.slots[TileSoloMachine.CORE].stackSize!=1 || m.slots[TileSoloMachine.CORE].hasTagCompound()
                || j==null || j.extra==null || j.made!=0 || j.parallel<1 || j.parallel>parallel(m)
                || !(j.done>=0 && j.done<j.total && j.total<=GrandWork.LONGEST && j.bonus>=0 && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6)
                || !(j.power>0 && j.power<=m.volts()) || j.eut<1 || j.eut>m.volts()
                || j.fluid==null || j.fluid.length>0 || j.fluidChance==null || j.fluidChance.length>0
                || j.out==null || j.out.length==0 || j.out.length>9 || j.chance==null || j.chance.length!=j.out.length
                || m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4)||m.own.getLong(LAST)>=m.getWorldObj().getTotalWorldTime()))return false;
            Active a=m.live instanceof Active?(Active)m.live:null;
            boolean load=a==null || a.job!=j;
            if(load){
                if(!hardware(m))return false;
                a=new Active(m,j);
            }else{
                if(!a.valid(m))return false;
                // The vent and the claim: once a second, and before the batch is delivered.
                if(m.changed || m.status!=TileRecipeMachine.RUNNING || m.clock<a.looked || m.clock-a.looked>=20 || last(m,j)){
                    if(!chamber(m))return false;
                    a.looked=m.clock;
                }
            }
            if(load){ // from a save: is it still the batch that was paid for?
                if(!j.extra.equals(proof(m,j,a.empty)))return false;
                for(int i=0;i<j.out.length;i++)if(!stack(j.out[i]) || j.chance[i]<0 || j.chance[i]>10000)return false;
            }
            if(m.holding || a.empty && !empty(m) || (load || m.changed || m.status==TileRecipeMachine.FULL
                || last(m,j)) && !m.fits(j.out,null,j.parallel)){
                m.why=TileRecipeMachine.FULL;return false;
            }
            if(load)m.live=a;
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
        if(!GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondMultiPackager<=0)return;
        PowerLedger meter=m.ledger();
        if(++meter.exhaust<20)return;
        meter.exhaust=0;
        MTEHatchMuffler hatch=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler());
        int released=hatch.calculatePollutionReduction(PollutionConfig.pollutionPerSecondMultiPackager);
        int[] pos=Shape.offset(m.facing,0,1,1);
        if(released>0)Pollution.addPollution(m.getWorldObj(),(m.xCoord+pos[0])>>4,(m.zCoord+pos[2])>>4,released);
    }
    private TileRecipeMachine.Job begin(TileGrandMachine m) {
        if(m.job!=null || m.holding || !local(m) || m.own==null || m.circuit<0 || m.circuit>24)return null;
        if(m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4)||m.own.getLong(LAST)>m.getWorldObj().getTotalWorldTime()))return null;
        if(m.own.hasKey(LAST,4) && m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()){m.changed=true;return null;}
        boolean some=false;
        for(int i=0;i<FEED;i++)if(m.slots[i]!=null){some=true;break;}
        if(!some)return null;
        if(!hardware(m)){m.why=TileSoloMachine.LACKS;return null;}
        ItemStack[] before=new ItemStack[9];
        for(int i=0;i<before.length;i++)if(m.slots[i]!=null)before[i]=m.slots[i].copy();
        int state=m.mode,program=m.circuit,grade=m.tier();
        UUID owner=m.owner;
        ItemStack[] trial=new ItemStack[FEED+1];
        int[] slot=new int[FEED];
        int n=0;
        boolean random=false;
        for(int i=0;i<FEED;i++) {
            ItemStack s=m.slots[i];
            if(s==null)continue;
            if(!stack(s)||!m.passes(s))return null;
            for(int k=0;k<m.slots.length;k++)if(k!=i && m.slots[k]==s)return null;
            random |= state==1 && ItemList.IC2_Scrapbox.isStackEqual(s,false,true);
            trial[n]=s.copy();slot[n++]=i;
        }
        if(random && !empty(m)){m.why=TileRecipeMachine.FULL;return null;}
        if(m.eu<=0 && m.charge<=0){m.why=TileRecipeMachine.NO_POWER;return null;}
        if(program!=0)trial[n]=SteamRecipes.circuit(program);
        int ghost=program==0?0:trial[n].stackSize;
        ItemStack[] input=java.util.Arrays.copyOf(trial,n+(program==0?0:1));
        RecipeMap<?> map=state==0?RecipeMaps.packagerRecipes:RecipeMaps.unpackagerRecipes;
        GTRecipe r=SteamRecipes.find(map,input,DRY,m.volts(),state==0?m.last:null); // unpacking can roll
        m.last=state==0?r:null;
        if(r==null && state==0)r=schematic(java.util.Arrays.copyOf(input,n));
        if(!valid(r))return null;
        if(r.mEUt>m.volts()){m.why=TileSoloMachine.BETTER_CORE;return null;}
        m.why=SoloRecipes.refuses(m,r);
        if(m.why!=0)return null;
        boolean clear=random || r.mNeedsEmptyOutput;
        if(clear && !empty(m)){m.why=TileRecipeMachine.FULL;return null;}
        int cleanliness=SoloRecipes.clean(m,r);
        if(cleanliness<1 || cleanliness>10000)return null;
        int max=clear ? 1:Math.min(parallel(m),(int)(m.volts()/(.75*m.power()*r.mEUt)));
        int p=Math.min(max,(int)r.maxParallelCalculatedByInputs(max,DRY,input));
        if(p<=0)return null;
        if(!m.fits(r.mOutputs,null,p)){
            int low=0, high=p;
            while(low+1<high){
                int t=(low+high)>>>1;
                if(m.fits(r.mOutputs,null,t))low=t;else high=t;
            }
            if(low==0){m.why=TileRecipeMachine.FULL;return null;}
            p=low;
        }
        TileRecipeMachine.Job j=quote(m,r,p,cleanliness);
        if(!(j.total>=1 && j.power>0 && j.power<=m.volts()))return null;
        if(m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE){m.why=TileRecipeMachine.NO_POWER;return null;}
        r.consumeInput(p,DRY,input);
        if(program!=0 && (input[n]==null || input[n].stackSize!=ghost))return null;
        int spent=0;
        for(int i=0;i<n;i++){
            ItemStack left=input[i], start=before[slot[i]];
            if(left!=null && (left.stackSize<0 || left.stackSize>start.stackSize || !TileMachine.same(start,left)))return null;
            int debit=start.stackSize-(left==null?0:left.stackSize);
            if(state==0 && grid(start)>0 && debit!=0)return null;
            spent+=debit;
        }
        if(spent<p || !m.fits(j.out,null,p) || clear && !empty(m)
            || m.job!=null || m.mode!=state || m.tier()!=grade || m.circuit!=program || !owner.equals(m.owner)
            || m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE)return null;
        for(int i=0;i<before.length;i++){
            ItemStack s=before[i], current=m.slots[i];
            if(s==null ? current!=null : current==null || s.stackSize!=current.stackSize || !TileMachine.same(s,current))return null;
        }
        j.extra=proof(m,j,clear);
        Active a=new Active(m,j);
        for(int i=0;i<n;i++)m.slots[slot[i]]=input[i]!=null && input[i].stackSize>0?input[i]:null;
        m.live=a;
        m.saveSoon();
        return j;
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!(m instanceof TileGrandMachine) || !MachineProfile.gregTech()) return null;
        try { return begin((TileGrandMachine)m); }
        catch (RuntimeException | LinkageError unsupported) { m.why=TileRecipeMachine.STOPPED;return null; }
    }
}
