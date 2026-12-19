package com.valier.tweaks.thaum;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

/**
 * {@code valiertweaks selftest prism} (2.8.0): the Aspect Prism's tag holds 1 of every aspect in Aspect.aspects; a real
 * Alchemical Furnace smelts one into 1 of each essentia (beyond its 50 vis) and only when empty; a Thaumometer scan
 * of it gives every aspect; it has no recipe.
 */
public final class AspectPrismSelfTest {

    public void run() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            SelfTest.check(false, "prism: Thaumcraft is loaded");
            SelfTest.summary();
            return;
        }
        try {
            Tc.run();
        } finally {
            SelfTest.summary();
        }
    }

    static final class Tc {

        static void run() {
            int all = thaumcraft.api.aspects.Aspect.aspects.size();
            ItemStack prism = new ItemStack(ModBlocks.aspectPrism);
            Object raw = thaumcraft.api.ThaumcraftApi.objectTags.get(java.util.Arrays.asList(ModBlocks.aspectPrism, 0));
            thaumcraft.api.aspects.AspectList tags = thaumcraft.common.lib.crafting.ThaumcraftCraftingManager.getObjectTags(prism);
            SelfTest.log("prism probe: stored " + (raw == null ? "none" : ((thaumcraft.api.aspects.AspectList) raw).size()) + ", getObjectTags "
                + (tags == null ? "none" : tags.size()) + ", bonus " + thaumcraft.common.lib.crafting.ThaumcraftCraftingManager.getBonusTags(prism, tags == null ? null : tags.copy()).size()
                + ", same object " + (raw == tags) + ", class " + (raw == null ? "" : raw.getClass().getName()));
            tags = thaumcraft.common.lib.crafting.ThaumcraftCraftingManager.getBonusTags(prism, tags);
            boolean ones = tags != null;
            if (ones) for (thaumcraft.api.aspects.Aspect a : thaumcraft.api.aspects.Aspect.aspects.values()) ones &= tags.getAmount(a) == 1;
            SelfTest.check(ones && tags.size() == all && AspectPrism.count == all,
                "prism: its tag holds 1 of each of the " + all + " aspects in Aspect.aspects (tag " + (tags == null ? "none" : tags.size()
                    + ", vis " + tags.visSize()) + "; addons: " + addons() + ")");

            // A real Alchemical Furnace.
            WorldServer w = DimensionManager.getWorld(0);
            int x = SelfTest.CX * 16 + 3, y = 200, z = SelfTest.CZ * 16 + 3;
            w.getChunkProvider().loadChunk(x >> 4, z >> 4);
            w.setBlock(x, y, z, thaumcraft.common.config.ConfigBlocks.blockStoneDevice, 0, 3);
            thaumcraft.common.tiles.TileAlchemyFurnace f = (thaumcraft.common.tiles.TileAlchemyFurnace) w.getTileEntity(x, y, z);
            try {
                SelfTest.check(f != null, "prism: an Alchemical Furnace placed (" + (f == null ? "no tile" : f.getClass().getSimpleName()) + ")");
                if (f == null) return;
                net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) (Object) f;
                net.minecraft.tileentity.TileEntity te = (net.minecraft.tileentity.TileEntity) (Object) f;
                inv.setInventorySlotContents(0, new ItemStack(ModBlocks.aspectPrism, 2));
                inv.setInventorySlotContents(1, new ItemStack(Items.coal, 8));
                int t = 0;
                while (t < 4000 && (inv.getStackInSlot(0) == null || inv.getStackInSlot(0).stackSize == 2)) { te.updateEntity(); t++; }
                boolean each = f.aspects.size() == all;
                for (thaumcraft.api.aspects.Aspect a : thaumcraft.api.aspects.Aspect.aspects.values()) each &= f.aspects.getAmount(a) == 1;
                SelfTest.check(each && f.vis == all, "prism: the furnace smelted one into 1 of each essentia (" + f.aspects.size() + " aspects, vis "
                    + f.vis + ", after " + t + " ticks; a plain furnace holds 50)");
                for (int i = 0; i < 2000; i++) te.updateEntity();
                ItemStack left = inv.getStackInSlot(0);
                SelfTest.check(left != null && left.stackSize == 1 && f.vis == all,
                    "prism: the second one waits while the furnace still holds essentia (left " + (left == null ? 0 : left.stackSize) + ", vis " + f.vis + ")");
            } finally {
                w.setBlockToAir(x, y, z);
            }

            // A Thaumometer scan of the item.
            thaumcraft.api.research.ScanResult scan = new thaumcraft.api.research.ScanResult((byte) 1,
                net.minecraft.item.Item.getIdFromItem(ModBlocks.aspectPrism), 0, null, "");
            thaumcraft.api.aspects.AspectList seen = thaumcraft.common.lib.research.ScanManager.getScanAspects(scan, w);
            boolean every = seen != null && seen.size() == all;
            if (every) for (thaumcraft.api.aspects.Aspect a : thaumcraft.api.aspects.Aspect.aspects.values()) every &= seen.getAmount(a) == 1;
            SelfTest.check(every, "prism: a Thaumometer scan of it shows all " + all + " aspects (" + (seen == null ? "none" : seen.size()) + ")");

            // No recipe makes it.
            boolean none = true;
            for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) {
                ItemStack out = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
                if (out != null && out.getItem() == ModBlocks.aspectPrism) none = false;
            }
            SelfTest.check(none, "prism: no crafting recipe makes it");
        }

        static String addons() {
            StringBuilder b = new StringBuilder();
            int n = 0;
            for (thaumcraft.api.aspects.Aspect a : thaumcraft.api.aspects.Aspect.aspects.values()) {
                if (++n <= 48) continue; // Thaumcraft's own 48 come first
                if (b.length() > 0) b.append(' ');
                b.append(a.getTag());
            }
            return b.toString();
        }
    }
}
