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

    /** 2.25.0: its steam tank full, so it waits. */
    public static void full(World w, int x, int y, int z) {
        TileArcaneBoiler b = (TileArcaneBoiler) w.getTileEntity(x, y + 1, z);
        if (b != null) b.steam = b.steamCap();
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

    /** What GregTech's own blocks a player puts in its open places. */
    public static void byHand(World w, int x, int y, int z, GrandKind k, int facing) {
        if (!MachineProfile.gregTech()) return;
        if (k == GrandKind.TRANSFORM) for (int d = 1; d < 6; d++) for (int a = -2; a <= 2; a++) {
            if (d == 3 || Math.abs(a) + Math.abs(d - 3) != 2) continue;
            for (int h = 3; h < 8; h++) hand(w, x, y, z, facing, a, h, d, gregtech.api.GregTechAPI.sBlockGlass1 == null ? net.minecraft.init.Blocks.glass : gregtech.api.GregTechAPI.sBlockGlass1, 0);
        }
        if (k == GrandKind.FISHING) for (int d = 1; d < 8; d++) for (int a = -3; a <= 3; a++) if (Math.abs(a) > 1 || Math.abs(d - 4) > 1) hand(w, x, y, z, facing, a, 2, d, net.minecraft.init.Blocks.water, 0);
        if (k == GrandKind.DIGESTER) for (int d = 0; d < 7; d++) for (int a = -3; a <= 3; a++) {
            int far = Math.max(Math.abs(a), Math.abs(d - 3)), near = Math.min(Math.abs(a), Math.abs(d - 3));
            if (far == 3 && near <= 1 || far == 2 && near == 2) hand(w, x, y, z, facing, a, 2, d, gregtech.api.GregTechAPI.sBlockCasings5, 0);
        }
        if (k == GrandKind.CHEMICAL) for (int d = 0; d < 7; d++) for (int a = -3; a <= 3; a++) {
            int far = Math.max(Math.abs(a), Math.abs(d - 3));
            boolean corner = Math.abs(a) == 3 && Math.abs(d - 3) == 3;
            for (int h = far == 3 && !(corner && d == 6) ? 2 : 1; h <= 7; h++) {
                if (corner || h == 7) hand(w, x, y, z, facing, a, h, d, gtPlusPlus.core.block.ModBlocks.blockCustomMachineCasings, 0);
                else if (h == 1 || far == 2 && (h == 2 || h == 6)) hand(w, x, y, z, facing, a, h, d, gregtech.api.GregTechAPI.sBlockCasings1, 2);
                else if (far <= 1) hand(w, x, y, z, facing, a, h, d, h % 2 == 0 ? gregtech.api.GregTechAPI.sBlockCasings5 : gregtech.api.GregTechAPI.sBlockCasings2, h % 2 == 0 ? 0 : 12);
            }
        }
    }

    private static void hand(World w, int x, int y, int z, int facing, int a, int h, int d, net.minecraft.block.Block b, int meta) {
        int[] o = Shape.offset(facing, a, h, d);
        w.setBlock(x + o[0], y + o[1], z + o[2], b, meta, 2);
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
            if (k < 0 || s.part(a, h, d, s.min()) >= 0
                && (kind != GrandKind.MANUAL || s.part(a, h, d, s.min()) == k)) continue;
            int[] o = Shape.offset(facing, a, h, d);
            w.setBlock(x + o[0], y + o[1], z + o[2], ModBlocks.grandPart, k, 3);
        }
    }

    /** A generator whose power nobody takes. */
    public static void keepFull(World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileSoloMachine)) return;
        TileSoloMachine b = (TileSoloMachine) te;
        if (b.slots[TileSoloMachine.CORE] == null) {
            b.slots[TileSoloMachine.CORE] = new net.minecraft.item.ItemStack(ModBlocks.voltageCore, 1, 3);
            b.tags[TileSoloMachine.TAG_POWER] = "power";
        }
        if (b.fluidIn.length > 0) b.fluidIn[0] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 40_000);
        b.eu = b.euCap();
        b.status = TileRecipeMachine.FULL;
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

    /** Ten stars of every kind, as {@link ObservatoryWork#shown} writes them. */
    private static final String SKY = "00027" + "11147" + "20535" + "30218" + "40306" + "51048" + "00206" + "50407" + "12134" + "21539";

    /** 2.32.0: the same sky for a picture of the menu, where there is no Thaumcraft. */
    static net.minecraft.nbt.NBTTagCompound sky() {
        net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        int[] give = new int[6], vis = { 31_200, 48_700, 22_900, 50_000, 39_400, 12_600 };
        for (int k = 0; k < SKY.length() / 5; k++) {
            Star s = new Star();
            s.id = k + 1;
            s.type = SKY.charAt(5 * k) - '0';
            s.mod = SKY.charAt(5 * k + 1) - '1';
            int z = SKY.charAt(5 * k + 4) - '0', a = SKY.charAt(5 * k + 2) - '0', b = SKY.charAt(5 * k + 3) - '0';
            for (int p = 0; p < 6; p++) s.primal[p] = z * (p == a ? 9 : p == b ? 7 : (k + p) % 3);
            for (int p = 0; p < 6; p++) give[p] += (int) (s.gives(p) * 1.3 * 20);
            l.appendTag(s.write());
            l.getCompoundTagAt(k).setInteger("ValierStar", s.id);
        }
        t.setTag("Stars", l);
        t.setIntArray("Vis", vis);
        t.setIntArray("Gives", give);
        t.setInteger("Store", 50_000);
        t.setInteger("Room", 10);
        t.setInteger("Cap", 400);
        t.setInteger("Feed", 3);
        return t;
    }

    /** One of the halls of light at work; the star, or the rider, always that many ticks ago. */
    public static void hall(World w, int x, int y, int z, int level, int since) {
        keepSolo(w, x, y, z, 8, level);
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine) te;
        m.star = since < 0 ? 0 : w.getTotalWorldTime() - since;
        m.tint = m.kind() == GrandKind.LIBRARIUM ? 0x18A8FF : m.kind() == GrandKind.STARFALL ? 0x6FA8FF : m.kind() == GrandKind.LEYHEART ? 0xC58CFF : m.kind() == GrandKind.MOONSHADE ? 0x7CF05A : m.kind() == GrandKind.CHALICE ? 0xFF2038 : m.kind() == GrandKind.GROVE ? 0x38E860 : m.kind() == GrandKind.OBSERVATORY ? level == 0 ? 0xFFC040 : 0x8A3CFF : 0;
        m.many = m.kind() == GrandKind.STARFALL ? 8 : m.kind() == GrandKind.MOONSHADE || m.kind() == GrandKind.CHALICE ? 15 : m.kind() == GrandKind.LIBRARIUM ? 60 : m.kind() == GrandKind.GROVE ? 8 * 16 + 13 : m.kind() == GrandKind.OBSERVATORY ? level == 0 ? 16 * 3 : 16 + 2 : 0;
        if (m.kind() == GrandKind.OBSERVATORY) m.rows = SKY;
        if (m.kind() == GrandKind.EVERBLOOM) m.rows = System.getenv("VALIER_ROWS") == null ? "" : System.getenv("VALIER_ROWS");
        if (since >= 0 || m.tint != 0 || !m.rows.isEmpty()) m.sync();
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
