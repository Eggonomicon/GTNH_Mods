package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ValierTweaks;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumBeeType;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBee;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeeHousingInventory;
import forestry.api.apiculture.IBeeListener;
import forestry.api.apiculture.IBeeModifier;
import forestry.api.apiculture.IBeeRoot;
import forestry.api.apiculture.IBeekeepingLogic;
import forestry.api.core.EnumHumidity;
import forestry.api.core.EnumTemperature;
import forestry.api.core.ForestryAPI;
import forestry.api.core.IErrorLogic;
import forestry.apiculture.genetics.Bee;

/**
 * 2.21.0: Forestry's bees as GregTech's industrial apiary runs them: a queen's whole life is one job and gives what she would
 * have made, by the same sums. Weather, light, climate and flowers don't matter to a powered one. Set to keep breeding, the
 * new princess and a drone stay in it.
 */
final class SoloBees extends SoloWork {

    static final int EUT = 37, WORK = 550, MATE = 100;
    /** As the industrial apiary's: its own bonus, and what production adds up from. */
    static final float APIARY = 8, PRODUCTION = 2;

    private static IBeeRoot root() {
        return BeeManager.beeRoot;
    }

    static EnumBeeType type(ItemStack s) {
        return s == null || s.getItem() == null || !root().isMember(s) ? EnumBeeType.NONE : root().getType(s);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        EnumBeeType t = type(s);
        return t == EnumBeeType.QUEEN || t == EnumBeeType.PRINCESS || t == EnumBeeType.DRONE;
    }

    /** Bees among what it made count too, unless they are to be given away. */
    private static int find(TileSoloMachine m, EnumBeeType t) {
        int n = t == EnumBeeType.QUEEN || m.mode == 0 ? TileSoloMachine.IN + TileSoloMachine.OUT : TileSoloMachine.IN;
        for (int i = 0; i < n; i++) if (m.slots[i] != null && type(m.slots[i]) == t) return i;
        return -1;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        int q = find(m, EnumBeeType.QUEEN);
        if (q >= 0) return live(m, q);
        int p = find(m, EnumBeeType.PRINCESS), d = find(m, EnumBeeType.DRONE);
        if (p < 0 || d < 0) return null;
        IBee bee = root().getMember(m.slots[p]);
        if (bee == null || root().getMember(m.slots[d]) == null) return null;
        bee.mate(root().getMember(m.slots[d]));
        root().getBreedingTracker(m.getWorldObj(), owner(m))
            .registerQueen(bee);
        m.slots[p] = null;
        if (--m.slots[d].stackSize <= 0) m.slots[d] = null;
        List<ItemStack> out = new ArrayList<>();
        out.add(root().getMemberStack(bee, EnumBeeType.QUEEN.ordinal()));
        return job(m, out, 1, EUT, MATE);
    }

    private static GameProfile owner(TileSoloMachine m) {
        return m.owner == null ? null : new GameProfile(m.owner, net.minecraftforge.common.UsernameCache.getLastKnownUsername(m.owner));
    }

