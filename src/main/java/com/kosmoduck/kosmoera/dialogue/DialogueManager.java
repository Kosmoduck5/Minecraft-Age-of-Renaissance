package com.kosmoduck.kosmoera.dialogue;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.cutscene.CutsceneManager;
import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.network.ModNetwork;
import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.story.Dialogues;
import com.kosmoduck.kosmoera.story.Gesture;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Сервер хранит, где игрок в разговоре, и проверяет каждый выбор. */
@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class DialogueManager {
    private record Talk(int entityId, String node) {}

    private static final Map<UUID, Talk> TALKS = new HashMap<>();

    private DialogueManager() {}

    public static void start(ServerPlayer player, HeroEntity hero) {
        if (CutsceneManager.isActive(player)) return;
        open(player, hero, Dialogues.START);
    }

    private static void open(ServerPlayer player, HeroEntity hero, String node) {
        TALKS.put(player.getUUID(), new Talk(hero.getId(), node));
        hero.setGesture(Gesture.TALK, 40);
        ModNetwork.toPlayer(player, new Packets.OpenDialogue(hero.getId(), hero.getHero().ordinal(), node));
    }

    private static void close(ServerPlayer player) {
        TALKS.remove(player.getUUID());
        ModNetwork.toPlayer(player, new Packets.CloseDialogue());
    }

    public static void leave(ServerPlayer player) {
        TALKS.remove(player.getUUID());
    }

    public static void choose(ServerPlayer player, int entityId, String nodeId, int index) {
        Talk talk = TALKS.get(player.getUUID());
        if (talk == null || talk.entityId() != entityId || !talk.node().equals(nodeId)) return;
        Entity entity = player.getLevel().getEntity(entityId);
        if (!(entity instanceof HeroEntity hero) || !hero.isAlive() || player.distanceToSqr(hero) > 64) {
            close(player);
            return;
        }
        Dialogues.Node node = Dialogues.node(hero.getHero(), nodeId);
        if (node == null || index < 0 || index >= node.options().size()) return;
        Dialogues.Option option = node.options().get(index);
        if (option.cutscene() != null) {
            close(player);
            CutsceneManager.start(player, option.cutscene());
        } else if (option.next() == null) {
            close(player);
        } else {
            open(player, hero, option.next());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TALKS.remove(event.getEntity().getUUID());
    }
}
