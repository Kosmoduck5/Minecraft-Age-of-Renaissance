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
import net.minecraft.world.level.block.ChorusFlowerBlock;

import java.util.ArrayList;
import java.util.List;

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
            case "arena", "swamp" -> 0.5;
            case "hall", "desert" -> 768.5;
            case "plains" -> 1536.5;
            case "igloo" -> 2304.5;
            default -> 3072.5;
        };
        return new Vec(0.5, 100, forward);
    }

    /** Где внутри декорации идёт действие: над этой точкой висит игрок, пока идёт сцена. */
    static Vec center(String set) {
        return switch (set) {
            case "swamp" -> new Vec(32, 0, -32);
            case "desert" -> new Vec(-32, 0, -32);
            case "plains" -> new Vec(32, 0, 32);
            case "igloo" -> new Vec(-32, 0, 32);
            default -> new Vec(0, 0, 0);
        };
    }

    static void build(ServerLevel level, String set) {
        Stage at = new Stage(origin(set), 0F);
        switch (set) {
            case "arena" -> new StageSets(level, at).arena();
            case "hall" -> new StageSets(level, at).hall();
            case "village" -> new Town(level, at).buildOnHills();
            default -> new WildSet(level, at).build(set);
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

    /**
     * Остров Края в настоящем размере: неровный край и свод снизу, десять обсидиановых столбов
     * по кругу (два с решётками), фонтан выхода и дальние островки с хорусом.
     */
    private void arena() {
        final int edge = 62;
        // только то, что менялось по ходу боя: фонтан и столб из блоков
        for (int r = -7; r <= 7; r++) {
            for (int f = -7; f <= 7; f++) {
                for (int u = 0; u <= 7; u++) set(r, u, f, Blocks.AIR);
            }
        }
        for (int u = 0; u <= 24; u++) set(-24, u, 10, Blocks.AIR);
        for (int r = -edge - 4; r <= edge + 4; r++) {
            for (int f = -edge - 4; f <= edge + 4; f++) {
                double d = Math.sqrt(r * r + f * f) + (Terrain.value(r, f, 9, 1) - 0.5) * 12;
                if (d > edge) continue;
                int top = d > 40 ? (int) Math.round(Math.max(0, Terrain.value(r, f, 11, 2) - 0.45) * 9
                        * Math.min(1, (d - 40) / 8)) : 0;
                int depth = (int) Math.min(16, Math.max(2, (edge - d) / 3 + Terrain.value(r, f, 6, 3) * 5));
                for (int u = -depth; u < top; u++) set(r, u, f, Blocks.END_STONE);
            }
        }
        // {вправо, вперёд, высота, радиус, клетка}
        int[][] pillars = {{-24, 14, 22, 3, 1}, {26, 18, 26, 3, 0}, {6, 36, 30, 3, 0}, {-8, 40, 34, 4, 0},
                {38, 2, 24, 3, 0}, {-36, 24, 28, 3, 0}, {24, -18, 18, 2, 0}, {-38, -6, 20, 3, 1},
                {-26, -24, 16, 2, 0}, {22, 38, 18, 2, 0}};
        for (int[] p : pillars) {
            int rad = p[3], h = p[2];
            for (int r = -rad; r <= rad; r++) {
                for (int f = -rad; f <= rad; f++) {
                    if (r * r + f * f > rad * rad + 1) continue;
                    for (int u = 0; u < h; u++) set(p[0] + r, u, p[1] + f, Blocks.OBSIDIAN);
                }
            }
            set(p[0], h - 1, p[1], Blocks.BEDROCK);
            if (p[4] == 1) cage(p[0], h, p[1]);
        }
        // фонтан выхода: чаша из бедрока и столб под яйцо
        for (int r = -3; r <= 3; r++) {
            for (int f = -3; f <= 3; f++) {
                int d = r * r + f * f;
                if (d <= 10) set(r, -1, f, Blocks.BEDROCK);
                if (d >= 7 && d <= 10) set(r, 0, f, Blocks.BEDROCK);
            }
        }
        for (int u = 0; u <= 3; u++) set(0, u, 0, Blocks.BEDROCK);
        for (int[] t : new int[][]{{1, 0, 0}, {-1, 0, 1}, {0, 1, 2}, {0, -1, 3}}) {
            Direction side = new Direction[]{Direction.WEST, Direction.EAST, Direction.SOUTH, Direction.NORTH}[t[2]];
            set(t[0], 2, t[1], Blocks.WALL_TORCH.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, side));
        }
        // дальние островки с хорусом
        int[][] islands = {{-84, 40, 11, -4}, {78, 58, 13, 2}, {88, -34, 9, -8}, {-70, -62, 10, 4}, {12, 92, 14, -2}};
        for (int[] i : islands) {
            for (int r = -i[2]; r <= i[2]; r++) {
                for (int f = -i[2]; f <= i[2]; f++) {
                    double d = Math.sqrt(r * r + f * f);
                    if (d > i[2]) continue;
                    for (int u = -(int) ((i[2] - d) / 2) - 1; u <= 0; u++) set(i[0] + r, i[3] + u, i[1] + f, Blocks.END_STONE);
                }
            }
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(i[0] * 31L + i[1]);
            for (int[] c : new int[][]{{-3, 1}, {4, -2}, {0, 5}}) {
                BlockPos at = pos(stage, i[0] + c[0], i[3] + 1, i[1] + c[1]);
                if (level.isEmptyBlock(at)) ChorusFlowerBlock.generatePlant(level, at, random, 6);
            }
        }
    }

    /** Железная клетка вокруг кристалла. */
    private void cage(int cr, int h, int cf) {
        List<BlockPos> bars = new ArrayList<>();
        for (int r = -2; r <= 2; r++) {
            for (int f = -2; f <= 2; f++) {
                boolean edge = Math.abs(r) == 2 || Math.abs(f) == 2;
                for (int u = h; u <= h + 3; u++) {
                    if (!edge && u < h + 3) continue;
                    set(cr + r, u, cf + f, Blocks.IRON_BARS);
                    bars.add(pos(stage, cr + r, u, cf + f));
                }
            }
        }
        for (BlockPos p : bars) level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), 2);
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
