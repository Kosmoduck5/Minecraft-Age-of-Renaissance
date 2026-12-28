package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.story.Stage;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;

/** Четыре уголка для монтажа приключений рядом друг с другом, чтобы склейки шли без загрузки. */
final class WildSet extends Builder3d {
    private static final int HALF = 15;
    private static final int RIM = 21;

    WildSet(ServerLevel level, Stage stage) {
        super(level, stage);
    }

    void build() {
        swamp(32, -32);
        desert(-32, -32);
        plains(32, 32);
        igloo(-32, 32);
        connect();
    }

    private void ground(int cr, int cf, Block top, Block under, int depth) {
        fill(cr - HALF, -depth, cf - HALF, cr + HALF, -2, cf + HALF, under);
        fill(cr - HALF, -1, cf - HALF, cr + HALF, -1, cf + HALF, top);
        fill(cr - HALF, 0, cf - HALF, cr + HALF, 9, cf + HALF, Blocks.AIR);
        for (int r = -RIM; r <= RIM; r++) {
            for (int f = -RIM; f <= RIM; f++) {
                int d = Math.max(Math.abs(r), Math.abs(f)) - HALF;
                if (d <= 0) continue;
                // склон поднимается к краю и снова спадает
                int h = Math.min(d, 6 - d + 2) * 3 - 1 + noise(r / 3, 11, f / 3) % 3;
                if (top == Blocks.GRASS_BLOCK) {
                    // на зелёных участках стеной служит густая опушка, а не голый склон
                    set(cr + r, -1, cf + f, top);
                    for (int u = 0; u <= h; u++) set(cr + r, u, cf + f, foliage(r, u, f, d));
                    continue;
                }
                fill(cr + r, -2, cf + f, cr + r, Math.max(-2, h - 1), cf + f, under);
                set(cr + r, Math.max(-1, h), cf + f, top);
            }
        }
    }

    private static net.minecraft.world.level.block.state.BlockState foliage(int r, int u, int f, int d) {
        if (d == 2 && u < 4 && Math.floorMod(r + f, 5) == 0) return Blocks.OAK_LOG.defaultBlockState();
        Block leaves = noise(r / 2, u / 2, f / 2) < 45 ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES;
        return leaves.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
    }

    private void swamp(int cr, int cf) {
        ground(cr, cf, Blocks.GRASS_BLOCK, Blocks.DIRT, 3);
        for (int r = -HALF; r <= HALF; r++) {
            for (int f = -HALF; f <= HALF; f++) {
                int n = noise(r / 3, 7, f / 3);
                // середина остаётся сухой для боя
                if (Math.abs(r) < 6 && f > -6 && f < 8) {
                    if (n < 30) set(cr + r, -1, cf + f, Blocks.MUD);
                } else if (n < 45) {
                    set(cr + r, -1, cf + f, Blocks.WATER);
                    if (noise(r, 3, f) < 18) set(cr + r, 0, cf + f, Blocks.LILY_PAD);
                } else if (noise(r, 1, f) < 8) {
                    set(cr + r, 0, cf + f, Blocks.GRASS);
                }
            }
        }
        // хижина ведьмы на сваях
        for (int r : new int[]{-3, 3}) {
            for (int f : new int[]{8, 12}) fill(cr + r, 0, cf + f, cr + r, 5, cf + f, Blocks.OAK_LOG);
        }
        fill(cr - 3, 2, cf + 8, cr + 3, 2, cf + 12, Blocks.SPRUCE_PLANKS);
        fill(cr - 2, 3, cf + 10, cr + 2, 5, cf + 12, Blocks.SPRUCE_PLANKS);
        fill(cr - 1, 3, cf + 11, cr + 1, 4, cf + 11, Blocks.AIR);
        fill(cr - 4, 6, cf + 7, cr + 4, 6, cf + 13, Blocks.SPRUCE_SLAB);
        set(cr - 2, 3, cf + 8, Blocks.CAULDRON);
        set(cr + 2, 3, cf + 8, Blocks.BREWING_STAND);
        for (int[] t : new int[][]{{-11, 3}, {11, -2}, {-9, -10}, {9, 10}}) tree(cr + t[0], cf + t[1], 6);
    }

    private void desert(int cr, int cf) {
        ground(cr, cf, Blocks.SAND, Blocks.SANDSTONE, 3);
        for (int[] c : new int[][]{{-10, 6, 3}, {9, 9, 2}, {11, -6, 3}, {-12, -8, 2}, {6, 12, 3}}) {
            fill(cr + c[0], 0, cf + c[1], cr + c[0], c[2] - 1, cf + c[1], Blocks.CACTUS);
        }
        for (int[] b : new int[][]{{-7, 3}, {5, -7}, {8, 3}, {-3, 11}}) set(cr + b[0], 0, cf + b[1], Blocks.DEAD_BUSH);
        // разрушенные колонны
        for (int i = 0; i < 5; i++) {
            int r = -8 + i * 4, h = 2 + noise(i, 2, 5) % 4;
            fill(cr + r, 0, cf + 10, cr + r, h, cf + 10, Blocks.CUT_SANDSTONE);
            set(cr + r, h + 1, cf + 10, Blocks.SANDSTONE_SLAB);
        }
        fill(cr - 9, 0, cf + 11, cr + 2, 1, cf + 11, Blocks.SANDSTONE);
    }

