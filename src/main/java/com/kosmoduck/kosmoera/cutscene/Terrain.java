package com.kosmoduck.kosmoera.cutscene;

/** Плавный шум для естественного рельефа: соседние клетки отличаются чуть-чуть. */
final class Terrain {
    private Terrain() {}

    private static double lattice(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    /** Значение 0..1; scale — размер «холмика» в блоках. */
    static double value(int x, int z, int scale, int seed) {
        double fx = (double) x / scale, fz = (double) z / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double a = smooth(fx - ix), b = smooth(fz - iz);
        double top = lattice(ix, iz, seed) * (1 - a) + lattice(ix + 1, iz, seed) * a;
        double bottom = lattice(ix, iz + 1, seed) * (1 - a) + lattice(ix + 1, iz + 1, seed) * a;
        return top * (1 - b) + bottom * b;
    }

    static double smooth(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }
}
