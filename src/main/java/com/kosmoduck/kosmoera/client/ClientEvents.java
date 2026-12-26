package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.KosmoEra;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Во время сцены прячет интерфейс и блокирует управление. */
@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ClientCutscene.clientTick();
        } else if (ClientCutscene.isActive()) {
            Options o = Minecraft.getInstance().options;
            for (KeyMapping key : new KeyMapping[]{o.keyDrop, o.keyInventory, o.keySwapOffhand,
                    o.keyAdvancements, o.keyTogglePerspective}) {
                while (key.consumeClick()) {
                    // нажатие проглатывается, чтобы ничего не выбросить и не открыть
                }
            }
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (ClientCutscene.isActive() && !event.getOverlay().id().getNamespace().equals(KosmoEra.MOD_ID)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (ClientCutscene.isActive()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (ClientCutscene.isActive()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (ClientCutscene.isActive()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMovement(MovementInputUpdateEvent event) {
        if (!ClientCutscene.isActive()) return;
        Input input = event.getInput();
        input.forwardImpulse = 0F;
        input.leftImpulse = 0F;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCutscene.stop();
        ClientCutscene.outro = 0;
    }
}
