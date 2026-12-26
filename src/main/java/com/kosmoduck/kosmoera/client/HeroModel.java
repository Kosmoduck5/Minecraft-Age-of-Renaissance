package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.story.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;

/** Модель игрока с локтями и коленями. */
public class HeroModel extends PlayerModel<HeroEntity> {
    final ModelPart rightFore;
    final ModelPart leftFore;
    final ModelPart rightShin;
    final ModelPart leftShin;
    private final ModelPart[] followers;

    public HeroModel(ModelPart root, boolean slim) {
        super(root, slim);
        rightFore = rightArm.getChild("fore");
        leftFore = leftArm.getChild("fore");
        rightShin = rightLeg.getChild("fore");
        leftShin = leftLeg.getChild("fore");
        followers = new ModelPart[]{rightSleeve.getChild("fore"), leftSleeve.getChild("fore"),
                rightPants.getChild("fore"), leftPants.getChild("fore")};
    }

    @Override
    public void setupAnim(HeroEntity hero, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(hero, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        Pose p = HeroAnim.pose(hero, age - hero.tickCount);
        head.xRot += p.rot[Pose.HEAD][0];
        head.yRot += p.rot[Pose.HEAD][1];
        head.zRot = p.rot[Pose.HEAD][2];
        apply(body, p.rot[Pose.BODY]);
        apply(rightArm, p.rot[Pose.R_ARM]);
        apply(leftArm, p.rot[Pose.L_ARM]);
        apply(rightFore, p.rot[Pose.R_FORE]);
        apply(leftFore, p.rot[Pose.L_FORE]);
        apply(rightLeg, p.rot[Pose.R_THIGH]);
        apply(leftLeg, p.rot[Pose.L_THIGH]);
        apply(rightShin, p.rot[Pose.R_SHIN]);
        apply(leftShin, p.rot[Pose.L_SHIN]);
        // второй слой скина повторяет все части и суставы
        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        rightPants.copyFrom(rightLeg);
        leftPants.copyFrom(leftLeg);
        followers[0].copyFrom(rightFore);
        followers[1].copyFrom(leftFore);
        followers[2].copyFrom(rightShin);
        followers[3].copyFrom(leftShin);
    }

    private static void apply(ModelPart part, float[] rot) {
        part.xRot = rot[0];
        part.yRot = rot[1];
        part.zRot = rot[2];
    }

    /** Предмет в руке следует за предплечьем. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        ModelPart arm = side == HumanoidArm.RIGHT ? rightArm : leftArm;
        ModelPart fore = side == HumanoidArm.RIGHT ? rightFore : leftFore;
        arm.translateAndRotate(pose);
        fore.translateAndRotate(pose);
        pose.translate(-fore.x / 16F, -fore.y / 16F, -fore.z / 16F);
    }
}
