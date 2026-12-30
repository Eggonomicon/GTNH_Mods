package com.valier.tweaks.machine;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.metatileentity.implementations.MTEHatchBulkCatalystHousing;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.ParallelHelper;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.core.material.MaterialsElements;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.chemplant.MTEChemicalPlant;

/** G112. Reuse GT's actual map, catalyst definitions, material conversions and independent rolls. */
final class PrismWork extends GrandWork {
    private static final int FIRST=ComponentSlots.FIRST, MAX=1024;
    private static final int[] NEED={236,142,177,224,147};
    private static final String LAST="PrismPaid105";
    private static final UUID NONE=new UUID(0L,0L);

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }
    private static ItemStack item(ItemList id) {
        return MachineProfile.gregTech() && id.hasBeenSet() ? id.get(1L) : null;
    }
    static ItemStack donor() {
        return MachineProfile.gregTech() && GregtechItemList.QuantumForceTransformer.hasBeenSet()
            ? GregtechItemList.QuantumForceTransformer.get(1L) : null;
    }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_UV); }
    static ItemStack housing() { return item(ItemList.Hatch_Catalyst_Bulk); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_UV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_UV); }
    static ItemStack inlet() { return item(ItemList.Hatch_Input_UV); }
    static ItemStack outlet() { return item(ItemList.Hatch_Output_UV); }
    static ItemStack stock(int k,int grade) {
        if (grade<1 || grade>4 || !MachineProfile.gregTech()) return null;
        switch(k) {
            case 0: return new ItemStack(gtPlusPlus.core.block.ModBlocks.blockCasings5Misc,1,6+grade);
            case 1: return new ItemStack(gtPlusPlus.core.block.ModBlocks.blockCasings5Misc,1,10+grade);
            case 2: return new ItemStack(gtPlusPlus.core.block.ModBlocks.blockCasings4Misc,1,4);
            case 3: return new ItemStack(gtPlusPlus.core.block.ModBlocks.blockCasings5Misc,1,15);
            case 4: return new ItemStack(gtPlusPlus.core.block.ModBlocks.blockCasings2Misc,1,12);
            default:return null;
        }
    }
    private static Fluid np() { return MaterialsElements.getInstance().NEPTUNIUM.getPlasma(); }
    private static Fluid fm() { return MaterialsElements.getInstance().FERMIUM.getPlasma(); }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack cpu=donor();
            if (!plain(cpu) || cpu.getItemDamage()!=31151 || !(ItemMachines.getMetaTileEntity(cpu) instanceof MTEQuantumForceTransformer)
                || !plain(housing()) || !(ItemMachines.getMetaTileEntity(housing()) instanceof MTEHatchBulkCatalystHousing)
                || !plain(maintenance()) || !plain(input()) || !plain(output()) || !plain(inlet()) || !plain(outlet())
                || energyTier(energy())!=8 || ModBlocks.barrel==null || np()==null || fm()==null || np()==fm()
                || RecipeMaps.quantumForceTransformerRecipes==null) return false;
            for(int i=0;i<NEED.length;i++) if (!plain(stock(i,1))) return false;
            return true;
        } catch(RuntimeException | LinkageError missing) { return false; }
    }
    private static int energyTier(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return 0;
        Object actual=ItemMachines.getMetaTileEntity(s);
        if (actual==null || actual.getClass()!=MTEHatchEnergy.class) return 0;
        int t=((MTEHatchEnergy)actual).mTier;
        return t>=8 && t<=ItemVoltageCore.MAX ? t:0;
    }
    // Plain local barrels only. No links, credit tickets, creative tiers, alternate ore/void policies or nested NBT.
    private static ItemStack contents(ItemStack b) {
        if (plain(b)) return b.getItem()==Item.getItemFromBlock(ModBlocks.barrel) ? null:b.copy();
        if (b==null || b.getItem()!=Item.getItemFromBlock(ModBlocks.barrel) || b.stackSize!=1 || b.getMaxStackSize()!=1
            || !b.hasTagCompound() || b.getItemDamage()<BarrelTier.BASIC || b.getItemDamage()>=BarrelTier.COUNT) return null;
        NBTTagCompound r=b.getTagCompound();
        if (!r.hasKey(BarrelClicks.ITEM_TAG,10) || r.func_150296_c().size()!=1) return null;
        NBTTagCompound t=r.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (t.func_150296_c().size()!=1 || !t.hasKey("Store",10)) return null;
        t=t.getCompoundTag("Store");
        if (!t.hasKey("Item",10) || !t.hasKey("Amount",4) || t.func_150296_c().size()!=(t.hasKey("Locked",1)?3:2)) return null;
        NBTTagCompound it=t.getCompoundTag("Item");
        ItemStack raw=ItemStack.loadItemStackFromNBT(it);
        if (!plain(raw) || raw.stackSize!=1 || !raw.writeToNBT(new NBTTagCompound()).equals(it)
            || raw.getItem()==Item.getItemFromBlock(ModBlocks.barrel)) return null;
        long n=t.getLong("Amount");
        if (n<1 || n>4_000_000 || n>(long)BarrelTier.stacks(b.getItemDamage())*Math.min(64,raw.getMaxStackSize())) return null;
        raw.stackSize=(int)n;
        return raw;
    }
    private static ItemStack remainder(ItemStack src,int n) {
        if (!src.hasTagCompound()) {
            ItemStack s=src.copy();
            s.stackSize=n;
            return n==0 ? null:s;
        }
        ItemStack b=src.copy();
        NBTTagCompound st=b.getTagCompound().getCompoundTag(BarrelClicks.ITEM_TAG).getCompoundTag("Store");
        if (n>0) st.setLong("Amount",n);
        else if (st.getBoolean("Locked")) st.removeTag("Amount");
        else b.setTagCompound(null);
        return b;
    }
    private static int grade(int k,ItemStack s) {
        if(s==null || s.stackSize!=NEED[k]) return 0;
        for(int i=1;i<=(k<2?4:1);i++) if (s.isItemEqual(stock(k,i))) return i;
        return 0;
    }
    static boolean slot(int slot,ItemStack s) {
        if (!MachineProfile.gregTech() || slot<0 || s==null) return false;
        try {
            if (slot==FIRST+6) return energyTier(s)>8;
            if (slot>=9 && (slot<FIRST || slot>FIRST+5)) return false;
            ItemStack a=contents(s);
            if (a==null) return false;
            if (slot<9) return RecipeMaps.quantumForceTransformerRecipes.containsInput(a);
            return slot==FIRST+5 ? MTEChemicalPlant.isCatalyst(a) : grade(slot-FIRST,a)>0;
        } catch(RuntimeException | LinkageError missing) { return false; }
    }
    private static boolean power(TileGrandMachine m) {
        int t=m.tier();
        if (t<8 || t>ItemVoltageCore.MAX || m.slots.length!=ComponentSlots.SIZE || !plain(m.slots[TileSoloMachine.CORE])
            || m.slots[TileSoloMachine.CORE].stackSize!=1 || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])) return false;
        return t==8 ? m.slots[FIRST+6]==null : energyTier(m.slots[FIRST+6])==t;
    }
    static int parallel(TileGrandMachine m) {
        if (m.job!=null) return m.job.count();
        if (m.slots.length!=ComponentSlots.SIZE) return 0;
        ItemStack c=contents(m.slots[FIRST+5]);
        return c==null ? 0:Math.min(MAX,c.stackSize);
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return MachineProfile.gregTech() && !m.unloaded && !m.isInvalid() && m.checkIn==0 && m.length==7
                && v>0 && v<=m.volts() && power(m);
        } catch(RuntimeException | LinkageError missing) { return false; }
    }
    private static final class Stock {
        int pulse,shield;
        ItemStack catalyst;
    }
    private static Stock stock(TileGrandMachine m) {
        if (!power(m) || m.slots[FIRST+7]!=null || m.slots[FIRST+8]!=null) return null;
        Stock h=new Stock();
        for(int i=0;i<NEED.length;i++) {
            int g=grade(i,contents(m.slots[FIRST+i]));
            if (g==0) return null;
            if (i==0) h.pulse=g;
            if (i==1) h.shield=g;
        }
        h.catalyst=contents(m.slots[FIRST+5]);
        return h.catalyst!=null && MTEChemicalPlant.isCatalyst(h.catalyst) ? h:null;
    }

    @Override String[] pages() { return new String[]{RecipeMaps.quantumForceTransformerRecipes.unlocalizedName}; }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return slot(0,s); }
    @Override boolean takes(Fluid f) {
        return f!=null && (f==np() || f==fm() || RecipeMaps.quantumForceTransformerRecipes.containsInput(f));
    }
    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<8) return "Fit a UV or higher core.";
        if (!supply(m,1)) return "Tray 2/7 needs matching hatch above UV.";
        if (m.why==TileSoloMachine.LACKS) return "Check pulse, shield, barrels and catalyst.";
        if (m.why==TileSoloMachine.PICK) return "Check focus tier, plasma bill and circuit.";
        return "1-6 feed, 7 Np / 8 Fm plasma. NEI output order.";
    }
    private static boolean legal(FluidStack f) {
        return f!=null && f.getFluid()!=null && f.tag==null && f.amount>0 && f.amount<=TileGrandMachine.FLUID_CAP;
    }
    private static int bank(Fluid f) {
        if (f==null) return -1;
        if (f==np()) return 6;
        if (f==fm()) return 7;
        return RecipeMaps.quantumForceTransformerRecipes.containsInput(f) ? 0:-1;
    }
    static int pour(TileGrandMachine m,FluidStack f,boolean real) {
        if (f==null || f.tag!=null || f.amount<1 || f.getFluid()==null || m.fluidIn.length!=8
            || !MachineProfile.gregTech() || !MachineProfile.canRun(m)) return 0;
        int first=bank(f.getFluid());
        if (first<0) return 0;
        int found=-1;
        for(int i=first;i<(first==0?6:first+1);i++) {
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
            && m.owner!=null && !NONE.equals(m.owner) && m.length==7 && m.checkIn==0 && m.mode>=0 && m.mode<=1
            && m.facing>=2 && m.facing<=5 && m.yCoord>0 && m.yCoord<=246 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean field(TileGrandMachine m,boolean full) {
        World w=m.getWorldObj();
        int[] offset=Shape.offset(m.facing,0,0,3);
        int x=m.xCoord+offset[0],z=m.zCoord+offset[2],dx=3,dz=3;
        if (!w.checkChunksExist(x-dx,m.yCoord,z-dz,x+dx,m.yCoord+9,z+dz)) return false;
        if (!full) return true;
        for(int u=(x-dx)>>4;u<=((x+dx)>>4);u++)for(int v=(z-dz)>>4;v<=((z+dz)>>4);v++)
            if (!TeamScope.mayMine(m.owner,w,u<<4,v<<4)) return false;
        return w.getTileEntity(m.xCoord,m.yCoord,m.zCoord)==m && m.shape().find(w,m.xCoord,m.yCoord,m.zCoord,m.facing)==7;
    }
    private static boolean safe(TileGrandMachine m) {
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<=3
            && m.eu>=0 && m.eu<=m.euCap() && m.charge>=0 && m.charge<=m.chargeCap()
            && m.slots.length==ComponentSlots.SIZE && m.fluidIn.length==8;
    }

    private static boolean unit(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0 && s.stackSize<=65536 && s.getMaxStackSize()>0;
    }
    private static GTRecipe lookup(TileGrandMachine m,ItemStack[] in,FluidStack[] fl,Stock h) {
        GTRecipe r=SteamRecipes.find(RecipeMaps.quantumForceTransformerRecipes,in,fl,2L*m.volts(),null);
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mEUt<1 || r.mEUt>2L*m.volts() || r.mDuration<=0 || r.mDuration>GrandWork.LONGEST
            || r.mInputs==null || r.mInputs.length>6 || r.mOutputs==null || r.mOutputs.length>6
            || r.mFluidInputs==null || r.mFluidInputs.length>6 || r.mFluidOutputs==null || r.mFluidOutputs.length>6
            || r.mInputs.length+r.mFluidInputs.length<1 || r.mOutputs.length+r.mFluidOutputs.length<1
            || RecipeMaps.quantumForceTransformerRecipes.getAmperage()!=1 || SoloRecipes.refuses(m,r)!=0
            || r.mSpecialValue<1 || r.mSpecialValue>h.pulse || r.getMetadataOrDefault(GTRecipeConstants.QFT_FOCUS_TIER,1)!=r.mSpecialValue)
            return null;
        ItemStack required=r.getMetadata(GTRecipeConstants.QFT_CATALYST);
        if (required==null || required.hasTagCompound() || !h.catalyst.isItemEqual(required)) return null;
        for(int i=0;i<r.mInputs.length;i++) if (!unit(r.mInputs[i]) || r.getInputChance(i)!=10000) return null;
        for(int i=0;i<r.mFluidInputs.length;i++) if (!legal(r.mFluidInputs[i]) || r.getFluidInputChance(i)!=10000) return null;
        for(ItemStack s:r.mOutputs) if (!unit(s)) return null;
        for(FluidStack f:r.mFluidOutputs) if (!legal(f)) return null;
        return r;
    }
    // Each output rolls independently. Focus is applied before the broader Fermium lift.
    static int odds(int outputs,int delta,int focus,boolean broad,int i) {
        int p=10000/outputs;
        if (focus>=0) {
            if (delta==0) p=i==focus ? p+(p/2)*(outputs-1) : p/2;
            if (delta==1) p=i==focus ? p+(p*3/4)*(outputs-1) : p/4;
            if (delta>=2) p=i==focus ? 10000 : 0;
        }
        if (broad) p+=(10000-p)/(delta==0?4:delta==1?3:2);
        return p;
    }
    private static FluidStack liquefy(ItemStack i) {
        ItemData data=GTOreDictUnificator.getAssociation(i);
        Materials mat=data==null || data.mMaterial==null ? null:data.mMaterial.mMaterial;
        if(mat==null) return null;
        FluidStack f=mat.mStandardMoltenFluid!=null ? mat.getMolten(144L) : mat.mFluid!=null ? mat.getFluid(1000L):null;
        if(f==null) return null;
        f=f.copy();
        f.amount=Math.multiplyExact(f.amount,i.stackSize);
        return f;
    }
    private static final class Award {
        final ItemStack[] items;
        final FluidStack[] fluids;
        final int[] ci,cf;
        Award(GTRecipe r,int delta,int selector,boolean broad,int mode) {
            int count=r.mOutputs.length+r.mFluidOutputs.length;
            ItemStack[] s=new ItemStack[r.mOutputs.length];
            FluidStack[] f=new FluidStack[count];
            int[] si=new int[s.length],sf=new int[count];
            int a=0,b=0;
            for (int i=0;i<count;i++) {
                int chance=odds(count,delta,selector,broad,i);
                if (chance==0) continue;
                if (i<r.mOutputs.length) {
                    FluidStack liquid=mode==1 ? liquefy(r.mOutputs[i]):null;
                    if(liquid==null) {
                        s[a]=r.mOutputs[i].copy();
                        si[a++]=chance;
                        continue;
                    }
                    f[b]=liquid;
                } else f[b]=r.mFluidOutputs[i-r.mOutputs.length].copy();
                sf[b++]=chance;
            }
            items=Arrays.copyOf(s,a);
            ci=Arrays.copyOf(si,a);
            fluids=Arrays.copyOf(f,b);
            cf=Arrays.copyOf(sf,b);
        }
        boolean room(TileGrandMachine m,int n) {
            for(FluidStack f:fluids) if(!legal(f) || (long)f.amount*n>m.fluidCap()) return false;
            return m.fits(items,fluids,n);
        }
        // Keep oversized quantities out of signed byte stack saves. Expand only for synchronous host finish().
        void settle(TileRecipeMachine.Job j) {
            double grow=j.done>0 ? Math.max(1,j.bonus/j.done) : 1;
            j.bonus=j.done;
            j.made=j.parallel;
            j.out=new ItemStack[items.length];
            j.chance=new int[items.length];
            for(int i=0;i<items.length;i++) {
                int k=(int)ParallelHelper.calculateIntegralChancedOutputMultiplier((int)Math.min(10000,ci[i]*grow),j.made);
                if(k>0) {
                    j.out[i]=items[i].copy();
                    j.out[i].stackSize*=k;
                    j.chance[i]=10000;
                }
            }
            j.fluid=new FluidStack[fluids.length];
            j.fluidChance=new int[fluids.length];
            for(int i=0;i<fluids.length;i++) {
                int k=(int)ParallelHelper.calculateIntegralChancedOutputMultiplier((int)Math.min(10000,cf[i]*grow),j.made);
                if(k>0) {
                    j.fluid[i]=fluids[i].copy();
                    j.fluid[i].amount*=k;
                    j.fluidChance[i]=10000;
                }
            }
            j.parallel=1;
        }
    }
    private static TileRecipeMachine.Job plan(TileGrandMachine m,GTRecipe r,int n) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=n;
        j.out=new ItemStack[0];
        j.chance=new int[0];
        j.fluid=new FluidStack[0];
        j.fluidChance=new int[0];
        m.planAt(j,r.mEUt,1,r.mDuration,2L*m.volts(),.9,.5);
        return j;
    }
    static long plasma(int shield,int n,double ticks) {
        return (long)(4*shield*Math.sqrt(n))*(long)Math.ceil(ticks/20.0);
    }
    private static NBTTagCompound token(ItemStack s) {
        ItemStack copy=s.copy();
        copy.stackSize=1;
        NBTTagCompound t=copy.writeToNBT(new NBTTagCompound());
        t.setInteger("Quantity",s.stackSize);
        return t;
    }
    private static NBTTagCompound receipt(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j,Stock h,Award award,
                                          int mode,int focus,boolean broad) {
        NBTTagCompound t=new NBTTagCompound();
        t.setString("Owner105",m.owner.toString());
        t.setInteger("Tier105",m.tier());
        t.setInteger("Pulse",h.pulse);
        t.setInteger("Shield",h.shield);
        t.setInteger("Lanes",j.parallel);
        t.setInteger("Mode",mode);
        t.setInteger("Focus",focus);
        t.setBoolean("Fermium",broad);
        t.setInteger("RawTier",r.mSpecialValue);
        t.setInteger("Duration",r.mDuration);
        t.setInteger("EUt",r.mEUt);
        t.setLong("Plasma",focus>=0 || broad ? plasma(h.shield,j.parallel,j.total):0);
        t.setTag("Catalyst",token(r.getMetadata(GTRecipeConstants.QFT_CATALYST)));
        t.setInteger("Inputs",r.mInputs.length);
        t.setInteger("Fluids",r.mFluidInputs.length);
        for(int i=0;i<r.mInputs.length;i++) t.setTag("In"+i,token(r.mInputs[i]));
        for(int i=0;i<r.mFluidInputs.length;i++) t.setTag("Tank"+i,r.mFluidInputs[i].writeToNBT(new NBTTagCompound()));
        for(int i=0;i<award.items.length;i++) t.setTag("Product"+i,token(award.items[i]));
        for(int i=0;i<award.fluids.length;i++) t.setTag("Liquid"+i,award.fluids[i].writeToNBT(new NBTTagCompound()));
        t.setIntArray("Odds",award.ci);
        t.setIntArray("OddsF",award.cf);
        return t;
    }
    private static GTRecipe restore(TileGrandMachine m,NBTTagCompound t,Stock h) {
        int a=t.getInteger("Inputs"),b=t.getInteger("Fluids");
        if (a<0 || b<0 || a>6 || b>6 || a+b==0) return null;
        ItemStack[] in=new ItemStack[a];
        FluidStack[] fl=new FluidStack[b];
        for(int i=0;i<a;i++) {
            NBTTagCompound q=t.getCompoundTag("In"+i);
            in[i]=ItemStack.loadItemStackFromNBT(q);
            if(in[i]==null) return null;
            in[i].stackSize=q.getInteger("Quantity");
            if(!unit(in[i])) return null;
        }
        for(int i=0;i<b;i++) {
            fl[i]=FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Tank"+i));
            if(!legal(fl[i])) return null;
        }
        return lookup(m,in,fl,h);
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        final Award award;
        final NBTTagCompound ticket;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r,Award a,NBTTagCompound ticket) {
            job=j; row=r; award=a; this.ticket=ticket; checked=m.getWorldObj().getTotalWorldTime();
        }
    }
    private static int width(TileGrandMachine m,GTRecipe r,Stock h) {
        return Math.min(MAX,Math.min(h.catalyst.stackSize,(int)(2L*m.volts()/r.mEUt)));
    }
    private static Active verify(TileGrandMachine m,TileRecipeMachine.Job j,Stock h,Active a) {
        NBTTagCompound t=j.extra;
        GTRecipe r=a==null ? restore(m,t,h):a.row;
        int focus=t.getInteger("Focus"),mode=t.getInteger("Mode");
        boolean broad=t.getBoolean("Fermium");
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || j.parallel<1 || j.parallel>width(m,r,h)
            || mode<0 || mode>1 || focus< -1 || focus>=r.mOutputs.length+r.mFluidOutputs.length
            || ((focus>=0 || broad) && h.shield<r.mSpecialValue) || h.pulse<r.mSpecialValue
            || !h.catalyst.isItemEqual(r.getMetadata(GTRecipeConstants.QFT_CATALYST))
            || j.out.length!=0 || j.fluid.length!=0 || j.chance.length!=0 || j.fluidChance.length!=0 || j.made!=0) return null;
        if (a!=null && !a.ticket.equals(t)) return null;
        TileRecipeMachine.Job compare=plan(m,r,j.parallel);
        if (j.eut!=r.mEUt || j.power!=compare.power || j.total!=compare.total || j.power<=0 || j.power>2L*m.volts()) return null;
        Award award=a!=null ? a.award : new Award(r,h.shield-r.mSpecialValue,focus,broad,mode);
        NBTTagCompound key=receipt(m,r,j,h,award,mode,focus,broad);
        if (!key.equals(t)) return null;
        return new Active(m,j,r,award,key);
    }

    // GT evaluates only private copies. Verify exact totals, retained hardware and slot identities before one commit.
    private static boolean debit(TileGrandMachine m,GTRecipe r,int n,ItemStack[] items,int[] pos,FluidStack[] fluids,int[] bank,
                                 int focus,boolean broad,int gas) {
        long units=0,volume=0;
        for(ItemStack s:r.mInputs) units+=(long)n*s.stackSize;
        for(FluidStack f:r.mFluidInputs) volume+=(long)n*f.amount;
        ItemStack[] out=new ItemStack[items.length];
        FluidStack[] left=new FluidStack[fluids.length];
        for(int i=0;i<items.length;i++) out[i]=items[i].copy();
        for(int i=0;i<fluids.length;i++) left[i]=fluids[i].copy();
        r.consumeInput(n,left,out);
        for(int i=0;i<items.length;i++) {
            int count=out[i]==null ? 0:out[i].stackSize;
            if (count<0 || count>items[i].stackSize || count>0 && (!out[i].isItemEqual(items[i]) || out[i].hasTagCompound())) return false;
            units-=items[i].stackSize-count;
            out[i]=remainder(m.slots[pos[i]],count);
        }
        for(int i=0;i<fluids.length;i++) {
            int count=left[i]==null ? 0:left[i].amount;
            if (count<0 || count>fluids[i].amount || count>0 && !left[i].isFluidEqual(fluids[i])) return false;
            volume-=fluids[i].amount-count;
            if (count==0) left[i]=null;
        }
        if (units!=0 || volume!=0) return false;
        if (focus>=0) takeGas(m,6,gas);
        if (broad) takeGas(m,7,gas);
        for(int i=0;i<items.length;i++) m.slots[pos[i]]=out[i];
        for(int i=0;i<fluids.length;i++) m.fluidIn[bank[i]]=left[i];
        return true;
    }
    private static void takeGas(TileGrandMachine m,int i,int amount) {
        if ((m.fluidIn[i].amount-=amount)==0) m.fluidIn[i]=null;
    }
    private static TileRecipeMachine.Job begin(TileGrandMachine m) {
        if (m.job!=null || m.circuit<0 || m.circuit>24 || !safe(m)) return null;
        if (m.tier()<8) {m.why=TileSoloMachine.BETTER_CORE;return null;}
        if (m.slots[FIRST+5]==null) return null;
        int it=0,ft=0;
        for(int i=0;i<9;i++) if(m.slots[i]!=null) it++;
        for(int i=0;i<6;i++) if(m.fluidIn[i]!=null) ft++;
        if (it+ft==0) return null;
        Stock h=stock(m);
        if (h==null) {m.why=TileSoloMachine.LACKS;return null;}
        ItemStack[] items=new ItemStack[it];
        FluidStack[] fluids=new FluidStack[ft];
        int[] pos=new int[it],bank=new int[ft];
        it=ft=0;
        for (int i=0;i<9;i++) {
            ItemStack s=m.slots[i];
            if (s==null) continue;
            for (int j=0;j<m.slots.length;j++) if(j!=i && m.slots[j]==s) return null;
            items[it]=contents(s);
            if(items[it]==null) return null;
            pos[it++]=i;
        }
        for(int i=0;i<8;i++) {
            FluidStack f=m.fluidIn[i];
            if(f==null) continue;
            if(!legal(f) || bank(f.getFluid())!=(i<6?0:i)) return null;
            for(int j=0;j<i;j++) if(m.fluidIn[j]==f) return null;
            for(FluidStack t:m.fluidOut) if(t==f) return null;
            if(i<6) { fluids[ft]=f.copy(); bank[ft++]=i; }
        }
        GTRecipe r=lookup(m,items,fluids,h);
        if(r==null) {m.why=TileSoloMachine.LACKS;return null;}
        int focus=m.fluidIn[6]!=null && m.circuit>0 ? m.circuit-1:-1;
        boolean broad=m.fluidIn[7]!=null;
        int diff=h.shield-r.mSpecialValue;
        if (focus>=r.mOutputs.length+r.mFluidOutputs.length || diff<0 && (focus>=0 || broad)) {
            m.why=TileSoloMachine.PICK;return null;
        }
        Award award=new Award(r,diff,focus,broad,m.mode);
        int max=width(m,r,h);
        int hi=(int)Math.min(max,r.maxParallelCalculatedByInputs(max,fluids,items)),lo=0;
        while (lo<hi) {
            int n=(lo+hi+1)>>>1;
            TileRecipeMachine.Job j=plan(m,r,n);
            long gas=plasma(h.shield,n,j.total);
            if ((focus>=0 && gas>m.fluidIn[6].amount) || (broad && gas>m.fluidIn[7].amount)) {
                hi=n-1;m.why=TileSoloMachine.PICK;
            } else if (!award.room(m,n)) {hi=n-1;m.why=TileRecipeMachine.FULL;}
            else lo=n;
        }
        if(lo==0) return null;
        TileRecipeMachine.Job j=plan(m,r,lo);
        if (!(j.power>0 && j.power<=2L*m.volts() && j.total>=1)) return null;
        if (m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE) {m.why=TileRecipeMachine.NO_POWER;return null;}
        if(!field(m,true)) {m.why=TileRecipeMachine.STOPPED;return null;}
        j.extra=receipt(m,r,j,h,award,m.mode,focus,broad);
        Active a=new Active(m,j,r,award,(NBTTagCompound)j.extra.copy());
        if(!debit(m,r,lo,items,pos,fluids,bank,focus,broad,(int)j.extra.getLong("Plasma"))) return null;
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
                || m.tier()!=j.extra.getInteger("Tier105") || !m.owner.toString().equals(j.extra.getString("Owner105"))) return stopped(m);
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
            boolean preflight=finalTick && a!=null;
            if (preflight && !a.award.room(m,j.parallel)) {m.status=TileRecipeMachine.FULL;return false;}
            boolean full=a==null || now<a.checked || now-a.checked>=20 || finalTick;
            if (!field(m,full)) return stopped(m);
            if (full) {
                Stock h=stock(m);
                if (h==null || (a=verify(m,j,h,a))==null) return stopped(m);
                m.live=a;
            }
            if (finalTick && !preflight && !a.award.room(m,j.parallel)) {m.status=TileRecipeMachine.FULL;return false;}
            if (!m.pay(due,level>0 ? m.drain(level) : 0)) {m.status=TileRecipeMachine.NO_POWER;return false;}
            m.own.setLong(LAST,now);
            m.level=level;
            m.status=TileRecipeMachine.RUNNING;
            j.done=Math.min(j.total,j.done+level+1);
            j.bonus+=(level+1)*TileRecipeMachine.BONUS[level]; // every product is a chance here: on magic all grow likelier
            if (finalTick) {
                a.award.settle(j);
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
