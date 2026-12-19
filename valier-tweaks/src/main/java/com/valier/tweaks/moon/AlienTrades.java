package com.valier.tweaks.moon;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.8.0: Galacticraft's alien villagers trade. Right-clicking one opens the vanilla trade menu (vanilla packets, so the
 * client needs nothing of ours for it). Each villager is one of three kinds, picked the first time someone trades:
 * Outfitter (space gear), Prospector (Moon resources) or Gardener (living-Moon flora); it sells from that kind's pool in
 * {@code moonTrades} (valiertweaks.cfg) for raw meteoric iron or meteoric iron ingots. Its offers are kept in its own
 * saved data. Offers lock after their uses, as vanilla's do; trading its last offer unlocks the rest and adds a new one
 * (two seconds later, worked out when it is next opened, so nothing ticks).
 * <p>
 * Galacticraft's villager has no trading of its own (an unused list, no IMerchant), so a small IMerchant stands in for
 * it here rather than a mixin on Galacticraft's class.
 */
public final class AlienTrades {

    public static final String KIND = "ValierTradeKind", OFFERS = "ValierOffers", REFRESH = "ValierRefreshAt";
    public static final String[] KINDS = { "outfitter", "prospector", "gardener" };
    public static final String[] TITLES = { "Alien Outfitter", "Alien Prospector", "Alien Gardener" };
    /** Offers a new villager starts with. */
    static final int START = 3;

    /** One pool entry, resolved. */
    public static final class Entry {

        public final int kind;
        public final ItemStack sell;
        public final int price;
        public final boolean ingots;
        public final String spec;

        Entry(int kind, ItemStack sell, int price, boolean ingots, String spec) {
            this.kind = kind;
            this.sell = sell;
            this.price = price;
            this.ingots = ingots;
            this.spec = spec;
        }
    }

    private static List<Entry> pool;
    private static ItemStack raw, ingot;
    public static final List<String> MISSING = new ArrayList<>();

    private AlienTrades() {}

    public static boolean isAlien(Entity e) {
        return e instanceof micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;
    }

    // ---- the pools ------------------------------------------------------------------------------------------------

    public static synchronized List<Entry> pool() {
        if (pool != null) return pool;
        List<Entry> out = new ArrayList<>();
        MISSING.clear();
        raw = stack("GalacticraftCore:item.meteoricIronRaw", 1);
        if (raw == null) raw = stack("GalacticraftCore:meteoricIronRaw", 1);
        ingot = raw == null ? null : FurnaceRecipes.smelting()
            .getSmeltingResult(raw);
        if (ingot != null) ingot = ingot.copy();
        else ingot = stack("ore:ingotMeteoricIron", 1);
        if (ingot != null) ingot.stackSize = 1;
        for (String line : TweaksConfig.moonTrades) {
            String[] p = line.trim()
                .split("\\|");
            if (p.length < 4) continue;
            int kind = java.util.Arrays.asList(KINDS)
                .indexOf(p[0].trim());
            ItemStack s;
            int count, price;
            try {
                count = Integer.parseInt(p[2].trim());
                price = Integer.parseInt(p[3].trim());
            } catch (NumberFormatException e) {
                MISSING.add(line + " (not numbers)");
                continue;
            }
            s = stack(p[1].trim(), Math.max(1, Math.min(64, count)));
            if (kind < 0 || s == null || price < 1) {
                MISSING.add(line);
                continue;
            }
            boolean ingots = p.length > 4 && "ingot".equalsIgnoreCase(p[4].trim());
            out.add(new Entry(kind, s, Math.min(128, price), ingots, p[1].trim()));
        }
        if (!MISSING.isEmpty()) ValierTweaks.LOG.warn("Alien villager trades: these moonTrades lines name nothing in this pack and are left out: " + MISSING);
        if (raw == null || ingot == null) ValierTweaks.LOG.warn("Alien villager trades: no meteoric iron found; aliens won't trade");
        return pool = out;
    }

    /** "modid:name", "modid:name:meta" or "ore:name" (its first entry). */
    static ItemStack stack(String spec, int n) {
        if (spec.startsWith("ore:")) {
            List<ItemStack> l = OreDictionary.getOres(spec.substring(4));
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            s.stackSize = n;
            return s;
        }
        String[] p = spec.split(":");
        if (p.length < 2) return null;
        int meta = 0;
        if (p.length > 2) try {
            meta = Integer.parseInt(p[2]);
        } catch (NumberFormatException e) {
            return null;
        }
        Item it = GameRegistry.findItem(p[0], p[1]);
        if (it == null) {
            net.minecraft.block.Block b = GameRegistry.findBlock(p[0], p[1]);
            if (b != null) it = Item.getItemFromBlock(b);
        }
        return it == null ? null : new ItemStack(it, n, meta);
    }

