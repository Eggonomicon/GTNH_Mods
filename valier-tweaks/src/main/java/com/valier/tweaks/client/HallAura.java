package com.valier.tweaks.client;

import static com.valier.tweaks.client.HallFx.*;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;

import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.TileGrandMachine;

/**
 * 2.30.0: light for every hall at work that has none of its own in {@link HallFx}: a circle of runes on its floor and one
 * over its roof, and what suits its work: wind drawn in, fire, rain, frost, lightning, stars, leaves, runes, dust or a pull
 * into the dark. Magic adds to it at each level; at x4 a beam stands on it and lightning climbs its corners. All of it comes
 * from the time alone, on the player's computer.
 */
final class HallAura {

    private enum Air {
        WIND,
        FIRE,
        WATER,
        FROST,
        SPARK,
        STARS,
        LIFE,
        RUNES,
        DUST,
        DARK
    }

    private static final Map<GrandKind, Air> OF = new EnumMap<>(GrandKind.class);

    static {
        put(Air.WIND, "enchanted_gas_collector arcane_cleanroom zephyr_sanctum gale_mill astral_gas_siphon gale_turbine gale_choir tempest_steam_turbine tempest_choir arcane_vacuum_sifter moonfall_mill");
        put(Air.FIRE, "ember_cokery firebrick_bloomery infernal_furnace arcane_coke_retort crucible_of_alloys duskwood_pyrolyser brimstone_boiler emberfall_exchanger thaumic_heat_exchanger "
            + "cinderheart_engine wyrmheart_engine pitchfire_burner earthfire_retort mantle_well aether_ember_hearth aether_alloy_spire aether_retort skyfire_foundry runic_metalworks "
            + "cinder_manufactory trifold_engine comet_drive starfire_gas_turbine starfire_choir aether_cascade thaumic_solidification_chamber");
        put(Air.WATER, "magical_fluid_shaper arcane_neutralization_basin alchemical_dissolution_tank magical_purification_array rainspire_coolant_tower tideglass_fishery lumen_cistern bloom_basin "
            + "foamglass_cell arcane_fluid_drilling_station aether_eternal_well enchanted_brewery prismatic_fractionator alembic_court aether_oil_cracker aether_cracking_cathedral "
            + "aether_fuel_refinery aether_sparge_tower prismatic_salt_works aether_caustic_engine astral_fractionator thaumic_essentia_smeltery solstice_digester");
        put(Air.FROST, "runic_cryogenic_condenser rime_condenser quench_foundry stillpoint_forge aether_gas_reactor");
        put(Air.SPARK, "runic_polarizer arcane_particle_cyclotron aether_lapotronic_bank aether_switchyard prism_inverter runic_step_tower aether_oxide_cell aether_ray_vault aether_containment_press "
            + "astral_separatorium astral_mnemonic_engine crystal_data_bank runic_pcb_factory arcane_circuit_line runelight_chipworks");
        put(Air.STARS, "stellar_neutron_activator celestial_beam_line astral_material_scanner heliostat_spire sunspire_turbine sunspire_choir astral_turbine astral_choir aether_elevator_relay "
            + "aether_fusion_ring stellar_fuel_chalice aether_harmony_feeder aether_orrery astral_procession astral_prism aurora_atelier astral_worldheart celestial_collider starward_dock "
            + "daystar_array empyrean_crown celestial_crucible aether_wyrm_spire aether_thorium_reactor aether_salt_reactor astral_research_station");
        put(Air.LIFE, "arcane_farm arcane_greenhouse verdant_arboretum bloom_chamber");
        put(Air.DUST, "thaumic_ore_drilling_rig lapidary_works grout_spire astral_vein_loom alchemical_dissection_apparatus aether_implosion_press");
        put(Air.DARK, "void_matter_condenser aether_matter_array waning_vault eclipse_matrix duskbell_arena");
    }

    private HallAura() {}

    private static void put(Air a, String ids) {
        for (String id : ids.split(" ")) {
            GrandKind k = null;
            for (GrandKind q : GrandKind.values()) if (q.id.equals(id)) k = q;
            if (k == null) throw new IllegalArgumentException(id);
            OF.put(k, a);
        }
    }

