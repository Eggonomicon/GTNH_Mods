"""Offline Moon pruner (Valier Tweaks 2.6.0): the whole Moon generates again, with the Moon biomes, when players
reach it; the player-built parts of the oxygen-machine chunks are put back on the new terrain.

Run only with the server STOPPED, after a backup, with Python 3:

    python -I moon_prune.py --world C:/path/World                 # dry run: says what it would do
    python -I moon_prune.py --world C:/path/World --apply --backup C:/path/moon-backup

Every chunk holding an oxygen machine is recorded whole into DIM28/valier-moon-merge/ (c.<x>.<z>.nbt). Then every
Moon chunk is dropped: region files are moved to the backup. On its next start with moonBiomes=true, Valier Tweaks
2.6.0 makes those chunks with the new terrain and puts their player-placed blocks, tile entities and entities back
(MoonMerge), once, and writes DIM28/valier-moon-merge-report.txt. --merge x,z (repeatable) records a chunk without an
oxygen machine the same way (for a build that crosses into it). --keep x,z (repeatable) keeps a chunk whole
instead. The Moon's village starts (data/MoonVillage.dat) and village records (data/villages.dat) go to the backup
too: they hold the old ground heights and would rebuild villages at them. Copying the backup's DIM28 back over the
world (and deleting valier-moon-merge) undoes it all.

2.9.0: --dim DIM29 does the same for Mars (Mars has no oxygen machines on Valier: name the chunks with --merge). Old
Mars' own blocks (its rock, cave sludge and vines, sand, dungeon pieces, AE2 meteorites) count as natural there.
"""
import argparse, gzip, hashlib, io, os, shutil, struct, sys, zlib

# Tile entity ids of oxygen machines: Galacticraft (core and Mars), GalaxySpace, Amun-Ra, GTNH; and any whose id has
# "oxygen" in it.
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


NATURAL = ('GalacticraftCore:tile.moonBlock', 'minecraft:bedrock', 'GalacticraftCore:tile.fallenMeteor', 'minecraft:mob_spawner',
           'minecraft:web', 'minecraft:lava', 'minecraft:flowing_lava', 'Thaumcraft:blockAiry')
# 2.9.0: old Mars' own (--dim DIM29): its rock, cave sludge and vines, sand, the dungeon's torches, glowstone, eggs and
# chest, fire, and AE2 meteorites. MoonMerge's Mars site (PlanetMerge) counts the same blocks as natural.
NATURAL_MARS = ('GalacticraftMars:tile.mars', 'GalacticraftMars:tile.sludge', 'GalacticraftMars:tile.cavernVines',
                'GalacticraftMars:tile.slimelingEgg', 'GalacticraftMars:tile.creeperEgg', 'GalacticraftMars:tile.treasureT2',
                'GalacticraftCore:tile.unlitTorch', 'minecraft:sand', 'minecraft:glowstone', 'minecraft:fire',
                'appliedenergistics2:tile.BlockSkyStone', 'appliedenergistics2:tile.BlockSkyChest')


def block_names(world):
    with open(os.path.join(world, 'level.dat'), 'rb') as f: raw = gzip.decompress(f.read())
    f = io.BytesIO(raw); f.read(1); n = struct.unpack('>H', f.read(2))[0]; f.read(n)
    ld = rd(f, 10)
    return {e['V']: e['K'][1:] for e in ld['FML']['ItemData'] if e['K'].startswith('\x01')}


