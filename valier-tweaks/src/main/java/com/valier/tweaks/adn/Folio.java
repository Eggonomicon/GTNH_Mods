package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

/**
 * What one folio holds. The folio's item only carries its number; the contents live here and in a file of their own
 * ({@link Folios}), so carrying, dropping or saving a full folio costs no more than an empty one.
 */
final class Folio {

    /** One kind in one folio. */
    static final class Cell {

        final Folio folio;
        final AdnKey key;
        long count;

        Cell(Folio folio, AdnKey key, long count) {
            this.folio = folio;
            this.key = key;
            this.count = count;
        }
    }

    /** Something of a mod that isn't there now: kept and written back, so it returns with it. */
    static final class Lost {

        int kind;
        String name;
        int damage;
        NBTTagCompound tag;
        long count;
    }

    final UUID id;
    int tier;
    final HashMap<AdnKey, Cell> cells = new HashMap<>();
    final List<Lost> lost = new ArrayList<>();
    /** Items, mB of fluid and essentia in it, all kinds of each together. */
    final long[] used = new long[AdnKey.KINDS];
    /** The network it is open in now, or null. */
    AdnNet net;
    /** Its file couldn't be read: it stays shut, and its file is never written over. */
    boolean broken;
    boolean dirty;

    Folio(UUID id, int tier) {
        this.id = id;
        this.tier = FolioTier.clamp(tier);
    }

    long room(int kind) {
        return Math.max(0, FolioTier.most(kind, tier) - used[kind]);
    }

    int kinds() {
        return cells.size() + lost.size();
    }

    /** It takes only what it held when it was sealed; places of kinds that ran out are kept. */
    boolean sealed;
    /** Its Vault's: higher ones fill first and are emptied last. */
    int priority;

    boolean roomForKind(int kind) {
        return !sealed && kinds() < FolioTier.kinds(tier) && used[kind] < FolioTier.most(kind, tier);
    }

    void changed() {
        if (dirty) return;
        dirty = true;
        Folios.DIRTY.add(this);
    }
}
