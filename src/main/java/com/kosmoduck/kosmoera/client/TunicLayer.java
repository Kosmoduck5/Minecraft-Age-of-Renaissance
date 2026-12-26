package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

class TunicLayer extends RenderLayer<HeroEntity, HeroModel> {
    private static final ResourceLocation LEATHER = new ResourceLocation("textures/models/armor/leather_layer_1.png");
    private static final ResourceLocation TRIM = new ResourceLocation("textures/models/armor/leather_layer_1_overlay.png");
    private final HumanoidModel<HeroEntity> tunic;

    TunicLayer(RenderLayerParent<HeroEntity, HeroModel> parent, HumanoidModel<HeroEntity> tunic) {
        super(parent);
        this.tunic = tunic;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, HeroEntity hero, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (hero.isInvisible() || !HeroSkins.needsTunic(hero.getHero())) return;
        getParentModel().copyPropertiesTo(tunic);
        tunic.setAllVisible(false);
        tunic.body.visible = true;
        tunic.rightArm.visible = true;
        tunic.leftArm.visible = true;
        int c = hero.getHero().color;
        draw(pose, buffer.getBuffer(RenderType.armorCutoutNoCull(LEATHER)), light,
                (c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
        draw(pose, buffer.getBuffer(RenderType.armorCutoutNoCull(TRIM)), light, 1F, 1F, 1F);
    }

    private void draw(PoseStack pose, VertexConsumer vertices, int light, float r, float g, float b) {
        tunic.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY, r, g, b, 1F);
    }
}
