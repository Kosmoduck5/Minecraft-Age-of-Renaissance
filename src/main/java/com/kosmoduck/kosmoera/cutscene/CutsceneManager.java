package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.Cutscenes;
import net.minecraft.server.MinecraftServer;
import com.kosmoduck.kosmoera.veteran.VeteranEvents;
import com.kosmoduck.kosmoera.story.Vec;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Opening;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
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
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class CutsceneManager {
    private static final Map<UUID, CutsceneSession> SESSIONS = new HashMap<>();

    private static final Map<UUID, Integer> WAITING = new HashMap<>();

    private CutsceneManager() {}

    public static boolean isActive(Entity entity) {
        return SESSIONS.containsKey(entity.getUUID());
    }

    public static boolean start(ServerPlayer player, String id) {
        Cutscene def = Cutscenes.get(id);
        if (def == null || isActive(player) || !player.isAlive() || player.isSleeping()) return false;
        if (def.set() != null && player.server.getLevel(StageSets.DIMENSION) == null) return false;
        if (def.id().equals(Opening.CITY) && TownData.get(player.server).stage() == null) return false;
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
            finish(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        TownData.get(event.getServer()).tick(event.getServer());
        if (!WAITING.isEmpty()) startWaiting(event.getServer());
        if (SESSIONS.isEmpty()) return;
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
            // в обжитом мире города нет — показывать нечего
            if (next != null && next.id().equals(Opening.CITY) && TownData.get(player.server).stage() == null) next = null;
            if (next != null) {
                CutsceneSession following = new CutsceneSession(player, next);
                SESSIONS.put(entry.getKey(), following);
                following.begin();
            } else {
                finish(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // вышел посреди сцены: возвращаем туда, где был
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerReturn.restore(player);
        TownData data = TownData.get(player.server);
        if (!data.claimed && TownData.fresh(player.server)) {
            // первый игрок нового мира смотрит опенинг
            data.claimed = true;
            data.setDirty();
            data.plan(player.server);
            PlayerReturn.setPending(player, true);
        }
        if (PlayerReturn.pending(player)) WAITING.put(player.getUUID(), 60);
    }

    /** Конец сцен: после первого опенинга — в город, иначе туда, откуда забрали. */
    private static void finish(ServerPlayer player) {
        if (!PlayerReturn.pending(player)) {
            PlayerReturn.restore(player);
            return;
        }
        PlayerReturn.setPending(player, false);
        TownData data = TownData.get(player.server);
        data.complete(player.server);
        Stage town = data.stage();
        if (town == null) {
            PlayerReturn.restore(player);
            return;
        }
        Vec at = CutsceneSession.ground(player.server.overworld(), town.toWorld(new Vec(0, 0, -15)));
        PlayerReturn.arrive(player, player.server.overworld(), at.x(), at.y(), at.z());
        VeteranEvents.welcome(player);
    }

    /** В городе и вокруг него чудовища сами не появляются. */
    @SubscribeEvent
    public static void onSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getSpawnReason() != MobSpawnType.NATURAL || !(event.getEntity() instanceof Enemy)
                || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Stage town = TownData.get(level.getServer()).stage();
        if (town != null && Math.hypot(event.getX() - town.origin().x(), event.getZ() - town.origin().z()) < 115) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static void startWaiting(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Integer>> it = WAITING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null && entry.getValue() > 0) {
                entry.setValue(entry.getValue() - 1);
                continue;
            }
            it.remove();
            if (player != null && !start(player, Opening.BATTLE)) PlayerReturn.setPending(player, false);
        }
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
        WAITING.clear();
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
