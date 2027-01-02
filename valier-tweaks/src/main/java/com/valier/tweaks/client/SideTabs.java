package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.machine.Sides;
import com.valier.tweaks.storage.SideMenu;
import com.valier.tweaks.storage.StoreSides;

/**
 * 2.33.0: six small tabs down a menu's left, one for each side of its block, as GregTech shows the covers of a machine: what
 * stands there, and an arrow for what goes in or out by itself (gold: items, blue: fluids). A click opens that side: Pull in
 * (a conveyor or pump on import), Push out (on export), or neither.
 */
final class SideTabs {

    /** What a menu tells its tabs. */
    interface Of {

        boolean shown();

        /** Items 0 to 5, fluids 6 to 11: one of {@link Sides}' modes. */
        int mode(int i);

        /** {@link StoreSides#ITEMS} and {@link StoreSides#FLUIDS}, together 3. */
        int kinds();

        /** A machine: its sides can also be only in, only out or shut. */
        boolean machine();

        /** A multiblock: its sides are its hatches'. */
        boolean hall();

        int facing();

        int[] at();
    }

    static final int W = 25, H = 18, TOP = 4;
    private static final int GOLD = 0xFFFFB84A, BLUE = 0xFF52C0FF;
    /** The modes the third button goes through, for a machine. */
    private static final int[] PASSIVE = { Sides.BOTH, Sides.IN, Sides.OUT, Sides.CLOSED };

    private final ValierScreen s;
    private final Of of;
    /** The side shown in full, -1: none. */
    int open = -1;
    private int px, py, pw, ph;
    private final List<ValierScreen.Widget> buttons = new ArrayList<>();
    /** It draws its own tooltip now: the menu's under it stay away. */
    private boolean telling;
    String hint = "";

    SideTabs(ValierScreen s, Of of) {
        this.s = s;
        this.of = of;
    }

    /** A storage block's, or null when it has none. */
    static SideTabs of(ValierScreen s) {
        if (!(s.inventorySlots instanceof SideMenu)) return null;
        SideMenu m = (SideMenu) s.inventorySlots;
        return new SideTabs(s, new Of() {

            @Override
            public boolean shown() {
                return m.sideKinds() != 0;
            }

            @Override
            public int mode(int i) {
                int[] l = m.sides();
                return i < l.length ? l[i] : Sides.BOTH;
            }

            @Override
            public int kinds() {
                return m.sideKinds();
            }

            @Override
            public boolean machine() {
                return false;
            }

            @Override
            public boolean hall() {
                return false;
            }

            @Override
            public int facing() {
                int[] at = m.at();
                return StoreSides.facing(Minecraft.getMinecraft().theWorld.getTileEntity(at[0], at[1], at[2]));
            }

            @Override
            public int[] at() {
                return m.at();
            }
        });
    }

    boolean shown() {
        return of.shown();
    }

    /** Nearer together in a low menu, so that they end above the look button. */
    private int y(int side) {
        return s.top() + TOP + side * Math.max(H - 1, Math.min(H + 2, (s.high() - 26) / 6));
    }

    int at(int mx, int my) {
        if (shown()) for (int i = 0; i < 6; i++) if (mx >= s.left() - W && mx < s.left() && my >= y(i) && my < y(i) + H) return i;
        return -1;
    }

    /** For NEI's panels. */
    boolean covers(int x, int y, int w, int h) {
        return shown() && x < s.left() && x + w > s.left() - W && y < y(5) + H && y + h > y(0);
    }

    /** The open side's panel lies there. */
    boolean over(int mx, int my) {
        return shown() && open >= 0 && mx >= s.left() + px && mx < s.left() + px + pw && my >= s.top() + py && my < s.top() + py + ph;
    }

    boolean quiet(int mx, int my) {
        return !telling && over(mx, my);
    }

    // ---- what stands there -----------------------------------------------------------------------------------------------------

    static ItemStack beside(World w, int x, int y, int z, ForgeDirection d) {
        x += d.offsetX;
        y += d.offsetY;
        z += d.offsetZ;
        try {
            return w == null || w.isAirBlock(x, y, z) ? null : w.getBlock(x, y, z)
                .getPickBlock(new net.minecraft.util.MovingObjectPosition(x, y, z, d.getOpposite()
                    .ordinal(), net.minecraft.util.Vec3.createVectorHelper(x + .5, y + .5, z + .5)), w, x, y, z, Minecraft.getMinecraft().thePlayer);
        } catch (RuntimeException none) {
            return null;
        }
    }

    private ItemStack block(int side) {
        int[] at = of.at();
        return of.hall() ? null : beside(Minecraft.getMinecraft().theWorld, at[0], at[1], at[2], Sides.way(of.facing(), side));
    }

