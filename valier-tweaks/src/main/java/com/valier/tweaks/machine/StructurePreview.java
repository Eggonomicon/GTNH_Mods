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

    private final IStructureDefinition<TileMachine> how;
    private final Shape shape;

    private StructurePreview(Shape shape) {
        this.shape = shape;
        StructureDefinition.Builder<TileMachine> b = StructureDefinition.builder();
        for (int l = shape.min(); l <= shape.max(); l++) {
            String[][] rows = new String[l][shape.top() - shape.bottom() + 1];
            for (int d = 0; d < l; d++) for (int h = shape.bottom(); h <= shape.top(); h++) { // rows from the top down
                StringBuilder s = new StringBuilder();
                for (int a = shape.high(); a >= shape.low(); a--) { // left to right for who stands before it
                    int k = shape.part(a, h, d, l);
                    s.append(k == -1 ? '~' : k < 0 ? ' ' : (char) ('0' + k));
                }
                rows[d][shape.top() - h] = s.toString();
            }
            b.addShape(String.valueOf(l), rows);
        }
        for (int k = 0; k < shape.kinds(); k++) b.addElement((char) ('0' + k), (IStructureElement<TileMachine>) (IStructureElement<?>) new Part(shape, k));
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
        IMultiblockInfoContainer.registerTileClass(SteamPreview8.class, steam);
        for (GrandKind k : GrandKind.ALL) IMultiblockInfoContainer.registerTileClass(GrandPreview.ALL[k.ordinal()], new StructurePreview(k.shape)); // 2.22.0
        IMultiblockInfoContainer.registerTileClass(TileGrandMachine.class, new Grand());
    }

    static StructurePreview of(GrandKind k) {
        return (StructurePreview) (IMultiblockInfoContainer<?>) IMultiblockInfoContainer.get(GrandPreview.ALL[k.ordinal()]);
    }

    /** In the world they are all of one class: by its kind. */
    private static final class Grand implements IMultiblockInfoContainer<TileGrandMachine> {

        @Override
        public void construct(ItemStack trigger, boolean hints, TileGrandMachine t, ExtendedFacing side) {
            of(t.kind()).construct(trigger, hints, t, side);
        }

        @Override
        public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env, TileGrandMachine t, ExtendedFacing side) {
            return of(t.kind()).survivalConstruct(trigger, budget, env, t, side);
        }

        @Override
        public String[] getDescription(ItemStack trigger) {
            return GRAND;
        }
    }

    private static final String[] GRAND = { "The original pair of service casings can be hatches. See the controller for optional sections.",
        "Hatches are optional: pipes, hoppers, AE2 and cables can use any block of it.", "Hold G on its controller in your inventory for the guide." };

    /** How long it is built with that many projectors in the stack. */
    private int length(ItemStack trigger) {
        return Math.max(shape.min(), Math.min(shape.max(), (trigger == null ? 1 : trigger.stackSize) + shape.min() - 1));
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
            if (t instanceof TileGrandMachine) {
                ItemStack c = BlockGrandMachine.item(((TileGrandMachine) t).kind(), 1);
                w.setBlock(t.xCoord, t.yCoord, t.zCoord, Block.getBlockFromItem(c.getItem()), c.getItemDamage(), 2);
            } else w.setBlock(t.xCoord, t.yCoord, t.zCoord, steam ? ModBlocks.steamMachine : ModBlocks.arcaneBoiler, steam ? ((TileSteamMachine) t).kind()
                .ordinal() : 0, 2);
        }
        how.buildOrHints(t, trigger, String.valueOf(length(trigger)), w, f, t.xCoord, t.yCoord, t.zCoord, shape.high(), shape.top() - 1, 0, hints);
        t.checkIn = 2;
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env, TileMachine t, ExtendedFacing side) {
        int l = length(trigger);
        if (t.length >= l) return -1;
        int n = how.survivalBuild(t, trigger, String.valueOf(l), t.getWorldObj(), facing(t), t.xCoord, t.yCoord, t.zCoord, shape.high(), shape.top() - 1, 0, budget, env, false);
        t.checkIn = 2;
        return n;
    }

    @Override
    public String[] getDescription(ItemStack trigger) {
        if (shape == GrandKind.LAPOTRONIC.shape) return new String[] {
            "Hold 1 to 5 projectors for 1 to 5 cell layers. Lift the glass cap to extend.",
            "Add 16 sights and 9 spindles below it. Match the two service hatches to the core." };
        if (shape == GrandKind.ACTIVE_TRANSFORMER.shape) return new String[] {
            "Rear input. Left and right outputs as you face the controller.",
            "Use service casings or energy hatches only. Charge past half to supply power." };
        if (shape == GrandKind.MANUAL.shape) return new String[] {
            "Hold 1 to 7 projectors for 2 to 8 winding floors. Lift the cap before extending.",
            "Rear services take EU. Draw from above the middle row of the cap." };
        if (shape instanceof GrandShape && shape.max() > shape.min()) return new String[] {
            "Hold 1 projector for the original structure or 2-3 for extensions.",
            "Each complete section adds 25% of base parallel capacity. Keep both original services." };
        if (shape instanceof GrandShape) return GRAND;
        return new String[] { "3 wide and 3 to 7 long: hold 1 to 5 projectors for the length.",
            "No hatches or buses: pipes, hoppers and AE2 can use any block of it.", "Hold G on its controller in your inventory for the guide." };
    }

    /** One kind of machine block, in a finished machine or not. */
    /** Of anything: NEI and the guide ask with what they have, not always the controller. */
    private static final class Part implements IStructureElement<Object> {

        private final Shape shape;
        private final int kind;
        private final Block block;
        private final IStructureElement<Object> plain;

        Part(Shape shape, int kind) {
            this.shape = shape;
            this.kind = kind;
            block = Block.getBlockFromItem(shape.item(kind)
                .getItem());
            plain = StructureUtility.ofBlock(block, kind);
        }

        @Override
        public boolean check(Object t, World w, int x, int y, int z) {
            return shape.fits(w, x, y, z, kind);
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
            if (!(b instanceof BlockMachinePart) && !b.isAir(w, x, y, z) && !b.isReplaceable(w, x, y, z)) return false; // never over a build
            return plain.placeBlock(t, w, x, y, z, trigger);
        }

        @Override
        public BlocksToPlace getBlocksToPlace(Object t, World w, int x, int y, int z, ItemStack trigger, AutoPlaceEnvironment env) {
            return BlocksToPlace.create(block, kind);
        }

        @Override
        public PlaceResult survivalPlaceBlock(Object t, World w, int x, int y, int z, ItemStack trigger, AutoPlaceEnvironment env) {
            return check(t, w, x, y, z) ? PlaceResult.SKIP : plain.survivalPlaceBlock(t, w, x, y, z, trigger, env);
        }
    }
}
