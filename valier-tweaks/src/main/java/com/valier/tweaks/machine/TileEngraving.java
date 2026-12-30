package com.valier.tweaks.machine;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;

import cpw.mods.fml.common.registry.GameRegistry;

/** 2.24.0: the Name Eraser and the Aegis Bench: they work on what a player holds, at a click, for anyone who may build there. */
public final class TileEngraving extends TileSoloMachine {
    private static final int[] COSMETIC = {0, 3, 5, 6};
    private static final String[] ROWS = {"Protection", "Movement", "Utility", "Prismatic"};
    private boolean editing;
    private int pulse;

    public static void register() {
        GameRegistry.registerTileEntity(TileEngraving.class, "valiertweaks.engraving");
    }

    public static boolean handles(MachineKind kind) {
        return kind == SoloKind.NAME_REMOVER || kind == SoloKind.MODIFICATION_TABLE;
    }

    private static boolean installed(String name) {
        try {
            Class.forName(name, false, TileEngraving.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | RuntimeException | LinkageError missing) {
            return false;
        }
    }

    private static final class TableAPI {
        static final boolean PRESENT = installed("gregtech.common.tileentities.machines.basic.MTEModificationTable")
            && installed("gregtech.api.items.armor.ArmorState") && installed("gregtech.api.items.ItemAugment")
            && installed("gregtech.api.items.ItemAugmentCore") && installed("gregtech.api.items.ItemAugmentFrame")
            && installed("gregtech.common.items.armor.MechArmorBase");
    }

    public static boolean available(MachineKind kind) {
        if (!MachineProfile.gregTech()) return false;
        return kind == SoloKind.NAME_REMOVER || kind == SoloKind.MODIFICATION_TABLE && TableAPI.PRESENT;
    }

    // No inventory, idle scans, automatic output, core upgrades, pipes, EU or magical boosts.
    @Override TileMachine machine() { return null; }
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

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            if (shownFire) super.updateEntity();
        } else if (pulse > 0 && --pulse == 0) {
            status = IDLE;
            sync();
        }
    }

    @Override
    void show(NBTTagCompound tag) {
        tag.removeTag("C");
        tag.setByte("O", (byte) 0);
        tag.setBoolean("B", pulse > 0);
    }

    private boolean here(EntityPlayer p) {
        return worldObj != null && !worldObj.isRemote && p instanceof EntityPlayerMP && !(p instanceof FakePlayer)
            && !p.isDead && p.isEntityAlive() && p.worldObj == worldObj && p.openContainer == p.inventoryContainer
            && p.inventory.getItemStack() == null && p.inventory.currentItem >= 0 && p.inventory.currentItem < 9
            && !isInvalid() && length == 1 && job == null && allowed()
            && p.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) <= 36
            && worldObj.blockExists(xCoord, yCoord, zCoord) && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && BlockSoloMachine.kind(worldObj, xCoord, yCoord, zCoord) == kind() && available(kind());
    }

    private boolean permitted(EntityPlayer p) {
        if (!here(p)) return false;
        int before = p.inventory.currentItem, neighbour = (before + 1) % 9, setting = circuit;
        ItemStack held = p.inventory.mainInventory[before], part = p.inventory.mainInventory[neighbour];
        ItemStack first = held == null ? null : held.copy(), second = part == null ? null : part.copy();
        return worldObj.canMineBlock(p, xCoord, yCoord, zCoord)
            && LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)
            && here(p)
            && before == p.inventory.currentItem && setting == circuit
            && held == p.inventory.mainInventory[before] && part == p.inventory.mainInventory[neighbour]
            && ItemStack.areItemStacksEqual(held, first) && ItemStack.areItemStacksEqual(part, second);
    }

    private static int select(boolean table, int value, int step) {
        if (table) return Math.floorMod(value + step, 23);
        if (value == 1) value = 0;
        for (int i = 0; i < COSMETIC.length; i++) {
            if (COSMETIC[i] == value) return COSMETIC[Math.floorMod(i + step, COSMETIC.length)];
        }
        return 0;
    }

    static String label(boolean table, int value) {
        if (!table) {
            switch (value) {
                case 0: case 1: return "Remove custom name";
                case 3: return "Clear Railcraft stacking colour";
                case 5: return "Clear leather dye";
                case 6: return "Clear machine paint";
                default: return "Unknown setting";
            }
        }
        if (value == 0) return "Install from the next hotbar slot";
        if (value == 1) return "Extract frame";
        if (value == 2) return "Extract core with charge";
        return value < 3 || value > 22 ? "Unknown setting"
            : "Extract " + ROWS[(value - 3) / 5] + " " + (1 + (value - 3) % 5);
    }

    static ItemStack clean(ItemStack item, int setting) {
        if (!validSize(item) || !item.hasTagCompound()) return null;
        ItemStack result = item.copy();
        NBTTagCompound root = result.getTagCompound();
        if (setting == 0 || setting == 1 || setting == 5) {
            if (!root.hasKey("display", 10)) return null;
            NBTTagCompound display = root.getCompoundTag("display");
            if (setting == 5) {
                if (!(item.getItem() instanceof ItemArmor) || ((ItemArmor) item.getItem()).getArmorMaterial()
                    != ItemArmor.ArmorMaterial.CLOTH || !display.hasKey("color", 3)) return null;
                display.removeTag("color");
            } else {
                if (!display.hasKey("Name", 8)) return null;
                display.removeTag("Name");
            }
            if (display.hasNoTags()) root.removeTag("display");
        } else if (setting == 3 && item.getItem().getClass().getName().startsWith("mods.railcraft.")
            && root.hasKey("color", 1)) {
            root.removeTag("color");
        } else if (setting == 6 && "gregtech.common.blocks.ItemMachines".equals(item.getItem().getClass().getName())
            && root.hasKey("mColor", 1)) {
            root.removeTag("mColor");
        } else return null;
        if (root.hasNoTags()) result.setTagCompound(null);
        return result;
    }

    private static boolean validSize(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static boolean singleReference(EntityPlayer p, ItemStack item) {
        if (item == null) return true;
        int found = 0;
        for (ItemStack held : p.inventory.mainInventory) if (held == item) ++found;
        for (ItemStack worn : p.inventory.armorInventory) if (worn == item) ++found;
        return found == 1;
    }

    @Override
    boolean click(EntityPlayer player) {
        if (editing || player == null) return true;
        editing = true;
        try {
            if (!permitted(player)) return true;
            String result = apply(player);
            player.addChatMessage(new ChatComponentText(result));
        } catch (RuntimeException | LinkageError failure) {
            if (player instanceof EntityPlayerMP) player.addChatMessage(new ChatComponentText("That doesn't work here. Check both hotbar slots."));
        } finally {
            editing = false;
        }
        return true;
    }

    private String apply(EntityPlayer p) {
        boolean table = kind() == SoloKind.MODIFICATION_TABLE;
        int slot = p.inventory.currentItem;
        int next = (slot + 1) % 9;
        ItemStack[] bar = p.inventory.mainInventory;
        ItemStack held = bar[slot], part = bar[next];
        if (p.getHeldItem() != held) return "Hold it in your hand.";
        if (held == null) {
            circuit = select(table, circuit, p.isSneaking() ? -1 : 1);
            saveSoon();
            return "Setting " + circuit + " - " + label(table, circuit);
        }
        if (p.isSneaking()) return "Stand up to use it. Sneaking is for choosing the setting before.";
        if (p.capabilities.isCreativeMode) return "Only in survival mode.";
        if (pulse > 0) return "Wait until the light fades.";
        if (!validSize(held) || !singleReference(p, held) || table && (!singleReference(p, part)
            || part != null && (!validSize(part) || part.stackSize != 1))) return "One armour piece and one part at a time, please.";
        if (table && (circuit == 0) != (part != null)) return circuit == 0
            ? "Put one part in hotbar slot " + (next + 1) + "." : "Empty hotbar slot " + (next + 1) + " for the part.";
        int setting = circuit;
        ItemStack old = held.copy(), other = table && part != null ? part.copy() : null;
        ItemStack[] result = table ? MechInlay.plan(old.copy(), other == null ? null : other.copy(), setting)
            : new ItemStack[] { clean(old, setting), null };
        if (result == null || result[0] == null) return label(table, setting)
            + (table ? ": not possible. Check the frame, the core, what needs what, and that its powers are off." : ": there is nothing like that on it.");
        if (!here(p) || kind() != (table ? SoloKind.MODIFICATION_TABLE : SoloKind.NAME_REMOVER)
            || setting != circuit || slot != p.inventory.currentItem
            || p.inventory.mainInventory != bar || p.getHeldItem() != held || held != bar[slot]
            || !ItemStack.areItemStacksEqual(held, old) || table && (part != bar[next] || !ItemStack.areItemStacksEqual(part, other)))
            return "Something moved. Try again.";

        // No event, network or mod callbacks between these two writes.
        bar[slot] = result[0];
        if (table) bar[next] = result[1];
        pulse = 10;
        status = RUNNING;
        level = 0;
        p.inventory.markDirty();
        p.inventoryContainer.detectAndSendChanges();
        sync();
        return label(table, setting) + ": done.";
    }
}
