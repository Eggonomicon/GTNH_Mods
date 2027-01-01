package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.casing.Casings;

/**
 * Inventory-only disenchantment and non-destructive storm induction. No global hooks,
 * entity search, source drain, fire or block writes. Each kind has fixed voltage.
 */
final class StormWork extends SoloWork {
    static final int LV_CAP = 512512, HV_CAP = 52500000;
    private final SoloKind kind;
    private final boolean rod;

    StormWork(SoloKind k) {
        kind = k;
        rod = k == SoloKind.LIGHTNING;
        if (!rod && k != SoloKind.ABSORBER) throw new IllegalArgumentException("storm kind");
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return rod ? fuse(s) : value(s) > 0;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.status == TileRecipeMachine.STOPPED) return "Check redstone, owner and claim";
        if (m.status == TileRecipeMachine.FULL) return "Free an output or drain stored EU";
        if (rod) {
            if (m.status == TileSoloMachine.LACKS) return "Load spare GT iron fences for thunder";
            return "GT iron fence mast to open sky. 512 V front out";
        }
        return "Plain enchanted books or vanilla gear. 32 V front out";
    }

    private static boolean fuse(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= s.getMaxStackSize()
            && s.getItemDamage() == 0 && !s.hasTagCompound()
            && s.getItem() == Item.getItemFromBlock(Casings.IronFence.getBlock());
    }

    /** An unknown tag could hide a second enchant source or binding. Keep such pieces untouched. */
    private static long value(ItemStack s) {
        if (s == null || s.stackSize != 1 || s.getItem() == null || !s.hasTagCompound()) return 0;
        boolean book = s.getItem() == Items.enchanted_book;
        if (book) {
            if (s.getItemDamage() != 0) return 0;
        } else {
            String key = Item.itemRegistry.getNameForObject(s.getItem());
            if (key == null || !key.startsWith("minecraft:") || s.getMaxStackSize() != 1
                || s.getMaxDamage() <= 0 || s.getItemDamage() < 0 || s.getItemDamage() > s.getMaxDamage()
                || s.getItem().getItemEnchantability() <= 0 || !s.isItemEnchanted()) return 0;
        }
        String field = book ? "StoredEnchantments" : "ench";
        NBTTagCompound n = s.getTagCompound();
        if (!n.hasKey(field, 9)) return 0;
        for (Object key : n.func_150296_c()) {
            if (!field.equals(key) && !"display".equals(key) && !"RepairCost".equals(key)
                && !"HideFlags".equals(key) && !"Unbreakable".equals(key)) return 0;
        }
        NBTTagList list = n.getTagList(field, 10);
        int count = list.tagCount();
        if (count == 0 || count > 16) return 0;
        long raw = 0;
        for (int i = 0; i < count; i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            if (entry.func_150296_c().size() != 2 || !entry.hasKey("id", 2) || !entry.hasKey("lvl", 2)) return 0;
            int id = entry.getShort("id"), level = entry.getShort("lvl");
            if (id < 0 || id >= Enchantment.enchantmentsList.length) return 0;
            Enchantment e = Enchantment.enchantmentsList[id];
            if (e == null || e.getWeight() < 1 || level < 1 || level > e.getMaxLevel()) return 0;
            for (int j = 0; j < i; j++) if (list.getCompoundTagAt(j).getShort("id") == id) return 0;
            raw += 1000000L * level / e.getMaxLevel() / e.getWeight();
        }
        if (!book) raw = raw * 90 / 100;
        return raw < LV_CAP ? raw : 0;
    }

    private static ItemStack spent(ItemStack s) {
        boolean book = s.getItem() == Items.enchanted_book;
        ItemStack out = book ? new ItemStack(Items.book, 1) : s.copy();
        NBTTagCompound tags = (NBTTagCompound) s.getTagCompound().copy();
        tags.removeTag(book ? "StoredEnchantments" : "ench");
        out.setTagCompound(tags.hasNoTags() ? null : tags);
        return out;
    }

    /** Only empty destinations. No merging by damage alone and no spill or loose drops. */
    private static boolean extract(TileSoloMachine m, PowerLedger l) {
        l.sampleIn = 0;
        m.changed = false;
        int first = TileRecipeMachine.IN, end = first + TileRecipeMachine.OUT;
        int out = first;
        while (out < end && m.slots[out] != null) out++;
        for (int i = 0; i < first; i++) {
            ItemStack s = m.slots[i];
            long raw = value(s);
            if (raw <= 0 || !m.passes(s)) continue;
            long credit = Math.min(LV_CAP - 1 - (long) m.eu, raw * 110 / 100);
            if (out == end || m.eu + raw >= LV_CAP) {
                if (out != end) l.sampleIn = LV_CAP - (int) raw;
                m.status = TileRecipeMachine.FULL;
                return false;
            }
            ItemStack result = spent(s);
            m.slots[i] = null;
            m.slots[out] = result;
            m.eu += credit;
            m.changed = true;
            return true;
        }
        return false;
    }

    /** One monolithic column in this loaded chunk, bounded to the native build height. */
    private static int mast(World w, int x, int y, int z, int height) {
        Block fence = Casings.IronFence.getBlock();
        if (fence == null || fence == Blocks.air || y < 0 || y + 1 >= height - 1) return 0;
        int count = 0;
        for (int cur = y + 1; cur < height; cur++) {
            Block b = w.getBlock(x, cur, z);
            if (b == fence && cur == y + count + 1 && cur < height - 1 && w.getBlockMetadata(x, cur, z) == 0) count++;
            else if (b != Blocks.air || count == 0) return 0;
        }
        return count;
    }

    private static boolean collect(TileSoloMachine m, World w, boolean thunder) {
        int height = w.getHeight();
        if (height <= 0 || height > 256 || (!thunder && w.rand.nextInt(10) != 0)) return false;
        int spare = -1;
        if (thunder) {
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                if (fuse(m.slots[i]) && m.passes(m.slots[i])) {
                    spare = i;
                    break;
                }
            }
            if (spare < 0) {
                m.status = TileSoloMachine.LACKS;
                return false;
            }
        }
        int n = mast(w, m.xCoord, m.yCoord, m.zCoord, height);
        int tip = m.yCoord + n;
        if (n <= 0 || (!thunder && tip < 128) || w.rand.nextInt(4 * height) >= n * tip) return false;
        if (thunder && --m.slots[spare].stackSize == 0) m.slots[spare] = null;
        m.ledger().rotorLimit = 0;
        m.eu = HV_CAP;
        return true;
    }

    private static long push(TileSoloMachine m, World w, long budget, int volts, int amps) {
        if (m.facing < 2 || m.facing > 5 || budget < volts) return 0;
        ForgeDirection face = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + face.offsetX, y = m.yCoord, z = m.zCoord + face.offsetZ;
        if (!w.blockExists(x, y, z) || !TeamScope.mayMine(m.owner, w, x, z)) return 0;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w || TileSoloMachine.of(te) == m) return 0;
        return GridEnergy.pushRated(te, face, budget, volts, amps);
    }

    private boolean live(TileSoloMachine m, World w) {
        return m.length > 0 && m.checkIn == 0 && m.owner != null
            && !m.unloaded && !m.isInvalid() && m.job == null && !m.holding
            && MachineProfile.gregTech() && MachineProfile.canRun(m)
            && w.provider != null && w.blockExists(m.xCoord, m.yCoord, m.zCoord)
            && w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) == m && m.kind() == kind
            && TeamScope.mayMine(m.owner, w, m.xCoord, m.zCoord) && m.allowed()
            && m.volts() == (rod ? 512 : 32) && m.euCap() == (rod ? HV_CAP : LV_CAP)
            && m.eu >= 0 && m.eu <= m.euCap() && m.eu == (long) m.eu;
    }

    @Override
    void tick(TileSoloMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        long now = w.getTotalWorldTime();
        // Persist the server tick, plus one to distinguish a new tile. No catch-up or replay.
        PowerLedger l = m.ledger;
        if (l != null && l.milli == now + 1) return;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        if (l != null) l.sent = 0;
        boolean pulse = rod && ((now + 31L * m.xCoord + m.yCoord + 127L * m.zCoord) & 255) == 0
            && w.provider != null && !w.provider.hasNoSky && (w.isThundering() || w.isRaining());
        boolean battery = rod ? m.eu > 0 : m.eu >= 32;
        if (!battery && !pulse && (rod || !m.changed)) {
            if (!rod && l != null && l.lastState == TileRecipeMachine.FULL) m.status = l.lastState;
            return;
        }
        // Absent/full receivers get one retry a second. Lightning must still leak each tick.
        if (!rod && !m.changed && l != null && l.rotorLimit > now) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        if (!live(m, w) || now < 0 || now >= 8589934588000L) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        if (l == null) l = m.ledger();
        l.milli = now + 1;
        int request = m.overclock;
        if (request < 1 || request > 3 || Double.isInfinite(m.charge) || !(m.charge >= m.drain(request))) request = 0;
        long loss = rod && battery ? (long) m.eu / 200 + 1 : 0; // GregTech's rod leaks a hundredth a tick
        long saved = loss * request / 4;
        boolean offered = battery && now >= l.rotorLimit;
        if (offered) {
            l.sent = push(m, w, (long) m.eu - loss, rod ? 512 : 32, rod ? 512 : 2 + 2 * request);
            if (l.sent == 0) l.rotorLimit = now + 20;
        }
        int level = 0;
        if (rod) {
            if (request > 0 && l.sent > 0 && saved > m.drain(request) * TileSoloMachine.EU_PER_CHARGE) {
                level = request;
                loss -= saved;
            }
        } else if (l.sent > 64) {
            level = (int) (l.sent - 1) / 64;
        }
        m.eu -= l.sent + loss;
        if (level > 0) {
            m.charge -= m.drain(level);
            m.level = level;
        }
        // A third-party output callback can remove the tile, stop it or revoke its claim.
        // Never consume local inputs afterwards unless the original controller is still live.
        boolean made = false;
        boolean pending = rod ? pulse : (m.changed || m.eu < l.sampleIn);
        if (offered && pending && !live(m, w)) {
            m.status = TileRecipeMachine.STOPPED;
            if (!m.isInvalid() && !m.unloaded) m.saveSoon();
            return;
        }
        if (rod && pulse && m.eu < HV_CAP) {
            made = collect(m, w, w.isThundering());
        } else if (!rod && (m.changed || m.eu < l.sampleIn)) {
            made = extract(m, l);
            l.lastState = m.status;
        }
        if (made) m.finished++;
        if (made || l.sent > 0) m.status = TileRecipeMachine.RUNNING;
        else if (!rod && battery) m.status = TileRecipeMachine.FULL;
        if (made || pulse || l.sent > 0 || loss > 0) m.saveSoon();
    }
}