    private static TileRecipeMachine.Job live(TileSoloMachine m, int slot) {
        IBee bee = root().getMember(m.slots[slot]);
        if (bee == null) return null;
        World w = m.getWorldObj();
        House h = new House(m);
        Random rand = w.rand;
        IBeeModifier mode = root().getBeekeepingMode(w)
            .getBeeModifier();
        float life = mode.getLifespanModifier(null, null, 1), cycles = Math.max(1, bee.getHealth() * life);
        float prod = PRODUCTION + m.tier() / 2F + mode.getProductionModifier(null, 0);
        IBeeGenome g = bee.getGenome();
        List<ItemStack> sure = new ArrayList<>(), maybe = new ArrayList<>();
        List<Integer> chance = new ArrayList<>();
        drops(g.getPrimary()
            .getProductChances(), 1, g.getSpeed(), prod, cycles, sure, maybe, chance);
        drops(g.getSecondary()
            .getProductChances(), .5F, g.getSpeed(), prod, cycles, sure, maybe, chance);
        if (jubilant(g, h)) drops(g.getPrimary()
            .getSpecialtyChances(), 1, g.getSpeed(), prod, cycles, sure, maybe, chance);
        List<ItemStack> bees = new ArrayList<>();
        if (!bee.canSpawn()) bees.add(root().getMemberStack(bee, EnumBeeType.PRINCESS.ordinal()));
        else {
            IBee p = bee.spawnPrincess(h);
            if (p != null) {
                root().getBreedingTracker(w, h.getOwner())
                    .registerPrincess(p);
                bees.add(root().getMemberStack(p, EnumBeeType.PRINCESS.ordinal()));
            }
            IBee[] ds = bee.spawnDrones(h);
            if (ds != null) for (IBee d : ds) {
                root().getBreedingTracker(w, h.getOwner())
                    .registerDrone(d);
                merge(bees, root().getMemberStack(d, EnumBeeType.DRONE.ordinal()));
            }
        }
        List<ItemStack> all = new ArrayList<>(bees);
        all.addAll(sure);
        List<ItemStack> most = new ArrayList<>(all);
        most.addAll(maybe);
        ItemStack was = m.slots[slot];
        m.slots[slot] = null;
        if (!m.fits(most.toArray(new ItemStack[0]), null, 1)) {
            m.slots[slot] = was;
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int p = m.atOnce(EUT, 1, m.parallel());
        TileRecipeMachine.Job j = job(m, all, p, EUT, (int) (cycles * WORK / p));
        int n = j.out.length;
        j.out = java.util.Arrays.copyOf(j.out, n + maybe.size());
        j.chance = java.util.Arrays.copyOf(j.chance, n + maybe.size());
        for (int i = 0; i < maybe.size(); i++) {
            j.out[n + i] = maybe.get(i);
            j.chance[n + i] = chance.get(i);
        }
        return j;
    }

    /** What a whole life gives of each: so many for certain, and one more with the chance left over. */
    private static void drops(Map<ItemStack, Float> of, float share, float speed, float prod, float cycles, List<ItemStack> sure, List<ItemStack> maybe,
        List<Integer> chance) {
        for (Map.Entry<ItemStack, Float> e : of.entrySet()) {
            double n = Bee.getFinalChance(e.getValue() * share, speed, prod, APIARY) * e.getKey().stackSize * cycles;
            ItemStack s = e.getKey()
                .copy();
            s.stackSize = (int) n;
            if (s.stackSize > 0) merge(sure, s);
            int c = (int) ((n - (int) n) * 10_000);
            if (c <= 0) continue;
            ItemStack one = s.copy();
            one.stackSize = 1;
            maybe.add(one);
            chance.add(c);
        }
    }

    private static boolean jubilant(IBeeGenome g, IBeeHousing h) {
        try {
            IAlleleBeeSpecies a = g.getPrimary(), b = g.getSecondary();
            return a.isJubilant(g, h) && b.isJubilant(g, h);
        } catch (RuntimeException e) { // one that wants a real hive
            ValierTweaks.LOG.debug("Not jubilant", e);
            return false;
        }
    }

    /** Queens stay; so do a princess and a drone, when it is to keep breeding. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        boolean drone = false;
        for (int i = 0; i < TileSoloMachine.IN; i++) drone |= type(m.slots[i]) == EnumBeeType.DRONE;
        for (int i = 0; i < j.out.length; i++) {
            EnumBeeType t = type(j.out[i]);
            if (t != EnumBeeType.QUEEN && (m.mode != 0 || t != EnumBeeType.PRINCESS && (t != EnumBeeType.DRONE || drone))) continue;
            for (int k = 0; k < TileSoloMachine.IN; k++) if (m.slots[k] == null) {
                m.slots[k] = j.out[i].copy();
                m.slots[k].stackSize = 1;
                if (--j.out[i].stackSize <= 0) j.out[i] = null;
                drone |= t == EnumBeeType.DRONE;
                break;
            }
        }
    }

    @Override
    String[] pages() {
        return new String[] { "beeproduce" };
    }

    /** The hive the bees think they live in: always as they like it. */
    private static final class House implements IBeeHousing, IBeeModifier {

        private final TileSoloMachine m;
        private final IErrorLogic errors = ForestryAPI.errorStateRegistry.createErrorLogic();

        House(TileSoloMachine m) {
            this.m = m;
        }

        @Override
        public Iterable<IBeeModifier> getBeeModifiers() {
            return Collections.singletonList(this);
        }

        @Override
        public Iterable<IBeeListener> getBeeListeners() {
            return Collections.emptyList();
        }

        @Override
        public IBeeHousingInventory getBeeInventory() {
            return null;
        }

        @Override
        public IBeekeepingLogic getBeekeepingLogic() {
            return null;
        }

        @Override
        public int getBlockLightValue() {
            return 15;
        }

        @Override
        public boolean canBlockSeeTheSky() {
            return true;
        }

        @Override
        public World getWorld() {
            return m.getWorldObj();
        }

        @Override
        public GameProfile getOwner() {
            return owner(m);
        }

        @Override
        public Vec3 getBeeFXCoordinates() {
            return Vec3.createVectorHelper(m.xCoord + .5, m.yCoord + .5, m.zCoord + .5);
        }

        @Override
        public ChunkCoordinates getCoordinates() {
            return new ChunkCoordinates(m.xCoord, m.yCoord, m.zCoord);
        }

        @Override
        public BiomeGenBase getBiome() {
            return m.getWorldObj()
                .getBiomeGenForCoords(m.xCoord, m.zCoord);
        }

        @Override
        public EnumTemperature getTemperature() {
            return EnumTemperature.getFromBiome(getBiome(), m.xCoord, m.yCoord, m.zCoord);
        }

        @Override
        public EnumHumidity getHumidity() {
            return EnumHumidity.getFromValue(getBiome().rainfall);
        }

        @Override
        public IErrorLogic getErrorLogic() {
            return errors;
        }

        @Override
        public float getTerritoryModifier(IBeeGenome g, float f) {
            return 1;
        }

        @Override
        public float getMutationModifier(IBeeGenome g, IBeeGenome mate, float f) {
            return 1;
        }

        @Override
        public float getLifespanModifier(IBeeGenome g, IBeeGenome mate, float f) {
            return 1;
        }

        @Override
        public float getProductionModifier(IBeeGenome g, float f) {
            return 0;
        }

        @Override
        public float getFloweringModifier(IBeeGenome g, float f) {
            return 1;
        }

        @Override
        public float getGeneticDecay(IBeeGenome g, float f) {
            return 0;
        }

        @Override
        public boolean isSealed() {
            return true;
        }

        @Override
        public boolean isSelfLighted() {
            return true;
        }

        @Override
        public boolean isSunlightSimulated() {
            return true;
        }

        @Override
        public boolean isHellish() {
            return false;
        }
    }
}
