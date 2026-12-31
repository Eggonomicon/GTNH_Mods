package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

import cpw.mods.fml.common.Loader;

/** An Arcane Envoy's menu: the recipes it knows, and the machines it reaches. Recipes come from NEI's "+" or an AE2 pattern. */
public class EnvoyMenu extends Container implements ValierMenu {

    /** Recipe a is forgotten. */
    public static final int FORGET = 58;
    /** The AE2 pattern in the hand is read (it stays in the hand). */
    public static final int READ = 59;
    /** Recipe a takes others of its ores too, or no longer. */
    public static final int ANY = 60;

    final TileEnvoy tile;
    final World world;
    final EntityPlayer player;
    public final int x, y, z;
    /** Player's computer: its network and machines; and its recipes, which come by themselves when they change. */
    public NBTTagCompound state = new NBTTagCompound();
    public NBTTagList rites = new NBTTagList();
    /** Which of its lists that is. */
    public int shown;
    private String lastState, said = "";
    private int version = -1, ticks, saidAt;

    EnvoyMenu(TileEnvoy tile, EntityPlayer p, World world, int x, int y, int z) {
        this.tile = tile;
        this.world = world;
        player = p;
        this.x = x;
        this.y = y;
        this.z = z;
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(p.inventory, 9 + i, 8 + i % 9 * 18, 152 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(p.inventory, i, 8 + i * 18, 210));
    }