    private void plains(int cr, int cf) {
        ground(cr, cf, Blocks.GRASS_BLOCK, Blocks.DIRT, 3);
        for (int r = -HALF; r <= HALF; r++) {
            for (int f = -HALF; f <= HALF; f++) {
                int n = noise(r, 5, f);
                if (n < 9) set(cr + r, 0, cf + f, Blocks.GRASS);
                else if (n < 11) set(cr + r, 0, cf + f, Blocks.DANDELION);
                else if (n < 12) set(cr + r, 0, cf + f, Blocks.POPPY);
            }
        }
        for (int r = -9; r <= 9; r++) link(cr + r, 0, cf + 8, Blocks.OAK_FENCE);
        for (int[] t : new int[][]{{-11, 11}, {0, 12}, {11, 11}, {-12, -4}, {12, 0}}) tree(cr + t[0], cf + t[1], 5);
        // торговая палатка справа
        for (int r : new int[]{4, 8}) {
            for (int f : new int[]{3, 6}) {
                for (int u = 0; u <= 2; u++) link(cr + r, u, cf + f, Blocks.OAK_FENCE);
            }
        }
        for (int r = 4; r <= 8; r++) fill(cr + r, 3, cf + 3, cr + r, 3, cf + 6, r % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        set(cr + 7, 0, cf + 5, Blocks.BARREL);
        set(cr + 5, 0, cf + 5, Blocks.COMPOSTER);
        set(cr + 6, 0, cf + 5, Blocks.HAY_BLOCK);
    }

    /** Иглу с тайным подвалом, как в самой игре: зелье слабости, золотое яблоко и пленник за решёткой. */
    private void igloo(int cr, int cf) {
        ground(cr, cf, Blocks.SNOW_BLOCK, Blocks.STONE, 9);
        for (int r = -5; r <= 5; r++) {
            for (int f = -5; f <= 5; f++) {
                for (int u = 0; u <= 4; u++) {
                    double d = Math.sqrt(r * r + f * f + u * u * 1.6);
                    if (d <= 5.2 && d > 4.1) set(cr + r, u, cf + f + 4, Blocks.SNOW_BLOCK);
                }
            }
        }
        fill(cr - 1, 0, cf - 1, cr + 1, 1, cf, Blocks.AIR);
        set(cr - 2, 0, cf + 5, Blocks.FURNACE);
        set(cr + 2, 0, cf + 5, Blocks.CRAFTING_TABLE);
        set(cr, 2, cf + 7, Blocks.LANTERN);
        for (int[] t : new int[][]{{-10, -3}, {10, 4}, {-11, 9}}) {
            fill(cr + t[0], 0, cf + t[1], cr + t[0], 3, cf + t[1], Blocks.SPRUCE_LOG);
            for (int u = 2; u <= 5; u++) {
                int w = u < 4 ? 2 : 1;
                for (int a = -w; a <= w; a++) {
                    for (int b = -w; b <= w; b++) {
                        if ((a != 0 || b != 0 || u > 3) && Math.abs(a) + Math.abs(b) <= w) {
                            set(cr + t[0] + a, u, cf + t[1] + b, Blocks.SPRUCE_LEAVES.defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                        }
                    }
                }
            }
        }
        // подвал: комната 9x9 под полом
        fill(cr - 5, -8, cf - 1, cr + 5, -3, cf + 9, Blocks.STONE_BRICKS);
        fill(cr - 4, -7, cf, cr + 4, -4, cf + 8, Blocks.AIR);
        fill(cr - 4, -8, cf, cr + 4, -8, cf + 8, Blocks.SPRUCE_PLANKS);
        fill(cr - 1, -8, cf + 2, cr + 1, -8, cf + 5, Blocks.POLISHED_ANDESITE);
        for (int r = -4; r <= 4; r++) {
            if (Math.abs(r) <= 1) continue; // дверь камеры открыта
            for (int u = -7; u <= -4; u++) link(cr + r, u, cf + 6, Blocks.IRON_BARS);
        }
        set(cr + 4, -7, cf + 3, Blocks.BREWING_STAND);
        set(cr + 4, -7, cf + 2, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST));
        set(cr + 4, -7, cf + 4, Blocks.CAULDRON);
        set(cr - 4, -7, cf + 4, Blocks.BOOKSHELF);
        set(cr - 4, -6, cf + 4, Blocks.BOOKSHELF);
        for (int[] l : new int[][]{{-3, 1}, {3, 1}, {-3, 5}, {3, 5}, {0, 8}}) {
            set(cr + l[0], -4, cf + l[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        // лаз вниз у дальней стены иглу
        for (int u = -7; u <= -1; u++) {
            set(cr - 4, u, cf + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        set(cr - 5, -2, cf + 1, Blocks.STONE);
        set(cr - 5, -1, cf + 1, Blocks.STONE);
    }
}
