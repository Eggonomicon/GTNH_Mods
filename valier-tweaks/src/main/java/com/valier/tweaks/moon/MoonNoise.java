package com.valier.tweaks.moon;

import java.util.Random;

/** Seeded 2D gradient noise (classic Perlin), about -1 to 1, for the Moon's terrain (2.6.0). */
public final class MoonNoise {

    private final int[] perm = new int[512];
    private final double[] gx = new double[256], gz = new double[256];

    public MoonNoise(long seed) {
        Random r = new Random(seed);
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;
        for (int i = 255; i > 0; i--) {
            int j = r.nextInt(i + 1), t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
        for (int i = 0; i < 256; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            gx[i] = Math.cos(a);
            gz[i] = Math.sin(a);
        }
    }

    public double noise(double x, double z) {
        int x0 = floor(x), z0 = floor(z);
        double fx = x - x0, fz = z - z0;
        int xi = x0 & 255, zi = z0 & 255;
        double n00 = dot(perm[xi + perm[zi]], fx, fz);
        double n10 = dot(perm[xi + 1 + perm[zi]], fx - 1, fz);
        double n01 = dot(perm[xi + perm[zi + 1]], fx, fz - 1);
        double n11 = dot(perm[xi + 1 + perm[zi + 1]], fx - 1, fz - 1);
        double u = fade(fx), v = fade(fz);
        double a = n00 + u * (n10 - n00), b = n01 + u * (n11 - n01);
        return (a + v * (b - a)) * 1.41;
    }

    /** Octaves of noise, each twice as fine and half as strong, scaled back to about -1 to 1. */
    public double fbm(double x, double z, int octaves) {
        double sum = 0, amp = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x, z) * amp;
            norm += amp;
            amp *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return sum / norm;
    }

    /** Ridged octaves, 0 to 1: sharp crests where the noise crosses zero. */
    public double ridged(double x, double z, int octaves) {
        double sum = 0, amp = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            double n = 1 - Math.abs(noise(x, z));
            sum += n * n * amp;
            norm += amp;
            amp *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return sum / norm;
    }

    private double dot(int h, double x, double z) {
        return gx[h] * x + gz[h] * z;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }
}
