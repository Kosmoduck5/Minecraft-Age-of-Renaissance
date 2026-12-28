package com.kosmoduck.kosmoera.cutscene;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** Откуда игрока забрали на сцену. Хранится в его данных, поэтому переживает вылет и перезаход. */
final class PlayerReturn {
    private static final String KEY = "kosmoera:return";

    private PlayerReturn() {}

    static void remember(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.contains(KEY)) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", player.getLevel().dimension().location().toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot());
        tag.putFloat("pitch", player.getXRot());
        tag.putInt("mode", player.gameMode.getGameModeForPlayer().getId());
        persisted.put(KEY, tag);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static final String PENDING = "kosmoera:opening";

    /** Опенинг начат и ещё не доведён до города. */
    static boolean pending(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(PENDING);
    }

    static void setPending(ServerPlayer player, boolean value) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putBoolean(PENDING, value);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** Конец первого опенинга: вместо старого места игрок получает управление на площади. */
    static void arrive(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int mode = persisted.contains(KEY) ? persisted.getCompound(KEY).getInt("mode")
                : player.gameMode.getGameModeForPlayer().getId();
        persisted.remove(KEY);
        player.teleportTo(level, x, y, z, 0F, 0F);
        player.setGameMode(GameType.byId(mode));
    }

    static void restore(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(KEY)) return;
        CompoundTag tag = persisted.getCompound(KEY);
        persisted.remove(KEY);
        ResourceKey<Level> dim = ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(tag.getString("dim")));
        ServerLevel level = player.server.getLevel(dim);
        if (level == null) level = player.server.overworld();
        player.teleportTo(level, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"),
                tag.getFloat("yaw"), tag.getFloat("pitch"));
        player.setGameMode(GameType.byId(tag.getInt("mode")));
    }
}
