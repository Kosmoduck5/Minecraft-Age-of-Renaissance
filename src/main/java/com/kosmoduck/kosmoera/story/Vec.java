package com.kosmoduck.kosmoera.story;

/** Точка в координатах сцены: x = вправо, y = вверх, z = вперёд (от взгляда игрока). */
public record Vec(double x, double y, double z) {
    public Vec add(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }
    public Vec sub(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
    public Vec scale(double k) { return new Vec(x * k, y * k, z * k); }
    public double length() { return Math.sqrt(x * x + y * y + z * z); }
}
