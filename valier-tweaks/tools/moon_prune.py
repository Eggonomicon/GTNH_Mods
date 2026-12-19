"""Offline Moon pruner (Valier Tweaks 2.6.0): drop every Moon chunk except the kept ones, so they generate again,
with the Moon biomes, when players reach them.

Run only with the server STOPPED, after a backup, with Python 3:

    python -I moon_prune.py --world C:/path/World                 # dry run: says what it would do
    python -I moon_prune.py --world C:/path/World --apply --backup C:/path/moon-backup

Kept chunks: every chunk holding an oxygen machine (--keep-oxygen, the default), plus any given with --keep x,z
(chunk coordinates, repeatable). The kept chunks' bytes in the region files are not touched: the other chunks'
entries in each region header are cleared (Minecraft reuses their space), and region files with nothing kept are
moved to the backup. The Moon's village starts (data/MoonVillage.dat) and village records (data/villages.dat) are
moved to the backup too: they hold the old ground heights and would rebuild villages at them. Everything this script
changes or removes is copied to --backup first; copying that folder back over DIM28 undoes it.
"""
import argparse, gzip, hashlib, io, os, shutil, struct, sys, zlib

# Tile entity ids of oxygen machines: Galacticraft (core and Mars), GalaxySpace, Amun-Ra, GTNH. Others whose id has
# "oxygen" in it are kept too and listed apart.
OXYGEN_IDS = {
    'Air Collector', 'Air Distributor', 'Air Compressor', 'Air Decompressor', 'Air Sealer', 'Oxygen Storage Module',
    'Oxygen Detector', 'Oxygen Pipe', 'Air Lock Controller',
    'GC Oxygen Collector', 'GC Oxygen Distributor', 'GC Oxygen Compressor', 'GC Oxygen Decompressor',
    'GC Oxygen Sealer', 'GC Oxygen Storage Module',
}


def rd(f, t):
    if t == 1: return struct.unpack('>b', f.read(1))[0]
    if t == 2: return struct.unpack('>h', f.read(2))[0]
    if t == 3: return struct.unpack('>i', f.read(4))[0]
    if t == 4: return struct.unpack('>q', f.read(8))[0]
    if t == 5: return struct.unpack('>f', f.read(4))[0]
    if t == 6: return struct.unpack('>d', f.read(8))[0]
    if t == 7: n = struct.unpack('>i', f.read(4))[0]; return f.read(n)
    if t == 8: n = struct.unpack('>H', f.read(2))[0]; return f.read(n).decode('utf8', 'replace')
    if t == 9:
        et = struct.unpack('>b', f.read(1))[0]; n = struct.unpack('>i', f.read(4))[0]
        return [rd(f, et) for _ in range(n)]
    if t == 10:
        d = {}
        while True:
            tt = struct.unpack('>b', f.read(1))[0]
            if tt == 0: return d
            n = struct.unpack('>H', f.read(2))[0]; name = f.read(n).decode('utf8', 'replace')
            d[name] = rd(f, tt)
    if t == 11: n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%di' % n, f.read(4 * n)))
    if t == 12: n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%dq' % n, f.read(8 * n)))
    raise ValueError('NBT tag %d' % t)


def chunk_nbt(payload):
    """payload: the chunk's bytes in the region file (length, compression type, data)."""
    ln, kind = struct.unpack('>IB', payload[:5])
    data = payload[5:4 + ln]
    raw = zlib.decompress(data) if kind == 2 else gzip.decompress(data)
    f = io.BytesIO(raw); f.read(1); n = struct.unpack('>H', f.read(2))[0]; f.read(n)
    return rd(f, 10)


def regions(dim_dir):
    rd_ = os.path.join(dim_dir, 'region')
    for name in sorted(os.listdir(rd_)):
        if name.startswith('r.') and name.endswith('.mca'):
            rx, rz = map(int, name.split('.')[1:3])
            yield os.path.join(rd_, name), rx, rz


def chunks_of(data, rx, rz):
    """(index, cx, cz, payload bytes) for every chunk present in one region file's bytes."""
    for i in range(1024):
        loc = struct.unpack('>I', data[i * 4:i * 4 + 4])[0]
        if not loc: continue
        off, sectors = (loc >> 8) * 4096, loc & 255
        ln = struct.unpack('>I', data[off:off + 4])[0]
        yield i, rx * 32 + i % 32, rz * 32 + i // 32, data[off:off + 4 + ln]


