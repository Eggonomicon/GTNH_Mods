package com.valier.tweaks.machine;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;
import gregtech.GTMod;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.pollution.Pollution;
import gtPlusPlus.core.item.general.ItemAirFilter;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;

/** One immutable worker per kind. No world or stack is shared between controllers. */
final class PowerWork extends SoloWork {
    /** The large turbines: twice the flow GregTech's best speed gives a rotor, and a tenth more out of it. */
    static final double RUSH = 2, GAIN = 1.1;

    private final MachineKind k;
    private final boolean steam, large;
    private final RecipeMap<?> map;
    private final Map<Fluid, Integer> fuels = new HashMap<>();
    /** Hot dusts, and the EU in one. */
    private final Map<ItemStack, Long> dusts = new java.util.LinkedHashMap<>();
    private boolean known;

    PowerWork(MachineKind k) {
        this.k = k;
        steam = k == SoloKind.STEAM_TURBINE || k == GrandKind.TEMPEST;
        large = k instanceof GrandKind;
        map = k == SoloKind.COMBUSTION ? RecipeMaps.dieselFuels : k == SoloKind.SEMIFLUID ? RecipeMaps.semiFluidFuels
            : k == SoloKind.GAS_TURBINE || k == GrandKind.STARFIRE ? RecipeMaps.gasTurbineFuels
            : k == SoloKind.GEOTHERMAL ? RecipeMaps.hotFuels : k == SoloKind.ACID_GENERATOR ? bartworks.API.recipe.BartWorksRecipeMaps.acidGenFuels
            : k == SoloKind.ROCKET_ENGINE ? RecipeMaps.rocketFuels : k == SoloKind.PLASMA_GENERATOR ? RecipeMaps.plasmaFuels : null;
    }

