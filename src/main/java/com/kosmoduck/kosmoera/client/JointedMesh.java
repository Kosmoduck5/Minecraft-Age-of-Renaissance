package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.KosmoEra;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Модель игрока, у которой руки и ноги разрезаны пополам: появляются локти и колени. */
final class JointedMesh {
    static final ModelLayerLocation WIDE = layer("hero");
    static final ModelLayerLocation SLIM = layer("hero_slim");
    static final ModelLayerLocation ARMOR_HEAD = layer("armor_head");
    static final ModelLayerLocation ARMOR_CHEST = layer("armor_chest");
    static final ModelLayerLocation ARMOR_LEGS = layer("armor_legs");
    static final ModelLayerLocation ARMOR_FEET = layer("armor_feet");

    private JointedMesh() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(KosmoEra.id(name), "main");
    }

    static LayerDefinition body(boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        PartDefinition root = mesh.getRoot();
        float w = slim ? 3 : 4;
        float armY = slim ? 2.5F : 2F;
        float rx = slim ? -2 : -3;
        float fore = slim ? 0.5F : 1F;
        CubeDeformation none = CubeDeformation.NONE;
        CubeDeformation outer = new CubeDeformation(0.25F);

        limb(root, "right_arm", -5, armY, rx, -2, w, -fore, 4, 40, 16, none, false, true);
        limb(root, "right_sleeve", -5, armY, rx, -2, w, -fore, 4, 40, 32, outer, false, true);
        limb(root, "left_arm", 5, armY, -1, -2, w, fore, 4, 32, 48, none, false, true);
        limb(root, "left_sleeve", 5, armY, -1, -2, w, fore, 4, 48, 48, outer, false, true);
        limb(root, "right_leg", -1.9F, 12, -2, 0, 4, 0, 6, 0, 16, none, false, true);
        limb(root, "right_pants", -1.9F, 12, -2, 0, 4, 0, 6, 0, 32, outer, false, true);
        limb(root, "left_leg", 1.9F, 12, -2, 0, 4, 0, 6, 16, 48, none, false, true);
        limb(root, "left_pants", 1.9F, 12, -2, 0, 4, 0, 6, 0, 48, outer, false, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Конечность из двух половин: верхняя в самой части, нижняя в дочерней "fore".
     * Плоская пластина на конце берёт с развёртки настоящую ладонь или подошву.
     */
    private static void limb(PartDefinition root, String name, float px, float py, float x, float top, float w,
                             float foreX, float foreY, int u, int v, CubeDeformation inflate, boolean mirror,
                             boolean upper) {
        CubeListBuilder first = CubeListBuilder.create();
        if (upper) first.texOffs(u, v).mirror(mirror).addBox(x, top, -2, w, 6, 4, inflate);
        PartDefinition part = root.addOrReplaceChild(name, first, PartPose.offset(px, py, 0));
        CubeListBuilder second = CubeListBuilder.create()
                .texOffs(u, v + 6).mirror(mirror).addBox(x - foreX, 0, -2, w, 6, 4, inflate);
        if (inflate == CubeDeformation.NONE) {
            second.texOffs(u, v).addBox(x - foreX, 6.01F, -2, w, 0, 4);
        }
        part.addOrReplaceChild("fore", second, PartPose.offset(foreX, foreY, 0));
    }

    static LayerDefinition armorHead() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(1F))
                .texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(1.5F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition armorChest() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation d = new CubeDeformation(1F);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, d), PartPose.ZERO);
        limb(root, "right_arm", -5, 2, -3, -2, 4, -1, 4, 40, 16, d, false, true);
        limb(root, "left_arm", 5, 2, -1, -2, 4, 1, 4, 40, 16, d, true, true);
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition armorLegs() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation d = new CubeDeformation(0.5F);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, d), PartPose.ZERO);
        limb(root, "right_leg", -1.9F, 12, -2, 0, 4, 0, 6, 0, 16, d, false, true);
        limb(root, "left_leg", 1.9F, 12, -2, 0, 4, 0, 6, 0, 16, d, true, true);
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition armorFeet() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation d = new CubeDeformation(0.9F);
        limb(root, "right_leg", -1.9F, 12, -2, 0, 4, 0, 6, 0, 16, d, false, false);
        limb(root, "left_leg", 1.9F, 12, -2, 0, 4, 0, 6, 0, 16, d, true, false);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
