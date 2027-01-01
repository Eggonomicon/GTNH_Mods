package com.valier.tweaks.machine;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;

/**
 * 2.24.0, opt-in: {@code selftest progressionlatesave} leaves every compact and large machine from the turbines on in the
 * world, full and with outputs held back; after a restart {@code progressionlateload} finds the same in each of them.
 * {@code progressionlateidle} times them with nothing to do.
 */
final class LateSaveTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-late".getBytes());
    /** The large ones stand in rows of seven, the small ones behind them. */
    private static final int SMALL = ((GrandKind.values().length - GrandKind.TEMPEST.ordinal() - 1) / 7 + 1) * 24, WIDE = 168, DEEP = SMALL + 24;
    private final WorldServer w;
    private final int x0, y0, z0;

    private LateSaveTest(WorldServer w, int x, int y, int z) {
        this.w = w;
        x0 = x + 8;
        y0 = y + 40;
        z0 = z + 8;
    }

    static void run(WorldServer w, int x, int y, int z, String step) throws Exception {
        LateSaveTest t = new LateSaveTest(w, x, y, z);
        if (step.endsWith("save")) t.save();
        else if (step.endsWith("load")) t.load();
        else t.idle();
    }

    private static File file() {
        return new File("logs/progressionlate.txt");
    }

    /** A machine is whole only when all its chunks are there. */
    private void loaded() {
        for (int cx = x0 - 8 >> 4; cx <= x0 + WIDE >> 4; cx++) for (int cz = z0 - 8 >> 4; cz <= z0 + DEEP >> 4; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
    }

    private List<TileSoloMachine> build() {
        List<TileSoloMachine> all = new ArrayList<>();
        int n = 0;
        loaded();
        clear();
        for (GrandKind k : GrandKind.values()) if (k.ordinal() >= GrandKind.TEMPEST.ordinal()) {
            int x = x0 + n % 7 * 24, z = z0 + n / 7 * 24;
            MachineShots.grand(w, x, y0, z, k, 2 + n % 4, true);
            all.add((TileSoloMachine) w.getTileEntity(x, y0, z));
            n++;
        }
        n = 0;
        for (SoloKind k : SoloKind.values()) if (k.ordinal() >= SoloKind.STEAM_TURBINE.ordinal() && !TileEngraving.handles(k) && k != SoloKind.SEISMIC) { // the benches hold nothing
            int x = x0 + n % 28 * 4, z = z0 + SMALL + n / 28 * 4;
            MachineShots.solo(w, x, y0, z, k, 2 + n % 4);
            all.add((TileSoloMachine) w.getTileEntity(x, y0, z));
            n++;
        }
        for (TileSoloMachine b : all) {
            b.owner = OWNER;
            if (b instanceof TileGrandMachine) ((TileGrandMachine) b).check();
        }
        return all;
    }

    private void clear() {
        for (int x = x0 - 8; x < x0 + WIDE; x++) for (int z = z0 - 8; z < z0 + DEEP; z++) for (int h = y0 - 1; h < y0 + 14; h++) if (!w.isAirBlock(x, h, z)) w.setBlock(x, h, z, Blocks.air, 0, 2);
    }

    /** Those that work tick by tick in their own way never hold a job's outputs back. */
    private static boolean holds(TileSoloMachine b) {
        SoloWork w = SoloWork.of(b.kind());
        return !(b instanceof TileSignal) && b.kind() != SoloKind.LOCKER && (w == null || !w.ticks());
    }

    private static String text(TileMachine b) {
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        return t.toString();
    }

    private void save() throws Exception {
        List<String> lines = new ArrayList<>();
        int n = 0, whole = 0, sending = 0;
        String s = "";
        for (TileSoloMachine b : build()) {
            n++;
            SoloSelfTest.fresh(b);
            b.owner = OWNER;
            if (!PowerRules.solar(b.kind())) SoloSelfTest.tier(b, 4 + n % 5);
            b.eu = Math.floor(b.euCap() * .6);
            b.charge = 1000 + n;
            b.overclock = n % 4;
            b.circuit = n % 25;
            b.setMode(1);
            b.slots[0] = new ItemStack(Items.iron_ingot, 1 + n % 64);
            b.slots[TileRecipeMachine.IN + 8] = new ItemStack(Items.gold_ingot, 64);
            if (holds(b)) {
                b.held[n % TileRecipeMachine.HOLD] = new ItemStack(Items.diamond, 1 + n % 64);
                b.holding = true;
            }
            if (b.fluidIn.length > 0) b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, 100 + n);
            b.setTag(TileRecipeMachine.TAG_IN, "late " + n);
            if (PowerRules.tagged(b.kind(), 0) != 0) {
                b.setTag(TileSoloMachine.TAG_POWER, "late power");
                if (b.link() != null && b.link().gives()) { // some of its power is on its way
                    TileEntity out = com.valier.tweaks.grid.PowerTag.front(b, w, b.xCoord, b.yCoord, b.zCoord);
                    if (((gregtech.api.interfaces.tileentity.IEnergyConnected) out).injectEnergyUnits(net.minecraftforge.common.util.ForgeDirection.UP, b.volts(), 1) != 1 || !text(b).contains("TagEU")) s += b.kind().id() + " sends nothing by its tag; ";
                    sending++;
                }
            }
            if (b instanceof TileGrandMachine) ((TileGrandMachine) b).own.setLong("LateTest", 7_000_000_000L + n);
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Items.gold_ingot, 64); // no room, so it stays held back
            if (b.kind() == SoloKind.LOCKER) { // a suit is in it over the restart
                LateSelfTest.Wearer p = new LateSelfTest.Wearer(b, OWNER, "vtlate");
                net.minecraft.item.Item[] suit = { Items.diamond_boots, Items.diamond_leggings, Items.diamond_chestplate, Items.diamond_helmet };
                for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = new ItemStack(suit[i], 1, 10 + i);
                b.useLocker(p, b.facing);
                if (!b.lockerGuarded() || !text(b).contains("minecraft:") && !text(b).contains("Damage:13s")) s += "the locker took no suit; ";
            }
            b.redstone = 1;
            b.updateEntity();
            if (b.holding == holds(b) && (!holds(b) || b.held[n % TileRecipeMachine.HOLD] != null) && (!(b instanceof TileGrandMachine) || ((TileGrandMachine) b).length > 0)) whole++;
            else s += b.kind().id() + " facing " + (2 + (n - 1) % 4) + ", length " + b.length + ", holding " + b.holding + " of " + holds(b) + ", status " + b.status + "; ";
            lines.add(b.xCoord + " " + b.zCoord + " " + text(b));
        }
        Files.write(file().toPath(), lines, StandardCharsets.UTF_8);
        SelfTest.check(whole == n && sending > 15 && !s.contains("sends nothing"), n + " machines left in the world, whole and with outputs held back (" + whole + "), " + sending + " with power on its way by tag (" + s + ")");
    }

    private void load() throws Exception {
        int n = 0, same = 0, whole = 0;
        String s = "";
        loaded();
        for (String l : Files.readAllLines(file().toPath(), StandardCharsets.UTF_8)) {
            String[] p = l.split(" ", 3);
            n++;
            TileEntity te = w.getTileEntity(Integer.parseInt(p[0]), y0, Integer.parseInt(p[1]));
            if (!(te instanceof TileSoloMachine)) {
                s += "nothing at " + p[0] + " " + p[1] + "; ";
                continue;
            }
            TileSoloMachine b = (TileSoloMachine) te;
            String now = text(b);
            if (now.equals(p[2])) same++;
            else {
                int i = 0;
                while (i < now.length() && i < p[2].length() && now.charAt(i) == p[2].charAt(i)) i++;
                s += b.kind().id() + " was " + p[2].substring(Math.max(0, i - 30), Math.min(p[2].length(), i + 60)) + " is " + now.substring(Math.max(0, i - 30), Math.min(now.length(), i + 60)) + "; ";
            }
            if (b instanceof TileGrandMachine) ((TileGrandMachine) b).check();
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = null;
            b.redstone = 0;
            b.changed = true;
            for (int i = 0; i < 6; i++) b.updateEntity();
            if (b.kind() == SoloKind.LOCKER) {
                LateSelfTest.Wearer who = new LateSelfTest.Wearer(b, OWNER, "vtlate");
                b.useLocker(who, b.facing);
                ItemStack[] a = who.inventory.armorInventory;
                for (int i = 0; i < 4; i++) if (a[i] == null || a[i].getItemDamage() != 10 + i) s += "the locker lost piece " + i + "; ";
                if (s.contains("the locker lost")) continue;
            }
            int got = 0;
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (b.slots[i] != null && b.slots[i].getItem() == Items.diamond) got += b.slots[i].stackSize;
            if (got == (holds(b) ? 1 + n % 64 : 0) && !b.holding && (!(b instanceof TileGrandMachine) || ((TileGrandMachine) b).length > 0)) whole++;
            else s += b.kind().id() + " gave back " + got + " of " + (1 + n % 64) + ", length " + b.length + ", holding " + b.holding + ", status " + b.status + "/" + b.why + ", clock " + b.clock + ", in the world " + (w.getTileEntity(b.xCoord, b.yCoord, b.zCoord) == b) + ", slots " + java.util.Arrays.toString(java.util.Arrays.copyOfRange(b.slots, 9, 18)) + "; ";
        }
        if (s.length() > 1500) s = s.substring(0, 1500);
        SelfTest.check(n > 35 && same == n, "all " + n + " hold just what they held before the restart (" + same + ") (" + s + ")");
        SelfTest.check(whole == n, "each is whole and gives out what it held back, once (" + whole + ") (" + s + ")");
        clear();
    }

    private void idle() {
        StringBuilder s = new StringBuilder();
        double most = 0, sum = 0;
        int n = 0;
        List<TileSoloMachine> built = build();
        for (TileSoloMachine b : built) for (int i = 0; i < 20_000; i++) b.updateEntity(); // Java warms up, on small machines too: else the first of them pays for all
        for (TileSoloMachine b : built) {
            SoloSelfTest.fresh(b);
            b.owner = OWNER;
            if (!PowerRules.solar(b.kind())) SoloSelfTest.tier(b, 8);
            double[] all = new double[7];
            for (int run = -2; run < 7; run++) {
                long from = System.nanoTime();
                for (int i = 0; i < 4000; i++) b.updateEntity();
                if (run >= 0) all[run] = (System.nanoTime() - from) / 4.0e6;
            }
            java.util.Arrays.sort(all);
            s.append(b.kind().id()).append(String.format(" %.2f, ", all[3]));
            most = Math.max(most, all[3]);
            sum += all[3];
            n++;
        }
        SelfTest.log("TPS idle, us a tick: " + s);
        SelfTest.check(most < 2, String.format("%d machines with nothing to do cost %.2f us a tick each, at most %.2f", n, sum / n, most));
        clear();
    }
}
