package com.valier.tweaks.adn;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.Deflater;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import net.minecraft.item.Item;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ValierTweaks;

/**
 * The folios' contents and their files ({@code <world>/valier_folios/<number>.dat}, the one before it as {@code .old}).
 * When the world saves, only folios that changed are written, each on another thread from a copy made in the tick, to a
 * new file that then takes the old one's place: a crash leaves the one or the other, never half of one.
 */
public final class Folios {

    private static final int MAGIC = 0x56464F4C, VERSION = 3;
    static final Map<UUID, Folio> ALL = new HashMap<>();
    static final Set<Folio> DIRTY = new HashSet<>();
    private static ExecutorService writer;
    /** For the tests: what the last save took in the tick, folios and kinds written. */
    static long lastSaveNanos, lastSaveKinds;
    static int lastSaveFolios;

    private Folios() {}

    static File folder() {
        File root = DimensionManager.getCurrentSaveRootDirectory();
        return root == null ? null : new File(root, "valier_folios");
    }

    private static File file(UUID id) {
        return new File(folder(), id + ".dat");
    }

    /** The folio of that number, read from its file the first time. */
    static Folio open(UUID id, int tier) {
        Folio f = ALL.get(id);
        if (f != null) return f;
        drain(); // it may be on its way out from an earlier opening
        File now = file(id), old = new File(folder(), id + ".old");
        if (!now.exists() && !old.exists()) f = new Folio(id, tier);
        else {
            f = now.exists() ? read(now, id) : null;
            if (f == null && old.exists()) {
                f = read(old, id);
                if (f != null) ValierTweaks.LOG.warn("Folio {}: its file can't be read, the one before it is used", id);
            }
            if (f == null) {
                ValierTweaks.LOG.error("Folio {} can't be read. It stays shut and its files are left alone: {}", id, now);
                f = new Folio(id, tier);
                f.broken = true;
            }
        }
        ALL.put(id, f);
        return f;
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    /** The world is being saved: every changed folio's contents are copied now and written soon. */
    static void save() {
        long t0 = System.nanoTime();
        lastSaveKinds = 0;
        lastSaveFolios = 0;
        if (DIRTY.isEmpty() || folder() == null) return;
        File dir = folder();
        for (Folio f : DIRTY) {
            f.dirty = false;
            if (f.broken) continue;
            int n = 0, size = f.cells.size();
            AdnKey[] keys = new AdnKey[size];
            long[] counts = new long[size];
            for (Folio.Cell c : f.cells.values()) {
                keys[n] = c.key;
                counts[n++] = c.count;
            }
            Folio.Lost[] lost = f.lost.toArray(new Folio.Lost[0]);
            UUID id = f.id;
            int tier = f.tier;
            boolean sealed = f.sealed;
            writer().execute(() -> write(dir, id, tier, sealed, keys, counts, lost));
            lastSaveKinds += size;
            lastSaveFolios++;
        }
        DIRTY.clear();
        lastSaveNanos = System.nanoTime() - t0;
    }

    private static synchronized ExecutorService writer() {
        if (writer == null) writer = Executors.newSingleThreadExecutor(r -> new Thread(r, "Valier folios"));
        return writer;
    }

    /** Waits until everything given to the writer is on disk. */
    static void drain() {
        ExecutorService w;
        synchronized (Folios.class) {
            w = writer;
            writer = null;
        }
        if (w == null) return;
        w.shutdown();
        try {
            if (!w.awaitTermination(120, TimeUnit.SECONDS)) ValierTweaks.LOG.error("Folios are still being written after two minutes");
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
        }
    }

    /** The server stopped: the last changes go out, and nothing is kept for another world. */
    static void stop() {
        save();
        drain();
        ALL.clear();
        DIRTY.clear();
    }

    private static void write(File dir, UUID id, int tier, boolean sealed, AdnKey[] keys, long[] counts, Folio.Lost[] lost) {
        File to = new File(dir, id + ".dat"), tmp = new File(dir, id + ".new"), old = new File(dir, id + ".old");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("no folder " + dir);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp.toPath()), 8192) {
                {
                    def.setLevel(Deflater.BEST_SPEED);
                }
            }, 1 << 16))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeInt(tier);
                out.writeBoolean(sealed);
                out.writeInt(keys.length + lost.length);
                Map<Object, Integer> names = new HashMap<>();
                for (int i = 0; i < keys.length; i++) {
                    AdnKey k = keys[i];
                    Integer n = names.get(k.what);
                    if (n == null) { // a name is written where it is first used, then only its number
                        n = names.size();
                        names.put(k.what, n);
                        out.writeInt(-1);
                        out.writeByte(k.kind);
                        out.writeUTF(String.valueOf(name(k)));
                    } else out.writeInt(n);
                    record(out, k.damage, k.tag, counts[i]);
                }
                for (Folio.Lost l : lost) {
                    out.writeInt(-2);
                    out.writeByte(l.kind);
                    out.writeUTF(l.name);
                    record(out, l.damage, l.tag, l.count);
                }
                out.writeInt(MAGIC);
            }
            if (to.exists()) Files.move(to.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            ValierTweaks.LOG.error("Folio " + id + " couldn't be written", e);
            AdnNets.later(() -> { // it is tried again when the world saves next
                Folio f = ALL.get(id);
                if (f != null) f.changed();
            });
        }
    }

    private static String name(AdnKey k) {
        return k.kind == AdnKey.ITEM ? Item.itemRegistry.getNameForObject(k.item) : k.kind == AdnKey.FLUID ? FluidRegistry.getFluidName((Fluid) k.what) : k.aspect();
    }

    private static Object what(int kind, String name) {
        if (kind == AdnKey.ITEM) return Item.itemRegistry.getObject(name);
        if (kind == AdnKey.FLUID) return FluidRegistry.getFluid(name);
        return AdnEssentia.known(name) ? name.intern() : null;
    }

    private static void record(DataOutputStream out, int damage, NBTTagCompound tag, long count) throws IOException {
        out.writeInt(damage);
        out.writeLong(count);
        out.writeBoolean(tag != null);
        if (tag != null) CompressedStreamTools.write(tag, out);
    }

    private static Folio read(File file, UUID id) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file.toPath()), 8192), 1 << 16))) {
            int version = in.readInt() == MAGIC ? in.readInt() : 0;
            if (version < 1 || version > VERSION) throw new IOException("not a folio of this version");
            Folio f = new Folio(id, in.readInt());
            f.sealed = version >= 3 && in.readBoolean();
            int n = in.readInt();
            List<String> names = new ArrayList<>();
            List<Object> things = new ArrayList<>();
            List<Integer> kinds = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int at = in.readInt();
                String name;
                Object what;
                int kind;
                if (at >= 0) {
                    name = names.get(at);
                    what = things.get(at);
                    kind = kinds.get(at);
                } else {
                    kind = version < 2 ? AdnKey.ITEM : in.readByte();
                    if (kind < 0 || kind >= AdnKey.KINDS) throw new IOException("no such kind: " + kind);
                    name = in.readUTF();
                    what = what(kind, name);
                    if (at == -1) {
                        names.add(name);
                        things.add(what);
                        kinds.add(kind);
                    }
                }
                int damage = in.readInt();
                long count = in.readLong();
                NBTTagCompound tag = in.readBoolean() ? CompressedStreamTools.func_152456_a(in, NBTSizeTracker.field_152451_a) : null;
                if (count <= 0 && !f.sealed) continue;
                f.used[kind] += count;
                if (what == null) {
                    Folio.Lost l = new Folio.Lost();
                    l.kind = kind;
                    l.name = name;
                    l.damage = damage;
                    l.tag = tag;
                    l.count = count;
                    f.lost.add(l);
                    continue;
                }
                AdnKey k = new AdnKey(what, damage, tag);
                Folio.Cell c = f.cells.get(k);
                if (c == null) f.cells.put(k, new Folio.Cell(f, k, count));
                else c.count += count;
            }
            if (in.readInt() != MAGIC) throw new IOException("its end is missing");
            if (!f.lost.isEmpty()) ValierTweaks.LOG.warn("Folio {}: {} kinds of a mod that isn't here now are kept in it", id, f.lost.size());
            return f;
        } catch (Exception e) {
            ValierTweaks.LOG.error("Folio file " + file + " can't be read", e);
            return null;
        }
    }
}
