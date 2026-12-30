package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;

import cpw.mods.fml.common.registry.GameRegistry;

/** 2.24.0: the Echo Sounder: GregTech's Advanced Seismic Prospector, in two fifths of its time. Its owner has to stay near. */
public final class TileSurvey extends TileSoloMachine {
    private SurveyWork run;
    private NBTTagCompound saved;
    private boolean busy;
    private int retry;

    public static void register() {
        GameRegistry.registerTileEntity(TileSurvey.class, "valiertweaks.survey");
    }

    public static boolean available() {
        return MachineProfile.gregTech() && SurveyWork.available();
    }

    @Override TileMachine machine() { return null; }
    @Override public int tier() { return 4; }
    @Override public int getSizeInventory() { return 0; }
    @Override boolean valid(int index, ItemStack value) { return false; }
    @Override boolean lets(int type) { return false; }
    @Override boolean pulls() { return false; }
    @Override public boolean inputEnergyFrom(ForgeDirection side) { return false; }
    @Override public boolean outputsEnergyTo(ForgeDirection side) { return false; }
    @Override public long injectEnergyUnits(ForgeDirection side, long v, long amps) { return 0; }
    @Override public double room() { return 0; }
    @Override double euCap() { return 0; }
    @Override int comparator() { return 0; }

