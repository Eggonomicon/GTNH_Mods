package com.valier.tweaks.machine;

import java.util.IdentityHashMap;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.util.GTModHandler;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.storage.MTELocker;
import ic2.api.item.ElectricItem;

/** A four-piece suit exchange. No inventory slots, ghost copies, client payloads or automation access to the rack. */
final class LockerWork {
    private LockerWork() {}

    private static final String KEY = "ArmourRack";
    static final int AMPS = 16, EVERY = 10;

    /** Its voltage core sets the voltage: one locker for all ten of GregTech's. */
    static long volts(TileSoloMachine m) {
        return ItemVoltageCore.volts(Math.max(1, m.tier()));
    }

    static double cap(TileSoloMachine m) {
        return Math.min(Integer.MAX_VALUE, volts(m) * (double) AMPS * 2 * EVERY);
    }

    /** Only resolved from the GT profile. No optional types in the host tile or rack. */
    private static final class Native {
        static boolean present() {
            if (GregTechAPI.METATILEENTITIES == null || GregTechAPI.METATILEENTITIES.length <= 150
                || !(GregTechAPI.METATILEENTITIES[150] instanceof MTELocker)) return false;
            MTELocker base = (MTELocker) GregTechAPI.METATILEENTITIES[150];
            return base.getClass() == MTELocker.class && base.mTier == 0 && base.maxEUInput() == 8
                && base.maxAmperesIn() == 8 && ItemList.Locker_ULV.hasBeenSet();
        }

        static ItemStack donor() {
            ItemStack s = ItemList.Locker_ULV.get(1L);
            return s != null && s.stackSize == 1 && s.getItem() instanceof ItemMachines && s.getItemDamage() == 150 ? s : null;
        }

