package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import crazypants.enderio.EnderIO;
import crazypants.enderio.ModObject;
import crazypants.enderio.machine.IMachineRecipe;
import crazypants.enderio.machine.MachineRecipeInput;
import crazypants.enderio.machine.MachineRecipeRegistry;
import crazypants.enderio.machine.soul.ISoulBinderRecipe;
import crazypants.enderio.xp.XpUtil;

/**
 * 2.27.0, two that ask EnderIO's own recipes what comes out. The Arcane Soul Vessel is its Soul Binder, on half the
 * experience; the Arcane Veil Painter is its Painter: what to paint in its first eight slots, what it shall look like in the
 * last, where it stays.
 */
final class SoulWork extends SoloWork {

    static final int PAINT = TileRecipeMachine.IN - 1;
    private final boolean souls;

    SoulWork(boolean souls) {
        this.souls = souls;
    }

    private List<IMachineRecipe> recipes() {
        List<IMachineRecipe> l = new ArrayList<>();
        for (Object o : MachineRecipeRegistry.instance.getRecipesForMachine((souls ? ModObject.blockSoulBinder : ModObject.blockPainter).unlocalisedName).values()) l.add((IMachineRecipe) o);
        return l;
    }

    private boolean fits(int place, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (souls && place == 1 && com.valier.tweaks.SoulVials.isSpawner(s)) return true; // 2.28.0
        MachineRecipeInput in = MachineRecipeInput.create(place, one(s));
        for (IMachineRecipe r : recipes()) if (r.isValidInput(in)) return true;
        return false;
    }

    private static ItemStack one(ItemStack s) {
        ItemStack q = s.copy();
        q.stackSize = 1;
        return q;
    }

    /** Which slot takes what: the Painter's last holds the look. */
    static boolean slot(TileSoloMachine m, int slot, ItemStack s) {
        SoloWork w = SoloWork.of(m.kind());
        return w instanceof SoulWork && ((SoulWork) w).fits(slot == PAINT ? 1 : 0, s);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return fits(0, s) || fits(1, s);
    }

    @Override
    boolean takes(Fluid f) {
        return souls && f != null && f == EnderIO.fluidXpJuice;
    }

    static int experience(ISoulBinderRecipe r) {
        return (XpUtil.experienceToLiquid(r.getExperienceRequired()) + 1) / 2;
    }

    @Override
    String note(TileSoloMachine m) {
        if (!souls) return m.slots[PAINT] == null ? "What it shall look like goes in the last slot" : "Up to 64 at once";
        return m.why == TileSoloMachine.LACKS ? "A filled soul vial, what it goes into (a loot spawner too), and liquid experience" : "Half the experience";
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        return souls ? bind(m) : paint(m);
    }

    private TileRecipeMachine.Job paint(TileSoloMachine m) {
        ItemStack look = m.slots[PAINT];
        boolean some = false;
        for (int i = 0; i < PAINT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            some = true;
            if (look == null) break;
            MachineRecipeInput[] in = { MachineRecipeInput.create(0, one(s)), MachineRecipeInput.create(1, one(look)) };
            for (IMachineRecipe r : recipes()) if (r.isRecipe(in)) {
                List<ItemStack> out = new ArrayList<>();
                for (IMachineRecipe.ResultStack q : r.getCompletedResult(1, in)) if (q.item != null) out.add(q.item);
                if (out.isEmpty()) continue;
                double eu = r.getEnergyRequired(in) / 4.0 * BookWork.CHEAP;
                int p = lanes(m, out, eu, Math.min(BookWork.LANES, s.stackSize));
                if (p < 1) {
                    m.why = TileRecipeMachine.FULL;
                    return null;
                }
                s.stackSize -= p;
                return job(m, out, p, eu);
            }
        }
        m.why = some ? TileSoloMachine.LACKS : 0;
        return null;
    }

