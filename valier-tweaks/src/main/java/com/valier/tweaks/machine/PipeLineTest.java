package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code selftest pipeline}: the wiki's "Level maintain with one machine", built as it says. A store on Provide, a machine
 * with one side on Request and one on Provide, and a chest on Request, all on one line of pipe.
 */
public final class PipeLineTest {

    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final int WANT = 40;
    private final WorldServer w = DimensionManager.getWorld(0);
    private final int x = (SelfTest.CX + 8) * 16 + 4, y = 200, z = (SelfTest.CZ + 2) * 16 + 4;
    private IInventory store, chest;
    private TileSoloMachine m;
    private int ticks, left, made;

    public void start() {
        // With its neighbours: new land is decorated once they are there, and that must not happen over the rig.
        for (int cx = -1; cx < 3; cx++) for (int cz = -1; cz < 3; cz++) w.theChunkProviderServer.loadChunk((x >> 4) + cx, (z >> 4) + cz);
        clear();
        w.setBlock(x, y, z, Blocks.chest);
        w.setBlock(x + 4, y, z, Blocks.chest);
        MachineShots.solo(w, x + 2, y, z, SoloKind.FURNACE, 3);
        m = (TileSoloMachine) w.getTileEntity(x + 2, y, z);
        SoloSelfTest.fresh(m);
        m.owner = OWNER;
        SoloSelfTest.tier(m, 5);
        store = (IInventory) w.getTileEntity(x, y, z);
        chest = (IInventory) w.getTileEntity(x + 4, y, z);
        for (int i = 0; i < 27; i++) store.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
        TilePipe a = pipe(x + 1, z), b = pipe(x + 3, z);
        for (int i = 1; i < 4; i++) pipe(x + i, z + 1); // round the machine: one line
        a.updateConnections();
        b.updateConnections();
        face(a, ForgeDirection.EAST, Blocks.cobblestone, 64);
        face(b, ForgeDirection.EAST, Blocks.stone, WANT);
        SelfTest.check(a.face(ForgeDirection.WEST.ordinal()).mode == FaceMode.PROVIDE && b.face(ForgeDirection.WEST.ordinal()).mode == FaceMode.PROVIDE,
            "the store's face and the machine's second face are on Provide, with nothing set");
        FMLCommonHandler.instance().bus().register(this);
    }

    private TilePipe pipe(int px, int pz) {
        w.setBlock(px, y, pz, ModBlocks.itemPipe, PipeTier.ELITE, 3);
        TilePipe t = (TilePipe) w.getTileEntity(px, y, pz);
        BlockPipe.setOwner(t, OWNER, "PipeTester");
        t.updateConnections();
        if (pz > z) { // it runs past the machine and touches nothing else
            FaceConfig f = t.face(ForgeDirection.NORTH.ordinal());
            if (px == x + 2 && f != null) f.mode = FaceMode.OFF;
            t.faceChanged();
        }
        return t;
    }

    private static void face(TilePipe p, ForgeDirection side, net.minecraft.block.Block what, int n) {
        FaceConfig f = p.face(side.ordinal());
        f.allow.set(0, new ItemStack(what));
        f.allow.setCount(0, n);
        f.mode = FaceMode.REQUEST;
        p.faceChanged();
    }

    private static int count(IInventory v, net.minecraft.block.Block b) {
        int n = 0;
        for (int i = 0; i < v.getSizeInventory(); i++) if (v.getStackInSlot(i) != null && v.getStackInSlot(i).getItem() == Item.getItemFromBlock(b)) n += v.getStackInSlot(i).stackSize;
        return n;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(w, (x >> 4) - 1, (z >> 4) - 1, (x >> 4) + 1, (z >> 4) + 1);
        m.eu = m.euCap();
        ticks++;
        if (ticks == 900) {
            left = count(store, Blocks.cobblestone);
            made = count(m, Blocks.stone);
            SelfTest.log("after 45 s: chest " + count(chest, Blocks.stone) + ", waiting in the machine " + made + " stone and " + count(m, Blocks.cobblestone) + " cobblestone, store " + left);
            SelfTest.check(count(chest, Blocks.stone) == WANT, "the chest is kept at " + WANT + " stone and gets no more (" + count(chest, Blocks.stone) + ")");
            SelfTest.check(count(chest, Blocks.cobblestone) == 0 && count(store, Blocks.stone) == 0, "nothing goes astray: no cobblestone in the chest, no stone in the store");
        }
        if (ticks == 1100) {
            SelfTest.check(count(store, Blocks.cobblestone) == left && count(m, Blocks.stone) == made, "then the machine rests: ten seconds later nothing more was taken or made (" + left + ", " + made + ")");
            int gone = 0;
            for (int i = 0; i < chest.getSizeInventory() && gone < 25; i++) {
                ItemStack s = chest.decrStackSize(i, 25 - gone);
                if (s != null) gone += s.stackSize;
            }
        }
        if (ticks < 1300) return;
        FMLCommonHandler.instance().bus().unregister(this);
        SelfTest.check(count(chest, Blocks.stone) == WANT, "25 taken out: the chest is back at " + WANT + " (" + count(chest, Blocks.stone) + ")");
        clear();
        SelfTest.summary();
    }

    private void clear() {
        for (int i = 0; i < 5; i++) for (int k = 0; k < 2; k++) {
            if (w.getTileEntity(x + i, y, z + k) instanceof IInventory) {
                IInventory v = (IInventory) w.getTileEntity(x + i, y, z + k);
                for (int s = 0; s < v.getSizeInventory(); s++) v.setInventorySlotContents(s, null);
            }
            w.setBlockToAir(x + i, y, z + k);
        }
    }
}
