package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GlassTier;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** Bloom Basin. Native pond tiers in an open, read-only well. One load, one optional compost dose. */
final class PondWork extends GrandWork {
    private static final String ROW="PondRow91", TIER="PondTier91", LAST="PondAt91", OWNER="PondOwner91";
    private static final UUID NONE=new UUID(0,0);
    private static final FluidStack[] DRY=new FluidStack[0];
    private static final int[] STOCK={24,5,6,64,1};

    private static boolean clean(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64
            && s.stackSize<=s.getMaxStackSize() && !s.hasTagCompound();
    }
    private static ItemStack block(Casings type) {
        return new ItemStack(type.getBlock(),1,type.getBlockMeta());
    }
    private static ItemStack take(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch(i) {
                case 0: s=ItemList.AlgaeFarm.get(1L);break;
                case 1: s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2: s=ItemList.Hatch_Input_Bus_MV.get(1L);break;
                case 3: s=ItemList.Hatch_Output_Bus_MV.get(1L);break;
                case 4: s=block(Casings.AlgaeCasing);break;
                case 5: s=block(Casings.FilterMachineCasing);break;
                case 6: s=GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.StainlessSteel,1L);break;
                case 7: s=GregtechItemList.Compost.hasBeenSet()?GregtechItemList.Compost.get(1L):null;break;
                case 8: s=ItemList.Hatch_Energy_MV.get(1L);break;
                default: return null;
            }
            return clean(s) && s.stackSize==1 ? s:null;
        } catch (RuntimeException | LinkageError absent) { return null; }
    }
    static ItemStack donor() { return take(0); }
    static ItemStack maintenance() { return take(1); }
    static ItemStack input() { return take(2); }
    static ItemStack output() { return take(3); }
    static ItemStack stock(int i) { return (i>=4 && i<=6) || i==8 ? take(i):null; }
    static ItemStack compost() { return take(7); }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor();
            if (d==null || d.getItemDamage()!=15545 || RecipeMaps.algaePondRecipes==null) return false;
            for (int i=1;i<=8;i++) if (take(i)==null) return false;
            return energy(take(8))==2;
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private static int glass(ItemStack s) {
        Block b=Block.getBlockFromItem(s.getItem());
        Integer t=b==null?null:GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return t==null || t<2 ? 0:t;
    }
    private static int energy(ItemStack s) {
        if (!clean(s) || s.stackSize!=1) return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchEnergy.class) return 0;
        int tier=((MTEHatchEnergy)raw).mTier;
        return tier>=2 && tier<=ItemVoltageCore.MAX ? tier:0;
    }
    static boolean slot(int i,ItemStack s) {
        if (i<0 || i>=9 || !MachineProfile.gregTech()) return false;
        try {
            if (!clean(s)) return false;
            if (i==8) return energy(s)>0;
            if (i==7) return glass(s)>0;
            ItemStack ref=i<4 ? compost():stock(i);
            return ref!=null && s.isItemEqual(ref);
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    static boolean supply(TileGrandMachine m,long v) {
        try {
            return MachineProfile.gregTech() && m.length==5 && m.checkIn==0 && !m.isInvalid() && !m.unloaded
                && v>0 && v<=m.volts() && m.tier()>=2 && energy(m.slots[8])==m.tier();
        } catch (RuntimeException | LinkageError invalid) { return false; }
    }
    @Override String[] pages() { return new String[]{RecipeMaps.algaePondRecipes.unlocalizedName}; }
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s) { return slot(0,s); }
    @Override String note(TileSoloMachine m) {
        if (m.tier()<2) return "Fit MV+ core, matching energy hatch and rated glass";
        return m.status==TileSoloMachine.NO_WATER?"Fill both inner layers with 18 still water sources"
            :"1 to 4: "+SoloGreg.Algae.compostFor(m.tier())+" compost per richer crop. No circuit.";
    }

    private final ItemStack[] hardware={stock(4),stock(5),stock(6)};
    private final ItemStack food=compost();

    private static final class State {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        final int tier;
        final UUID owner;
        final ItemStack[] hardware=new ItemStack[5];
        int looked=-20;
        State(TileGrandMachine m, TileRecipeMachine.Job j,GTRecipe r) {
            job=j;
            row=r;
            tier=m.tier();
            owner=m.owner;
            for (int i=0;i<5;i++) hardware[i]=m.slots[4+i].copy();
        }
    }

    private static boolean funded(TileGrandMachine m,double bill) {
        return m.eu>=bill || m.charge>=bill/TileSoloMachine.EU_PER_CHARGE;
    }

    /** Dot cells never become parts. Only source water qualifies. Do not place or drain a world block. */
    static boolean water(TileGrandMachine m) {
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.yCoord<1 || m.yCoord>253 || m.facing<2 || m.facing>5 || m.owner==null) return false;
        int[] c=Shape.offset(m.facing,0,1,2);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        for (int cx=(x-2)>>4;cx<=((x+2)>>4);cx++) for (int cz=(z-2)>>4;cz<=((z+2)>>4);cz++)
            if (!w.blockExists(cx<<4,y,cz<<4) || !TeamScope.mayMine(m.owner,w,cx<<4,cz<<4)) return false;
        if (w.getTileEntity(m.xCoord,y,m.zCoord)!=m) return false;
        for (int a=-1;a<=1;a++) for (int d=-1;d<=1;d++) for (int h=1;h<=2;h++) {
            if (w.getBlock(x+a,y+h,z+d)!=Blocks.water || w.getBlockMetadata(x+a,y+h,z+d)!=0) return false;
        }
        return true;
    }

    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==5 && m.checkIn==0 && m.mode==0
            && m.redstone>=0 && m.redstone<=2 && (m.redstone==0 || w.checkChunksExist(
                m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }

    private int requirements(TileGrandMachine m,State state) {
        ItemStack core=m.slots[TileSoloMachine.CORE];
        if (!local(m) || !m.allowed() || m.own==null || m.overclock<0 || m.overclock>3
            || !(m.eu>=0 && m.eu<=m.euCap() && m.charge>=0 && m.charge<=m.chargeCap())) return TileRecipeMachine.STOPPED;
        int tier=m.tier();
        if (!clean(core) || core.stackSize!=1 || !ItemVoltageCore.is(core) || tier<2 || tier>ItemVoltageCore.MAX
            || m.volts()!=ItemVoltageCore.volts(tier)) return TileSoloMachine.BETTER_CORE;
        for (int i=0;i<5;i++) {
            ItemStack s=m.slots[4+i];
            if (!clean(s) || s.stackSize!=STOCK[i]) return TileSoloMachine.LACKS;
            if (state!=null) {
                if (!s.isItemEqual(state.hardware[i])) return TileSoloMachine.LACKS;
            } else if (i<3 && !s.isItemEqual(hardware[i])) return TileSoloMachine.LACKS;
        }
        if (state==null && (glass(m.slots[7])<tier || energy(m.slots[8])!=tier)) return TileSoloMachine.BETTER_CORE;
        return water(m)?0:TileSoloMachine.NO_WATER;
    }

    private static GTRecipe row(int target) {
        GTRecipe found=null;
        int n=0;
        for (GTRecipe r:RecipeMaps.algaePondRecipes.getAllRecipes()) {
            if (++n>64 || r==null) return null;
            if (r.mSpecialValue!=target) continue;
            if (found!=null) return null;
            found=r;
        }
        if (found==null || !found.mEnabled || found.mFakeRecipe || found.mHidden || found.mDuration<1 || found.mDuration>2000
            || found.mEUt!=0 || found.mSpecialItems!=null || found.mInputs!=null && found.mInputs.length!=0
            || found.mFluidInputs!=null && found.mFluidInputs.length!=0 || found.mFluidOutputs!=null && found.mFluidOutputs.length!=0
            || found.mOutputs==null || found.mOutputs.length==0 || found.mOutputs.length>15) return null;
        for (int i=0;i<found.mOutputs.length;i++) if (!clean(found.mOutputs[i])
            || found.getOutputChance(i)<=0 || found.getOutputChance(i)>10000) return null;
        return found;
    }
    private static int voltage(int tier) { return (int)(ItemVoltageCore.volts(tier)*9L/10L); }
    private static double ticks(TileGrandMachine m,GTRecipe row) { return Math.max(1,Math.ceil(row.mDuration*m.time())); }
    private static double rate(TileGrandMachine m,int tier) { return Math.ceil(voltage(tier)*m.power()); }

    private TileRecipeMachine.Job begin(TileGrandMachine m) {
        if (m.job!=null || m.holding) return null;
        if (!local(m) || m.own==null || m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4)
            || m.own.getLong(LAST)>m.getWorldObj().getTotalWorldTime())) { m.why=TileRecipeMachine.STOPPED;return null; }
        if (m.own.hasKey(LAST,4) && m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()) {
            // finish() can call next() in this same tick. Do not reserve the following dose yet.
            m.changed=true;
            return null;
        }
        m.why=requirements(m,null);
        if (m.why!=0) return null;
        int tier=m.tier(), need=SoloGreg.Algae.compostFor(tier), count=0;
        for (int i=0;i<4;i++) {
            ItemStack s=m.slots[i];
            if (s==null) continue;
            if (!clean(s) || !m.passes(s) || !s.isItemEqual(food)) { m.why=TileSoloMachine.LACKS; return null; }
            for (int k=0;k<m.slots.length;k++) if (i!=k && m.slots[k]==s) { m.why=TileRecipeMachine.STOPPED;return null; }
            count+=s.stackSize;
        }
        boolean rich=count>=need;
        int target=rich ? tier+1:tier;
        GTRecipe row=row(target);
        if (row==null) { m.why=TileSoloMachine.LACKS;return null; }
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=1;
        j.eut=voltage(tier);
        j.total=ticks(m,row);
        j.power=rate(m,tier);
        if (!(j.power>=1 && j.power<=j.eut) || !funded(m,j.power)) { m.why=TileRecipeMachine.NO_POWER;return null; }
        j.out=new ItemStack[row.mOutputs.length];
        j.chance=new int[j.out.length];
        j.fluid=DRY;
        j.fluidChance=new int[0];
        for (int i=0;i<j.out.length;i++) {
            j.out[i]=row.mOutputs[i].copy();
            j.chance[i]=row.getOutputChance(i);
        }
        if (!m.fits(j.out,DRY,1)) { m.why=TileRecipeMachine.FULL;return null; }
        j.extra=new NBTTagCompound();
        j.extra.setInteger(ROW,target);
        j.extra.setInteger(TIER,tier);
        j.extra.setString(OWNER,m.owner.toString());
        State state=new State(m,j,row);
        if (rich) for (int i=0;i<4 && need>0;i++) {
            ItemStack s=m.slots[i];
            if (s==null) continue;
            int n=Math.min(need,s.stackSize);
            need-=n;
            s.stackSize-=n;
            if (s.stackSize==0) m.slots[i]=null;
        }
        m.live=state;
        m.saveSoon();
        return j;
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine) || !MachineProfile.gregTech()) return null;
        try { return begin((TileGrandMachine)tile); }
        catch (RuntimeException | LinkageError vanished) { tile.why=TileRecipeMachine.STOPPED;return null; }
    }

    private static boolean matches(TileGrandMachine m,GTRecipe r,TileRecipeMachine.Job j) {
        if (r==null || r.mOutputs==null || j.out==null || j.chance==null || j.out.length!=r.mOutputs.length
            || j.chance.length!=j.out.length || !r.mEnabled || r.mFakeRecipe || r.mHidden
            || j.total!=ticks(m,r) || j.eut!=voltage(m.tier()) || j.power!=rate(m,m.tier())) return false;
        for (int i=0;i<j.out.length;i++) if (!clean(j.out[i]) || !clean(r.mOutputs[i])
            || !j.out[i].isItemEqual(r.mOutputs[i]) || j.out[i].stackSize!=r.mOutputs[i].stackSize
            || j.chance[i]!=r.getOutputChance(i)) return false;
        return true;
    }
    static boolean ready(TileGrandMachine m) {
        m.why=TileRecipeMachine.STOPPED;
        try {
            TileRecipeMachine.Job j=m.job;
            if (!local(m) || j==null || j.extra==null || m.own==null || j.made!=0 || j.parallel!=1 || m.holding
                || j.fluid==null || j.fluid.length!=0 || j.fluidChance==null || j.fluidChance.length!=0
                || !(j.done>=0 && j.done<j.total) || !(j.bonus>=0 && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6)
                || j.extra.getInteger(TIER)!=m.tier() || !j.extra.hasKey(ROW,3)
                || m.own.hasKey(LAST) && (!m.own.hasKey(LAST,4) || m.own.getLong(LAST)>=m.getWorldObj().getTotalWorldTime())) return false;
            int target=j.extra.getInteger(ROW);
            if (target<m.tier() || target>m.tier()+1) return false;
            State s=m.live instanceof State ? (State)m.live:null;
            boolean restore=s==null || s.job!=j;
            SoloWork w=GrandWork.of(GrandKind.ALGAE_POND);
            if (!(w instanceof PondWork)) return false;
            GTRecipe restored=restore ? row(target):null;
            if (restore) {
                if (!j.extra.getString(OWNER).equals(m.owner.toString()) || !matches(m,restored,j)) return false;
            } else if (!s.owner.equals(m.owner) || s.tier!=m.tier() || s.row.mSpecialValue!=target
                || !s.row.mEnabled || s.row.mHidden || s.row.mFakeRecipe) return false;
            // The water, the claim and the fittings: once a second, and before the crop is delivered.
            if (restore || m.changed || m.clock<s.looked || m.clock-s.looked>=20 || j.total-j.done<=10) {
                m.why=((PondWork)w).requirements(m,restore ? null:s);
                if (m.why!=0) { if (!restore) s.looked=m.clock-20; return false; }
                if (!restore) s.looked=m.clock;
            } else {
                if (!m.allowed()) return false;
                m.why=0;
            }
            if (restore) m.live=s=new State(m,j,restored);
            if (j.total-j.done<=10 && !matches(m,s.row,j)) { m.why=TileRecipeMachine.STOPPED;return false; }
            if ((restore || m.changed || m.status==TileRecipeMachine.FULL || j.total-j.done<=10)
                && !m.fits(j.out,DRY,1)) { m.why=TileRecipeMachine.FULL;return false; }
            m.changed=false;
            return true;
        } catch(RuntimeException | LinkageError missing) { m.why=TileRecipeMachine.STOPPED;return false; }
    }
    static int boost(TileGrandMachine m) {
        int lvl=Math.min(m.overclock,Math.max(0,(int)Math.ceil(m.job.total-m.job.done)-1));
        return lvl>0 && m.charge>=m.drain(lvl)+(m.eu>=m.job.power?0:m.job.power/TileSoloMachine.EU_PER_CHARGE)?lvl:0;
    }
    static void paid(TileGrandMachine m) {
        World w=m.getWorldObj();
        m.own.setLong(LAST,w.getTotalWorldTime());
        if (!GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondMultiAlgaePond<=0) return;
        PowerLedger ledger=m.ledger();
        if (++ledger.exhaust<20) return;
        ledger.exhaust=0;
        Pollution.addPollution(w,m.xCoord>>4,m.zCoord>>4,PollutionConfig.pollutionPerSecondMultiAlgaePond);
    }
}
