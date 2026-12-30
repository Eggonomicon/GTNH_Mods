package com.valier.tweaks.machine;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import tectech.thing.CustomItemList;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.Universe;
import serverutils.lib.math.ChunkDimPos;

/** Aether Ray Vault. One paid transaction per mixed load, no deferred entity debit or area damage. */
public final class RayVaultWork extends GrandWork {
    private static final String NEXT="RayDue88", PAID="RayLevel88";
    private static final UUID NONE=new UUID(0,0);
    private static final int TRAY=7, INPUT=TileRecipeMachine.IN, OUT=TileRecipeMachine.OUT;
    private static final int[] INTERVAL={8,4,3,2};
    private static final int RATE=400;
    private final Tosses tosses=new Tosses();

    RayVaultWork() {
        // GrandWork caches a single worker. A missing listener only disables optional tosses.
        try { MinecraftForge.EVENT_BUS.register(tosses); }
        catch (RuntimeException | LinkageError ignored) { tosses.off=true; }
    }

    private static final class GT {
        static final FluidStack[] DRY=new FluidStack[0];
        static ItemStack hardware(int n) {
            switch (n) {
                case 0: return CustomItemList.Machine_Multi_Microwave.get(1L);
                case 1: return ItemList.Hatch_Energy_HV.get(1L);
                case 2: return ItemList.Hatch_Output_Bus_HV.get(1L);
                case 3: return ItemList.Hatch_Maintenance.get(1L);
                default: return new ItemStack(GregTechAPI.sBlockCasings4,1,1);
            }
        }
        static String page() { return RecipeMaps.microwaveRecipes.unlocalizedName; }
        static ItemStack result(ItemStack source) {
            ItemStack one=source.copy();
            one.stackSize=1;
            GTRecipe r=SteamRecipes.find(RecipeMaps.microwaveRecipes,new ItemStack[]{one},DRY,128,null);
            if (!KitchenWork.order(r) || r.mInputs[0].stackSize!=1 || !r.mInputs[0].isItemEqual(source)
                || r.mEUt!=4 || r.mDuration!=32 || r.mOutputs[0].stackSize!=1 || !plain(r.mOutputs[0])) return null;
            return r.mOutputs[0].copy();
        }
    }
    private static ItemStack hardware(int n) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s=GT.hardware(n);
            return plain(s) && s.stackSize==1 ? s:null;
        } catch (LinkageError | RuntimeException absent) { return null; }
    }
    static ItemStack donor() { return hardware(0); }
    static ItemStack input() { return hardware(1); }
    static ItemStack output() { return hardware(2); }
    static ItemStack maintenance() { return hardware(3); }
    static ItemStack casing() { return hardware(4); }
    static boolean available() {
        try {
            ItemStack d=donor();
            return d!=null && d.getItemDamage()==15312 && input()!=null && output()!=null && maintenance()!=null
                && casing()!=null && casing().getMaxStackSize()>=64 && GT.page()!=null;
        } catch (RuntimeException | LinkageError absent) { return false; }
    }
    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0 && s.stackSize<=64
            && s.getItemDamage()>=0 && s.getItemDamage()<32767 && s.stackSize<=s.getMaxStackSize();
    }
    static boolean slot(int i, ItemStack s) {
        if (i<0 || i>=INPUT || !MachineProfile.gregTech()) return false;
        try {
            if (!plain(s)) return false;
            if (i>=TRAY) return s.isItemEqual(casing());
            return !s.getItem().hasContainerItem(s) && GT.result(s)!=null;
        } catch (RuntimeException | LinkageError absent) { return false; }
    }
    @Override String[] pages() { return new String[]{GT.page()}; }
    @Override boolean takes(ItemStack[] filters,int mode,ItemStack s) { return mode==0 && (slot(7,s) || slot(0,s)); }
    @Override boolean ticks() { return true; }
    @Override String note(TileSoloMachine t) {
        Object s=((TileGrandMachine)t).live;
        return s instanceof State ? ((State)s).note:"HV+ | 7 loads | 64 and 5 clean stainless casings";
    }

    /** A freshly observed player Q-drop, never a string from entity NBT alone. No strong game-object references. */
    private static final class Toss {
        final WeakReference<EntityItem> entity;
        final WeakReference<ItemStack> stack;
        final WeakReference<EntityPlayer> player;
        final WeakReference<ItemTossEvent> event;
        final long born;
        final Item type;
        final int meta;
        Toss(ItemTossEvent ev, ItemStack s) {
            entity=new WeakReference<>(ev.entityItem);
            stack=new WeakReference<>(s);
            player=new WeakReference<>(ev.player);
            event=new WeakReference<>(ev);
            born=ev.player.worldObj.getTotalWorldTime();
            type=s.getItem();
            meta=s.getItemDamage();
        }
        EntityItem verify(TileGrandMachine m, World w, int x, int z, long now) {
            EntityItem e=entity.get();
            EntityPlayer p=player.get();
            ItemStack s=stack.get();
            ItemTossEvent ev=event.get();
            if (e==null || p==null || s==null || ev!=null && ev.isCanceled() || e.isDead || e.worldObj!=w
                || e.ridingEntity!=null || e.riddenByEntity!=null || e.delayBeforeCanPickup!=0 || e.age<40
                || e.age>=e.lifespan || e.age>200 || now-born<40 || now-born>200
                || e.func_145798_i()!=null || !e.onGround || !e.addedToChunk
                || !(e.posX>=x-1 && e.posX<x+2 && e.posZ>=z-1 && e.posZ<z+2
                    && e.posY>=m.yCoord+1 && e.posY<m.yCoord+4)
                || e.chunkCoordX!=(m.xCoord>>4) || e.chunkCoordZ!=(m.zCoord>>4)
                || ((int)Math.floor(e.posX)>>4)!=e.chunkCoordX || ((int)Math.floor(e.posZ)>>4)!=e.chunkCoordZ
                || w.getEntityByID(e.getEntityId())!=e || e.getEntityItem()!=s || !e.getEntityData().hasNoTags()
                || s.stackSize!=1 || s.hasTagCompound() || s.getItem()!=type || s.getItemDamage()!=meta
                || p.worldObj!=w || p.isDead || !p.isEntityAlive() || !m.owner.equals(p.getUniqueID())
                || w.func_152378_a(m.owner)!=p || !p.getCommandSenderName().equals(e.func_145800_j())
                || p.getDistanceSq(x+.5,m.yCoord+1.5,z+.5)>4096) return null;
            return e;
        }
    }
    private static final class Recent {
        final Toss[] list=new Toss[8];
        int i;
        long at;
        void add(Toss t) { list[i++ & 7]=t; at=t.born; }
    }
    /** No player, chunk or entity scans. Forget evidence after logout, chunk reload, item replacement or merging. */
    public static final class Tosses {
        boolean off;
        private final Map<UUID,Recent> last=new LinkedHashMap<UUID,Recent>(64,.75f,true) {
            @Override protected boolean removeEldestEntry(Map.Entry<UUID,Recent> eldest) { return size()>64; }
        };
        @SubscribeEvent(priority=EventPriority.LOWEST)
        public void onToss(ItemTossEvent ev) {
            if (off || ev==null || ev.isCanceled() || !(ev.player instanceof EntityPlayerMP) || ev.player instanceof FakePlayer) return;
            try {
                EntityItem e=ev.entityItem;
                World w=ev.player.worldObj;
                UUID id=ev.player.getUniqueID();
                if (e==null || e.getClass()!=EntityItem.class || e.isDead || !(w instanceof WorldServer)
                    || w.isRemote || e.worldObj!=w || e.age!=0 || id==null || NONE.equals(id)
                    || e.func_145798_i()!=null || !ev.player.getCommandSenderName().equals(e.func_145800_j())) return;
                ItemStack s=e.getEntityItem();
                if (s==null || s.stackSize!=1 || s.hasTagCompound() || s.getItem()==null) return;
                Recent seen=last.get(id);
                if (seen==null) last.put(id,seen=new Recent());
                seen.add(new Toss(ev,s));
            } catch (RuntimeException | LinkageError unknown) { /* Unsupported drops stay in the world. */ }
        }
    }

    private static final class Claims {
        static boolean single(UUID id,World w,int cx,int cz) {
            if (!Universe.loaded()) return false;
            if (!ClaimedChunks.isActive()) return true;
            ForgeTeam t=ClaimedChunks.instance.getChunkTeam(new ChunkDimPos(cx,cz,w.provider.dimensionId));
            if (t==null) return true;
            ForgePlayer p=Universe.get().getPlayer(id);
            return p!=null && t.isValid() && t.isOwner(p) && t.getMembers().size()==1;
        }
    }
    private static final class State {
        boolean busy;
        long sleep;
        final Item[] item=new Item[TRAY];
        final int[] meta=new int[TRAY];
        final ItemStack[] made=new ItemStack[TRAY];
        /** What a tray's item becomes, looked up again only when the item changes. */
        ItemStack result(int i,ItemStack s) {
            if (item[i]!=s.getItem() || meta[i]!=s.getItemDamage()) {
                made[i]=s.getItem().hasContainerItem(s) ? null : GT.result(s);
                item[i]=s.getItem();
                meta[i]=s.getItemDamage();
            }
            return made[i];
        }
        String note="Use seven trays and 64 + 5 clean stainless casings";
        void stop(TileGrandMachine m,int result,String reason,long now) {
            m.status=result;
            m.level=0;
            m.used=0;
            m.onMagic=false;
            note=reason;
            sleep=now+20;
        }
    }
    private static boolean valid(TileGrandMachine m,World w) {
        ItemStack core=m.slots[TileSoloMachine.CORE];
        return w instanceof WorldServer && !w.isRemote && m.getWorldObj()==w && !m.unloaded && !m.isInvalid()
            && m.kind()==GrandKind.MICROWAVE_GRINDER && m.length==5 && m.job==null && !m.holding
            && m.owner!=null && !NONE.equals(m.owner) && m.checkIn==0 && m.facing>=2 && m.facing<=5
            && m.mode==0 && m.redstone>=0 && m.redstone<=2 && m.overclock>=0 && m.overclock<=3
            && MachineProfile.gregTech() && MachineProfile.canRun(m) && m.yCoord>=1 && m.yCoord+3<256
            && m.charge>=0 && m.charge<=m.chargeCap() && m.eu>=0 && m.eu<=m.euCap()
            && ItemVoltageCore.is(core) && core.stackSize==1 && !core.hasTagCompound()
            && m.tier()>=3 && m.tier()<=ItemVoltageCore.MAX;
    }
    private static boolean fittings(TileGrandMachine m) {
        ItemStack a=m.slots[7],b=m.slots[8],c=casing();
        return c!=null && plain(a) && a.stackSize==64 && a.isItemEqual(c) && plain(b) && b.stackSize==5 && b.isItemEqual(c);
    }
    private static boolean site(TileGrandMachine m,World w,int x,int z,boolean personal) {
        int y=m.yCoord;
        for (int cx=(x-2)>>4;cx<=((x+2)>>4);cx++) for (int cz=(z-2)>>4;cz<=((z+2)>>4);cz++) {
            if (!w.blockExists(cx<<4,y,cz<<4) || !TeamScope.mayMine(m.owner,w,cx<<4,cz<<4)
                || personal && Loader.isModLoaded("serverutilities") && !Claims.single(m.owner,w,cx,cz)) return false;
        }
        if (m.redstone!=0 && !w.checkChunksExist(m.xCoord-2,y-1,m.zCoord-2,m.xCoord+2,y+2,m.zCoord+2)) return false;
        if (w.getTileEntity(m.xCoord,y,m.zCoord)!=m || !m.allowed()) return false;
        for (int a=x-1;a<=x+1;a++) for (int d=z-1;d<=z+1;d++) for (int h=1;h<=3;h++)
            if (w.getBlock(a,y+h,d)!=Blocks.air) return false;
        return true;
    }

    private static final class Load {
        final UUID owner;
        final int facing;
        final ItemStack[] seen;
        final int[] count,meta;
        final Item[] items;
        final ItemStack[] result=new ItemStack[OUT];
        final Toss[] proof=new Toss[2];
        final EntityItem[] loose=new EntityItem[2];
        int drops,pieces;
        boolean okay=true;
        Load(TileGrandMachine m) {
            owner=m.owner;
            facing=m.facing;
            seen=m.slots.clone();
            count=new int[seen.length];
            meta=new int[seen.length];
            items=new Item[seen.length];
            for (int i=0;i<seen.length;i++) {
                ItemStack s=seen[i];
                if (s==null) continue;
                for (int j=0;j<i;j++) if (seen[j]==s) { okay=false; return; }
                if (i>=INPUT+OUT && i!=TileSoloMachine.CORE) continue;
                if (!plain(s)) { okay=false; return; }
                count[i]=s.stackSize;
                meta[i]=s.getItemDamage();
                items[i]=s.getItem();
                if (i>=INPUT && i<INPUT+OUT) result[i-INPUT]=s.copy();
            }
        }
        boolean unchanged(TileGrandMachine m) {
            if (!owner.equals(m.owner) || facing!=m.facing) return false;
            for (int i=0;i<seen.length;i++) {
                ItemStack s=m.slots[i];
                if (s!=seen[i]) return false;
                if (s!=null && count[i]>0 && (count[i]!=s.stackSize || s.getItem()!=items[i] || s.hasTagCompound()
                    || s.getItemDamage()!=meta[i])) return false;
            }
            return true;
        }
        boolean fits(ItemStack unit,int amount) {
            for (int i=0;i<OUT && amount>0;i++) {
                ItemStack t=result[i];
                if (t==null || !t.isItemEqual(unit)) continue;
                int n=Math.min(amount,Math.min(64,t.getMaxStackSize())-t.stackSize);
                t.stackSize+=n;
                amount-=n;
            }
            for (int i=0;i<OUT && amount>0;i++) if (result[i]==null) {
                result[i]=unit.copy();
                result[i].stackSize=Math.min(amount,Math.min(64,unit.getMaxStackSize()));
                amount-=result[i].stackSize;
            }
            return amount==0;
        }
        int add(TileGrandMachine m,World w,Recent recent,int x,int z,long now) {
            for (int i=0;i<TRAY;i++) {
                ItemStack s=seen[i];
                if (s==null) continue;
                ItemStack target=m.passes(s) ? ((State)m.live).result(i,s):null;
                if (target==null) return TileSoloMachine.LACKS;
                if (!fits(target,count[i])) return TileRecipeMachine.FULL;
                pieces+=count[i];
            }
            if (recent==null) return 0;
            outer: for (Toss t:recent.list) {
                if (t==null || drops==loose.length) continue;
                EntityItem e=t.verify(m,w,x,z,now);
                if (e==null) continue;
                ItemStack s=e.getEntityItem();
                for (ItemStack item:seen) if (item==s) return TileRecipeMachine.STOPPED;
                for (int i=0;i<drops;i++) if (loose[i]==e || loose[i].getEntityItem()==s) continue outer;
                if (!plain(s) || !m.passes(s) || s.getItem().hasContainerItem(s)) continue;
                ItemStack target=GT.result(s);
                if (target==null) continue;
                if (!fits(target,1)) return TileRecipeMachine.FULL;
                proof[drops]=t;
                loose[drops++]=e;
                pieces++;
            }
            return 0;
        }
        boolean verified(TileGrandMachine m,World w,int x,int z,long now) {
            for (int i=0;i<drops;i++) if (proof[i].verify(m,w,x,z,now)!=loose[i]) return false;
            return unchanged(m);
        }
        void deliver(TileGrandMachine m) {
            // No callbacks to automation or inventory handlers during this server-thread commit.
            for (int i=0;i<drops;i++) loose[i].setDead();
            for (int i=0;i<TRAY;i++) m.slots[i]=null;
            System.arraycopy(result,0,m.slots,INPUT,OUT);
        }
    }

    @Override void tick(TileSoloMachine base) {
        TileGrandMachine m=(TileGrandMachine)base;
        World w=m.getWorldObj();
        if (w==null || w.isRemote) return;
        if (!(m.live instanceof State)) m.live=new State();
        State st=(State)m.live;
        if (st.busy) return;
        st.busy=true;
        long now=w.getTotalWorldTime();
        try {
            if (m.clock%5==0 && m.tags[TileRecipeMachine.TAG_OUT]!=null && !m.tags[TileRecipeMachine.TAG_OUT].isEmpty()
                && valid(m,w) && TeamScope.mayMine(m.owner,w,m.xCoord,m.zCoord)) m.giveOut();
            if (!m.changed && st.sleep>now && st.sleep-now<=20) return;
            m.changed=false;
            if (!valid(m,w) || now<0 || now>Long.MAX_VALUE-8 || m.own==null
                || m.own.hasKey(NEXT) && !m.own.hasKey(NEXT,4)
                || m.own.hasKey(PAID) && !m.own.hasKey(PAID,3)) {
                st.stop(m,TileRecipeMachine.STOPPED,"Check owner, formation and HV+ core",now);return;
            }
            long due=m.own.getLong(NEXT);
            if (due>now) {
                int paid=m.own.getInteger(PAID);
                if (paid<0 || paid>3 || due-now>INTERVAL[paid] || !m.own.hasKey(PAID,3)) {
                    st.stop(m,TileRecipeMachine.STOPPED,"Check pulse clock",now);return;
                }
                // The load is delivered already. Hold only its short display, never pay a second time.
                m.status=TileRecipeMachine.RUNNING;
                m.level=paid;
                m.used=RATE;
                m.onMagic=paid>0 || m.onMagic;
                return;
            }
            for (ItemStack held:m.held) if (held!=null) { st.stop(m,TileRecipeMachine.FULL,"Clear pending stock",now);return; }
            if (!fittings(m)) { st.stop(m,TileRecipeMachine.UNFINISHED,"Slots 8 and 9 need 64 + 5 clean stainless",now);return; }
            Recent recent=tosses.off?null:tosses.last.get(m.owner);
            if (recent!=null && (now-recent.at>200 || recent.at>now)) recent=null;
            boolean stock=false;
            for (int i=0;i<TRAY;i++) if (m.slots[i]!=null) {stock=true;break;}
            if (!stock && recent==null) { st.stop(m,TileRecipeMachine.IDLE,"Add safe mixed loads in slots 1 to 7",now);return; }
            int[] off=Shape.offset(m.facing,0,1,2);
            int x=m.xCoord+off[0], z=m.zCoord+off[2];
            if (!site(m,w,x,z,false)) { st.stop(m,TileRecipeMachine.STOPPED,"Check claims, air and redstone",now);return; }
            Load load=new Load(m);
            if (!load.okay) { st.stop(m,TileRecipeMachine.STOPPED,"Use plain separate stacks",now);return; }
            int fail=load.add(m,w,recent,x,z,now);
            if (fail!=0) { st.stop(m,fail,fail==TileRecipeMachine.FULL?"Clear whole output load":"Check unsafe input",now);return; }
            if (load.pieces==0) { st.stop(m,TileRecipeMachine.IDLE,"Waiting for a safe load",now);return; }
            if (!valid(m,w) || !site(m,w,x,z,load.drops!=0) || !fittings(m) || m.live!=st
                || w.getTotalWorldTime()!=now || !load.verified(m,w,x,z,now)) {
                st.stop(m,TileRecipeMachine.STOPPED,"Check ownership and stock",now);return;
            }
            int lvl=m.overclock;
            double bill=RATE*INTERVAL[lvl], fee=m.drain(lvl)*INTERVAL[lvl];
            if (lvl>0 && (!(fee>0) || !(m.charge>=fee+(m.eu>=bill?0:bill/TileSoloMachine.EU_PER_CHARGE)))) {
                lvl=0;
                bill=RATE*INTERVAL[0];
                fee=0;
            }
            if (!m.pay(bill,fee)) { st.stop(m,TileRecipeMachine.NO_POWER,"Reserve one whole paid pulse",now);return; }
            load.deliver(m);
            m.own.setLong(NEXT,now+INTERVAL[lvl]);
            m.own.setInteger(PAID,lvl);
            m.status=TileRecipeMachine.RUNNING;
            m.level=lvl;
            m.used=RATE;
            m.onMagic=lvl>0 || m.onMagic;
            st.sleep=0;
            st.note="Pulse paid for "+load.pieces+" items";
            m.changed=true;
            m.saveSoon();
        } catch (RuntimeException | LinkageError unknown) {
            st.stop(m,TileRecipeMachine.STOPPED,"Unsupported load or unavailable permissions",now);
        } finally { st.busy=false; }
    }
}
