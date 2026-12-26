package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.story.Pose;
import com.kosmoduck.kosmoera.story.Poses;
import net.minecraft.util.Mth;

/** Поза героя в данный кадр, с плавным переходом от предыдущего жеста. */
final class HeroAnim {
    private static final float BLEND_TICKS = 5F;

    private HeroAnim() {}

    static Pose pose(HeroEntity hero, float partialTick) {
        float age = hero.tickCount + partialTick;
        float amount = Mth.lerp(partialTick, hero.animationSpeedOld, hero.animationSpeed);
        float swing = hero.animationPosition - hero.animationSpeed * (1F - partialTick);
        float since = Math.max(0F, age - hero.gestureStart);
        Pose now = Poses.sample(hero.getGesture(), since, age, swing, amount);
        if (since >= BLEND_TICKS) return now;
        Pose before = Poses.sample(hero.previousGesture, Math.max(0F, age - hero.previousStart), age, swing, amount);
        return Pose.mix(before, now, since / BLEND_TICKS);
    }
}
