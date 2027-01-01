package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/** 2.18.0: WAILA lines for Valier machines, asked of the server only while a player looks at one. */
public final class MachineWaila implements IWailaDataProvider {

    static final String OPTION = "valiertweaks.machine", KEY = "valierMachine";
    static final String[] STATUS = { "Not finished: right-click it for its blocks", "Making steam", "Heating up", "Needs fuel", "Needs water",
        "Steam tank full", "Off (redstone)" };

    static final String[] STEAM_STATUS = { STATUS[0], "Working", "Nothing to do", "Needs steam", "Output full", "Off (redstone)", "Needs a 2x2 spring" };

    static final String[] SOLO_STATUS = { STATUS[0], "Working", "Nothing to do", "Needs EU or magic", "Output full", "Off (redstone)", "Needs a cleanroom",
        "Needs low gravity", "Voltage too high", "Too many fluids: use cells", "Choose what to make", "Needs essentia",
        "Not researched yet", "Needs a better core", "Needs magic: radiation", "Out of water", "Looking for ore", "Nothing left below", "Needs drilling fluid", "Needs more for a batch" };

    public static void callbackRegister(IWailaRegistrar registrar) {
        registrar.addConfig("Valier", OPTION, "option.valiertweaks.machine", true);
        MachineWaila w = new MachineWaila();
        for (Class<?> c : new Class<?>[] { TileMachineIO.class, TileMagicSource.class }) {
            registrar.registerBodyProvider(w, c);
            registrar.registerNBTProvider(w, c);
        }
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y, int z) {
        NBTTagCompound t = new NBTTagCompound();
        if (te instanceof TileMachineIO) {
            TileMachine m = te instanceof TileMachine ? (TileMachine) te : ((TileMachineIO) te).machine();
            if (m instanceof TileSteamMachine) {
                TileSteamMachine s = (TileSteamMachine) m;
                t.setInteger("SteamStatus", s.status);
                t.setInteger("Steam", s.steam);
                t.setInteger("Used", (int) Math.round(s.used));
                t.setInteger("Charge", (int) s.charge);
                t.setInteger("Level", s.level);
                if (s.job != null) {
                    t.setInteger("Percent", (int) Math.min(100, 100 * s.job.done / s.job.total));
                    t.setInteger("At", Math.min(s.job.parallel, s.parallel()));
                }
                tag.setTag(KEY, sided(t, te));
                return tag;
            }
            if (m instanceof TileSoloMachine) { // 2.20.0
                TileSoloMachine s = (TileSoloMachine) m;
                t.setInteger("SoloStatus", s.status);
                t.setInteger("Tier", s.tier());
                t.setDouble("EU", s.eu);
                t.setDouble("Cap", s.euCap());
                t.setBoolean("Brimming", PowerRules.brimming(s.kind(), s.status, s.eu, s.euCap()));
                RecipeMenu.usage(t, s.used);
                t.setBoolean("OnMagic", s.onMagic);
                t.setInteger("Charge", (int) s.charge);
                t.setInteger("Level", s.level);
                if (s.job != null) {
                    t.setInteger("Percent", (int) Math.min(100, 100 * s.job.done / s.job.total));
                    t.setInteger("At", s.job.shown(s.parallel()));
                }
                tag.setTag(KEY, sided(t, te));
                return tag;
            }
            if (!(m instanceof TileArcaneBoiler)) return tag;
            TileArcaneBoiler b = (TileArcaneBoiler) m;
            t.setInteger("Status", b.status);
            t.setInteger("Made", (int) b.made);
            t.setInteger("Heat", (int) b.heat);
            t.setInteger("Steam", b.steam);
            t.setInteger("Water", b.water);
            t.setInteger("Charge", (int) b.charge);
            t.setInteger("Level", b.level);
        } else if (te instanceof TileMagicSource) {
            TileMagicSource s = (TileMagicSource) te;
            t.setInteger("Kind", 1 + s.kind());
            t.setBoolean("Fast", s.fast);
            t.setBoolean("Blocked", s.blocked);
            t.setInteger("Progress", (int) (100 * s.progress / TileMagicSource.PERIOD[s.kind()]));
        }
        tag.setTag(KEY, sided(t, te));
        return tag;
    }

    /** 2.30.0: which way its front looks. */
    private static NBTTagCompound sided(NBTTagCompound t, TileEntity te) {
        TileMachine m = te instanceof TileMachineIO ? ((TileMachineIO) te).machine() : null;
        if (m != null) t.setByte("Front", (byte) m.facing());
        return t;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        List<String> out = body(stack, tip, accessor, config);
        if (out == null || accessor == null || config != null && !config.getConfig(OPTION, true)) return out;
        NBTTagCompound all = accessor.getNBTData();
        String side = all == null || accessor.getSide() == null ? null : looked(all.getCompoundTag(KEY).getByte("Front"), accessor.getSide().ordinal());
        if (side != null) out.add(side);
        return out;
    }

