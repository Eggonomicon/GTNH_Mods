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

    private final boolean tower, basin;

    GrandShape(String layout) {
        this(layout, "");
    }

    GrandShape(String layout, String id) {
        tower = "prismatic_fractionator".equals(id);
        basin = "arcane_neutralization_basin".equals(id);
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
        int n = sections(length);
        if (x < 0 || x >= width || d < 0 || y < 0) return -2;
        // The old box never moves. Only the added stock beyond the rear or crown is new.
        if (basin && d >= depth && d < depth + n) {
            if (y == 0) return CASING;
            if (y == 1 || y == 2) return x == 0 || x == width - 1 ? FRAME : x == 2 ? SPINDLE : SIGHT;
            return -2;
        }
        if (tower && y >= at.length && y < at.length + n && x >= 1 && x <= 3 && d >= 1 && d <= 3) {
            if (x == 2 && d == 2) return SPINDLE;
            return x != 2 && d != 2 ? FRAME : SIGHT;
        }
        return y < 0 || y >= at.length || d < 0 || d >= depth || x < 0 || x >= width ? -2 : at[y][d][x];
    }

    @Override
    public int min() {
        return depth;
    }

    @Override
    public int max() {
        return depth + (tower || basin ? 2 : 0);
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
        return at.length + (tower ? 2 : 0);
    }

    /** Length remains the old depth on old saves. On a tower it is the selector for extra vertical trays. */
    public int sections(int length) {
        return Math.max(0, Math.min(max(), length) - min());
    }

    public int baseHeight() {
        return at.length;
    }

    @Override
    public int[] corners(int facing, int length) {
        return super.corners(facing, tower ? depth : length);
    }

    // Validate the core once, then each extra independently. Ignore a partial outer section.
    @Override
    public int find(IBlockAccess w, int x, int y, int z, int facing) {
        if (max() == min()) return super.find(w, x, y, z, facing);
        if (missing(w, x, y, z, facing, min(), null) != 0) return 0;
        for (int l = min() + 1; l <= max(); l++) {
            int h0 = tower ? at.length + sections(l) : 1;
            int h1 = tower ? h0 : 3;
            for (int h = h0; h <= h1; h++) for (int d = tower ? 1 : l - 1; d < (tower ? depth : l); d++)
                for (int a = low(); a <= high(); a++) {
                    int k = part(a, h, d, l);
                    if (k < 0) continue;
                    int[] o = offset(facing, a, h, d);
                    if (!fits(w, x + o[0], y + o[1], z + o[2], k)) return l - 1;
                }
        }
        return max();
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
        if ((tower || basin) && w instanceof net.minecraft.world.World && !((net.minecraft.world.World) w).blockExists(x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        return b == ModBlocks.grandPart ? (w.getBlockMetadata(x, y, z) & 7) == kind : kind == SERVICE && b == ModBlocks.grandHatch;
    }

    @Override
    public boolean fits(ItemStack s, int kind) {
        if (s == null) return false;
        return s.getItem() == Item.getItemFromBlock(ModBlocks.grandPart) ? s.getItemDamage() == kind : kind == SERVICE && s.getItem() == Item.getItemFromBlock(ModBlocks.grandHatch);
    }
}
