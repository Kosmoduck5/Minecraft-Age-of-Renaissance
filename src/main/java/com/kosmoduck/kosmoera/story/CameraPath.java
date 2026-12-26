package com.kosmoduck.kosmoera.story;

import java.util.List;

/**
 * Плавная траектория камеры (сплайн Эрмита). Ключ с cut = true начинает новый план (склейка);
 * в начале и конце каждого плана камера мягко разгоняется и тормозит.
 */
public record CameraPath(List<Key> keys) {
    public record Key(int tick, Vec pos, Vec look, boolean cut) {}
    public record Sample(Vec pos, Vec look) {}

    public boolean isCut(int tick) {
        if (tick == 0) return true;
        for (Key k : keys) if (k.cut() && k.tick() == tick) return true;
        return false;
    }

    public Sample sample(float t) {
        int i = 0;
        while (i + 1 < keys.size() && keys.get(i + 1).tick() <= t) i++;
        Key a = keys.get(i);
        if (t <= a.tick() || i + 1 >= keys.size() || keys.get(i + 1).cut()) return new Sample(a.pos(), a.look());
        Key b = keys.get(i + 1);
        float h = b.tick() - a.tick();
        float s = (t - a.tick()) / h;
        return new Sample(
                hermite(a.pos(), tangent(i, false), b.pos(), tangent(i + 1, false), h, s),
                hermite(a.look(), tangent(i, true), b.look(), tangent(i + 1, true), h, s));
    }

    private Vec tangent(int i, boolean look) {
        boolean shotStart = i == 0 || keys.get(i).cut();
        boolean shotEnd = i + 1 >= keys.size() || keys.get(i + 1).cut();
        if (shotStart || shotEnd) return new Vec(0, 0, 0);
        Key p = keys.get(i - 1), n = keys.get(i + 1);
        Vec d = look ? n.look().sub(p.look()) : n.pos().sub(p.pos());
        return d.scale(1.0 / (n.tick() - p.tick()));
    }

    private static Vec hermite(Vec p0, Vec m0, Vec p1, Vec m1, float h, float s) {
        double s2 = s * s, s3 = s2 * s;
        return p0.scale(2 * s3 - 3 * s2 + 1)
                .add(m0.scale((s3 - 2 * s2 + s) * h))
                .add(p1.scale(-2 * s3 + 3 * s2))
                .add(m1.scale((s3 - s2) * h));
    }
}
