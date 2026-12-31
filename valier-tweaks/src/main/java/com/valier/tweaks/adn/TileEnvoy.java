package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.pipe.TeamScope;

/**
 * An Arcane Envoy: it knows recipes and hands their ingredients to the machines against it, and to those an Astral Thread ties
 * to it, however far. It fetches what they make; a machine may also put its products into it. It does nothing while nothing
 * is being crafted.
 */
public class TileEnvoy extends TileDoor {

    public static final int RITES = 90, FAR = 16;

    /** A machine tied to it, and the side it was tied at. */
    static final class Far {

        final AdnNet.Place at;
        final int side;

        Far(AdnNet.Place at, int side) {
            this.at = at;
            this.side = side;
        }
    }

    final List<Rite> rites = new ArrayList<>();
    final List<Far> far = new ArrayList<>();
    /** Moves with every change to its recipes. */
    int version;
    private AdnNet taught;
    /** What each machine was given last: another recipe's things wait until that is used up. */
    private final Map<Object, Rite> last = new WeakHashMap<>();
    /** What stays in machines (moulds, lenses), and everything its recipes make. */
    private Set<AdnKey> stay = new HashSet<>(), made = new HashSet<>();
    /** Handed out, but it did not go in yet. */
    final Map<AdnKey, Long> over = new java.util.HashMap<>();
    private List<Port> ports;
    private long portsAt = -1, fetchAt, lastSeen;
    private int pause = 5;

    @Override
    public int kind() {
        return BlockAdn.ENVOY;
    }

    @Override
    AdnNet net() {
        AdnNet n = network();
        return n != null && n.on() ? n : null;
    }

    // ---- recipes -----------------------------------------------------------------------------------------------------------

    /** Its recipes are known to that network now (null: to none). */
    void teach(AdnNet n) {
        if (taught == n) return;
        if (taught != null) for (Rite r : rites) taught.forget(this, r);
        taught = n;
        if (n == null) return;
        for (Rite r : rites) n.learn(this, r);
        if (n.jobs.isEmpty() && over.isEmpty()) return;
        lastSeen = AdnNets.now(); // machines went on while it was away
        AdnNets.FETCHING.add(this);
    }

    /** Null when done, else why not. */
    String add(Rite r) {
        if (r == null) return "That can't be made by a machine.";
        if (rites.contains(r)) return "It knows this recipe already.";
        if (rites.size() >= RITES) return "It knows " + RITES + " recipes: no room for more.";
        rites.add(r);
        if (taught != null) taught.learn(this, r);
        known();
        return null;
    }

    /** Turns taking other things of the same ore on or off; what to tell the player. */
    String any(int i) {
        if (i < 0 || i >= rites.size()) return null;
        Rite r = rites.get(i), to = r.any(!r.any);
        if (r.ores == null) return "Nothing can stand in for its ingredients.";
        if (taught != null) taught.forget(this, r);
        rites.set(i, to);
        if (taught != null) taught.learn(this, to);
        known();
        return to.any ? "Takes others of the same kind too." : "Takes only what is listed.";
    }

    void remove(int i) {
        if (i < 0 || i >= rites.size()) return;
        Rite r = rites.remove(i);
        if (taught != null) taught.forget(this, r);
        known();
    }

    private void known() {
        version++;
        Set<AdnKey> s = new HashSet<>(), m = new HashSet<>();
        for (Rite r : rites) {
            if (r.grid == null) for (AdnKey k : r.tools) s.add(k);
            for (AdnKey k : r.out) m.add(k);
        }
        stay = s;
        made = m;
        saveSoon();
    }

    // ---- machines ----------------------------------------------------------------------------------------------------------

    /** Ties a machine to it, or lets it go; what to tell the player. */
    String tie(AdnNet.Place at, int side) {
        for (Far f : far) if (f.at.equals(at)) {
            far.remove(f);
            portsAt = -1;
            saveSoon();
            return "Let go of the machine at " + at + ".";
        }
        if (far.size() >= FAR) return "This Envoy has " + FAR + " machines tied to it: no more.";
        Port p = port(at, side);
        if (p == null) return "There is no machine there it could hand things to.";
        far.add(new Far(at, side));
        portsAt = -1;
        saveSoon();
        return p.name + " is tied to the Envoy at " + AdnNets.place(this) + ".";
    }

    private Port port(AdnNet.Place at, int side) {
        World w = DimensionManager.getWorld(at.dim);
        return w == null || !TeamScope.mayUse(owner, w, at.x, at.z) ? null : Port.at(w, at.x, at.y, at.z, ForgeDirection.getOrientation(side));
    }

