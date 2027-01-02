package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.story.Stage;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SnowLayerBlock;

/** Четыре больших уголка мира для монтажа приключений: болото, пустыня, лесная равнина и снега. */
final class WildSet extends Builder3d {
    /** Ровная площадка для действия и край мира, за которым уже ничего не видно. */
    private static final int CORE = 17;
    private static final int RIM = 72;

    WildSet(ServerLevel level, Stage stage) {
        super(level, stage);
    }

    void build(String set) {
        switch (set) {
            case "swamp" -> swamp(32, -32);
            case "desert" -> desert(-32, -32);
            case "plains" -> plains(32, 32);
            default -> igloo(-32, 32);
        }
        connect();
    }

    /** Высота поверхности (первый свободный блок) в точке декорации. */
    private static int height(int r, int f, int peak, double roll, int seed) {
        return hillHeight(r, f, Math.sqrt(r * r + f * f), CORE, RIM, peak, roll, seed);
    }

    private void land(int cr, int cf, Block top, Block under, int peak, double roll, int seed) {
        for (int r = -RIM; r <= RIM; r++) {
            for (int f = -RIM; f <= RIM; f++) {
                if (r * r + f * f > RIM * RIM) continue;
                int h = height(r, f, peak, roll, seed);
                fill(cr + r, h - 5, cf + f, cr + r, h - 2, cf + f, under);
                // на склонах зелени мох: бока ступенек тоже зелёные, а не земляные
                boolean slope = top == Blocks.GRASS_BLOCK && h > 0
                        && Math.min(Math.min(height(r - 1, f, peak, roll, seed), height(r + 1, f, peak, roll, seed)),
                        Math.min(height(r, f - 1, peak, roll, seed), height(r, f + 1, peak, roll, seed))) < h;
                set(cr + r, h - 1, cf + f, slope ? Blocks.MOSS_BLOCK : top);
            }
        }
    }

    /** Деревья по редкой сетке со случайным сдвигом: чем дальше от середины, тем гуще. */
    private void forest(int cr, int cf, int peak, double roll, int seed, int step, int chance, Planter planter) {
        for (int gr = -RIM + 2; gr <= RIM - 2; gr += step) {
            for (int gf = -RIM + 2; gf <= RIM - 2; gf += step) {
                int r = gr + noise(gr, seed, gf) % (step - 1) - step / 2;
                int f = gf + noise(gf, seed + 7, gr) % (step - 1) - step / 2;
                double d = Math.sqrt(r * r + f * f);
                if (d < CORE + 6 || d > RIM - 2) continue;
                if (noise(gr, seed + 3, gf) >= chance + (d - CORE) * 2) continue;
                planter.plant(cr + r, cf + f, height(r, f, peak, roll, seed), noise(r, seed + 5, f));
            }
        }
    }

    private interface Planter {
        void plant(int r, int f, int base, int roll);
    }

    private void cover(int cr, int cf, int r, int f, int peak, double roll, int seed, Block block) {
        set(cr + r, height(r, f, peak, roll, seed), cf + f, block);
    }

