package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Модель игрока с жестами: речь, приветствие, радость. */
public class HeroModel extends PlayerModel<HeroEntity> {
    public HeroModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(HeroEntity hero, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(hero, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        switch (hero.getGesture()) {
            case TALK -> {
                head.xRot += Mth.sin(age * 0.55F) * 0.07F;
                leftArm.xRot = -0.45F + Mth.sin(age * 0.22F) * 0.25F;
                leftArm.zRot = -0.12F;
            }
            case WAVE -> {
                leftArm.xRot = 0F;
                leftArm.zRot = -2.6F + Mth.sin(age * 0.7F) * 0.35F;
            }
            case CHEER -> {
                float bounce = Mth.sin(age * 0.6F) * 0.15F;
                rightArm.zRot = 2.5F + bounce;
                leftArm.zRot = -2.5F - bounce;
                rightArm.xRot = 0F;
                leftArm.xRot = 0F;
            }
            case NONE -> {}
        }
        // второй слой скина должен повторять изменённые части тела
        hat.copyFrom(head);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
    }
}
