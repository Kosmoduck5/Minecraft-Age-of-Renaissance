package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.story.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.resources.ResourceLocation;

public class HeroRenderer extends HumanoidMobRenderer<HeroEntity, HeroModel> {
    private final HeroModel wide;
    private final HeroModel slim;

    public HeroRenderer(EntityRendererProvider.Context context) {
        super(context, new HeroModel(context.bakeLayer(JointedMesh.WIDE), false), 0.5F);
        this.wide = this.model;
        this.slim = new HeroModel(context.bakeLayer(JointedMesh.SLIM), true);
        addLayer(new JointedArmorLayer(this, context.getModelSet()));
        addLayer(new ElytraLayer<>(this, context.getModelSet()));
    }

    @Override
    public void render(HeroEntity hero, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        PlayerInfo owner = owner(hero);
        boolean thin = owner != null ? "slim".equals(owner.getModelName()) : hero.getHero().slim;
        this.model = thin ? slim : wide;
        super.render(hero, yaw, partialTick, pose, buffer, light);
    }

    /** Наклон, прыжок и кувырок всего тела вокруг таза. */
    @Override
    protected void setupRotations(HeroEntity hero, PoseStack pose, float age, float bodyYaw, float partialTick) {
        super.setupRotations(hero, pose, age, bodyYaw, partialTick);
        Pose body = HeroAnim.pose(hero, partialTick);
        float pixel = 0.9375F / 16F;
        pose.translate(0, (12 + body.lift) * pixel, 0);
        pose.mulPose(Vector3f.XP.rotation(-body.lean));
        pose.translate(0, -12 * pixel, 0);
    }

    @Override
    protected void scale(HeroEntity hero, PoseStack pose, float partialTick) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected boolean shouldShowName(HeroEntity hero) {
        if (Minecraft.getInstance().screen instanceof DialogueScreen || ClientCutscene.isActive()) return false;
        return super.shouldShowName(hero);
    }

    @Override
    public ResourceLocation getTextureLocation(HeroEntity hero) {
        PlayerInfo owner = owner(hero);
        return owner != null ? owner.getSkinLocation() : HeroSkins.texture(hero.getHero());
    }

    private static PlayerInfo owner(HeroEntity hero) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return hero.getOwner() == null || connection == null ? null : connection.getPlayerInfo(hero.getOwner());
    }
}