    /** "Left side, front faces north"; null when it has no front. */
    static String looked(int front, int side) {
        int own = front < 2 || front > 5 ? -1 : Sides.of(front, side);
        if (own < 0) return null;
        return EnumChatFormatting.WHITE + Sides.SIDE[own] + (own == 2 ? "" : (own > 3 ? " side" : "") + EnumChatFormatting.GRAY + ", front faces " + net.minecraftforge.common.util.ForgeDirection.getOrientation(front).name().toLowerCase(java.util.Locale.ROOT));
    }

    private List<String> body(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (tip == null || accessor == null || config != null && !config.getConfig(OPTION, true)) return tip;
        NBTTagCompound all = accessor.getNBTData();
        if (all == null || !all.hasKey(KEY)) return tip;
        NBTTagCompound t = all.getCompoundTag(KEY);
        String g = EnumChatFormatting.GRAY.toString(), w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString();
        if (t.hasKey("Kind")) {
            tip.add(t.getBoolean("Blocked") ? EnumChatFormatting.RED + "No room for more" : w + t.getInteger("Progress") + "%" + g
                + (t.getBoolean("Fast") ? " (on steam)" : ""));
            return tip;
        }
        if (t.hasKey("SoloStatus")) {
            int st = Math.max(0, Math.min(SOLO_STATUS.length - 1, t.getInteger("SoloStatus")));
            boolean brim = t.getBoolean("Brimming");
            tip.add((brim ? EnumChatFormatting.GREEN : TileSoloMachine.trouble(st) ? EnumChatFormatting.RED : w) + (brim ? "Power full" : SOLO_STATUS[st])
                + (t.hasKey("At") ? g + ", " + t.getInteger("At") + " at once, " + t.getInteger("Percent") + "%" : ""));
            tip.add(w + ItemVoltageCore.NAME[Math.max(1, t.getInteger("Tier")) % ItemVoltageCore.NAME.length] + g + String.format(t.getDouble("Cap") > 0 ? ", %,.0f of %,.0f EU" : ", %,.0f EU", t.getDouble("EU"), t.getDouble("Cap"))
                + (st != TileSoloMachine.RUNNING ? "" : t.getBoolean("OnMagic") ? p + ", on magic" : g + String.format(", uses %,d EU/t", RecipeMenu.usage(t)))
                + (t.getInteger("Level") > 0 ? p + ", x" + TileSoloMachine.MULT[t.getInteger("Level") & 3] : ""));
            if (t.getInteger("Charge") > 0) tip.add(p + String.format("Magic %,d", t.getInteger("Charge")));
            return tip;
        }
        if (t.hasKey("SteamStatus")) {
            int st = Math.max(0, Math.min(STEAM_STATUS.length - 1, t.getInteger("SteamStatus")));
            tip.add((st == SteamWaterPump.DRY || st == TileSteamMachine.NO_STEAM || st == TileSteamMachine.FULL ? EnumChatFormatting.RED : EnumChatFormatting.WHITE) + STEAM_STATUS[st]
                + (t.hasKey("At") ? g + ", " + t.getInteger("At") + " at once, " + t.getInteger("Percent") + "%" : ""));
            if (st == TileSteamMachine.UNFINISHED) return tip;
            tip.add(g + String.format("Steam %,d mB, uses %,d mB/t", t.getInteger("Steam"), t.getInteger("Used"))
                + (t.getInteger("Level") > 0 ? p + ", x" + TileSteamMachine.MULT[t.getInteger("Level") & 3] : ""));
            if (t.getInteger("Charge") > 0) tip.add(p + String.format("Magic %,d", t.getInteger("Charge")));
            return tip;
        }
        int st = Math.max(0, Math.min(STATUS.length - 1, t.getInteger("Status")));
        tip.add((st == TileArcaneBoiler.NO_FUEL || st == TileArcaneBoiler.NO_WATER ? EnumChatFormatting.RED : EnumChatFormatting.WHITE) + STATUS[st]);
        if (st == TileArcaneBoiler.OFF) return tip;
        tip.add(w + String.format("%,d mB/t", t.getInteger("Made")) + g + ", heat " + t.getInteger("Heat") / 10 + "%"
            + (t.getInteger("Level") > 0 ? p + ", x" + TileArcaneBoiler.MULT[t.getInteger("Level") & 3] : ""));
        tip.add(g + String.format("Steam %,d mB, water %,d mB", t.getInteger("Steam"), t.getInteger("Water")));
        if (t.getInteger("Charge") > 0) tip.add(p + String.format("Magic %,d", t.getInteger("Charge")));
        return tip;
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return tip;
    }
}