    /** Shader packs wash a pale colour out to white: the same one, deep. */
    static int deep(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, low = (int) (.8 * Math.min(r, Math.min(g, b)));
        double s = 255.0 / Math.max(1, Math.max(r, Math.max(g, b)) - low);
        return (int) ((r - low) * s) << 16 | (int) ((g - low) * s) << 8 | (int) ((b - low) * s);
    }

    static void draw(TileGrandMachine b, double x, double y, double z, double time) {
        if (!b.shownFire || Minecraft.getMinecraft().gameSettings.particleSetting == 2) return;
        double far = Math.sqrt(x * x + y * y + z * z);
        if (far > 80) return;
        GrandKind k = b.kind();
        int[] c = k.shape.corners(b.facing(), b.length());
        double hx = (c[3] - c[0] + 1) / 2.0, hz = (c[5] - c[2] + 1) / 2.0, high = k.shape.tall(b.length());
        int level = (b.shownLevel & 8) != 0 ? Math.max(1, Math.min(3, b.shownLevel & 7)) : 0, detail = far < 32 ? 2 : far < 56 ? 1 : 0;
        if (Minecraft.getMinecraft().gameSettings.particleSetting == 1) detail = Math.min(detail, 1);
        int near = detail, colour = deep(k.colour);
        double at = time + (b.xCoord * 7 + b.zCoord * 13 & 63);
        light(x + (c[0] + c[3] + 1) / 2.0, y + c[1], z + (c[2] + c[5] + 1) / 2.0, t -> hall(t, OF.getOrDefault(k, Air.RUNES), at, level, near, hx, hz, high, colour));
    }

