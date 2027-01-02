package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.DragonActor;
import com.kosmoduck.kosmoera.story.Opening;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Детали ванильной модели Дракона со своей анимацией: взмахи, рёв, удар, гибель. */
public class DragonActorRenderer extends EntityRenderer<DragonActor> {
    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/enderdragon/dragon.png");
    private static final ResourceLocation EYES = new ResourceLocation("textures/entity/enderdragon/dragon_eyes.png");

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart neck;
    private final ModelPart body;
    private final ModelPart[] wings;
    private final ModelPart[] tips;
    private final ModelPart[] legs;

    public DragonActorRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart root = context.bakeLayer(ModelLayers.ENDER_DRAGON);
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        neck = root.getChild("neck");
        body = root.getChild("body");
        wings = new ModelPart[]{root.getChild("left_wing"), root.getChild("right_wing")};
        tips = new ModelPart[]{wings[0].getChild("left_wing_tip"), wings[1].getChild("right_wing_tip")};
        legs = new ModelPart[]{root.getChild("left_front_leg"), root.getChild("right_front_leg"),
                root.getChild("left_hind_leg"), root.getChild("right_hind_leg")};
    }

    @Override
    public boolean shouldRender(DragonActor dragon, Frustum frustum, double x, double y, double z) {
        return true; // крылья далеко выходят за рамки хитбокса
    }

    @Override
    public void render(DragonActor dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = dragon.tickCount + partialTick;
        int mode = dragon.getMode();
        boolean perch = mode == Opening.PERCH || mode == Opening.ROAR || mode >= Opening.BREATH;
        float since = age - dragon.modeStart;
        float flap = age * (mode == Opening.DYING ? 0.9F : perch ? 0.12F : 0.3F);
        float shake = mode == Opening.HURT || mode == Opening.DYING ? Mth.sin(age * 2.4F) * 0.08F : 0F;
        float roar = mode == Opening.ROAR || mode == Opening.BREATH ? 1F : mode == Opening.DYING ? 0.7F
                : mode == Opening.BITE ? (since < 5F ? 1.2F : 0F) : Math.max(0F, Mth.sin(age * 0.07F)) * 0.25F;

        for (int side = 0; side < 2; side++) {
            float out = Math.signum(wings[side].x);
            float lift = perch ? 0.55F + Mth.sin(flap) * 0.08F : Mth.sin(flap) * 0.75F + 0.1F;
            float fold = perch ? -1.0F : -(Mth.sin(flap + 2F) + 0.5F) * 0.55F;
            wings[side].xRot = 0.12F - Mth.cos(flap) * 0.18F;
            wings[side].yRot = out * (perch ? 0.55F : 0.22F);
            wings[side].zRot = -out * lift;
            tips[side].zRot = -out * fold;
        }
        for (int i = 0; i < legs.length; i++) {
            legs[i].xRot = perch ? 0.1F : i < 2 ? 1.1F : 0.9F;
        }
        jaw.xRot = 0.1F + roar * 0.7F;

        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180F - Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot())));
        if (mode == Opening.DYING) pose.mulPose(Vector3f.ZP.rotation(shake * 2F + Mth.sin(age * 0.15F) * 0.25F));
        pose.mulPose(Vector3f.XP.rotation(shake));
        pose.scale(-0.8F, -0.8F, 0.8F);
        pose.translate(0, -1.0, -1.5);

        draw(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, mode == Opening.HURT, age, roar, mode, since);
        draw(pose, buffer.getBuffer(RenderType.eyes(EYES)), 0xF000F0, false, age, roar, mode, since);
        if (mode == Opening.DYING) rays(pose, buffer.getBuffer(RenderType.lightning()), Math.min(1F, since / 130F));
        pose.popPose();
        super.render(dragon, yaw, partialTick, pose, buffer, light);
    }

    /** Лучи света из умирающего Дракона, как в самой игре. */
    private static void rays(PoseStack pose, VertexConsumer out, float k) {
        java.util.Random random = new java.util.Random(432L);
        pose.pushPose();
        pose.translate(0, 0.9, 0.5);
        int count = (int) ((k + k * k) * 28F);
        for (int i = 0; i < count; i++) {
            pose.mulPose(Vector3f.XP.rotationDegrees(random.nextFloat() * 360F));
            pose.mulPose(Vector3f.YP.rotationDegrees(random.nextFloat() * 360F));
            pose.mulPose(Vector3f.ZP.rotationDegrees(random.nextFloat() * 360F + k * 90F));
            float length = random.nextFloat() * 10F + 4F + k * 6F;
            float width = random.nextFloat() * 1.2F + 0.5F;
            Matrix4f m = pose.last().pose();
            for (int side = -1; side <= 1; side += 2) {
                out.vertex(m, 0, 0, 0).color(255, 255, 255, 220).endVertex();
                out.vertex(m, -width * side, length, 0).color(220, 60, 255, 0).endVertex();
                out.vertex(m, 0, length, width).color(220, 60, 255, 0).endVertex();
                out.vertex(m, width * side, length, 0).color(220, 60, 255, 0).endVertex();
            }
        }
        pose.popPose();
    }

    private void draw(PoseStack pose, VertexConsumer out, int light, boolean red, float age, float roar, int mode, float since) {
        int overlay = OverlayTexture.pack(0F, red);
        body.render(pose, out, light, overlay);
        for (ModelPart wing : wings) wing.render(pose, out, light, overlay);
        for (ModelPart leg : legs) leg.render(pose, out, light, overlay);

        // шея из сегментов изгибается вверх, в конце голова
        float y = 14F, z = -12F;
        for (int i = 0; i < 5; i++) {
            float bend = Mth.sin(age * 0.12F + i * 0.6F) * 0.12F + i * 0.09F * (0.4F + roar);
            if (mode == Opening.BREATH) bend = -0.04F - i * 0.07F + Mth.sin(age * 0.2F) * 0.05F;
            else if (mode == Opening.BITE) bend = since < 5F ? 0.16F : -0.13F;
            segment(neck, 0, y, z, bend);
            neck.render(pose, out, light, overlay);
            y -= Mth.sin(bend) * 10F;
            z -= Mth.cos(bend) * 10F;
        }
        segment(head, 0, y, z, mode == Opening.BREATH ? 0.25F : -0.1F - roar * 0.25F);
        head.render(pose, out, light, overlay);

        // хвост волнуется
        y = 10F;
        z = 60F;
        float side = 0F;
        for (int i = 0; i < 11; i++) {
            float wave = Mth.sin(age * 0.14F - i * 0.5F);
            segment(neck, side, y, z, 0);
            neck.render(pose, out, light, overlay);
            side += wave * 2.2F;
            y += Mth.cos(age * 0.1F - i * 0.45F) * 1.4F;
            z += 9.5F;
            // удар хвостом: хвост стелется низко и изгибается дугой
            if (mode == Opening.TAIL) {
                side += i * 0.75F;
                if (y < 24F) y += 2.6F;
            }
        }
    }

    private static void segment(ModelPart part, float x, float y, float z, float xRot) {
        part.x = x;
        part.y = y;
        part.z = z;
        part.xRot = xRot;
        part.yRot = 0;
        part.zRot = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(DragonActor dragon) {
        return SKIN;
    }
}
