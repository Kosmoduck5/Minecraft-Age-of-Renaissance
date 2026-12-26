package com.kosmoduck.kosmoera.story;

/**
 * Поза скелета: повороты костей в радианах (в системе координат модели Minecraft) и положение тела целиком.
 * Отрицательный x у руки — вперёд; положительный x у голени — сгиб колена; отрицательный x у предплечья — сгиб локтя.
 */
public final class Pose {
    public static final int HEAD = 0, BODY = 1, R_ARM = 2, R_FORE = 3, L_ARM = 4, L_FORE = 5,
            R_THIGH = 6, R_SHIN = 7, L_THIGH = 8, L_SHIN = 9, BONES = 10;

    public final float[][] rot = new float[BONES][3];
    /** Подъём всего тела в пикселях модели. */
    public float lift;
    /** Наклон всего тела вперёд вокруг таза. */
    public float lean;

    Pose set(int bone, float x, float y, float z) {
        rot[bone][0] = x;
        rot[bone][1] = y;
        rot[bone][2] = z;
        return this;
    }

    /** Плавный переход между позами. */
    public static Pose mix(Pose a, Pose b, float k) {
        if (k >= 1F) return b;
        Pose out = new Pose();
        for (int i = 0; i < BONES; i++) {
            for (int j = 0; j < 3; j++) out.rot[i][j] = a.rot[i][j] + (b.rot[i][j] - a.rot[i][j]) * k;
        }
        out.lift = a.lift + (b.lift - a.lift) * k;
        // после кувырка наклон равен полному обороту — не «раскручиваем» его обратно
        double from = Math.IEEEremainder(a.lean, Math.PI * 2);
        out.lean = (float) (from + (b.lean - from) * k);
        return out;
    }
}
