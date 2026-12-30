package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import bartworks.common.loaders.ItemRegistry;
import bwcrossmod.galacticgreg.MTEVoidMiners;
import bwcrossmod.galacticgreg.VoidMinerUtility;
import bwcrossmod.galacticgreg.VoidMinerUtility.DropMap;
import galacticgreg.api.ModDimensionDef;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import net.minecraftforge.fluids.Fluid;

/** Astral Vein Loom. The first Mk's real weighted table, dimension and gas. No mining or world edits. */
final class VoidWork extends GrandWork {
    private static final String LAST="VeinAt96", OWNER="VeinOwner96", KEY="VeinGas96";
    private static final UUID NONE=new UUID(0,0);
    private static final int[] COUNTS={15,42,6,6,1};
    private static final int FEED=4;
    private static final FluidStack[] DRY=new FluidStack[0];

    private static boolean stack(ItemStack s) {
        return s!=null && s.getItem()!=null && s.stackSize>=1 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    private static ItemStack casing(Casings c){return new ItemStack(c.getBlock(),1,c.getBlockMeta());}
    private static ItemStack take(int i) {
        if(!MachineProfile.gregTech())return null;
        try {
            ItemStack s;
            switch(i) {
                case 0:s=ItemRegistry.voidminer[0].copy();break;
                case 1:s=ItemList.Hatch_Maintenance.get(1L);break;
                case 2:s=ItemList.Hatch_Input_Bus_LuV.get(1L);break;
                case 3:s=ItemList.Hatch_Output_Bus_LuV.get(1L);break;
                case 4:s=casing(Casings.MiningOsmiridiumCasing);break;
                case 5:s=GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.Osmiridium,1L);break;
                case 6:s=casing(Casings.BoltedOsmiridiumCasing);break;
                case 7:s=casing(Casings.ReboltedOsmiridiumCasing);break;
                case 8:s=ItemList.Hatch_Energy_LuV.get(1L);break;
                case 9:s=ItemList.Hatch_Input_LuV.get(1L);break;
                default:return null;
            }
            if(!stack(s) || s.hasTagCompound() || s.stackSize!=1)return null;
            if(i==0 && (s.getItemDamage()!=12741 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEVoidMiners.VMLUV)))return null;
            if(i==8 && (!(ItemMachines.getMetaTileEntity(s) instanceof MTEHatchEnergy)
                || ((MTEHatchEnergy)ItemMachines.getMetaTileEntity(s)).mTier!=6))return null;
            return s;
        }catch(RuntimeException | LinkageError absent){return null;}
    }
    static ItemStack donor(){return take(0);}
    static ItemStack maintenance(){return take(1);}
    static ItemStack inputBus(){return take(2);}
    static ItemStack outputBus(){return take(3);}
    static ItemStack input(){return take(9);}
    static ItemStack stock(int i){return i>=4 && i<=8?take(i):null;}
    static boolean available() {
        if(!MachineProfile.gregTech())return false;
        try {
            for(int i=0;i<10;i++)if(take(i)==null)return false;
            return RecipeMaps.voidMinerRecipes!=null && GTValues.VP[6]==30720L
                && VoidMinerUtility.NOBLE_GASSES.length==4 && VoidMinerUtility.NOBLE_GASSES_MULTIPLIER.length==4;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    static boolean slot(int i,ItemStack s) {
        if(i<0 || i>=9 || !MachineProfile.gregTech() || !stack(s))return false;
        try {
            if(i<FEED)return GTUtility.isOre(s);
            return !s.hasTagCompound() && s.isItemEqual(stock(i));
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    static boolean supply(TileGrandMachine m,long v) {
        return MachineProfile.gregTech() && m.length==7 && !m.unloaded && !m.isInvalid() && m.checkIn==0
            && v>0 && v<=ItemVoltageCore.volts(6) && m.tier()>=6 && m.tier()<=ItemVoltageCore.MAX
            && slot(8,m.slots[8]) && m.slots[8].stackSize==1;
    }
    private static int index(Fluid f) {
        if(f==null)return -1;
        for(int i=0;i<4;i++){
            FluidStack gas=VoidMinerUtility.NOBLE_GASSES[i];
            if(gas!=null && gas.getFluid()==f && gas.tag==null)return i;
        }
        return -1;
    }
    static boolean intake(TileGrandMachine m,FluidStack f) {
        if(!MachineProfile.gregTech() || f==null || f.amount<1 || f.tag!=null)return false;
        try {
            if(index(f.getFluid())<0)return false;
            for(FluidStack held:m.fluidIn)if(held!=null && !held.isFluidEqual(f))return false;
            return true;
        }catch(RuntimeException | LinkageError absent){return false;}
    }
    static int draws(int mode){return mode<2?1:16;}
    @Override String[] pages(){return new String[]{RecipeMaps.voidMinerRecipes.unlocalizedName};}
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s){return slot(0,s);}
    @Override boolean takes(Fluid f){return index(f)>=0;}
    @Override String note(TileSoloMachine t){
        if(t.status==TileSoloMachine.LACKS)return "Check the 5 Osmiridium and power fittings";
        if(t.status==TileSoloMachine.SEEKING)return "No allowed ore table for this dimension";
        if(t.job!=null && t.job.extra!=null)return "LuV | "+draws(t.mode)+" draws | yield x"+t.job.extra.getInteger("Yield");
        return "Mk I | 1-4 ore samples | gas optional | clear one output slot";
    }
    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==7 && m.checkIn==0 && m.mode>=0 && m.mode<4
            && m.yCoord>=1 && m.yCoord<=247 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean chamber(TileGrandMachine m) {
        World w=m.getWorldObj();
        int[] c=Shape.offset(m.facing,0,1,3);
        int x=m.xCoord+c[0],z=m.zCoord+c[2],y=m.yCoord;
        for (int cx=(x-3)>>4;cx<=((x+3)>>4);cx++) for (int cz=(z-3)>>4;cz<=((z+3)>>4);cz++)
            if (!w.blockExists(cx<<4,y,cz<<4) || !TeamScope.mayMine(m.owner,w,cx<<4,cz<<4)) return false;
        return w.getTileEntity(m.xCoord,y,m.zCoord)==m;
    }
    private static boolean basic(TileGrandMachine m) {
        ItemStack c=m.slots[TileSoloMachine.CORE];
        return local(m) && m.allowed() && m.own!=null && m.overclock>=0 && m.overclock<4 && m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap() && stack(c) && c.stackSize==1 && !c.hasTagCompound() && ItemVoltageCore.is(c)
            && m.tier()>=6 && m.tier()<=ItemVoltageCore.MAX && m.carry>=0 && m.carry<=4
            && (!m.own.hasKey(LAST) || m.own.hasKey(LAST,4) && m.own.getLong(LAST)<m.getWorldObj().getTotalWorldTime());
    }
    private static boolean fittings(TileGrandMachine m) {
        for(int i=0;i<9;i++) {
            ItemStack s=m.slots[i];
            if(i<FEED && s==null)continue;
            if(!slot(i,s) || (i<FEED?!m.passes(s):s.stackSize!=COUNTS[i-FEED]))return false;
            for(int k=0;k<m.slots.length;k++)if(i!=k && m.slots[k]==s)return false;
        }
        return true;
    }
    private static boolean space(TileGrandMachine m) {
        if(m.holding)return false;
        for(ItemStack s:m.held)if(s!=null)return false;
        for(int i=9;i<9+TileRecipeMachine.OUT;i++)if(m.slots[i]==null)return true;
        return false;
    }
    private static boolean admit(TileGrandMachine m,ItemStack ore) {
        boolean any=false;
        for(int i=0;i<FEED;i++)if(m.slots[i]!=null){
            any=true;
            if(GTUtility.areStacksEqual(m.slots[i],ore))return (m.mode&1)==0;
        }
        return !any || (m.mode&1)!=0;
    }

    /** GT initializes this shared distribution once, as on its own controller's first tick. */
    private static final class Table {
        final ModDimensionDef def;
        final String name;
        final int dim;
        final DropMap base,extra,rolls;
        Table(World w,ModDimensionDef d) {
            def=d;dim=w.provider.dimensionId;name=d.getDimensionName();
            base=VoidMinerUtility.dropMapsByDimName.get(name);
            extra=VoidMinerUtility.extraDropsByDimName.get(name);
            rolls=base==null?new DropMap():base;
            rolls.isDistributionCached(extra);
        }
        boolean current(World w) {
            return w.provider.dimensionId==dim && def==DimensionDef.getDefForWorld(w) && def.canBeVoidMined()
                && name.equals(def.getDimensionName()) && VoidMinerUtility.dropMapsByDimName.get(name)==base
                && VoidMinerUtility.extraDropsByDimName.get(name)==extra && rolls.getTotalWeight()>0
                && Float.isFinite(rolls.getTotalWeight()) && rolls.getOres()!=null && rolls.getOres().length>0;
        }
        boolean allowed(ItemStack ore) {
            Float n=rolls.getInternalMap().get(GTUtility.ItemId.createNoCopy(ore));
            return n!=null && n>0 && Float.isFinite(n);
        }
    }
    private static Table resolve(TileGrandMachine m) {
        World w=m.getWorldObj();
        if(w.provider==null)return null;
        Table t=m.live instanceof Active?((Active)m.live).table:null;
        if(t!=null && t.current(w))return t;
        ModDimensionDef d=DimensionDef.getDefForWorld(w);
        if(d==null || !d.canBeVoidMined() || d.getDimensionName()==null || d.getDimIdentifier()==null)return null;
        if(!VoidMinerUtility.dropMapsByDimName.containsKey(d.getDimensionName())
            && !VoidMinerUtility.extraDropsByDimName.containsKey(d.getDimensionName()))return null;
        t=new Table(w,d);
        return t.current(w)?t:null;
    }
    private static int yieldFor(int gas) {
        if(gas==-1)return 1;
        if(gas<0 || gas>=4)return 0;
        int k=VoidMinerUtility.NOBLE_GASSES_MULTIPLIER[gas];
        return k==4 || k==8 || k==16 || k==64?k:0;
    }
    private static NBTTagCompound proof(TileGrandMachine m,Table t,int gas,TileRecipeMachine.Job j) {
        NBTTagCompound n=new NBTTagCompound();
        n.setString(OWNER,m.owner.toString());
        n.setInteger("Dim",t.dim);n.setString("Name",t.name);n.setString("Realm",t.def.getDimIdentifier());
        n.setInteger("X",m.xCoord);n.setInteger("Y",m.yCoord);n.setInteger("Z",m.zCoord);n.setInteger("Front",m.facing);
        n.setInteger("Mode",m.mode);n.setInteger("Tier",m.tier());
        n.setInteger(KEY,gas);n.setInteger("Yield",yieldFor(gas));
        n.setTag("Gear",TileMachine.stacks(java.util.Arrays.copyOf(m.slots,9)));
        n.setTag("Out",TileMachine.stacks(j.out));
        return n;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final UUID owner;
        final int mode,tier,x,y,z,front;
        final ItemStack[] gear=new ItemStack[9];
        final Table table;
        long checked;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,Table t) {
            checked=m.getWorldObj().getTotalWorldTime();
            job=j;owner=m.owner;mode=m.mode;tier=m.tier();x=m.xCoord;y=m.yCoord;z=m.zCoord;front=m.facing;table=t;
            for(int i=0;i<gear.length;i++)if(m.slots[i]!=null)gear[i]=m.slots[i].copy();
        }
        boolean same(TileGrandMachine m) {
            if(mode!=m.mode || tier!=m.tier() || !owner.equals(m.owner)
                || x!=m.xCoord || y!=m.yCoord || z!=m.zCoord || front!=m.facing)return false;
            for(int i=0;i<9;i++){
                ItemStack s=m.slots[i];
                if(s==null?gear[i]!=null:gear[i]==null || s.stackSize!=gear[i].stackSize
                    || !TileMachine.same(s,gear[i]) || i<FEED && !m.passes(s))return false;
            }
            return true;
        }
    }
    private static boolean verify(TileGrandMachine m,TileRecipeMachine.Job j,Table t) {
        int gas=j.extra.getInteger(KEY), amount=yieldFor(gas);
        if(amount<1 || !j.extra.equals(proof(m,t,gas,j)))return false;
        int slots=0;
        for(int i=0;i<j.out.length;i++){
            ItemStack s=j.out[i];
            if(s==null || s.getItem()==null || s.stackSize!=amount || s.getMaxStackSize()<1
                || j.chance[i]!=10000 || !t.allowed(s) || !admit(m,s))return false;
            slots+=(amount+s.getMaxStackSize()-1)/s.getMaxStackSize();
        }
        // Nine visible slots and the full 64-slot spill tray. Reserve the entire spill independently.
        return slots<=TileRecipeMachine.HOLD;
    }
    private static double unit(TileGrandMachine m){return GTValues.VP[6]*m.power();}
    private static double ticks(TileGrandMachine m){return 10*m.time()*draws(m.mode);}
    static boolean ready(TileGrandMachine m,double helpFactor) {
        m.why=TileRecipeMachine.STOPPED;
        try {
            TileRecipeMachine.Job j=m.job;
            if(!basic(m) || j==null || j.extra==null || j.parallel!=1 || j.made!=draws(m.mode)
                || !(j.done>=0 && j.done<j.total && j.total==ticks(m) && j.bonus>=0 && j.bonus<=TileRecipeMachine.BONUS[3]*j.done+1e-6)
                || !(j.power>0 && j.power==unit(m)) || j.eut!=GTValues.VP[6]
                || j.fluid==null || j.fluid.length!=0 || j.fluidChance==null || j.fluidChance.length!=0
                || j.out==null || j.out.length>j.made || j.chance==null || j.chance.length!=j.out.length || !(helpFactor>=1 && Double.isFinite(helpFactor)))return false;
            Active a=m.live instanceof Active?(Active)m.live:null;
            boolean restore=a==null || a.job!=j;
            World w=m.getWorldObj();
            if(w.provider==null || !restore && (w.provider.dimensionId!=a.table.dim || !a.same(m)))return false;
            // No world reads outside loaded bounds. Claim queries, table resolution, stock lookup
            // and ticket reconstruction run at admission, changes, one second and the exact final step.
            long now=w.getTotalWorldTime();
            boolean last=j.total-j.done<=TileRecipeMachine.MULT[boost(m)]*helpFactor+m.carry;
            boolean refresh=restore || m.changed || last || now<a.checked || now-a.checked>=20
                || m.status!=TileRecipeMachine.RUNNING && now!=a.checked;
            if(refresh){
                if(!chamber(m) || !fittings(m))return false;
                Table t=resolve(m);
                if(t==null){m.why=TileSoloMachine.SEEKING;return false;}
                if(!verify(m,j,t))return false;
                if(restore || a.table!=t)m.live=new Active(m,j,t);
                else a.checked=now;
            }else if(now!=a.checked){
                int[] center=Shape.offset(m.facing,0,1,3);
                int x=m.xCoord+center[0], z=m.zCoord+center[2];
                if(!w.checkChunksExist(x-3,m.yCoord,z-3,x+3,m.yCoord+8,z+3))return false;
            }
            if(!space(m)){m.why=TileRecipeMachine.FULL;return false;}
            m.why=0;m.changed=false;
            return true;
        }catch(RuntimeException | LinkageError bad){return false;}
    }
    static int boost(TileGrandMachine m) {
        int lvl=Math.min(m.overclock,Math.max(0,(int)Math.ceil(m.job.total-m.job.done)-1));
        return lvl>0 && m.charge>=m.drain(lvl)+(m.eu>=m.job.power?0:m.job.power/TileSoloMachine.EU_PER_CHARGE)?lvl:0;
    }
    static void paid(TileGrandMachine m) {m.own.setLong(LAST,m.getWorldObj().getTotalWorldTime());}

    private TileRecipeMachine.Job begin(TileGrandMachine m) {
        if(m.job!=null || m.holding || !local(m) || m.own==null)return null;
        if(m.own.hasKey(LAST,4) && m.own.getLong(LAST)==m.getWorldObj().getTotalWorldTime()){m.changed=true;return null;}
        if(!basic(m))return null;
        if(m.eu<unit(m) && m.charge<unit(m)/TileSoloMachine.EU_PER_CHARGE){m.why=TileRecipeMachine.NO_POWER;return null;}
        if(!space(m)){m.why=TileRecipeMachine.FULL;return null;}
        if(!fittings(m) || !chamber(m)){m.why=TileSoloMachine.LACKS;return null;}
        Table t=resolve(m);
        if(t==null){m.why=TileSoloMachine.SEEKING;return null;}
        int source=-1,gas=-1,n=draws(m.mode);
        for(int i=0;i<m.fluidIn.length;i++){
            FluidStack s=m.fluidIn[i];
            if(s==null)continue;
            if(source!=-1 || s.amount<1 || s.amount>m.fluidCap() || s.tag!=null || index(s.getFluid())<0)return null;
            source=i;
            if(s.amount>=n)gas=index(s.getFluid());
        }
        int amount=yieldFor(gas);
        if(amount<1)return null;
        // One weighted native draw per paid roll. Filtering discards an ore and never asks the table again.
        ItemStack[] hits=new ItemStack[n];
        int count=0;
        for(int i=0;i<n;i++){
            ItemStack ore=t.rolls.nextOre().getItemStack();
            if(ore==null || ore.getItem()==null || ore.getMaxStackSize()<1 || !t.allowed(ore))return null;
            if(!admit(m,ore))continue;
            hits[count]=ore.copy();
            hits[count++].stackSize=amount;
        }
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=1;j.made=n;
        j.eut=(int)GTValues.VP[6];j.power=unit(m);j.total=ticks(m);
        j.fluid=DRY;j.fluidChance=new int[0];
        j.out=java.util.Arrays.copyOf(hits,count);j.chance=new int[count];
        java.util.Arrays.fill(j.chance,10000);
        j.extra=proof(m,t,gas,j);
        if(!verify(m,j,t) || !space(m) || !t.current(m.getWorldObj()))return null;
        Active active=new Active(m,j,t);
        if(gas>=0) {
            FluidStack f=m.fluidIn[source];
            if(f==null || f.tag!=null || index(f.getFluid())!=gas || f.amount<n)return null;
            f=f.copy();f.amount-=n;
            m.fluidIn[source]=f.amount==0?null:f;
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
