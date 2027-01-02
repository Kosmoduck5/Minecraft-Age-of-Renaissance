package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

/** Броня, которая сгибается вместе с суставами. Ещё рисует цветную тунику героям без скина. */
class JointedArmorLayer extends RenderLayer<HeroEntity, HeroModel> {
    private final ModelPart head;
    private final ModelPart chest;
    private final ModelPart legs;
    private final ModelPart feet;

    JointedArmorLayer(RenderLayerParent<HeroEntity, HeroModel> parent, EntityModelSet models) {
        super(parent);
        head = models.bakeLayer(JointedMesh.ARMOR_HEAD);
        chest = models.bakeLayer(JointedMesh.ARMOR_CHEST);
        legs = models.bakeLayer(JointedMesh.ARMOR_LEGS);
        feet = models.bakeLayer(JointedMesh.ARMOR_FEET);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, HeroEntity hero, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (hero.isInvisible()) return;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = hero.getItemBySlot(slot);
            if (stack.getItem() instanceof ArmorItem armor) {
                String base = "textures/models/armor/" + armor.getMaterial().getName()
                        + (slot == EquipmentSlot.LEGS ? "_layer_2" : "_layer_1");
                if (armor instanceof DyeableLeatherItem dye) {
                    draw(slot, pose, buffer, light, base + ".png", dye.getColor(stack));
                    draw(slot, pose, buffer, light, base + "_overlay.png", 0xFFFFFF);
                } else {
                    draw(slot, pose, buffer, light, base + ".png", 0xFFFFFF);
                }
                if (stack.hasFoil()) draw(slot, pose, buffer, light, null, 0xFFFFFF);
            } else if (slot == EquipmentSlot.CHEST && hero.getOwner() == null && HeroSkins.needsTunic(hero.getHero())) {
                draw(slot, pose, buffer, light, "textures/models/armor/leather_layer_1.png", hero.getHero().color);
                draw(slot, pose, buffer, light, "textures/models/armor/leather_layer_1_overlay.png", 0xFFFFFF);
            }
        }
    }

    private void draw(EquipmentSlot slot, PoseStack pose, MultiBufferSource buffer, int light, String texture, int color) {
        VertexConsumer out = buffer.getBuffer(texture == null ? RenderType.armorEntityGlint()
                : RenderType.armorCutoutNoCull(new ResourceLocation(texture)));
        HeroModel m = getParentModel();
        switch (slot) {
            case HEAD -> part(head.getChild("head"), m.head, null, pose, out, light, color);
            case CHEST -> {
                part(chest.getChild("body"), m.body, null, pose, out, light, color);
                part(chest.getChild("right_arm"), m.rightArm, m.rightFore, pose, out, light, color);
                part(chest.getChild("left_arm"), m.leftArm, m.leftFore, pose, out, light, color);
            }
            case LEGS -> {
                part(legs.getChild("body"), m.body, null, pose, out, light, color);
                part(legs.getChild("right_leg"), m.rightLeg, m.rightShin, pose, out, light, color);
                part(legs.getChild("left_leg"), m.leftLeg, m.leftShin, pose, out, light, color);
            }
            case FEET -> {
                part(feet.getChild("right_leg"), m.rightLeg, m.rightShin, pose, out, light, color);
                part(feet.getChild("left_leg"), m.leftLeg, m.leftShin, pose, out, light, color);
            }
            default -> {}
        }
    }

    private static void part(ModelPart mine, ModelPart source, ModelPart sourceFore, PoseStack pose,
                             VertexConsumer out, int light, int color) {
        mine.copyFrom(source);
        if (sourceFore != null) mine.getChild("fore").copyFrom(sourceFore);
        mine.render(pose, out, light, OverlayTexture.NO_OVERLAY,
                (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1F);
    }
}
