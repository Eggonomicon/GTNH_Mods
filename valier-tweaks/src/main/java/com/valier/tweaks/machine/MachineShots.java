package com.valier.tweaks.machine;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.ModBlocks;

/** 2.18.0: sets up machines for the dev client's screenshots ({@code client.DevBoiler}). */
public final class MachineShots {

    private MachineShots() {}

    /** A boiler, whole or only its controller, in a state. */
    public static void boiler(World w, int x, int y, int z, int facing, int length, boolean whole, int overclock, double charge) {
        w.setBlock(x, y + 1, z, ModBlocks.arcaneBoiler, 0, 3);
        TileArcaneBoiler b = (TileArcaneBoiler) w.getTileEntity(x, y + 1, z);
        b.facing = facing;
        for (int h = 0; h <= 4; h++) for (int d = 0; d < length; d++) for (int a = -1; a <= 1; a++) {
            int k = BoilerShape.part(a, h, d, length);
            if (k < 0 || !whole && (h > 0 || d > 2)) continue;
            int[] o = BoilerShape.offset(facing, a, h, d);
            w.setBlock(x + o[0], y + 1 + o[1], z + o[2], ModBlocks.machinePart, k, 3);
        }
        b.overclock = overclock;
        keep(w, x, y, z, charge);
        w.markBlockForUpdate(x, y + 1, z);
    }

