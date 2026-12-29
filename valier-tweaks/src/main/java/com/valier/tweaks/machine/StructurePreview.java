package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.valier.tweaks.ModBlocks;

/**
 * 2.20.0: tells StructureLib how our multiblocks are built, as GregTech's do: the Multiblock Structure Hologram Projector
 * shows and places them (one in the stack: 3 long, five: 7 long), the guide (hold G) draws them layer by layer with a
 * slider for the length, and NEI has a preview. Only used with StructureLib there.
 */
public final class StructurePreview implements IMultiblockInfoContainer<TileMachine> {

    /** Rows from the top (height 4) down to the controller's. */
    private static final int TOP = 4;

    private final IStructureDefinition<TileMachine> how;

    private StructurePreview(Shape shape) {
        StructureDefinition.Builder<TileMachine> b = StructureDefinition.builder();
        for (int l = Shape.MIN; l <= Shape.MAX; l++) {
            String[][] rows = new String[l][TOP + 1];
            for (int d = 0; d < l; d++) for (int h = 0; h <= TOP; h++) {
                StringBuilder s = new StringBuilder();
                for (int a = -1; a <= 1; a++) {
                    int k = shape.part(a, h, d, l);
                    s.append(k == -1 ? '~' : k < 0 ? ' ' : (char) ('0' + k));
                }
                rows[d][TOP - h] = s.toString();
            }
            b.addShape(String.valueOf(l), rows);
        }
        for (int k = 0; k < BlockMachinePart.NAMES.length; k++) b.addElement((char) ('0' + k), (IStructureElement<TileMachine>) (IStructureElement<?>) new Part(k));
        how = b.build();
    }

    public static void register() {
        StructurePreview boiler = new StructurePreview(BoilerShape.SHAPE), steam = new StructurePreview(LongShape.SHAPE);
        IMultiblockInfoContainer.registerTileClass(TileArcaneBoiler.class, boiler);
        IMultiblockInfoContainer.registerTileClass(TileSteamMachine.class, steam);
        // The guide and NEI look a machine up by its tile's class, so each kind needs one of its own there
        IMultiblockInfoContainer.registerTileClass(SteamPreview1.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview2.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview3.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview4.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview5.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview6.class, steam);
        IMultiblockInfoContainer.registerTileClass(SteamPreview7.class, steam);
    }

    /** How long it is built with that many projectors in the stack. */
    static int length(ItemStack trigger) {
        return Math.max(Shape.MIN, Math.min(Shape.MAX, (trigger == null ? 1 : trigger.stackSize) + Shape.MIN - 1));
    }

    private static ExtendedFacing facing(TileMachine t) {
        if (t.facing < 2 || t.facing > 5) t.facing = 2;
        return ExtendedFacing.of(ForgeDirection.getOrientation(t.facing));
    }

    @Override
    public void construct(ItemStack trigger, boolean hints, TileMachine t, ExtendedFacing side) {
        World w = t.getWorldObj();
        ExtendedFacing f = facing(t);
        if (!hints && w.getBlock(t.xCoord, t.yCoord, t.zCoord)
            .isAir(w, t.xCoord, t.yCoord, t.zCoord)) { // NEI's and the guide's empty worlds
            boolean steam = t instanceof TileSteamMachine;
            w.setBlock(t.xCoord, t.yCoord, t.zCoord, steam ? ModBlocks.steamMachine : ModBlocks.arcaneBoiler, steam ? ((TileSteamMachine) t).kind()
                .ordinal() : 0, 2);
        }
        how.buildOrHints(t, trigger, String.valueOf(length(trigger)), w, f, t.xCoord, t.yCoord, t.zCoord, 1, TOP - 1, 0, hints);
        t.checkIn = 2;
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env, TileMachine t, ExtendedFacing side) {
        int l = length(trigger);
        if (t.length >= l) return -1;
        int n = how.survivalBuild(t, trigger, String.valueOf(l), t.getWorldObj(), facing(t), t.xCoord, t.yCoord, t.zCoord, 1, TOP - 1, 0, budget, env, false);
        t.checkIn = 2;
        return n;
    }

    @Override
    public String[] getDescription(ItemStack trigger) {
        return new String[] { "3 wide and 3 to 7 long: hold 1 to 5 projectors for the length.",
            "No hatches or buses: pipes, hoppers and AE2 can use any block of it.", "Hold G on its controller in your inventory for the guide." };
    }

    /** One kind of machine block, in a finished machine or not. */
    /** Of anything: NEI and the guide ask with what they have, not always the controller. */
    private static final class Part implements IStructureElement<Object> {

        private final int kind;
        private final IStructureElement<Object> plain;

        Part(int kind) {
            this.kind = kind;
            plain = StructureUtility.ofBlock(ModBlocks.machinePart, kind);
        }

        @Override
        public boolean check(Object t, World w, int x, int y, int z) {
            return Shape.is(w, x, y, z, kind);
        }

        @Override
        public boolean couldBeValid(Object t, World w, int x, int y, int z, ItemStack trigger) {
            return check(t, w, x, y, z);
        }

        @Override
        public boolean spawnHint(Object t, World w, int x, int y, int z, ItemStack trigger) {
            return plain.spawnHint(t, w, x, y, z, trigger);
        }

        @Override
        public boolean placeBlock(Object t, World w, int x, int y, int z, ItemStack trigger) {
            if (check(t, w, x, y, z)) return true;
            Block b = w.getBlock(x, y, z);
            if (b != ModBlocks.machinePart && !b.isAir(w, x, y, z) && !b.isReplaceable(w, x, y, z)) return false; // never over a build
            return plain.placeBlock(t, w, x, y, z, trigger);
        }

        @Override
        public BlocksToPlace getBlocksToPlace(Object t, World w, int x, int y, int z, ItemStack trigger, AutoPlaceEnvironment env) {
            return BlocksToPlace.create(ModBlocks.machinePart, kind);
        }

        @Override
        public PlaceResult survivalPlaceBlock(Object t, World w, int x, int y, int z, ItemStack trigger, AutoPlaceEnvironment env) {
            return check(t, w, x, y, z) ? PlaceResult.SKIP : plain.survivalPlaceBlock(t, w, x, y, z, trigger, env);
        }
    }
}
