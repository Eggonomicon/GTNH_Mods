package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Triple;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.TierEU;
import kubatech.loaders.HTGRLoader;
import kubatech.loaders.item.htgritem.HTGRItem;
import kubatech.tileentity.gregtech.multiblock.MTEHighTempGasCooledReactor;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTModHandler;
import gregtech.common.blocks.ItemMachines;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;

/** GT #12791. The map describes the item chain for NEI. Its virtual entries are never recipes to execute.
 * Use the same sealed barrel convention as #73. A single homogeneous batch per run makes the material
 * and fractional reserve unambiguous. Reject mixed, incomplete, recycled and unregistered items. */
final class GasCooledWork extends SoloWork {
    private static final String SEAL="ValierGas74", CREDIT="ValierGasCredit74", PAID="Paid74";
    private static final int FUEL=ComponentSlots.FIRST+8, MIN=100, MAX=10000, HE=512000, LOW=51200;
    private static final int[] COUNT={273,272,164,162,45,41,30,24,23,20,17,3,2,1,1,1,1};
    private static final String[] STORED={"He","Cold","Water","Hot","Steam","HeOut","ColdOut","WaterOut"};

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static ItemStack pick(ItemList part, int n) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s = part.hasBeenSet() ? part.get(n) : null;
            return plain(s) && s.stackSize == n ? s : null;
        } catch (RuntimeException | LinkageError absent) { return null; }
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            kubatech.api.enums.ItemList k=kubatech.api.enums.ItemList.HighTemperatureGasCooledReactor;
            ItemStack s=k.hasBeenSet() ? k.get(1L) : null;
            if (!plain(s) || s.getItemDamage()!=12791 || s.stackSize!=1 || HTGRLoader.HTGRRecipes==null) return null;
            Object raw=ItemMachines.getMetaTileEntity(s);
            return raw instanceof MTEHighTempGasCooledReactor
                && ((MTEHighTempGasCooledReactor)raw).getRecipeMap()==HTGRLoader.HTGRRecipes ? s : null;
        } catch (RuntimeException | LinkageError missing) { return null; }
    }

    static ItemStack energy() { return pick(ItemList.Hatch_Energy_IV, 1); }
    static ItemStack maintenance() { return pick(ItemList.Hatch_Maintenance, 1); }
    static ItemStack input() { return pick(ItemList.Hatch_Input_IV, 1); }
    static ItemStack output() { return pick(ItemList.Hatch_Output_IV, 1); }
    static ItemStack inputBus() { return pick(ItemList.Hatch_Input_Bus_IV, 1); }
    static ItemStack outputBus() { return pick(ItemList.Hatch_Output_Bus_IV, 1); }

    static ItemStack stock(int i) {
        if (!MachineProfile.gregTech()) return null;
        switch (i) {
            case 0: return new ItemStack(GregTechAPI.sBlockCasings13,1,3);
            case 1: return new ItemStack(GregTechAPI.sBlockCasings10,1,3);
            case 2: return new ItemStack(GregTechAPI.sBlockFrames,1,81);
            case 3: return new ItemStack(GregTechAPI.sBlockCasings13,1,1);
            case 4: return new ItemStack(GregTechAPI.sBlockCasings2,1,15);
            case 5: return new ItemStack(GregTechAPI.sBlockCasings13,1,2);
            case 6: return new ItemStack(GregTechAPI.sBlockCasings2,1,14);
            case 7: return new ItemStack(GregTechAPI.sBlockCasings13,1,0);
            case 8: return new ItemStack(GregTechAPI.sBlockCasings1,1,5);
            case 9: return new ItemStack(GregTechAPI.sBlockCasings13,1,4);
            case 10:return new ItemStack(GregTechAPI.sBlockCasings2,1,13);
            case 11:return new ItemStack(GregTechAPI.sBlockCasings2,1,10);
            case 12:return new ItemStack(GregTechAPI.sBlockCasings2,1,11);
            case 13:return new ItemStack(GregTechAPI.sBlockCasings2,1,6);
            case 14:case 15:return input();
            case 16:return output();
            default:return null;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (donor()==null || energy()==null || maintenance()==null || inputBus()==null || outputBus()==null
                || HTGRItem.TRISO==null || HTGRItem.BURNED_TRISO==null
                || ModBlocks.barrel==null || Item.getItemFromBlock(ModBlocks.barrel)==null) return false;
            for (int i=0;i<COUNT.length;i++) if (!plain(stock(i))) return false;
            Fluid[] fluids={Materials.Helium.getGas(1).getFluid(), GTModHandler.getIC2Coolant(1).getFluid(),
                GTModHandler.getDistilledWater(1).getFluid(), FluidRegistry.getFluid("ic2hotcoolant"),
                Materials.Steam.getGas(1).getFluid()};
            for (int i=0;i<fluids.length;i++) {
                if (fluids[i]==null) return false;
                for (int j=0;j<i;j++) if (fluids[j]==fluids[i]) return false;
            }
            return true;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    private final Fluid helium=Materials.Helium.getGas(1).getFluid(),cold=GTModHandler.getIC2Coolant(1).getFluid(),
        water=GTModHandler.getDistilledWater(1).getFluid(),hot=FluidRegistry.getFluid("ic2hotcoolant"),
        steam=Materials.Steam.getGas(1).getFluid();

    private final ItemStack[] parts=new ItemStack[COUNT.length];
    private final NBTTagCompound[] packed=new NBTTagCompound[4];

    GasCooledWork() {
        for (int i=0;i<parts.length;i++) {
            parts[i]=stock(i);
            if (i<4) packed[i]=parts[i].writeToNBT(new NBTTagCompound());
        }
    }

    /** The game's one-material special case. The fee rounds UP only once per
     * consumed item. Any unused fraction remains attached to that batch. */
    static final class Run {
        final int original,helium,retained,total,spent,due,coolant,water,nativeEU;
        final double credit,remaining,rate;
        final Materials material;
        Run(int n,double before,int he,Materials mat) {
            original=n; credit=before; helium=he; material=mat;
            double balls=n+before;
            double x=1.0-balls/MAX;
            double efficiency=0.1+(1.0-x*x*x)*0.9;
            double converted=balls*0.0014159265358979324*efficiency;
            due=(int)Math.ceil(converted-before);
            remaining=before+due-converted;
            spent=due+(before>0?1:0)-(remaining>0?1:0);
            Triple<Double,Double,Double> f=HTGRItem.getFuelProperties(mat);
            double exponent=1+(f.getRight()-1.0)/MAX*balls;
            double strength=f.getLeft()*Math.pow(1+(f.getMiddle()-1.0)/MAX*balls,exponent);
            int base=(int)(TierEU.RECIPE_IV*0.2);
            nativeEU=(int)(base+base*(1-(double)(he-LOW)/(HE-LOW))*39);
            rate=nativeEU*.95;
            total=(int)((1.0/Math.pow(exponent,2))*(2000+18000*efficiency));
            coolant=(int)(strength*(0.5*(balls-converted)*he/HE));
            water=(int)(strength*(0.1*(balls-converted)*he/HE));
            retained=(int)(he*.9995);
        }

        boolean valid() {
            return original>=MIN && original<=MAX && credit>=0 && credit<1 && original+credit<=MAX
                && helium>=LOW && helium<=HE && nativeEU>0 && nativeEU<=61440 && due>=0 && due<=15
                && spent>=0 && spent<=15 && remaining>=0 && remaining<1 && total>=100 && total<=80000
                && coolant>=0 && coolant<=20000 && water>=0 && water<=4000;
        }

        int steps(int c,int d,int he) {
            int h=Math.min(HE,he);
            int added=c<=0 ? 0 : (int)(total*0.0035000000000000005*(c/(double)coolant)*h/HE);
            return 1+added+(d<=0 ? 0 : (int)(total*0.0015*(d/(double)water)*h/HE));
        }
    }

    private static NBTTagCompound store(ItemStack b) {
        return b.getTagCompound().getCompoundTag(BarrelClicks.ITEM_TAG).getCompoundTag("Store");
    }
    private static boolean exact(NBTTagCompound tag,int n) {return tag.func_150296_c().size()==n;}

    private static NBTTagCompound barrel(ItemStack b,boolean fuel) {
        if (b==null || b.getItem()!=Item.getItemFromBlock(ModBlocks.barrel) || b.stackSize!=1 || b.getMaxStackSize()!=1
            || !b.hasTagCompound() || b.getItemDamage()<(fuel ? BarrelTier.LV : BarrelTier.BASIC)
            || b.getItemDamage()>=BarrelTier.COUNT) return null;
        NBTTagCompound root=b.getTagCompound();
        if (!root.hasKey(BarrelClicks.ITEM_TAG,10) || root.hasKey("BlockEntityTag") || root.hasKey("Channel")
            || root.hasKey("Scope") || root.hasKey("Store") || root.hasKey("ValierHeat73")
            || !fuel && (root.hasKey(SEAL) || root.hasKey(CREDIT))) return null;
        NBTTagCompound tag=root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (!exact(tag,1) || !tag.hasKey("Store",10)) return null;
        NBTTagCompound t=tag.getCompoundTag("Store");
        return t.hasKey("Item",10) && t.hasKey("Amount",4) && exact(t,t.hasKey("Locked",1)?3:2) ? t : null;
    }

    private boolean fits(int i, ItemStack s) {
        if (i<0 || i>=COUNT.length) return false;
        if (i>=4) return plain(s) && s.isItemEqual(parts[i]);
        NBTTagCompound t=barrel(s,false);
        return t!=null && t.getLong("Amount")==COUNT[i] && t.getLong("Amount")<=BarrelTier.stacks(s.getItemDamage())*parts[i].getMaxStackSize()
            && packed[i].equals(t.getCompoundTag("Item"));
    }

    static boolean slot(int id,ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        SoloWork w=GrandWork.of(GrandKind.HTGR);
        if (!(w instanceof GasCooledWork)) return false;
        if (id==FUEL) return inspect(s,HE)!=null;
        int i=id>=0 && id<9 ? id : ComponentSlots.extra(id) ? id-ComponentSlots.FIRST+9 : -1;
        return ((GasCooledWork)w).fits(i,s);
    }

    private boolean shell(TileGrandMachine m) {
        if (m.slots.length!=ComponentSlots.SIZE) return false;
        for (int i=0;i<COUNT.length;i++) {
            ItemStack s=m.slots[ComponentSlots.index(i)];
            if (!fits(i,s) || i>=4 && s.stackSize<COUNT[i]) return false;
            if (i==15 && s==m.slots[ComponentSlots.index(14)]) return false;
        }
        return true;
    }

    private static Run inspect(ItemStack b,int helium) {
        NBTTagCompound contents=barrel(b,true);
        if (contents==null) return null;
        ItemStack one=ItemStack.loadItemStackFromNBT(contents.getCompoundTag("Item"));
        if (!plain(one) || one.getItem()!=HTGRItem.TRISO || one.stackSize!=1
            || !contents.getCompoundTag("Item").equals(one.writeToNBT(new NBTTagCompound()))) return null;
        Materials mat=HTGRItem.getItemMaterial(one);
        if (mat==null || !one.isItemEqual(HTGRItem.createTRISOFuel(mat))) return null;
        long left=contents.getLong("Amount"),cap=BarrelTier.stacks(b.getItemDamage())*one.getMaxStackSize();
        if (left<=0 || left>MAX || left>cap) return null;
        NBTTagCompound root=b.getTagCompound();
        if (root.hasKey(CREDIT) && !root.hasKey(CREDIT,6)) return null;
        double credit=root.getDouble(CREDIT);
        if (!root.hasKey(SEAL)) {
            Run p=new Run((int)left,credit,Math.min(HE,helium),mat);
            return p.valid() ? p : null;
        }
        if (!root.hasKey(SEAL,10)) return null;
        NBTTagCompound t=root.getCompoundTag(SEAL);
        if (!exact(t,t.hasKey("Cargo",10)?5:4) || !t.hasKey("Initial",3) || !t.hasKey("He",3)
            || !t.hasKey("Phase",3) || !t.hasKey("Steps",3)) return null;
        int n=t.getInteger("Initial"),h=t.getInteger("He"),steps=t.getInteger("Steps"),phase=t.getInteger("Phase");
        if (n<MIN || n>MAX || n>cap || h<LOW || h>HE) return null;
        Run p=new Run(n,credit,h,mat);
        if (!p.valid() || n-p.due!=left || steps<1 || steps>=p.total || phase<0 || phase>=19) return null;
        if (t.hasKey("Cargo")) {
            NBTTagCompound cargo=t.getCompoundTag("Cargo");
            if (!exact(cargo,STORED.length)) return null;
            for (String key:STORED) if (!cargo.hasKey(key,3) || cargo.getInteger(key)<0
                || cargo.getInteger(key)>TileGrandMachine.FLUID_CAP) return null;
        }
        return p;
    }

    static boolean supply(TileGrandMachine m, long voltage) {
        return voltage>0 && voltage<=8192 && m.length==9 && m.tier()>=5 && m.tier()<=ItemVoltageCore.MAX
            && m.slots[TileSoloMachine.CORE]!=null && m.slots[TileSoloMachine.CORE].stackSize==1
            && m.mode==0 && m.allowed() && !m.unloaded && !m.isInvalid() && MachineProfile.canRun(m);
    }

    @Override boolean takes(ItemStack[] filter,int mode,ItemStack s) { return false; }
    @Override boolean takes(Fluid f) { return f!=null && (f==helium || f==cold || f==water); }
    @Override boolean ticks() { return true; }
    @Override String[] pages() { return new String[]{HTGRLoader.HTGRRecipes.unlocalizedName}; }
    private static final class Active {
        final TileRecipeMachine.Job job;
        final Run plan;
        final ItemStack packed;
        int until, checked, watch;
        final ItemStack[] installed=new ItemStack[COUNT.length];
        Active(TileRecipeMachine.Job j, Run p, ItemStack b) { job = j; plan = p; packed = b; }
    }

    /** Full stock checks on entry, restore, every second and completion.
     * Edits can invalidate the cached slot identities immediately. Rotate through one
     * complete item check per tick to catch in-place mutations without a dirty event. */
    private boolean hardware(TileGrandMachine m,Active a,boolean edited,boolean full) {
        if (full || a.checked<=0) {
            if (!shell(m)) {a.checked=0;return false;}
            for (int i=0;i<COUNT.length;i++) a.installed[i]=m.slots[ComponentSlots.index(i)];
            a.checked=19;
            return true;
        }
        if (edited) for (int i=0;i<COUNT.length;i++) {
            ItemStack current=m.slots[ComponentSlots.index(i)];
            if (current!=a.installed[i] || current==null || current.stackSize<(i<4?1:COUNT[i])) {
                a.checked=0;
                return hardware(m,a,false,true);
            }
        }
        a.checked--;
        int i=a.watch;
        a.watch=(i+1)%COUNT.length;
        ItemStack active=m.slots[ComponentSlots.index(i)];
        return fits(i,active) && (i<4 || active.stackSize>=COUNT[i]);
    }

    /** The barrel exists in the saved ticket OR slot eighteen. An active cache is never independently returned. */
    private static Active restored(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null || j.extra == null || !j.extra.hasKey(SEAL, 10) || !exact(j.extra, 1)
            || j.out.length != 0 || j.fluid.length != 0 || j.count() != 1 || j.parallel != 1
            || j.done < 1 || j.done >= j.total || j.done != (int)j.done) return null;
        Active a = m.live instanceof Active ? (Active)m.live : null;
        if (a == null || a.job != j) {
            NBTTagCompound data = j.extra.getCompoundTag(SEAL);
            ItemStack b = ItemStack.loadItemStackFromNBT(data);
            Run p = inspect(b,HE);
            if (p == null || !b.getTagCompound().hasKey(SEAL, 10) || b.getTagCompound().getCompoundTag(SEAL).hasKey("Cargo")
                || !data.equals(b.writeToNBT(new NBTTagCompound()))) return null;
            m.live = a = new Active(j, p, b);
        }
        if (j.total != a.plan.total || j.power != a.plan.rate || j.eut != a.plan.nativeEU || j.done != a.packed.getTagCompound().getCompoundTag(SEAL).getInteger("Steps")) return null;
        return a;
    }

    private static Active park(ItemStack source, Run p) {
        ItemStack b = source.copy();
        NBTTagCompound root = b.getTagCompound();
        if (!root.hasKey(SEAL)) {
            store(b).setLong("Amount", p.original - p.due);
            NBTTagCompound ticket = new NBTTagCompound();
            ticket.setInteger("Initial", p.original);
            ticket.setInteger("Steps", 0);
            ticket.setInteger("Phase",0);
            ticket.setInteger("He",p.helium);
            root.setTag(SEAL, ticket);
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.fluid = new FluidStack[0];
        j.chance = j.fluidChance = new int[0];
        j.parallel = 1;
        j.total = p.total;
        j.power = p.rate;
        j.eut = p.nativeEU;
        j.extra = new NBTTagCompound();
        j.extra.setTag(SEAL, b.writeToNBT(new NBTTagCompound()));
        j.done = root.getCompoundTag(SEAL).getInteger("Steps");
        return new Active(j, p, b);
    }

    private static void stamp(Active a, int steps, int phase) {
        a.packed.getTagCompound().getCompoundTag(SEAL).setInteger("Phase", phase);
        a.job.extra.getCompoundTag(SEAL).getCompoundTag("tag").getCompoundTag(SEAL).setInteger("Phase", phase);
        a.job.done = steps;
        a.packed.getTagCompound().getCompoundTag(SEAL).setInteger("Steps", steps);
        // ItemStack.writeToNBT normally shares this tag. Keep both views in sync even on a defensive copy.
        a.job.extra.getCompoundTag(SEAL).getCompoundTag("tag").getCompoundTag(SEAL).setInteger("Steps", steps);
    }

    private static int tank(FluidStack[] tanks, Fluid f) {
        for (int i = 0; i < tanks.length; i++) {
            FluidStack s = tanks[i];
            if (s != null && s.tag == null && s.getFluid() == f && s.amount > 0 && s.amount <= TileGrandMachine.FLUID_CAP) return i;
        }
        return -1;
    }

    private static int amount(FluidStack[] tanks, Fluid f) {
        int i = tank(tanks, f);
        return i < 0 ? 0 : tanks[i].amount;
    }

    private boolean fluids(TileGrandMachine m) {
        for (int k = 0; k < 2; ++k) {
            FluidStack[] tanks = k == 0 ? m.fluidIn : m.fluidOut;
            for (int i = 0; i < tanks.length; i++) {
                FluidStack s = tanks[i];
                if (s == null) continue;
                if (tank(tanks, s.getFluid()) != i || !(takes(s.getFluid()) || k == 1 && (s.getFluid() == hot || s.getFluid() == steam))) return false;
            }
        }
        return true;
    }

    private Fluid type(int i) { return i==0 || i==5 ? helium : i==1 || i==6 ? cold : i==2 || i==7 ? water : i==3 ? hot : steam; }

    private static FluidStack[] simulation(FluidStack[] tanks) {
        FluidStack[] copy = new FluidStack[tanks.length];
        for (int i = 0; i < copy.length; ++i) if (tanks[i] != null) copy[i] = tanks[i].copy();
        return copy;
    }

    /** Break recovery may bring both inlet and outlet buffers. Move all eight amounts once, never overwrite. */
    private boolean unpack(TileGrandMachine m, ItemStack b) {
        NBTTagCompound ticket = b.getTagCompound().getCompoundTag(SEAL);
        if (!ticket.hasKey("Cargo")) return true;
        NBTTagCompound cargo = ticket.getCompoundTag("Cargo");
        FluidStack[] trialIn = simulation(m.fluidIn), trialOut = simulation(m.fluidOut);
        boolean changed = m.changed;
        try {
            for (int i = 0; i < STORED.length; ++i) {
                int n = cargo.getInteger(STORED[i]);
                if (n > 0 && m.add(i < 3 ? trialIn : trialOut, new FluidStack(type(i), n), n, true) != n) return false;
            }
        } finally {
            m.changed = changed;
        }
        for (int i = 0; i < STORED.length; ++i) {
            int n = cargo.getInteger(STORED[i]);
            if (n > 0) m.add(i < 3 ? m.fluidIn : m.fluidOut, new FluidStack(type(i), n), n, true);
        }
        ticket.removeTag("Cargo");
        m.saveSoon();
        return true;
    }

    /** Only the paid ticket can reconstruct a packed barrel, once. No items are spawned by the worker. */
    static void broken(TileGrandMachine m) {
        if (!MachineProfile.gregTech() || m.job == null || m.job.extra == null || !m.job.extra.hasKey(SEAL, 10)) return;
        SoloWork worker = GrandWork.of(GrandKind.HTGR);
        if (!(worker instanceof GasCooledWork)) return;
        Active a = restored(m);
        if (a == null) return;
        int spare = m.slots.length>FUEL && m.slots[FUEL]==null ? FUEL : outputBay(m);
        if (spare < 0) return;
        GasCooledWork w = (GasCooledWork)worker;
        ItemStack b = a.packed.copy();
        if (w.fluids(m)) {
            NBTTagCompound cargo = new NBTTagCompound();
            for (int i = 0; i < STORED.length; ++i) cargo.setInteger(STORED[i], amount(i < 3 ? m.fluidIn : m.fluidOut, w.type(i)));
            b.getTagCompound().getCompoundTag(SEAL).setTag("Cargo", cargo);
            java.util.Arrays.fill(m.fluidIn, null);
            java.util.Arrays.fill(m.fluidOut, null);
        }
        m.job = null;
        m.live = null;
        m.slots[spare] = b;
    }


    private static boolean loaded(TileGrandMachine m) {
        World w=m.getWorldObj();
        if (w==null || w.isRemote || w.provider==null || m.yCoord<0 || m.yCoord+9>=w.getActualHeight()
            || m.facing<2 || m.facing>5 || m.length!=9 || m.checkIn!=0 || m.unloaded || m.isInvalid()) return false;
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-4*f.offsetX,z=m.zCoord-4*f.offsetZ;
        int dx=f.offsetX==0?7:4,dz=f.offsetZ==0?7:4;
        return w.checkChunksExist(x-dx,m.yCoord,z-dz,x+dx,m.yCoord+9,z+dz);
    }

    /** 56 interior rows. Inspect the whole cavity on entry and restoration, then one row a tick by the
     * world's clock, so that short runs one after another still cover all of it. */
    private static boolean clear(TileGrandMachine m,Active a,boolean full) {
        World w=m.getWorldObj();
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int n=full || a.until<0 ? 56 : 1;
        for (int k=0;k<n;k++) {
            int row=n==56?k:(int)(w.getTotalWorldTime()%56);
            int d=1+row%7,y=m.yCoord+1+row/7,x=m.xCoord-d*f.offsetX,z=m.zCoord-d*f.offsetZ;
            for (int i=-6;i<=6;i++) if (!w.isAirBlock(x+i*f.offsetZ,y,z-i*f.offsetX)) {
                a.until=-1;
                return false;
            }
        }
        a.until=0;
        return true;
    }

    private static int outputBay(TileGrandMachine m) {
        for (int i=9;i<18;i++) if (m.slots[i]==null) return i;
        return -1;
    }

    /** Drain is a pause and return. No time, charge, EU or spent product changes here. */
    private void drain(TileGrandMachine m, Active a) {
        m.status = TileRecipeMachine.FULL;
        if (a != null && m.slots[FUEL] != null) return;
        FluidStack[] test = simulation(m.fluidOut);
        boolean changed = m.changed;
        try {
            for (FluidStack s : m.fluidIn) if (s != null && m.add(test, s, s.amount, true) < s.amount) return;
        } finally {
            m.changed = changed;
        }
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack s = m.fluidIn[i];
            if (s == null) continue;
            m.add(m.fluidOut, s, s.amount, true);
            m.fluidIn[i] = null;
        }
        if (a != null) {
            m.slots[FUEL] = a.packed.copy();
            m.job = null;
            m.live = null;
        }
        m.saveSoon();
        m.status = TileRecipeMachine.IDLE;
        m.changed = false;
    }


    private static void finish(TileGrandMachine m,Active a) {
        ItemStack b=a.packed.copy();
        NBTTagCompound root=b.getTagCompound();
        root.removeTag(SEAL);
        if (a.plan.remaining>0) root.setDouble(CREDIT,a.plan.remaining);
        else root.removeTag(CREDIT);
        if (a.plan.spent>0) {
            ItemStack burned=HTGRItem.createBurnedTRISOFuel(a.plan.material);
            burned.stackSize=a.plan.spent;
            m.slots[outputBay(m)]=burned;
        }
        m.slots[FUEL]=b;
        m.finished++;
        m.job=null;
        m.live=null;
        m.changed=true;
    }

    private static void use(TileGrandMachine m,Fluid f,int n) {
        if (n<=0) return;
        int i=tank(m.fluidIn,f);
        if ((m.fluidIn[i].amount-=n)==0) m.fluidIn[i]=null;
    }

    private static boolean room(TileGrandMachine m,Fluid f,int amount) {
        return amount<=0 || m.add(m.fluidOut,new FluidStack(f,amount),amount,false)==amount;
    }

    private boolean pairRoom(TileGrandMachine m,int hotOut,int steamOut) {
        if (!room(m,hot,hotOut) || !room(m,steam,steamOut)) return false;
        if (hotOut<=0 || steamOut<=0 || tank(m.fluidOut,hot)>=0 || tank(m.fluidOut,steam)>=0) return true;
        // Two new materials cannot both reserve the first empty output tank.
        int free=0;
        for (FluidStack s:m.fluidOut) if (s==null && ++free==2) return true;
        return false;
    }

    @Override String note(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return null;
        TileGrandMachine m=(TileGrandMachine)t;
        if (m.mode==1) return "Drain returns fluids and the paused barrel";
        if (m.status==TileRecipeMachine.FULL) return "Clear hot coolant, steam and one item output";
        if (m.status==TileSoloMachine.LACKS) return "Check both trays and the open 13 x 7 chamber";
        if (m.status==TileSoloMachine.BETTER_CORE) return "IV core. Raise helium or add energy hatches";
        if (m.status==TileRecipeMachine.IDLE) return "Load one TRISO barrel and helium";
        return m.job==null ? "Check the barrel and its seals" : (int)Math.ceil(m.job.power)+" EU/t. Optional coolant and distilled water";
    }

    @Override void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m=(TileGrandMachine)t;
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.kind()!=GrandKind.HTGR || m.isInvalid()) return;
        long now=w.getTotalWorldTime();
        if (m.own.hasKey(PAID,4) && m.own.getLong(PAID)==now) return;
        int status=m.status;
        m.level=0;
        m.used=0;
        m.onMagic=false;
        if (!m.changed && m.clock%20!=0 && (status==TileRecipeMachine.IDLE || status==TileRecipeMachine.FULL
            || status==TileSoloMachine.LACKS || status==TileSoloMachine.BETTER_CORE)) return;
        boolean edited=m.changed;
        m.changed=false;
        m.status=TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || !MachineProfile.canRun(m) || m.mode<0 || m.mode>1
            || m.overclock<0 || m.overclock>3 || m.redstone<0 || m.redstone>2
            || m.slots.length!=ComponentSlots.SIZE || m.holding || !fluids(m)) return;
        boolean fresh=m.job==null;
        ItemStack b=m.slots[FUEL];
        if (fresh && b==null && m.mode==0) {m.status=TileRecipeMachine.IDLE;return;}
        m.status=TileSoloMachine.LACKS;
        if (!loaded(m) || !m.allowed()) return;
        boolean resume=!(m.live instanceof Active) || !m.own.hasKey(PAID,4) || m.own.getLong(PAID)!=now-1;
        Active a=fresh?null:restored(m);
        if (!fresh && (a==null || b!=null)) return;
        boolean sealed=b!=null && b.hasTagCompound() && b.getTagCompound().hasKey(SEAL);
        if (sealed) {
            if (inspect(b,HE)==null) return;
            if (!unpack(m,b)) {m.status=TileRecipeMachine.FULL;return;}
        }
        if (m.mode==1) {
            if (fresh && amount(m.fluidIn,helium)+amount(m.fluidIn,cold)+amount(m.fluidIn,water)==0) {
                m.status=TileRecipeMachine.IDLE;
                return;
            }
            drain(m,a);
            return;
        }
        int he=amount(m.fluidIn,helium);
        boolean start=fresh && !sealed;
        m.status=TileRecipeMachine.IDLE;
        if (start && he<LOW) return;
        Run p=fresh ? inspect(b,he):a.plan;
        if (p==null || !start && he<p.retained) return;
        if (!supply(m,8192L) || p.nativeEU>8192L*m.amps()) {m.status=TileSoloMachine.BETTER_CORE;return;}
        m.status=TileRecipeMachine.FULL;
        if (p.spent>0 && outputBay(m)<0) return;
        if (!Double.isFinite(m.charge) || !Double.isFinite(m.eu) || m.charge<0 || m.eu<0) return;
        if (fresh) a=park(b,p);
        int level=m.overclock;
        if (level>0 && m.charge<m.drain(level)) level=0;
        int phase=a.packed.getTagCompound().getCompoundTag(SEAL).getInteger("Phase");
        int done=(int)a.job.done;
        int c=amount(m.fluidIn,cold),d=amount(m.fluidIn,water);
        int spentC=0,spentD=0,loss=start?p.helium-p.retained:0;
        // Keep the existing 19ths on old tickets. 48 pump steps now cost 19 base ticks. Clamp all feed and output
        // to the actual number of executed steps, including the last partial burst.
        int paid=0;
        for (int lane=0;lane<=level && done<p.total;lane++) {
            int lastDone=done,lastPhase=phase,lastC=spentC,lastD=spentD;
            phase+=48;
            while (phase>=19 && done<p.total) {
                int cc=Math.min(c-spentC,p.coolant),dd=Math.min(d-spentD,p.water);
                done=Math.min(p.total,done+p.steps(cc,dd,he-loss));
                spentC+=cc;
                spentD+=dd;
                phase-=19;
            }
            // A peak four-lane water return may not fit even in an empty steam tank.
            if (spentD*160>m.fluidCap()) {
                if (lane==0) return;
                done=lastDone; phase=lastPhase; spentC=lastC; spentD=lastD;
                break;
            }
            paid=lane;
        }
        int output=spentD*160;
        if (!pairRoom(m,spentC,output)) return;
        // A run right behind the last one goes on with the running checks.
        boolean along=fresh && m.own.hasKey(PAID,4) && m.own.getLong(PAID)==now-1;
        if (along) a.until=0;
        boolean whole=!along && (fresh || resume);
        if (!hardware(m,a,edited,whole) || !clear(m,a,whole)) {m.status=TileSoloMachine.LACKS;return;}
        if (!m.pay(p.rate,paid==0?0:m.drain(paid))) {m.status=TileRecipeMachine.NO_POWER;return;}
        m.own.setLong(PAID,now);
        if (fresh) {
            m.slots[FUEL]=null;
            m.job=a.job;
            m.live=a;
        }
        use(m,helium,loss);
        use(m,cold,spentC);
        use(m,water,spentD);
        if (spentC>0) m.add(m.fluidOut,new FluidStack(hot,spentC),spentC,true);
        if (output>0) m.add(m.fluidOut,new FluidStack(steam,output),output,true);
        m.level=paid;
        m.status=TileRecipeMachine.RUNNING;
        if (done==p.total) finish(m,a);
        else stamp(a,done,phase);
        m.saveSoon();
    }
}
