package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.story.Dialogues;
import com.kosmoduck.kosmoera.story.HeroType;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.client.Minecraft;

public final class ClientPackets {
    private ClientPackets() {}

    public static void start(Packets.StartCutscene m) {
        ClientCutscene.start(m.id(), new Vec(m.x(), m.y(), m.z()), m.yaw());
    }

    public static void stop() {
        ClientCutscene.stop();
        // сцену отменили до начала: не оставляем чёрный экран
        ClientCutscene.outro = Math.min(ClientCutscene.outro, 15);
    }

    public static void sync(int tick) {
        ClientCutscene.sync(tick);
    }

    public static void blackout(int ticks) {
        ClientCutscene.outro = ticks;
    }

    public static void open(Packets.OpenDialogue m) {
        HeroType hero = HeroType.byIndex(m.hero());
        Dialogues.Node node = Dialogues.node(hero, m.node());
        if (node != null && !ClientCutscene.isActive()) {
            Minecraft.getInstance().setScreen(new DialogueScreen(m.entityId(), hero, node));
        }
    }

    public static void close() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogueScreen) mc.setScreen(null);
    }
}
