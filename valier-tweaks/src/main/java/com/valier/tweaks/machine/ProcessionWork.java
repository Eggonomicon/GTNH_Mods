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
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.util.GTRecipe.RecipeAssemblyLine;
import gregtech.common.blocks.ItemMachines;
import ggfab.GGItemList;
import ggfab.mte.MTEAdvAssLine;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.hatch.MTEHatchWirelessDataItemsInput;

/**
 * Astral Procession. One bounded run of identical orders through the ordered buses.
 * Costs track occupied stations. Keep stock on the real buses until the last order clears
 * and accept only the same live GT grant, bus order, tagged fluid and output at commit.
 */
final class ProcessionWork extends GrandWork {
    private static final int SOCKET=TileSoloMachine.SLOTS;
    private static final String SERIAL="ProcessionPass104", PAID="ProcessionPaid104", LAST="ProcessionTick104";
    private static final UUID NONE=new UUID(0,0);
    private final AssemblyWork ordinary=new AssemblyWork();

    static ItemStack donor(){return stock(-1);}
    static ItemStack stock(int i) {
        if(!MachineProfile.gregTech())return null;
        try{
            ItemStack s;
            switch(i){
                case -1:s=GGItemList.AdvAssLine.get(1L);break;
                case 0:s=new ItemStack(GregTechAPI.sBlockCasings2,1,9);break;
                case 1:s=new ItemStack(GregTechAPI.sBlockCasings2,1,5);break;
                case 2:s=new ItemStack(GregTechAPI.sBlockGlass1,1,0);break;
                case 3:s=new ItemStack(GregTechAPI.sBlockCasings3,1,10);break;
                case 4:s=new ItemStack(GregTechAPI.sBlockCasings2,1,0);break;
                case 5:s=ItemList.Hatch_Input_Bus_IV.get(1L);break;
                case 6:s=ItemList.Hatch_Input_IV.get(1L);break;
                case 7:s=ItemList.Hatch_Output_Bus_IV.get(1L);break;
                case 8:s=ItemList.Hatch_Maintenance.get(1L);break;
                case 9:s=ItemList.Hatch_Energy_LuV.get(1L);break;
                case 10:s=CustomItemList.dataInAss_Wireless_Hatch.get(1L);break;
                default:return null;
            }
            if(!valid(s)||s.stackSize!=1||s.hasTagCompound())return null;
            if(i==-1 && (s.getItemDamage()!=13532 || !(ItemMachines.getMetaTileEntity(s) instanceof MTEAdvAssLine)))return null;
            if(i==10 && !wireless(s) || i==9 && energy(s)!=6)return null;
            return s;
        }catch(RuntimeException|LinkageError absent){return null;}
    }
    static boolean available(){
        for(int i=-1;i<=9;i++)if(stock(i)==null)return false;
        return true; // the optional wireless receiver cannot gate a physical stick
    }
    private static boolean valid(ItemStack s){
        return s!=null && s.getItem()!=null && s.stackSize>0 && s.stackSize<=64 && s.stackSize<=s.getMaxStackSize();
    }
    static boolean wireless(ItemStack s){
        return valid(s) && s.stackSize==1 && !s.hasTagCompound() && s.getItemDamage()==15446
            && ItemMachines.getMetaTileEntity(s) instanceof MTEHatchWirelessDataItemsInput;
    }
    private static int energy(ItemStack s){
        if(!valid(s)||s.hasTagCompound())return 0;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if(raw==null || raw.getClass()!=MTEHatchEnergy.class)return 0;
        int t=((MTEHatchEnergy)raw).mTier;
        return t>=6 && t<=ItemVoltageCore.MAX ? t:0;
    }
    static boolean slot(int i,ItemStack s){
        if(!MachineProfile.gregTech() || !valid(s))return false;
        try{
            if(i==SOCKET)return energy(s)>0;
            if(i==8)return wireless(s)||AssemblyWork.slot(null,i,s);
            return AssemblyWork.partIn(i)>=0 && AssemblyWork.slot(null,i,s);
        }catch(RuntimeException|LinkageError malformed){return false;}
    }
    static boolean supply(TileGrandMachine m,long v){
        try{
            if(!MachineProfile.gregTech() || m.mode!=0 || m.length!=9 || m.checkIn!=0 || m.slots.length!=SOCKET+1
                || m.tier()<6 || m.tier()>ItemVoltageCore.MAX || v<=0 || v>m.volts())return false;
            ItemStack h=m.slots[SOCKET], c=m.slots[TileSoloMachine.CORE];
            return valid(c) && c.stackSize==1 && !c.hasTagCompound() && ItemVoltageCore.is(c)
                && energy(h)==m.tier() && h.stackSize==8;
        }catch(RuntimeException|LinkageError bad){return false;}
    }
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s){
        return mode==0 && (slot(SOCKET,s)||slot(8,s)||valid(s)&&ordinary.takes(filters,mode,s));
    }
    @Override boolean takes(Fluid f){return ordinary.takes(f);}
    @Override String[] pages(){return ordinary.pages();}
    @Override String note(TileSoloMachine t){
        return t.job==null ? "16 ordered parts | 8 matching hatches | stick or receiver"
            : "In procession: "+t.job.made+" orders | collect together";
    }

    static boolean local(TileGrandMachine m) {
        World w=m.getWorldObj();
        return MachineProfile.gregTech() && MachineProfile.canRun(m) && w!=null && !w.isRemote && !m.unloaded && !m.isInvalid()
            && m.owner!=null && !NONE.equals(m.owner) && m.length==9 && m.checkIn==0 && m.mode==0
            && m.yCoord>=1 && m.yCoord<=252 && m.facing>=2 && m.facing<=5 && m.redstone>=0 && m.redstone<=2
            && (m.redstone==0 || w.checkChunksExist(m.xCoord-2,m.yCoord-1,m.zCoord-2,m.xCoord+2,m.yCoord+1,m.zCoord+2));
    }
    private static boolean here(TileGrandMachine m,boolean full){
        World w=m.getWorldObj();
        int x=m.xCoord,y=m.yCoord,z=m.zCoord;
        int x0=x-2,z0=z-2,x1=x+2,z1=z+2;
        switch(m.facing){
            case 2:z0=z;z1=z+8;break;
            case 3:z0=z-8;z1=z;break;
            case 4:x0=x;x1=x+8;break;
            case 5:x0=x-8;x1=x;break;
            default:return false;
        }
        if(!w.checkChunksExist(x0,y,z0,x1,y+3,z1))return false;
        if(!full)return true;
        if(w.getTileEntity(x,y,z)!=m)return false;
        for(int cx=x0>>4;cx<=x1>>4;cx++)for(int cz=z0>>4;cz<=z1>>4;cz++)
            if(!TeamScope.mayMine(m.owner,w,cx<<4,cz<<4))return false;
        return true;
    }
    private static boolean safe(TileGrandMachine m){
        return local(m) && m.allowed() && !m.holding && m.own!=null && m.fluidIn.length==TileGrandMachine.TANKS_IN
            && m.overclock>=0 && m.overclock<4 && m.carry==0 && m.eu>=0 && m.eu<=m.euCap()
            && m.charge>=0 && m.charge<=m.chargeCap() && m.saving>=0 && m.saving<1 && m.amps()==16
            && supply(m,m.volts());
    }
    /** Reject aliased inventory/tank references, including the other trays, before modifying a single stack. */
    private static boolean distinct(TileGrandMachine m){
        for(int i=0;i<m.slots.length;i++){
            ItemStack s=m.slots[i];
            if(s==null)continue;
            if(!valid(s) || i<18 && i!=9 && !m.passes(s))return false;
            for(int k=0;k<i;k++)if(m.slots[k]==s)return false;
        }
        for(int i=0;i<m.fluidIn.length;i++){
            FluidStack f=m.fluidIn[i];
            if(f==null)continue;
            if(f.getClass()!=FluidStack.class || f.getFluid()==null || f.amount<1 || f.amount>m.fluidCap())return false;
            for(int k=0;k<i;k++)if(m.fluidIn[k]==f)return false;
            for(FluidStack out:m.fluidOut)if(out==f)return false;
        }
        return true;
    }
    private static AssemblyWork.Plan plan(TileGrandMachine m,int fixed,int serial){
        if(!safe(m) || !here(m,true) || !distinct(m))return null;
        ItemStack stick=m.slots[8];
        if(!slot(8,stick)){
            m.why=TileSoloMachine.NO_RESEARCH;
            return null;
        }
        AssemblyWork.Plan p=AssemblyWork.plan(m,fixed,serial,true);
        if(p==null)return null;
        RecipeAssemblyLine r=p.recipe;
        if(r.mFluidInputs.length>4 || r.mDuration>100000000 || r.mEUt>m.volts()
            || (long)r.mEUt*r.mInputs.length>m.volts()*16L || !valid(r.mOutput))return null;
        p.key.setTag("Hardware",m.slots[SOCKET].writeToNBT(new NBTTagCompound()));
        p.key.setInteger("Steps",r.mInputs.length);
        p.key.setInteger("Bearing",m.facing);
        p.key.setInteger("X",m.xCoord);p.key.setInteger("Y",m.yCoord);p.key.setInteger("Z",m.zCoord);
        return p;
    }
    /** Per-station rate. Preserve a full step even for very short recipes, lowering the rate instead. */
    private static TileRecipeMachine.Job quote(TileGrandMachine m,AssemblyWork.Plan p){
        RecipeAssemblyLine r=p.recipe;
        int count=r.mInputs.length;
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=1;
        m.planAt(j,r.mEUt,1,r.mDuration,m.volts(),m.power(),m.time());
        double slice=j.total/count;
        int ticks=(int)Math.ceil(slice);
        if(!(ticks>=1 && ticks<=100000000 && j.power>0 && j.power<=m.volts()))return null;
        j.power*=slice/ticks;
        j.made=p.batch;
        j.total=(double)ticks*(count+p.batch-1);
        j.extra=p.key;
        j.extra.setInteger("Span",ticks);
        j.out=new ItemStack[0];j.fluid=new FluidStack[0];
        j.chance=new int[0];j.fluidChance=new int[0];
        return j;
    }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final AssemblyWork.Plan plan;
        final long at;
        final double rate,total;
        final NBTTagCompound proof;
        final UUID owner;
        final ItemStack grant;
        final int tier;
        Active(TileGrandMachine m,TileRecipeMachine.Job j,AssemblyWork.Plan p){
            job=j;plan=p;at=m.getWorldObj().getTotalWorldTime();owner=m.owner;tier=m.tier();
            rate=j.power;total=j.total;proof=(NBTTagCompound)j.extra.copy();grant=m.slots[8].copy();
        }
        boolean authoritative(TileGrandMachine m,TileRecipeMachine.Job j){
            return job==j && owner.equals(m.owner) && tier==m.tier() && grant.stackSize==1
                && valid(m.slots[8]) && m.slots[8].stackSize==1 && TileMachine.same(grant,m.slots[8])
                && rate==j.power && total==j.total && plan.batch==j.made && plan.recipe.mEUt==j.eut
                && m.facing==proof.getInteger("Bearing") && proof.equals(j.extra);
        }
    }
    private static boolean room(TileGrandMachine m,AssemblyWork.Plan p){
        ItemStack out=m.slots[9],want=p.recipe.mOutput;
        int max=Math.min(64,want.getMaxStackSize());
        return (out==null || valid(out) && TileMachine.same(out,want))
            && (long)p.batch*want.stackSize <= max-(out==null?0:out.stackSize);
    }
    private static boolean exact(TileGrandMachine m,TileRecipeMachine.Job j){
        return j!=null && j.extra!=null && j.extra.getInteger("AssemblyPass")==m.own.getInteger(SERIAL)
            && j.made>=1 && j.made<=64 && j.parallel==1 && j.out!=null && j.out.length==0 && j.fluid!=null && j.fluid.length==0
            && j.chance!=null && j.chance.length==0 && j.fluidChance!=null && j.fluidChance.length==0
            && j.total>=1 && j.done>=0 && j.done<=j.total && j.done==m.own.getDouble(PAID) && j.bonus==j.done;
    }
    private static AssemblyWork.Plan verify(TileGrandMachine m,TileRecipeMachine.Job j){
        if(!exact(m,j))return null;
        AssemblyWork.Plan p=plan(m,j.made,m.own.getInteger(SERIAL));
        if(p==null || !room(m,p))return null;
        TileRecipeMachine.Job q=quote(m,p);
        return q!=null && q.eut==j.eut && q.total==j.total && q.power==j.power && q.extra.equals(j.extra) ? p:null;
    }
    @Override TileRecipeMachine.Job start(TileSoloMachine machine){
        if(!(machine instanceof TileGrandMachine)||!MachineProfile.gregTech())return null;
        TileGrandMachine m=(TileGrandMachine)machine;
        if(m.slots[0]==null || m.job!=null)return null;
        try{
            m.why=TileSoloMachine.BETTER_CORE;
            if(!safe(m))return null;
            m.why=TileSoloMachine.LACKS;
            int serial=m.own.getInteger(SERIAL)+1;
            AssemblyWork.Plan p=plan(m,0,serial);
            if(p==null || !room(m,p))return null;
            TileRecipeMachine.Job j=quote(m,p);
            if(j==null)return null;
            m.live=new Active(m,j,p);
            m.own.setInteger(SERIAL,serial);
            m.own.setDouble(PAID,0);
            m.saveSoon();
            return j;
        }catch(RuntimeException|LinkageError bad){m.why=TileRecipeMachine.STOPPED;return null;}
    }
    /** Ordered waves. With s stations and n orders there are s+n-1 waves and exactly s*n occupied station intervals. */
    static int busy(int wave,int stages,int count){
        return Math.min(Math.min(stages,count),Math.min(wave+1,stages+count-1-wave));
    }
    static boolean step(TileGrandMachine m){
        m.status=TileRecipeMachine.STOPPED;
        try {
            TileRecipeMachine.Job j=m.job;
            if(!safe(m)||!exact(m,j)||!here(m,false)||j.done>=j.total)return false;
            long now=m.getWorldObj().getTotalWorldTime();
            if(m.own.hasKey(LAST) && m.own.getLong(LAST)>=now)return false;
            int lvl=m.overclock;
            double fee=m.drain(lvl),left=j.total-j.done;
            boolean magic=lvl>0 && left>1 && fee>0 && m.charge>=fee;
            int delta=(int)Math.min(left,magic ? TileRecipeMachine.MULT[lvl] : 1);
            Active a=m.live instanceof Active?(Active)m.live:null;
            if(a==null || m.changed || now<a.at || now-a.at>=20 || delta>=left || !a.authoritative(m,j)){
                m.live=null;
                m.why=0;
                AssemblyWork.Plan p=verify(m,j);
                if(p==null){
                    if(m.why!=0)m.status=m.why;
                    return false;
                }
                m.live=a=new Active(m,j,p);
                m.changed=false;
            }
            if(!room(m,a.plan)){m.status=TileRecipeMachine.FULL;return false;}
            int span=j.extra.getInteger("Span"), stages=j.extra.getInteger("Steps");
            if(span<1 || delta<1 || !a.authoritative(m,j))return false;
            int units=0;
            for(int i=0;i<delta;i++)units+=busy((int)((j.done+i)/span),stages,j.made);
            if(units<delta || units>16*delta)return false;
            double cost=j.power*units/delta;
            double need=cost*(1-m.saving);
            if(magic && m.eu<need && m.charge<fee+need/TileSoloMachine.EU_PER_CHARGE)magic=false;
            if(!magic){
                lvl=0;delta=1;fee=0;
                cost=j.power*busy((int)(j.done/span),stages,j.made);
                need=cost;
            }
            if(!(need>0 && need<=16d*m.volts()) || !m.pay(need,fee)){
                m.status=TileRecipeMachine.NO_POWER;return false;
            }
            if(magic)m.onMagic=true;
            m.level=lvl;
            m.status=TileRecipeMachine.RUNNING;
            j.done+=delta;
            j.bonus=j.done;
            m.own.setDouble(PAID,j.done);
            m.own.setLong(LAST,now);
            m.saveSoon();
            return j.done>=j.total;
        }catch(RuntimeException|LinkageError bad){return false;}
    }
    @Override void done(TileSoloMachine machine,TileRecipeMachine.Job j){
        TileGrandMachine m=(TileGrandMachine)machine;
        boolean committed=false;
        try {
            if(!MachineProfile.gregTech() || j==null || j.done!=j.total || m.job!=null
                || m.own.getLong(LAST)!=m.getWorldObj().getTotalWorldTime())return;
            AssemblyWork.Plan p=verify(m,j);
            if(p==null)return;
            ItemStack result=p.recipe.mOutput.copy();
            result.stackSize*=p.batch;
            ItemStack[] output={result};
            int[] chance={10000};
            m.own.setInteger(SERIAL,m.own.getInteger(SERIAL)+1);
            m.own.setDouble(PAID,0);
            for(int i=0;i<p.take.length;i++)if(p.take[i]>0){
                int slot=AssemblyWork.slotOf(i);
                m.slots[slot].stackSize-=p.take[i]*p.batch;
                if(m.slots[slot].stackSize==0)m.slots[slot]=null;
            }
            for(int i=0;i<p.drain.length;i++)if(p.drain[i]>0){
                m.fluidIn[i].amount-=p.drain[i]*p.batch;
                if(m.fluidIn[i].amount==0)m.fluidIn[i]=null;
            }
            j.out=output;j.chance=chance;
            committed=true;
        }catch(RuntimeException|LinkageError bad){/* No grant, no product. */}
        finally {
            m.live=null;
            m.carry=0;
            if(j!=null){
                if(!committed){
                    m.finished-=j.count();
                    j.out=new ItemStack[0];j.fluid=new FluidStack[0];
                    j.chance=new int[0];j.fluidChance=new int[0];
                }
                j.extra=null;
            }
            m.saveSoon();
        }
    }
}