    /** From the middle of its floor. */
    private static void hall(Tessellator t, Air air, double time, int level, int detail, double hx, double hz, double high, int c) {
        double in = Math.min(hx, hz), out = Math.max(hx, hz), beat = Math.sin(time * .1);
        flat(t, RUNES, 0, 1.07, 0, in * .94, time * (.8 + .4 * level), c, .6 + .1 * level);
        flat(t, GLOW, 0, 1.05, 0, out + .4, 0, c, .28 + .08 * level + .05 * beat);
        flat(t, RUNES, 0, high + .3, 0, in * .62, -time * (1 + .5 * level), c, .55 + .12 * level);
        if (level > 0) {
            wave(t, .06, out + .75 + .06 * beat, .22, c, .5 + .1 * level);
            double p = time * (.012 + .004 * level) % 1;
            wave(t, .07, out * .9 + (2 + level) * p, .5, c, .7 * (1 - p));
            board(t, GLOW, 0, high + .5, 0, in * (.6 + .12 * level) + .15 * beat, c, .3 + .1 * level);
        }
        if (level > 1) {
            tilted(t, RING, high * .55, out + .55, time * 2.1, 24, c, .75);
            tilted(t, RING, high * .55, out + .75, -time * 1.6, 158, 0xFFFFFF, .3);
        }
        if (level > 2) {
            beam(t, 0, high * .8, 0, 16, .34 + .05 * beat, c, .7, time * .03);
            beam(t, 0, high * .8, 0, 16, .1, 0xFFFFFF, .7, time * .05);
            for (int i = 0; i < 3; i++) flat(t, i == 1 ? RING : RUNES, 0, high + 1.5 + 1.7 * i, 0, in * (.6 - .12 * i), (i == 1 ? -2 : 1.6) * time, c, .7 - .15 * i);
        }
        if (detail == 0) return;
        if (level > 2) for (int i = 0; i < 4; i++) corner(t, i, time, hx, hz, high, c, .45);
        int n = (detail == 2 ? 16 : 7) + (detail == 2 ? 9 : 3) * level;
        switch (air) {
            case WIND: // drawn in from all round, up and into the roof
                for (int i = 0; i < n + 8; i++) {
                    double p = part(time, i, .009, level), r = (out + 3.2) * (1 - p) + .25, w = i * 2.4 + p * 6.5, h = .6 + (high + .5) * p * p;
                    board(t, i % 3 == 0 ? WISP : STAR, r * Math.cos(w), h, r * Math.sin(w), (i % 3 == 0 ? .5 : .16) * (1.2 - .6 * p), i % 4 == 0 ? 0xFFFFFF : c, .9 * Math.sin(p * Math.PI));
                }
                for (int i = 0; i < 2 + level; i++) { // long bands of it
                    double w0 = time * .05 + i * 2 * Math.PI / (2 + level);
                    double[] was = null;
                    for (int j = 0; j <= 14; j++) {
                        double p = j / 14.0, r = (out + 2.6) * (1 - p) + .3, w = w0 + p * 4;
                        double[] now = { r * Math.cos(w), 1 + high * p * p, r * Math.sin(w) };
                        if (was != null) line(t, was, now, .07 + .05 * p, c, .5 * Math.sin(p * Math.PI));
                        was = now;
                    }
                }
                break;
            case FIRE:
                for (int i = 0; i < n; i++) { // flames that lick up its sides, and embers over them
                    double p = part(time, i, .016, level), w = i * 2.4, fx = round(w, hx, hz, true), fz = round(w, hx, hz, false);
                    board(t, FLAME, fx, 1.1 + 1.5 * p, fz, .42 * (1 - .6 * p), p < .4 ? 0xFFB028 : 0xFF5A14, .85 * Math.sin(Math.min(1, p + .15) * Math.PI));
                    double q = part(time, i + 50, .008, level), e = i * 1.7 + q * 2;
                    board(t, STAR, in * .8 * noise(i * 3) * Math.cos(e), high * .7 + 4 * q, in * .8 * noise(i * 5) * Math.sin(e), .13 * (1 - q) + .04, i % 2 == 0 ? 0xFFA028 : 0xFF4A10, 1 - q);
                }
                break;
            case WATER:
                for (int i = 0; i < n; i++) {
                    double p = part(time, i, .014, level), w = i * 2.4, fx = round(w, hx, hz, true), fz = round(w, hx, hz, false);
                    if (i % 2 == 0) {
                        board(t, DROP, fx, high * (1 - p * p) + .3, fz, .17, c, .9);
                        if (p > .85) flat(t, SHOCK, fx, 1.1, fz, .6 * (p - .85) / .15, 0, c, (1 - p) / .15);
                    } else board(t, BUBBLE, fx * .8 + .1 * Math.sin(time * .1 + i), 1.2 + (high + .8) * p, fz * .8, .12 + .12 * noise(i), c, Math.sin(p * Math.PI));
                }
                for (int i = 0; i < 2; i++) wave(t, 1.09, in * ((time * .012 + i * .5) % 1), .16, c, .8 * (1 - (time * .012 + i * .5) % 1));
                break;
            case FROST:
                for (int i = 0; i < n + 6; i++) {
                    double p = part(time, i, .005, level), w = i * 2.4 + .6 * Math.sin(time * .02 + i), r = (.3 + 1.0 * noise(i * 7)) * (out + .8);
                    board(t, STAR, r * Math.cos(w), (high + 1.6) * (1 - p), r * Math.sin(w), .13 + .1 * noise(i * 3), i % 3 == 0 ? 0xFFFFFF : c, Math.sin(p * Math.PI));
                }
                break;
            case SPARK:
                for (int i = 0; i < 4; i++) if (i < 2 + level) corner(t, i, time * 1.3 + 40, hx, hz, high, c, .35 + .1 * level);
                for (int i = 0; i < 1 + level; i++) { // over its roof, from side to side
                    long flash = (long) (time / 3) * 31 + i * 7919L;
                    if (noise(flash) > .55) bolt(t, -hx * .7, high, (noise(flash + 1) - .5) * hz, hx * .7, high, (noise(flash + 2) - .5) * hz, flash, .035, c);
                }
                for (int i = 0; i < n; i++) {
                    double p = part(time, i, .012, level), w = i * 2.4;
                    streak(t, round(w, hx, hz, true), 1 + high * p, round(w, hx, hz, false), .06, .7, c, Math.sin(p * Math.PI));
                }
                break;
            case STARS:
                for (int i = 0; i < n; i++) { // on three paths round it, each with a tail
                    int path = i % 3;
                    double w = time * (.018 + .006 * path) * (path == 1 ? -1 : 1) * (1 + .2 * level) + i * 2.4, r = out + .7 + .35 * path, lean = (path - 1) * .45;
                    for (int j = 0; j < (detail == 2 ? 4 : 1); j++) {
                        double q = w - j * .07 * (path == 1 ? -1 : 1);
                        board(t, j == 0 ? STAR : GLOW, r * Math.cos(q), high * .6 + r * lean * Math.cos(q + path), r * Math.sin(q), j == 0 ? .24 : .17 - .03 * j, i % 4 == 0 && j == 0 ? 0xFFFFFF : c, .95 - .22 * j);
                    }
                }
                break;
            case LIFE:
                for (int i = 0; i < n; i++) {
                    double p = part(time, i, .006, level), w = i * 2.4 + p * 5, r = out * (.5 + .7 * noise(i * 7)) + .4;
                    tumble(t, i % 2 == 0 ? PETAL : LEAF, r * Math.cos(w), .8 + (high + 1) * p, r * Math.sin(w), .17, time * .08 + i, i % 2 == 0 ? 0xFF4FA0 : 0x48E030, Math.sin(p * Math.PI));
                }
                break;
            case DUST:
                for (int i = 0; i < n; i++) { // thrown up, and falling round it
                    double p = part(time, i, .013, level), w = i * 2.4, r = in * .3 + (out + .6) * p, h = high * .5 + 5.5 * p - 6.5 * p * p + 1;
                    board(t, STAR, r * Math.cos(w), Math.max(.2, h), r * Math.sin(w), .15, i % 3 == 0 ? 0xFFC03C : c, 1 - p * p);
                }
                wave(t, 1.09, in * (.4 + .6 * (time * .03 % 1)), .2, 0xFFA030, .7 * (1 - time * .03 % 1));
                break;
            case DARK:
                for (int i = 0; i < n + 8; i++) { // all of it falls in
                    double p = part(time, i, .01, level), r = (out + 2.4) * (1 - p) * (1 - p), w = i * 2.4 + p * 8, h = high * .6 + (noise(i * 5) - .5) * 5 * (1 - p);
                    board(t, STAR, r * Math.cos(w), h, r * Math.sin(w), .2 * (1 - .5 * p), i % 4 == 0 ? 0xFF40C8 : c, Math.sin(p * Math.PI));
                }
                flat(t, SHOCK, 0, high * .6, 0, (out + 1.6) * (1 - time * .015 % 1), 0, c, .8 * (time * .015 % 1));
                break;
            default: // signs that climb round it
                for (int i = 0; i < n; i++) {
                    double p = part(time, i, .005, level), w = i * 2.4 + p * 4, r = out + .45;
                    board(t, RUNE + i % 8, r * Math.cos(w), .9 + (high + .6) * p, r * Math.sin(w), .24, i % 4 == 0 ? 0xFFB44A : c, .95 * Math.sin(p * Math.PI));
                }
        }
    }

    /** How far that one is on its way, 0 to 1; faster on magic. */
    private static double part(double time, int i, double speed, int level) {
        return (time * speed * (.7 + .6 * noise(i * 3L)) * (1 + .25 * level) + noise(i * 11L + 5)) % 1;
    }

    /** A place on the edge of its floor. */
    private static double round(double w, double hx, double hz, boolean x) {
        double s = Math.sin(w), c = Math.cos(w), k = 1 / Math.max(Math.abs(c), Math.abs(s));
        return (x ? c * hx : s * hz) * k;
    }

    /** Lightning that climbs one of its corners now and then. */
    private static void corner(Tessellator t, int i, double time, double hx, double hz, double high, int c, double often) {
        long flash = (long) (time / 3) * 31 + i * 7919L;
        if (noise(flash) > often) return;
        double x = (i & 1) == 0 ? hx : -hx, z = (i & 2) == 0 ? hz : -hz;
        bolt(t, x, 1, z, x * .35, high + .6, z * .35, flash, .04, c);
    }
}
