package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import bartworks.system.material.WerkstoffLoader;
import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.util.GTModHandler;
import gtnhintergalactic.recipe.GasSiphonRecipes;
import micdoodle8.mods.galacticraft.api.world.IOrbitDimension;

/** The orbital machine never invokes the single-block water collector or a generic fluid recipe. */
final class OrbitalWork extends SoloWork {
    /** Its time and so its EU beside GregTech's. */
    private static final double FASTER = .75;

    static boolean available() {
        return Loader.isModLoaded("gregtech") && Loader.isModLoaded("IC2")
            && Loader.isModLoaded("bartworks") && Loader.isModLoaded("gtnhintergalactic")
            && Loader.isModLoaded("GalacticraftCore") && Bridge.registered();
    }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && available() && Bridge.pipe(s);
    }

    @Override String[] pages() {
        return available() ? new String[] { "gtnhintergalactic.nei.GasSiphonRecipeHandler" } : new String[0];
    }

    @Override String note(TileSoloMachine m) {
        if (!available()) return "Orbital technology unavailable";
        return m.circuit <= 0 ? "Set depth 1 to 4"
            : "Depth " + m.circuit + ", " + 64 * m.circuit + " mining pipes";
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!available() || !(m instanceof TileGrandMachine) || m.job != null) return null;
        return Bridge.check((TileGrandMachine) m, null);
    }

    /** Block progress before power or magic is paid. A blocked job stays in the controller. */
    static boolean ready(TileGrandMachine m) {
        if (!available()) {
            m.why = TileRecipeMachine.STOPPED;
            return false;
        }
        TileRecipeMachine.Job j = m.job;
        // all of it every second and near the end, only the core on the other ticks
        if (j != null && j.extra != null && m.clock % 20 != 0 && j.total - j.done > 5 && m.tier() >= j.extra.getInteger("OrbitDrive")) return true;
        return j == null || Bridge.check(m, j) != null;
    }

    /** No optional API descriptors on the worker or its factory. Link only behind available(). */
    private static final class Bridge {
        private static final ItemStack PIPE = GTModHandler.getIC2Item("miningPipe", 1);

        static boolean registered() {
            return PIPE != null && PIPE.getItem() != null && ItemList.PlanetarySiphon.hasBeenSet()
                && GregTechAPI.sBlockCasingsSiphon != null && WerkstoffLoader.BWBlockCasingsAdvanced != null;
        }

        static boolean pipe(ItemStack s) {
            return s != null && TileMachine.same(s, PIPE);
        }

        static boolean equipped(TileGrandMachine m, int depth) {
            int count = 0;
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (!pipe(s) || s.stackSize <= 0 || s.stackSize > Math.min(64, s.getMaxStackSize())) return false;
                for (int b = 0; b < i; b++) if (m.slots[b] == s) return false;
                count += s.stackSize;
            }
            return count >= 64 * depth;
        }

        /** h=2..6 is y=+1..+5. The two lower rows hold a reinforced spine between two coil banks. */
        private static final class Mast {
            int facing, tier, checked;
            boolean ok;

            boolean socket(TileGrandMachine m, int index) {
                int a = index % 3 - 1, d = index / 3 % 3 + 1, h = index / 9 + 2;
                int[] o = Shape.offset(m.facing, a, h, d);
                int x = m.xCoord + o[0], y = m.yCoord + o[1], z = m.zCoord + o[2];
                World w = m.getWorldObj();
                if (!w.blockExists(x, y, z)) return false;
                Block b = w.getBlock(x, y, z);
                int meta = w.getBlockMetadata(x, y, z);
                if (h >= 4) return b == GregTechAPI.sBlockCasingsSiphon && meta == 0;
                if (a == 0) return b == WerkstoffLoader.BWBlockCasingsAdvanced && meta == 88;
                if (!(b instanceof IHeatingCoil)) return false;
                HeatingCoilLevel level = ((IHeatingCoil) b).getCoilHeat(meta);
                if (level == null || level == HeatingCoilLevel.None || level.getTier() < 0) return false;
                int actual = level.getTier() + 1;
                if (tier == 0) tier = actual;
                return tier == actual;
            }

            int read(TileGrandMachine m, boolean full) {
                if (m.length != 5) return 0;
                int age = m.clock - checked;
                if (m.facing == facing && age >= 0 && (age == 0 || !full && age < (ok ? 40 : 10))) return ok ? tier : 0;
                checked = m.clock;
                facing = m.facing;
                tier = 0;
                ok = false;
                for (int i = 0; i < 45; i++) if (!socket(m, i)) return 0;
                ok = true;
                return tier;
            }
        }

        static TileRecipeMachine.Job check(TileGrandMachine m, TileRecipeMachine.Job j) {
            World w = m.getWorldObj();
            m.why = TileSoloMachine.DRY;
            if (m.kind() != GrandKind.SIPHON || m.mode != 0 || m.parallel() != 1 || w == null || w.isRemote
                || !(w.provider instanceof IOrbitDimension)) return null;
            IOrbitDimension orbit = (IOrbitDimension) w.provider;
            String planet = orbit.getPlanetToOrbit();
            if (planet == null || planet.isEmpty() || orbit.getCelestialBody() == null) return null;
            GasSiphonRecipes.GasSiphonRecipe entry = GasSiphonRecipes.RECIPES.get(planet);
            int sky = orbit.getCelestialBody().getTierRequirement();
            // the station's own tier sets the power, as in GregTech's; the table's is what NEI shows
            if (entry == null || !planet.equals(entry.planet) || sky < 0 || sky > 12) return null;

            int depth = m.circuit;
            m.why = TileSoloMachine.PICK;
            if (depth < 1 || depth > TileRecipeMachine.IN) return null;
            FluidStack gas = entry.depths.get(depth);
            if (gas == null || gas.getFluid() == null || gas.amount <= 0) return null;
            m.why = TileSoloMachine.LACKS;
            if (!equipped(m, depth)) return null;

            // Real station identity, pressure, coil and voltage are pinned for the life of a stroke.
            NBTTagCompound n = j == null ? null : j.extra;
            m.why = TileRecipeMachine.STOPPED;
            if (j != null && (n == null || !planet.equals(n.getString("Orbit"))
                || !n.hasKey("OrbitDim", 3) || n.getInteger("OrbitDim") != w.provider.dimensionId
                || n.getInteger("OrbitSky") != sky || n.getInteger("OrbitDepth") != depth)) return null;
            int core = j == null ? m.tier() : n.getInteger("OrbitDrive");
            m.why = TileSoloMachine.BETTER_CORE;
            if (core < 4 || core > ItemVoltageCore.MAX || m.tier() < core) return null;
            long available = Math.min(m.volts(), ItemVoltageCore.volts(core));
            long raw = (16L << (2 * sky)) * depth;
            if (raw <= 0 || raw > Integer.MAX_VALUE || raw > available
                || GasSiphonRecipes.calculateEUt(depth, sky) != raw) return null;
            // GregTech's gives twice the gas for four times the power; this one all four, as long as a tank holds it
            long draw = raw, flow = gas.amount, cap = m.fluidCap();
            while (draw <= available / 4 && flow <= cap / 4) {
                draw *= 4;
                flow *= 4;
            }
            if (draw > Integer.MAX_VALUE || flow > Integer.MAX_VALUE) return null;
            if (!(m.live instanceof Mast)) m.live = new Mast();
            int coil = ((Mast) m.live).read(m, j == null || j.total - j.done <= 5);
            m.why = TileSoloMachine.COILS;
            if (coil < 1 || j != null && n.getInteger("OrbitCoil") != coil) return null;
            int ticks = (int) (20 * (1.0f / (2.0f + 0.10f * coil)));
            if (ticks < 1) return null;
            double time = FASTER * ticks;
            int strokes = j != null ? n.getInteger("OrbitStrokes") : (int) Math.max(1, Math.min(cap / flow, Math.ceil(TileSoloMachine.BATCH / time)));
            if (strokes < 1 || flow * strokes > Integer.MAX_VALUE) return null;
            m.why = TileRecipeMachine.FULL;
            while (j == null && strokes > 1 && m.add(m.fluidOut, gas, (int) (flow * strokes), false) != flow * strokes) strokes--;
            if (m.add(m.fluidOut, gas, (int) (flow * strokes), false) != flow * strokes) return null;
            flow *= strokes;
            time *= strokes;

            if (j == null) {
                j = new TileRecipeMachine.Job();
                j.out = new ItemStack[0];
                j.chance = new int[0];
                j.fluid = new FluidStack[] { gas.copy() };
                j.fluid[0].amount = (int) flow;
                j.fluidChance = new int[] { 10000 };
                j.parallel = 1;
                j.eut = (int) draw;
                j.power = draw;
                j.total = time;
                n = j.extra = new NBTTagCompound();
                n.setString("Orbit", planet);
                n.setInteger("OrbitDim", w.provider.dimensionId);
                n.setInteger("OrbitDepth", depth);
                n.setInteger("OrbitSky", sky);
                n.setInteger("OrbitDrive", core);
                n.setInteger("OrbitCoil", coil);
                n.setInteger("OrbitStrokes", strokes);
            } else {
                m.why = TileRecipeMachine.STOPPED;
                if (j.parallel != 1 || j.eut != draw || j.power != draw || j.total != time
                    || j.out.length != 0 || j.fluid.length != 1 || j.fluid[0] == null
                    || !gas.isFluidEqual(j.fluid[0]) || j.fluid[0].amount != flow
                    || j.fluidChance.length != 1 || j.fluidChance[0] != 10000) return null;
            }
            m.why = 0;
            return j;
        }
    }
}