    /** Fuel, water and room for steam, again and again while the pictures are taken. */
    public static void keep(World w, int x, int y, int z, double charge) {
        TileArcaneBoiler b = (TileArcaneBoiler) w.getTileEntity(x, y + 1, z);
        if (b == null) return;
        b.heat = TileArcaneBoiler.MAX_HEAT;
        b.burn = 50_000;
        b.water = TileArcaneBoiler.WATER_CAP * 4 / 5;
        b.steam = b.steamCap() / 2;
        b.liquid = 0;
        b.charge = charge;
        b.saving = charge > 0 ? .3 : 0;
        if (b.length > 0) b.slots[0] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.coal, 48, 1);
        if (b.length > 0 && charge > 0) b.slots[4] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.blaze_powder, 12);
        b.filter[0] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.coal, 1, 1);
        b.setTag(TileArcaneBoiler.TAG_FUEL, "charcoal, coal");
        b.setTag(TileArcaneBoiler.TAG_WATER, "water");
        b.setTag(TileArcaneBoiler.TAG_STEAM, "steam");
        b.setTag(TileArcaneBoiler.TAG_MAGIC, "ember shards");
    }

    /** A steam machine (2.19.0), whole or only its controller. */
    public static void steam(World w, int x, int y, int z, SteamKind kind, int length, boolean whole, int overclock) {
        w.setBlock(x, y + 1, z, ModBlocks.steamMachine, kind.ordinal(), 3);
        TileSteamMachine b = (TileSteamMachine) w.getTileEntity(x, y + 1, z);
        b.facing = 2;
        for (int h = 0; h <= 4; h++) for (int d = 0; d < length; d++) for (int a = -1; a <= 1; a++) {
            int k = b.shape()
                .part(a, h, d, length);
            if (k < 0 || !whole && (h > 0 || d > 2)) continue;
            int[] o = Shape.offset(2, a, h, d);
            w.setBlock(x + o[0], y + 1 + o[1], z + o[2], ModBlocks.machinePart, k, 3);
        }
        b.overclock = overclock;
        w.markBlockForUpdate(x, y + 1, z);
    }

    /** At work on made-up things (there is no GregTech here), or idle, again and again. */
    public static void keepSteam(World w, int x, int y, int z, boolean on, double charge) {
        TileEntity te = w.getTileEntity(x, y + 1, z);
        if (!(te instanceof TileSteamMachine) || ((TileSteamMachine) te).length <= 0) return;
        TileSteamMachine b = (TileSteamMachine) te;
        b.steam = TileSteamMachine.STEAM_CAP * 3 / 4;
        b.charge = charge;
        b.saving = charge > 0 ? .3 : 0;
        b.slots[0] = new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.iron_ore, 48);
        b.slots[1] = new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.gold_ore, 21);
        b.slots[TileSteamMachine.IN] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.iron_ingot, 32);
        b.slots[TileSteamMachine.IN + 1] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.gold_nugget, 9);
        if (charge > 0) b.slots[TileSteamMachine.IN + TileSteamMachine.OUT] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.blaze_powder, 12);
        if (b.kind()
            .wet()) b.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 40_000);
        b.setTag(TileSteamMachine.TAG_IN, "iron ore, gold ore");
        b.setTag(TileSteamMachine.TAG_OUT, "crushed iron, tiny gold");
        b.setTag(TileSteamMachine.TAG_FLUID_IN, "water");
        b.setTag(TileSteamMachine.TAG_STEAM, "steam");
        b.setTag(TileSteamMachine.TAG_MAGIC, "ember shards");
        if (!on) {
            b.job = null;
            return;
        }
        TileSteamMachine.Job j = new TileSteamMachine.Job();
        j.out = new net.minecraft.item.ItemStack[] { new net.minecraft.item.ItemStack(net.minecraft.init.Items.iron_ingot, 2),
            new net.minecraft.item.ItemStack(net.minecraft.init.Items.gold_nugget, 1), new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.gravel, 1) };
        j.chance = new int[] { 10_000, 2000, 5000 };
        j.fluid = new net.minecraftforge.fluids.FluidStack[0];
        j.fluidChance = new int[0];
        j.eut = 2;
        j.parallel = b.parallel();
        j.total = 256;
        j.done = 160;
        b.job = j;
    }

    /** A large machine (2.22.0), whole or only its controller and floor. */
    public static void grand(World w, int x, int y, int z, GrandKind kind, int facing, boolean whole) {
        w.setBlock(x, y, z, ModBlocks.grandMachines[kind.ordinal() / GrandKind.PAGE], kind.ordinal() % GrandKind.PAGE, 3);
        ((TileGrandMachine) w.getTileEntity(x, y, z)).facing = facing;
        GrandShape s = kind.shape;
        for (int h = s.bottom(); h <= (whole ? s.top() : s.bottom()); h++) for (int d = 0; d < s.min(); d++) for (int a = s.low(); a <= s.high(); a++) {
            int k = s.part(a, h, d, s.min());
            if (k < 0) continue;
            int[] o = Shape.offset(facing, a, h, d);
            w.setBlock(x + o[0], y + o[1], z + o[2], ModBlocks.grandPart, k, 3);
        }
        w.markBlockForUpdate(x, y, z);
    }

    /** Its width, depth and height. */
    public static int[] size(GrandKind k) {
        return new int[] { k.shape.width(), k.shape.min(), k.shape.baseHeight() };
    }

    /** With that many optional sections (2.23.0). */
    public static void grand(World w, int x, int y, int z, GrandKind kind, int facing, int sections) {
        grand(w, x, y, z, kind, facing, true);
        GrandShape s = kind.shape;
        int l = s.min() + sections;
        for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < l; d++) for (int a = s.low(); a <= s.high(); a++) {
            int k = s.part(a, h, d, l);
            if (k < 0 || s.part(a, h, d, s.min()) >= 0) continue;
            int[] o = Shape.offset(facing, a, h, d);
            w.setBlock(x + o[0], y + o[1], z + o[2], ModBlocks.grandPart, k, 3);
        }
    }

    /** Steam, and room for the water. */
    public static void keepPump(World w, int x, int y, int z, double charge) {
        TileEntity te = w.getTileEntity(x, y + 1, z);
        if (!(te instanceof TileSteamMachine)) return;
        TileSteamMachine b = (TileSteamMachine) te;
        b.steam = TileSteamMachine.STEAM_CAP * 3 / 4;
        b.charge = charge;
        b.saving = charge > 0 ? .3 : 0;
        if (b.fluidOut[0] != null) b.fluidOut[0].amount = Math.min(b.fluidOut[0].amount, 30_000);
        b.setTag(TileSteamMachine.TAG_STEAM, "steam");
        b.setTag(TileSteamMachine.TAG_FLUID_OUT, "spring water");
    }

    /** A single block machine (2.20.0). */
    public static void solo(World w, int x, int y, int z, SoloKind kind, int facing) {
        w.setBlock(x, y, z, ModBlocks.soloMachines[kind.ordinal() / SoloKind.PAGE], kind.ordinal() % SoloKind.PAGE, 3);
        ((TileSoloMachine) w.getTileEntity(x, y, z)).facing = facing;
        w.markBlockForUpdate(x, y, z);
    }

    private static net.minecraft.item.Item found(String thaumcraft) {
        return cpw.mods.fml.common.registry.GameRegistry.findItem("Thaumcraft", thaumcraft);
    }

    /** At work on made-up things, on EU or with magic at an overclock level, again and again. */
    public static void keepSolo(World w, int x, int y, int z, int tier, int overclock) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileSoloMachine)) return;
        TileSoloMachine b = (TileSoloMachine) te;
        b.slots[TileSoloMachine.CORE] = tier < 2 ? null : new net.minecraft.item.ItemStack(ModBlocks.voltageCore, 1, tier);
        b.eu = b.euCap() * .8;
        b.overclock = overclock;
        b.charge = overclock > 0 ? 14_000 : 0;
        b.saving = overclock > 0 ? .3 : 0;
        b.slots[0] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.iron_ingot, 48);
        b.slots[1] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.redstone, 21);
        b.slots[TileSoloMachine.IN] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.compass, 32);
        if (overclock > 0) b.slots[TileSoloMachine.IN + TileSoloMachine.OUT] = new net.minecraft.item.ItemStack(net.minecraft.init.Items.blaze_powder, 12);
        if (b.wet()) b.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 40_000);
        b.setTag(TileSoloMachine.TAG_IN, "iron, redstone");
        b.setTag(TileSoloMachine.TAG_OUT, "compasses");
        b.setTag(TileSoloMachine.TAG_MAGIC, "ember shards");
        if (b.kind().makes()) {
            net.minecraft.item.Item[] of = b.kind() == SoloKind.INFUSER ? new net.minecraft.item.Item[] { found("BootsTraveller"), found("FocusPortableHole") }
                : new net.minecraft.item.Item[] { net.minecraft.init.Items.compass, net.minecraft.init.Items.clock, net.minecraft.init.Items.bucket };
            for (int i = 0; i < of.length; i++) b.filter[i] = of[i] == null ? null : new net.minecraft.item.ItemStack(of[i]);
        }
        if (b.kind() == SoloKind.INFUSER) {
            b.setTag(TileSoloMachine.TAG_IN, "leather, phials, feathers");
            b.setTag(TileSoloMachine.TAG_OUT, "infused");
            b.setTag(TileSoloMachine.TAG_FLUID_IN, "volatus, iter, praecantatio");
        }
        if (b.kind() == SoloKind.TRANSPOSER) {
            b.essentia.put("metallum", 900);
            b.essentia.put("ignis", 460);
            b.setTag(TileSoloMachine.TAG_FLUID_OUT, "metallum, ignis, vacuos");
        }
        TileSoloMachine.Job j = new TileSoloMachine.Job();
        j.out = new net.minecraft.item.ItemStack[] { new net.minecraft.item.ItemStack(net.minecraft.init.Items.compass, 1),
            new net.minecraft.item.ItemStack(net.minecraft.init.Items.gold_nugget, 1) };
        j.chance = new int[] { 10_000, 2000 };
        j.fluid = new net.minecraftforge.fluids.FluidStack[0];
        j.fluidChance = new int[0];
        j.eut = 16;
        j.power = b instanceof TileGrandMachine && ((TileGrandMachine) b).kind().power == 0 ? 0 : 16 * .8 * b.parallel();
        j.parallel = b.parallel();
        j.total = 256;
        j.done = 160;
        b.job = j;
    }

    /** Keeps a fuel maker at work (without the mod whose item it makes, it would stand full). */
    public static void work(World w, int x, int y, int z) {
        TileMagicSource s = (TileMagicSource) w.getTileEntity(x, y, z);
        if (s == null) return;
        s.progress = TileMagicSource.PERIOD[s.kind()] * .6;
        s.steam = TileMagicSource.STEAM_CAP * 3 / 4;
    }

    public static void source(World w, int x, int y, int z, int kind) {
        w.setBlock(x, y, z, ModBlocks.magicSource, kind, 3);
        TileMagicSource s = (TileMagicSource) w.getTileEntity(x, y, z);
        s.aspect = 4;
        s.steam = TileMagicSource.STEAM_CAP;
        s.setTag(TileMagicSource.TAG_STEAM, "steam");
        s.setTag(TileMagicSource.TAG_OUT, kind == 0 ? "ember shards" : "ordo shards");
    }
}