def player_looking(lvl, names, natural=NATURAL):
    """(x, y, z) world positions of blocks that are not natural there (for the edge report)."""
    out = []
    cx, cz = lvl['xPos'], lvl['zPos']
    for s in lvl.get('Sections') or []:
        b, add, add2 = s['Blocks'], s.get('Add'), s.get('Add2', s.get('BlocksB2Hi'))
        for j in range(4096):
            v = b[j]
            if add: v |= ((add[j >> 1] >> ((j & 1) * 4)) & 15) << 8
            if add2: v |= ((add2[j >> 1] >> ((j & 1) * 4)) & 15) << 12
            if not v: continue
            n = names.get(v, '?')
            if n in natural or n.startswith('gregtech:gt.blockores'): continue
            out.append((cx * 16 + (j & 15), s['Y'] * 16 + (j >> 8), cz * 16 + ((j >> 4) & 15), n))
    return out


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    ap.add_argument('--world', required=True)
    ap.add_argument('--dim', default='DIM28')
    ap.add_argument('--keep', action='append', default=[], help='x,z: a chunk to keep whole (not regenerated)')
    ap.add_argument('--merge', action='append', default=[], help='x,z: a chunk to record for the merge as well (repeatable)')
    ap.add_argument('--apply', action='store_true', help='change the world (default: dry run)')
    ap.add_argument('--backup', help='folder for everything changed or removed (needed with --apply)')
    a = ap.parse_args()
    dim = os.path.join(a.world, a.dim)
    merge_dir = os.path.join(dim, 'valier-moon-merge')
    if not os.path.isdir(os.path.join(dim, 'region')): sys.exit('no region folder in ' + dim)
    if a.apply and not a.backup: sys.exit('--apply needs --backup')
    if a.apply and server_running(a.world): sys.exit('the world is locked: stop the server first')
    if os.path.isdir(merge_dir): sys.exit(merge_dir + ' is still waiting from an earlier run: start the server once first')
    names = block_names(a.world)
    natural = NATURAL + NATURAL_MARS if a.dim == 'DIM29' else NATURAL

    keep = {tuple(int(v) for v in k.split(',')) for k in a.keep}
    oxygen = {}  # (cx, cz) -> [(id, x, y, z)]
    payloads, total = {}, 0
    files = []
    for path, rx, rz in regions(dim):
        data = open(path, 'rb').read()
        cs = list(chunks_of(data, rx, rz))
        total += len(cs)
        files.append((path, data, cs))
        for i, cx, cz, payload in cs:
            payloads[(cx, cz)] = payload
            for t in chunk_nbt(payload)['Level'].get('TileEntities') or []:
                tid = t.get('id', '')
                if tid in OXYGEN_IDS or 'oxygen' in tid.lower():
                    oxygen.setdefault((cx, cz), []).append((tid, t.get('x'), t.get('y'), t.get('z')))
    oxygen = {k: v for k, v in oxygen.items() if k not in keep}
    for k in a.merge:
        c = tuple(int(v) for v in k.split(','))
        if c in keep: sys.exit('%d,%d is both --keep and --merge' % c)
        if c not in payloads: sys.exit('--merge %d,%d: that chunk was never generated' % c)
        oxygen.setdefault(c, [('asked for with --merge', '', '', '')])
    print('%s: %d region files, %d chunks' % (dim, len(files), total))
    for (cx, cz), ms in sorted(oxygen.items()):
        print('  merge chunk %d,%d (blocks x %d..%d, z %d..%d): %s' % (cx, cz, cx * 16, cx * 16 + 15, cz * 16, cz * 16 + 15,
              ', '.join(m[0] if m[1] == '' else '%s at %s %s %s' % m for m in ms)))
        # builds that cross the chunk's edge: non-natural blocks in the 8 chunks round it, within 4 blocks of it
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                n = (cx + dx, cz + dz)
                if n == (cx, cz) or n not in payloads or n in oxygen or n in keep: continue
                near = [p for p in player_looking(chunk_nbt(payloads[n])['Level'], names, natural)
                        if cx * 16 - 4 <= p[0] <= cx * 16 + 19 and cz * 16 - 4 <= p[2] <= cz * 16 + 19]
                if not near: continue
                kinds = {}
                for p in near: kinds[p[3]] = kinds.get(p[3], 0) + 1
                print('    NOTE: %d non-natural blocks next to it in chunk %d,%d (x %d..%d, y %d..%d, z %d..%d): %s; they regenerate'
                      % (len(near), n[0], n[1], min(p[0] for p in near), max(p[0] for p in near), min(p[1] for p in near),
                         max(p[1] for p in near), min(p[2] for p in near), max(p[2] for p in near), kinds))
                if len(near) <= 20: print('      at ' + ', '.join('%d %d %d' % p[:3] for p in near))
    for k in sorted(keep): print('  keep chunk %d,%d whole%s' % (k[0], k[1], '' if k in payloads else ' (not generated: nothing to keep)'))
    kept = {k for k in keep if k in payloads}
    extra = [os.path.join(dim, 'data', n) for n in ('MoonVillage.dat', 'villages.dat') if os.path.exists(os.path.join(dim, 'data', n))]
    print('would record %d chunks for the merge, keep %d whole, drop %d; move %s' % (
        len(oxygen), len(kept), total - len(kept), [os.path.basename(p) for p in extra]))
    if not oxygen: print('  NOTE: no oxygen machine found: nothing will be merged')
    if not a.apply:
        print('dry run: nothing changed (add --apply --backup <folder>)')
        return

    bdir = os.path.join(a.backup, a.dim)
    os.makedirs(os.path.join(bdir, 'region'), exist_ok=True)
    os.makedirs(os.path.join(bdir, 'data'), exist_ok=True)
    os.makedirs(merge_dir)
    recorded = {}
    for (cx, cz) in oxygen:
        payload = payloads[(cx, cz)]
        ln, kind = struct.unpack('>IB', payload[:5])
        raw = zlib.decompress(payload[5:4 + ln]) if kind == 2 else gzip.decompress(payload[5:4 + ln])
        out = os.path.join(merge_dir, 'c.%d.%d.nbt' % (cx, cz))
        with open(out, 'wb') as f: f.write(gzip.compress(raw))
        recorded[(cx, cz)] = hashlib.sha256(raw).hexdigest()
    kept_hashes = {}
    for path, data, cs in files:
        mine = [c for c in cs if (c[1], c[2]) in kept]
        if not mine:
            shutil.move(path, os.path.join(bdir, 'region'))
            continue
        shutil.copy2(path, os.path.join(bdir, 'region'))
        b = bytearray(data)
        keep_i = {i for i, _, _, _ in mine}
        for i, cx, cz, payload in cs:
            if i in keep_i:
                kept_hashes[(cx, cz)] = hashlib.sha256(payload).hexdigest()
                continue
            b[i * 4:i * 4 + 4] = b'\0\0\0\0'          # location
            b[4096 + i * 4:4096 + i * 4 + 4] = b'\0\0\0\0'  # timestamp
        tmp = path + '.prune'
        with open(tmp, 'wb') as f: f.write(b)
        os.replace(tmp, path)
    for path in extra: shutil.move(path, os.path.join(bdir, 'data'))
    # Check: the recordings read back, the kept chunks are byte for byte, nothing else is left.
    bad = []
    for (cx, cz), h in recorded.items():
        with open(os.path.join(merge_dir, 'c.%d.%d.nbt' % (cx, cz)), 'rb') as f:
            if hashlib.sha256(gzip.decompress(f.read())).hexdigest() != h: bad.append(('recording', cx, cz))
    left = 0
    for path, rx, rz in regions(dim):
        for _, cx, cz, payload in chunks_of(open(path, 'rb').read(), rx, rz):
            left += 1
            if kept_hashes.get((cx, cz)) != hashlib.sha256(payload).hexdigest(): bad.append(('chunk', cx, cz))
    with open(os.path.join(a.backup, 'pruned.txt'), 'w') as f:
        for k, h in sorted(recorded.items()): f.write('recorded %d %d %s\n' % (k[0], k[1], h))
        for k, h in sorted(kept_hashes.items()): f.write('kept %d %d %s\n' % (k[0], k[1], h))
    print('applied: %d chunks recorded in %s, %d chunks left (kept whole), %d wrong %s; backup in %s' % (
        len(recorded), merge_dir, left, len(bad), bad, a.backup))
    if bad or left != len(kept_hashes): sys.exit('CHECK FAILED')


if __name__ == '__main__':
    main()
