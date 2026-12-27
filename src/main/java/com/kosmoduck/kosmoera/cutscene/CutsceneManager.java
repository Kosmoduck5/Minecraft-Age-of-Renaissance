package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.Cutscenes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class CutsceneManager {
    private static final Map<UUID, CutsceneSession> SESSIONS = new HashMap<>();

    private CutsceneManager() {}

    public static boolean isActive(Entity entity) {
        return SESSIONS.containsKey(entity.getUUID());
    }

    public static boolean start(ServerPlayer player, String id) {
        Cutscene def = Cutscenes.get(id);
        if (def == null || isActive(player) || !player.isAlive() || player.isSleeping()) return false;
        if (def.set() != null && player.server.getLevel(StageSets.DIMENSION) == null) return false;
        player.stopRiding();
        CutsceneSession session = new CutsceneSession(player, def);
        SESSIONS.put(player.getUUID(), session);
        session.begin();
        return true;
    }

    public static void stop(ServerPlayer player) {
        CutsceneSession session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            session.end();
            PlayerReturn.restore(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) return;
        for (Map.Entry<UUID, CutsceneSession> entry : new ArrayList<>(SESSIONS.entrySet())) {
            CutsceneSession session = entry.getValue();
            boolean valid = session.valid();
            if (valid && !session.tick()) continue;
            session.end();
            SESSIONS.remove(entry.getKey());
            ServerPlayer player = session.player();
            if (player.hasDisconnected() || !player.isAlive()) continue;
            // следующая часть опенинга или возвращение домой
            Cutscene next = valid && session.def().next() != null ? Cutscenes.get(session.def().next()) : null;
            if (next != null) {
                CutsceneSession following = new CutsceneSession(player, next);
                SESSIONS.put(entry.getKey(), following);
                following.begin();
            } else {
                PlayerReturn.restore(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // вышел посреди сцены: возвращаем туда, где был
        if (event.getEntity() instanceof ServerPlayer player) PlayerReturn.restore(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // не телепортируем во время выхода: это сделает следующий вход
        CutsceneSession session = SESSIONS.remove(player.getUUID());
        if (session != null) session.end();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SESSIONS.values().forEach(CutsceneSession::end);
        SESSIONS.clear();
    }

    /** Во время сцены игрока нельзя ранить (кроме /kill и пустоты). */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!event.getSource().isBypassInvul() && isActive(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && isActive(event.getNewTarget())) event.setCanceled(true);
    }

    /** Актёры, случайно попавшие в сохранение (например, после вылета), не загружаются. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(CutsceneSession.ACTOR_TAG)) {
            event.setCanceled(true);
        }
    }
}
