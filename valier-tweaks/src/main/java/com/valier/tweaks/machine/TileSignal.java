package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.pipe.TeamScope;

import cpw.mods.fml.common.registry.GameRegistry;

/** Opt-in owner signal and analog lamp. No inventories, fuels, passive networking or target list. */
public final class TileSignal extends TileSoloMachine {
    private static final int OFF = 0, LOCAL = 1, ALL = 2;
    private int setting, signal, retry, lightRetry, edgeRetry;
    private boolean dirty = true, first = true, armed, lamp, changing, relight;
    // Identity is the existing owner, never a typed name, linked player, team member or configurable target.
    private UUID consent;

    public static void register() {
        GameRegistry.registerTileEntity(TileSignal.class, "valiertweaks.signal");
    }

    public static boolean handles(MachineKind k) {
        return k == SoloKind.OWNER_DETECTOR || k == SoloKind.SIGNAL_LAMP;
    }

    static boolean matches(int page, IBlockAccess w, int x, int y, int z) {
        if (page != SoloKind.OWNER_DETECTOR.ordinal() / SoloKind.PAGE
            && page != SoloKind.SIGNAL_LAMP.ordinal() / SoloKind.PAGE) return false;
        if (w == null || (w instanceof World && !((World) w).blockExists(x, y, z))) return false;
        return handles(SoloKind.at(page, w.getBlockMetadata(x, y, z)));
    }