def server_running(world):
    lock = os.path.join(world, 'session.lock')
    if not os.path.exists(lock): return False
    try:
        with open(lock, 'r+b') as f: f.read(1)
        if os.name == 'nt':
            import msvcrt
            with open(lock, 'r+b') as f:
                msvcrt.locking(f.fileno(), msvcrt.LK_NBLCK, 1)
                msvcrt.locking(f.fileno(), msvcrt.LK_UNLCK, 1)
        return False
    except OSError:
        return True


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    ap.add_argument('--world', required=True)
    ap.add_argument('--dim', default='DIM28')
    ap.add_argument('--keep', action='append', default=[], help='x,z chunk coordinates to keep as well')
    ap.add_argument('--no-keep-oxygen', action='store_true', help='keep only the --keep chunks')
    ap.add_argument('--apply', action='store_true', help='change the world (default: dry run)')
    ap.add_argument('--backup', help='folder for copies of everything changed or removed (needed with --apply)')
    a = ap.parse_args()
    dim = os.path.join(a.world, a.dim)
    if not os.path.isdir(os.path.join(dim, 'region')): sys.exit('no region folder in ' + dim)
    if a.apply and not a.backup: sys.exit('--apply needs --backup')
    if a.apply and server_running(a.world): sys.exit('the world is locked: stop the server first')

    keep = {tuple(int(v) for v in k.split(',')) for k in a.keep}
    found = []  # (cx, cz, id, x, y, z)
    files = []  # (path, rx, rz, bytes, [(i, cx, cz, payload)])
    total = 0
    for path, rx, rz in regions(dim):
        data = open(path, 'rb').read()
        cs = list(chunks_of(data, rx, rz))
        total += len(cs)
        files.append((path, rx, rz, data, cs))
        if a.no_keep_oxygen: continue
        for i, cx, cz, payload in cs:
            for t in chunk_nbt(payload)['Level'].get('TileEntities') or []:
                tid = t.get('id', '')
                if tid in OXYGEN_IDS or 'oxygen' in tid.lower():
                    found.append((cx, cz, tid, t.get('x'), t.get('y'), t.get('z')))
                    keep.add((cx, cz))
    present = {(cx, cz) for _, _, _, _, cs in files for _, cx, cz, _ in cs}
    print('%s: %d region files, %d chunks' % (dim, len(files), total))
    for r in found: print('  oxygen: chunk %d,%d  %s at %s %s %s' % r)
    for k in sorted(keep): print('  keep chunk %d,%d%s' % (k[0], k[1], '' if k in present else ' (not generated: nothing to keep)'))
    kept_hashes = {}
    drop_files, edit_files, dropped = [], [], 0
    for path, rx, rz, data, cs in files:
        mine = [c for c in cs if (c[1], c[2]) in keep]
        for _, cx, cz, payload in mine: kept_hashes[(cx, cz)] = hashlib.sha256(payload).hexdigest()
        dropped += len(cs) - len(mine)
        if not mine: drop_files.append(path)
        elif len(mine) < len(cs): edit_files.append((path, data, cs, mine))
    extra = [os.path.join(dim, 'data', n) for n in ('MoonVillage.dat', 'villages.dat') if os.path.exists(os.path.join(dim, 'data', n))]
    print('would drop %d chunks, keep %d; remove %d region files, edit %d; move %s' % (
        dropped, len(kept_hashes), len(drop_files), len(edit_files), [os.path.basename(p) for p in extra]))
    if not a.apply:
        print('dry run: nothing changed (add --apply --backup <folder>)')
        return
    if len(keep) == 0 and not a.no_keep_oxygen: sys.exit('no oxygen machine found: refusing to drop the whole Moon')

    bdir = os.path.join(a.backup, a.dim)
    os.makedirs(os.path.join(bdir, 'region'), exist_ok=True)
    os.makedirs(os.path.join(bdir, 'data'), exist_ok=True)
    for path, _, _, _ in edit_files: shutil.copy2(path, os.path.join(bdir, 'region'))
    for path in drop_files: shutil.move(path, os.path.join(bdir, 'region'))
    for path in extra: shutil.move(path, os.path.join(bdir, 'data'))
    for path, data, cs, mine in edit_files:
        b = bytearray(data)
        keep_i = {i for i, _, _, _ in mine}
        for i, _, _, _ in cs:
            if i in keep_i: continue
            b[i * 4:i * 4 + 4] = b'\0\0\0\0'          # location
            b[4096 + i * 4:4096 + i * 4 + 4] = b'\0\0\0\0'  # timestamp
        tmp = path + '.prune'
        with open(tmp, 'wb') as f: f.write(b)
        os.replace(tmp, path)
    # Check: the kept chunks read back byte for byte, nothing else is left.
    left, bad = 0, []
    for path, rx, rz in regions(dim):
        for _, cx, cz, payload in chunks_of(open(path, 'rb').read(), rx, rz):
            left += 1
            if kept_hashes.get((cx, cz)) != hashlib.sha256(payload).hexdigest(): bad.append((cx, cz))
    print('applied: %d chunks left, %d kept unchanged, %d wrong %s; backup in %s' % (
        left, len(kept_hashes) - len([b for b in bad if b in kept_hashes]), len(bad), bad, a.backup))
    with open(os.path.join(a.backup, 'kept-chunks.txt'), 'w') as f:
        for k, h in sorted(kept_hashes.items()): f.write('%d %d %s\n' % (k[0], k[1], h))
    if bad or left != len(kept_hashes): sys.exit('CHECK FAILED')


if __name__ == '__main__':
    main()
