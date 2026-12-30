package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.tileentities.machines.multi.MTEUniversalChemicalFuelEngine;

/** #15535. Only the first accepted packet ignites a batch. A paid batch owns
 * its energy balance, independent of the next liquid in either tank. */
final class UniversalWork extends GrandWork {
    private static final int[] STOCK={114,72,39,20,12,10};
    private static final String LAST="TrifoldAt84", CREDIT="TrifoldCredit84";
    private static final String ADDITIVE="combustionpromotor";
    private static final int MAX_BATCH=4_000_000;
    private final ItemStack[] parts=new ItemStack[STOCK.length];
    private final MTEHatchMuffler filter;
    private final Fluid promoter;

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }

    private static ItemStack pick(ItemList part) {
        ItemStack s=part.hasBeenSet()?part.get(1L):null;
        return plain(s) && s.stackSize==1?s:null;
    }

    static ItemStack input() { return pick(ItemList.Hatch_Input_LuV); }
    static ItemStack maintenance() { return pick(ItemList.Hatch_Maintenance); }
    static ItemStack muffler() {
        ItemStack s=pick(ItemList.Hatch_Muffler_LuV);
        return s!=null && ItemMachines.getMetaTileEntity(s) instanceof MTEHatchMuffler ? s:null;
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s=pick(ItemList.UniversalChemicalFuelEngine);
            return s!=null && MetaTileEntityIDs.UniversalChemicalFuelEngine.ID==15535 && s.getItemDamage()==15535
                && ItemMachines.getMetaTileEntity(s) instanceof MTEUniversalChemicalFuelEngine ? s:null;
        } catch (RuntimeException | LinkageError missing) { return null; }
    }

    private static ItemStack casing(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }

    static ItemStack stock(int i) {
        if (!MachineProfile.gregTech()) return null;
        switch (i) {
            case 0:return casing(Casings.StableTitaniumMachineCasing);
            case 1:return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.Polytetrafluoroethylene.mMetaItemSubID);
            case 2:return casing(Casings.ChemicallyInertMachineCasing);
            case 3:return casing(Casings.EngineIntakeCasing);
            case 4:return casing(Casings.TitaniumPipeCasing);
            case 5:return casing(Casings.TitaniumFireboxCasing);
            case 6:return pick(ItemList.Hatch_Dynamo_LuV);
            default:return null;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (donor()==null || maintenance()==null || input()==null || muffler()==null || dynamo(stock(6))==null
                || ModBlocks.barrel==null || Item.getItemFromBlock(ModBlocks.barrel)==null
                || RecipeMaps.dieselFuels==null || RecipeMaps.gasTurbineFuels==null || RecipeMaps.rocketFuels==null
                || FluidRegistry.getFluid(ADDITIVE)==null) return false;
            for (int i=0;i<STOCK.length;i++) if (!plain(stock(i))) return false;
            return true;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    UniversalWork() {
        promoter=FluidRegistry.getFluid(ADDITIVE);
        filter=(MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler());
        for (int i=0;i<parts.length;i++) parts[i]=stock(i);
    }

    private static MTEHatchDynamo dynamo(ItemStack s) {
        if (!plain(s) || s.stackSize!=1) return null;
        Object raw=ItemMachines.getMetaTileEntity(s);
        if (raw==null || raw.getClass()!=MTEHatchDynamo.class
            && !raw.getClass().getName().equals("tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti")) return null;
        MTEHatchDynamo d=(MTEHatchDynamo)raw;
        long a=d.maxAmperesOut();
        return d.mTier>=6 && d.mTier<=ItemVoltageCore.MAX && d.maxEUOutput()==ItemVoltageCore.volts(d.mTier)
            && (a==1 || a==4 || a==16 || a==64) ? d:null;
    }

    static int amps(TileGrandMachine m) {
        MTEHatchDynamo d=dynamo(m.slots[6]);
        return d!=null && d.mTier==m.tier()?(int)Math.min(16,d.maxAmperesOut()):0;
    }

    private static boolean barrel(ItemStack b, int n, int limit, NBTTagCompound unit) {
        if (b==null || b.getItem()!=Item.getItemFromBlock(ModBlocks.barrel) || b.stackSize!=1 || b.getMaxStackSize()!=1
            || !b.hasTagCompound() || b.getItemDamage()<BarrelTier.BASIC || b.getItemDamage()>=BarrelTier.COUNT
            || n>(long)BarrelTier.stacks(b.getItemDamage())*limit) return false;
        NBTTagCompound r=b.getTagCompound();
        if (!r.hasKey(BarrelClicks.ITEM_TAG,10) || r.hasKey("BlockEntityTag") || r.hasKey("Channel") || r.hasKey("Store")
            || r.hasKey("Scope") || r.hasKey("ValierHeat73") || r.hasKey("ValierGas74") || r.hasKey("ValierGasCredit74")) return false;
        NBTTagCompound tag=r.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (tag.func_150296_c().size()!=1 || !tag.hasKey("Store",10)) return false;
        NBTTagCompound t=tag.getCompoundTag("Store");
        return t.hasKey("Item",10) && t.hasKey("Amount",4) && t.func_150296_c().size()==(t.hasKey("Locked",1)?3:2)
            && t.getLong("Amount")==n && unit.equals(t.getCompoundTag("Item"));
    }

    static boolean slot(int i,ItemStack s) {
        if (!MachineProfile.gregTech() || i<0 || i>6 || s==null) return false;
        try {
            if (i==6) return dynamo(s)!=null;
            ItemStack a=stock(i);
            return plain(a) && (i<2?barrel(s,STOCK[i],a.getMaxStackSize(),a.writeToNBT(new NBTTagCompound()))
                :plain(s) && s.isItemEqual(a));
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private boolean ready(TileGrandMachine m) {
        for (int i=0;i<parts.length;i++) {
            ItemStack s=m.slots[i];
            if (i<2) {
                // Numeric item IDs can change on world switch. Resolve the unit in this world's registry.
                if (!barrel(s,STOCK[i],parts[i].getMaxStackSize(),parts[i].writeToNBT(new NBTTagCompound()))) return false;
            } else if (!plain(s) || s.stackSize!=STOCK[i] || !s.isItemEqual(parts[i])) return false;
        }
        return m.slots[7]==null && m.slots[8]==null;
    }

    private static final class Fuel {
        final int cv;
        final boolean rocket;
        final Fluid fluid;
        Fuel(Fluid f,int value,boolean r) {fluid=f;cv=value;rocket=r;}
    }

    private static Fuel fuel(Fluid f) {
        if (f==null || f==FluidRegistry.WATER || f==FluidRegistry.getFluid(ADDITIVE)
            || f!=FluidRegistry.getFluid(f.getName())) return null;
        FluidStack query=new FluidStack(f,1);
        GTRecipe r=RecipeMaps.dieselFuels.getBackend().findFuel(query);
        if (r==null) r=RecipeMaps.gasTurbineFuels.getBackend().findFuel(query);
        boolean rocket=r==null;
        if (rocket) r=RecipeMaps.rocketFuels.getBackend().findFuel(query);
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mSpecialValue<=0 || r.mSpecialItems!=null
            || r.mFluidOutputs.length!=0 || r.mOutputs.length>1 || r.mInputs.length+r.mFluidInputs.length!=1) return null;
        if (r.mInputs.length==1 && (r.mInputs[0]==null || r.mInputs[0].stackSize!=1)) return null;
        if (r.mOutputs.length==1 && (r.mInputs.length!=1 || r.mOutputs[0]==null || r.mOutputs[0].stackSize!=1
            || !ItemList.Cell_Empty.isStackEqual(r.mOutputs[0],false,false))) return null;
        FluidStack row=LiquidFuels.FuelCell.fluid(r);
        return row!=null && row.getFluid()==f && row.amount>0 && row.tag==null ? new Fuel(f,r.mSpecialValue,rocket):null;
    }

    static boolean intake(TileGrandMachine m,FluidStack s) {
        if (s==null || s.tag!=null || s.amount<=0 || !m.pours(s.getFluid())) return false;
        Fluid p=FluidRegistry.getFluid(ADDITIVE);
        if (s.getFluid()==p) return true;
        for (FluidStack f:m.fluidIn) if (f!=null && f.getFluid()!=p && f.getFluid()!=s.getFluid()) return false;
        return true;
    }

    @Override boolean ticks() { return true; }
    @Override boolean takes(Fluid f) { return f!=null && (f==promoter || fuel(f)!=null); }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {return false;}
    @Override String[] pages() {
        return new String[]{RecipeMaps.dieselFuels.unlocalizedName,RecipeMaps.gasTurbineFuels.unlocalizedName,
            RecipeMaps.rocketFuels.unlocalizedName};
    }
    @Override String note(TileSoloMachine m) {
        if (m.status==TileRecipeMachine.UNFINISHED) return "Check six service stacks and top vent";
        if (m.status==TileSoloMachine.BETTER_CORE) return "Match a LuV+ core and dynamo";
        if (m.status==TileRecipeMachine.FULL) return "Needs a rated front receiver";
        return "One diesel, gas or rocket fuel plus combustion promoter";
    }

    // .277 floors its exp efficiency in ten-thousandths. Preserve the native
    // integer division, then award the host's 10% premium over ten paid ticks.
    private static final class Lot {
        final long raw,rate;
        final int amount,add;
        final Fuel fuel;
        Lot(Fuel f,int n,int p) {
            fuel=f;amount=n;add=p;
            int pct=(int)(Math.exp(-(f.rocket?.005:.04)*n/p)*1.5*10000);
            raw=(long)n*f.cv*(f.rocket?3:1)/20;
            long nominal=(raw/10000)*pct+(raw%10000)*pct/10000;
            rate=nominal*22/10;
        }
        NBTTagCompound receipt() {
            NBTTagCompound t=new NBTTagCompound();
            t.setString("Fuel",fuel.fluid.getName());
            t.setInteger("N",amount);t.setInteger("P",add);t.setInteger("CV",fuel.cv);
            t.setBoolean("Rocket",fuel.rocket);
            t.setLong("Left",rate*10);
            return t;
        }
    }

    private static Lot paid(TileGrandMachine m,NBTTagCompound t) {
        int n=t.getInteger("N"), p=t.getInteger("P");
        if (!t.hasKey("N",3) || !t.hasKey("P",3) || !t.hasKey("Fuel",8) || !t.hasKey("CV",3)
            || !t.hasKey("Rocket",1) || !t.hasKey("Left",4) || n<1 || p<1 || n>MAX_BATCH || p>MAX_BATCH) return null;
        // No map scans or price recalculation while an already paid lot is
        // discharging. Rebuild the quote on reload. The cached object never
        // contains the spendable balance, only a historical price ceiling.
        Lot a=m.live instanceof Lot?(Lot)m.live:null;
        if (a==null) {
            Fuel f=fuel(FluidRegistry.getFluid(t.getString("Fuel")));
            if (f==null) return null;
            a=new Lot(f,n,p);
        }
        if (a.amount!=n || a.add!=p || !a.fuel.fluid.getName().equals(t.getString("Fuel"))
            || a.fuel.cv!=t.getInteger("CV") || a.fuel.rocket!=t.getBoolean("Rocket")) return null;
        long left=t.getLong("Left");
        return left>0 && left<=a.rate*10?a:null;
    }

    private Lot next(TileGrandMachine m,long cap) {
        Fluid type=null;
        int n=0,p=0;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack s=m.fluidIn[i];
            if (s==null) continue;
            for (int j=0;j<i;j++) if (m.fluidIn[j]==s) return null;
            Fluid f=s.getFluid();
            if (f==null || s.amount<=0 || s.amount>m.fluidCap() || s.tag!=null) return null;
            if (f==promoter) p+=Math.min(MAX_BATCH-p,s.amount);
            else {
                if (type!=null && f!=type) return null;
                type=f;
                n+=Math.min(MAX_BATCH-n,s.amount);
            }
        }
        if (n<=0 || p<=0) return null;
        Fuel f=fuel(type);
        if (f==null) return null;
        Lot a=new Lot(f,n,p);
        if (a.rate<=0) return null;
        if (a.rate>cap) {
            // Bound the committed charge to roughly one service window. A
            // rounded-up additive has to be present and is actually consumed.
            int use=Math.max(1,(int)(n*(cap/(double)a.rate)));
            int dose=(int)((use*(long)p+n-1)/n);
            a=new Lot(f,use,dose);
        }
        return a.rate>0?a:null;
    }

    private static void debit(TileGrandMachine m,Fluid fuel,int n) {
        for (int i=0;i<m.fluidIn.length && n>0;i++) {
            FluidStack s=m.fluidIn[i];
            if (s==null || s.getFluid()!=fuel) continue;
            int used=Math.min(n,s.amount);
            n-=used;
            s.amount-=used;
            if (s.amount==0) m.fluidIn[i]=null;
        }
    }

    private static long maxPackets(TileEntity te,long packets) {
        if (te instanceof IGregTechTileEntity) {
            Object a=((IGregTechTileEntity)te).getMetaTileEntity();
            if (a instanceof MTECable) return Math.min(packets,((MTECable)a).mAmperage);
        }
        return te instanceof IBasicEnergyContainer
            ? Math.min(packets,((IBasicEnergyContainer)te).getInputAmperage()) : packets;
    }

    private static boolean loaded(TileGrandMachine m,World w,ForgeDirection d) {
        int y=m.yCoord,x=m.xCoord-4*d.offsetX,z=m.zCoord-4*d.offsetZ;
        if (m.length!=9 || m.checkIn!=0 || m.unloaded || y<0 || y+7>=w.getActualHeight()) return false;
        int dx=3+Math.abs(d.offsetX), dz=3+Math.abs(d.offsetZ);
        if (!w.checkChunksExist(x-dx,y,z-dz,x+dx,y+7,z+dz)) return false;
        // Adjacent input checks can inspect any side of the controller.
        if (!w.checkChunksExist(m.xCoord-2,y,m.zCoord-2,m.xCoord+2,y+1,m.zCoord+2)) return false;
        return w.isAirBlock(m.xCoord-7*d.offsetX,y+7,m.zCoord-7*d.offsetZ);
    }

    @Override void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m=(TileGrandMachine)t;
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.isInvalid() || m.kind()!=GrandKind.UNIVERSAL_ENGINE) return;
        long now=w.getTotalWorldTime();
        NBTTagCompound own=m.own;
        if (m.ampTick==now || own.hasKey(LAST,4) && own.getLong(LAST)==now) return;
        m.ampTick=now;
        int status=m.status;
        m.level=0;m.used=0;m.onMagic=false;
        PowerLedger ledger=m.ledger();
        ledger.sent=ledger.rotorLimit=0;
        if (!m.changed && m.clock%20!=0 && (status==TileRecipeMachine.IDLE || status==TileRecipeMachine.FULL
            || status==TileRecipeMachine.UNFINISHED || status==TileSoloMachine.BETTER_CORE)) return;
        boolean look=m.changed || m.clock%20==0 || status!=TileRecipeMachine.RUNNING; // its parts, once a second
        m.changed=false;
        m.status=TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || !MachineProfile.canRun(m) || m.job!=null || m.holding
            || m.facing<2 || m.facing>5 || m.mode!=0 || m.redstone<0 || m.redstone>2
            || m.overclock<0 || m.overclock>3 || m.slots.length!=TileSoloMachine.SLOTS
            || !Double.isFinite(m.charge) || m.charge<0 || m.charge>m.chargeCap()) return;
        m.status=TileRecipeMachine.IDLE;
        boolean active=own.hasKey(CREDIT);
        if (!active) {
            boolean any=false;
            for (FluidStack stack:m.fluidIn) if (stack!=null && stack.getFluid()!=promoter) {any=true;break;}
            if (!any) return;
        }
        m.status=TileSoloMachine.BETTER_CORE;
        int amps=amps(m);
        long voltage=m.volts(),cap=voltage*amps;
        if (amps<=0 || voltage!=ItemVoltageCore.volts(m.tier()) || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE])
            || m.slots[TileSoloMachine.CORE].stackSize!=1) return;
        m.status=TileRecipeMachine.IDLE;
        if (active && !own.hasKey(CREDIT,10)) return;
        NBTTagCompound receipt=active?own.getCompoundTag(CREDIT):null;
        Lot lot=active?paid(m,receipt):next(m,cap);
        if (lot==null) return;
        long left=active?receipt.getLong("Left"):lot.rate*10;
        long budget=Math.min(left,Math.min(cap,lot.rate));
        m.status=TileRecipeMachine.UNFINISHED;
        ForgeDirection d=ForgeDirection.getOrientation(m.facing);
        if (look && !ready(m) || !loaded(m,w,d) || !m.allowed()) return;
        int x=m.xCoord+d.offsetX,y=m.yCoord,z=m.zCoord+d.offsetZ;
        m.status=TileRecipeMachine.FULL;
        TileEntity te=w.getTileEntity(x,y,z);
        if (te==null || te==m || te.isInvalid() || te.getWorldObj()!=w || te.xCoord!=x || te.yCoord!=y || te.zCoord!=z
            || TileSoloMachine.of(te)==m) return;
        long lane=1+(budget-1)/voltage,v=budget/lane,base=lane*v;
        int level=PowerRules.boost(m.overclock,m.charge,m.drain(m.overclock));
        long packets=maxPackets(te,lane*(1+level));
        if (packets<1) return;
        long sent=Math.min(v*packets,GridEnergy.pushRated(te,d,v*packets,v,packets));
        if (sent<=0) return;
        if (!active) {
            debit(m,lot.fuel.fluid,lot.amount);
            debit(m,promoter,lot.add);
            receipt=lot.receipt();
            own.setTag(CREDIT,receipt);
        }
        long due=Math.min(base,sent);
        if (left==due) own.removeTag(CREDIT);
        else receipt.setLong("Left",left-due);
        m.live=left==due?null:lot;
        own.setLong(LAST,now);
        int paid=(int)((sent-1)/base);
        if (paid>0) m.charge=Math.max(0,m.charge-m.drain(paid));
        m.level=paid;m.onMagic=paid>0;m.status=TileRecipeMachine.RUNNING;
        ledger.sent=sent;
        m.saveSoon();
        if (!active && GTMod.proxy.mPollution) {
            int p=filter.calculatePollutionReduction((int)Math.sqrt(lot.raw));
            if (p>0) Pollution.addPollution(w,m.xCoord>>4,m.zCoord>>4,p);
        }
    }
}