    static TileSignal at(IBlockAccess w, int x, int y, int z) {
        if (w == null || (w instanceof World && !((World) w).blockExists(x, y, z))) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileSignal) || te.isInvalid()) return null;
        TileSignal t = (TileSignal) te;
        return t.unloaded || t.xCoord != x || t.yCoord != y || t.zCoord != z ? null : t;
    }

    @Override TileMachine machine() { return null; }
    @Override public int getSizeInventory() { return 0; }
    @Override boolean valid(int slot, ItemStack stack) { return false; }
    @Override boolean lets(int type) { return false; }
    @Override boolean pulls() { return false; }
    @Override boolean burnsEssentia() { return false; }
    @Override public boolean inputEnergyFrom(ForgeDirection side) { return false; }
    @Override public boolean outputsEnergyTo(ForgeDirection side) { return false; }
    @Override public long injectEnergyUnits(ForgeDirection side, long v, long a) { return 0; }
    @Override public double room() { return 0; }
    @Override double euCap() { return 0; }
    @Override int comparator() { return !lamp && armed && signal > 0 ? 15 : 0; }

    public boolean isArmed() { return armed; }
    int light() { return lamp ? signal : !armed ? 0 : signal == 0 ? 4 : 12; }

    private static boolean genuine(EntityPlayer p) {
        if (!(p instanceof EntityPlayerMP) || p instanceof FakePlayer || p.getGameProfile() == null
            || p.getUniqueID() == null || !p.getUniqueID().equals(p.getGameProfile().getId())
            || p.isDead || !p.isEntityAlive() || p.worldObj == null || p.worldObj.isRemote) return false;
        EntityPlayerMP mp = (EntityPlayerMP) p;
        return mp.playerNetServerHandler != null && mp.playerNetServerHandler.netManager != null
            && mp.playerNetServerHandler.netManager.isChannelOpen();
    }

    void placed(EntityLivingBase who) {
        owner = who instanceof EntityPlayer && genuine((EntityPlayer) who) && who.worldObj == worldObj
            ? who.getUniqueID() : null;
        setting = OFF;
        consent = null;
        armed = false;
        signal = 0;
        first = dirty = true;
        saveSoon();
    }

    // ServerUtilities 2.5.4 keeps its vanish flag under Forge's persisted root.
    // Read only that flag without creating or retaining any player data.
    private static boolean hidden(EntityPlayerMP player) {
        if (player.isInvisible()) return true;
        NBTTagCompound data = player.getEntityData();
        if (data == null) return true;
        String key = EntityPlayer.PERSISTED_NBT_TAG;
        if (!data.hasKey(key)) return false;
        if (!data.hasKey(key, 10)) return true;
        NBTTagCompound persisted = data.getCompoundTag(key);
        return persisted.hasKey("vanish") && (!persisted.hasKey("vanish", 1) || persisted.getBoolean("vanish"));
    }

    private boolean present() {
        MinecraftServer server = MinecraftServer.getServer();
        ServerConfigurationManager players = server == null ? null : server.getConfigurationManager();
        if (players == null) return false;
        boolean found = false;
        for (EntityPlayerMP player : players.playerEntityList) {
            if (player == null || !owner.equals(player.getUniqueID())) continue;
            if (found || !genuine(player) || hidden(player) || setting == LOCAL && player.worldObj != worldObj)
                return false;
            found = true;
        }
        return found;
    }

    private boolean here() {
        return worldObj != null && !worldObj.isRemote && worldObj.provider != null && length == 1 && job == null
            && MachineProfile.gregTech() && at(worldObj, xCoord, yCoord, zCoord) == this
            && handles(BlockSoloMachine.kind(worldObj, xCoord, yCoord, zCoord));
    }

    private boolean authorized() {
        return owner != null && TeamScope.mayMine(owner, worldObj, xCoord, zCoord);
    }

    private boolean canSet(EntityPlayer player) {
        return genuine(player) && player.worldObj == worldObj && player.getHeldItem() == null
            && player.openContainer == player.inventoryContainer && player.inventory.getItemStack() == null
            && player.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) <= 36
            && player.getUniqueID().equals(owner) && here() && kind() == SoloKind.OWNER_DETECTOR;
    }

    @Override
    boolean click(EntityPlayer player) {
        if (changing || !canSet(player)) return true;
        changing = true;
        try {
            if (!authorized() || !worldObj.canMineBlock(player, xCoord, yCoord, zCoord)
                || !LootSpawners.mayChange(player, worldObj, xCoord, yCoord, zCoord) || !canSet(player)) return true;
            setting = player.isSneaking() || setting == ALL ? OFF : setting + 1;
            consent = setting == OFF ? null : owner;
            dirty = true;
            saveSoon();
            refresh();
            player.addChatMessage(new ChatComponentText(setting == OFF ? "Oath Beacon off."
                : setting == LOCAL ? "Oath Beacon armed for this dimension. Sneak-click empty-handed to turn off."
                : "Oath Beacon armed for all dimensions. Empty-hand click again to turn off."));
        } catch (RuntimeException | LinkageError e) {
            close();
        } finally {
            changing = false;
        }
        return true;
    }

    @Override
    void lookAround() {
        if (lamp || first) dirty = true;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || unloaded || isInvalid()) return;
        if (relight && --lightRetry <= 0) updateLight();
        if (worldObj.isRemote) {
            if (shownFire) super.updateEntity();
            return;
        }
        if (changing) return;
        if (edgeRetry > 0 && --edgeRetry == 0 && here()) notifyEdge();
        if (!dirty && (retry == 0 || --retry > 0)) return;
        changing = true;
        try {
            refresh();
        } catch (RuntimeException | LinkageError e) {
            close();
        } finally {
            changing = false;
        }
    }

    private void close() {
        retry = 20;
        dirty = false;
        set(false, 0);
    }

    private void refresh() {
        dirty = false;
        if (!here()) {
            signal = 0;
            armed = false;
            status = IDLE;
            first = true;
            retry = 20;
            return;
        }
        lamp = kind() == SoloKind.SIGNAL_LAMP;
        if (lamp) {
            if (!authorized() || !loaded(2)) {
                close();
                return;
            }
            int power = Math.min(15, Math.max(0, worldObj.getStrongestIndirectPower(xCoord, yCoord, zCoord)));
            // Dark lamps sleep until a neighbor change. Recheck permission while lit.
            retry = power == 0 ? 0 : 20;
            set(false, power);
            return;
        }
        if (setting == OFF || owner == null || !owner.equals(consent)) {
            setting = OFF;
            consent = null;
            retry = 0;
            set(false, 0);
            return;
        }
        if (!authorized()) {
            close();
            return;
        }
        retry = 20;
        set(true, present() ? 15 : 0);
    }

    private boolean loaded(int r) {
        return worldObj.checkChunksExist(xCoord - r, yCoord, zCoord - r, xCoord + r, yCoord, zCoord + r);
    }

    private void updateLight() {
        // Stay within Minecraft's own 17-block lighting halo, including at the loaded edge.
        relight = !loaded(17) || !worldObj.updateLightByType(EnumSkyBlock.Block, xCoord, yCoord, zCoord);
        lightRetry = 20;
    }

    private void set(boolean enabled, int value) {
        boolean boot = first;
        first = false;
        boolean changed = value != signal;
        if (!boot && !changed && armed == enabled) return;
        armed = enabled;
        signal = value;
        status = signal > 0 ? RUNNING : IDLE;
        sync();
        updateLight();
        if (!lamp && (changed || boot)) notifyEdge();
    }

    private void notifyEdge() {
        // Comparators can consult a second neighbor. Defer the edge rather than load a chunk.
        edgeRetry = 20;
        if (!loaded(2) || at(worldObj, xCoord, yCoord, zCoord) != this) return;
        edgeRetry = 0;
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        if (loaded(2) && at(worldObj, xCoord, yCoord, zCoord) == this)
            worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
    }

    @Override
    void show(NBTTagCompound tag) {
        tag.removeTag("C");
        tag.setByte("O", (byte) 0);
        tag.setBoolean("B", signal > 0);
        tag.setBoolean("Armed", armed);
        tag.setByte("Value", (byte) signal);
        tag.setBoolean("Lamp", lamp);
    }

    @Override
    void see(NBTTagCompound tag) {
        int old = light();
        lamp = tag.getBoolean("Lamp");
        armed = !lamp && tag.getBoolean("Armed");
        signal = Math.min(15, Math.max(0, tag.getByte("Value")));
        shownSignal = signal;
        if (old != light() && worldObj != null && worldObj.isRemote) updateLight();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (!lamp && owner != null && owner.equals(consent) && setting != OFF)
            tag.setByte("BeaconConsent", (byte) setting);
        else tag.removeTag("BeaconConsent");
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int ask = tag.hasKey("BeaconConsent", 1) ? tag.getByte("BeaconConsent") : OFF;
        setting = owner != null && (ask == LOCAL || ask == ALL) ? ask : OFF;
        consent = setting == OFF ? null : owner;
        first = dirty = true;
        armed = lamp = false;
        status = IDLE;
        signal = 0;
    }

    @Override
    public void onChunkUnload() {
        shownSignal = signal = 0;
        armed = false;
        first = dirty = true;
        super.onChunkUnload();
    }
}
