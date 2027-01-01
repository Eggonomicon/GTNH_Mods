package com.valier.tweaks.client;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.machine.BlockSoloMachine;
import com.valier.tweaks.machine.SoloKind;
import com.valier.tweaks.machine.TileSoloMachine;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * 2.20.0: the single block machines. Their bodies are part of the chunk ({@link InChunk}); this draws only what moves and
 * what is hot, from shared display lists, within 48 blocks (24 for a machine standing idle), and circles of runes over one
 * that is overclocked with magic.
 */
public class RenderSoloMachine extends TileEntitySpecialRenderer {

    /** {kind}{part}{0 lit by the world, 1 its own light}: a display list, 0 when there is nothing. */
    private static int[][][] lists;
    private static int[] items;
    private static IIcon[] from;

    private static void fresh() {
        if (lists != null && from == BlockSoloMachine.skin) return;
        if (lists != null) for (int[][] k : lists) if (k != null) for (int[] p : k) for (int l : p) if (l != 0) GLAllocation.deleteDisplayLists(l);
        if (items != null) for (int l : items) if (l != 0) GLAllocation.deleteDisplayLists(l);
        lists = new int[SoloKind.ALL.length][][];
        items = new int[SoloKind.ALL.length];
        from = BlockSoloMachine.skin;
    }

    private static int[][] lists(SoloKind k) {
        fresh();
        int[][] l = lists[k.ordinal()];
        if (l != null) return l;
        l = new int[SoloMesh.PARTS][2];
        SoloMesh m = SoloMesh.of(k);
        for (int p = 1; p < SoloMesh.PARTS; p++) for (int g = 0; g < 2; g++) {
            boolean any = false;
            for (SoloMesh.Quad q : m.parts[p]) any |= q.glow == (g == 1);
            if (!any) continue;
            l[p][g] = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(l[p][g], GL11.GL_COMPILE);
            Tessellator.instance.startDrawingQuads();
            m.draw(p, 2, 0, 0, 0, g, 0);
            Tessellator.instance.draw();
            GL11.glEndList();
        }
        return lists[k.ordinal()] = l;
    }

    // ---- what moves -----------------------------------------------------------------------------------------------------

    private static void spin(double x, double y, double z, double degrees, int ax, int ay, int az) {
        GL11.glTranslated(x / 16, y / 16, z / 16);
        GL11.glRotated(degrees % 360, ax, ay, az);
        GL11.glTranslated(-x / 16, -y / 16, -z / 16);
    }

    private static void move(double x, double y, double z) {
        GL11.glTranslated(x / 16, y / 16, z / 16);
    }

    /** 0 up, 1 down: a slow lift and a fast blow. */
    private static double blow(double t) {
        t = t / 22 % 1;
        return t < .65 ? 1 - t / .65 : t < .75 ? (t - .65) / .1 : 1;
    }

    /** Where a part is after t ticks at work. */
    private static boolean visibleFor(TileSoloMachine b, int p, boolean on, boolean magic, int level) {
        if (p==SoloMesh.MOVER2 && b instanceof com.valier.tweaks.machine.TileSignal)
            return b.kind()==SoloKind.OWNER_DETECTOR ?
                ((com.valier.tweaks.machine.TileSignal)b).isArmed() : b.shownSignal>=9;
        return visible(p,on,magic,level);
    }

    static boolean visible(int p, boolean on, boolean magic, int level) {
        if (p == SoloMesh.BOOST) return on && magic && level > 0;
        return p != SoloMesh.HOT || on;
    }