    private String name(int side) {
        if (of.hall()) return "its hatches there";
        ItemStack b = block(side);
        return b == null || b.getItem() == null ? "nothing there" : b.getDisplayName();
    }

    /** Whether the block there can hold items or fluids at all. */
    private boolean holds(int side, boolean fluid) {
        if (of.hall()) return true;
        int[] at = of.at();
        ForgeDirection d = Sides.way(of.facing(), side);
        TileEntity te = Minecraft.getMinecraft().theWorld.getTileEntity(at[0] + d.offsetX, at[1] + d.offsetY, at[2] + d.offsetZ);
        return fluid ? te instanceof IFluidHandler : te instanceof IInventory;
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------------------

    void draw(int mx, int my) {
        if (!shown()) {
            open = -1;
            return;
        }
        int hover = at(mx, my);
        for (int i = 0; i < 6; i++) {
            int x = s.left() - W, y = y(i);
            boolean on = open == i;
            s.rect(x, y, x + W, y + H, 0xFF000000);
            s.rect(x + 1, y + 1, x + W, y + H - 1, on || hover == i ? 0xFFC6C6C6 : 0xFFA4A4A4);
            s.rect(x + 1, y + 1, x + W, y + 2, 0xFFFFFFFF);
            s.rect(x + 1, y + 1, x + 2, y + H - 1, 0xFFFFFFFF);
            if (on) s.rect(x + W - 1, y + 1, x + W + 1, y + H - 1, 0xFFC6C6C6);
            ItemStack b = block(i);
            if (b != null && b.getItem() != null) s.item(b, x + 8, y + 1);
            else {
                String c = Sides.SIDE[i].substring(0, i == 3 ? 2 : 1);
                s.letter(c, x + 16, y + 5);
            }
            if ((of.kinds() & StoreSides.ITEMS) != 0) arrow(x + 3, of.kinds() == 3 ? y + 3 : y + 7, of.mode(i), GOLD);
            if ((of.kinds() & StoreSides.FLUIDS) != 0) arrow(x + 3, of.kinds() == 3 ? y + 10 : y + 7, of.mode(6 + i), BLUE);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** To the right: into the block. To the left: out of it. Dim: only what pipes do there. A cross bar: shut. */
    private static void arrow(int x, int y, int mode, int c) {
        if (mode == Sides.BOTH) return;
        if (mode == Sides.CLOSED) {
            ValierScreen.drawRect(x, y + 2, x + 4, y + 3, 0xFFD05050);
            return;
        }
        boolean in = mode == Sides.PULL || mode == Sides.IN;
        if (mode == Sides.IN || mode == Sides.OUT) c = 0xFF000000 | (c & 0xFEFEFE) >> 1;
        for (int k = 0; k < 3; k++) ValierScreen.drawRect(in ? x + k : x + 2 - k, y + k, (in ? x + k : x + 2 - k) + 2, y + 5 - k, c);
    }

    /** The window has another size: the panel goes where its tab is. */
    void resized() {
        open(open);
    }

    void open(int side) {
        open = side;
        buttons.clear();
        if (side < 0) return;
        int rows = of.kinds() == 3 ? 2 : 1;
        pw = of.machine() ? 204 : 166;
        ph = 32 + 17 * rows;
        px = 3;
        py = Math.max(3, Math.min(s.high() - ph - 4, y(side) - s.top()));
        int y = py + 17;
        for (int f = 0; f < 2; f++) {
            if ((of.kinds() & 1 << f) == 0) continue;
            boolean fluid = f == 1;
            int i = side + 6 * f;
            button(px + 40, y, 42, i, Sides.PULL, "Pull in", lines(fluid, true));
            button(px + 84, y, 48, i, Sides.PUSH, "Push out", lines(fluid, false));
            ValierScreen.Widget rest = s.new Widget(px + 134, y, of.machine() ? 64 : 26, 15, b -> set(i, next(of.mode(i), b == 1)));
            rest.on = () -> passive(of.mode(i));
            rest.text = () -> !of.machine() ? "Off" : passive(of.mode(i)) ? Sides.MODE[of.mode(i)] : "Neither";
            rest.tip = () -> of.machine() ? ValierScreen.lines(EnumChatFormatting.WHITE + "For pipes and hoppers", "In and out, only in, only out, or closed.", EnumChatFormatting.GRAY + "Click: next. Right-click: back.")
                : ValierScreen.lines(EnumChatFormatting.WHITE + "Off", "It moves nothing here by itself.", "Pipes and hoppers still can.");
            buttons.add(rest);
            y += 17;
        }
    }

    private static List<String> lines(boolean fluid, boolean in) {
        String what = fluid ? "fluids" : "items", cover = fluid ? "pump" : "conveyor";
        return in ? ValierScreen.lines(EnumChatFormatting.WHITE + "Pull in " + what, "It fetches them from the block there,", "as a GregTech " + cover + " on import does.")
            : ValierScreen.lines(EnumChatFormatting.WHITE + "Push out " + what, "It hands them to the block there,", "as a GregTech " + cover + " on export does.");
    }

    private void button(int x, int y, int w, int i, int mode, String text, List<String> tip) {
        ValierScreen.Widget b = s.new Widget(x, y, w, 15, k -> set(i, of.mode(i) == mode ? Sides.BOTH : mode));
        b.on = () -> of.mode(i) == mode;
        b.text = () -> text;
        b.tip = () -> tip;
        buttons.add(b);
    }

    private static boolean passive(int mode) {
        return mode != Sides.PULL && mode != Sides.PUSH;
    }

    private int next(int mode, boolean back) {
        if (!of.machine() || !passive(mode)) return Sides.BOTH;
        int at = 0;
        for (int k = 0; k < PASSIVE.length; k++) if (PASSIVE[k] == mode) at = k;
        return PASSIVE[Math.floorMod(at + (back ? -1 : 1), PASSIVE.length)];
    }

    private void set(int i, int mode) {
        s.send(StoreSides.SET, i, mode);
    }

    /** Over everything else of the menu: the open side, and what the tab or button under the mouse is for. */
    void last(int mx, int my) {
        if (!shown()) return;
        GL11.glDisable(GL11.GL_LIGHTING);
        if (open >= 0) {
            GL11.glPushMatrix();
            GL11.glTranslatef(0, 0, 350);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            int x = s.left() + px, y = s.top() + py;
            s.panel(x, y, pw, ph);
            s.small(s.fit(Sides.SIDE[open] + ": " + name(open), pw - 12), x + 6, y + 6, ValierScreen.TEXT);
            int row = y + 17;
            boolean idle = false;
            for (int f = 0; f < 2; f++) {
                if ((of.kinds() & 1 << f) == 0) continue;
                s.small(f == 0 ? "Items" : "Fluids", x + 6, row + 4, ValierScreen.TEXT);
                idle |= !passive(of.mode(open + 6 * f)) && !holds(open, f == 1);
                row += 17;
            }
            for (ValierScreen.Widget b : buttons) b.draw(mx, my);
            s.small(s.fit(hint = idle ? "Nothing there takes or gives." : "All that fits, twice a second.", pw - 12), x + 6, row + 2, idle ? 0x9A1A1A : 0x606060);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glPopMatrix();
        }
        List<String> tip = null;
        if (over(mx, my)) {
            for (ValierScreen.Widget b : buttons) if (b.over(mx, my)) tip = b.tip.get();
        } else {
            int i = at(mx, my);
            if (i >= 0) {
                tip = ValierScreen.lines(EnumChatFormatting.WHITE + Sides.SIDE[i] + ": " + name(i));
                if ((of.kinds() & StoreSides.ITEMS) != 0) tip.add("Items: " + word(of.mode(i)));
                if ((of.kinds() & StoreSides.FLUIDS) != 0) tip.add("Fluids: " + word(of.mode(6 + i)));
                tip.add(EnumChatFormatting.GRAY + (open == i ? "Click to close it." : "Click to let it pull or push here."));
            }
        }
        if (tip != null) {
            telling = true;
            s.tip(tip, mx, my);
            telling = false;
        }
        GL11.glEnable(GL11.GL_LIGHTING);
    }

    private String word(int mode) {
        return mode == Sides.BOTH && !of.machine() ? "nothing by itself" : Sides.MODE[mode];
    }

    /** For the client test: the middle of a tab, and of the open side's k-th button. */
    int[] middle(int side) {
        return new int[] { s.left() - W / 2, y(side) + H / 2 };
    }

    int[] button(int k) {
        ValierScreen.Widget b = buttons.get(k);
        return new int[] { s.left() + b.x + b.w / 2, s.top() + b.y + b.h / 2 };
    }

    // ---- clicks -----------------------------------------------------------------------------------------------------------------

    /** Whether the click was for them. One beside the open panel shuts it and goes on to what it hit. */
    boolean press(int mx, int my, int button) {
        int i = at(mx, my);
        if (i >= 0) {
            s.clickSound();
            open(open == i ? -1 : i);
            return true;
        }
        if (over(mx, my)) {
            for (ValierScreen.Widget b : buttons) if (b.over(mx, my)) {
                s.clickSound();
                b.click.accept(button);
                break;
            }
            return true;
        }
        open(-1);
        return false;
    }
}