    private void swamp(int cr, int cf) {
        int peak = 12, seed = 31;
        double roll = 6;
        land(cr, cf, Blocks.GRASS_BLOCK, Blocks.DIRT, peak, roll, seed);
        for (int r = -RIM + 1; r < RIM; r++) {
            for (int f = -RIM + 1; f < RIM; f++) {
                if (r * r + f * f > (RIM - 2) * (RIM - 2)) continue;
                int h = height(r, f, peak, roll, seed);
                int n = noise(r, 1, f);
                // середина остаётся сухой для боя
                boolean arena = Math.abs(r) < 7 && f > -8 && f < 9;
                if (h == 0 && !arena && Terrain.value(r, f, 7, 5) > 0.55) {
                    set(cr + r, -1, cf + f, Blocks.WATER);
                    if (n < 14) set(cr + r, 0, cf + f, Blocks.LILY_PAD);
                    continue;
                }
                if (h == 0 && Terrain.value(r, f, 4, 9) > 0.66) set(cr + r, -1, cf + f, Blocks.MUD);
                else if (n < 9) set(cr + r, h, cf + f, Blocks.GRASS);
                else if (n < 11) set(cr + r, h, cf + f, Blocks.FERN);
                else if (n < 12) set(cr + r, h, cf + f, Blocks.BLUE_ORCHID);
                else if (n < 13) set(cr + r, h, cf + f, Blocks.BROWN_MUSHROOM);
            }
        }
        // хижина ведьмы на сваях
        for (int r : new int[]{-3, 3}) {
            for (int f : new int[]{8, 12}) fill(cr + r, -1, cf + f, cr + r, 5, cf + f, Blocks.OAK_LOG);
        }
        fill(cr - 3, 2, cf + 8, cr + 3, 2, cf + 12, Blocks.SPRUCE_PLANKS);
        fill(cr - 2, 3, cf + 10, cr + 2, 5, cf + 12, Blocks.SPRUCE_PLANKS);
        fill(cr - 1, 3, cf + 11, cr + 1, 4, cf + 11, Blocks.AIR);
        fill(cr - 4, 6, cf + 7, cr + 4, 6, cf + 13, Blocks.SPRUCE_SLAB);
        fill(cr - 2, 7, cf + 9, cr + 2, 7, cf + 11, Blocks.SPRUCE_SLAB);
        set(cr - 2, 3, cf + 8, Blocks.CAULDRON);
        set(cr + 2, 3, cf + 8, Blocks.BREWING_STAND);
        for (int[] t : new int[][]{{-12, 5}, {13, -2}, {-10, -11}, {11, 11}}) tree(cr + t[0], cf + t[1], 6);
        forest(cr, cf, peak, roll, seed, 6, 20, (r, f, base, n) -> {
            if (base == 0 && Terrain.value(r - cr, f - cf, 7, 5) > 0.55) return; // не посреди воды
            tree(r, f, base, 5 + n % 3, n % 3 == 0 ? Blocks.MANGROVE_LOG : Blocks.OAK_LOG,
                    n % 3 == 0 ? Blocks.MANGROVE_LEAVES : n % 3 == 1 ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES);
        });
    }

    private void desert(int cr, int cf) {
        int peak = 17, seed = 47;
        double roll = 8;
        land(cr, cf, Blocks.SAND, Blocks.SANDSTONE, peak, roll, seed);
        // в дальних барханах проступают скалы из песчаника
        for (int r = -RIM + 1; r < RIM; r++) {
            for (int f = -RIM + 1; f < RIM; f++) {
                double d = Math.sqrt(r * r + f * f);
                if (d < CORE + 12 || d > RIM - 2 || Terrain.value(r, f, 9, 53) < 0.7) continue;
                int h = height(r, f, peak, roll, seed);
                int extra = (int) ((Terrain.value(r, f, 9, 53) - 0.7) * 30);
                for (int u = h - 1; u < h + extra; u++) {
                    set(cr + r, u, cf + f, Math.floorMod(u, 3) == 0 ? Blocks.ORANGE_TERRACOTTA : Blocks.SANDSTONE);
                }
            }
        }
        forest(cr, cf, peak, roll, seed, 8, 8, (r, f, base, n) -> {
            if (n < 55) fill(r, base, f, r, base + 1 + n % 3, f, Blocks.CACTUS);
            else set(r, base, f, Blocks.DEAD_BUSH);
        });
        for (int[] c : new int[][]{{-11, 6, 3}, {10, 9, 2}, {12, -6, 3}, {-13, -8, 2}, {7, 13, 3}}) {
            fill(cr + c[0], 0, cf + c[1], cr + c[0], c[2] - 1, cf + c[1], Blocks.CACTUS);
        }
        for (int[] b : new int[][]{{-7, 3}, {5, -7}, {8, 3}, {-3, 11}, {12, 4}, {-12, -2}}) set(cr + b[0], 0, cf + b[1], Blocks.DEAD_BUSH);
        // разрушенные колонны старого храма
        for (int i = 0; i < 5; i++) {
            int r = -8 + i * 4, h = 2 + noise(i, 2, 5) % 4;
            fill(cr + r, 0, cf + 10, cr + r, h, cf + 10, Blocks.CUT_SANDSTONE);
            set(cr + r, h + 1, cf + 10, Blocks.SANDSTONE_SLAB);
        }
        fill(cr - 9, 0, cf + 11, cr + 2, 1, cf + 11, Blocks.SANDSTONE);
        fill(cr + 5, 0, cf + 12, cr + 8, 0, cf + 13, Blocks.SMOOTH_SANDSTONE);
    }

