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
