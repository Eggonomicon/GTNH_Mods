package com.valier.tweaks.machine;

import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GlassTier;
import gregtech.common.UndergroundOil;

/** G104. Meter one fresh loaded-field sample for twenty real ticks of work.
 * No pending fluid, external ticket, borrowed player identity or elapsed-time production. */
final class DeepRigWork extends SoloWork {
    private static final int WINDOW=20;
    static final int TANK=32_768_000;
    private static final int[] COUNTS={64,20,12,12,9};
    private final ItemStack[] stock={casing(),null,iridium(),computer(),pipe()};

    private static ItemStack item(ItemList i) {
        return MachineProfile.gregTech() && i.hasBeenSet() ? i.get(1L) : null;
    }
    static ItemStack donor() { return item(ItemList.InfiniteFluidDrillingRig); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_UHV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_UV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_UHV); }
    static ItemStack casing() { return item(ItemList.Casing_MiningNeutronium); }
    static ItemStack frames() { return GTOreDictUnificator.get(OrePrefixes.frameGt,Materials.Neutronium,1L); }
    static ItemStack sheets() { return GTOreDictUnificator.get(OrePrefixes.sheetmetal,Materials.Infinity,1L); }
    private static ItemStack part(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }
    static ItemStack iridium() { return part(Casings.AdvancedIridiumPlatedMachineCasing); }
    static ItemStack computer() { return part(Casings.AdvancedComputerCasing); }
    static ItemStack pipe() { return part(Casings.PBIPipeCasing); }

    static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack d=donor();
            return plain(d) && d.getItemDamage()==15567 && plain(energy()) && plain(input())
                && plain(output()) && plain(maintenance()) && plain(casing()) && casing().getMaxStackSize()>=64
                && plain(frames()) && plain(sheets()) && plain(iridium()) && plain(computer()) && plain(pipe());
        } catch (RuntimeException | LinkageError unavailable) { return false; }
    }
    static boolean slot(int index,ItemStack s) {
        if (!MachineProfile.gregTech() || !plain(s) || index<0 || index>=COUNTS.length) return false;
        SoloWork w=GrandWork.of(GrandKind.DEEP_RIG);
        return w instanceof DeepRigWork && ((DeepRigWork)w).matches(index,s);
    }
    private boolean matches(int i,ItemStack s) {
        if (i!=1) return stock[i]!=null && stock[i].isItemEqual(s);
        int d=s.getItemDamage();
        if (d<0 || d>15) return false;
        Block b=Block.getBlockFromItem(s.getItem());
        Integer grade=b==null ? null : GlassTier.getGlassBlockTier(b,d);
        return grade!=null && grade>=1;
    }
    private int missing(TileGrandMachine m) {
        for(int i=0;i<COUNTS.length;i++) {
            ItemStack s=m.slots[i];
            if (!plain(s) || s.stackSize<COUNTS[i] || !matches(i,s)) return i+1;
        }
        for(int i=5;i<9;i++) if(m.slots[i]!=null) return i+1;
        return 0;
    }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return false; }
    @Override boolean takes(Fluid f) { return false; }

    static int range(int mode) { return mode>=0 && mode<4 ? 8>>mode : 0; }
    static long price(int tier) { return (7L<<(2*tier))*18L; }
    static float speed(int tier) { return 1.75F+.25F*(tier-9); }
    static int parallel(int tier) { return 1+2*(tier-9); }

    private static final class Window {
        final UUID owner;
        final int dim,x,y,z,facing,tier,mode;
        long last=Long.MIN_VALUE;
        int ticks,cells,amount;
        String message;
        Window(TileGrandMachine m,WorldServer w) {
            owner=m.owner;
            dim=w.provider.dimensionId;
            x=m.xCoord; y=m.yCoord; z=m.zCoord;
            facing=m.facing; tier=m.tier(); mode=m.mode;
        }
        boolean same(TileGrandMachine m,WorldServer w) {
            return owner.equals(m.owner) && dim==w.provider.dimensionId && x==m.xCoord && y==m.yCoord
                && z==m.zCoord && facing==m.facing && tier==m.tier() && mode==m.mode;
        }
    }

    // Query the server's already loaded entries only. No getChunk, provideChunk or world loading calls.
    private static Chunk permitted(WorldServer w,UUID owner,int cx,int cz) {
        Object entry=w.theChunkProviderServer.loadedChunkHashMap.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(cx,cz));
        if (!(entry instanceof Chunk)) return null;
        Chunk c=(Chunk)entry;
        if (!c.isChunkLoaded || c.worldObj!=w || c.xPosition!=cx || c.zPosition!=cz) return null;
        return TeamScope.mayMine(owner,w,cx<<4,cz<<4) ? c : null;
    }
    private static boolean base(Window a,WorldServer w) {
        Chunk at=permitted(w,a.owner,a.x>>4,a.z>>4);
        if (at==null) return false;
        int dx=a.facing==4 ? 8 : a.facing==5 ? -8 : 0;
        int dz=a.facing==2 ? 8 : a.facing==3 ? -8 : 0;
        int loX=(a.x+Math.min(0,dx)-(dx==0?4:0))>>4;
        int hiX=(a.x+Math.max(0,dx)+(dx==0?4:0))>>4;
        int loZ=(a.z+Math.min(0,dz)-(dz==0?4:0))>>4;
        int hiZ=(a.z+Math.max(0,dz)+(dz==0?4:0))>>4;
        for(int i=loX;i<=hiX;i++) for(int j=loZ;j<=hiZ;j++)
            if (permitted(w,a.owner,i,j)==null) return false;
        return true;
    }

    private static long scan(Window a,WorldServer w,FluidStack here) {
        int r=range(a.mode),cx=a.x>>4,cz=a.z>>4;
        int x0=Math.floorDiv(cx,r)*r,z0=Math.floorDiv(cz,r)*r;
        long sum=here.amount;
        a.cells=1;
        for(int x=x0;x<x0+r;x++) for(int z=z0;z<z0+r;z++) {
            if ((x==cx && z==cz) || permitted(w,a.owner,x,z)==null) continue;
            FluidStack f=UndergroundOil.undergroundOil(w,x,z,-speed(a.tier));
            if (f!=null && f.amount>0 && f.tag==null && f.getFluid()==here.getFluid()) {
                sum+=f.amount;
                a.cells++;
            }
        }
        // Native per-chunk round-down, then integer parallel and twenty non-batch ticks. Twice its ordinary output.
        return sum*parallel(a.tier)*WINDOW*2L;
    }
    private static long room(TileGrandMachine m,FluidStack one) {
        if (m.fluidOut.length!=12 || m.fluidCap()!=TANK) return 0;
        long capacity=0;
        for (FluidStack f:m.fluidOut) {
            if (f==null) capacity+=TANK;
            else if (f.amount<1 || f.amount>TANK || f.getFluid()==null) return 0;
            else if (f.isFluidEqual(one)) capacity+=TANK-f.amount;
        }
        return capacity;
    }
    static FluidStack[] plan(TileGrandMachine m,FluidStack one,long amount) {
        if (amount<=0 || amount>room(m,one)) return null;
        FluidStack[] next=m.fluidOut.clone();
        for (int i=0;i<next.length && amount>0;i++) {
            FluidStack f=next[i];
            if (f!=null && !f.isFluidEqual(one)) continue;
            int has=f==null ? 0 : f.amount;
            int q=(int)Math.min(amount,TANK-has);
            if (q>0) {
                next[i]=one.copy();
                next[i].amount=has+q;
                amount-=q;
            }
        }
        return amount==0 ? next : null;
    }

    private static void stop(TileGrandMachine m,int status) {
        m.used=0; m.onMagic=false; m.level=0; m.status=status;
    }
    private static void reject(TileGrandMachine m,Window a,int status,String why) {
        stop(m,status);
        a.amount=0; a.message=why;
    }
    private static boolean held(TileGrandMachine m,WorldServer w) {
        return !m.isInvalid() && !w.isRemote && w.provider!=null && m.owner!=null
            && (m.owner.getMostSignificantBits()!=0 || m.owner.getLeastSignificantBits()!=0)
            && m.tier()>=9 && m.tier()<=13 && m.facing>=2 && m.facing<=5
            && m.yCoord>=0 && m.yCoord<=242 && m.xCoord>=-30000000 && m.xCoord<=30000000
            && m.zCoord>=-30000000 && m.zCoord<=30000000 && m.length==9 && m.checkIn==0
            && m.job==null && !m.holding && range(m.mode)>0 && m.redstone>=0 && m.redstone<=2
            && m.overclock>=0 && m.overclock<4 && m.allowed() && MachineProfile.canRun(m);
    }
    @Override void tick(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (!(m.getWorldObj() instanceof WorldServer) || !MachineProfile.gregTech()) {
            stop(m,TileRecipeMachine.STOPPED); m.live=null; return;
        }
        WorldServer world=(WorldServer)m.getWorldObj();
        if (!held(m,world)) {
            m.live=null;
            stop(m,m.tier()<9 ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED);
            return;
        }
        long now=world.getTotalWorldTime();
        Window a=m.live instanceof Window ? (Window)m.live : null;
        if (a!=null && a.last==now) return;
        if (a==null || !a.same(m,world) || now<0 || a.last!=now-1) {
            m.live=a=new Window(m,world);
            stop(m,TileRecipeMachine.IDLE);
        }
        a.last=now;
        if (++a.ticks<WINDOW) return;
        a.ticks=0;
        int absent=missing(m);
        if (absent>0) {
            reject(m,a,TileRecipeMachine.STOPPED,absent<=5 ? "Check stock in "+absent+"." : "Clear slots 6 to 9."); return;
        }
        long price=price(a.tier);
        if (!Double.isFinite(m.eu) || !Double.isFinite(m.charge) || m.charge<0 || m.eu<price) {
            reject(m,a,TileRecipeMachine.NO_POWER,"Buffer "+price+" EU for one pulse."); return;
        }
        FluidStack here;
        long base;
        try {
            if (!base(a,world)) {
                reject(m,a,TileRecipeMachine.STOPPED,"Check the loaded footprint and claims."); return;
            }
            Chunk c=permitted(world,a.owner,a.x>>4,a.z>>4);
            if (c==null || c.chunkTileEntityMap.get(new ChunkPosition(a.x&15,a.y,a.z&15))!=m) {
                reject(m,a,TileRecipeMachine.STOPPED,"Check controller."); return;
            }
            here=UndergroundOil.undergroundOil(world,a.x>>4,a.z>>4,-speed(a.tier));
            if (here==null || here.getFluid()==null || here.tag!=null || here.amount<=0) {
                reject(m,a,TileSoloMachine.DRY,"Need a live fluid field here."); return;
            }
            if (room(m,here)==0) {
                reject(m,a,TileRecipeMachine.FULL,"Drain the outlet."); return;
            }
            base=scan(a,world,here);
        } catch (RuntimeException | LinkageError missing) {
            reject(m,a,TileRecipeMachine.STOPPED,"Unable to verify the field."); return;
        }
        long capacity=room(m,here);
        int boost=m.overclock;
        while (boost>0 && (m.charge<WINDOW*m.drain(boost) || base*(boost+1)>capacity)) boost--;
        long amount=base*(boost+1);
        FluidStack[] next=plan(m,here,amount);
        if (next==null) {
            reject(m,a,TileRecipeMachine.FULL,"Drain the outlet or reduce the range."); return;
        }
        if (!held(m,world) || !a.same(m,world) || missing(m)!=0 || world.getTotalWorldTime()!=now) {
            reject(m,a,TileRecipeMachine.STOPPED,"Recheck stock and operating conditions."); return;
        }
        if (m.eu<price || !m.pay(price,WINDOW*m.drain(boost))) {
            reject(m,a,TileRecipeMachine.NO_POWER,"Waiting for power."); return;
        }
        System.arraycopy(next,0,m.fluidOut,0,next.length);
        a.amount=(int)amount;
        a.message=null;
        m.used=price/(double)WINDOW;
        m.status=TileRecipeMachine.RUNNING;
        m.level=boost;
        m.changed=true;
        if (m.finished<Long.MAX_VALUE) m.finished++;
        m.saveSoon();
    }

    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<9) return "UHV core or better.";
        if (!(m.live instanceof Window)) return "Fit mining stock in 1-5. Check power and redstone.";
        Window a=(Window)m.live;
        if (a.message!=null) return a.message;
        if (a.amount>0) return a.amount+" mB/s over "+a.cells+" chunks.";
        return "Checking field in "+(WINDOW-a.ticks)+" ticks.";
    }
}