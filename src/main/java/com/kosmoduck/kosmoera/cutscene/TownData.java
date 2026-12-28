package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/** Где стоит город и был ли опенинг. Сохраняется вместе с миром. */
final class TownData extends SavedData {
    /** Город строится в обычном мире только если он совсем новый, чтобы не снести постройки игрока. */
    private static final long FRESH_TICKS = 6000;

    boolean claimed;
    boolean populated;
    private BlockPos town;

    static TownData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TownData::load, TownData::new, "kosmoera_town");
    }

    private static TownData load(CompoundTag tag) {
        TownData data = new TownData();
        data.claimed = tag.getBoolean("claimed");
        data.populated = tag.getBoolean("populated");
        if (tag.contains("town")) data.town = BlockPos.of(tag.getLong("town"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("claimed", claimed);
        tag.putBoolean("populated", populated);
        if (town != null) tag.putLong("town", town.asLong());
        return tag;
    }

    static boolean fresh(MinecraftServer server) {
        return server.overworld().getGameTime() < FRESH_TICKS;
    }

    /** Город в обычном мире; в обжитом мире его нет и не будет. */
    Stage real(MinecraftServer server) {
        if (town == null) {
            if (!fresh(server)) return null;
            ServerLevel world = server.overworld();
            BlockPos spawn = world.getSharedSpawnPos();
            world.getChunk(spawn);
            int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
            y = Math.max(y, world.getSeaLevel() + 1);
            town = new BlockPos(spawn.getX(), y, spawn.getZ());
            Stage stage = stage(town);
            new Town(world, stage).build();
            world.setDefaultSpawnPos(town.offset(0, 0, -9), 0F);
            setDirty();
        }
        return stage(town);
    }

    private static Stage stage(BlockPos at) {
        return new Stage(new Vec(at.getX() + 0.5, at.getY(), at.getZ() + 0.5), 0F);
    }
}
