package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Декорации в отдельном измерении. Строятся заново перед каждой сценой. Координаты: вправо, вверх, вперёд. */
final class StageSets {
    static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registry.DIMENSION_REGISTRY, KosmoEra.id("stage"));

    static final ResourceKey<Level> DAY = ResourceKey.create(Registry.DIMENSION_REGISTRY, KosmoEra.id("stage_day"));

    private final ServerLevel level;
    private final Stage stage;

    static ResourceKey<Level> dimension(String set) {
        return set.equals("arena") || set.equals("hall") ? DIMENSION : DAY;
    }

    private StageSets(ServerLevel level, Stage stage) {
        this.level = level;
        this.stage = stage;
    }

    /** У каждой декорации своё место, чтобы они не мешали друг другу. */
    static Vec origin(String set) {
        double forward = switch (set) {
            case "arena", "wild" -> 0.5;
            case "hall" -> 512.5;
            default -> 1024.5;
        };
        return new Vec(0.5, 100, forward);
    }

    static void build(ServerLevel level, String set) {
        Stage at = new Stage(origin(set), 0F);
        switch (set) {
            case "arena" -> new StageSets(level, at).arena();
            case "hall" -> new StageSets(level, at).hall();
            case "wild" -> new WildSet(level, at).build();
            default -> new Town(level, at).build();
        }
    }

    static BlockPos pos(Stage stage, int right, int up, int forward) {
        Vec w = stage.toWorld(new Vec(right, up, forward));
        return new BlockPos(w.x(), w.y() + 0.5, w.z());
    }

    private void set(int r, int u, int f, BlockState state) {
        level.setBlock(pos(stage, r, u, f), state, 2);
    }

    private void set(int r, int u, int f, Block block) {
        set(r, u, f, block.defaultBlockState());
    }

    private static int noise(int a, int b, int c) {
        return Math.floorMod(a * 73428767 ^ b * 912931 ^ c * 42317861, 100);
    }

    private void clear(int radius, int down, int up, int forwardShift) {
        for (int r = -radius; r <= radius; r++) {
            for (int f = -radius; f <= radius; f++) {
                for (int u = -down; u <= up; u++) set(r, u, f + forwardShift, Blocks.AIR);
            }
        }
    }

    /** Остров Края: обсидиановые столбы с кристаллами и фонтан выхода в центре. */
    private void arena() {
        clear(23, 6, 16, 0);
        for (int r = -23; r <= 23; r++) {
            for (int f = -23; f <= 23; f++) {
                double d = Math.sqrt(r * r + f * f) + noise(r / 3, 0, f / 3) / 40.0;
                if (d > 22) continue;
                int depth = (int) Math.max(1, (22 - d) / 4);
                for (int u = -depth; u <= -1; u++) set(r, u, f, Blocks.END_STONE);
            }
        }
        int[][] pillars = {{-9, 12, 9}, {11, 8, 12}, {0, 17, 10}, {-15, -4, 8}, {15, -5, 11}, {-7, -15, 7}, {9, -14, 9}};
        for (int[] p : pillars) {
            for (int r = -2; r <= 2; r++) {
                for (int f = -2; f <= 2; f++) {
                    if (r * r + f * f > 5) continue;
                    for (int u = 0; u < p[2] - 1; u++) set(p[0] + r, u, p[1] + f, Blocks.OBSIDIAN);
                }
            }
            set(p[0], p[2] - 1, p[1], Blocks.BEDROCK);
        }
        // фонтан: бортик, столб и место под яйцо
        for (int r = -3; r <= 3; r++) {
            for (int f = -3; f <= 3; f++) {
                int d = r * r + f * f;
                if (d <= 10) set(r, -1, f, Blocks.BEDROCK);
                if (d >= 7 && d <= 10) set(r, 0, f, Blocks.BEDROCK);
            }
        }
        set(0, 0, 0, Blocks.BEDROCK);
        set(0, 1, 0, Blocks.BEDROCK);
        for (int[] t : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(t[0], 1, t[1], Blocks.END_ROD);
        }
    }

    /** Расширенный зал портала крепости. */
    private void hall() {
        final int w = 11, back = -9, front = 17, top = 9;
        clear(16, 4, 14, 4);
        for (int r = -w; r <= w; r++) {
            for (int f = back; f <= front; f++) {
                boolean wall = Math.abs(r) == w || f == back || f == front;
                set(r, -1, f, brick(r, -1, f));
                set(r, top, f, brick(r, top, f));
                for (int u = 0; u < top; u++) if (wall) set(r, u, f, brick(r, u, f));
                // пояс из резного кирпича
                if (wall) set(r, 5, f, Blocks.CHISELED_STONE_BRICKS);
            }
        }
        // колонны с фонарями и потолочные балки
        for (int f : new int[]{-5, 2, 10, 15}) {
            for (int r : new int[]{-9, 9}) {
                for (int u = 0; u < top; u++) set(r, u, f, u == 0 || u == top - 1 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                int in = r > 0 ? r - 1 : r + 1;
                set(in, 4, f, Blocks.STONE_BRICK_SLAB);
                set(in, 5, f, Blocks.LANTERN);
            }
            for (int r = -8; r <= 8; r++) set(r, top - 1, f, Blocks.STONE_BRICK_SLAB.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
            for (int r : new int[]{-4, 4}) {
                set(r, top - 2, f, Blocks.CHAIN);
                set(r, top - 3, f, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        // окна-решётки с лавой за ними
        for (int f = -2; f <= 14; f += 4) {
            for (int r : new int[]{-w, w}) {
                for (int u = 2; u <= 3; u++) {
                    set(r, u, f, Blocks.IRON_BARS);
                    set(r + (r > 0 ? 1 : -1), u, f, Blocks.LAVA);
                    set(r + (r > 0 ? 2 : -2), u, f, Blocks.STONE_BRICKS);
                }
                set(r + (r > 0 ? 1 : -1), 1, f, Blocks.STONE_BRICKS);
                set(r + (r > 0 ? 1 : -1), 4, f, Blocks.STONE_BRICKS);
            }
        }
        // ковровая дорожка от входа
        for (int f = back + 1; f <= 1; f++) {
            for (int r = -1; r <= 1; r++) set(r, 0, f, Blocks.PURPLE_CARPET);
        }
        // помост портала: резные полосы по бокам, ступень, рамки с очами
        for (int f = 4; f <= 8; f++) {
            for (int r : new int[]{-5, 5}) {
                set(r, -1, f, Blocks.CHISELED_STONE_BRICKS);
            }
        }
        for (int r = -2; r <= 2; r++) {
            set(r, 0, 3, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        }
        for (int r = -1; r <= 1; r++) {
            for (int f = 5; f <= 7; f++) set(r, 0, f, Blocks.END_PORTAL);
            frame(r, 4, Direction.SOUTH);
            frame(r, 8, Direction.NORTH);
        }
        for (int f = 5; f <= 7; f++) {
            frame(-2, f, Direction.WEST);
            frame(2, f, Direction.EAST);
        }
        // уголок летописца, мастерская, припасы
        for (int r = -8; r <= -4; r++) {
            for (int u = 0; u <= 2; u++) set(r, u, front - 1, Blocks.BOOKSHELF);
        }
        set(-6, 0, front - 3, Blocks.LECTERN);
        set(-10, 0, -2, Blocks.CRAFTING_TABLE);
        set(-10, 0, -1, Blocks.SMITHING_TABLE);
        set(-10, 0, 0, Blocks.ANVIL);
        set(10, 0, -2, Blocks.BARREL);
        set(10, 0, -1, Blocks.BARREL);
        set(10, 1, -2, Blocks.BARREL);
        set(10, 0, 0, Blocks.CARTOGRAPHY_TABLE);
        set(8, 0, front - 1, Blocks.BREWING_STAND);
        set(7, 0, front - 1, Blocks.CAULDRON);
        for (int r : new int[]{-3, 3}) {
            set(r, 0, front - 1, Blocks.STONE_BRICKS);
            set(r, 1, front - 1, Blocks.SOUL_LANTERN);
            for (int u = 6; u <= 7; u++) set(r, u, front - 1, Blocks.PURPLE_WOOL);
        }
        for (int[] c : new int[][]{{-10, 15}, {10, 15}, {-10, -8}, {10, -8}, {-10, 8}}) {
            set(c[0], top - 1, c[1], Blocks.COBWEB);
        }
        // решётки должны соединиться с соседями
        for (int f = -2; f <= 14; f += 4) {
            for (int r : new int[]{-w, w}) {
                for (int u = 2; u <= 3; u++) {
                    BlockPos p = pos(stage, r, u, f);
                    level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), 2);
                }
            }
        }
    }

    private void frame(int r, int f, Direction facing) {
        set(r, 0, f, Blocks.END_PORTAL_FRAME.defaultBlockState()
                .setValue(EndPortalFrameBlock.HAS_EYE, true)
                .setValue(EndPortalFrameBlock.FACING, facing));
    }

    private static Block brick(int r, int u, int f) {
        int n = noise(r, u, f);
        return n < 14 ? Blocks.MOSSY_STONE_BRICKS : n < 26 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
    }
}
