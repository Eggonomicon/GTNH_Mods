package com.valier.tweaks.machine;

import net.minecraft.block.Block;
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
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.pollution.Pollution;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbineGas;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbinePlasma;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GlassTier;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbineBase;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbineSteam;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbineHPSteam;
import gregtech.common.tileentities.machines.multi.xlturbines.MTEXLTurbineSCSteam;

/** Twelve physical rotors. The packed service parts are read in place, never consumed.
 * One metered call to the front per tick. Only accepted output commits a packet. */
final class XLTurbineWork extends GrandWork {
    private static final int ROTORS=12, WEAR=8*1002;
    private static final int[] COUNT={440,100,36,34,20,16};
    private static final int[] GAS={346,76,104,80,20,16};
    private static final int[] PLASMA={352,72,100,36,32,16};
    private static final long MAX_PLASMA=10000000000000000L;
    private static int[] counts(GrandKind k) {
        return k==GrandKind.XL_PLASMA ? PLASMA:k==GrandKind.XL_GAS ? GAS:COUNT;
    }
    private static final String KEY="XL76";
    // Ordinary returns 1/160, dense returns 10000/1601 per real mB.
    private static final int UNIT=160*1601;
    private static final int MAX_YIELD=100000000;
    private final GrandKind kind;
    private final ItemStack[] parts=new ItemStack[COUNT.length];
    // Numeric item IDs can change between worlds. Compare the barrel to the active registry.
    private final int packed;
    private final int[] amounts;
    private final MTEHatchMuffler filter;
    private final MTEXLTurbineBase model;
    private final FluidStack water;

    static int tier(GrandKind k) { return PowerRules.xl(k); }

    private static boolean plain(ItemStack s) {
        return s!=null && s.getItem()!=null && !s.hasTagCompound() && s.stackSize>0
            && s.stackSize<=Math.min(64,s.getMaxStackSize());
    }

    private static ItemStack pick(ItemList part) {
        ItemStack s=part.hasBeenSet()?part.get(1L):null;
        return plain(s) && s.stackSize==1?s:null;
    }

    static ItemStack donor() { return donor(GrandKind.XL_STEAM); }
    static ItemStack input() { return input(GrandKind.XL_STEAM); }
    static ItemStack output() { return output(GrandKind.XL_STEAM); }
    static ItemStack maintenance() { return pick(ItemList.Hatch_Maintenance); }
    static ItemStack dynamo() { return dynamo(GrandKind.XL_STEAM); }
    static ItemStack input(GrandKind k) {
        if (k==GrandKind.XL_GAS) return pick(ItemList.Hatch_Input_LuV);
        if (k==GrandKind.XL_PLASMA || k==GrandKind.XL_SC) return pick(ItemList.Hatch_Input_ZPM);
        if (k==GrandKind.XL_HP) return pick(ItemList.Hatch_Input_IV);
        return k==GrandKind.XL_STEAM?pick(ItemList.Hatch_Input_EV):null;
    }
    static ItemStack output(GrandKind k) {
        if (k==GrandKind.XL_PLASMA || k==GrandKind.XL_SC) return pick(ItemList.Hatch_Output_ZPM);
        if (k==GrandKind.XL_HP) return pick(ItemList.Hatch_Output_IV);
        return k==GrandKind.XL_STEAM?pick(ItemList.Hatch_Output_EV):null;
    }
    static ItemStack dynamo(GrandKind k) {
        if (k==GrandKind.XL_GAS) return pick(ItemList.Hatch_Dynamo_LuV);
        if (k==GrandKind.XL_PLASMA || k==GrandKind.XL_SC) return pick(ItemList.Hatch_Dynamo_ZPM);
        if (k==GrandKind.XL_HP) return pick(ItemList.Hatch_Dynamo_IV);
        return k==GrandKind.XL_STEAM?pick(ItemList.Hatch_Dynamo_EV):null;
    }

    static ItemStack gearbox() { return casing(Casings.SteelGearBoxCasing); }
    static ItemStack muffler() {
        ItemStack s=pick(ItemList.Hatch_Muffler_LuV);
        return s!=null && ItemMachines.getMetaTileEntity(s) instanceof MTEHatchMuffler ? s:null;
    }