    private boolean server() {
        return tile != null && !world.isRemote;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + .5, y + .5, z + .5) > 64) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !canInteractWith(p) || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (action == GlassMenu.NAME) tile.rename(text);
        else if (action == FORGET) {
            if (b == tile.version) tile.remove(a); // else the list has moved since
        }
        else if (action == ANY) {
            if (b == tile.version) say(tile.any(a));
        }
        else if (action == READ) {
            ItemStack held = p.inventory.getItemStack();
            if (!Loader.isModLoaded("appliedenergistics2") || !AePattern.is(held)) return;
            Rite r = null;
            try {
                r = AePattern.read(held, world);
            } catch (RuntimeException e) {
                ValierTweaks.LOG.warn("An AE2 pattern could not be read", e);
            }
            say(r == null ? "This pattern can't be read." : tile.add(r));
        } else return;
        now();
    }

    private void say(String s) {
        said = s == null ? "" : s;
        saidAt = ticks;
    }

    private void now() {
        ticks = (ticks / 10 + 1) * 10;
        if (said.length() > 0) saidAt = ticks;
        detectAndSendChanges();
    }

    /** For the screen: what one line of a recipe is (an ItemStack, a FluidStack, an aspect's tag), and its name. */
    public static Object thing(NBTTagCompound t) {
        AdnKey k = AdnKey.read(t);
        return k == null ? null : k.one();
    }

    public static String title(NBTTagCompound t) {
        AdnKey k = AdnKey.read(t);
        return k == null ? "?" : k.title();
    }

    public static boolean pattern(ItemStack s) {
        return Loader.isModLoaded("appliedenergistics2") && AePattern.is(s);
    }

    // ---- a recipe from NEI -----------------------------------------------------------------------------------------------------

    /** GregTech's programmed circuit's number, or 0. */
    static int circuit(ItemStack s) {
        return s != null && Loader.isModLoaded("gregtech") && Gt.circuit(s) ? s.getItemDamage() : 0;
    }

    private static final class Gt {

        static boolean circuit(ItemStack s) {
            return gregtech.api.util.GTUtility.isAnyIntegratedCircuit(s);
        }
    }

    /** Of the things a slot takes: what the network has most of, else what it can make, else the first. */
    AdnKey pick(List<AdnKey> alts) {
        AdnNet n = tile.net();
        AdnKey first = null, best = null, made = null;
        long most = 0;
        for (AdnKey k : alts) {
            if (k.kind == AdnKey.ITEM && k.damage == Short.MAX_VALUE) k = new AdnKey(k.item, 0, k.tag);
            if (first == null) first = k;
            long have = n == null ? 0 : n.amount(k);
            if (have > most) {
                most = have;
                best = k;
            }
            if (made == null && n != null && n.makers.containsKey(k)) made = k;
        }
        return best != null ? best : made != null ? made : first;
    }

    static List<AdnKey> alts(NBTTagCompound in) {
        NBTTagList l = in.getTagList("Alts", 10);
        List<AdnKey> out = new ArrayList<>();
        for (int i = 0; i < l.tagCount() && i < AdnMessage.Write.EACH; i++) {
            AdnKey k = AdnKey.read(l.getCompoundTagAt(i));
            if (k != null) out.add(k);
        }
        return out;
    }

    /** For the dev client's pictures. */
    public static void teach(net.minecraft.tileentity.TileEntity envoy, EntityPlayer p, NBTTagCompound t) {
        TileEnvoy e = (TileEnvoy) envoy;
        e.add(new EnvoyMenu(e, p, e.getWorldObj(), e.xCoord, e.yCoord, e.zCoord).rite(t));
    }

    void write(EntityPlayer p, NBTTagCompound t) {
        if (!server() || !canInteractWith(p) || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (t.getBoolean("Arcane") || t.getBoolean("Infusion")) {
            Object o = com.valier.tweaks.pipe.EssentiaMover.TC ? Arcana.read(t, this) : "Thaumcraft is not here.";
            say(o instanceof Rite ? tile.add((Rite) o) : (String) o);
        } else say(tile.add(rite(t)));
        now();
    }

    /** The recipe a player's computer sent. What it claims to make is only what is waited for: nothing comes of a false one. */
    Rite rite(NBTTagCompound t) {
        NBTTagList in = t.getTagList("In", 10), out = t.getTagList("Out", 10);
        if (in.tagCount() > Rite.MOST * 2 || out.tagCount() > Rite.MOST) return null;
        Map<AdnKey, String> ores = new java.util.HashMap<>();
        if (t.getBoolean("Table")) {
            ItemStack[] grid = new ItemStack[9];
            for (int i = 0; i < 9 && i < in.tagCount(); i++) {
                List<AdnKey> alts = alts(in.getCompoundTagAt(i));
                AdnKey k = pick(alts);
                if (k == null || k.kind != AdnKey.ITEM) continue;
                grid[i] = k.stack(1);
                String ore = Rite.ore(k, alts);
                if (ore != null) ores.put(k, ore);
            }
            Rite r = Rite.table(grid, world);
            return r == null ? null : r.ores(ores);
        }
        Map<AdnKey, Long> ins = new LinkedHashMap<>(), outs = new LinkedHashMap<>();
        List<AdnKey> keep = new ArrayList<>();
        int circuit = 0;
        for (int i = 0; i < in.tagCount(); i++) {
            List<AdnKey> alts = alts(in.getCompoundTagAt(i));
            AdnKey k = pick(alts);
            long n = Math.min(1 << 30, in.getCompoundTagAt(i)
                .getLong("N"));
            if (k == null) continue;
            int c = k.kind == AdnKey.ITEM ? circuit(k.stack(1)) : 0;
            if (c > 0) circuit = c;
            else if (n <= 0) keep.add(k);
            else {
                ins.merge(k, n, Long::sum);
                String ore = Rite.ore(k, alts);
                if (ore != null) ores.put(k, ore);
            }
        }
        for (int i = 0; i < out.tagCount(); i++) {
            AdnKey k = AdnKey.read(out.getCompoundTagAt(i));
            if (k != null) outs.merge(k, Math.min(1 << 30, out.getCompoundTagAt(i)
                .getLong("N")), Long::sum);
        }
        Rite r = Rite.machine(ins, outs, circuit, keep);
        return r == null ? null : r.ores(ores);
    }

    // ---- what the player sees ----------------------------------------------------------------------------------------------------

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server() || ticks++ % 10 != 0) return;
        NBTTagCompound t = new NBTTagCompound();
        AdnNet n = tile.network();
        t.setString("Net", tile.net);
        t.setBoolean("On", n != null && n.on());
        NBTTagList l = new NBTTagList();
        int near = 0;
        for (Port p : tile.ports()) if (near++ < 24) l.appendTag(new net.minecraft.nbt.NBTTagString(p.name));
        t.setTag("Machines", l);
        t.setInteger("Far", tile.far.size());
        if (ticks - saidAt < 80 && !said.isEmpty()) t.setString("Said", said);
        String s = t.toString();
        boolean news = version != tile.version;
        if (!news && s.equals(lastState)) return;
        lastState = s;
        if (news) {
            version = tile.version;
            t.setTag("Rites", tile.recipes());
            t.setInteger("V", version);
        }
        for (Object o : crafters) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).playerNetServerHandler != null) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastState = null;
        version = -1;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        if (t.hasKey("Rites")) {
            rites = t.getTagList("Rites", 10);
            shown = t.getInteger("V");
        }
        state = t;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        return null;
    }
}
