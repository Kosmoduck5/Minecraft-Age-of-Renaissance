package com.kosmoduck.kosmoera.story;

import static com.kosmoduck.kosmoera.story.Pose.*;

/** Все анимации актёров. t — тики с начала жеста; swing и amount — фаза и сила шага из игры. */
public final class Poses {
    private Poses() {}

    public static Pose sample(Gesture gesture, float t, float age, float swing, float amount) {
        Pose p = locomotion(swing, Math.min(1F, amount), age);
        switch (gesture) {
            case NONE -> {}
            case TALK -> {
                p.rot[HEAD][0] += sin(age * 0.55F) * 0.07F;
                p.set(L_ARM, -0.35F, 0, -0.14F);
                p.set(L_FORE, -1.15F + sin(age * 0.25F) * 0.35F, 0, 0);
            }
            case WAVE -> {
                p.set(L_ARM, -0.1F, 0, -2.2F);
                p.set(L_FORE, 0, 0, -0.45F + sin(t * 0.75F) * 0.55F);
                p.rot[HEAD][2] = -0.08F;
            }
            case CHEER -> {
                float hop = Math.abs(sin(t * 0.33F));
                p.lift = hop * 6F;
                p.set(R_ARM, -0.15F, 0, 2.5F + hop * 0.2F).set(R_FORE, 0, 0, 0.45F - hop * 0.3F);
                p.set(L_ARM, -0.15F, 0, -2.5F - hop * 0.2F).set(L_FORE, 0, 0, -0.45F + hop * 0.3F);
                crouch(p, (1 - hop) * 0.45F);
                p.rot[HEAD][0] -= 0.15F;
            }
            case SURPRISE -> {
                float jolt = t < 8 ? sin(t / 8F * (float) Math.PI) : 0;
                p.lift = jolt * 3F;
                p.lean = -0.14F;
                p.rot[R_THIGH][0] += 0.14F;
                p.rot[L_THIGH][0] += 0.14F;
                p.set(R_ARM, -0.55F, 0, 0.55F).set(R_FORE, -1.6F, 0, 0);
                p.set(L_ARM, -0.55F, 0, -0.55F).set(L_FORE, -1.6F, 0, 0);
                p.rot[HEAD][0] -= 0.18F;
            }
            case HUG -> {
                float pat = sin(t * 0.5F) * 0.1F;
                p.lean = 0.13F;
                p.rot[R_THIGH][0] -= 0.13F;
                p.rot[L_THIGH][0] -= 0.13F;
                p.set(R_ARM, -1.45F, -0.15F, 0.25F).set(R_FORE, -0.15F, 0, -1.0F - pat);
                p.set(L_ARM, -1.25F, 0.15F, -0.25F).set(L_FORE, -0.15F, 0, 1.0F);
                p.set(HEAD, 0.12F, 0, 0.22F);
            }
            // натяг: прямая рука с луком вперёд, вторая кисть идёт к подбородку, локоть на уровне стрелы
            case AIM_BOW -> {
                float k = Math.min(1F, t / 20F);
                p.set(R_ARM, -1.5708F, -0.12F, 0).set(R_FORE, 0, 0, 0);
                p.set(L_ARM, lerp(-1.55F, DRAW[0], k), lerp(0.55F, DRAW[1], k), lerp(0, DRAW[2], k));
                p.set(L_FORE, lerp(-0.15F, DRAW[3], k), 0, lerp(0.1F, DRAW[4], k));
                p.set(R_THIGH, -0.18F, 0, 0.08F).set(L_THIGH, 0.2F, 0, -0.08F);
                p.set(R_SHIN, 0.12F, 0, 0).set(L_SHIN, 0, 0, 0);
            }
            case STRIKE -> {
                float c = t % 16F;
                float swingArm = c < 7 ? ease(c / 7F) : c < 10 ? 1 - ease((c - 7) / 3F) : 0;
                float follow = c >= 7 && c < 16 ? sin((c - 7) / 9F * (float) Math.PI) : 0;
                p.set(R_ARM, -0.5F - swingArm * 2.2F, -0.15F, 0.12F).set(R_FORE, -0.35F - swingArm * 1.1F, 0, 0);
                p.set(L_ARM, -0.7F, 0.35F, -0.2F).set(L_FORE, -1.3F, 0, 0);
                p.lean = follow * 0.22F - swingArm * 0.08F;
                p.set(R_THIGH, 0.3F, 0, 0.06F).set(L_THIGH, -0.45F, 0, -0.06F);
                p.set(R_SHIN, 0.15F, 0, 0).set(L_SHIN, 0.45F, 0, 0);
            }
            case BUILD -> {
                float place = Math.max(0, sin(t * 0.7F));
                p.set(R_ARM, -0.85F - place * 0.45F, -0.1F, 0.06F).set(R_FORE, -1.0F + place * 0.75F, 0, 0);
                p.set(L_ARM, -0.35F, 0, -0.14F).set(L_FORE, -0.7F, 0, 0);
                p.rot[HEAD][0] += 0.3F;
                crouch(p, 0.4F);
                p.lean = 0.16F;
                p.rot[R_THIGH][0] -= 0.16F;
                p.rot[L_THIGH][0] -= 0.16F;
            }
            // уклонение кувырком: сгруппироваться и сделать полный оборот
            case ROLL -> {
                float k = Math.min(1F, t / 14F);
                float tuck = sin(k * (float) Math.PI);
                p.lean = ease(k) * (float) (Math.PI * 2);
                p.lift = -tuck * 5F;
                p.set(R_ARM, -1.3F * tuck, 0, 0.1F).set(L_ARM, -1.3F * tuck, 0, -0.1F);
                p.set(R_FORE, -1.6F * tuck, 0, 0).set(L_FORE, -1.6F * tuck, 0, 0);
                p.set(R_THIGH, -1.9F * tuck, 0, 0).set(L_THIGH, -1.7F * tuck, 0, 0);
                p.set(R_SHIN, 2.1F * tuck, 0, 0).set(L_SHIN, 2.2F * tuck, 0, 0);
                p.rot[HEAD][0] += 0.45F * tuck;
            }
            // замах из-за плеча и бросок
            case THROW -> {
                float back = ease(clamp(t / 7F));
                float go = ease(clamp((t - 8F) / 5F));
                p.set(R_ARM, lerp(-0.2F, -2.9F, back) + go * 2.2F, -0.1F, 0.15F);
                p.set(R_FORE, -1.2F * back + go * 1.1F, 0, 0);
                p.set(L_ARM, -1.2F, 0.2F, -0.1F);
                p.lean = -0.12F * back + 0.35F * go;
                p.set(R_THIGH, 0.3F, 0, 0.05F).set(L_THIGH, -0.35F, 0, -0.05F);
            }
            // удар в прыжке: оружие над головой двумя руками и рубящий замах вниз
            case LEAP -> {
                float up = ease(clamp(t / 8F));
                float down = ease(clamp((t - 11F) / 4F));
                float arm = lerp(-0.4F, -3.0F, up) + down * 2.4F;
                p.set(R_ARM, arm, -0.25F, 0).set(L_ARM, arm, 0.25F, 0);
                p.set(R_FORE, -0.5F * (1 - down), 0, 0).set(L_FORE, -0.5F * (1 - down), 0, 0);
                p.lean = -0.25F * up + 0.6F * down;
                p.set(R_THIGH, -0.9F, 0, 0).set(L_THIGH, -0.2F, 0, 0);
                p.set(R_SHIN, 1.4F, 0, 0).set(L_SHIN, 1.1F, 0, 0);
            }
            // отлетел от удара: на спине, потом поднимается
            case KNOCKED -> {
                float k = ease(clamp(t / 7F)) * (1 - ease(clamp((t - 30F) / 14F)));
                p.lean = -1.5F * k;
                p.lift = -10F * k;
                p.set(R_ARM, -0.5F * k, 0, 1.4F * k).set(L_ARM, -0.5F * k, 0, -1.4F * k);
                p.set(R_THIGH, -0.5F * k, 0, 0.15F * k).set(L_THIGH, -0.2F * k, 0, -0.15F * k);
                p.set(R_SHIN, 0.9F * k, 0, 0).set(L_SHIN, 0.3F * k, 0, 0);
                p.rot[HEAD][0] += 0.4F * k;
            }
        }
        return p;
    }