        /**
         * Charges a working copy with what {@link #EVERY} ticks bring, in one go: four amps of the piece's own voltage a tick, where
         * GregTech's locker gives one. Gear above the core's voltage takes nothing.
         */
        static int charge(ItemStack copy, int offer, int tier) {
            if (!GTModHandler.isElectricItem(copy)) return 0;
            int own = ((ic2.api.item.IElectricItem) copy.getItem()).getTier(copy);
            if (own > tier) return 0;
            if (own < 0) own = tier;
            offer = (int) Math.min(offer - own, gregtech.api.enums.GTValues.V[own] * AMPS / 4 * EVERY); // it adds a loss of its tier in EU
            if (offer <= 0) return 0;
            double before = ElectricItem.manager.getCharge(copy);
            int used = GTModHandler.chargeElectricItem(copy, offer, own, true, false);
            if (used == 0) return 0;
            double gain = ElectricItem.manager.getCharge(copy) - before;
            // GT returns integral EU. Reject inconsistent handlers and fractional unbilled gains.
            if (used < 0 || used > offer + own || !(gain > 0 && gain <= used + 1e-7)) return -1;
            return used;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return Native.present();
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    static ItemStack donor() {
        if (!available()) return null;
        try {
            return Native.donor();
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    /** Allocated on first access, never shared across tiles. Index 0 boots through index 3 helmet. */
    static final class Rack {
        private final ItemStack[] suit = new ItemStack[4];
        private UUID keeper;
        private String name;
        private NBTBase damaged;
        private long swapped = Long.MIN_VALUE, charged = Long.MIN_VALUE;
        private boolean busy, removed;
        private int sleep;

        private int mask() {
            int n = 0;
            for (int i = 0; i < 4; i++) if (suit[i] != null) n |= 1 << i;
            return n;
        }

        boolean guarded() {
            return busy || damaged != null || keeper != null;
        }

        private boolean permits(UUID owner) {
            return !removed && damaged == null && owner != null && (keeper == null || keeper.equals(owner));
        }

        void write(NBTTagCompound t) {
            if (damaged != null) {
                t.setTag(KEY, damaged.copy());
                return;
            }
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Version", 1);
            tag.setLong("LastSwap", swapped);
            tag.setLong("LastCharge", charged);
            tag.setInteger("Pieces", mask());
            if (keeper != null) {
                tag.setString("Owner", keeper.toString());
                tag.setString("Name", name);
            }
            for (int i = 0; i < 4; i++) if (suit[i] != null)
                tag.setTag("Suit" + i, suit[i].writeToNBT(new NBTTagCompound()));
            t.setTag(KEY, tag);
        }

        static Rack read(NBTTagCompound t) {
            if (!t.hasKey(KEY)) return null;
            Rack r = new Rack();
            try {
                NBTTagCompound tag = t.getCompoundTag(KEY);
                if (tag.getInteger("Version") != 1 || !tag.hasKey("Pieces", 3)
                    || !tag.hasKey("LastSwap", 4) || !tag.hasKey("LastCharge", 4)) throw new IllegalStateException();
                int bits = tag.getInteger("Pieces");
                if (bits < 0 || bits > 15) throw new IllegalStateException();
                r.swapped = tag.getLong("LastSwap");
                r.charged = tag.getLong("LastCharge");
                if (bits != 0) {
                    String id = tag.getString("Owner");
                    r.keeper = UUID.fromString(id);
                    r.name = tag.getString("Name");
                    if (!r.keeper.toString().equals(id) || r.name.isEmpty()) throw new IllegalStateException();
                }
                for (int i = 0; i < 4; i++) {
                    String key = "Suit" + i;
                    if ((bits & (1 << i)) == 0) {
                        if (tag.hasKey(key)) throw new IllegalStateException();
                    } else {
                        ItemStack s = ItemStack.loadItemStackFromNBT(tag.getCompoundTag(key));
                        if (!single(s)) throw new IllegalStateException();
                        r.suit[i] = s;
                    }
                }
                return r;
            } catch (RuntimeException | LinkageError broken) {
                // Retain the entire unknown save for recovery. Never offer a partly decoded suit.
                Rack locked = new Rack();
                locked.damaged = t.getTag(KEY).copy();
                return locked;
            }
        }

        /** Emergency path only. Players dismantle empty lockers. Unloading and relog never call this. */
        void drop(TileSoloMachine m) {
            World w = m.getWorldObj();
            if (w == null || w.isRemote || damaged != null || removed) return;
            removed = true;
            for (int i = 0; i < 4; i++) if (suit[i] != null) {
                EntityItem item = new EntityItem(w, m.xCoord + 0.5, m.yCoord + 0.5, m.zCoord + 0.5, suit[i]);
                item.func_145797_a(name); // vanilla pickup owner
                item.delayBeforeCanPickup = 10;
                suit[i] = null;
                w.spawnEntityInWorld(item);
            }
            keeper = null;
        }
    }

    private static boolean single(ItemStack s) {
        return s != null && s.stackSize == 1 && s.getItem() != null;
    }

    private static boolean present(TileSoloMachine m) {
        World w = m.getWorldObj();
        return w != null && !w.isRemote && !m.unloaded && !m.isInvalid() && m.owner != null && m.length == 1
            && w.blockExists(m.xCoord, m.yCoord, m.zCoord) && w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) == m
            && m.kind() == SoloKind.LOCKER && m.job == null && m.facing >= 2 && m.facing <= 5;
    }

    private static boolean legal(TileSoloMachine m) {
        return present(m) && TeamScope.mayMine(m.owner, m.getWorldObj(), m.xCoord, m.zCoord);
    }

    private static boolean owner(TileSoloMachine m, Rack r, EntityPlayer p) {
        return p instanceof EntityPlayerMP && !(p instanceof FakePlayer) && p.isEntityAlive() && !p.isPlayerSleeping()
            && p.worldObj == m.getWorldObj() && r.permits(m.owner) && m.owner.equals(p.getUniqueID())
            && p.getDistanceSq(m.xCoord + 0.5, m.yCoord + 0.5, m.zCoord + 0.5) <= 64
            && p.inventory != null && p.inventory.armorInventory.length >= 4 && p.inventoryContainer != null
            && p.openContainer == p.inventoryContainer && p.inventory.getItemStack() == null;
    }

    private static boolean valid(ItemStack s, int index, EntityPlayer p, IdentityHashMap<ItemStack,Boolean> seen) {
        return s == null || single(s) && seen.put(s, Boolean.TRUE) == null && s.getItem().isValidArmor(s.copy(), 3 - index, p);
    }

    static boolean swap(TileSoloMachine m, Rack r, EntityPlayer p, int side) {
        World w = m.getWorldObj();
        long now = w.getTotalWorldTime();
        if (r.swapped != Long.MIN_VALUE && r.swapped <= now && now - r.swapped < 6) return false;
        if (side != m.facing || p.getHeldItem() != null || !available()) return false;
        ItemStack[] worn = p.inventory.armorInventory;
        ItemStack[] snapshot = new ItemStack[4], before = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            before[i] = worn[i];
            if (worn[i] != null) snapshot[i] = worn[i].copy();
        }
        IdentityHashMap<ItemStack,Boolean> seen = new IdentityHashMap<>();
        for (int i = 0; i < 4; i++)
            if (!valid(worn[i], i, p, seen) || !valid(r.suit[i], i, p, seen)) return false;
        if (seen.isEmpty()) return false;
        // Repeat eligibility and block identity after all third-party callbacks. No calls in the exchange.
        String name = p.getCommandSenderName();
        if (name == null || name.isEmpty() || !legal(m) || !owner(m, r, p) || p.inventory.armorInventory != worn
            || p.getHeldItem() != null || side != m.facing) return false;
        // An armour validator can be supplied by another mod. Refuse if it moved or changed any piece.
        for (int i = 0; i < 4; i++)
            if (worn[i] != before[i] || !ItemStack.areItemStacksEqual(worn[i], snapshot[i])) return false;
        for (ItemStack s : p.inventory.mainInventory) if (s != null && seen.containsKey(s)) return false;
        for (int i = 4; i < worn.length; i++) if (worn[i] != null && seen.containsKey(worn[i])) return false;
        for (int i = 0; i < 4; i++) {
            ItemStack take = r.suit[i];
            r.suit[i] = worn[i];
            worn[i] = take;
        }
        r.keeper = r.mask() == 0 ? null : m.owner;
        r.name = r.keeper == null ? null : name;
        r.swapped = now;
        r.sleep = 0;
        m.saveSoon();
        p.inventory.markDirty();
        p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    private static String state(TileSoloMachine m, Rack r) {
        if (r.damaged != null) return "Stored armour needs recovery. Leave the locker in place.";
        if (r.keeper == null) return "Empty. Wear armour and use the front with an empty hand.";
        if (!available() || !m.allowed() || m.status == TileRecipeMachine.STOPPED) return "Charging paused. Your suit is stored.";
        if (m.status == TileRecipeMachine.RUNNING) return "Charging at " + (int) m.used + " EU/t.";
        if (m.eu < 1) return "Suit stored. Bring " + volts(m) + " V to its back to charge it.";
        return "Suit ready. Gear above the core's voltage isn't charged.";
    }

    /** Consume the click without opening an inventory, including denied clicks. */
    static boolean click(TileSoloMachine m, Rack r, EntityPlayer p, int side) {
        if (r == null || r.busy || !present(m) || p == null || !m.owner.equals(p.getUniqueID())
            || !(p instanceof EntityPlayerMP) || p instanceof FakePlayer) return true;
        r.busy = true;
        try {
            if (r.damaged != null) {
                p.addChatMessage(new ChatComponentText(state(m,r)));
                return true;
            }
            if (!owner(m, r, p) || !legal(m)
                || !LootSpawners.mayChange(p, m.getWorldObj(), m.xCoord, m.yCoord, m.zCoord)
                || !owner(m, r, p) || !present(m)) return true;
            ItemStack held = p.getHeldItem();
            if (ItemVoltageCore.is(held)) {
                ItemStack old = m.slots[TileSoloMachine.CORE], one = held.splitStack(1);
                if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                m.slots[TileSoloMachine.CORE] = one;
                m.eu = 0;
                r.sleep = 0;
                m.saveSoon();
                if (old != null) LootSpawners.give(p, old);
                p.inventoryContainer.detectAndSendChanges();
                p.addChatMessage(new ChatComponentText("Aegis Locker: now " + ItemVoltageCore.NAME[m.tier()] + ", " + volts(m) + " V at up to " + AMPS + " A."));
                return true;
            }
            if (side == m.facing && p.getHeldItem() == null && swap(m, r, p, side)) {
                p.addChatMessage(new ChatComponentText(r.keeper == null ? "Suit retrieved." : "Armour exchanged. Check a side for charge status."));
            } else p.addChatMessage(new ChatComponentText(state(m, r)));
        } catch (RuntimeException | LinkageError invalidGear) {
            p.addChatMessage(new ChatComponentText("Check the locker and worn armour before trying again."));
        } finally {
            r.busy = false;
        }
        return true;
    }

    static boolean rear(TileSoloMachine m, ForgeDirection side) {
        return MachineProfile.gregTech() && m.facing >= 2 && m.facing <= 5
            && side != null && side.ordinal() == (m.facing ^ 1);
    }

    static long accept(TileSoloMachine m, Rack r, ForgeDirection side, long v, long amps, long taken) {
        if (!rear(m, side) || r != null && (r.busy || !r.permits(m.owner)) || taken < 0 || !Double.isFinite(m.eu)
            || m.eu < 0 || !available() || !legal(m) || !m.allowed()) return 0;
        return PowerRules.accept(v, amps, volts(m), taken, AMPS, cap(m) - m.eu);
    }

    static void tick(TileSoloMachine m, Rack r) {
        if (r != null && r.busy) return;
        if (r != null && r.sleep > 0 && r.guarded() && m.eu >= 1) { // it charges every half second, all at once
            r.sleep--;
            return;
        }
        m.level = 0;
        m.onMagic = false;
        m.used = 0;
        m.status = TileRecipeMachine.IDLE;
        if (r == null || !r.guarded()) return;
        if (!r.permits(m.owner) || !available() || !Double.isFinite(m.eu) || m.eu < 0 || m.eu > cap(m)) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        if (m.eu < 1) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        r.busy = true;
        try {
            if (!legal(m) || !m.allowed()) {
                m.status = TileRecipeMachine.STOPPED;
                return;
            }
            long now = m.getWorldObj().getTotalWorldTime();
            if (r.charged == now) return;
            int total = 0;
            double balance = m.eu;
            ItemStack[] next = null;
            for (int i = 0; i < 4 && balance - total >= 1; i++) if (r.suit[i] != null) {
                ItemStack original = r.suit[i];
                ItemStack test = original.copy();
                int used = Native.charge(test, (int) (balance - total), Math.max(1, m.tier()));
                if (used < 0 || !single(test) || test.getItem() != original.getItem() || original != r.suit[i] || r.removed) {
                    m.status = TileRecipeMachine.STOPPED;
                    return;
                }
                if (used > 0) {
                    if (next == null) next = r.suit.clone();
                    next[i] = test;
                    total += used;
                }
            }
            if (total == 0) {
                r.sleep = 19;
                return;
            }
            if (!r.permits(m.owner) || balance != m.eu || !legal(m) || !m.allowed()
                || now != m.getWorldObj().getTotalWorldTime()) {
                m.status = TileRecipeMachine.STOPPED;
                return;
            }
            System.arraycopy(next, 0, r.suit, 0, 4);
            r.charged = now;
            m.eu -= total;
            m.used = total / (double) EVERY;
            r.sleep = EVERY - 1;
            m.status = TileRecipeMachine.RUNNING;
            m.saveSoon();
        } catch (RuntimeException | LinkageError invalidHandler) {
            m.status = TileRecipeMachine.STOPPED;
        } finally {
            r.busy = false;
        }
    }
}
