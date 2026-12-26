package com.kosmoduck.kosmoera.story;

/** Сцена, привязанная к позиции и взгляду игрока: локальные координаты -> мировые. */
public record Stage(Vec origin, float yaw) {
    public Vec toWorld(Vec l) {
        double r = Math.toRadians(yaw), sin = Math.sin(r), cos = Math.cos(r);
        return new Vec(origin.x() - cos * l.x() - sin * l.z(),
                origin.y() + l.y(),
                origin.z() - sin * l.x() + cos * l.z());
    }

    public float worldYaw(float localYaw) { return yaw + localYaw; }

    public static float yawTo(Vec from, Vec to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x() - from.x()), to.z() - from.z()));
    }

    public static float pitchTo(Vec from, Vec to) {
        Vec d = to.sub(from);
        return (float) -Math.toDegrees(Math.atan2(d.y(), Math.sqrt(d.x() * d.x() + d.z() * d.z())));
    }
}