    static ItemStack donor(GrandKind k) {
        if (!MachineProfile.gregTech() || tier(k)==0) return null;
        try {
            ItemStack s;
            Class<?> expected;
            int id;
            if (k==GrandKind.XL_PLASMA) {
                s=pick(ItemList.PlasmaTurbineXL);
                expected=MTEXLTurbinePlasma.class;
                id=MetaTileEntityIDs.PlasmaTurbineXL.ID;
                if (id!=15523) return null;
            } else if (k==GrandKind.XL_GAS) {
                s=pick(ItemList.GasTurbineXL);
                expected=MTEXLTurbineGas.class;
                id=MetaTileEntityIDs.GasTurbineXL.ID;
                if (id!=15522) return null;
            } else if (k==GrandKind.XL_SC) {
                s=pick(ItemList.SCSteamTurbineXL);
                expected=MTEXLTurbineSCSteam.class;
                id=MetaTileEntityIDs.SCSteamTurbineXL.ID;
                if (id!=15521) return null;
            } else if (k==GrandKind.XL_HP) {
                s=pick(ItemList.HPSteamTurbineXL);
                expected=MTEXLTurbineHPSteam.class;
                id=MetaTileEntityIDs.HPSteamTurbineXL.ID;
                if (id!=15520) return null;
            } else {
                s=pick(ItemList.SteamTurbineXL);
                expected=MTEXLTurbineSteam.class;
                id=MetaTileEntityIDs.SteamTurbineXL.ID;
                if (id!=15519) return null;
            }
            if (s==null || s.getItemDamage()!=id) return null;
            Object a=ItemMachines.getMetaTileEntity(s);
            if (a==null || a.getClass()!=expected) return null;
            MTEXLTurbineBase g=(MTEXLTurbineBase)a;
            return g.getSpeedMultiplier()==16 && g.getTurbineDamageMultiplier()==1
                && g.maxAmperesOut()==16 && g.minCasingAmount()==(k==GrandKind.XL_PLASMA?330:k==GrandKind.XL_GAS?340:372) ? s:null;
        } catch (RuntimeException | LinkageError missing) { return null; }
    }

    private static ItemStack casing(Casings c) {
        return new ItemStack(c.getBlock(),1,c.getBlockMeta());
    }

