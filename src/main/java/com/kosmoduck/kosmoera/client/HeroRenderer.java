package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class HeroRenderer extends HumanoidMobRenderer<HeroEntity, HeroModel> {
    private final HeroModel wide;
    private final HeroModel slim;

    public HeroRenderer(EntityRendererProvider.Context context) {
        super(context, new HeroModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wide = this.model;
        this.slim = new HeroModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<HeroEntity>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<HeroEntity>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR))));
        addLayer(new TunicLayer(this, new HumanoidModel<HeroEntity>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR))));
    }

    @Override
    public void render(HeroEntity hero, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        this.model = hero.getHero().slim ? slim : wide;
        this.model.rightArmPose = hero.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(hero, yaw, partialTick, pose, buffer, light);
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
        return HeroSkins.texture(hero.getHero());
    }
}
