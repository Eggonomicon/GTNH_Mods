package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;

import cpw.mods.fml.common.Loader;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/** 2.21.0: those that help what is around them, or what is put in them, rather than make anything. */
final class SoloAid {

    private SoloAid() {}

    /** Keeps the Valier machines touching it at their best heat: they work faster on the same EU a tick. */
    static final class Regulator extends SoloWork {

        static final int EVERY = 10;
        /** How much faster, at each overclock level (on magic). */
        static final double[] FASTER = { .2, .3, .4, .5 };

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        void tick(TileSoloMachine m) {
            if (m.clock % EVERY != 0) {
                m.keep();
                return;
            }
            TileRecipeMachine[] near = new TileRecipeMachine[6];
            int busy = 0;
            World w = m.getWorldObj();
            for (int i = 0; i < 6; i++) {
                ForgeDirection d = ForgeDirection.getOrientation(i);
                int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
                TileEntity te = w.blockExists(x, y, z) ? w.getTileEntity(x, y, z) : null;
                TileMachine t = te instanceof TileMachineIO ? ((TileMachineIO) te).machine() : null;
                if (!(t instanceof TileRecipeMachine) || t == m || t.length <= 0 || ((TileRecipeMachine) t).volts() > m.volts() && t instanceof TileSoloMachine) continue;
                near[i] = (TileRecipeMachine) t;
                if (near[i].job != null) busy++;
            }
            if (busy == 0) {
                m.status = TileRecipeMachine.IDLE;
                return;
            }
            double bill = m.volts() / 2.0 * EVERY;
            double fee = m.aidFee(EVERY, bill);
            int lvl = fee > 0 ? m.overclock : 0;
            if (!m.pay(bill, fee)) {
                m.status = TileRecipeMachine.NO_POWER;
                return;
            }
            if (fee > 0 || m.onMagic) m.saveSoon();
            m.used = m.volts() / 2.0;
            m.level = lvl;
            m.status = TileRecipeMachine.RUNNING;
            m.finished++;
            for (TileRecipeMachine t : near) if (t != null) t.help(FASTER[lvl], EVERY);
        }
    }

    /** Charges what EU or RF runs on, and wands from its magical charge. A charged one goes to the outputs. */
    static final class Charger extends SoloWork {

        /** As many as GregTech's biggest battery buffer of the tier. */
        static final int EVERY = 5, AMPS_IN = 32;
        static final double VIS = 10;

        private static final class Tc {

            static boolean is(ItemStack s) {
                return s.getItem() instanceof thaumcraft.common.items.wands.ItemWandCasting;
            }

            /** Gives a wand up to max hundredths of vis of each primal aspect; returns how much it took in all. */
            static int fill(ItemStack s, int max) {
                thaumcraft.common.items.wands.ItemWandCasting w = (thaumcraft.common.items.wands.ItemWandCasting) s.getItem();
                thaumcraft.api.aspects.AspectList room = w.getAspectsWithRoom(s);
                int n = 0;
                for (thaumcraft.api.aspects.Aspect a : room.getAspects()) if (a != null && max - n > 0) {
                    int give = Math.min(max - n, max / 6 + 1);
                    n += give - w.addRealVis(s, a, give, true);
                }
                return n;
            }
        }

        private static boolean wand(ItemStack s) {
            return Loader.isModLoaded("Thaumcraft") && Tc.is(s);
        }

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return s != null && s.getItem() != null && (GridEnergy.chargeable(s) || wand(s));
        }

