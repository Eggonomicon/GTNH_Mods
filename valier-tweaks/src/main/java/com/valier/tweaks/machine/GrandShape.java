package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.ModBlocks;

/**
 * 2.22.0: how a large machine is built ({@link GrandLayouts}): one size each, on a floor of casings with the controller in
 * the middle of its front edge and two service casings at the back, either of which may be any hatch instead.
 */
public final class GrandShape extends Shape {

    public static final int CASING = 0, FRAME = 1, SIGHT = 2, SPINDLE = 3, SERVICE = 4, KINDS = 5;

    /** {layer}{depth}{place}: the kind, -1 the controller, -2 nothing. */
    private final int[][][] at;
    private final int width, depth, left;

    GrandShape(String layout) {
        String[] layers = layout.split("\\|");
        at = new int[layers.length][][];
        int c = -1;
        for (int y = 0; y < layers.length; y++) {
            String[] rows = layers[y].split("/");
            at[y] = new int[rows.length][];
            for (int z = 0; z < rows.length; z++) {
                at[y][z] = new int[rows[z].length()];
                for (int x = 0; x < rows[z].length(); x++) {
                    int k = "BFGKH".indexOf(rows[z].charAt(x));
                    at[y][z][x] = k >= 0 ? k : rows[z].charAt(x) == 'C' ? -1 : -2;
                    if (at[y][z][x] == -1) c = x;
                }
            }
        }
        left = -c;
        width = at[0][0].length;
        depth = at[0].length;
    }

    /** a goes from west to east for one that faces north, as in its model. */
    @Override
    public int part(int a, int h, int d, int length) {
        int y = h - 1, x = a - left;
        return y < 0 || y >= at.length || d < 0 || d >= depth || x < 0 || x >= width ? -2 : at[y][d][x];
    }

    @Override
    public int min() {
        return depth;
    }

    @Override
    public int max() {
        return depth;
    }

    @Override
    public int low() {
        return left;
    }

    @Override
    public int high() {
        return left + width - 1;
    }

    @Override
    public int bottom() {
        return 1;
    }

    @Override
    public int top() {
        return at.length;
    }

    public int width() {
        return width;
    }

    @Override
    public int kinds() {
        return KINDS;
    }

    @Override
    public ItemStack item(int kind) {
        return new ItemStack(ModBlocks.grandPart, 1, kind);
    }

    @Override
    public boolean fits(IBlockAccess w, int x, int y, int z, int kind) {
        Block b = w.getBlock(x, y, z);
        return b == ModBlocks.grandPart ? (w.getBlockMetadata(x, y, z) & 7) == kind : kind == SERVICE && b == ModBlocks.grandHatch;
    }

    @Override
    public boolean fits(ItemStack s, int kind) {
        if (s == null) return false;
        return s.getItem() == Item.getItemFromBlock(ModBlocks.grandPart) ? s.getItemDamage() == kind : kind == SERVICE && s.getItem() == Item.getItemFromBlock(ModBlocks.grandHatch);
    }
}