    private boolean here(EntityPlayer p) {
        return p instanceof EntityPlayerMP && !(p instanceof FakePlayer) && !p.isDead && p.isEntityAlive()
            && owner != null && owner.equals(p.getUniqueID())
            && worldObj instanceof WorldServer && !worldObj.isRemote && p.worldObj == worldObj && !unloaded && !isInvalid()
            && job == null && length == 1 && allowed() && yCoord >= 1 && yCoord < 256
            && p.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) <= 4096
            && worldObj.blockExists(xCoord, yCoord, zCoord)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && worldObj.func_152378_a(owner) == p
            && BlockSoloMachine.kind(worldObj, xCoord, yCoord, zCoord) == SoloKind.SEISMIC
            && MachineProfile.gregTech() && worldObj.canMineBlock(p, xCoord, yCoord, zCoord)
            && SurveyWork.claim(owner, worldObj, xCoord, zCoord);
    }

    private boolean resume() {
        if (saved != null) {
            run = SurveyWork.read(this, saved);
            if (run == null) return false;
            saved = null;
        }
        return run == null || run.matches(this);
    }

    private void display(boolean running, int paid) {
        int desired = running ? RUNNING : IDLE;
        if (status == desired && level == paid) return;
        status = desired;
        onMagic = paid > 0;
        level = paid;
        sync();
    }

    @Override
    void show(NBTTagCompound t) {
        t.removeTag("C");
        t.setByte("O", (byte)(status == RUNNING && level > 0 ? 8 | level : 0));
        t.setBoolean("B", status == RUNNING);
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            if (shownFire) super.updateEntity();
            return;
        }
        if (busy || saved == null && (run == null || run.ready())) return;
        if (retry > 0) { --retry; return; }
        busy = true;
        try {
            EntityPlayer player = owner == null ? null : worldObj.func_152378_a(owner);
            if (!here(player) || !resume() || run == null || run.ready()) {
                display(false, 0);
                retry = 19;
                return;
            }
            int request = overclock > 0 && overclock < 4 && Double.isFinite(charge) && charge >= drain(overclock) ? overclock : 0;
            int count = SurveyWork.grant(worldObj, Math.min(2 + 2 * request, run.remaining())); // two a tick, and two more for each step of magic
            if (count == 0) { display(false, 0); return; }
            int paid = (count - 1) / 2;
            run.advance((WorldServer)worldObj, player, count);
            if (paid > 0) charge -= drain(paid);
            display(!run.ready(), run.ready() ? 0 : paid);
            if (run.ready()) player.addChatMessage(new ChatComponentText("The survey is ready. Click the Echo Sounder with one blank data stick."));
            saveSoon();
        } catch (RuntimeException | LinkageError unavailable) {
            retry = 99;
            display(false, 0);
        } finally {
            busy = false;
        }
    }

    private static boolean unique(EntityPlayer p, ItemStack s) {
        if (s == null) return true;
        int count = 0;
        for (ItemStack stack : p.inventory.mainInventory) if (stack == s) ++count;
        for (ItemStack stack : p.inventory.armorInventory) if (stack == s) ++count;
        return count == 1;
    }

    private boolean clear(EntityPlayer p, int index) {
        return here(p) && p.openContainer == p.inventoryContainer && p.inventory.getItemStack() == null
            && index >= 0 && index < 9 && p.inventory.currentItem == index;
    }

    private boolean stable(EntityPlayer p, int i, ItemStack held, ItemStack cost, ItemStack first, ItemStack next) {
        return clear(p, i) && p.inventory.mainInventory[i] == held && p.getHeldItem() == held
            && p.inventory.mainInventory[(i + 1) % 9] == cost && unique(p, held) && unique(p, cost)
            && ItemStack.areItemStacksEqual(held, first) && ItemStack.areItemStacksEqual(cost, next);
    }

    private String statusLine() {
        return (run == null ? "Ready to start" : run.ready() ? "Ready to collect" : "Survey " + run.progress() + "%")
            + ", x" + (1 + overclock) + ", " + (int) charge + " magic";
    }

    private void changed(EntityPlayer p) {
        saveSoon();
        p.inventory.markDirty();
        p.inventoryContainer.detectAndSendChanges();
    }

    private String act(EntityPlayer p) {
        int slot = p.inventory.currentItem;
        if (owner != null && !owner.equals(p.getUniqueID())) return "It only works for the one who placed it.";
        if (!clear(p, slot)) return null;
        int next = (slot + 1) % 9;
        ItemStack held = p.inventory.mainInventory[slot], cost = p.inventory.mainInventory[next];
        ItemStack before = held == null ? null : held.copy(), adjacent = cost == null ? null : cost.copy();
        if (!LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)
            || !stable(p, slot, held, cost, before, adjacent) || !available() || !resume()) return null;
        if (held == null) {
            if (!p.isSneaking()) {
                overclock = (overclock + 1) % 4;
                saveSoon();
            }
            return statusLine();
        }
        if (p.isSneaking()) return statusLine();
        if (!SurveyWork.blank(held)) {
            MagicFuels.Fuel f = MagicFuels.of(held);
            if (f == null || f.charge <= 0 || held.hasTagCompound() || held.stackSize < 1
                || held.stackSize > Math.min(64, held.getMaxStackSize()) || held.getItem().hasContainerItem(held)
                || !Double.isFinite(charge) || !wantsCharge(f.charge))
                return "It takes one blank data stick, or a magic fuel.";
            if (!stable(p, slot, held, cost, before, adjacent)) return null;
            ItemStack rest = held.copy();
            p.inventory.mainInventory[slot] = --rest.stackSize == 0 ? null : rest;
            addCharge(f.charge, f.saving);
            changed(p);
            return statusLine();
        }
        if (run == null) {
            if (cost == null || cost.getItem() != Item.getItemFromBlock(Blocks.tnt) || cost.stackSize < 16
                || cost.getItemDamage() != 0 || cost.hasTagCompound())
                return "Put 16 TNT in hotbar slot " + (next + 1) + ".";
            SurveyWork fresh = new SurveyWork(this);
            if (!stable(p, slot, held, cost, before, adjacent)) return null;
            ItemStack left = cost.copy();
            p.inventory.mainInventory[next] = (left.stackSize -= 16) <= 0 ? null : left;
            run = fresh;
            retry = 0;
            changed(p);
            return "It listens. Stay within 64 blocks.";
        }
        if (!run.ready()) return statusLine();
        ItemStack report = run.report((WorldServer)worldObj, p, held);
        if (report == null || !stable(p, slot, held, cost, before, adjacent) || !run.matches(this)) return null;
        run = null;
        p.inventory.mainInventory[slot] = report;
        changed(p);
        return "The report is on the stick. Put it in a scanner to read it.";
    }

    @Override
    boolean click(EntityPlayer p) {
        if (busy || p == null || !MachineProfile.gregTech()) return true;
        busy = true;
        try {
            String text = act(p);
            if (text != null) p.addChatMessage(new ChatComponentText(text));
        } catch (RuntimeException | LinkageError unavailable) {
            if (p instanceof EntityPlayerMP) p.addChatMessage(new ChatComponentText("That doesn't work here. Check both hotbar slots."));
        } finally {
            busy = false;
        }
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        run = null;
        saved = t.hasKey("EVSurvey", 10) ? (NBTTagCompound)t.getCompoundTag("EVSurvey").copy() : null;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (run != null) t.setTag("EVSurvey", run.write());
        else if (saved != null) t.setTag("EVSurvey", saved.copy());
        else t.removeTag("EVSurvey");
    }
}