    private TileRecipeMachine.Job bind(TileSoloMachine m) {
        boolean some = false;
        List<IMachineRecipe> all = null;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack vial = m.slots[i];
            if (vial == null) continue;
            some = true;
            if (!EnderIO.itemSoulVessel.containsSoul(vial)) continue;
            if (all == null) all = recipes();
            String mob = EnderIO.itemSoulVessel.getMobTypeFromStack(vial);
            for (int k = 0; k < TileRecipeMachine.IN; k++) if (com.valier.tweaks.SoulVials.isSpawner(m.slots[k])) { // 2.28.0
                ItemStack made = com.valier.tweaks.SoulVials.reset(m.slots[k], vial);
                if (made == null) continue;
                List<ItemStack> out = new ArrayList<>(java.util.Arrays.asList(made, com.valier.tweaks.SoulVials.empty(1)));
                if (!m.fits(out.toArray(new ItemStack[0]), null, 1)) {
                    m.why = TileRecipeMachine.FULL;
                    return null;
                }
                m.slots[k].stackSize--;
                m.slots[i].stackSize--;
                return job(m, out, 1, RESET, false);
            }
            for (int k = 0; k < TileRecipeMachine.IN; k++) if (m.slots[k] != null && !EnderIO.itemSoulVessel.containsSoul(m.slots[k])) {
                MachineRecipeInput[] in = { MachineRecipeInput.create(0, one(vial)), MachineRecipeInput.create(1, one(m.slots[k])) };
                for (IMachineRecipe r : all) if (r instanceof ISoulBinderRecipe && r.isRecipe(in)) {
                    int xp = experience((ISoulBinderRecipe) r), vials = 0;
                    for (int v = 0; v < TileRecipeMachine.IN; v++) if (same(m.slots[v], mob)) vials += m.slots[v].stackSize;
                    long has = xp <= 0 ? BookWork.LANES : BookWork.pours(m, new FluidStack(EnderIO.fluidXpJuice, 1)) / xp;
                    if (has < 1) continue;
                    List<ItemStack> out = new ArrayList<>();
                    for (IMachineRecipe.ResultStack q : r.getCompletedResult(1, in)) if (q.item != null) out.add(0, q.item); // what it made first, then the empty vial
                    if (out.isEmpty()) continue;
                    double eu = r.getEnergyRequired(in) / 4.0 * BookWork.CHEAP;
                    int p = lanes(m, out, eu, (int) Math.min(Math.min(BookWork.LANES, has), Math.min(vials, m.slots[k].stackSize)));
                    if (p < 1) {
                        m.why = TileRecipeMachine.FULL;
                        return null;
                    }
                    m.slots[k].stackSize -= p;
                    int left = p;
                    for (int v = 0; v < TileRecipeMachine.IN && left > 0; v++) if (same(m.slots[v], mob)) {
                        int go = Math.min(left, m.slots[v].stackSize);
                        m.slots[v].stackSize -= go;
                        left -= go;
                    }
                    long drink = (long) xp * p;
                    for (FluidStack f : m.fluidIn) if (f != null && f.getFluid() == EnderIO.fluidXpJuice && drink > 0) {
                        int go = (int) Math.min(drink, f.amount);
                        f.amount -= go;
                        drink -= go;
                    }
                    return job(m, out, p, eu);
                }
            }
        }
        m.why = some ? TileSoloMachine.LACKS : 0;
        return null;
    }

    private static boolean same(ItemStack s, String mob) {
        return s != null && EnderIO.itemSoulVessel.containsSoul(s) && mob.equals(EnderIO.itemSoulVessel.getMobTypeFromStack(s));
    }

    private static int lanes(TileSoloMachine m, List<ItemStack> out, double eu, int p) {
        p = (int) Math.max(1, Math.min(p, BookWork.LONG * m.amps() * (double) m.volts() / Math.max(1, eu)));
        ItemStack[] all = out.toArray(new ItemStack[0]);
        while (p > 0 && !m.fits(all, null, p)) p = p * 3 / 4;
        return p;
    }

    private static TileRecipeMachine.Job job(TileSoloMachine m, List<ItemStack> out, int p, double eu) {
        return job(m, out, p, eu, true);
    }

    /** What a loot spawner's new soul takes, in EU: a second on MV. No experience. */
    static final double RESET = 2560;

    private static TileRecipeMachine.Job job(TileSoloMachine m, List<ItemStack> out, int p, double eu, boolean more) {
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        // On magic, now and then once more; never a second loot spawner, with all that was put into it: a vial
        out.add(out.get(more ? 0 : out.size() - 1).copy());
        j.out = out.toArray(new ItemStack[0]);
        j.chance = new int[j.out.length];
        java.util.Arrays.fill(j.chance, 0, j.chance.length - 1, 10_000);
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = p;
        j.total = Math.max(2, Math.ceil(eu * p / (m.amps() * (double) m.volts())));
        j.power = eu * p / j.total;
        j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
        tidy(m);
        m.why = 0;
        m.changed = true;
        return j;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        double b = j.done <= 0 ? 1 : j.bonus / j.done;
        j.chance[j.chance.length - 1] = b <= 1 ? 0 : (int) Math.round(500 * (b - 1) / b);
    }

    @Override
    String[] pages() {
        return souls ? new String[] { "EnderIOSoulBinder" } : new String[0]; // the Painter has no page in NEI
    }
}