    private static void place(SoloKind k, int p, double t, int signal) {
        int s = p == SoloMesh.MOVER2 ? -1 : 1;
        double wave = Math.sin(t * .12);
        switch (k) {
            case STEAM_TURBINE:
                if (p == SoloMesh.MOVER) spin(8, 8.8, 0, t * 13, 0, 0, 1);
                break;
            case COMBUSTION:
                if (p != SoloMesh.HOT) move(0, s * .93 * Math.sin(t * .68), 0);
                break;
            case GAS_TURBINE:
                if (p != SoloMesh.HOT) spin(8, 0, 7.4, s * t * 9, 0, 1, 0);
                break;
            case SEMIFLUID:
                if (p == SoloMesh.MOVER) spin(8, 8.22, 0, t * 7, 0, 0, 1);
                break;
            case TRANSFORMER:
                if (p == SoloMesh.MOVER) move(0, wave * 1.1, 0);
                break;
            case ACCUMULATOR:
                if (p != SoloMesh.HOT) move(0, wave * s * 1.45, 0);
                break;
            case POLLUTION_DETECTOR:
                if (p == SoloMesh.MOVER) spin(8, 8.8, 0, 75 - 10 * signal, 0, 0, 1);
                break;
            case SCRUBBER:
                if (p == SoloMesh.MOVER) move(0, 2.76 * wave, 0);
                if (p == SoloMesh.MOVER2) spin(8, 8.8, 0, 5 * t, 0, 0, 1);
                break;
            case DEHYDRATOR:
                if (p != SoloMesh.HOT) spin(8, 0, 7, s * t * 3.5, 0, 1, 0);
                break;
            case PROSPECTOR:
                if (p != SoloMesh.HOT) spin(8, 0, 7, s * t * 8, 0, 1, 0);
                break;
            case CROP_MANAGER:
                if (p == SoloMesh.MOVER) spin(8, 0, 7, t * 3.25, 0, 1, 0);
                break;
            case SOLAR_BOILER:
                if (p == SoloMesh.MOVER) spin(8, 0, 7, t*3.25, 0,1,0);
                break;
            case SOLAR_ADVANCED:
                if (p == SoloMesh.MOVER || p == SoloMesh.MOVER2) move(0, s*wave*1.01, 0);
                break;
            case SOLAR_PANEL:
                if (p == SoloMesh.MOVER) spin(8,8.8,0,t*3.66,0,0,1);
                break;
            case RAY_OVEN:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*4.35,0,1,0);
                break;
            case FROST_PARLOUR:
                if (p == SoloMesh.MOVER) move(0,wave*.33,0);
                if (p == SoloMesh.MOVER2) spin(8,0,7,-t*2.9,0,1,0);
                break;
            case SEED_GENERATOR:
                if (p == SoloMesh.MOVER) move(0,wave*.31,0);
                if (p == SoloMesh.MOVER2) spin(8,0,7,t*2.41,0,1,0);
                break;
            case CROP_BREEDER:
                if (p == SoloMesh.MOVER || p == SoloMesh.MOVER2) spin(8,0,7,t*3.13,0,1,0);
                break;
            case GENE_EXTRACTOR:
                if (p == SoloMesh.MOVER) move(0,wave*.42,0);
                if (p == SoloMesh.MOVER2) spin(8,0,7,t*3.41,0,1,0);
                break;
            case CROP_SYNTH:
                if (p == SoloMesh.MOVER || p == SoloMesh.MOVER2) spin(8,0,7,s*t*2.94,0,1,0);
                break;
            case BUCK:
                if (p == SoloMesh.MOVER || p == SoloMesh.MOVER2) spin(8,0,7,s*t*3.62,0,1,0);
                break;
            case DIODE:
                if (p == SoloMesh.MOVER) move(0,0,wave*.66);
                break;
            case WET_TRANSFORMER:
                if (p == SoloMesh.MOVER || p == SoloMesh.MOVER2) spin(0,8.72,7.61,s*t*2.85,1,0,0);
                break;
            case ITEM_ROUTER:
                if (p == SoloMesh.MOVER) move(3.05*wave,0,0);
                break;
            case RECIPE_FILTER:
                if (p == SoloMesh.MOVER) move(.55*wave,0,0);
                if (p == SoloMesh.MOVER2) spin(8,0,7,t*2.94,0,1,0);
                break;
            case GEOTHERMAL:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*4.15,0,1,0);
                break;
            case ACID_GENERATOR:
                if (p == SoloMesh.MOVER) move(0,wave*.73,0);
                break;
            case ROCKET_ENGINE:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*5.13,0,1,0);
                break;
            case PLASMA_GENERATOR:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*2.68,0,1,0);
                if (p == SoloMesh.MOVER2) spin(8,0,7,-t*3.71,0,1,0);
                break;
            case AUTO_CHISEL:
                if (p == SoloMesh.MOVER) move(0,wave*.69,0);
                break;
            case DRAWER_FRAMER:
                if (p == SoloMesh.MOVER) move(0,wave*.39,0);
                break;
            case NAQUADAH_REACTOR_I:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*2.8,0,1,0);
                break;
            case NAQUADAH_REACTOR_II:
                if (p == SoloMesh.MOVER) spin(8,0,7,-t*4.1,0,1,0);
                break;
            case NAQUADAH_REACTOR_III:
                if (p == SoloMesh.MOVER) spin(0,8.67,7,t*3.7,1,0,0);
                break;
            case NAQUADAH_REACTOR_V:
                if (p == SoloMesh.MOVER) spin(8,0,7,-t*2.58,0,1,0);
                break;
            case SALT_PROCESSOR:
                if (p == SoloMesh.MOVER) spin(8, 0, 6.5, t * 2.9, 0, 1, 0);
                if (p == SoloMesh.MOVER2) spin(8, 0, 6.5, -t * 1.65, 0, 1, 0);
                break;
            case COLD_TRAP:
                if (p == SoloMesh.MOVER) move(0, .38 * Math.sin(t * .12), 0);
                if (p == SoloMesh.MOVER2) move(0, -.45 * Math.sin(t * .12), 0);
                break;
            case SEISMIC:
                if (p == SoloMesh.MOVER) move(0,.62-.94*Math.cos(t*.34),0);
                break;
            case ABSORBER:
                if (p==SoloMesh.MOVER) spin(8,8.66,0,2.94*t,0,0,1);
                break;
            case OWNER_DETECTOR:
                if (p==SoloMesh.MOVER) spin(8,0,7,1.44*t,0,1,0);
                break;
            case SIGNAL_LAMP:
                if (p==SoloMesh.MOVER) move(0,(signal-8)*.28,0);
                break;
            case LIGHTNING:
                if (p==SoloMesh.MOVER) spin(8,0,7,-3.2*t,0,1,0);
                break;
            case MAGIC_CONVERTER:
                if (p==SoloMesh.MOVER) move(0,.49*Math.sin(t*.15),0);
                break;
            case MAGIC_CONVERTER_MV:
                if (p==SoloMesh.MOVER) spin(8,8.8,0,2.84*t,0,0,1);
                break;
            case MAGIC_CONVERTER_HV:
                if (p==SoloMesh.MOVER) spin(8,0,7,-2.52*t,0,1,0);
                break;
            case LOCKER:
                if (p==SoloMesh.MOVER) move(0,.72*Math.sin(.13*t),0);
                break;
            case TESSERACT_GENERATOR:
                if (p==SoloMesh.MOVER) spin(8,0,6.9,2.82*t,0,1,0);
                break;
            case TESSERACT_TERMINAL:
                if (p==SoloMesh.MOVER) spin(8,8.8,0,-3.64*t,0,0,1);
                break;
            case BEAM:
                if (p==SoloMesh.MOVER) spin(8,8.8,0,-3.28*t,0,0,1);
                break;
            case BIO_LAB:
                if (p==SoloMesh.MOVER) spin(8,0,7,3.16*t,0,1,0);
                break;
            case RTG:
                if (p == SoloMesh.MOVER) spin(8,0,7,t*1.57,0,1,0);
                break;
            case NAQUADAH_REACTOR:
                if (p == SoloMesh.MOVER) spin(8,0,7,-t*4.39,0,1,0);
                break;
            case NAME_REMOVER:
                if (p == SoloMesh.MOVER) move(0,-.39+wave*.29,0);
                break;
            case MODIFICATION_TABLE:
                if (p == SoloMesh.MOVER) spin(8,8.26,5.96,t*4.48,0,1,0);
                break;
            case AMPLIFAB:
                if (p == SoloMesh.MOVER) move(0, .55 * wave, 0);
                break;
            case MASSFAB:
                if (p != SoloMesh.HOT) spin(8, 0, 7, s * t * 5.7, 0, 1, 0);
                break;
            case SIPHON:
                if (p == SoloMesh.MOVER) move(0, wave * 1.45, 0);
                if (p == SoloMesh.MOVER2) move(0, wave * .94, 0);
                break;
            case ROCK_BREAKER:
                if (p == SoloMesh.MOVER) move(0, -1.35 * blow(t), 0);
                break;
            case SIFTER:
                if (p != SoloMesh.HOT) move(s * .56 * Math.sin(t * .47), 0, 0);
                break;
            case ORE_WASHER:
                if (p == SoloMesh.MOVER) spin(8, 8.85, 0, t * 4.4, 0, 0, 1);
                if (p == SoloMesh.MOVER2) move(0, wave * .72, 0);
                break;
            case SKYWELL:
                if (p == SoloMesh.HOT) spin(8, 0, 3.65, t * 4, 0, 1, 0);
                else move(0, .25 + s * .95 * wave, 0);
                break;
            case BENDER:
                if (p == SoloMesh.MOVER) move(0, -1.9 * blow(t), 0);
                break;
            case PRESS:
                if (p == SoloMesh.MOVER) move(0, -2.3 * blow(t), 0);
                break;
            case HAMMER:
                if (p == SoloMesh.MOVER) move(0, -1.4 * blow(t), 0);
                break;
            case COMPRESSOR:
                if (p != SoloMesh.HOT) move(0, -s * .9 * blow(t), 0);
                break;
            case EXTRUDER:
                if (p == SoloMesh.MOVER) spin(8, 8.6, 0, t * 4, 0, 0, 1);
                else move(0, 0, 1.9 * (1 - t / 30 % 1));
                break;
            case LATHE:
                if (p == SoloMesh.MOVER) spin(0, 8.8, 6.4, t * 20, 1, 0, 0);
                break;
            case WIREMILL:
                if (p != SoloMesh.HOT) spin(s > 0 ? 5.6 : 10.4, 10, 0, s * t * 9, 0, 0, 1);
                break;
            case MACERATOR:
                if (p != SoloMesh.HOT) spin(s > 0 ? 5.9 : 10.1, 8.8, 0, s * t * 7 + (s > 0 ? 0 : 22.5), 0, 0, 1);
                break;
            case CUTTER:
                if (p == SoloMesh.MOVER) spin(8, 9, 0, -t * 18, 0, 0, 1);
                break;
            case THERMAL:
                spin(8, 0, 7, t * 16, 0, 1, 0);
                break;
            case MAGNET:
                move(0, s * .7 * wave, 0);
                break;
            case POLARIZER:
                move(0, .3 * wave, 0);
                spin(8, 0, 4.6, t * 4, 0, 1, 0);
                break;
            case ARC:
                if (p == SoloMesh.MOVER) move(0, -.45 + .45 * Math.sin(t * .5), 0);
                break;
            case RECYCLER:
                spin(8, 8.7, 0, -t * 4, 0, 0, 1);
                break;
            case ASSEMBLER:
                if (p == SoloMesh.MOVER) spin(8, 0, 6.4, t * 4, 0, 1, 0);
                else move(0, 0, 0);
                break;
            case CIRCUIT:
                if (p == SoloMesh.MOVER) move(0, -.8 * Math.max(0, Math.sin(t * .3)), 0);
                break;
            case ENGRAVER: // the beam goes with its head
                move(1.6 * Math.sin(t * .09), 0, 1.4 * Math.sin(t * .23));
                break;
            case PRINTER:
                if (p == SoloMesh.MOVER) move(1.4 * Math.sin(t * .15), 0, 0);
                break;
            case CANNER:
                move(0, -.75 * blow(t), 0);
                break;
            case PACKAGER:
                move(s * .55 * (1 + wave), 0, 0);
                break;
            case UNPACKAGER:
                move(0, .5 * wave, 0);
                spin(8, 0, 6, t * 3, 0, 1, 0);
                break;
            case AUTOCLAVE:
                move(0, s * 1.3 * wave, 0);
                break;
            case EXTRACTOR:
                move(0, -1.2 * (t / 20 % 1), 0);
                break;
            case MIXER:
                spin(8, 0, 6.4, t * 11, 0, 1, 0);
                break;
            case ALLOY:
                if (p == SoloMesh.MOVER) spin(8, 10.6, 6.4, 7 * wave, 0, 0, 1);
                break;
            case BATH:
                move(0, .9 * wave, 0);
                break;
            case CENTRIFUGE:
                spin(8, 0, 6.4, t * 22, 0, 1, 0);
                break;
            case COOLER:
                spin(8, 9.5, 0, t * 2, 0, 0, 1);
                break;
            case FREEZER:
                spin(8, 8.8, 0, t * 2, 0, 0, 1);
                break;
            case IMPLOSION:
                if (p == SoloMesh.MOVER) spin(8, 0, 6, t * 9, 0, 1, 0);
                else {
                    double r = 1 - .35 * blow(t);
                    move(8, 8.8, 0);
                    GL11.glScaled(r, r, 1);
                    move(-8, -8.8, 0);
                }
                break;
            case ROLLER:
                if (p != SoloMesh.HOT) spin(0, s > 0 ? 11 : 6.35, 5.4, s * t * 7, 1, 0, 0);
                break;
            case PLATER:
                if (p == SoloMesh.MOVER) move(0, -.7 + .7 * wave, 0);
                break;
            case MOLDER:
                if (p == SoloMesh.MOVER) move(0, -1.5 * blow(t), 0);
                break;
            case WORKTABLE:
                move(0, .25 + .25 * wave, 0);
                break;
            case VAT:
                if (p != SoloMesh.HOT) move(.3 * Math.sin(t * .05 * s), s * .35 * wave, 0);
                break;
            case ALGAE:
                if (p != SoloMesh.HOT) spin(8, 6.2, 0, s * 3 * wave, 0, 0, 1);
                break;
            case APIARY:
                if (p != SoloMesh.HOT) move(s * 1.5 * Math.sin(t * .07), .9 * Math.sin(t * .11 + s), .2 * Math.sin(t * .5));
                break;
            case REGULATOR:
                if (p == SoloMesh.MOVER) move(0, 1.1 * Math.sin(t * .05), 0);
                break;
            case TRANSPOSER:
                if (p != SoloMesh.HOT) spin(8, 8.8, 0, s * t * 4, 0, 0, 1);
                break;
            case INFUSER:
                if (p != SoloMesh.HOT) spin(8, 0, 6, s * t * 5, 0, 1, 0);
                break;
            case ANALYZER:
                if (p == SoloMesh.MOVER) move(0, 1.7 * wave, 0);
                break;
            case REPLICATOR:
                if (p != SoloMesh.HOT) move(0, 0, -s * .8 * wave);
                break;
            case FORESTER:
                if (p == SoloMesh.MOVER) spin(8, 8.6, 0, t * 5, 0, 0, 1);
                if (p == SoloMesh.MOVER2) move(0, .5 * wave, 0);
                break;
            case SPLICER:
                if (p == SoloMesh.MOVER) spin(8, 9, 0, t * 9, 0, 0, 1);
                if (p == SoloMesh.MOVER2) move(0, -1.1 * Math.abs(wave), 0);
                break;
            case SOUL_VESSEL:
                if (p == SoloMesh.MOVER) spin(8, 0, 6.4, t * 3, 0, 1, 0);
                if (p == SoloMesh.MOVER2) move(.35 * Math.sin(t * .06), .5 * wave, 0);
                break;
            case LECTERN: // words that rise, and the quill
                if (p == SoloMesh.MOVER) move(0, .9 * (t / 40 % 1) - .3, 0);
                if (p == SoloMesh.MOVER2) move(1.3 * Math.sin(t * .09), .25 * Math.sin(t * .37), 0);
                break;
            case PAINTER:
                if (p == SoloMesh.MOVER) move(2.1 * wave, .4 * Math.sin(t * .23), 0);
                break;
            case WARD:
                if (p == SoloMesh.MOVER) spin(8, 0, 7, t * 2.2, 0, 1, 0);
                if (p == SoloMesh.MOVER2) move(0, .3 * wave, 0);
                break;
            case CHARGER:
                if (p == SoloMesh.MOVER) spin(8, 0, 5.4, t * 6, 0, 1, 0);
                break;
            case STATION: // they swing on their rail
                if (p != SoloMesh.HOT) move(s * .4 * wave, 0, 0);
                break;
            default: // bubbles
                if (p == SoloMesh.MOVER) move(0, 1.3 * (t / 34 % 1) - .3, 0);
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileSoloMachine b = (TileSoloMachine) te;
        World w = b.getWorldObj();
        if (w == null || BlockSoloMachine.skin == null) return;
        boolean on = b.shownFire;
        double d2 = (x + .5) * (x + .5) + (y + .5) * (y + .5) + (z + .5) * (z + .5);
        if (!on && d2 > 24 * 24) return;
        SoloKind k = (SoloKind) b.kind();
        int f = b.facing(), level = b.shownLevel & 7;
        boolean magic = on && (b.shownLevel & 8) != 0;
        int[][] l = lists(k);
        double time = w.getTotalWorldTime() % 24_000 + partial + (te.xCoord * 7 + te.zCoord * 13 & 63), t = on ? time * (1 + .4 * level) : 0;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5, y, z + .5);
        GL11.glRotatef(f == 3 ? 180 : f == 4 ? 90 : f == 5 ? -90 : 0, 0, 1, 0);
        GL11.glTranslated(-.5, 0, -.5);
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glColor4f(1, 1, 1, 1);
        int light = w.getLightBrightnessForSkyBlocks(te.xCoord, te.yCoord, te.zCoord, 8);
        for (int g = 0; g < 2; g++) {
            boolean any = false;
            for (int p = 1; p < SoloMesh.PARTS; p++) any |= l[p][g] != 0 && visibleFor(b, p, on, magic, level);
            if (!any) continue;
            int bright = g == 0 ? light : 0xF000F0;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, bright & 0xFFFF, bright >> 16);
            for (int p = 1; p < SoloMesh.PARTS; p++) {
                if (l[p][g] == 0 || !visibleFor(b, p, on, magic, level)) continue;
                GL11.glPushMatrix();
                if (on && p != SoloMesh.BOOST) place(k, p, t, b.shownSignal);
                GL11.glCallList(l[p][g]);
                GL11.glPopMatrix();
            }
        }
        if (magic && d2 < 32 * 32) circles(time, Math.max(1, Math.min(3, level)));
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
        if (magic && d2 < 24 * 24) HallFx.soul(te, x, y, z, partial, HallAura.deep(k.colour), 1.03, .3 + .04 * level, 1.7 + .35 * level); // 2.30.0
    }

    /** Magic at work: circles of runes turning over it, one more at each level. */
    private static void circles(double time, int n) {
        Tessellator t = Tessellator.instance;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.02F);
        GL11.glDepthMask(false);
        MachineMesh.bind(MachineMesh.CIRCLE);
        for (int k = 0; k < n; k++) {
            GL11.glPushMatrix();
            GL11.glTranslated(.5, 1.06 + .12 * k, .5);
            GL11.glRotated(90, 1, 0, 0);
            GL11.glRotated(time * (1.4 + k) * (k % 2 == 0 ? 1 : -1) % 360, 0, 0, 1);
            RenderArcaneBoiler.disc(t, .62 - .14 * k, (float) (.65 + .25 * Math.sin(time * .1 + k)));
            GL11.glPopMatrix();
        }
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
    }

    // ---- sparks ---------------------------------------------------------------------------------------------------------

    static void tick(TileSoloMachine b) {
        if (!b.shownFire) return;
        Random r = b.getWorldObj().rand;
        if (r.nextInt(12) != 0) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || p.getDistanceSq(b.xCoord, b.yCoord, b.zCoord) > 24 * 24) return;
        double x = b.xCoord + .2 + .6 * r.nextDouble(), z = b.zCoord + .2 + .6 * r.nextDouble();
        String what;
        if (!(b.kind() instanceof SoloKind)) return; // the large ones have light of their own: HallAura
        if ((b.shownLevel & 8) != 0) what = "witchMagic";
        else switch ((SoloKind) b.kind()) {
            case DEHYDRATOR:
            case STEAM_TURBINE:
                what = "cloud";
                break;
            case COMBUSTION:
            case SEMIFLUID:
                what = "flame";
                break;
            case GAS_TURBINE:
            case TRANSFORMER:
            case ACCUMULATOR:
                what = "enchantmenttable";
                break;
            case SCRUBBER:
                what = "happyVillager";
                break;
            case FURNACE:
            case HEATER:
            case ALLOY:
            case THERMAL:
            case EXTRUDER:
                what = "smoke";
                break;
            case REACTOR:
            case BREWER:
            case DISTILLERY:
                what = "witchMagic";
                break;
            default:
                return;
        }
        b.getWorldObj()
            .spawnParticle(what, x, b.yCoord + 1.02, z, 0, .02, 0);
    }

    // ---- in the chunk, and as an item -------------------------------------------------------------------------------------

    /** Its body, in the chunk's mesh. */
    public static final class InChunk implements ISimpleBlockRenderingHandler {

        @Override
        public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int id, RenderBlocks rb) {
            if (rb.hasOverrideBlockTexture()) { // cracks while it is broken
                rb.setRenderBounds(.02, .02, .02, .98, .94, .98);
                return rb.renderStandardBlock(block, x, y, z);
            }
            TileEntity te = w.getTileEntity(x, y, z);
            int f = te instanceof TileSoloMachine ? ((TileSoloMachine) te).facing() : 2;
            SoloMesh.of(BlockSoloMachine.kind(w, x, y, z))
                .draw(SoloMesh.BODY, f, x, y, z, 2, block.getMixedBrightnessForBlock(w, x, y, z));
            return true;
        }

        @Override
        public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks rb) {
            SoloKind k = SoloKind.at(((BlockSoloMachine) block).page, meta);
            if (k == null) return;
            fresh();
            int n = k.ordinal();
            if (items[n] == 0) {
                items[n] = GLAllocation.generateDisplayLists(1);
                GL11.glNewList(items[n], GL11.GL_COMPILE);
                Tessellator.instance.startDrawingQuads();
                for (int p = 0; p < (com.valier.tweaks.machine.PowerRules.managed(k) || k == SoloKind.DEHYDRATOR || k == SoloKind.PROSPECTOR || k == SoloKind.CROP_MANAGER || k == SoloKind.AMPLIFAB || k == SoloKind.MASSFAB || k == SoloKind.RAY_OVEN || k == SoloKind.FROST_PARLOUR || SoloKind.genetics(k) || SoloKind.salt(k) || k == SoloKind.ITEM_ROUTER || k == SoloKind.RECIPE_FILTER ? SoloMesh.HOT : SoloMesh.BOOST); p++) for (int g = 0; g < 2; g++) SoloMesh.of(k)
                    .draw(p, 3, -.5, -.5, -.5, g, 0);
                Tessellator.instance.draw();
                GL11.glEndList();
            }
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT);
            GL11.glDisable(GL11.GL_LIGHTING); // shaded already
            GL11.glCallList(items[n]);
            GL11.glPopAttrib();
        }

        @Override
        public boolean shouldRender3DInInventory(int id) {
            return true;
        }

        @Override
        public int getRenderId() {
            return BlockSoloMachine.renderId;
        }
    }
}
