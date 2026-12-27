package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.registry.ModEntities;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.HERO.get(), HeroRenderer::new);
        event.registerEntityRenderer(ModEntities.DRAGON.get(), DragonActorRenderer::new);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(JointedMesh.WIDE, () -> JointedMesh.body(false));
        event.registerLayerDefinition(JointedMesh.SLIM, () -> JointedMesh.body(true));
        event.registerLayerDefinition(JointedMesh.ARMOR_HEAD, JointedMesh::armorHead);
        event.registerLayerDefinition(JointedMesh.ARMOR_CHEST, JointedMesh::armorChest);
        event.registerLayerDefinition(JointedMesh.ARMOR_LEGS, JointedMesh::armorLegs);
        event.registerLayerDefinition(JointedMesh.ARMOR_FEET, JointedMesh::armorFeet);
    }

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("cutscene", CutsceneOverlay::render);
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> HeroSkins.clear());
    }
}