    /** The machines it reaches now; looked for once a tick at most. */
    List<Port> ports() {
        long now = AdnNets.now();
        if (ports != null && portsAt == now) return ports;
        List<Port> out = new ArrayList<>();
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (!TeamScope.mayUse(owner, worldObj, xCoord + d.offsetX, zCoord + d.offsetZ)) continue;
            Port p = Port.at(worldObj, xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ, d.getOpposite());
            add(out, p, true);
        }
        for (Far f : far) add(out, port(f.at, f.side), false);
        portsAt = now;
        return ports = out;
    }

    /** One machine counts once, by however many of its blocks it is touched. */
    private static void add(List<Port> to, Port p, boolean near) {
        if (p == null) return;
        for (Port o : to) if (o.self == p.self) return;
        if (near && GREG) for (Port o : to) if (GregPort.join(o, p)) return;
        to.add(p);
    }

    private static final boolean GREG = cpw.mods.fml.common.Loader.isModLoaded("gregtech");

    int reach() {
        return ports().size();
    }

    /** Hands out up to {@code most} crafts, at most {@code share} to a machine; returns how many. */
    long push(Rite r, long share, long most, String[] why) {
        long pushed = 0;
        List<Port> at = ports();
        if (at.isEmpty()) why[0] = "no machine at its Envoy";
        if (!over.isEmpty()) {
            why[0] = "its Envoy still has " + over.keySet()
                .iterator()
                .next()
                .title() + " to hand over";
            return 0;
        }
        for (Port p : at) {
            if (pushed >= most) break;
            Rite was = last.get(p.self);
            boolean clear = p.clear(stay);
            if (!clear && !(was == null ? p.only(r, stay) : was.equals(r))) {
                why[0] = p.name + " is still busy with another recipe";
                continue;
            }
            long k = p.put(r, Math.min(share, most - pushed));
            for (Object[] o : p.over) over.merge((AdnKey) o[0], (Long) o[1], Long::sum);
            p.over.clear();
            if (k <= 0) {
                why[0] = clear ? "the ingredients don't fit into " + p.name : p.name + " is full";
                continue;
            }
            last.put(p.self, r);
            pushed += k;
        }
        if (pushed > 0) {
            saveSoon();
            fetchAt = Math.min(fetchAt, AdnNets.now() + 5);
            pause = 5;
            lastSeen = AdnNets.now();
            AdnNets.FETCHING.add(this);
        }
        return pushed;
    }

    /** Fetches what its machines made: five times a second while something comes, else once a second; false when it is done. */
    boolean fetch(long now) {
        if (now < fetchAt) return true;
        AdnNet n = isInvalid() || worldObj == null ? null : net();
        if (n == null) return false;
        boolean any = false, working = false;
        for (AdnKey k : over.keySet()
            .toArray(new AdnKey[0])) {
            long left = over.remove(k);
            boolean waits = false;
            for (Port p : ports()) {
                Rite was = last.get(p.self);
                if (left <= 0 || was == null || !was.takes(k)) continue;
                left = p.more(k, left);
                waits = true;
            }
            if (!waits && left > 0) left -= n.insert(k, left, false); // that machine is gone
            if (left > 0) over.put(k, left);
        }
        for (Port p : ports()) {
            any |= p.fetch(n, made);
            working |= p.working();
        }
        if (any) {
            lastSeen = now;
            pause = 5;
        } else pause = Math.min(20, pause + 5);
        fetchAt = now + pause;
        if (any || working || !over.isEmpty() || now - lastSeen < 400) return true;
        for (AdnKey k : made) if (n.due.containsKey(k)) return true;
        return false;
    }

    // ---- its tank side: only inward --------------------------------------------------------------------------------------------

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack want, boolean really) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int most, boolean really) {
        return null;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { new FluidTankInfo(null, Integer.MAX_VALUE) };
    }

    // ---- life --------------------------------------------------------------------------------------------------------------

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (!server()) return;
        teach(null);
        AdnNets.FETCHING.remove(this);
        AdnNets.HERE.remove(this);
    }

    /** Its recipes, as its item carries them. */
    NBTTagList recipes() {
        NBTTagList l = new NBTTagList();
        for (Rite r : rites) l.appendTag(r.write());
        return l;
    }

    void recipes(NBTTagList l) {
        AdnNet n = taught;
        teach(null);
        rites.clear();
        for (int i = 0; i < l.tagCount() && rites.size() < RITES; i++) {
            Rite r = Rite.read(l.getCompoundTagAt(i));
            if (r != null && !rites.contains(r)) rites.add(r);
        }
        known();
        teach(n);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setTag("Rites", recipes());
        NBTTagList l = new NBTTagList();
        for (Far f : far) {
            NBTTagCompound k = new NBTTagCompound();
            k.setIntArray("At", new int[] { f.at.dim, f.at.x, f.at.y, f.at.z, f.side });
            l.appendTag(k);
        }
        t.setTag("Far", l);
        l = new NBTTagList();
        for (Map.Entry<AdnKey, Long> e : over.entrySet()) l.appendTag(e.getKey()
            .write(e.getValue()));
        if (l.tagCount() > 0) t.setTag("Over", l);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        recipes(t.getTagList("Rites", 10));
        far.clear();
        NBTTagList l = t.getTagList("Far", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            int[] a = l.getCompoundTagAt(i)
                .getIntArray("At");
            if (a.length == 5) far.add(new Far(new AdnNet.Place(a[0], a[1], a[2], a[3]), a[4]));
        }
        over.clear();
        l = t.getTagList("Over", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            AdnKey k = AdnKey.read(l.getCompoundTagAt(i));
            if (k != null) over.put(k, l.getCompoundTagAt(i)
                .getLong("N"));
        }
    }
}
