package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.20.0: Valier's single block machines ({@link SoloKind}), in place of GregTech's. LV as they come, up to UMV with a
 * {@link ItemVoltageCore} in them. Beside GregTech's of the same tier: 2 recipes at once at LV and one more each tier, each
 * in 4/5 of the time on 4/5 of the EU a tick. Running more at once comes before running them faster, as that wastes no EU;
 * both together never use more than two amps.
 * <p>
 * They run on EU, or on magical charge by itself ({@link #EU_PER_CHARGE}) when there is no EU. Overclock: x2 on 2.5 times the EU,
 * or x2 to x4 on charge, which costs no EU at all; byproducts get likelier on it as in the steam machines.
 * <p>
 * Nothing explodes: too high a voltage is refused.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "gregtech.api.interfaces.tileentity.IEnergyConnected", modid = "gregtech"),
    @Optional.Interface(iface = "gregtech.api.interfaces.ICleanroomReceiver", modid = "gregtech") })
public class TileSoloMachine extends TileRecipeMachine
    implements gregtech.api.interfaces.tileentity.IEnergyConnected, gregtech.api.interfaces.ICleanroomReceiver {

    public static final int CORE = IN + OUT + MAGIC, SLOTS = CORE + 1, TAG_MAGIC = 4, TAGS = 5;
    public static final int NO_CLEANROOM = 6, NO_LOW_GRAVITY = 7, TOO_HIGH = 8, TOO_MANY = 9;
    /** Length of a recipe, and its EU a tick, beside GregTech's machines. */
    public static final double TIME = 0.8, POWER = 0.8;
    public static final double STOKED_EU = 2.5;
    /** Magical charge a tick at each overclock level, for each tier. */
    public static final double[] DRAIN = { 0, 0.5, 1, 2 };
    /** What a charge is worth when it runs on magic alone. */
    public static final double EU_PER_CHARGE = 32;
    /** Amps it works with; ticks of its voltage it stores. */
    static final int AMPS = 2, STORE = 256;

    /** One block. */
    private static final Shape ONE = new Shape() {

        @Override
        public int part(int a, int h, int d, int length) {
            return a == 0 && h == 1 && d == 0 ? -1 : -2;
        }
    };

    double eu;
    /** The last tick ran on magic by itself. */
    boolean onMagic;
    private int tooHigh;
    private long ampTick, ampsIn;
    /** The GregTech cleanroom it stands in. */
    Object cleanroom;
    private SoloKind kind;

    public TileSoloMachine() {
        super(SLOTS, TAGS);
        length = 1;
    }

    public SoloKind kind() {
        if (worldObj != null) {
            Block b = getBlockType();
            SoloKind k = b instanceof BlockSoloMachine ? SoloKind.at(((BlockSoloMachine) b).page, getBlockMetadata()) : null;
            if (k != null) kind = k;
        }
        return kind == null ? SoloKind.BENDER : kind;
    }

    public int tier() {
        return ItemVoltageCore.tier(slots[CORE]);
    }

    @Override
    public Shape shape() {
        return ONE;
    }

    @Override
    void check() {
        length = 1;
    }

    @Override
    public String title() {
        return kind().title;
    }

    @Override
    boolean mixes() {
        return kind().most > 0;
    }

    @Override
    int most() {
        return kind().most > 0 ? kind().most : IN;
    }

    @Override
    boolean wet() {
        return kind().wet();
    }

    @Override
    int modes() {
        return kind().modes.length;
    }

    @Override
    boolean valid(int slot, ItemStack s) {
        return slot != CORE && super.valid(slot, s); // pipes leave its core alone
    }

    // ---- power --------------------------------------------------------------------------------------------------------

    @Override
    public long volts() {
        return ItemVoltageCore.volts(tier());
    }

    @Override
    public int parallel() {
        return 1 + tier();
    }

    double euCap() {
        return volts() * (double) STORE;
    }

    @Override
    int atOnce(int eut, int amps, int p) {
        double each = Math.max(1, eut) * POWER, may = AMPS * volts();
        return Math.min(p, Math.max(1, (int) (may / each)));
    }

    @Override
    void plan(Job j, int eut, int amps, int duration) {
        eut = Math.max(1, eut);
        double power = eut * POWER * j.parallel, may = AMPS * volts(), time = Math.max(1, duration * TIME);
        // As GregTech overclocks: four times the EU for half the time, and nothing counts as less than LV
        for (long v = Math.max(eut, ItemVoltageCore.volts(1)) * 4; v <= volts() && power * 4 <= may && time >= 2; v *= 4) {
            power *= 4;
            time /= 2;
        }
        j.eut = eut;
        j.power = power * Math.max(1, amps);
        j.total = time;
    }

    @Override
    double drain(int lvl) {
        return DRAIN[lvl] * tier();
    }

    /** EU a tick of the job at a level. */
    double needs(int lvl, boolean magic) {
        return job == null ? 0 : job.power * (lvl > 0 && !magic ? STOKED_EU : 1) * (magic ? 1 - saving : 1);
    }

    @Override
    boolean pay(int lvl, boolean magic) {
        double need = needs(lvl, magic), drain = magic ? drain(lvl) : 0;
        if (eu >= need) {
            eu -= need;
            onMagic = false;
        } else if (charge >= need / EU_PER_CHARGE + drain) {
            drain += need / EU_PER_CHARGE;
            onMagic = true;
        } else return false;
        used = need;
        charge = Math.max(0, charge - drain);
        return true;
    }

    @Override
    void work() {
        if (tooHigh > 0) tooHigh--;
        super.work();
        if (status == NO_POWER && tooHigh > 0) status = TOO_HIGH;
    }

    /** Amps it asks for at a voltage: what it uses, and one more to fill up. */
    long ampsWanted(long volts) {
        double need = needs(charge < Math.max(1, drain(overclock)) ? Math.min(1, overclock) : overclock, charge >= Math.max(1, drain(overclock)) && overclock > 0);
        return Math.min(32, 1 + (long) Math.ceil(need / volts));
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long volts, long amps) {
        if (volts <= 0 || amps <= 0 || worldObj == null || worldObj.isRemote) return 0;
        if (volts > volts()) {
            tooHigh = 40;
            return 0;
        }
        long now = worldObj.getTotalWorldTime();
        if (now != ampTick) {
            ampTick = now;
            ampsIn = 0;
        }
        long n = Math.min(Math.min(amps, ampsWanted(volts) - ampsIn), (long) Math.ceil((euCap() - eu) / volts));
        if (n <= 0) return 0;
        ampsIn += n;
        eu += n * volts;
        return n;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return -1;
    }

    @Override
    public byte setColorization(byte c) {
        return -1;
    }

    /** For Valier's own grid: EU it has room for. */
    public double room() {
        return Math.max(0, euCap() - eu);
    }

    // ---- cleanroom ------------------------------------------------------------------------------------------------------

    @Override
    @Optional.Method(modid = "gregtech")
    public gregtech.api.interfaces.ICleanroom getCleanroom() {
        return (gregtech.api.interfaces.ICleanroom) cleanroom;
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public void setCleanroom(gregtech.api.interfaces.ICleanroom room) {
        if (cleanroom != room) changed = true;
        cleanroom = room;
    }

    // ---- fluids -------------------------------------------------------------------------------------------------------

    @Override
    boolean pours(Fluid f) {
        return f != null && SteamRecipes.ON && SteamRecipes.takes(this, f);
    }

    @Override
    int pour(FluidStack f, boolean real) {
        return f == null || f.amount <= 0 || !pours(f.getFluid()) ? 0 : add(fluidIn, f, f.amount, real);
    }

    @Override
    FluidTankInfo[] tanks() {
        return new FluidTankInfo[] { tank(fluidIn[0]), tank(fluidIn[1]), tank(fluidOut[0]), tank(fluidOut[1]) };
    }

    @Override
    void pullTags() {
        pullMagic(TAG_MAGIC, pullGoods());
    }

    // ---- its menu -----------------------------------------------------------------------------------------------------

    @Override
    boolean click(EntityPlayer p) {
        if (!LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)) {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "You can't change this machine: it's protected."));
            return true;
        }
        ItemStack held = p.getHeldItem();
        if (ItemVoltageCore.is(held)) { // swaps it with the one in there
            ItemStack old = slots[CORE], one = held.splitStack(1);
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            put(CORE, one);
            if (old != null) LootSpawners.give(p, old);
            p.inventoryContainer.detectAndSendChanges();
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.LIGHT_PURPLE + title() + ": now " + ItemVoltageCore.NAME[tier()] + ", " + parallel() + " recipes at once."));
            return true;
        }
        if (!BlockArcaneBoiler.bucket(this, p)) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, worldObj, xCoord, yCoord, zCoord);
        return true;
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    /** Its state goes to the players watching its chunk by itself, so they needn't draw the chunk again each time it starts or stops. */
    @Override
    void tell() {
        if (!(worldObj instanceof WorldServer)) return;
        net.minecraft.network.Packet pkt = null;
        for (Object o : worldObj.playerEntities) {
            if (!(o instanceof EntityPlayerMP) || !((WorldServer) worldObj).getPlayerManager()
                .isPlayerWatchingChunk((EntityPlayerMP) o, xCoord >> 4, zCoord >> 4)) continue;
            if (((EntityPlayerMP) o).playerNetServerHandler == null) continue;
            if (pkt == null) pkt = getDescriptionPacket();
            ((EntityPlayerMP) o).playerNetServerHandler.sendPacket(pkt);
        }
    }

    @Override
    void show(NBTTagCompound t) {
        t.removeTag("C"); // drawn nowhere
        t.setByte("O", (byte) (level | (level > 0 && charge >= 1 || onMagic && status == RUNNING ? 8 : 0)));
        t.setBoolean("B", status == RUNNING);
    }

    @Override
    void see(NBTTagCompound t) {}

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int was = facing;
        super.onDataPacket(net, pkt);
        if (was != facing && worldObj != null) worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - .5, yCoord, zCoord - .5, xCoord + 1.5, yCoord + 1.5, zCoord + 1.5);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 48 * 48; // only its moving parts: the rest is part of the chunk
    }

    // ---- saving -------------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setDouble("EU", eu);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        length = 1;
        eu = Math.max(0, t.getDouble("EU"));
    }
}