    static ItemStack stock(int i) {return stock(GrandKind.XL_STEAM,i);}
    static ItemStack stock(GrandKind k,int i) {
        if (!MachineProfile.gregTech() || tier(k)==0) return null;
        if (k==GrandKind.XL_PLASMA) {
            if (i==0) return casing(Casings.ReinforcedPlasmaTurbineCasing);
            if (i==1) return casing(Casings.TungstensteelPipeCasing);
            if (i==2) return casing(Casings.NaquadahCoilBlock);
            if (i==3) return new ItemStack(GregTechAPI.sBlockGlass1,1,0);
            if (i==4) return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.TungstenSteel.mMetaItemSubID);
        }
        if (k==GrandKind.XL_GAS) {
            if (i==0) return casing(Casings.ReinforcedGasTurbineCasing);
            if (i==3) return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.StainlessSteel.mMetaItemSubID);
        }
        if (k==GrandKind.XL_SC) {
            if (i==0) return casing(Casings.ReinforcedSCTurbineCasing);
            if (i==1) return casing(Casings.BlackPlutoniumItemPipeCasing);
            if (i==3) return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.Naquadah.mMetaItemSubID);
        }
        if (k==GrandKind.XL_HP) {
            if (i==0) return casing(Casings.ReinforcedHPSteamTurbineCasing);
            if (i==1) return casing(Casings.TitaniumPipeCasing);
            if (i==3) return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.Titanium.mMetaItemSubID);
        }
        switch (i) {
            case 0:return casing(Casings.ReinforcedSteamTurbineCasing);
            case 1:return casing(Casings.SteelPipeCasing);
            case 2:return new ItemStack(GregTechAPI.sBlockGlass1,1,0);
            case 3:return new ItemStack(GregTechAPI.sBlockFrames,1,Materials.Steel.mMetaItemSubID);
            case 4:return casing(Casings.MVSolenoidSuperconductorCoil);
            case 5:return casing(Casings.TurbineShaft);
            default:return null;
        }
    }

    static boolean available() { return available(GrandKind.XL_STEAM); }
    static boolean available(GrandKind k) {
        if (!MachineProfile.gregTech()) return false;
        try {
            if (donor(k)==null || input(k)==null || k!=GrandKind.XL_GAS && output(k)==null || maintenance()==null || dynamo(k)==null
                || ModBlocks.barrel==null || Item.getItemFromBlock(ModBlocks.barrel)==null) return false;
            for (int i=0;i<COUNT.length;i++) if (!plain(stock(k,i))) return false;
            if (k==GrandKind.XL_PLASMA && (!plain(gearbox()) || RecipeMaps.plasmaFuels==null)) return false;
            if (k==GrandKind.XL_GAS && (muffler()==null || !plain(gearbox()) || RecipeMaps.gasTurbineFuels==null)) return false;
            if (k==GrandKind.XL_SC && FluidRegistry.getFluid("supercriticalsteam")==null) return false;
            if ((k==GrandKind.XL_HP || k==GrandKind.XL_SC) && FluidRegistry.getFluid("ic2superheatedsteam")==null) return false;
            FluidStack a=Materials.Steam.getGas(1),b=GTModHandler.getDistilledWater(1);
            return a!=null && b!=null && a.getFluid()!=null && b.getFluid()!=null && a.getFluid()!=b.getFluid()
                && a.tag==null && b.tag==null;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }

    XLTurbineWork(GrandKind k) {
        kind=k;
        amounts=counts(k);
        packed=k==GrandKind.XL_PLASMA?3:k==GrandKind.XL_GAS?4:2;
        filter=k==GrandKind.XL_GAS?(MTEHatchMuffler)ItemMachines.getMetaTileEntity(muffler()):null;
        model=(MTEXLTurbineBase)ItemMachines.getMetaTileEntity(donor(k));
        water=GTModHandler.getDistilledWater(1);
        for (int i=0;i<parts.length;i++) {
            parts[i]=stock(k,i);
        }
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

    private static boolean glass(ItemStack s) {
        if (!plain(s)) return false;
        Block b=Block.getBlockFromItem(s.getItem());
        Integer tier=b==null?null:GlassTier.getGlassBlockTier(b,s.getItemDamage());
        return tier!=null && tier>=3;
    }

    private static boolean packedGlass(ItemStack b,int n) {
        if (b==null || !b.hasTagCompound()) return false;
        NBTTagCompound cell=b.getTagCompound().getCompoundTag(BarrelClicks.ITEM_TAG)
            .getCompoundTag("Store").getCompoundTag("Item");
        ItemStack one=ItemStack.loadItemStackFromNBT(cell);
        return glass(one) && one.stackSize==1 && barrel(b,n,one.getMaxStackSize(),one.writeToNBT(new NBTTagCompound()));
    }

    private static int size(ItemStack s) {
        if (s==null || s.stackSize!=1 || !s.hasTagCompound() || !(s.getItem() instanceof MetaGeneratedTool)
            || !MTEXLTurbineBase.isValidTurbine(s)) return 0;
        long damage=MetaGeneratedTool.getToolDamage(s);
        return damage>=0 && damage<MetaGeneratedTool.getToolMaxDamage(s) ? MTEXLTurbineBase.getTurbineSize(s):0;
    }

    static boolean slot(int id,ItemStack s) {return slot(GrandKind.XL_STEAM,id,s);}
    static boolean slot(MachineKind which,int id,ItemStack s) {
        if (!(which instanceof GrandKind) || PowerRules.xl(which)==0) return false;
        if (!MachineProfile.gregTech() || s==null) return false;
        try {
            if (id>=0 && id<TileRecipeMachine.IN || id>=ComponentSlots.FIRST && id<ComponentSlots.FIRST+3)
                return size(s)>0;
            if (!ComponentSlots.extra(id)) return false;
            int i=id-ComponentSlots.FIRST-3;
            if (i==(which==GrandKind.XL_PLASMA?3:2)) return which==GrandKind.XL_GAS ? packedGlass(s,GAS[i]):glass(s);
            ItemStack a=stock((GrandKind)which,i);
            int n=counts((GrandKind)which)[i];
            return plain(a) && (n>64 ? barrel(s,n,a.getMaxStackSize(),a.writeToNBT(new NBTTagCompound()))
                : plain(s) && s.isItemEqual(a));
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private boolean stock(TileGrandMachine m) {
        for (int i=0;i<parts.length;i++) {
            ItemStack s=m.slots[ComponentSlots.index(ROTORS+i)];
            if (i==2 && kind==GrandKind.XL_GAS) {
                if (!packedGlass(s,amounts[i])) return false;
            } else if (i<packed) {
                if (!barrel(s,amounts[i],parts[i].getMaxStackSize(),parts[i].writeToNBT(new NBTTagCompound()))) return false;
            } else if (s==null || s.stackSize!=amounts[i] || !(i==(kind==GrandKind.XL_PLASMA?3:2)?glass(s):plain(s) && s.isItemEqual(parts[i]))) return false;
        }
        return true;
    }

    private static ItemStack rotor(TileGrandMachine m,int i) { return m.slots[ComponentSlots.index(i)]; }
    private static int match(TileGrandMachine m) {
        int size=0;
        Materials mat=null;
        for (int i=0;i<ROTORS;i++) {
            ItemStack s=rotor(m,i);
            int n=size(s);
            if (n<1 || n>4) return 0;
            Materials t=MetaGeneratedTool.getPrimaryMaterial(s);
            if (i==0) {size=n;mat=t;}
            if (mat==null || t!=mat || n!=size) return 0;
            for (int j=0;j<i;j++) if (s==rotor(m,j)) return 0;
        }
        return size;
    }

    // Identify a genuine registered GT, IC2 or MFR steam. A superheated line never feeds this machine.
    private int steam(Fluid f) {
        if (f==null || FluidRegistry.getFluid(f.getName())!=f) return 0;
        if (kind==GrandKind.XL_SC) {
            if (f==FluidRegistry.getFluid("supercriticalsteam")) return 1;
            return Materials.DenseSupercriticalSteam!=null && Materials.DenseSuperheatedSteam!=null
                && f==Materials.DenseSupercriticalSteam.getGas(1).getFluid()?1000:0;
        }
        if (kind==GrandKind.XL_HP) {
            if (f==FluidRegistry.getFluid("ic2superheatedsteam")) return 1;
            return Materials.DenseSuperheatedSteam!=null && Materials.DenseSteam!=null
                && f==Materials.DenseSuperheatedSteam.getGas(1).getFluid()?1000:0;
        }
        if (f==Materials.Steam.getGas(1).getFluid()) return 1;
        if ("densesteam".equals(f.getName()) && Materials.DenseSteam!=null
            && Materials.DenseSteam.getGas(1).getFluid()==f) return 1000;
        if (!"ic2steam".equals(f.getName()) && !"steam".equals(f.getName())) return 0;
        String u=f.getUnlocalizedName(new FluidStack(f,1));
        return "ic2.fluidSteam".equals(u) || "fluid.mfr.steam.still.name".equals(u) || "fluid.steam".equals(u) ? 1:0;
    }

    private FluidStack exhaust(int factor) {
        if (kind==GrandKind.XL_SC) return factor==1000?Materials.DenseSuperheatedSteam.getGas(1)
            :new FluidStack(FluidRegistry.getFluid("ic2superheatedsteam"),1);
        if (kind==GrandKind.XL_HP) return (factor==1000?Materials.DenseSteam:Materials.Steam).getGas(1);
        return water;
    }
    // Native plasma names use the suffix after "plasma.". Refuse unknown or
    // non-cooled outputs rather than burning a fluid and voiding its return.
    private static Fluid cooled(Fluid f) {
        if (f==null) return null;
        String name=f.getName();
        if (!name.startsWith("plasma.") || name.length()<=7) return null;
        String base=name.substring(7);
        Fluid result=FluidRegistry.getFluid(base);
        if (result==null) result=FluidRegistry.getFluid("molten."+base);
        return result==null || result==f || result.getName().startsWith("plasma.") ? null:result;
    }

    // Consult the registered backend on each quote. Do not execute a fuel display recipe.
    private int value(Fluid f) {
        if (f==null) return 0;
        Integer known=values.get(f);
        if (known!=null) return known;
        int v=look(f);
        if (v>0) values.put(f,v);
        return v;
    }
    /** What a unit of each fuel is worth, once found: asked every tick. */
    private final java.util.Map<Fluid,Integer> values=new java.util.concurrent.ConcurrentHashMap<>();
    private int look(Fluid f) {
        boolean plasma=kind==GrandKind.XL_PLASMA;
        if (!plasma && kind!=GrandKind.XL_GAS) return steam(f);
        if (f==null || f==FluidRegistry.WATER || FluidRegistry.getFluid(f.getName())!=f) return 0;
        if (plasma ? cooled(f)==null : f==Materials.Benzene.getFluid(1).getFluid() || steam(f)>0) return 0;
        FluidStack query=new FluidStack(f,1);
        GTRecipe row=plasma?RecipeMaps.plasmaFuels.getBackend().findFuel(query)
            :RecipeMaps.gasTurbineFuels.getBackend().findFuel(query);
        if (row==null || !row.mEnabled || row.mHidden || row.mFakeRecipe || row.mSpecialValue<=0
            || row.mSpecialItems!=null || row.mFluidOutputs.length!=0 || row.mOutputs.length>1
            || row.mInputs.length+row.mFluidInputs.length!=1) return 0;
        if (row.mInputs.length==1 && (row.mInputs[0]==null || row.mInputs[0].stackSize!=1)) return 0;
        if (row.mOutputs.length==1 && (row.mInputs.length!=1 || row.mOutputs[0]==null || row.mOutputs[0].stackSize!=1
            || !ItemList.Cell_Empty.isStackEqual(row.mOutputs[0],false,false))) return 0;
        FluidStack actual=LiquidFuels.FuelCell.fluid(row);
        return actual!=null && actual.tag==null && actual.getFluid()==f ? row.mSpecialValue:0;
    }

    @Override String[] pages() {
        if (kind==GrandKind.XL_PLASMA) return new String[]{RecipeMaps.plasmaFuels.unlocalizedName};
        return kind==GrandKind.XL_GAS ? new String[]{RecipeMaps.gasTurbineFuels.unlocalizedName}:new String[0];
    }
    @Override boolean takes(Fluid f) { return value(f)>0; }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) { return false; }
    @Override boolean ticks() { return true; }
    @Override String note(TileSoloMachine m) {
        if (m.status==TileSoloMachine.ROTOR) return "Fit 12 matching GT turbine rotors";
        if (m.status==TileSoloMachine.BETTER_CORE) return "Needs core tier "+tier(kind)+" or better";
        if (m.status==TileRecipeMachine.UNFINISHED) return "Check all six service stacks";
        if (kind==GrandKind.XL_GAS) return "GT gas except benzene. Leave all four vents open";
        if (m.status==TileRecipeMachine.FULL) return "Check front output and return tank";
        if (kind==GrandKind.XL_PLASMA) return "GT plasma in, cooled fluid out";
        if (kind==GrandKind.XL_SC) return "Supercritical in, superheated out";
        if (kind==GrandKind.XL_HP) return "Superheated in, steam out";
        return "Steam in, distilled water out";
    }

    /** Inventory identity is cheap. Resolve the GT stacks on entry, on replacement,
     * once per second and before rotor damage. */
    private static final class Rack {
        final ItemStack[] seen=new ItemStack[ComponentSlots.COUNT];
        int due,mode=-1;
        long last=Long.MIN_VALUE;
        TurbineStatCalculator stats;
        // What the rotors do on this setting, read when they or it change.
        float efficiency,optimum,gasEU;
    }

    private boolean hardware(TileGrandMachine m,Rack r,long now) {
        boolean check=r.last!=now-1 || r.due<=0 || r.stats==null;
        for (int i=0;i<r.seen.length;i++) {
            ItemStack s=rotor(m,i);
            if (s==null || s.stackSize!=(i<ROTORS+packed?1:amounts[i-ROTORS])) {
                m.status=i<ROTORS?TileSoloMachine.ROTOR:TileRecipeMachine.UNFINISHED;
                return false;
            }
            if (s!=r.seen[i]) check=true;
        }
        if (check) {
            m.status=TileRecipeMachine.UNFINISHED;
            if (!stock(m)) return false;
            m.status=TileSoloMachine.ROTOR;
            int grade=match(m);
            if (grade==0) return false;
            ItemStack first=rotor(m,0);
            r.stats=new TurbineStatCalculator((MetaGeneratedTool)first.getItem(),first);
            r.mode=-1;
            for (int i=0;i<r.seen.length;i++) r.seen[i]=rotor(m,i);
            r.due=19;
            return true;
        }
        r.due--;
        return true;
    }

    private static boolean loaded(TileGrandMachine m,World w,ForgeDirection d) {
        int y=m.yCoord;
        if (m.length!=9 || m.checkIn!=0 || m.unloaded || y<0 || y+8>=w.getActualHeight()) return false;
        int x=m.xCoord-4*d.offsetX,z=m.zCoord-4*d.offsetZ;
        return w.checkChunksExist(x-4,y,z-4,x+4,y+8,z+4) && w.blockExists(m.xCoord+d.offsetX,y,m.zCoord+d.offsetZ);
    }

    private static boolean vents(TileGrandMachine m,World w,ForgeDirection d) {
        int y=m.yCoord+9;
        if (y>=w.getActualHeight()) return false;
        for (int h=2;h<=6;h+=4) for (int a=-2;a<=2;a+=4) {
            int x=m.xCoord-h*d.offsetX+a*d.offsetZ,z=m.zCoord-h*d.offsetZ-a*d.offsetX;
            if (!w.blockExists(x,y,z) || !w.isAirBlock(x,y,z)) return false;
        }
        return true;
    }

    private static long maxPackets(TileEntity te,long packets) {
        if (te instanceof IGregTechTileEntity) {
            Object a=((IGregTechTileEntity)te).getMetaTileEntity();
            if (a instanceof MTECable) return Math.min(packets,((MTECable)a).mAmperage);
        }
        return te instanceof IBasicEnergyContainer
            ? Math.min(packets,((IBasicEnergyContainer)te).getInputAmperage()) : packets;
    }

    private static ItemStack[] worn(TileGrandMachine m,long damage) {
        if (match(m)==0) return null;
        ItemStack[] copy=new ItemStack[ROTORS];
        for (int i=0;i<ROTORS;i++) {
            ItemStack s=copy[i]=rotor(m,i).copy();
            if (damage>Long.MAX_VALUE-MetaGeneratedTool.getToolDamage(s)
                || !((MetaGeneratedTool)s.getItem()).doDamage(s,damage)) return null;
        }
        return copy;
    }

    private static int available(TileGrandMachine m,Fluid type) {
        int n=0;
        for (FluidStack s:m.fluidIn) if (s!=null && s.getFluid()==type)
            n+=Math.min(m.fluidCap()-n,s.amount);
        return n;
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

    static long surge(long lane,long prior) {
        long speed=Math.max(0,Math.min(lane,prior));
        return Math.min(lane,speed+Math.max(10L,(lane-speed)/100L));
    }

    @Override void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m=(TileGrandMachine)t;
        World w=m.getWorldObj();
        if (w==null || w.isRemote || m.isInvalid() || m.kind()!=kind) return;
        long now=w.getTotalWorldTime();
        if (m.ampTick==now || m.own.hasKey(KEY,4) && m.own.getLong(KEY)==now) return;
        m.ampTick=now;
        PowerLedger l=m.ledger();
        int status=m.status;
        l.sent=l.rotorLimit=0;
        m.onMagic=false;
        m.used=m.level=0;
        if (!m.changed && m.clock%20!=0 && (status==TileRecipeMachine.IDLE || status==TileRecipeMachine.FULL
            || status==TileSoloMachine.ROTOR || status==TileSoloMachine.BETTER_CORE || status==TileRecipeMachine.UNFINISHED)) return;
        m.changed=false;
        m.status=TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || !MachineProfile.canRun(m) || m.job!=null || m.holding
            || m.facing<2 || m.facing>5 || m.mode<0 || m.mode>1 || m.redstone<0 || m.redstone>2
            || m.overclock<0 || m.overclock>3 || m.slots.length!=ComponentSlots.SIZE
            || !Double.isFinite(m.charge) || m.charge<0 || m.charge>m.chargeCap()) return;
        NBTTagCompound own=m.own;
        long balance=own.getLong("XLFuel76"), rem=own.getInteger("XLWater76");
        int priorWear=own.getInteger("XLWear76");
        boolean plasma=kind==GrandKind.XL_PLASMA;
        if (balance<0 || balance>=(plasma?MAX_PLASMA:MAX_YIELD*1000L) || rem<0 || rem>=UNIT || priorWear<0 || priorWear>=WEAR) return;
        Fluid type=null;
        boolean gas=kind==GrandKind.XL_GAS;
        int factor=gas || plasma?own.getInteger("XLValue79"):1;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack f=m.fluidIn[i];
            if (f==null) continue;
            int q=value(f.getFluid());
            if (q==0 || f.tag!=null || f.amount<=0 || f.amount>m.fluidCap()) return;
            for (int j=0;j<i;j++) if (m.fluidIn[j]==f) return;
            if (type==null) {type=f.getFluid();factor=q;}
        }
        m.status=TileRecipeMachine.IDLE;
        if (type==null && balance<1000000) return;
        m.status=TileSoloMachine.BETTER_CORE;
        int tier=m.tier();
        if (tier<tier(kind) || tier>ItemVoltageCore.MAX || m.volts()!=ItemVoltageCore.volts(tier)
            || m.slots[TileSoloMachine.CORE]==null || m.slots[TileSoloMachine.CORE].stackSize!=1) return;
        m.status=TileRecipeMachine.UNFINISHED;
        ForgeDirection d=ForgeDirection.getOrientation(m.facing);
        if (!loaded(m,w,d) || !m.allowed() || gas && !vents(m,w,d)) return;
        Rack r=m.live instanceof Rack ? (Rack)m.live:new Rack();
        m.live=r;
        if (!hardware(m,r,now)) return;
        m.status=TileSoloMachine.ROTOR;
        boolean loose=m.mode==1;
        if (r.mode!=m.mode) {
            TurbineStatCalculator stat=r.stats;
            r.efficiency=gas?loose?stat.getLooseGasEfficiency():stat.getGasEfficiency():loose?stat.getLooseSteamEfficiency():stat.getSteamEfficiency();
            r.optimum=(float)(gas?loose?stat.getOptimalLooseGasFlow():stat.getOptimalGasFlow():loose?stat.getOptimalLooseSteamFlow():stat.getOptimalSteamFlow());
            r.gasEU=(float)stat.getOptimalGasEUt();
            r.mode=m.mode;
        }
        float efficiency=r.efficiency;
        double flow=model.getSpeedMultiplier()*r.optimum;
        long per=(long)((kind==GrandKind.XL_STEAM ? 500000.0:1000000.0)*efficiency*PowerWork.GAIN);
        if (gas) {
            if (factor<1) return;
            // GT caps an over-rich fuel at the rotor's single gas optimum for one mB.
            if (r.gasEU<factor) {
                flow=1;
                per=(long)(r.gasEU*PowerWork.GAIN*1000000.0);
            } else {
                flow=(long)(model.getSpeedMultiplier()*(r.optimum/factor));
                per=(long)(1000000.0*efficiency*PowerWork.GAIN*factor);
            }
        }
        if (plasma) {
            if (factor<1) return;
            TurbineStatCalculator stat=r.stats;
            efficiency=loose?stat.getLoosePlasmaEfficiency():stat.getPlasmaEfficiency();
            float optimum=loose?stat.getOptimalLoosePlasmaFlow():stat.getOptimalPlasmaFlow();
            // GT uses a whole number of millibuckets over *twenty* ticks. It
            // scales power down on weak plasma and rounds before boosting.
            int euPerTurbine=Math.round(stat.getOptimalPlasmaEUt());
            long units=(long)(model.getSpeedMultiplier()*optimum*20/(double)factor);
            if (euPerTurbine<=0 || units<=0 || units>Integer.MAX_VALUE) return;
            float heat=factor*.005f, loss=Math.min(1.0F,heat*heat/euPerTurbine);
            long rated=(long)(factor/20D*units);
            if (rated<=0 || rated>Integer.MAX_VALUE) return;
            long gross=(long)(efficiency*rated);
            if (gross<=0 || gross>Integer.MAX_VALUE) return;
            long net=(long)(loss*gross);
            flow=units/20.0;
            per=(long)(net*PowerWork.GAIN*20000000.0/units);
        }
        if (!(flow>0) || !Double.isFinite(flow) || !Float.isFinite(efficiency) || per<=0
            || per>(plasma?MAX_PLASMA:gas?MAX_YIELD*1000L:MAX_YIELD)
            || model.damageFactorLow<=0 || !Float.isFinite(model.damageFactorHigh)) return;
        long rate=Math.min(m.volts()*16,(long)(flow*PowerWork.RUSH*per/1000000.0));
        if (rate<=0 || rate>Integer.MAX_VALUE) return;
        l.rotorLimit=rate;
        boolean continuing=own.hasKey(KEY,4) && own.getLong(KEY)==now-1;
        long prior=continuing?own.getLong("XLRun76"):0;
        long target=surge(rate,prior);
        int phase=0;
        if (plasma) {
            phase=continuing?own.getInteger("XLPhase80"):0;
            if (phase<0 || phase>=20 || prior<0 || prior>Integer.MAX_VALUE) return;
            // Immediate downward clamp. No unpaid generation on coast-down.
            long speed=Math.min(rate,prior);
            target=phase==0?Math.min(rate,speed+Math.max(200L,(rate-speed)/5)):speed;
            if (target<=0) return;
        }
        long unit=gas || plasma?per:per*factor;
        long condensate=gas ? 0 : kind==GrandKind.XL_STEAM ? (factor==1000?1600000L:1601L):UNIT;
        if (kind!=GrandKind.XL_STEAM && rem!=0) return;
        FluidStack out=gas?null:plasma?(type==null?null:new FluidStack(cooled(type),1)):exhaust(factor);
        if (!gas && type!=null && (out==null || out.getFluid()==null || out.tag!=null || out.getFluid()==type)) return;
        int stock=0;
        if (gas && type!=null) stock=available(m,type);
        else if (type!=null && balance<target*1000000L) {
            int room=m.add(m.fluidOut,out,m.fluidCap(),false);
            m.status=TileRecipeMachine.FULL;
            if (room<0 || room>m.fluidCap()) return;
            if (room>0) stock=(int)Math.min(available(m,type),((room+1L)*UNIT-1-rem)/condensate);
            if (stock<=0 && balance<1000000L) return;
        }
        // Limit the offer before multiplication, even on an extreme plasma.
        long unitsToQuote=Math.min((long)stock,1+target*1000000L/unit);
        long ordinary=Math.min(target,(balance+unitsToQuote*unit)/1000000L);
        m.status=TileRecipeMachine.IDLE;
        if (ordinary<=0) return;
        long amps=1+(ordinary-1)/m.volts(), v=ordinary/amps;
        long base=amps*v;
        int level=PowerRules.boost(m.overclock,m.charge,m.drain(m.overclock));
        m.status=TileRecipeMachine.FULL;
        int x=m.xCoord+d.offsetX,y=m.yCoord,z=m.zCoord+d.offsetZ;
        TileEntity te=w.getTileEntity(x,y,z);
        if (te==null || te==m || te.isInvalid() || te.getWorldObj()!=w || te.xCoord!=x || te.yCoord!=y || te.zCoord!=z
            || TileSoloMachine.of(te)==m) return;
        long packets=maxPackets(te,amps*(1+level));
        if (packets<1) return;
        // GT rolls half the time per rotor per 1002 productive ticks. Loose skips a further quarter.
        // Keep the expected load as eighths on the shaft. Replacing rotors cannot clear it.
        long load=(long)(Math.min(base,packets*v)/(PowerWork.GAIN*PowerWork.RUSH))/5;
        long damage=(long)Math.min((float)load/model.damageFactorLow,Math.pow(load,model.damageFactorHigh));
        long wear=priorWear+damage*(gas || !plasma && loose?3:4);
        ItemStack[] copies=null;
        if (wear>=WEAR && (copies=worn(m,wear/WEAR))==null) {
            m.status=TileSoloMachine.ROTOR;
            return;
        }
        long sent=Math.min(v*packets,GridEnergy.pushRated(te,d,v*packets,v,packets));
        if (sent<=0) return;
        // No multiplier on rejected packets. The first lane spends steam, subsequent lanes spend magic.
        long due=Math.min(base,sent)*1000000L;
        int paid=(int)((sent-1)/base);
        int used=balance>=due?0:(int)(1+(due-balance-1)/unit);
        if (used>0) {
            debit(m,type,used);
            rem+=used*condensate;
            if (rem>=UNIT) m.add(m.fluidOut,out,(int)(rem/UNIT),true);
        }
        if (copies!=null) for (int i=0;i<ROTORS;i++) {
            ItemStack s=copies[i].stackSize==0?null:copies[i];
            m.slots[ComponentSlots.index(i)]=s;
        }
        if (plasma) own.setInteger("XLPhase80",(phase+1)%20);
        if (gas || plasma) own.setInteger("XLValue79",factor);
        if (gas) {
            if (++l.exhaust>=20) {
                l.exhaust=0;
                if (GTMod.proxy.mPollution) {
                    int p=4*Math.max(0,filter.calculatePollutionReduction(1000));
                    if (p>0) Pollution.addPollution(w,m.xCoord>>4,m.zCoord>>4,p);
                }
            }
        }
        r.last=now;
        own.setLong(KEY,now);
        own.setLong("XLRun76",Math.min(target,base));
        own.setLong("XLFuel76",balance+used*unit-due);
        own.setInteger("XLWater76",(int)(rem%UNIT));
        own.setInteger("XLWear76",(int)(wear%WEAR));
        if (paid>0) m.charge=Math.max(0,m.charge-m.drain(paid));
        m.level=paid;
        m.onMagic=paid>0;
        m.status=TileRecipeMachine.RUNNING;
        l.sent=sent;
        m.saveSoon();
    }
}