    /** Углы натягивающей руки: подобраны так, чтобы кисть оказалась у подбородка. */
    static final float[] DRAW = {-1.67F, 0.01F, -0.94F, -0.90F, 0.91F};

    private static Pose locomotion(float swing, float amount, float age) {
        Pose p = new Pose();
        float phase = swing * 0.6662F;
        float run = clamp((amount - 0.4F) / 0.35F);
        float legs = cos(phase) * 1.0F * amount;
        float bend = (0.7F + 1.1F * run) * Math.min(1F, amount * 2.2F);
        p.set(R_THIGH, legs, 0, 0.01F).set(L_THIGH, -legs, 0, -0.01F);
        p.set(R_SHIN, Math.max(0, sin(phase)) * bend, 0, 0).set(L_SHIN, Math.max(0, -sin(phase)) * bend, 0, 0);
        float breath = sin(age * 0.07F) * 0.04F;
        float arms = -cos(phase) * (0.8F + 0.4F * run) * amount;
        p.set(R_ARM, arms, 0, 0.05F + breath).set(L_ARM, -arms, 0, -0.05F - breath);
        float elbow = -0.12F - 0.35F * amount - 1.1F * run;
        p.set(R_FORE, elbow, 0, 0).set(L_FORE, elbow, 0, 0);
        p.lean = 0.24F * run;
        p.rot[R_THIGH][0] -= p.lean;
        p.rot[L_THIGH][0] -= p.lean;
        p.rot[HEAD][0] -= p.lean * 0.7F;
        p.lift = Math.abs(sin(phase)) * 1.6F * run;
        return p;
    }

    /** Присед: бёдра вперёд, колени назад, таз опускается, стопы остаются на земле. */
    private static void crouch(Pose p, float angle) {
        p.rot[R_THIGH][0] -= angle;
        p.rot[L_THIGH][0] -= angle;
        p.rot[R_SHIN][0] += angle * 2;
        p.rot[L_SHIN][0] += angle * 2;
        p.lift -= 12F * (1 - cos(angle));
    }

    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }
    private static float lerp(float a, float b, float k) { return a + (b - a) * k; }
    private static float ease(float k) { return k * k * (3 - 2 * k); }
}