    /** GregTech's list, read when it is first asked for with the game loaded: NEI asks for this machine long before the fuels are there. */
    private Map<Fluid, Integer> fuels() {
        if (known || map == null) return fuels;
        known = Loader.instance()
            .hasReachedState(LoaderState.AVAILABLE);
        fuels.clear();
        dusts.clear();
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mSpecialValue <= 0) continue;
            FluidStack f = LiquidFuels.FuelCell.fluid(r);
            if (f != null && f.getFluid() != null && f.getFluid() != net.minecraftforge.fluids.FluidRegistry.WATER
                && f.getFluid() != TileArcaneBoiler.steam()) fuels.merge(f.getFluid(), r.mSpecialValue, Math::min);
            else if (f == null && k == SoloKind.GEOTHERMAL && r.mInputs.length == 1 && r.mInputs[0] != null && r.mOutputs.length == 0 && r.mInputs[0].stackSize == 1) dusts.put(r.mInputs[0], r.mSpecialValue * 1000L);
        }
        return fuels;
    }

    int fuelCount() {
        return fuels().size();
    }

    /** EU in a mB by GregTech's list, 0: not a fuel here. */
    int value(Fluid f) {
        return fuels().getOrDefault(f, 0);
    }

    /** EU in one hot dust, 0: not a fuel here. */
    long dust(ItemStack s) {
        fuels();
        for (Map.Entry<ItemStack, Long> e : dusts.entrySet()) if (s != null && s.stackSize > 0 && !s.hasTagCompound() && s.isItemEqual(e.getKey())) return e.getValue();
        return 0;
    }

    ItemStack dustSample() {
        fuels();
        return dusts.isEmpty() ? null : dusts.keySet().iterator().next();
    }

    Fluid sample() {
        return steam ? TileArcaneBoiler.steam() : fuels().isEmpty() ? null : fuels().keySet().iterator().next();
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String[] pages() {
        return map == null ? new String[0] : new String[] { map.unlocalizedName };
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && (steam ? f == TileArcaneBoiler.steam() : fuels().containsKey(f));
    }

    static boolean rotor(ItemStack s) {
        return s != null && s.stackSize == 1 && s.getItem() instanceof MetaGeneratedTool
            && s.getItemDamage() >= 170 && s.getItemDamage() <= 179
            && ((MetaGeneratedTool) s.getItem()).getToolStats(s) != null
            && MetaGeneratedTool.getToolMaxDamage(s) > MetaGeneratedTool.getToolDamage(s);
    }

    private static boolean cell(ItemStack s) {
        return s != null && s.stackSize == 1 && s.getItem() instanceof IElectricItem
            && ((IElectricItem) s.getItem()).canProvideEnergy(s) && ((IElectricItem) s.getItem()).getMaxCharge(s) > 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (large) return rotor(s);
        if (k == SoloKind.ACCUMULATOR) return cell(s);
        if (k == SoloKind.GEOTHERMAL) return dust(s) > 0;
        return k == SoloKind.SCRUBBER && s != null && s.getItem() instanceof ItemAirFilter
            && ItemAirFilter.getFilterMaxDamage(s) > 0;
    }

    @Override
    String note(TileSoloMachine m) {
        PowerLedger l = m.ledger;
        if (k == SoloKind.POLLUTION_DETECTOR) return l == null ? "Waiting for sample" : "Air " + l.pollution + "  Signal " + l.signal;
        if (k == SoloKind.SCRUBBER) return l == null ? "Waiting for sample" : "Local pollution: " + l.pollution;
        if (k == SoloKind.TRANSFORMER) return TransformerFlow.note(m);
        if (k == SoloKind.ACCUMULATOR) return "Cell bank / front EU output";
        if (m.tier() < PowerRules.floor(k)) return ItemVoltageCore.NAME[PowerRules.floor(k)] + " core or higher";
        if (large && rotorSlot(m) < 0) return "Needs a GT turbine rotor";
        return steam ? "Steam in, distilled water out" : "Fuel in, EU out the front";
    }

    @Override
    void tick(TileSoloMachine m) {
        if (k == SoloKind.TRANSFORMER) {
            TransformerFlow.tick(m);
            return;
        }
        PowerLedger l = m.ledger();
        l.sent = 0;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        int level = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock));
        if (PowerRules.source(k)) generate(m, l, level);
        else if (PowerRules.link(k)) link(m, l, level);
        else monitor(m, l, level);
    }

    private static void active(TileSoloMachine m, int level) {
        if (level > 0) m.charge = Math.max(0, m.charge - m.drain(level));
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }

    private static int rotorSlot(TileSoloMachine m) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (rotor(m.slots[i])) {
            return i; // a spare one waits its turn
        }
        return -1;
    }

    /**
     * Offer one face, once, and debit exactly the returned EU. Never fetch an unloaded tile. A small generator gives on any
     * side: the last that took it first, the others when that one takes nothing (every ten ticks while nobody does).
     */
    private long push(TileSoloMachine m, int level) {
        long v = PowerRules.voltage(k, m.mode, m.volts(), false);
        if (m.eu < v || m.facing < 2) return 0;
        boolean any = PowerRules.anySide(k) && (m.link() == null || !m.link().gives());
        int first = any && m.gaveTo >= 0 ? m.gaveTo : m.facing;
        long sent = push(m, level, first, v);
        if (sent > 0 || !any || m.clock % 10 != 0) return sent;
        for (int s = 0; s < 6; s++) if (s != first && (sent = push(m, level, s, v)) > 0) {
            m.gaveTo = s;
            return sent;
        }
        return 0;
    }

    private long push(TileSoloMachine m, int level, int side, long v) {
        if (!PowerRules.output(k, m.mode, m.facing, side)) return 0;
        ForgeDirection d = ForgeDirection.getOrientation(side);
        World w = m.getWorldObj();
        int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
        if (y < 0 || y > 255 || !w.blockExists(x, y, z)) return 0;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || TileSoloMachine.of(te) == m) return 0;
        long sent = GridEnergy.pushRated(te, d, (long) m.eu, v, PowerRules.packets(k, m.mode, false) * (1L + level));
        m.eu -= sent;
        return sent;
    }

    private void generate(TileSoloMachine m, PowerLedger l, int level) {
        if (m.tier() < PowerRules.floor(k)) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        long base = m.volts() * PowerRules.packets(k, m.mode, false);
        long goal = Math.min((long) (m.euCap() - m.eu), base * (1 + level));
        long made = 0;
        l.rotorLimit = base;
        int held = TileRecipeMachine.IDLE;
        if (goal > level) { // less than that is no EU at all of the fuel's
            int tank = -1;
            for (int i = 0; i < m.fluidIn.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (f != null && f.amount > 0 && takes(f.getFluid())) {
                    tank = i;
                    break;
                }
            }
            if (tank < 0 && k == SoloKind.GEOTHERMAL && l.milli < base * 1000) for (int i = 0; i < TileRecipeMachine.IN; i++) {
                long in = dust(m.slots[i]);
                if (in <= 0) continue;
                if (--m.slots[i].stackSize <= 0) m.slots[i] = null;
                l.milli += in * 1000;
                m.saveSoon();
                break;
            }
            if (tank >= 0 || l.milli >= 1000) {
                int slot = large ? rotorSlot(m) : -1;
                if (large && slot < 0) held = TileSoloMachine.ROTOR;
                else {
                    made = burn(m, l, tank, slot, goal, level);
                    if (made < 0) {
                        held = (int) -made;
                        made = 0;
                    }
                }
            }
        } else held = TileRecipeMachine.FULL;
        m.eu += made;
        l.sent = push(m, level);
        if (made > 0 || l.sent > 0) active(m, made > 0 || l.sent > base ? level : 0);
        else m.status = held;
    }

    private long burn(TileSoloMachine m, PowerLedger l, int tank, int slot, long goal, int level) {
        FluidStack f = tank < 0 ? null : m.fluidIn[tank];
        long raw = f == null || steam ? 0 : fuels().get(f.getFluid());
        long yieldMilli = steam ? 500 : raw * 1000L; // all of it: GregTech's lose 5 to 50%
        ItemStack tool = null;
        if (large) {
            tool = m.slots[slot];
            TurbineStatCalculator calc = new TurbineStatCalculator((MetaGeneratedTool) tool.getItem(), tool);
            double eff = steam ? calc.getSteamEfficiency() : calc.getGasEfficiency();
            double optimal = steam ? calc.getOptimalSteamEUt() : calc.getOptimalGasEUt();
            if (!(optimal > 0) || !(eff > 0)) return -TileSoloMachine.ROTOR;
            l.rotorLimit = Math.min(l.rotorLimit, Math.max(1L, (long) (optimal * RUSH * GAIN)));
            goal = Math.min(goal, l.rotorLimit * (1L + level));
            yieldMilli = (long) ((steam ? 500L : raw * 1000L) * eff * GAIN);
        }
        FluidStack water = steam ? GTModHandler.getDistilledWater(1) : null;
        int room = 0;
        if (steam) {
            if (water == null) return -TileRecipeMachine.FULL;
            room = m.add(m.fluidOut, water, m.fluidCap(), false);
            if (room == 0 && l.milli < 1000) return -TileRecipeMachine.FULL;
        }
        // the fuel gives what it gives and the magic pays for the rest, so no boosted EU is ever stored
        long made = (1 + level) * l.reserve(goal / (1 + level), f == null || steam && room == 0 ? 0 : f.amount, yieldMilli, steam, room);
        if (l.take > 0) {
            if (large && l.wear + 1 >= 20) {
                // Wear a copy first. A rejected damage operation cannot spend fuel or alter the installed rotor.
                ItemStack next = tool.copy();
                if (!((MetaGeneratedTool) next.getItem()).doDamage(next, 1L)) return -TileSoloMachine.ROTOR;
                m.slots[slot] = next.stackSize <= 0 ? null : next;
            }
            if (large) l.wear = (l.wear + 1) % 20;
            f.amount -= l.take;
            if (f.amount == 0) m.fluidIn[tank] = null;
            if (l.water > 0) m.add(m.fluidOut, water, l.water, true);
            if (!steam && k != SoloKind.PLASMA_GENERATOR && k != SoloKind.ACID_GENERATOR && GTMod.proxy.mPollution) {
                l.exhaust += large ? 4 : 1;
                if (l.exhaust >= 20) {
                    Pollution.addPollution(m.getWorldObj(), m.xCoord >> 4, m.zCoord >> 4, l.exhaust / 20 * 10);
                    l.exhaust %= 20;
                }
            }
            m.changed = true;
            m.saveSoon();
        }
        l.commit();
        return made;
    }

    private void link(TileSoloMachine m, PowerLedger l, int level) {
        long base = PowerRules.voltage(k, m.mode, m.volts(), false) * PowerRules.packets(k, m.mode, false);
        long limit = base * (1 + level);
        long moved = 0;
        if (k == SoloKind.ACCUMULATOR) {
            // Auto holds a small working reserve. Store fills cells. Supply accepts no grid input.
            boolean store = m.mode == 1 || m.mode == 0 && m.eu > m.euCap() * .75;
            boolean supply = m.mode == 2 || m.mode == 0 && m.eu < limit;
            if (store || supply) {
                long wanted = Math.min(limit, (long) (store ? m.eu : m.euCap() - m.eu));
                if (wanted > 0) for (int i = 0; i < TileRecipeMachine.IN && moved < wanted; i++) {
                    ItemStack stack = m.slots[i];
                    if (!cell(stack) || ((IElectricItem) stack.getItem()).getTier(stack) > m.tier()) continue;
                    long n = transfer(stack, wanted - moved, m.tier(), store);
                    moved += n;
                    m.eu += store ? -n : n;
                }
            }
        }
        if (k != SoloKind.ACCUMULATOR || m.mode != 1) l.sent = push(m, level);
        if (moved > 0 || l.sent > 0) active(m, Math.max(moved, l.sent) > base ? level : 0);
        else if (m.eu >= m.euCap()) m.status = TileRecipeMachine.FULL;
    }

    private static long transfer(ItemStack s, long budget, int tier, boolean store) {
        double can = store ? ElectricItem.manager.charge(s, budget, tier, false, true)
            : ElectricItem.manager.discharge(s, budget, tier, false, true, true);
        long n = Math.min(budget, (long) can);
        if (n <= 0) return 0;
        double done = store ? ElectricItem.manager.charge(s, n, tier, false, false)
            : ElectricItem.manager.discharge(s, n, tier, false, true, false);
        return Math.max(0, Math.min(n, (long) (store ? Math.ceil(done) : Math.floor(done))));
    }

    private void monitor(TileSoloMachine m, PowerLedger l, int level) {
        boolean detector = k == SoloKind.POLLUTION_DETECTOR;
        if (l.sampleIn > 0 && --l.sampleIn > 0) {
            m.status = l.lastState;
            m.level = Math.min(l.lastLevel, m.overclock);
            return;
        }
        l.sampleIn = detector ? PowerRules.sampleTicks(level) : 20;
        World world = m.getWorldObj();
        int cx = m.xCoord >> 4, cz = m.zCoord >> 4;
        if (!GTMod.proxy.mPollution) {
            l.signal = l.pollution = 0;
            m.status = TileSoloMachine.POLLUTION_OFF;
        } else {
            l.pollution = Pollution.getPollution(world, cx, cz);
            if (detector) {
                int prev = l.signal;
                l.signal = PowerRules.signal(l.pollution, m.mode);
                if (level > 0) active(m, level);
                else m.status = TileRecipeMachine.RUNNING;
                if (prev != l.signal) world.func_147453_f(m.xCoord, m.yCoord, m.zCoord, m.getBlockType());
            } else if (l.pollution >= PowerRules.filterUse(m.tier()) / 2) scrub(m, l, level); // less wastes a filter
        }
        l.lastState = m.status;
        l.lastLevel = m.level;
    }

    private void scrub(TileSoloMachine m, PowerLedger l, int level) {
        int cut = PowerRules.wash(l.pollution, m.tier(), level);
        int normal = PowerRules.wash(l.pollution, m.tier(), 0);
        if (cut == normal) level = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack f = m.slots[i];
            if (!takes(null, 0, f) || f.stackSize != 1) continue;
            ItemStack next = f.copy();
            long before = ItemAirFilter.getFilterDamage(next);
            long max = ItemAirFilter.getFilterMaxDamage(next);
            if (before < 0 || before >= max) continue;
            int used = (int) Math.min(max - before, (cut + PowerRules.filterUse(m.tier()) - 1) / PowerRules.filterUse(m.tier()));
            cut = Math.min(cut, used * PowerRules.filterUse(m.tier()));
            level = Math.min(level, used - 1);
            // A full OC wash may be too expensive. Try one normal pass before reporting no power.
            long bill = PowerRules.washCost(Math.min(cut, normal)); // what is more than a plain wash goes on magic
            if (level > 0 && m.eu < bill && m.charge < bill / (double) TileSoloMachine.EU_PER_CHARGE + m.drain(level)) {
                level = 0;
                used = 1;
                cut = normal;
                bill = PowerRules.washCost(cut);
            }
            if (next.getTagCompound() == null) next.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
            if (!next.getTagCompound().hasKey("AirFilter", 10))
                next.getTagCompound().setTag("AirFilter", new net.minecraft.nbt.NBTTagCompound());
            if (!ItemAirFilter.setFilterDamage(next, before + used)) continue;
            if (!m.pay(bill, m.drain(level))) {
                m.status = TileRecipeMachine.NO_POWER;
                return;
            }
            m.slots[i] = before + used == max ? null : next;
            Pollution.addPollution(m.getWorldObj(), m.xCoord >> 4, m.zCoord >> 4, -cut);
            l.pollution -= cut;
            m.level = level;
            m.status = TileRecipeMachine.RUNNING;
            m.saveSoon();
            return;
        }
        m.status = TileSoloMachine.FILTER;
    }
}