    static List<Entry> of(int kind) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : pool()) if (e.kind == kind) out.add(e);
        return out;
    }

    static MerchantRecipe recipe(Entry e) {
        ItemStack pay = (e.ingots ? ingot : raw).copy();
        pay.stackSize = Math.min(64, e.price);
        ItemStack pay2 = null;
        if (e.price > 64) {
            pay2 = pay.copy();
            pay2.stackSize = e.price - 64;
        }
        return new MerchantRecipe(pay, pay2, e.sell.copy()); // 7 uses before it locks, as vanilla
    }

    // ---- one villager -------------------------------------------------------------------------------------------

    /** The villager's kind (0-2), picked now if it has none. */
    public static int kind(Entity v) {
        NBTTagCompound d = v.getEntityData();
        if (!d.hasKey(KIND)) d.setInteger(KIND, new Random(v.getUniqueID()
            .getLeastSignificantBits() ^ v.worldObj.getTotalWorldTime()).nextInt(KINDS.length));
        return Math.floorMod(d.getInteger(KIND), KINDS.length);
    }

    /** Its offers: made the first time, and unlocked and added to when a refresh is due. */
    public static MerchantRecipeList offers(Entity v) {
        NBTTagCompound d = v.getEntityData();
        MerchantRecipeList list = new MerchantRecipeList();
        if (d.hasKey(OFFERS, 10)) list.readRecipiesFromTags(d.getCompoundTag(OFFERS));
        int kind = kind(v);
        boolean changed = false;
        if (list.isEmpty()) {
            for (int i = 0; i < START; i++) changed |= addNew(v, list, kind);
        }
        long due = d.getLong(REFRESH);
        if (due > 0 && v.worldObj.getTotalWorldTime() >= due) {
            Random r = new Random(v.getUniqueID()
                .getMostSignificantBits() ^ due);
            for (Object o : list) {
                MerchantRecipe m = (MerchantRecipe) o;
                if (m.isRecipeDisabled()) m.func_82783_a(r.nextInt(6) + r.nextInt(6) + 2); // as vanilla
            }
            addNew(v, list, kind);
            d.removeTag(REFRESH);
            changed = true;
        }
        if (changed) save(v, list);
        return list;
    }

    /** Adds one offer from its kind's pool it doesn't have yet; false when it has them all. */
    static boolean addNew(Entity v, MerchantRecipeList list, int kind) {
        List<Entry> pool = of(kind);
        List<Entry> left = new ArrayList<>();
        for (Entry e : pool) {
            boolean have = false;
            for (Object o : list) have |= ItemStack.areItemStacksEqual(((MerchantRecipe) o).getItemToSell(), e.sell);
            if (!have) left.add(e);
        }
        if (left.isEmpty() || raw == null || ingot == null) return false;
        Entry e = left.get(v.worldObj.rand.nextInt(left.size()));
        list.add(recipe(e));
        return true;
    }

    static void save(Entity v, MerchantRecipeList list) {
        v.getEntityData()
            .setTag(OFFERS, list.getRecipiesAsTags());
    }

    // ---- the menu -------------------------------------------------------------------------------------------------

    /** Stands in for the villager in the vanilla trade menu. */
    public static final class Merchant implements net.minecraft.entity.IMerchant {

        public final Entity villager;
        EntityPlayer customer;
        MerchantRecipeList list;

        public Merchant(Entity villager) {
            this.villager = villager;
        }

        @Override
        public void setCustomer(EntityPlayer p) {
            customer = p;
            if (p == null && list != null) save(villager, list);
        }

        @Override
        public EntityPlayer getCustomer() {
            if (customer != null && (villager.isDead || customer.getDistanceSqToEntity(villager) > 64)) return null;
            return customer;
        }

        @Override
        public MerchantRecipeList getRecipes(EntityPlayer p) {
            if (list == null) list = offers(villager);
            return list;
        }

        @Override
        @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
        public void setRecipes(MerchantRecipeList l) {}

        @Override
        public void useRecipe(MerchantRecipe r) {
            r.incrementToolUses();
            villager.playSound("mob.villager.yes", 1F, 1F);
            MerchantRecipeList l = getRecipes(customer);
            if (!l.isEmpty() && r.hasSameIDsAs((MerchantRecipe) l.get(l.size() - 1)))
                villager.getEntityData().setLong(REFRESH, villager.worldObj.getTotalWorldTime() + 40);
            save(villager, l);
        }

        @Override
        public void func_110297_a_(ItemStack s) {}
    }

    /** Opens the villager's trades for a player (server side); false when it has nothing to sell. */
    public static boolean open(EntityPlayer p, Entity v) {
        if (v.worldObj.isRemote || v.isDead) return false;
        if (pool().isEmpty() || raw == null || ingot == null) return false;
        Merchant m = new Merchant(v);
        if (m.getRecipes(p).isEmpty()) return false;
        m.setCustomer(p);
        p.displayGUIMerchant(m, TITLES[kind(v)]);
        return true;
    }

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onInteract(EntityInteractEvent e) {
            if (!TweaksConfig.moonTradesOn || !isAlien(e.target) || e.entityPlayer == null) return;
            ItemStack held = e.entityPlayer.getHeldItem();
            if (held != null && held.getItem() == net.minecraft.init.Items.name_tag) return;
            if (open(e.entityPlayer, e.target)) e.setCanceled(true);
        }
    }

}
