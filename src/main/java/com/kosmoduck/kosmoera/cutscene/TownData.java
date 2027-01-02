package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;

/** Где стоит город, достроен ли он и был ли опенинг. Сохраняется вместе с миром. */
final class TownData extends SavedData {
    /** Город строится в обычном мире только если он совсем новый, чтобы не снести постройки игрока. */
    private static final long FRESH_TICKS = 6000;
    /** Сколько времени за тик отдаётся стройке. */
    private static final long BUDGET = 20_000_000L;

    boolean claimed;
    private boolean populated;
    private boolean built;
    private BlockPos town;
    private City job;

    static TownData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TownData::load, TownData::new, "kosmoera_town");
    }

    private static TownData load(CompoundTag tag) {
        TownData data = new TownData();
        data.claimed = tag.getBoolean("claimed");
        data.populated = tag.getBoolean("populated");
        data.built = tag.getBoolean("built");
        if (tag.contains("town")) data.town = BlockPos.of(tag.getLong("town"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("claimed", claimed);
        tag.putBoolean("populated", populated);
        tag.putBoolean("built", built);
        if (town != null) tag.putLong("town", town.asLong());
        return tag;
    }

    static boolean fresh(MinecraftServer server) {
        return server.overworld().getGameTime() < FRESH_TICKS;
    }

    /** Центр города в обычном мире; null, если мир уже обжит и города в нём не будет. */
    Stage stage() {
        return town == null ? null : new Stage(new Vec(town.getX() + 0.5, town.getY(), town.getZ() + 0.5), 0F);
    }

    /** Выбрать место в новом мире: на средней высоте окрестностей. */
    void plan(MinecraftServer server) {
        if (town != null || !fresh(server)) return;
        ServerLevel world = server.overworld();
        BlockPos spawn = world.getSharedSpawnPos();
        int[][] around = {{0, 0}, {48, 0}, {-48, 0}, {0, 48}, {0, -48}};
        int[] heights = new int[around.length];
        for (int i = 0; i < around.length; i++) {
            int x = spawn.getX() + around[i][0], z = spawn.getZ() + around[i][1];
            world.getChunk(x >> 4, z >> 4);
            heights[i] = world.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        }
        Arrays.sort(heights);
        int y = Math.max(heights[heights.length / 2], world.getSeaLevel() + 2);
        town = new BlockPos(spawn.getX(), Math.min(y, 150), spawn.getZ());
        world.setDefaultSpawnPos(town.offset(0, 0, -15), 0F);
        setDirty();
    }

    /** Кусочек стройки за тик, пока игрок смотрит кат-сцены. */
    void tick(MinecraftServer server) {
        if (town != null && !built) work(server, BUDGET);
    }

    /** Достроить всё сразу и заселить: нужно перед показом города. */
    void complete(MinecraftServer server) {
        if (town == null) return;
        if (!built) work(server, Long.MAX_VALUE);
        if (!populated) {
            new City(server.overworld(), stage()).populate();
            populated = true;
            setDirty();
        }
    }

    private void work(MinecraftServer server, long budget) {
        if (job == null) job = new City(server.overworld(), stage());
        if (job.step(budget)) {
            built = true;
            job = null;
            com.kosmoduck.kosmoera.KosmoEra.LOGGER.info("kosmoera city built");
            setDirty();
        }
    }
}
