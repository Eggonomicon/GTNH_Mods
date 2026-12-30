package com.valier.tweaks.machine;

import static gregtech.api.util.GTRecipeConstants.EXPLODE;
import static gregtech.api.util.GTRecipeConstants.ON_FIRE;

import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/** Food routes with native dynamic microwave checks and a per-machine service ticket. */
final class KitchenWork extends SoloWork {
    private final boolean cold;
    private static final FluidStack[] DRY = new FluidStack[0];
    private static final String DAY = "Day", REMAINING = "Portions", SERVICE = "Service";
    private static final String[] LABEL = {"duct tape", "iron screw", "steel screw", "small iron gear",
        "fine copper wire", "LV motor"};

    KitchenWork(SoloKind k) {
        if (k != SoloKind.RAY_OVEN && k != SoloKind.FROST_PARLOUR) throw new IllegalArgumentException();
        cold = k == SoloKind.FROST_PARLOUR;
    }

    @Override
    String[] pages() {
        return new String[]{(cold ? RecipeMaps.iceCreamMachineRecipes : RecipeMaps.microwaveRecipes).unlocalizedName};
    }

    static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= s.getMaxStackSize()
            && !s.hasTagCompound();
    }

    private static ItemStack service(int i) {
        switch (i) {
            case 0: return ItemList.Duct_Tape.get(1L);
            case 1: return GTOreDictUnificator.get(OrePrefixes.screw, Materials.Iron, 1L);
            case 2: return GTOreDictUnificator.get(OrePrefixes.screw, Materials.Steel, 1L);
            case 3: return GTOreDictUnificator.get(OrePrefixes.gearGtSmall, Materials.Iron, 1L);
            case 4: return GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Copper, 1L);
            case 5: return ItemList.Electric_Motor_LV.get(1L);
            default: return null;
        }
    }

    private static boolean match(ItemStack s, ItemStack type) {
        return plain(s) && type != null && s.isItemEqual(type);
    }

    @Override
    boolean takes(ItemStack[] filters, int mode, ItemStack s) {
        if (!plain(s)) return false;
        if (!cold) return s.getItem() == Items.book || RecipeMaps.microwaveRecipes.containsInput(s);
        if (match(s, ItemList.Credit_Greg_Gold.get(1L))) return true;
        for (int i = 0; i < LABEL.length; i++) if (match(s, service(i))) return true;
        return false;
    }

    @Override
    String note(TileSoloMachine m) {
        if (!cold) return "One plain microwave input type. Unsafe loads wait.";
        if (m.tier() < 2) return "Needs MV";
        NBTTagCompound d = m.parlour;
        if (d == null || m.getWorldObj() == null || d.getLong(DAY) != m.getWorldObj().getTotalWorldTime()/24000L)
            return "Insert two Greg gold credits";
        int r = d.getInteger(SERVICE), left = d.getInteger(REMAINING);
        if (left <= 0) return "Sold out until the next world day";
        if (r >= 0 && r < LABEL.length) return "Service with " + LABEL[r] + " + two credits";
        return "Two Greg gold credits | " + left + " orders left";
    }

    private static TileRecipeMachine.Job stop(TileSoloMachine m, int state) {
        m.why = state;
        return null;
    }

    static boolean order(GTRecipe r) {
        return r != null && r.mEnabled && !r.mFakeRecipe && r.mDuration > 0 && r.mDuration <= 1000000 && r.mOutputs != null
            && r.mOutputs.length == 1 && r.mOutputs[0] != null && r.mOutputs[0].getItem() != null
            && r.mOutputs[0].stackSize > 0 && r.mOutputs[0].stackSize <= r.mOutputs[0].getMaxStackSize()
            && r.mInputs != null && r.mInputs.length == 1 && r.mInputs[0] != null
            && (r.mFluidInputs == null || r.mFluidInputs.length == 0)
            && (r.mFluidOutputs == null || r.mFluidOutputs.length == 0)
            && r.getOutputChance(0) == 10000 && !r.getMetadataOrDefault(EXPLODE,false)
            && !r.getMetadataOrDefault(ON_FIRE,false);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.getWorldObj() == null || m.getWorldObj().isRemote) return null;
        if (m.tier() < (cold ? 2 : 1)) return stop(m,TileSoloMachine.BETTER_CORE);
        return cold ? scoop(m) : heat(m);
    }

    private static int find(TileSoloMachine m, ItemStack target, int count) {
        for (int i=0;i<TileRecipeMachine.IN;i++) if (match(m.slots[i],target) && m.slots[i].stackSize>=count) return i;
        return -1;
    }

    private static void consume(TileSoloMachine m, int i, int n) {
        if ((m.slots[i].stackSize -= n) == 0) m.slots[i] = null;
    }

    private static TileRecipeMachine.Job scoop(TileSoloMachine m) {
        ItemStack coin = ItemList.Credit_Greg_Gold.get(2L);
        int wallet = find(m,coin,2);
        if (wallet < 0) return stop(m,TileSoloMachine.LACKS);
        long day=m.getWorldObj().getTotalWorldTime()/24000L;
        NBTTagCompound d=m.parlour;
        if (d == null || day > d.getLong(DAY)) {
            d=m.parlour=new NBTTagCompound();
            d.setLong(DAY,day);
            d.setInteger(REMAINING,1+m.getWorldObj().rand.nextInt(8));
            int repair=-1;
            if (m.getWorldObj().rand.nextInt(100)>=35) repair=m.getWorldObj().rand.nextInt(100)<40?1+m.getWorldObj().rand.nextInt(5):0;
            d.setInteger(SERVICE,repair);
            m.saveSoon();
        }
        int left=d.getInteger(REMAINING),service=d.getInteger(SERVICE);
        if (day != d.getLong(DAY) || left < 1 || left > 8 || service < -1 || service >= LABEL.length)
            return stop(m,TileSoloMachine.LACKS);
        int kit=service<0 ? -1 : find(m,service(service),1);
        if (service>=0 && (kit<0 || kit==wallet)) return stop(m,TileSoloMachine.LACKS);
        // Require an empty slot before rolling a flavour. A blocked output cannot select the result.
        boolean empty=false;
        for(int i=TileRecipeMachine.IN;i<TileRecipeMachine.IN+TileRecipeMachine.OUT;i++) if(m.slots[i]==null) empty=true;
        if (!empty) return stop(m,TileRecipeMachine.FULL);
        List<GTRecipe> choices=RecipeMaps.iceCreamMachineRecipes.findRecipeQuery().items(coin.copy()).findAll()
            .filter(r -> order(r) && r.mEUt==0 && r.mInputs[0].stackSize==2 && coin.isItemEqual(r.mInputs[0])
                && !r.mOutputs[0].isItemEqual(ItemList.Ice_Cream_Random.get(1L)))
            .collect(Collectors.toList());
        if (choices.isEmpty()) return stop(m,TileSoloMachine.LACKS);
        GTRecipe r=choices.get(m.getWorldObj().rand.nextInt(choices.size()));
        ItemStack out=r.mOutputs[0].copy();
        if (!m.fits(new ItemStack[]{out}, DRY, 1)) return stop(m,TileRecipeMachine.FULL);
        TileRecipeMachine.Job j=make(out,1,0,r.mDuration*2/5);
        consume(m,wallet,2);
        if(kit>=0) consume(m,kit,1);
        d.setInteger(REMAINING,left-1);
        d.setInteger(SERVICE,-1);
        m.saveSoon();
        return j;
    }

    private static TileRecipeMachine.Job heat(TileSoloMachine m) {
        int slot=0;
        while(slot<TileRecipeMachine.IN && m.slots[slot]==null) slot++;
        if(slot==TileRecipeMachine.IN)return null;
        ItemStack source=m.slots[slot];
        if (!plain(source)) return stop(m,TileSoloMachine.LACKS);
        ItemStack one=source.copy();
        one.stackSize=1;
        GTRecipe r=SteamRecipes.find(RecipeMaps.microwaveRecipes,new ItemStack[]{one},DRY,m.volts(),null);
        if (!order(r) || r.mInputs[0].stackSize!=1 || r.mEUt!=4 || r.mDuration!=32)
            return stop(m,TileSoloMachine.LACKS);
        ItemStack out=r.mOutputs[0].copy();
        int capacity=Math.min(source.stackSize,8 << Math.min(3,m.tier()-1));
        int n=Math.min(capacity,out.getMaxStackSize()/out.stackSize);
        int low=0,high=n;
        while (low<high) {
            int mid=(high+low+1)>>>1;
            if(m.fits(new ItemStack[]{out},DRY,mid))low=mid;
            else high=mid-1;
        }
        if(low==0)return stop(m,TileRecipeMachine.FULL);
        int ticks=Math.min(low,8)*13; // GregTech's takes 32 a piece; more than eight at once cost no more time
        TileRecipeMachine.Job j=make(out,low,112.0*low/ticks,ticks);
        consume(m,slot,low);
        m.saveSoon();
        return j;
    }

    private static TileRecipeMachine.Job make(ItemStack out,int n,double perTick,int ticks) {
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.out=new ItemStack[]{out};
        j.chance=new int[]{10000};
        j.fluid=DRY;
        j.fluidChance=new int[0];
        j.parallel=n;
        j.eut=(int)Math.ceil(perTick);
        j.power=perTick;
        j.total=ticks;
        return j;
    }
}

