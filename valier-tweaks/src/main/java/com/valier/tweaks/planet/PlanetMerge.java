package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;

import com.valier.tweaks.moon.MoonMerge;

import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import micdoodle8.mods.galacticraft.planets.mars.blocks.MarsBlocks;
import micdoodle8.mods.galacticraft.planets.mars.world.gen.ChunkProviderMars;

/**
 * 2.9.0: the Moon's merge ({@link MoonMerge}) on Mars. {@code tools/moon_prune.py --dim DIM29 --merge x,z} records the
 * chunks to keep builds from and drops Mars; on the next start with marsBiomes on, each recorded chunk's player-placed
 * blocks, tile entities and entities go back on the new terrain, on Mars rock.
 */
public final class PlanetMerge {

    private PlanetMerge() {}

    /** Mars (DIM29). Its old terrain is Galacticraft's own Mars generator. */
    public static final MoonMerge.Site MARS = new MoonMerge.Site(29, "Mars") {

        @Override
        public boolean active() {
            return Planet.MARS.active();
        }

        @Override
        public IChunkProvider pristine(WorldServer w) {
            return new ChunkProviderMars(w, w.getSeed(), false);
        }

        @Override
        public boolean ground(Block b) {
            Planet p = Planet.MARS;
            return b == MarsBlocks.marsBlock || b == p.rock || b == p.dirt || b == p.turf;
        }

        /** Old Mars' own: sludge and cavern vines in the caves, sand, the dungeon (torches, glowstone, eggs, chest), meteors. */
        @Override
        public boolean naturalHere(Block b) {
            if (b == MarsBlocks.blockSludge || b == MarsBlocks.vine || b == MarsBlocks.rock || b == MarsBlocks.creeperEgg
                || b == MarsBlocks.tier2TreasureChest || b == GCBlocks.unlitTorch || b == GCBlocks.fallenMeteor || b == Blocks.sand
                || b == Blocks.glowstone || b == Blocks.fire) return true;
            Object n = Block.blockRegistry.getNameForObject(b);
            String s = n == null ? "" : n.toString();
            return s.equals("appliedenergistics2:tile.BlockSkyStone") || s.equals("appliedenergistics2:tile.BlockSkyChest");
        }

        @Override
        public Block fill() {
            return Planet.MARS.rock;
        }

        @Override
        public int fillMeta() {
            return Planet.MARS.rockMeta;
        }

        @Override
        public boolean tree(Block b) {
            if (b instanceof BlockPlanetLog) return true;
            if (!(b instanceof BlockPlanetDeco)) return false;
            BlockPlanetDeco.Shape s = ((BlockPlanetDeco) b).shape;
            return s == BlockPlanetDeco.Shape.LEAVES || s == BlockPlanetDeco.Shape.STEM || s == BlockPlanetDeco.Shape.CAP;
        }

        @Override
        public boolean plant(Block b) {
            return b instanceof BlockPlanetDeco && ((BlockPlanetDeco) b).plant();
        }

        /** Turf, soils, banded clay, frost, crust, crystals and ice the new terrain grew. */
        @Override
        public boolean newGrowth(Block b) {
            return b instanceof BlockPlanetDeco || b == Blocks.stained_hardened_clay || b == Blocks.packed_ice || b == Blocks.ice;
        }
    };
}
