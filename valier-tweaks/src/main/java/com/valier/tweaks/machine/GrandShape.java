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

    public static final int CASING = 0, FRAME = 1, SIGHT = 2, SPINDLE = 3, SERVICE = 4, COKE = 5, FIRE = 6, TAP = 7, KINDS = 8;

    /** {layer}{depth}{place}: the kind, -1 the controller, -2 nothing. */
    private final int[][][] at;
    private final int width, depth, left;

    private final boolean battery;
    private final boolean switchyard;
    private final boolean tower, basin, stepTower, spire;
    private final boolean pile;
    private final boolean precision;
    private final boolean inverter;
    private final boolean fishery;
    private final boolean alembic;
    private final boolean grout;
    private final boolean mantle;
    private final boolean digester;
    private final boolean windmill;
    private final boolean bloom;
    private final boolean refinery;
    private final boolean crucible;
    private final boolean engine;
    private final int flue;

    GrandShape(String layout) {
        this(layout, "");
    }

    GrandShape(String layout, String id) {
        battery = "aether_lapotronic_bank".equals(id);
        switchyard = "aether_switchyard".equals(id);
        pile = "earthfire_retort".equals(id);
        precision = "prismatic_assembler".equals(id);
        inverter = "prism_inverter".equals(id);
        fishery = "tideglass_fishery".equals(id);
        alembic = "alembic_court".equals(id);
        grout = "grout_spire".equals(id);
        mantle = "mantle_well".equals(id);
        digester = "solstice_digester".equals(id);
        windmill = "gale_mill".equals(id);
        bloom = "bloom_chamber".equals(id);
        refinery = "astral_fractionator".equals(id);
        crucible = "celestial_crucible".equals(id);
        engine = "cinderheart_engine".equals(id) || "wyrmheart_engine".equals(id) || "pitchfire_burner".equals(id);
        flue = "zephyr_sanctum".equals(id) ? 2 : "ember_cokery".equals(id) ? 1 : "firebrick_bloomery".equals(id) ? 3 : 0;
        tower = "prismatic_fractionator".equals(id);
        stepTower = "runic_step_tower".equals(id);
        spire = "heliostat_spire".equals(id);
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
                    int k = "BFGKHWRV".indexOf(rows[z].charAt(x));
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
        if (battery) {
            if (d >= depth || length < 5 || length > 9 || y > length - 2) return -2;
            return at[y < 2 ? y : y == length - 2 ? 3 : 2][d][x];
        }
        // Length is height minus one here. Slide the cap up, repeating only the middle.
        if (stepTower) {
            if (d >= depth || y > length || length < 3 || length > 9) return -2;
            return at[y == 0 ? 0 : y == length ? 3 : 1][d][x];
        }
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
        return (battery || stepTower) ? 9 : depth + (tower || basin ? 2 : 0);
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
        return battery ? 8 : stepTower ? 10 : at.length + (tower ? 2 : 0);
    }

    /** Length remains the old depth on old saves. On a tower it is the selector for extra vertical trays. */
    public int sections(int length) {
        return Math.max(0, Math.min(max(), length) - min());
    }

    public int baseHeight() {
        return at.length;
    }

    /** How many blocks high it stands at that length, where its corners give the tallest it can be. */
    public int tall(int length) {
        return battery ? length - 1 : stepTower ? length + 1 : tower ? at.length + sections(length) : top() - bottom() + 1;
    }

    @Override
    public int[] corners(int facing, int length) {
        return super.corners(facing, battery || tower || stepTower ? depth : length);
    }

    // Validate the core once, then each extra independently. Ignore a partial outer section.
    @Override
    public int find(IBlockAccess w, int x, int y, int z, int facing) {
        if (!clearFlue(w, x, y, z, facing)) return 0;
        if (battery) {
            // The first glass centre is the cap. Reject a gap and never fetch an unloaded cell.
            for (int l = 5; l <= 9; l++) {
                int[] o = offset(facing, 0, l - 1, 2);
                int a = x + o[0], b = y + o[1], c = z + o[2];
                if (fits(w, a, b, c, SIGHT)) return missing(w, x, y, z, facing, l, null) == 0 ? l : 0;
                if (!fits(w, a, b, c, SPINDLE)) return 0;
            }
            return 0;
        }
        if (stepTower) {
            // Inspect the spindle position first. A casing there is the only possible cap.
            for (int l = 3; l <= 9; l++) {
                int[] o = offset(facing, 0, l + 1, 1);
                if (fits(w, x + o[0], y + o[1], z + o[2], CASING))
                    return missing(w, x, y, z, facing, l, null) == 0 ? l : 0;
                if (!fits(w, x + o[0], y + o[1], z + o[2], SPINDLE)) return 0;
            }
            return 0;
        }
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

    public static boolean port(int kind) {
        return kind == SERVICE || kind == TAP;
    }

    boolean clearFlue(IBlockAccess w, int x, int y, int z, int facing) {
        if (flue == 0) return true;
        net.minecraftforge.common.util.ForgeDirection dir = net.minecraftforge.common.util.ForgeDirection.getOrientation(facing);
        for (int h = 1; h <= flue; h++) {
            int a = x - dir.offsetX, b = z - dir.offsetZ;
            if (w instanceof net.minecraft.world.World && !((net.minecraft.world.World) w).blockExists(a, y + h, b)) return false;
            if (w.getBlock(a, y + h, b) != net.minecraft.init.Blocks.air) return false;
        }
        return true;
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
        if ((switchyard || battery || spire || stepTower || mantle || grout || alembic || digester || fishery || inverter || pile || precision || windmill || bloom || refinery || crucible || engine || tower || basin || flue != 0) && w instanceof net.minecraft.world.World && !((net.minecraft.world.World) w).blockExists(x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        return b == ModBlocks.grandPart ? (w.getBlockMetadata(x, y, z) & 7) == kind : port(kind) && b == ModBlocks.grandHatch
            && (!(switchyard || stepTower) || (w.getBlockMetadata(x,y,z) & 7) == BlockGrandPart.ENERGY);
    }

    @Override
    public boolean fits(ItemStack s, int kind) {
        if (s == null) return false;
        return s.getItem() == Item.getItemFromBlock(ModBlocks.grandPart) ? s.getItemDamage() == kind : port(kind) && s.getItem() == Item.getItemFromBlock(ModBlocks.grandHatch)
            && (!(switchyard || stepTower) || s.getItemDamage() == BlockGrandPart.ENERGY);
    }
}
