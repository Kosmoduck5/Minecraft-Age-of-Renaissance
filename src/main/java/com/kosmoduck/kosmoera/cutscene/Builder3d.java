package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Общие инструменты строительства декораций. Координаты: вправо, вверх, вперёд. */
class Builder3d {
    /** Без обновления соседей: двери, кровати и фонари не отваливаются во время стройки. */
    private static final int FLAGS = 2 | 16;

    protected final ServerLevel level;
    protected final Stage stage;
    private final List<BlockPos> connectable = new ArrayList<>();

    Builder3d(ServerLevel level, Stage stage) {
        this.level = level;
        this.stage = stage;
    }

    BlockPos pos(int r, int u, int f) {
        return StageSets.pos(stage, r, u, f);
    }

    void set(int r, int u, int f, BlockState state) {
        level.setBlock(pos(r, u, f), state, FLAGS);
    }

    void set(int r, int u, int f, Block block) {
        set(r, u, f, block.defaultBlockState());
    }

    void fill(int r1, int u1, int f1, int r2, int u2, int f2, Block block) {
        for (int r = r1; r <= r2; r++) {
            for (int u = u1; u <= u2; u++) {
                for (int f = f1; f <= f2; f++) set(r, u, f, block);
            }
        }
    }

    /** Блок, который должен соединиться с соседями (забор, решётка, панель). */
    void link(int r, int u, int f, Block block) {
        set(r, u, f, block);
        connectable.add(pos(r, u, f));
    }

    /** Обновить форму уже поставленного блока после стройки. */
    void joinLater(int r, int u, int f) {
        connectable.add(pos(r, u, f));
    }

    void connect() {
        for (BlockPos p : connectable) {
            level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), 2);
        }
        connectable.clear();
    }

    /** Направление мира для «вправо/вперёд» на сцене с нулевым разворотом. */
    static Direction toward(int right, int forward) {
        if (Math.abs(right) > Math.abs(forward)) return right > 0 ? Direction.WEST : Direction.EAST;
        return forward > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    void tree(int r, int f, int height) {
        tree(r, f, 0, height, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
    }

    /** Лиственное дерево с корнями на высоте base. */
    void tree(int r, int f, int base, int height, Block log, Block leaf) {
        BlockState leaves = leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int u = height - 2; u <= height + 1; u++) {
            int w = u >= height ? 1 : 2;
            for (int a = -w; a <= w; a++) {
                for (int b = -w; b <= w; b++) {
                    if (Math.abs(a) + Math.abs(b) < w * 2) set(r + a, base + u, f + b, leaves);
                }
            }
        }
        for (int u = 0; u < height; u++) set(r, base + u, f, log);
    }

    /** Ель: узкие ярусы хвои. */
    void spruce(int r, int f, int base, int height) {
        BlockState needles = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int u = 2; u <= height; u++) {
            int w = u == height ? 0 : (height - u) % 2 == 0 ? 1 : 2;
            for (int a = -w; a <= w; a++) {
                for (int b = -w; b <= w; b++) {
                    if (Math.abs(a) + Math.abs(b) <= w) set(r + a, base + u, f + b, needles);
                }
            }
        }
        set(r, base + height + 1, f, needles);
        for (int u = 0; u < height; u++) set(r, base + u, f, Blocks.SPRUCE_LOG);
    }

    /**
     * Высота естественного рельефа в d блоках от середины декорации: площадка core ровная,
     * дальше холмы не спеша поднимаются до height у края rim и закрывают горизонт.
     */
    static int hillHeight(int r, int f, double d, int core, int rim, int height, double roll, int seed) {
        if (d <= core) return 0;
        // начало склона едва заметное, круто только у самого края
        double k = Math.pow(Math.max(0, Math.min(1, (d - core) / (rim - core - 4))), 1.6);
        double fade = Terrain.smooth((d - core) / 9);
        double bumps = (Terrain.value(r, f, 13, seed) - 0.5) * roll + (Terrain.value(r, f, 6, seed + 1) - 0.5) * roll * 0.4;
        double ridges = (Terrain.value(r, f, 21, seed + 2) - 0.5) * height * 0.7 * k;
        // где-то пологие увалы, где-то высокие гряды — не ровная чаша; у края не ниже 8, чтобы скрыть пустоту
        double side = 0.5 + Terrain.value(r, f, 34, seed + 3);
        double edge = d > rim - 8 ? 8 : 0;
        return (int) Math.max(edge, Math.max(0, Math.round(k * height * side + bumps * fade + ridges * k)));
    }

    static int noise(int a, int b, int c) {
        return Math.floorMod(a * 73428767 ^ b * 912931 ^ c * 42317861, 100);
    }
}
