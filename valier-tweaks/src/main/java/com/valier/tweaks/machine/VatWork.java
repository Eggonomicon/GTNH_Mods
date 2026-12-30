package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.common.configs.Configuration;
import bartworks.common.loaders.ItemRegistry;
import bartworks.common.tileentities.multis.MTEBioVat;
import bartworks.common.tileentities.tiered.MTERadioHatch;
import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GlassTier;
import gregtech.api.util.recipe.Sievert;
import gregtech.common.blocks.ItemMachines;

/** Lumen Cistern. Resolve the native game map, check a retained controller slot and meter one output tank. */
final class VatWork extends GrandWork {
    private static final String LAST="VatAt92", SCALE="VatScale92", FILL="VatStart92", CAP="VatCap92", OWNER="VatOwner92";
    private static final UUID NONE=new UUID(0,0);
    private static final int[] COUNTS={43,32,1,1};
    private static final int FEED=4;
    private static final int MAX_ROWS=8192;

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    private static ItemStack take(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch (i) {
                case 0: s=ItemRegistry.vat==null ? null:ItemRegistry.vat.copy();break;
                case 1: s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2: s=ItemList.Hatch_Input_HV.get(1L);break;
                case 3: s=ItemList.Hatch_Input_Bus_HV.get(1L);break;
                case 4: s=ItemList.Hatch_Output_Bus_HV.get(1L);break;
                case 5: s=new ItemStack(GregTechAPI.sBlockCasings4,1,1);break;
                case 7: s=ItemList.Hatch_Output_HV.get(1L);break;
                case 8: s=ItemList.Hatch_Energy_HV.get(1L);break;
                default: return null;
            }
            if (!stack(s) || s.hasTagCompound() || s.stackSize!=1) return null;
            if (i==0 && (s.getItemDamage()!=12712 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEBioVat))) return null;
            return s;
        } catch (LinkageError | RuntimeException absent) { return null; }
    }
    static ItemStack donor() { return take(0); }
    static ItemStack maintenance() { return take(1); }
    static ItemStack input() { return take(2); }
    static ItemStack inputBus() { return take(3); }
    static ItemStack outputBus() { return take(4); }
    static ItemStack stock(int i) { return i>=5 ? take(i):null; }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            for (int i=0;i<=8;i++) if (i!=6 && take(i)==null) return false;
            return BartWorksRecipeMaps.bacterialVatRecipes!=null && energy(take(8))==3 && capacity(take(7))>0;
        } catch (LinkageError | RuntimeException absent) { return false; }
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
        return t>=3 && t<=ItemVoltageCore.MAX ? t:0;
    }
    private static int capacity(ItemStack s) {
        if (!stack(s) || s.stackSize!=1 || s.hasTagCompound()) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchOutput.class) return 0;
        return Math.max(0,((MTEHatchOutput)raw).getCapacity());
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return MachineProfile.gregTech() && m.length==5 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && m.tier()>=3 && energy(m.slots[8])==m.tier();
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    static boolean intake(TileGrandMachine m, FluidStack f) {
        if (!MachineProfile.gregTech() || !fluid(f)) return false;
        for (FluidStack stored:m.fluidIn)
            if (stored!=null && (!fluid(stored) || !stored.isFluidEqual(f))) return false;
        return true;
    }
    static boolean slot(int i,ItemStack s) {
        if (i<0 || i>=9 || !MachineProfile.gregTech()) return false;
        try {
            if (!stack(s)) return false;
            if (i<FEED) return BartWorksRecipeMaps.bacterialVatRecipes.containsInput(s);
            if (i==FEED) {
                if (s.stackSize!=1) return false;
                int n=0;
                for (GTRecipe r:BartWorksRecipeMaps.bacterialVatRecipes.getAllRecipes()) {
                    if (++n>MAX_ROWS) break;
                    if (r!=null && r.mEnabled && !r.mFakeRecipe && !r.mHidden && dish(r,s)) return true;
                }
                return false;
            }
            if (s.hasTagCompound()) return false;
            if (i==5) return s.isItemEqual(stock(5));
            if (i==6) return glass(s)>0;
            if (i==7) return capacity(s)>0;
            return energy(s)>0;
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    private static boolean dish(GTRecipe r,ItemStack s) {
        return r.mSpecialItems==null ? s==null : r.mSpecialItems instanceof ItemStack && stack(s) && s.stackSize==1
            && TileMachine.same((ItemStack)r.mSpecialItems,s);
    }
    @Override String[] pages() { return new String[]{BartWorksRecipeMaps.bacterialVatRecipes.unlocalizedName}; }
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s) { return slot(0,s) || slot(4,s); }
    @Override boolean takes(Fluid f) { return f!=null && BartWorksRecipeMaps.bacterialVatRecipes.containsInput(f); }
    @Override String note(TileSoloMachine t) {
        if (t.status==TileSoloMachine.SEEKING) return "Check rear radio hatch, owner, direction and required signal";
        if (t.status==TileSoloMachine.NO_MAGIC) return "Check the retained controller item and glass tier";
        if (t.job!=null && t.job.extra!=null) return "Primary fluid x"+t.job.extra.getInteger(SCALE);
        return "HV+ | Slot 5 stays | Leave room in the outlet";
    }

    /** How much of the fluid one batch may take: the pack's own limit, whatever the outlet holds. */
    static int multiplier(int fill,int cap,int ceiling) {
        if (cap<1 || fill<0 || fill>cap || ceiling<0 || ceiling>Integer.MAX_VALUE-1) return 0;
        // GregTech's vat wants its outlet kept half full by hand. This one always works at that best rate.
        return 1+ceiling;
    }
    private static boolean fluid(FluidStack f) {
        return f!=null && f.getFluid()!=null && f.amount>0 && f.tag==null;
    }
    private static int fill(TileGrandMachine m,FluidStack target,int cap) {
        int stored=0;
        for (FluidStack f:m.fluidOut) if (f!=null) {
            if (stored!=0 || !fluid(f) || f.amount>cap || !target.isFluidEqual(f)) return -1;
            stored=f.amount;
        }
        return stored;
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==5 && m.checkIn==0 && m.mode==0
            && m.yCoord>=1 && m.yCoord<=252 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,2);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        for (int cx=(x-2)>>4;cx<=((x+2)>>4);cx++) for (int cz=(z-2)>>4;cz<=((z+2)>>4);cz++)
            if (!w.blockExists(cx<<4,y,cz<<4) || !TeamScope.mayMine(m.owner,w,cx<<4,cz<<4)) return false;
        if (w.getTileEntity(m.xCoord,y,m.zCoord)!=m) return false;
        for (int a=x-1;a<=x+1;a++) for (int d=z-1;d<=z+1;d++)
            if (w.getBlock(a,y+1,d)!=Blocks.air || w.getBlock(a,y+2,d)!=Blocks.air) return false;
        return true;
    }

    private static boolean signal(TileGrandMachine m,GTRecipe r) {
        Sievert code=r.getMetadataOrDefault(GTRecipeConstants.SIEVERT,null);
        if (code==null || code.sievert==0 && !code.isExact) return true;
        if (code.sievert<0) return false;
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,2,5);
        int x=m.xCoord+c[0],y=m.yCoord+1,z=m.zCoord+c[2];
        if (!w.blockExists(x,y,z) || !TeamScope.mayMine(m.owner,w,x,z)) return false;
        Object te=w.getTileEntity(x,y,z);
        if (te==null) return code.sievert==0 && w.getBlock(x,y,z)==Blocks.air;
        if (!(te instanceof IGregTechTileEntity)) return false;
        IGregTechTileEntity gt=(IGregTechTileEntity)te;
        if (gt.isDead() || gt.getWorld()!=w || !m.owner.equals(gt.getOwnerUuid()) || !gt.isAllowedToWork()
            || gt.getFrontFacing()!=ForgeDirection.getOrientation(m.facing).getOpposite()
            || !(gt.getMetaTileEntity() instanceof MTERadioHatch)) return false;
        MTERadioHatch radio=(MTERadioHatch)gt.getMetaTileEntity();
        if (radio.getClass()!=MTERadioHatch.class || !radio.isValid() || radio.getBaseMetaTileEntity()!=gt) return false;
        int value=radio.getSievert();
        return code.isExact ? value==code.sievert : value>=code.sievert;
    }

    private static boolean valid(GTRecipe r) {
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt<=0 || r.mDuration<1 || r.mDuration>1000000
            || r.mNeedsEmptyOutput || r.mSpecialItems!=null && !(r.mSpecialItems instanceof ItemStack)
            || r.mInputs==null || r.mInputs.length>6 || r.mOutputs==null || r.mOutputs.length>2
            || r.mFluidInputs==null || r.mFluidInputs.length!=1 || !fluid(r.mFluidInputs[0]) || r.getFluidInputChance(0)!=10000
            || r.mFluidOutputs==null || r.mFluidOutputs.length!=1 || !fluid(r.mFluidOutputs[0])) return false;
        for (int i=0;i<r.mInputs.length;i++) {
            ItemStack s=r.mInputs[i];
            if (s==null || s.getItem()==null || s.stackSize<0 || s.stackSize>64
                || s.stackSize>0 && r.getInputChance(i)!=10000) return false;
        }
        for (int i=0;i<r.mOutputs.length;i++) if (!stack(r.mOutputs[i]) || r.getOutputChance(i)<1 || r.getOutputChance(i)>10000) return false;
        return r.getFluidOutputChance(0)>0 && r.getFluidOutputChance(0)<=10000;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        final UUID owner;
        final ItemStack[] fittings=new ItemStack[4];
        final int cap,tier;
        int looked=-20;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,GTRecipe r,int max) {
            job=j; row=r; owner=m.owner; cap=max; tier=m.tier();
            for (int i=0;i<4;i++) fittings[i]=m.slots[i+5].copy();
        }
    }
    private static boolean hardware(TileGrandMachine m, Active active) {
        ItemStack core=m.slots[TileSoloMachine.CORE];
        if (!local(m) || !m.allowed() || m.own==null || m.overclock<0 || m.overclock>3 || !(m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap()) || !ItemVoltageCore.is(core) || !stack(core)
            || core.hasTagCompound() || core.stackSize!=1 || m.tier()<3 || m.tier()>ItemVoltageCore.MAX
            || m.volts()!=ItemVoltageCore.volts(m.tier()) || !chamber(m)) return false;
        for (int i=0;i<4;i++) {
            ItemStack s=m.slots[5+i];
            if (!stack(s) || s.hasTagCompound() || s.stackSize!=COUNTS[i]
                || active!=null && !s.isItemEqual(active.fittings[i])) return false;
        }
        if (active!=null) return active.owner.equals(m.owner) && active.tier==m.tier();
        return m.slots[5].isItemEqual(stock(5)) && glass(m.slots[6])>0 && capacity(m.slots[7])>0 && energy(m.slots[8])==m.tier();
    }
    private static boolean access(TileGrandMachine m, GTRecipe r,boolean fresh) {
        if (!r.mEnabled || r.mFakeRecipe || r.mHidden || !dish(r,m.slots[4]) || m.volts()<r.mEUt) return false;
        if (fresh && glass(m.slots[6])<r.getMetadataOrDefault(GTRecipeConstants.GLASS,0)) {
            m.why=TileSoloMachine.BETTER_CORE;return false;
        }
        int deny=SoloRecipes.refuses(m,r);
        if (deny!=0) { m.why=deny;return false; }
        if (!signal(m,r)) { m.why=TileSoloMachine.SEEKING;return false; }
        return true;
    }

    private static NBTTagCompound proof(TileGrandMachine m,GTRecipe r,int cap,int at,int scale,int cleanliness) {
        NBTTagCompound e=new NBTTagCompound();
        e.setInteger(FILL,at); e.setInteger(CAP,cap); e.setInteger(SCALE,scale);
        e.setString(OWNER,m.owner.toString());e.setInteger("Tier",m.tier());e.setInteger("Clean",cleanliness);
        e.setTag("Parts",TileMachine.stacks(r.mInputs));
        e.setTag("Hardware",TileMachine.stacks(java.util.Arrays.copyOfRange(m.slots,5,9)));
        e.setTag("Fluid",r.mFluidInputs[0].writeToNBT(new NBTTagCompound()));
        if (r.mSpecialItems!=null) e.setTag("Focus",((ItemStack)r.mSpecialItems).writeToNBT(new NBTTagCompound()));
        e.setInteger("Glass",r.getMetadataOrDefault(GTRecipeConstants.GLASS,0));
        Sievert rule=r.getMetadataOrDefault(GTRecipeConstants.SIEVERT,null);
        if (rule!=null) { e.setInteger("Signal",rule.sievert);e.setBoolean("Exact",rule.isExact); }
        return e;
    }
    private static TileRecipeMachine.Job quote(TileGrandMachine m,GTRecipe r,int scale,int clean) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=1;
        j.out=new ItemStack[r.mOutputs.length]; j.chance=new int[j.out.length];
        for (int i=0;i<j.out.length;i++) {
            j.out[i]=r.mOutputs[i].copy();
            j.chance[i]=(int)((long)r.getOutputChance(i)*clean/10000);
        }
        j.fluid=new FluidStack[]{r.mFluidOutputs[0].copy()};
        j.fluid[0].amount=Math.multiplyExact(j.fluid[0].amount,scale);
        j.fluidChance=new int[]{r.getFluidOutputChance(0)};
        m.planAt(j,r.mEUt,1,r.mDuration,m.volts(),m.power(),m.time());
        TileSoloMachine.wholeBatch(j);
        return j;
    }
    private static boolean unchanged(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j,int cap) {
        NBTTagCompound e=j.extra;
        int times=e.getInteger(SCALE), at=e.getInteger(FILL), cleanliness=e.getInteger("Clean");
        if (!valid(r) || times<=0 || times>multiplier(at,cap,Configuration.Multiblocks.bioVatMaxParallelBonus)
            || (long)times*r.mFluidInputs[0].amount>m.fluidCap() || (long)times*r.mFluidOutputs[0].amount>cap-at
            || cleanliness<1 || cleanliness>10000 || !e.equals(proof(m,r,cap,at,times,cleanliness))) return false;
        TileRecipeMachine.Job q=quote(m,r,times,cleanliness);
        if (j.eut!=q.eut || j.power!=q.power || j.total!=q.total || j.out.length!=q.out.length
            || !java.util.Arrays.equals(j.chance,q.chance) || !java.util.Arrays.equals(j.fluidChance,q.fluidChance)
            || !j.fluid[0].isFluidEqual(q.fluid[0]) || j.fluid[0].amount!=q.fluid[0].amount) return false;
        for (int i=0;i<j.out.length;i++) if (!stack(j.out[i]) || !TileMachine.same(j.out[i],q.out[i])
            || j.out[i].stackSize!=q.out[i].stackSize) return false;
        return true;
    }
    private static GTRecipe restore(TileGrandMachine m, TileRecipeMachine.Job j,int cap) {
        int n=0;
        for (GTRecipe r:BartWorksRecipeMaps.bacterialVatRecipes.getAllRecipes()) {
            if (++n>MAX_ROWS) break;
            if (valid(r) && dish(r,m.slots[4]) && j.fluid[0].isFluidEqual(r.mFluidOutputs[0]) && unchanged(m,r,j,cap)) return r;
        }
        return null;
    }

    /** Cache only the matched registry row and four hardware prototypes. Check the real hatch on every payment. */
    static boolean ready(TileGrandMachine m) {
        m.why=TileRecipeMachine.STOPPED;
        try {
            TileRecipeMachine.Job j=m.job;
            if (j==null || j.extra==null || j.parallel!=1 || j.made!=0 || j.fluid==null || j.fluid.length!=1
                || !fluid(j.fluid[0]) || j.out==null || j.out.length>2 || m.holding || !(j.done>=0 && j.done<j.total)
                || !(j.bonus>=0 && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6)) return false;
            Active active=m.live instanceof Active ? (Active)m.live:null;
            boolean load=active==null || active.job!=j;
            // The chamber, the claim, the fittings and the radiation: once a second, and before the batch is delivered.
            boolean look=load || m.changed || m.clock<active.looked || m.clock-active.looked>=20 || j.total-j.done<=10;
            if (!(look ? hardware(m,load?null:active) : m.allowed()) || m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4)
                || m.own.getLong(LAST)>=m.getWorldObj().getTotalWorldTime())) return false;
            if (load) {
                int cap=Math.min(capacity(m.slots[7]),m.fluidCap());
                GTRecipe restored=restore(m,j,cap);
                if (restored==null || !access(m,restored,true)) return false;
                m.live=active=new Active(m,j,restored,cap);
            }
            if (look) {
                active.looked=m.clock-20;
                if (!access(m,active.row,false)) return false;
                active.looked=m.clock;
            }
            boolean end=j.total-j.done<=10;
            if (end && !unchanged(m,active.row,j,active.cap)) return false;
            int held=fill(m,j.fluid[0],active.cap);
            if (held<0 || j.fluid[0].amount>active.cap-held
                || (load || end || m.changed || m.status==TileRecipeMachine.FULL) && !m.fits(j.out,j.fluid,1)) {
                m.why=TileRecipeMachine.FULL;return false;
            }
            m.why=0;m.changed=false;
            return true;
        } catch (RuntimeException | LinkageError absent) { m.why=TileRecipeMachine.STOPPED;return false; }
    }
    static int boost(TileGrandMachine m) {
        int lvl=Math.min(m.overclock,Math.max(0,(int)Math.ceil(m.job.total-m.job.done)-1));
        return lvl>0 && m.charge>=m.drain(lvl)+(m.eu>=m.job.power?0:m.job.power/TileSoloMachine.EU_PER_CHARGE)?lvl:0;
    }
    static void paid(TileGrandMachine m) { m.own.setLong(LAST,m.getWorldObj().getTotalWorldTime()); }

    private TileRecipeMachine.Job begin(TileGrandMachine m) {
        if (m.job!=null || m.holding || !local(m) || m.own==null || m.circuit<0 || m.circuit>24) return null;
        if (m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4) || m.own.getLong(LAST)>m.getWorldObj().getTotalWorldTime())) return null;
        if (m.own.hasKey(LAST,4) && m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()) {m.changed=true;return null;}
        int source=-1;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack f=m.fluidIn[i];
            if (f==null) continue;
            if (source>=0 || !fluid(f) || f.amount>m.fluidCap()) return null;
            for (FluidStack target:m.fluidOut) if (target==f) return null;
            source=i;
        }
        if (source<0) return null;
        if (!hardware(m,null)) {m.why=TileSoloMachine.LACKS;return null;}
        ItemStack[] before=new ItemStack[9];
        for(int i=0;i<before.length;i++) if(m.slots[i]!=null) before[i]=m.slots[i].copy();
        UUID owner=m.owner;
        int circuit=m.circuit, grade=m.tier();
        ItemStack[] all=new ItemStack[FEED+1];
        int[] index=new int[FEED];
        int n=0;
        for (int i=0;i<FEED;i++) {
            ItemStack s=m.slots[i];
            if (s==null) continue;
            for (int k=0;k<m.slots.length;k++) if (k!=i && s==m.slots[k]) return null;
            if (!stack(s) || !m.passes(s)) return null;
            index[n]=i;all[n++]=s.copy();
        }
        if (m.circuit!=0) all[n]=SteamRecipes.circuit(m.circuit);
        ItemStack[] in=java.util.Arrays.copyOf(all,n+(m.circuit!=0?1:0));
        int ghost=m.circuit==0?0:in[n].stackSize;
        FluidStack[] fl={m.fluidIn[source].copy()};
        ItemStack focus=m.slots[FEED];
        GTRecipe r=BartWorksRecipeMaps.bacterialVatRecipes.findRecipeQuery().items(in).fluids(fl)
            .specialSlot(focus==null?null:focus.copy()).voltage(m.volts()).find();
        if (!valid(r) || !dish(r,focus) || !r.mFluidInputs[0].isFluidEqual(fl[0])) { m.why=TileSoloMachine.LACKS;return null; }
        if (!access(m,r,true)) return null;
        int cap=Math.min(capacity(m.slots[7]),m.fluidCap());
        int at=fill(m,r.mFluidOutputs[0],cap);
        if (at<0 || cap-at<r.mFluidOutputs[0].amount) { m.why=TileRecipeMachine.FULL;return null; }
        int times=Math.min(multiplier(at,cap,Configuration.Multiblocks.bioVatMaxParallelBonus),
            Math.min(fl[0].amount/r.mFluidInputs[0].amount,(cap-at)/r.mFluidOutputs[0].amount));
        if (times<=0) return null;
        int clean=SoloRecipes.clean(m,r);
        if (clean<1 || clean>10000) return null;
        TileRecipeMachine.Job j=quote(m,r,times,clean);
        if (!m.fits(j.out,j.fluid,1)) {m.why=TileRecipeMachine.FULL;return null;}
        if (!(j.total>=1 && j.power>0 && j.power<=m.volts())) return null;
        if (m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE) {m.why=TileRecipeMachine.NO_POWER;return null;}
        int amount=times*r.mFluidInputs[0].amount, remaining=fl[0].amount-amount;
        GTRecipe q=r.copy();
        if (q==r || q.mFluidInputs[0]==r.mFluidInputs[0] || q.mFluidOutputs[0]==r.mFluidOutputs[0]) return null;
        q.mFluidInputs[0].amount=amount;
        q.mFluidOutputs[0].amount=j.fluid[0].amount;
        if (!(q.maxParallelCalculatedByInputs(1,fl,in)>=1)) return null;
        // GT consumes only trial copies. A controller circuit must be a selector, never a free ingredient.
        q.consumeInput(1,fl,in);
        if ((fl[0]==null?0:fl[0].amount)!=remaining || m.circuit!=0 && (in[n]==null || in[n].stackSize!=ghost)) return null;
        for (int i=0;i<n;i++) {
            ItemStack old=m.slots[index[i]],left=in[i];
            if (old==null || left!=null && (left.stackSize<0 || left.stackSize>old.stackSize || !TileMachine.same(old,left))) return null;
        }
        if (m.fluidIn[source]==null || m.fluidIn[source].amount!=remaining+amount || !access(m,r,true)
            || !hardware(m,null) || !m.fits(j.out,j.fluid,1) || at!=fill(m,r.mFluidOutputs[0],cap)) return null;
        for(int i=0;i<before.length;i++) {
            ItemStack s=before[i], actual=m.slots[i];
            if(s==null ? actual!=null : actual==null || s.stackSize!=actual.stackSize || !TileMachine.same(s,actual)) return null;
        }
        if(!owner.equals(m.owner) || m.tier()!=grade || m.circuit!=circuit || !m.fluidIn[source].isFluidEqual(r.mFluidInputs[0])
            || m.job!=null || m.eu<j.power && m.charge<j.power/TileSoloMachine.EU_PER_CHARGE) return null;
        j.extra=proof(m,r,cap,at,times,clean);
        Active a=new Active(m,j,r,cap);
        for (int i=0;i<n;i++) m.slots[index[i]]=in[i]!=null && in[i].stackSize>0?in[i]:null;
        m.fluidIn[source]=remaining>0?fl[0]:null;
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
