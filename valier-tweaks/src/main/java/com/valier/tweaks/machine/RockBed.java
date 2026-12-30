package com.valier.tweaks.machine;

import java.util.Collections;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;

/** Reads only already-loaded face neighbours. Circuit recipes never silently switch to free cobblestone. */
final class RockBed extends SoloWork {

    static final int WET = 1, HOT = 2, ABOVE = 4, BELOW = 8, SOUL = 16;
    static final int PLAIN = 0, RED = 1, GLOW = 2, ICE = 3, MAGMA = 4, NONE = -1;
    private static final int[] DX = { 1, -1, 0, 0, 0, 0 };
    private static final int[] DZ = { 0, 0, 1, -1, 0, 0 };
    private final ItemStack[] feed = new ItemStack[5];
    private final ItemStack[] result = new ItemStack[5];

    RockBed() {
        feed[RED] = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Redstone, 1L);
        feed[GLOW] = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Glowstone, 1L);
        result[RED] = new ItemStack(Blocks.obsidian);
        result[GLOW] = new ItemStack(Blocks.netherrack);
        if (Mods.EtFuturumRequiem.isModLoaded()) {
            feed[ICE] = GTModHandler.getModItem(Mods.EtFuturumRequiem.ID, "blue_ice", 1, 0);
            feed[MAGMA] = GTModHandler.getModItem(Mods.EtFuturumRequiem.ID, "magma", 1, 0);
            result[ICE] = GTOreDictUnificator.get(OrePrefixes.stone, Materials.Basalt, 1L);
            result[MAGMA] = GTModHandler.getModItem(Mods.EtFuturumRequiem.ID, "cobbled_deepslate", 1, 0);
        }
    }

    int ingredient(ItemStack s) {
        if (s != null && s.stackSize > 0) for (int i = RED; i <= MAGMA; i++)
            if (feed[i] != null && result[i] != null && TileMachine.same(feed[i], s)) return i;
        return NONE;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return ingredient(s) != NONE;
    }

    static int neighbours(World w, int x, int y, int z) {
        if (w == null) return 0;
        int seen = 0;
        for (int i = 0; i < 6; i++) {
            int a = x + DX[i], h = y + (i == 4 ? 1 : i == 5 ? -1 : 0), b = z + DZ[i];
            if (!w.blockExists(a, h, b)) continue;
            Block block = w.getBlock(a, h, b);
            if (block == Blocks.water && i < 4) seen |= WET;
            if (block == Blocks.lava) seen |= i < 4 ? HOT : i == 4 ? ABOVE : BELOW;
            if (block == Blocks.soul_sand && i == 5) seen |= SOUL;
        }
        return seen;
    }

    static int match(int mask, int circuit, int item) {
        boolean water = (mask & WET) != 0, lava = (mask & (HOT | ABOVE | BELOW)) != 0;
        if (circuit == 0) return water && (mask & (HOT | ABOVE)) != 0 ? PLAIN : NONE;
        if (circuit == 1 && (mask & (HOT | SOUL)) == (HOT | SOUL) && (item == ICE || item == MAGMA)) return item;
        if (water && lava && (circuit == 1 && item == RED || circuit == 6 && item == GLOW)) return item;
        return NONE;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        int env = neighbours(m.getWorldObj(), m.xCoord, m.yCoord, m.zCoord);
        int route = match(env, m.circuit, NONE);
        ItemStack feedStack = null;
        for (int i = 0; route == NONE && i < TileRecipeMachine.IN; i++) {
            if (m.slots[i] == null) continue;
            route = match(env, m.circuit, ingredient(m.slots[i]));
            if (route != NONE) feedStack = m.slots[i];
        }
        if (route == NONE) return null;
        boolean consume = route == RED || route == GLOW;
        int p = m.atOnce(30, 1, m.parallel());
        if (consume) p = Math.min(p, feedStack.stackSize);
        ItemStack item = route == PLAIN ? new ItemStack((env & ABOVE) != 0 ? Blocks.stone : Blocks.cobblestone) : result[route].copy();
        ItemStack[] products = { item };
        while (p > 0 && !m.fits(products, null, p)) p--;
        if (p == 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        item.stackSize = p;
        TileRecipeMachine.Job j = job(m, Collections.singletonList(item), p, 30, route == RED ? 128 : 16);
        if (consume) {
            feedStack.stackSize -= p;
            tidy(m);
        }
        m.markDirty();
        return j;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.circuit == 1) return "Redstone or catalyst";
        if (m.circuit == 6) return "Glowstone + lava";
        return m.circuit == 0 ? "Side water + lava" : "Use -, 1 or 6";
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.rockBreakerFakeRecipes.unlocalizedName };
    }
}
