package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** G106. The real #799 map and GT recycler policy share the formed presses' paid work clock. */
final class MatterArrayWork extends ImplosionWork {
    private static final String TIER="MatterTier99", PROGRAM="MatterRoute99", EXHAUST="MatterVent99", BONUS="MatterYield99";
    private static final int RECYCLE=25;
    private static final ItemStack[] NONE=new ItemStack[0];
    private static final FluidStack[] DRY=new FluidStack[0];
    private final ItemStack[] parts={casing(),containment(),coil()};
    private final ItemStack scrap=item(ItemList.IC2_Scrap), box=item(ItemList.IC2_Scrapbox);
    private final Fluid matter=Materials.UUMatter.getFluid(1).getFluid(), amp=Materials.UUAmplifier.getFluid(1).getFluid();

    MatterArrayWork() { super(RecipeMaps.multiblockMassFabricatorRecipes,799,5,6,5,5,casing()); }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        GregtechItemList part=GregtechItemList.Industrial_MassFab;
        return part.hasBeenSet() ? part.get(1L) : null;
    }
    static ItemStack input() { return item(ItemList.Hatch_Input_Bus_IV); }
    static ItemStack output() { return item(ItemList.Hatch_Output_Bus_IV); }
    static ItemStack energy() { return item(ItemList.Hatch_Energy_IV); }
    static ItemStack maintenance() { return item(ItemList.Hatch_Maintenance); }
    static ItemStack muffler() { return item(ItemList.Hatch_Muffler_IV); }
    static ItemStack inlet() { return item(ItemList.Hatch_Input_IV); }
    static ItemStack outlet() { return item(ItemList.Hatch_Output_IV); }
    private static ItemStack part(Casings c) { return new ItemStack(c.getBlock(),1,c.getBlockMeta()); }
    static ItemStack casing() { return part(Casings.MatterFabricatorCasing); }
    static ItemStack containment() { return part(Casings.ContainmentCasing); }
    static ItemStack coil() { return part(Casings.MatterGenerationCoil); }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            ItemStack cpu=donor();
            return plain(cpu) && cpu.getItemDamage()==799 && plain(energy()) && plain(maintenance()) && plain(muffler())
                && plain(input()) && plain(output()) && plain(inlet()) && plain(outlet())
                && plain(casing()) && plain(containment()) && plain(coil())
                && plain(item(ItemList.IC2_Scrap)) && plain(item(ItemList.IC2_Scrapbox))
                && Materials.UUMatter.getFluid(1).getFluid()!=null && Materials.UUAmplifier.getFluid(1).getFluid()!=null
                && RecipeMaps.multiblockMassFabricatorRecipes!=null && RecipeMaps.recyclerRecipes!=null;
        } catch (RuntimeException | LinkageError unavailable) { return false; }
    }

    @Override boolean acceptsStock(int i,ItemStack s) {
        return i>=6 && i<=8 && plain(s) && parts[i-6].isItemEqual(s);
    }
    @Override int grade(TileGrandMachine m) {
        for (int i=6;i<=8;i++) if (!acceptsStock(i,m.slots[i]) || m.slots[i].stackSize<(i==6?41:i==7?24:9)) return 0;
        return 1;
    }
    @Override boolean clear(TileGrandMachine m,World w) {
        ForgeDirection f=ForgeDirection.getOrientation(m.facing);
        int x=m.xCoord-2*f.offsetX,z=m.zCoord-2*f.offsetZ;
        if (!w.blockExists(x,m.yCoord+4,z) || !w.isAirBlock(x,m.yCoord+4,z)) return false;
        for (int y=1;y<=2;y++) for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++)
            if (!w.isAirBlock(x+dx,m.yCoord+y,z+dz)) return false;
        return true;
    }

    private boolean recyclable(ItemStack s) {
        if (!plain(s) || GTUtility.isAnyIntegratedCircuit(s) || s.getMaxStackSize()<=1
            || scrap.isItemEqual(s) || box.isItemEqual(s)) return false;
        for (ItemStack part:parts) if (part.isItemEqual(s)) return false;
        ItemStack one=s.copy();
        one.stackSize=1;
        ItemStack candidate=GTModHandler.getRecyclerOutput(one,0);
        return plain(candidate) && candidate.stackSize==1 && scrap.isItemEqual(candidate);
    }
    @Override boolean takes(ItemStack[] make,int mode,ItemStack s) {
        if (!plain(s)) return false;
        return mode==0 ? scrap.isItemEqual(s) || box.isItemEqual(s) : mode==1 && recyclable(s);
    }
    @Override boolean takes(Fluid f) { return f!=null && (f==matter || f==amp); }
    @Override String[] pages() { return new String[]{map.unlocalizedName,RecipeMaps.recyclerRecipes.unlocalizedName}; }
    static boolean slot(TileGrandMachine m,int i,ItemStack s) {
        ImplosionWork w=ofPress(GrandKind.MASS_ARRAY);
        if (!(w instanceof MatterArrayWork) || i<0 || i>=9 || !plain(s)) return false;
        if (i>=6) return w.acceptsStock(i,s);
        return m==null ? w.takes(null,0,s) || w.takes(null,1,s) : w.takes(null,m.mode,s);
    }
    static int wants(TileGrandMachine m,ItemStack s) {
        if (!slot(m,0,s) || !m.passes(s)) return 0;
        if (m.mode==1) {
            boolean requested=false;
            for (ItemStack f:m.filter) if (f!=null && f.isItemEqual(s)) requested=true;
            if (!requested) return 0;
        }
        int mask=0;
        for (int i=0;i<6;i++) {
            ItemStack a=m.slots[i];
            if (a==null || plain(a) && s.isItemEqual(a) && a.stackSize<a.getMaxStackSize()) mask|=1<<i;
        }
        return mask;
    }

    private static boolean fabrication(int c) { return c>=1 && c<=4 || c==9 || c==10 || c==19 || c==20; }
    private static int voltage(int c) {
        if (c==1 || c==2) return (int)(TierEU.RECIPE_IV/2);
        if (c==3 || c==4) return (int)(TierEU.RECIPE_ZPM/2);
        return (int)TierEU.RECIPE_LV;
    }
    private static int ticks(int c) { return c==RECYCLE ? 40 : c>4 ? 180 : (c&1)==1 ? 3200 : 800; }
    private static int minTier(int c) { return c==3 || c==4 ? 7 : 5; }
    private static int cost(int c) { return c==2 ? 16 : c==4 ? 256 : c==10 || c==20 ? 1 : 0; }
    private static int amount(int c) { return c<=2 ? 16 : c<=4 ? 256 : c==10 || c==20 ? 10 : 1; }
    private static int per(int c) { return c==9 || c==10 ? 9 : c>10 ? 1 : 0; }
    private static int limit(int c,int tier) { return c==RECYCLE ? 64 : 8*tier; }
    private static int chance(int tier) { return 1250+1000*tier; }
    private static boolean exact(FluidStack f,Fluid expected,int n) {
        return f!=null && f.tag==null && f.getFluid()==expected && f.amount==n;
    }
    private boolean checkMap(TileGrandMachine m,int c,ItemStack feed) {
        int n=per(c), need=cost(c);
        ItemStack ghost=SteamRecipes.circuit(c);
        if (ghost==null || ghost.stackSize!=0 || ghost.hasTagCompound() || ghost.getItemDamage()!=c) return false;
        ItemStack[] items;
        if (n>0) {
            ItemStack exact=feed.copy();
            exact.stackSize=n;
            items=new ItemStack[]{exact,ghost};
        } else items=new ItemStack[]{ghost};
        Fluid f=c<=4 ? amp : matter;
        FluidStack[] fluids=need>0 ? new FluidStack[]{new FluidStack(f,need)} : DRY;
        GTRecipe r=SteamRecipes.find(map,items,fluids,m.volts(),null);
        // Only the eight native shapes are supported. Never invent a missing or disabled route.
        if (r==null || !r.mEnabled || r.mFakeRecipe || r.mNeedsEmptyOutput || r.mSpecialItems!=null
            || r.mSpecialValue!=0 || r.mDuration!=ticks(c) || r.mEUt!=voltage(c) || map.getAmperage()!=1
            || r.mInputs.length!=items.length || r.mOutputs.length!=0 || r.mFluidInputs.length!=fluids.length
            || r.mFluidOutputs.length!=1 || r.getFluidOutputChance(0)!=10000
            || !exact(r.mFluidOutputs[0],c<=4 ? matter : amp,amount(c))
            || need>0 && !exact(r.mFluidInputs[0],f,need)
            || SoloRecipes.refuses(m,r)!=0 || SoloRecipes.clean(m,r)!=10000) return false;
        boolean selector=false;
        for (ItemStack a:r.mInputs) {
            if (a==null || a.getItem()==null || a.hasTagCompound()) return false;
            if (a.stackSize==0 && ghost.isItemEqual(a) && !selector) selector=true;
            else if (n<1 || a.stackSize!=n || !feed.isItemEqual(a)) return false;
        }
        return selector;
    }

    @Override int lanes(TileGrandMachine m,int g) {
        return limit(m.job!=null && m.job.extra!=null ? m.job.extra.getInteger(PROGRAM) : m.mode==1 ? RECYCLE : 0,m.tier());
    }
    private static int powerWidth(TileGrandMachine m,int c) {
        return (int)Math.min(limit(c,m.tier()),m.volts()*(long)m.amps()*5L/(4L*voltage(c)));
    }
    private static boolean room(TileGrandMachine m,TileRecipeMachine.Job j) {
        int lo=0,hi=j.parallel;
        while (lo<hi) {
            int q=(lo+hi+1)>>>1;
            if (m.fits(j.out,j.fluid,q)) lo=q;
            else hi=q-1;
        }
        j.parallel=lo;
        if (lo==0) m.why=TileRecipeMachine.FULL;
        return lo!=0;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (!MachineProfile.gregTech() || m.job!=null || m.mode<0 || m.mode>1 || m.circuit<0 || m.circuit>24) return null;
        int c=m.mode==1 ? RECYCLE : m.circuit;
        if (c!=RECYCLE && !fabrication(c)) return null;
        if (m.tier()<minTier(c)) { m.why=TileSoloMachine.BETTER_CORE; return null; }
        if (m.tier()>13) return null;
        int n=powerWidth(m,c);
        if (n<1) return null;
        ItemStack feed=c==RECYCLE ? null : c<=4 ? null : c<=10 ? scrap : box;
        int total=0;
        for (int i=0;i<6;i++) {
            ItemStack a=m.slots[i];
            if (a==null) continue;
            if (!plain(a)) return null;
            for(int k=0;k<m.slots.length;k++) if (k!=i && m.slots[k]==a) return null;
            if (c==RECYCLE && feed==null) {
                if (!recyclable(a)) return null;
                feed=a;
            }
            if (feed!=null && feed.isItemEqual(a)) total+=a.stackSize;
        }
        int each=per(c);
        if (each>0 && (n=Math.min(n,total/each))==0) return null;
        int need=cost(c),fluid=0;
        Fluid reagent=c<=4 ? amp : matter;
        for (int i=0;i<m.fluidIn.length;i++) {
            FluidStack a=m.fluidIn[i];
            if (a==null) continue;
            if (a.tag!=null || a.amount<=0 || a.amount>m.fluidCap() || !takes(a.getFluid())) return null;
            for(int k=0;k<i;k++) if (a==m.fluidIn[k]) return null;
            for(FluidStack f:m.fluidOut) if (a==f) return null;
            if (a.getFluid()==reagent) fluid+=a.amount;
        }
        if (need>0 && (n=Math.min(n,fluid/need))==0) return null;
        if ((m.why=ready(m))!=0 || c!=RECYCLE && !checkMap(m,c,feed)) return null;
        TileRecipeMachine.Job j=new TileRecipeMachine.Job();
        j.parallel=n;
        if (c==RECYCLE) {
            int roll=chance(m.tier());
            j.out=roll<=10000 ? new ItemStack[]{scrap.copy()} : new ItemStack[]{scrap.copy(),scrap.copy()};
            j.chance=roll<=10000 ? new int[]{roll} : new int[]{10000,roll-10000};
            j.fluid=DRY;
            j.fluidChance=new int[0];
        } else {
            j.out=NONE;
            j.chance=new int[0];
            j.fluid=new FluidStack[]{new FluidStack(c<=4 ? matter : amp,amount(c))};
            j.fluidChance=new int[]{10000};
        }
        if (!room(m,j)) return null;
        j.extra=new NBTTagCompound();
        j.extra.setInteger("PressMap89",id);
        j.extra.setInteger("PressDuration89",ticks(c));
        j.extra.setLong("PressProgress89",0);
        j.extra.setInteger(PROGRAM,c);
        j.extra.setInteger(TIER,m.tier());
        m.plan(j,voltage(c),1,ticks(c));
        // Consume only exact matching inputs, never the ghost, fittings or output stacks.
        int remain=each*j.parallel;
        for(int i=0;i<6 && remain>0;i++) {
            ItemStack a=m.slots[i];
            if (a==null || !feed.isItemEqual(a)) continue;
            int k=Math.min(a.stackSize,remain);
            remain-=k;
            if ((a.stackSize-=k)==0) m.slots[i]=null;
        }
        if (need>0) GrandWork.use(m,reagent,need*j.parallel);
        m.last=null;
        m.saveSoon();
        return j;
    }
    private boolean intact(TileRecipeMachine.Job j,int c,int tier) {
        if (tier<minTier(c) || tier>13 || j.eut!=voltage(c) || j.extra.getInteger("PressDuration89")!=ticks(c)
            || j.parallel<1 || j.parallel>limit(c,tier) || j.made!=0 || j.out==null || j.chance==null
            || j.fluid==null || j.fluidChance==null) return false;
        if (c!=RECYCLE) return fabrication(c) && j.out.length==0 && j.chance.length==0
            && j.fluid.length==1 && j.fluidChance.length==1 && j.fluidChance[0]==10000
            && exact(j.fluid[0],c<=4 ? matter : amp,amount(c));
        int roll=chance(tier);
        if (j.fluid.length!=0 || j.fluidChance.length!=0 || j.out.length!=(roll>10000?2:1)
            || j.chance.length!=j.out.length || j.chance[0]!=Math.min(10000,roll)
            || j.out.length==2 && j.chance[1]!=roll-10000) return false;
        for (ItemStack a:j.out) if (!plain(a) || a.stackSize!=1 || !scrap.isItemEqual(a)) return false;
        return true;
    }

    static boolean step(TileGrandMachine m) {
        ImplosionWork w=ofPress(m.kind());
        TileRecipeMachine.Job j=m.job;
        if (!(w instanceof MatterArrayWork) || j==null || j.extra==null || !MachineProfile.canRun(m)
            || m.overclock<0 || m.overclock>3 || m.tier()>13 || m.length!=5 || m.checkIn!=0 || m.amps()<1) return stop(m,false);
        int c=j.extra.getInteger(PROGRAM),tier=j.extra.getInteger(TIER);
        double bonus=j.extra.getDouble(BONUS);
        if (!((MatterArrayWork)w).intact(j,c,tier) || !Double.isFinite(bonus) || bonus<0
            || bonus>3.0*j.extra.getLong("PressProgress89")) return stop(m,false);
        if (m.tier()<(c==RECYCLE ? tier : minTier(c))) return stop(m,true);
        return ImplosionWork.step(m);
    }

    private static boolean stop(TileGrandMachine m,boolean core) {
        m.used=m.level=0;
        m.onMagic=false;
        m.status=core ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED;
        return false;
    }
    @Override int divisor(int duration) { return 25; } // 9 / 25 per work unit = 0.8 * 0.9 per double-speed tick.
    @Override long rate(TileGrandMachine m,int g,int duration,int eut,int parallel) {
        long budget=m.volts()*(long)m.amps();
        int lanes=Math.min(parallel,powerWidth(m,m.job.extra.getInteger(PROGRAM)));
        int program=m.job.extra.getInteger(PROGRAM);
        long speed=program>4 && program<RECYCLE ? 3 : 2; // amplifier: a whole batch in one tick at the top
        for(long v=Math.max(32,eut)*4L; v<=m.volts() && speed<duration && v*lanes*4<=budget*5; v*=4)
            speed=Math.min(duration,4*speed);
        return lanes*speed;
    }
    @Override void secondary(TileRecipeMachine.Job j,long delta,long full,int level) {
        double bonus=j.extra.getDouble(BONUS)+delta*TileRecipeMachine.BONUS[level];
        j.extra.setDouble(BONUS,bonus);
        j.bonus=bonus/full;
    }
    @Override void paidTick(TileGrandMachine m) {
        if (!GTMod.proxy.mPollution) return;
        int left=m.own.getInteger(EXHAUST);
        if (left<=0 || left>19) {
            int amount=PollutionConfig.pollutionPerSecondMultiMassFabricator;
            if (amount>0) Pollution.addPollution(m,amount);
            left=20;
        }
        m.own.setInteger(EXHAUST,left-1);
    }
    @Override String note(TileSoloMachine solo) {
        TileGrandMachine m=(TileGrandMachine)solo;
        if (m.tier()<5) return "IV core or better.";
        if (grade(m)==0) return "7-9: 41 fabricator, 24 containment, 9 coils.";
        if (m.job!=null && m.job.extra!=null) {
            int c=m.job.extra.getInteger(PROGRAM);
            return (c==RECYCLE ? "Recycling" : "Circuit "+c)+" x"+m.job.parallel+". Keep roof vent clear.";
        }
        if (m.mode==1) return "Plain recyclable feed. Tag imports need a filter.";
        if (!fabrication(m.circuit)) return "UU: 1-4. Amplifier: 9, 10, 19, 20.";
        if (m.tier()<minTier(m.circuit)) return "ZPM core for 3-4.";
        return cost(m.circuit)==0 ? "Keep both cavities and the vent open." :
            "Needs "+cost(m.circuit)+" mB "+(m.circuit<=4 ? "amplifier." : "UU-Matter.");
    }
}