        @Override
        void tick(TileSoloMachine m) {
            if (m.clock % EVERY != 0) {
                m.keep();
                return;
            }
            m.status = TileRecipeMachine.IDLE;
            boolean any = false, short_ = false;
            double fee = m.aidFee(EVERY, 0);
            if (m.eu < 1 && m.charge - fee < 1) fee = 0;
            if (fee > 0 && m.charge - fee < 1 / VIS) {
                for (int i = 0; i < TileSoloMachine.IN; i++)
                    if (m.slots[i] != null && wand(m.slots[i])) { fee = 0; break; }
            }
            double available = m.charge - fee;
            int lvl = fee > 0 ? m.overclock : (m.overclock > 0 ? 1 : 0);
            double may = (double) AMPS_IN * m.volts() * TileSoloMachine.MULT[lvl] * EVERY, gave = 0;
            for (int i = 0; i < TileSoloMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (s.stackSize > 1) { // each on its own
                    int free = -1;
                    for (int k = 0; k < TileSoloMachine.IN; k++) if (m.slots[k] == null) free = k;
                    if (free < 0) continue;
                    m.slots[free] = s.splitStack(s.stackSize - 1);
                }
                if (wand(s)) {
                    int most = (int) Math.min(available * VIS, 30 * m.tier() * TileSoloMachine.MULT[lvl] * EVERY);
                    int n = most <= 0 ? 0 : Tc.fill(s, most);
                    if (n > 0) {
                        available = Math.max(0, available - n / VIS);
                        any = true;
                        continue;
                    }
                    if (most <= 0) {
                        short_ = true;
                        continue;
                    }
                } else {
                    // Never turn an unused charge reserve into EU for a full device.
                    boolean convert = m.eu < 1 && available >= 1;
                    double budget = m.eu + (convert ? available * TileSoloMachine.EU_PER_CHARGE : 0);
                    long most = (long) Math.min(budget, may - gave);
                    if (most <= 0) {
                        short_ |= budget < 1;
                        continue;
                    }
                    long n = GridEnergy.chargeItem(s, most);
                    if (n > 0) {
                        if (n > m.eu) {
                            available = Math.max(0, available - (n - m.eu) / TileSoloMachine.EU_PER_CHARGE);
                            m.onMagic = true;
                        }
                        m.eu = Math.max(0, m.eu - n);
                        gave += n;
                        any = true;
                        continue;
                    }
                }
                for (int k = TileSoloMachine.IN; k < TileSoloMachine.IN + TileSoloMachine.OUT; k++) if (m.slots[k] == null) { // full
                    m.slots[k] = s;
                    m.slots[i] = null;
                    m.finished++;
                    break;
                }
                if (m.slots[i] != null) m.status = TileRecipeMachine.FULL;
            }
            if (any) {
                m.status = TileRecipeMachine.RUNNING;
                m.level = fee > 0 ? lvl : 0;
                m.used = gave / EVERY;
                m.charge = available;
                m.saveSoon();
            } else if (short_) m.status = TileRecipeMachine.NO_POWER;
        }
    }

    /**
     * Repairs tools and armour: put in it, or worn and carried by players near it. Fixes GregTech's multiblocks near it as a
     * maintenance hatch would, where the pack has maintenance (GTNH 2.9 has it off).
     */
    static final class Station extends SoloWork {

        static final int EVERY = 20, FIX = 2_000, POINT = 200;

        static int reach(int tier) {
            return 6 + 2 * tier;
        }

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            if (s == null || s.getItem() == null || s.stackSize != 1) return false;
            if (s.getItem() instanceof MetaGeneratedTool) return !(((MetaGeneratedTool) s.getItem()).getToolStats(s) instanceof gregtech.common.tools.ToolTurbine); // rotors wear by what they make
            return s.getMaxStackSize() == 1 && s.isItemStackDamageable() && s.getItem()
                .isRepairable() && !GridEnergy.chargeable(s) && !(s.hasTagCompound() && s.getTagCompound()
                    .hasKey("InfiTool"));
        }

        /** Points it is worn by; 100 of a GregTech tool's are one. */
        static int worn(ItemStack s) {
            return s.getItem() instanceof MetaGeneratedTool ? (int) ((MetaGeneratedTool.getToolDamage(s) + 99) / 100) : s.getItemDamage();
        }

        /** Repairs up to so many points while there is power for them; -1 when there is none. */
        private static int mend(TileSoloMachine m, ItemStack s, int most) {
            int n = Math.min(most, worn(s));
            if (n <= 0) return 0;
            if (!m.pay(n * (double) POINT, 0)) return -1;
            if (s.getItem() instanceof MetaGeneratedTool) MetaGeneratedTool.setToolDamage(s, Math.max(0, MetaGeneratedTool.getToolDamage(s) - 100L * n));
            else s.setItemDamage(s.getItemDamage() - n);
            return n;
        }

        /** What players in reach wear and carry on their belt; returns points repaired, -1 without power. */
        private static int near(TileSoloMachine m, int most) {
            int r = reach(m.tier()), all = 0;
            for (Object o : m.getWorldObj().playerEntities) {
                net.minecraft.entity.player.EntityPlayer p = (net.minecraft.entity.player.EntityPlayer) o;
                if (Math.abs(p.posX - m.xCoord - .5) > r + .5 || Math.abs(p.posY - m.yCoord) > r + 1 || Math.abs(p.posZ - m.zCoord - .5) > r + .5) continue;
                for (int i = 0; i < 13; i++) {
                    ItemStack s = i < 9 ? p.inventory.mainInventory[i] : p.inventory.armorInventory[i - 9];
                    if (s == null || worn(s) <= 0 || i == p.inventory.currentItem && p.isUsingItem()) continue;
                    if (!INSTANCE.takes(null, 0, s)) continue;
                    int n = mend(m, s, most);
                    if (n < 0) return all > 0 ? all : -1;
                    all += n;
                }
            }
            return all;
        }

        private static final Station INSTANCE = new Station();

        @Override
        void tick(TileSoloMachine m) {
            if (m.clock % EVERY != 0) {
                m.keep();
                return;
            }
            m.status = TileRecipeMachine.IDLE;
            double fee = m.aidFee(EVERY, POINT);
            if (!service(m, fee) && fee > 0) service(m, 0);
        }

        /** Retry at ordinary speed only when no repair landed and the reserve held it back. */
        private boolean service(TileSoloMachine m, double fee) {
            boolean did = false, poor = false;
            int lvl = fee > 0 ? m.overclock : (m.overclock > 0 ? 1 : 0);
            // Hold the pulse cost away from the individual repair and service calls.
            double priorCharge = m.charge;
            m.charge -= fee;
            double spent = 0;
            int points = 2 * m.tier() * TileSoloMachine.MULT[lvl], theirs = near(m, points);
            if (theirs > 0) {
                spent += theirs * POINT;
                did = true;
            } else poor = theirs < 0;
            for (int i = 0; i < TileSoloMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                int n = mend(m, s, points);
                if (n < 0) {
                    poor = true;
                    continue;
                }
                if (n > 0) {
                    spent += n * POINT;
                    did = true;
                }
                if (worn(s) > 0) continue;
                for (int k = TileSoloMachine.IN; k < TileSoloMachine.IN + TileSoloMachine.OUT; k++) if (m.slots[k] == null) {
                    m.slots[k] = s;
                    m.slots[i] = null;
                    m.finished++;
                    break;
                }
            }
            if (!MTEMultiBlockBase.disableMaintenance && m.clock % (EVERY * 5 / TileSoloMachine.MULT[lvl]) < EVERY) {
                int r = reach(m.tier());
                World w = m.getWorldObj();
                for (int cx = m.xCoord - r >> 4; cx <= m.xCoord + r >> 4; cx++) for (int cz = m.zCoord - r >> 4; cz <= m.zCoord + r >> 4; cz++) {
                    if (!w.blockExists(cx << 4, 0, cz << 4)) continue;
                    for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                        if (!(o instanceof IGregTechTileEntity)) continue;
                        TileEntity te = (TileEntity) o;
                        if (Math.abs(te.xCoord - m.xCoord) > r || Math.abs(te.yCoord - m.yCoord) > r || Math.abs(te.zCoord - m.zCoord) > r) continue;
                        IMetaTileEntity mte = ((IGregTechTileEntity) o).getMetaTileEntity();
                        if (!(mte instanceof MTEMultiBlockBase) || !broken((MTEMultiBlockBase) mte)) continue;
                        if (!m.pay(FIX, 0)) {
                            poor = true;
                            continue;
                        }
                        fix((MTEMultiBlockBase) mte);
                        spent += FIX;
                        m.finished++;
                        did = true;
                    }
                }
            }
            if (did) {
                m.status = TileRecipeMachine.RUNNING;
                m.level = fee > 0 ? lvl : 0;
                m.used = spent / EVERY;
                m.saveSoon();
            } else {
                m.charge = priorCharge;
                if (poor) m.status = TileRecipeMachine.NO_POWER;
            }
            return did || !poor;
        }

        static boolean broken(MTEMultiBlockBase b) {
            return b.shouldCheckMaintenance() && b.getRepairStatus() < b.getIdealStatus();
        }

        static void fix(MTEMultiBlockBase b) {
            b.mWrench = b.mScrewdriver = b.mSoftMallet = b.mHardHammer = b.mSolderingTool = b.mCrowbar = true;
        }
    }
}