    private void plains(int cr, int cf) {
        int peak = 15, seed = 61;
        double roll = 7;
        land(cr, cf, Blocks.GRASS_BLOCK, Blocks.DIRT, peak, roll, seed);
        for (int r = -RIM + 1; r < RIM; r++) {
            for (int f = -RIM + 1; f < RIM; f++) {
                if (r * r + f * f > (RIM - 2) * (RIM - 2)) continue;
                int n = noise(r, 5, f);
                if (n < 11) cover(cr, cf, r, f, peak, roll, seed, Blocks.GRASS);
                else if (n < 13) cover(cr, cf, r, f, peak, roll, seed, Blocks.DANDELION);
                else if (n < 14) cover(cr, cf, r, f, peak, roll, seed, Blocks.POPPY);
                else if (n < 15) cover(cr, cf, r, f, peak, roll, seed, Blocks.CORNFLOWER);
                else if (n < 16) cover(cr, cf, r, f, peak, roll, seed, Blocks.OXEYE_DAISY);
            }
        }
        // пруд за оградой
        for (int r = -17; r <= -7; r++) {
            for (int f = 11; f <= 19; f++) {
                double d = Math.hypot((r + 12) / 5.0, (f - 15) / 4.0);
                if (d > 1 || height(r, f, peak, roll, seed) != 0) continue;
                set(cr + r, -1, cf + f, Blocks.WATER);
                set(cr + r, 0, cf + f, Blocks.AIR);
            }
        }
        for (int r = -9; r <= 9; r++) link(cr + r, 0, cf + 9, Blocks.OAK_FENCE);
        for (int[] t : new int[][]{{-12, 10}, {0, 13}, {12, 11}, {-13, -5}, {13, -1}}) tree(cr + t[0], cf + t[1], 5);
        forest(cr, cf, peak, roll, seed, 6, 8, (r, f, base, n) -> {
            if (n % 4 == 0) tree(r, f, base, 5 + n % 3, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
            else tree(r, f, base, 4 + n % 3, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        });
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

    /** Снежный край с иглу и тайным подвалом, как в самой игре: зелье, яблоко и пленник за решёткой. */
    private void igloo(int cr, int cf) {
        int peak = 19, seed = 71;
        double roll = 7;
        land(cr, cf, Blocks.SNOW_BLOCK, Blocks.STONE, peak, roll, seed);
        for (int r = -RIM + 1; r < RIM; r++) {
            for (int f = -RIM + 1; f < RIM; f++) {
                if (r * r + f * f > (RIM - 2) * (RIM - 2)) continue;
                int h = height(r, f, peak, roll, seed);
                // голые каменные вершины в снежных пятнах
                if (h > 11 && Terrain.value(r, f, 5, 73) > 0.5) set(cr + r, h - 1, cf + f, Blocks.STONE);
                if (r * r + f * f > 49 && Terrain.value(r, f, 6, 79) > 0.55) {
                    set(cr + r, h, cf + f, Blocks.SNOW.defaultBlockState()
                            .setValue(SnowLayerBlock.LAYERS, 1 + (Terrain.value(r, f, 3, 83) > 0.6 ? 1 : 0)));
                }
            }
        }
        forest(cr, cf, peak, roll, seed, 6, 14, (r, f, base, n) -> spruce(r, f, base, 5 + n % 4));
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
        for (int[] t : new int[][]{{-11, -3}, {11, 4}, {-12, 10}, {13, -8}}) spruce(cr + t[0], cf + t[1], 0, 6);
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
