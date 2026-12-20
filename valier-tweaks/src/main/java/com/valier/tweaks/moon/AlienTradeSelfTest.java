package com.valier.tweaks.moon;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.IMerchant;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.8.0, {@code valiertweaks selftest trades}: alien villagers trade. The pools resolve, a right-click opens the trade
 * menu, a trade takes meteoric iron and gives the item, offers lock after 7 uses and unlock (with a new offer) after
 * the last offer is traded, the offers survive save and load, and all three kinds turn up, each selling from its pool.
 */
public final class AlienTradeSelfTest {

    final WorldServer world = DimensionManager.getWorld(0);
    IMerchant opened;
    String openedTitle;

    public void run() {
        int x = (SelfTest.CX + 30) << 4, z = (SelfTest.CZ + 2) << 4;
        world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        int y = world.getHeightValue(x, z) + 1;
        FakePlayer p = new FakePlayer(world, new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000000d4"), "TradeTester")) {

            @Override
            public void displayGUIMerchant(IMerchant m, String title) {
                opened = m;
                openedTitle = title;
            }

            @Override
            public void addChatMessage(net.minecraft.util.IChatComponent message) {}
        };
        p.setPosition(x + 0.5, y, z + 1.5);
        List<AlienTrades.Entry> pool = AlienTrades.pool();
        int[] per = new int[4];
        for (AlienTrades.Entry e : pool) if ((e.worlds & AlienTrades.MOON) != 0) per[e.kind]++; // 2.9.0: the planets' lines and Mystics are apart
        SelfTest.log("trades: pool " + pool.size() + " offers (outfitter " + per[0] + ", prospector " + per[1] + ", gardener " + per[2]
            + "); left out: " + AlienTrades.MISSING);
        SelfTest.check(per[0] >= 6 && per[1] >= 6 && per[2] >= 6, "each kind's pool resolves in this pack (" + per[0] + " / " + per[1] + " / "
            + per[2] + ")");
        EntityAlienVillager v = new EntityAlienVillager(world);
        v.setPosition(x + 0.5, y, z + 0.5);
        world.spawnEntityInWorld(v);
        EntityInteractEvent ev = new EntityInteractEvent(p, v);
        new AlienTrades.Events().onInteract(ev);
        SelfTest.check(opened != null && ev.isCanceled() && openedTitle != null && openedTitle.startsWith("Alien"),
            "a right-click on an alien villager opens the trade menu (" + openedTitle + ")");
        AlienTrades.Merchant m = opened instanceof AlienTrades.Merchant ? (AlienTrades.Merchant) opened : new AlienTrades.Merchant(v);
        m.setCustomer(p);
        MerchantRecipeList list = m.getRecipes(p);
        SelfTest.check(list.size() == 3, "a new villager offers 3 trades (" + list.size() + ")");
        MerchantRecipe r0 = (MerchantRecipe) list.get(0);
        ItemStack pay = r0.getItemToBuy(), sell = r0.getItemToSell();
        SelfTest.log("trades: first offer " + pay.stackSize + " " + pay.getDisplayName() + " for " + sell.stackSize + " " + sell.getDisplayName());
        boolean meteoric = pay.getUnlocalizedName()
            .toLowerCase()
            .contains("meteor");
        ContainerMerchant c = new ContainerMerchant(p.inventory, m, world);
        Slot in = c.getSlot(0), out = c.getSlot(2);
        in.putStack(pay.copy());
        if (r0.hasSecondItemToBuy()) c.getSlot(1)
            .putStack(r0.getSecondItemToBuy()
                .copy());
        ItemStack got = out.getStack();
        boolean shows = got != null && ItemStack.areItemStacksEqual(got, sell);
        if (got != null) out.onPickupFromSlot(p, got.copy());
        SelfTest.log("trades: first trade shows " + shows + ", paid " + (in.getStack() == null) + ", uses " + countUses(r0) + ", gave "
            + (got == null ? "nothing" : got.stackSize + " " + got.getDisplayName()) + ", sells " + sell.stackSize);
        SelfTest.check(meteoric && shows && in.getStack() == null && countUses(r0) == 1,
            "a trade takes the meteoric iron and gives the item (" + (got == null ? "nothing" : got.getDisplayName()) + ", paid "
                + (in.getStack() == null) + ")");
        // 2.10.0: every offer in the pool goes through the trade menu (one Frequency Module trade failed once)
        List<String> bad = new java.util.ArrayList<>();
        for (AlienTrades.Entry e : pool) {
            AlienTrades.Merchant one = new AlienTrades.Merchant(v);
            one.list = new MerchantRecipeList();
            MerchantRecipe r = AlienTrades.recipe(e);
            one.list.add(r);
            one.setCustomer(p);
            ContainerMerchant k = new ContainerMerchant(p.inventory, one, world);
            k.getSlot(0)
                .putStack(r.getItemToBuy()
                    .copy());
            if (r.hasSecondItemToBuy()) k.getSlot(1)
                .putStack(r.getSecondItemToBuy()
                    .copy());
            ItemStack g = k.getSlot(2)
                .getStack();
            boolean show = g != null && ItemStack.areItemStacksEqual(g, r.getItemToSell());
            if (g != null) k.getSlot(2)
                .onPickupFromSlot(p, g.copy());
            boolean paid = k.getSlot(0)
                .getStack() == null && k.getSlot(1)
                    .getStack() == null;
            if (!show || !paid || countUses(r) != 1) bad.add(e.spec + " (shows " + show + ", paid " + paid + ", uses " + countUses(r) + ", gave "
                + (g == null ? "nothing" : g.stackSize + " " + g.getDisplayName()) + " for " + r.getItemToSell().stackSize + ")");
            one.list = null;
        }
        SelfTest.check(bad.isEmpty(), "every offer in the pool trades through the menu (" + pool.size() + " offers; failing: " + bad + ")");
        for (int i = 0; i < 6; i++) m.useRecipe(r0);
        SelfTest.check(r0.isRecipeDisabled(), "an offer locks after 7 trades");
        int before = list.size();
        m.useRecipe((MerchantRecipe) list.get(list.size() - 1));
        m.setCustomer(null);
        long due = v.getEntityData()
            .getLong(AlienTrades.REFRESH);
        v.getEntityData()
            .setLong(AlienTrades.REFRESH, 1); // as if the two seconds had gone by
        MerchantRecipeList again = new AlienTrades.Merchant(v).getRecipes(p);
        SelfTest.check(due > 0 && !((MerchantRecipe) again.get(0)).isRecipeDisabled() && again.size() == before + 1,
            "trading the last offer unlocks the others and adds one (" + before + " to " + again.size() + ")");
        NBTTagCompound t = new NBTTagCompound();
        v.writeToNBT(t);
        EntityAlienVillager v2 = new EntityAlienVillager(world);
        v2.readFromNBT(t);
        MerchantRecipeList loaded = AlienTrades.offers(v2);
        boolean same = loaded.size() == again.size() && AlienTrades.kind(v2) == AlienTrades.kind(v);
        for (int i = 0; same && i < loaded.size(); i++)
            same = ItemStack.areItemStacksEqual(((MerchantRecipe) loaded.get(i)).getItemToSell(), ((MerchantRecipe) again.get(i)).getItemToSell());
        SelfTest.check(same, "the offers and kind survive save and load (" + loaded.size() + " offers)");
        Set<Integer> kinds = new HashSet<>();
        boolean fromPool = true;
        for (int i = 0; i < 30; i++) {
            EntityAlienVillager w = new EntityAlienVillager(world);
            w.setPosition(x + 0.5, y, z + 0.5);
            int k = AlienTrades.kind(w);
            kinds.add(k);
            for (Object o : AlienTrades.offers(w)) {
                ItemStack s = ((MerchantRecipe) o).getItemToSell();
                boolean in_ = false;
                for (AlienTrades.Entry e : pool) in_ |= e.kind == k && (e.worlds & AlienTrades.MOON) != 0 && ItemStack.areItemStacksEqual(e.sell, s);
                fromPool &= in_;
            }
        }
        SelfTest.check(kinds.size() == 3 && fromPool, "all three kinds turn up among 30 villagers, each selling only from its own pool ("
            + kinds + ")");
        v.setDead();
        SelfTest.summary();
    }

    static int countUses(MerchantRecipe r) {
        NBTTagCompound t = r.writeToTags();
        return t.getInteger("uses");
    }
}
