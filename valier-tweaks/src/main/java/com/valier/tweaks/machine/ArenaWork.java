package com.valier.tweaks.machine;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.kuba6000.mobsinfo.api.IChanceModifier;
import com.kuba6000.mobsinfo.api.MobDrop;
import com.mojang.authlib.GameProfile;

import WayofTime.alchemicalWizardry.api.tile.IBloodAltar;
import atomicstryker.infernalmobs.common.InfernalMobsCore;
import cpw.mods.fml.common.Loader;
import kubatech.api.enums.ItemList;
import kubatech.config.Config;
import kubatech.loaders.MobHandlerLoader;

/**
 * 2.25.0, the Duskbell Arena: GregTech's Extreme Entity Crusher, with no mob in the world and no roll for each kill. A
 * whole round of kills is worked out at once from the same table of drops, kind by kind, so a round of five hundred costs
 * the server what a round of five does. The Powered Spawners and the weapon stay where they are, and the weapon doesn't
 * wear. What isn't certain to drop does so more often on magic.
 */
final class ArenaWork extends GrandWork {

    static final int EUT = 1920, ELITE = 8, SPAWN = 55, SPIKES = 9, LOOTING = 4, XP = 120, BLOOD = 600;
    /** Places for spawners; the one after them is for a weapon. */
    static final int SPAWNERS = 8;
    static final int MIN_TIER = 4;
    /** Modes. */
    static final int ALL = 0, PLAIN = 1, INFERNAL = 2, ALTAR = 3;
    /** A round makes this many stacks at most (it has nine places, and holds 64 more until those are empty). */
    private static final double STACKS = 48;
    /** Enchanting is slow: things to enchant come from a stock of so many of their kind, of which so many a round are new. */
    private static final int STOCK = 16, FRESH = 2, KINDS = 256;
    /** So a round with such things takes this many ticks at least. */
    private static final int CALM = 10;
    private static final Map<String, List<ItemStack>> READY = new java.util.LinkedHashMap<String, List<ItemStack>>(64, .75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<ItemStack>> e) {
            return size() > KINDS;
        }
    };
    private static int fresh;
    private static final String MOB = "Mob", GEAR = "Gear", ELITES = "Elites", TURN = "Turn", KILLS = "Kills";

    static ItemStack donor() {
        return MachineProfile.gregTech() && ItemList.ExtremeEntityCrusher.hasBeenSet() ? ItemList.ExtremeEntityCrusher.get(1) : null;
    }

    static boolean available() {
        return Loader.isModLoaded("mobsinfo") && Loader.isModLoaded("EnderIO") && donor() != null;
    }

    private static Item spawner;

    /** The mob in a Powered Spawner; null: it isn't one, or it is empty. */
    static String mob(ItemStack s) {
        if (spawner == null) spawner = Item.getItemFromBlock((Block) Block.blockRegistry.getObject("EnderIO:blockPoweredSpawner"));
        if (s == null || s.getItem() != spawner || !s.hasTagCompound()) return null;
        String m = s.getTagCompound().getString("mobType");
        return m.isEmpty() ? null : m;
    }

    static boolean weapon(ItemStack s) {
        return s != null && s.getItem() != null && Enchantment.looting.canApply(s);
    }

    static boolean slot(int i, ItemStack s) {
        return i < SPAWNERS ? mob(s) != null : i == SPAWNERS && weapon(s);
    }

    /** The first free place for a spawner, or the weapon's. */
    static int wants(TileGrandMachine m, ItemStack s) {
        if (mob(s) != null) for (int i = 0; i < SPAWNERS; i++) if (m.slots[i] == null) return 1 << i;
        return m.slots[SPAWNERS] == null && weapon(s) ? 1 << SPAWNERS : 0;
    }

    static double damage(ItemStack weapon) {
        double d = SPIKES;
        if (weapon(weapon)) for (Object o : weapon.getAttributeModifiers().get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()))
            d += ((AttributeModifier) o).getAmount() + EnchantmentHelper.func_152377_a(weapon, EnumCreatureAttribute.UNDEFINED);
        return Math.max(1, d);
    }

    static int looting(ItemStack weapon) {
        return weapon(weapon) ? Math.min(LOOTING, EnchantmentHelper.getEnchantmentLevel(Enchantment.looting.effectId, weapon)) : 0;
    }

    /** How many kills its power pays for at once, before its cores make them any faster. */
    static int kills(TileGrandMachine m) {
        return (int) Math.max(1, Math.min(4096, m.amps() * (double) m.volts() / (EUT * m.power())));
    }

    /** GregTech's ticks for one kill. */
    static double ticks(MobHandlerLoader.MobEECRecipe r, double damage) {
        return Math.max(SPAWN, (int) (r.recipe.maxEntityHealth / damage * 10));
    }

    /** What the rules of a drop make of its chance; one that can't be asked leaves it as it is. */
    private static double odds(MobDrop o, double percent, World world, List<ItemStack> before, Player who, EntityLiving mob) {
        for (IChanceModifier c : o.chanceModifiers) try {
            percent = c.apply(percent, world, before, who, mob);
        } catch (RuntimeException e) {
            com.valier.tweaks.ValierTweaks.LOG.debug("A drop of {} can't be asked", mob.getClass(), e);
        }
        return percent;
    }

    /** What GregTech's would do to a drop's chance and amount: {of 10,000, how many}. */
    static int[] odds(MobDrop o, double percent, int looting) {
        int chance = (int) (percent * 100), amount = o.stack.stackSize;
        if (chance <= 0) return new int[2];
        if (o.playerOnly) chance = Math.max(1, (int) (chance * Config.MobHandler.playerOnlyDropsModifier));
        if (o.lootable && looting > 0) {
            chance += looting * 5000;
            if (chance > 10_000) {
                int div = (int) Math.ceil(chance / 10_000d);
                amount *= div;
                chance /= div;
            }
        }
        return new int[] { Math.min(10_000, chance), amount };
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mob(s) != null || weapon(s);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        NBTTagCompound own = ((TileGrandMachine) m).own;
        int turn = own.getInteger(TURN), wait = 0;
        for (int i = 0; i < SPAWNERS; i++) {
            int at = (turn + i) % SPAWNERS;
            String name = mob(m.slots[at]);
            if (name == null) continue;
            TileRecipeMachine.Job j = round((TileGrandMachine) m, name, m.slots[SPAWNERS]);
            if (j == null) {
                wait = m.why; // the next one may still go
                continue;
            }
            own.setInteger(TURN, (at + 1) % SPAWNERS);
            m.why = 0;
            m.saveSoon();
            return j;
        }
        m.why = wait;
        return null;
    }

    private static TileRecipeMachine.Job round(TileGrandMachine m, String name, ItemStack weapon) {
        World world = m.getWorldObj();
        if ("Skeleton".equals(name) && world.provider.dimensionId == -1 && world.rand.nextInt(5) > 0) name = "witherSkeleton";
        MobHandlerLoader.MobEECRecipe r = MobHandlerLoader.recipeMap.get(name);
        m.why = 0;
        if (r == null) return null;
        if (!r.recipe.isPeacefulAllowed && world.difficultySetting == EnumDifficulty.PEACEFUL && !Config.MobHandler.ignorePeacefulCheck) return null;
        double may = m.amps() * (double) m.volts();
        boolean infernal = Loader.isModLoaded("InfernalMobs") && r.recipe.infernalityAllowed && (r.recipe.alwaysinfernal || m.mode == INFERNAL)
            && Elite.allowed(world);
        if (m.tier() < MIN_TIER || r.recipe.alwaysinfernal && may < EUT * ELITE) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }

        int looting = looting(weapon);
        List<ItemStack> out = new ArrayList<>();
        List<Integer> odds = new ArrayList<>();
        NBTTagList gear = new NBTTagList();
        double stacks = 0;
        List<ItemStack> before = new ArrayList<>();
        Player who = null;
        try {
            for (int i = 0; i < r.mOutputs.size(); i++) {
                MobDrop o = r.mOutputs.get(i);
                if (m.mode == PLAIN && (o.enchantable != null || o.damages != null)) continue;
                double percent = o.chance / 100d;
                if (!o.chanceModifiers.isEmpty()) {
                    if (who == null) {
                        who = player(m, weapon);
                        r.entityCopy.worldObj = world; // setWorld makes some mobs look for their kin
                        r.entityCopy.setPosition(m.xCoord, m.yCoord, m.zCoord);
                    }
                    percent = odds(o, percent, world, before, who, r.entityCopy);
                }
                int[] q = odds(o, percent, looting);
                if (q[0] <= 0) continue;
                before.add(o.stack);
                boolean each = o.enchantable != null || o.damages != null;
                if (each) {
                    NBTTagCompound g = new NBTTagCompound();
                    g.setInteger("At", out.size());
                    g.setInteger("Drop", i);
                    gear.appendTag(g);
                }
                stacks += Math.min(1, q[0] / 10_000d * TileRecipeMachine.BONUS[TileRecipeMachine.BONUS.length - 1]) * q[1] / (each ? 1 : o.stack.getMaxStackSize());
                for (int left = q[1]; left > 0; left -= 64) { // saved stacks hold 127 at most
                    ItemStack s = o.stack.copy();
                    s.stackSize = Math.min(64, left);
                    out.add(s);
                    odds.add(q[0]);
                }
            }
        } finally {
            r.entityCopy.worldObj = null;
        }
        double[] elite = infernal ? Elite.odds(r.recipe.alwaysinfernal) : new double[3];
        double strong = elite[0] + elite[1] + elite[2];
        stacks += strong;

        // As many kills as its power pays for in one go; what it has over makes the round shorter
        int n = (int) Math.max(1, Math.min(kills(m), stacks <= 0 ? 4096 : Math.min(4096, STACKS / stacks)));
        int[] elites = new int[3];
        double cost = n;
        for (int i = 0; i < 3 && infernal; i++) {
            elites[i] = m.times(n, (int) Math.round(elite[i] * 10_000), 1);
            cost += elites[i] * (ELITE * Elite.longer(i) - 1);
        }
        int[] chance = new int[odds.size()];
        for (int i = 0; i < chance.length; i++) chance[i] = odds.get(i);
        List<FluidStack> xp = new ArrayList<>();
        if (FluidRegistry.getFluid("xpjuice") != null) xp.add(new FluidStack(FluidRegistry.getFluid("xpjuice"), XP));
        if (!room(m)) { // experience that finds no room is let go
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        TileRecipeMachine.Job j = parts(m, out, chance, xp, sure(xp.size()), n, n, EUT, ticks(r, damage(weapon)) * cost / n * (m.mode == ALTAR ? 1.5 : 1));
        if (j.total < CALM && (infernal || gear.tagCount() > 0)) {
            j.power *= j.total / CALM;
            j.total = CALM;
        }
        j.extra = new NBTTagCompound();
        j.extra.setString(MOB, name);
        j.extra.setTag(GEAR, gear);
        j.extra.setIntArray(ELITES, elites);
        j.extra.setInteger(KILLS, n);
        return j;
    }

    /** What the round before made is out of its places, or room for it is there. */
    private static boolean room(TileGrandMachine m) {
        if (m.holding) return false;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) return true;
        return false;
    }

    /** The round is over: how many of each kind there are; worn and enchanted things each in their own way. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.extra == null) return;
        Random rnd = m.getWorldObj().rand;
        MobHandlerLoader.MobEECRecipe r = MobHandlerLoader.recipeMap.get(j.extra.getString(MOB));
        double bonus = j.done <= 0 ? 1 : j.bonus / j.done;
        int[] drop = new int[j.out.length];
        NBTTagList gear = j.extra.getTagList(GEAR, 10);
        for (int i = 0; i < gear.tagCount(); i++) {
            int at = gear.getCompoundTagAt(i).getInteger("At");
            if (at < drop.length) drop[at] = 1 + gear.getCompoundTagAt(i).getInteger("Drop");
        }
        fresh = FRESH;
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < j.out.length; i++) {
            if (j.out[i] == null) continue;
            int n = m.times(j.parallel, j.chance[i], bonus) * j.out[i].stackSize;
            MobDrop o = drop[i] > 0 && r != null && drop[i] <= r.mOutputs.size() ? r.mOutputs.get(drop[i] - 1) : null;
            if (o == null || o.stack == null || o.stack.getItem() != j.out[i].getItem()) {
                if (n > 0) {
                    ItemStack s = j.out[i].copy();
                    s.stackSize = n;
                    out.add(s);
                }
            } else for (int k = 0; k < n; k++) out.add(worn(j.extra.getString(MOB) + drop[i], o, r.recipe.mMaxDamageChance, rnd));
        }
        int[] elites = j.extra.getIntArray(ELITES);
        if (elites.length == 3 && Loader.isModLoaded("InfernalMobs")) for (int i = 0; i < 3; i++) for (int k = 0; k < elites[i]; k++) {
            int rank = i;
            ItemStack s = stock("infernal " + i, rnd, () -> Elite.loot(rank, rnd));
            if (s != null) out.add(s);
        }
        if (m.mode == ALTAR && Loader.isModLoaded("AWWayofTime")) Altar.fill((TileGrandMachine) m, j.extra.getInteger(KILLS) * (double) BLOOD * bonus);
        for (int i = 0; i < j.fluid.length; i++) if (j.fluid[i] != null) j.fluid[i].amount *= j.parallel;
        j.out = out.toArray(new ItemStack[0]);
        j.chance = sure(j.out.length);
        j.parallel = 1;
    }

    /** One of its kind from the stock, which changes a little with every round. */
    private static ItemStack stock(String kind, Random rnd, java.util.function.Supplier<ItemStack> make) {
        List<ItemStack> l = READY.computeIfAbsent(kind, k -> new ArrayList<>());
        if (l.isEmpty() || fresh > 0) {
            fresh--;
            ItemStack s = make.get();
            if (s == null) return null;
            if (l.size() < STOCK) l.add(s);
            else l.set(rnd.nextInt(STOCK), s);
            return s.copy();
        }
        return l.get(rnd.nextInt(l.size())).copy();
    }

    private static ItemStack worn(String kind, MobDrop o, int of, Random rnd) {
        ItemStack s = o.enchantable == null ? o.stack.copy() : stock(kind, rnd, () -> {
            ItemStack q = o.stack.copy();
            q.stackSize = 1;
            EnchantmentHelper.addRandomEnchantment(rnd, q, o.enchantable);
            return q;
        });
        s.stackSize = 1;
        if (o.damages != null) {
            int roll = rnd.nextInt(Math.max(1, of)), sum = 0;
            for (Map.Entry<Integer, Integer> d : o.damages.entrySet()) if (roll <= (sum += d.getValue())) {
                s.setItemDamage(d.getKey());
                break;
            }
        }
        return s;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.job != null && m.job.extra != null) return String.format("%,d kills a round: %s%s", m.job.extra.getInteger(KILLS), title(m.job.extra.getString(MOB)),
            m.mode == ALTAR && live((TileGrandMachine) m).altar == null ? ", no altar near" : "");
        for (int i = 0; i < SPAWNERS; i++) {
            String s = mob(m.slots[i]);
            if (s != null && !MobHandlerLoader.recipeMap.containsKey(s)) return title(s) + " drops nothing";
        }
        return "Powered Spawners left, a weapon in the last place";
    }

    private static String title(String mob) {
        String s = net.minecraft.util.StatCollector.translateToLocal("entity." + mob + ".name");
        return s.startsWith("entity.") ? mob : s;
    }

    @Override
    String[] pages() {
        return new String[] { "mobsinfo.mobhandler" };
    }

    /** What it keeps while it stands: making a player takes milliseconds, and finding an altar isn't free either. */
    private static final class Live {

        Player player;
        TileEntity altar;
        int looked = -1;
    }

    private static Live live(TileGrandMachine m) {
        if (!(m.live instanceof Live)) m.live = new Live();
        return (Live) m.live;
    }

    private static Player player(TileGrandMachine m, ItemStack weapon) {
        Live l = live(m);
        if (l.player == null || l.player.worldObj != m.getWorldObj()) {
            l.player = new Player((WorldServer) m.getWorldObj());
            l.player.setPosition(m.xCoord, m.yCoord, m.zCoord);
        }
        l.player.weapon = weapon;
        return l.player;
    }

    /** Some drops ask what the killer holds. */
    private static final class Player extends FakePlayer {

        private static final GameProfile NAME = new GameProfile(UUID.nameUUIDFromBytes("[Duskbell Arena]".getBytes(StandardCharsets.UTF_8)), "[Duskbell Arena]");
        ItemStack weapon;

        Player(WorldServer w) {
            super(w, NAME);
        }

        @Override
        public ItemStack getCurrentEquippedItem() {
            return weapon;
        }

        @Override
        public ItemStack getHeldItem() {
            return weapon;
        }
    }

    /** What only loads with Infernal Mobs there. */
    static final class Elite {

        static boolean allowed(World w) {
            return !InfernalMobsCore.instance().getDimensionBlackList().contains(w.provider.dimensionId);
        }

        /** How likely a kill is elite, ultra and infernal. */
        static double[] odds(boolean always) {
            InfernalMobsCore c = InfernalMobsCore.instance();
            double e = always ? 1 : 1d / Math.max(1, c.getEliteRarity()), u = e / Math.max(1, c.getUltraRarity()), i = u / Math.max(1, c.getInfernoRarity());
            return new double[] { e - u, u - i, i };
        }

        /** How many times longer such a kill takes. */
        static double longer(int i) {
            InfernalMobsCore c = InfernalMobsCore.instance();
            return Math.max(1, (i == 0 ? c.getMinEliteModifiers() : i == 1 ? c.getMinUltraModifiers() : c.getMinInfernoModifiers()) * c.getMobModHealthFactor());
        }

        static ItemStack loot(int i, Random rnd) {
            InfernalMobsCore c = InfernalMobsCore.instance();
            List<ItemStack> l = i == 0 ? c.getDropIdListElite() : i == 1 ? c.getDropIdListUltra() : c.getDropIdListInfernal();
            if (l == null || l.isEmpty()) return null;
            ItemStack s = l.get(rnd.nextInt(l.size())).copy();
            EnchantmentHelper.addRandomEnchantment(rnd, s, s.getItem().getItemEnchantability());
            return s;
        }
    }

    /** What only loads with Blood Magic there. */
    static final class Altar {

        /** Into an altar within eight blocks; one that is found is remembered, and looked for once a round at most. */
        static void fill(TileGrandMachine m, double lp) {
            Live l = live(m);
            TileEntity t = l.altar;
            if (t == null || t.isInvalid() || t.getWorldObj() != m.getWorldObj()) l.altar = t = find(m, l);
            if (t instanceof TileGrandMachine) ChaliceWork.spill((TileGrandMachine) t, lp); // 2.30.0
            else if (t != null) ((IBloodAltar) t).sacrificialDaggerCall((int) Math.min(Integer.MAX_VALUE / 16, lp), true);
        }

        private static TileEntity find(TileGrandMachine m, Live l) {
            int now = (int) (m.getWorldObj().getTotalWorldTime() / 100);
            if (l.looked == now) return null;
            l.looked = now;
            World w = m.getWorldObj();
            for (int cx = m.xCoord - 8 >> 4; cx <= m.xCoord + 8 >> 4; cx++) for (int cz = m.zCoord - 8 >> 4; cz <= m.zCoord + 8 >> 4; cz++) {
                if (!w.getChunkProvider().chunkExists(cx, cz)) continue;
                for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) if (o instanceof IBloodAltar || o instanceof TileGrandMachine && ((TileGrandMachine) o).kind() == GrandKind.CHALICE) {
                    TileEntity t = (TileEntity) o;
                    if (!t.isInvalid() && Math.abs(t.xCoord - m.xCoord) <= 8 && Math.abs(t.yCoord - m.yCoord) <= 8 && Math.abs(t.zCoord - m.zCoord) <= 8) return t;
                }
            }
            return null;
        }
    }
}
