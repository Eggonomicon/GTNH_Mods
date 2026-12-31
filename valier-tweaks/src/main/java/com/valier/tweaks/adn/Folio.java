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

    /** Items of a mod that isn't there now: kept and written back, so they return with it. */
    static final class Lost {

        String name;
        int damage;
        NBTTagCompound tag;
        long count;
    }

    final UUID id;
    int tier;
    final HashMap<AdnKey, Cell> cells = new HashMap<>();
    final List<Lost> lost = new ArrayList<>();
    /** Items in it, all kinds together. */
    long used;
    /** The network it is open in now, or null. */
    AdnNet net;
    /** Its file couldn't be read: it stays shut, and its file is never written over. */
    boolean broken;
    boolean dirty;

    Folio(UUID id, int tier) {
        this.id = id;
        this.tier = FolioTier.clamp(tier);
    }

    long room() {
        return Math.max(0, FolioTier.items(tier) - used);
    }

    int kinds() {
        return cells.size() + lost.size();
    }

    boolean roomForKind() {
        return kinds() < FolioTier.kinds(tier) && used < FolioTier.items(tier);
    }

    void changed() {
        if (dirty) return;
        dirty = true;
        Folios.DIRTY.add(this);
    }
}
