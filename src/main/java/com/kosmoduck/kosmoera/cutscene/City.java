package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.entity.HeroGear;
import com.kosmoduck.kosmoera.registry.ModEntities;
import com.kosmoduck.kosmoera.story.HeroType;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Material;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Город через 15 лет: площадь с большим фонтаном, дома героев и игрока, дома жителей по профессиям,
 * церковь на холме, парк, пруд с мостом, поля, загоны, мельница и дороги. Строится по кусочкам за тики,
 * пока игрок смотрит кат-сцены. Координаты: вправо, вверх, вперёд от центра площади.
 */
final class City extends Builder3d {
    /** До INNER — спланированная земля, дальше до OUTER — плавный переход в дикую природу. */
    private static final int INNER = 98, OUTER = 124, SIZE = OUTER * 2 + 1;
    private static final int FREE = 0, ROAD = 1, TAKEN = 2, POND = 3, BRIDGE = 4;

    /** Участок дома: центр, куда смотрит дверь и кто живёт. */
    private record Lot(int r, int f, int fr, int ff, String kind, int h) {}

    private record Style(Block wall, Block trim, Block post, Block floor, Block stairs, Block slab, Block bed, Block carpet) {}

    private final Deque<Runnable> jobs = new ArrayDeque<>();
    private final List<Lot> lots = new ArrayList<>();
    private final byte[][] mask = new byte[SIZE][SIZE];
    private final BlockPos origin;

    City(ServerLevel level, Stage stage) {
        super(level, stage);
        origin = pos(0, 0, 0);
        planLots();
        planMap();
        queueTerrain();
        jobs.add(this::roads);
        jobs.add(this::plaza);
        for (Lot lot : lots) jobs.add(() -> house(lot));
        jobs.add(this::church);
        jobs.add(this::park);
        jobs.add(this::pond);
        jobs.add(this::farms);
        jobs.add(this::pens);
        jobs.add(this::windmill);
        jobs.add(this::gate);
        jobs.add(this::greenery);
        jobs.add(this::connect);
    }

    /** Строить не дольше budget наносекунд; true — город готов. */
    boolean step(long budget) {
        long start = System.nanoTime();
        while (!jobs.isEmpty()) {
            jobs.poll().run();
            if (System.nanoTime() - start >= budget) break;
        }
        return jobs.isEmpty();
    }

    // ------------------------------------------------------------------ план

    private static final String[] INNER_KINDS = {"steve", "alex", "noor", "sunny", "ari", "efe", "player",
            "makena", "zuri", "kai", "librarian", "armorer"};
    private static final int[] INNER_ANGLES = {22, 48, 74, 106, 132, 158, 202, 228, 254, 286, 312, 338};
    private static final int[][] OUTER_LOTS = {{24, 63}, {40, 63}, {56, 63}, {104, 63}, {166, 63}, {194, 63},
            {262, 63}, {278, 63}, {340, 63}, {32, 82}, {50, 82}, {68, 82}, {98, 82}, {172, 82}, {188, 82},
            {258, 82}, {277, 82}};
    private static final String[] TRADES = {"farmer", "butcher", "cartographer", "cleric", "fletcher", "fisherman",
            "shepherd", "leatherworker", "mason", "toolsmith", "weaponsmith", "farmer", "librarian", "farmer",
            "fisherman", "shepherd", "butcher"};

    private void planLots() {
        for (int i = 0; i < INNER_ANGLES.length; i++) lot(INNER_ANGLES[i], 33, INNER_KINDS[i]);
        for (int i = 0; i < OUTER_LOTS.length; i++) lot(OUTER_LOTS[i][0], OUTER_LOTS[i][1], TRADES[i]);
    }

    private void lot(int angle, int radius, String kind) {
        double a = Math.toRadians(angle);
        int r = (int) Math.round(radius * Math.sin(a)), f = (int) Math.round(radius * Math.cos(a));
        boolean sideways = Math.abs(r) > Math.abs(f);
        lots.add(new Lot(r, f, sideways ? -Integer.signum(r) : 0, sideways ? 0 : -Integer.signum(f), kind,
                (int) Math.round(land(r, f))));
    }

    /** Рельеф без участков: мягкие холмы и ровные площадки под крупные постройки. */
    private static double land(int r, int f) {
        double h = (Terrain.value(r, f, 34, 11) - 0.5) * 9 + (Terrain.value(r, f, 14, 12) - 0.5) * 2.5 + 1;
        h = flat(h, r, f, 0, 0, 24, 14, 0);
        h = flat(h, r, f, 0, 66, 19, 14, 8);      // холм церкви
        h = flat(h, r, f, -50, 40, 19, 10, 2);    // парк
        h = flat(h, r, f, 54, 10, 15, 10, 0);     // пруд
        h = flat(h, r, f, -52, -52, 24, 10, 0);   // поля
        h = flat(h, r, f, 52, -48, 22, 10, 1);    // загоны
        h = flat(h, r, f, 52, -70, 9, 6, 1);      // амбар
        h = flat(h, r, f, -30, 80, 7, 8, 5);      // мельница
        return h;
    }

    private static double flat(double h, int r, int f, int cr, int cf, int radius, int falloff, int height) {
        double w = 1 - Terrain.smooth((Math.hypot(r - cr, f - cf) - radius) / falloff);
        return h * (1 - w) + height * w;
    }

    /** Высота поверхности (первый свободный блок) внутри города. */
    private int design(int r, int f) {
        double h = land(r, f);
        for (Lot lot : lots) {
            int d = Math.max(Math.abs(r - lot.r), Math.abs(f - lot.f));
            if (d > 12) continue;
            double w = 1 - Terrain.smooth((d - 7) / 5.0);
            h = h * (1 - w) + lot.h * w;
        }
        return (int) Math.round(h);
    }

    private static boolean inside(int r, int f) {
        return Math.abs(r) <= OUTER && Math.abs(f) <= OUTER;
    }

    private int mask(int r, int f) {
        return inside(r, f) ? mask[r + OUTER][f + OUTER] : TAKEN;
    }

    private void mark(int r, int f, int value) {
        if (inside(r, f)) mask[r + OUTER][f + OUTER] = (byte) value;
    }

    private void markRect(int r1, int f1, int r2, int f2, int value) {
        for (int r = r1; r <= r2; r++) {
            for (int f = f1; f <= f2; f++) mark(r, f, value);
        }
    }

    private void markCircle(int cr, int cf, double radius, int value) {
        int n = (int) radius;
        for (int r = -n; r <= n; r++) {
            for (int f = -n; f <= n; f++) {
                if (r * r + f * f <= radius * radius) mark(cr + r, cf + f, value);
            }
        }
    }

    private void planMap() {
        for (Lot lot : lots) markRect(lot.r - 6, lot.f - 6, lot.r + 6, lot.f + 6, TAKEN);
        markCircle(0, 0, 22.5, TAKEN);
        markRect(-10, 53, 10, 80, TAKEN);
        markCircle(-50, 40, 18.5, TAKEN);
        markRect(-70, -65, -34, -41, TAKEN);
        markRect(38, -60, 66, -34, TAKEN);
        markRect(46, -76, 58, -62, TAKEN);
        markCircle(-30, 80, 6, TAKEN);
        markCircle(54, 10, 10.5, POND);
        // главные улицы
        path(0, -96, 0, -20);
        path(0, 20, 0, 53);
        path(-20, 0, -96, 0);
        path(20, 0, 96, 0);
        ring(46);
        ring(73);
        // тропинки от дверей до ближайшей улицы
        for (Lot lot : lots) {
            List<int[]> walk = new ArrayList<>();
            for (int i = 6; i < 22; i++) {
                int r = lot.r + lot.fr * i, f = lot.f + lot.ff * i;
                if (mask(r, f) == ROAD || (Math.hypot(r, f) < 23)) break;
                walk.add(new int[]{r, f});
            }
            for (int[] c : walk) mark(c[0], c[1], ROAD);
        }
    }

    private void path(int r1, int f1, int r2, int f2) {
        int steps = (int) Math.max(1, Math.hypot(r2 - r1, f2 - f1) * 2);
        for (int i = 0; i <= steps; i++) {
            stamp((int) Math.round(r1 + (r2 - r1) * (double) i / steps), (int) Math.round(f1 + (f2 - f1) * (double) i / steps));
        }
    }

    private void ring(int radius) {
        for (int i = 0; i < radius * 16; i++) {
            double a = Math.PI * 2 * i / (radius * 16);
            stamp((int) Math.round(radius * Math.sin(a)), (int) Math.round(radius * Math.cos(a)));
        }
    }

    private void stamp(int r, int f) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int m = mask(r + a, f + b);
                if (m == FREE) mark(r + a, f + b, ROAD);
                else if (m == POND) mark(r + a, f + b, BRIDGE);
            }
        }
    }

    // ------------------------------------------------------------------ земля

    /** Рельеф ровняется по чанкам мира, чтобы не гонять один и тот же чанк по нескольку раз. */
    private void queueTerrain() {
        for (int cx = (origin.getX() - OUTER) >> 4; cx <= (origin.getX() + OUTER) >> 4; cx++) {
            for (int cz = (origin.getZ() - OUTER) >> 4; cz <= (origin.getZ() + OUTER) >> 4; cz++) {
                int x0 = cx << 4, z0 = cz << 4;
                jobs.add(() -> {
                    for (int x = x0; x < x0 + 16; x++) {
                        for (int z = z0; z < z0 + 16; z++) column(origin.getX() - x, z - origin.getZ());
                    }
                });
            }
        }
    }

    private static boolean soil(BlockState state) {
        Material m = state.getMaterial();
        return m.blocksMotion() && m != Material.WOOD && m != Material.LEAVES;
    }

    private void column(int r, int f) {
        double d = Math.hypot(r, f);
        if (d > OUTER) return;
        BlockPos at = pos(r, 0, f);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - origin.getY();
        int target;
        if (d <= INNER) {
            target = design(r, f);
        } else {
            int ground = top;
            while (ground > -40) {
                BlockState state = level.getBlockState(pos(r, ground - 1, f));
                if (soil(state) || !state.getFluidState().isEmpty()) break;
                ground--;
            }
            double k = Terrain.smooth((d - INNER) / (OUTER - INNER));
            // дальние озёра и реки не засыпаем
            if (k > 0.5 && !level.getBlockState(pos(r, ground - 1, f)).getFluidState().isEmpty()) return;
            int edge = design((int) Math.round(r * INNER / d), (int) Math.round(f * INNER / d));
            target = (int) Math.round(edge * (1 - k) + ground * k);
        }
        for (int u = top; u >= target; u--) set(r, u, f, Blocks.AIR);
        set(r, target - 1, f, Blocks.GRASS_BLOCK);
        for (int u = target - 2; u > target - 26; u--) {
            boolean solid = soil(level.getBlockState(pos(r, u, f)));
            if (solid && u < target - 4) break;
            set(r, u, f, u > target - 5 ? Blocks.DIRT : Blocks.STONE);
        }
    }

    // ------------------------------------------------------------------ улицы и площадь

    private void roads() {
        for (int r = -OUTER; r <= OUTER; r++) {
            for (int f = -OUTER; f <= OUTER; f++) {
                int m = mask(r, f);
                if (m == BRIDGE) {
                    set(r, 0, f, Blocks.SPRUCE_SLAB);
                    if (mask(r, f - 1) != BRIDGE && mask(r, f - 1) != ROAD) link(r, 1, f, Blocks.SPRUCE_FENCE);
                    if (mask(r, f + 1) != BRIDGE && mask(r, f + 1) != ROAD) link(r, 1, f, Blocks.SPRUCE_FENCE);
                }
                if (m != ROAD) continue;
                int h = design(r, f), n = noise(r, 13, f);
                set(r, h - 1, f, n < 55 ? Blocks.DIRT_PATH : n < 75 ? Blocks.GRAVEL : n < 90 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS);
                set(r, h, f, Blocks.AIR);
                // полушаг там, где дорога поднимается на блок
                boolean step = false;
                for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (mask(r + s[0], f + s[1]) == ROAD && design(r + s[0], f + s[1]) == h + 1) step = true;
                }
                if (step) set(r, h, f, Blocks.COBBLESTONE_SLAB);
            }
        }
        for (int d = 28; d <= 92; d += 12) {
            lamp(3, -d);
            lamp(-d, 3);
            lamp(d, -3);
            if (d <= 44) lamp(-3, d);
        }
        for (int a = 11; a < 360; a += 23) {
            double rad = Math.toRadians(a);
            lamp((int) Math.round(48.5 * Math.sin(rad)), (int) Math.round(48.5 * Math.cos(rad)));
            lamp((int) Math.round(75.5 * Math.sin(rad)), (int) Math.round(75.5 * Math.cos(rad)));
        }
    }

    private void lamp(int r, int f) {
        int m = mask(r, f);
        if (m == FREE) lampAt(r, design(r, f), f);
    }

    private void lampAt(int r, int h, int f) {
        set(r, h, f, Blocks.COBBLESTONE_WALL);
        link(r, h + 1, f, Blocks.SPRUCE_FENCE);
        link(r, h + 2, f, Blocks.SPRUCE_FENCE);
        set(r, h + 3, f, Blocks.LANTERN);
    }

    private void plaza() {
        for (int r = -22; r <= 22; r++) {
            for (int f = -22; f <= 22; f++) {
                double d = Math.hypot(r, f);
                if (d > 22.3) continue;
                int n = noise(r, 9, f);
                Block paving = Math.abs(d - 21) < 1 || Math.abs(d - 11) < 0.7 ? Blocks.POLISHED_ANDESITE
                        : Math.abs(r) <= 2 || Math.abs(f) <= 2 ? Blocks.SMOOTH_STONE
                        : n < 18 ? Blocks.COBBLESTONE : n < 30 ? Blocks.ANDESITE : Blocks.STONE_BRICKS;
                set(r, -1, f, paving);
            }
        }
        // большой фонтан в три яруса с яйцом наверху
        for (int r = -7; r <= 7; r++) {
            for (int f = -7; f <= 7; f++) {
                double d = Math.hypot(r, f);
                if (d > 7.3) continue;
                set(r, -2, f, Blocks.SEA_LANTERN);
                set(r, -1, f, Blocks.WATER);
                if (d > 5.9) {
                    set(r, -1, f, Blocks.STONE_BRICKS);
                    set(r, 0, f, Blocks.STONE_BRICK_SLAB);
                }
            }
        }
        for (int r = -2; r <= 2; r++) {
            for (int f = -2; f <= 2; f++) {
                if (r * r + f * f > 5) continue;
                fill(r, -1, f, r, 1, f, Blocks.STONE_BRICKS);
                set(r, 2, f, r * r + f * f >= 4 ? Blocks.STONE_BRICK_SLAB : Blocks.WATER);
            }
        }
        fill(0, 1, 0, 0, 4, 0, Blocks.CHISELED_STONE_BRICKS);
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(s[0], 4, s[1], Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP)
                    .setValue(StairBlock.FACING, toward(-s[0], -s[1])));
        }
        set(0, 5, 0, Blocks.DRAGON_EGG);
        for (int r : new int[]{-13, 13}) {
            for (int f : new int[]{-8, 8}) stall(r, f, (r < 0) == (f < 0) ? Blocks.RED_WOOL : Blocks.BLUE_WOOL);
        }
        for (int a = 30; a < 360; a += 60) {
            double rad = Math.toRadians(a);
            int r = (int) Math.round(9.5 * Math.sin(rad)), f = (int) Math.round(9.5 * Math.cos(rad));
            bench(r, 0, f, Math.abs(r) > Math.abs(f) ? Integer.signum(r) : 0, Math.abs(r) > Math.abs(f) ? 0 : Integer.signum(f));
        }
        for (int a = 45; a < 360; a += 45) {
            double rad = Math.toRadians(a);
            int r = (int) Math.round(18 * Math.sin(rad)), f = (int) Math.round(18 * Math.cos(rad));
            if (Math.abs(r) > 2 && Math.abs(f) > 2) {
                lampAt(r, 0, f);
                planter(r + 2, 0, f);
            }
        }
    }

    private void stall(int r, int f, Block wool) {
        for (int a : new int[]{-2, 2}) {
            for (int b : new int[]{-1, 1}) {
                for (int u = 0; u <= 2; u++) link(r + a, u, f + b, Blocks.OAK_FENCE);
            }
        }
        for (int a = -2; a <= 2; a++) fill(r + a, 3, f - 1, r + a, 3, f + 1, a % 2 == 0 ? wool : Blocks.WHITE_WOOL);
        set(r - 1, 0, f + 1, Blocks.BARREL);
        set(r, 0, f + 1, Blocks.COMPOSTER);
        set(r + 1, 0, f + 1, Blocks.BARREL);
        set(r + 1, 1, f + 1, Blocks.CAKE);
        set(r - 1, 1, f + 1, Blocks.MELON);
    }

    /** Скамейка из трёх ступенек; (br, bf) — в какую сторону спинка. */
    private void bench(int r, int u, int f, int br, int bf) {
        BlockState seat = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(br, bf));
        int ar = bf != 0 ? 1 : 0, af = br != 0 ? 1 : 0;
        for (int i = -1; i <= 1; i++) set(r + ar * i, u, f + af * i, seat);
        set(r + ar * 2, u, f + af * 2, Blocks.SPRUCE_LOG);
        set(r - ar * 2, u, f - af * 2, Blocks.SPRUCE_LOG);
    }

    private void planter(int r, int u, int f) {
        set(r, u, f, Blocks.MOSS_BLOCK);
        set(r, u + 1, f, noise(r, u, f) < 50 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
    }

    // ------------------------------------------------------------------ дома

    private static Style style(String kind) {
        return switch (kind) {
            case "steve" -> new Style(Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS,
                    Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.CYAN_BED, Blocks.CYAN_CARPET);
            case "alex" -> new Style(Blocks.SPRUCE_PLANKS, Blocks.MOSSY_COBBLESTONE, Blocks.SPRUCE_LOG, Blocks.OAK_PLANKS,
                    Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, Blocks.GREEN_BED, Blocks.GREEN_CARPET);
            case "noor" -> new Style(Blocks.WARPED_PLANKS, Blocks.BLACKSTONE, Blocks.STRIPPED_WARPED_STEM, Blocks.SPRUCE_PLANKS,
                    Blocks.WARPED_STAIRS, Blocks.WARPED_SLAB, Blocks.PURPLE_BED, Blocks.PURPLE_CARPET);
            case "sunny" -> new Style(Blocks.YELLOW_TERRACOTTA, Blocks.BRICKS, Blocks.STRIPPED_ACACIA_LOG, Blocks.BIRCH_PLANKS,
                    Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.YELLOW_BED, Blocks.YELLOW_CARPET);
            case "ari" -> new Style(Blocks.CRIMSON_PLANKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRIMSON_STEM, Blocks.DARK_OAK_PLANKS,
                    Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.RED_BED, Blocks.RED_CARPET);
            case "efe" -> new Style(Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.BIRCH_PLANKS,
                    Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, Blocks.BLUE_BED, Blocks.BLUE_CARPET);
            case "makena" -> new Style(Blocks.QUARTZ_BRICKS, Blocks.AMETHYST_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.DARK_OAK_PLANKS,
                    Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICK_SLAB, Blocks.PINK_BED, Blocks.PINK_CARPET);
            case "zuri" -> new Style(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_PLANKS,
                    Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.LIGHT_BLUE_BED, Blocks.LIGHT_BLUE_CARPET);
            case "kai" -> new Style(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.MANGROVE_LOG, Blocks.MANGROVE_PLANKS,
                    Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB, Blocks.ORANGE_BED, Blocks.ORANGE_CARPET);
            case "player" -> new Style(Blocks.CALCITE, Blocks.POLISHED_DEEPSLATE, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.SPRUCE_PLANKS,
                    Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.RED_BED, Blocks.LIGHT_GRAY_CARPET);
            case "farmer", "shepherd" -> new Style(Blocks.WHITE_TERRACOTTA, Blocks.COBBLESTONE, Blocks.SPRUCE_LOG, Blocks.OAK_PLANKS,
                    Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.WHITE_BED, Blocks.LIME_CARPET);
            case "librarian", "cartographer" -> new Style(Blocks.OAK_PLANKS, Blocks.BRICKS, Blocks.OAK_LOG, Blocks.SPRUCE_PLANKS,
                    Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BROWN_BED, Blocks.BROWN_CARPET);
            case "butcher", "leatherworker" -> new Style(Blocks.BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DARK_OAK_LOG, Blocks.OAK_PLANKS,
                    Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_SLAB, Blocks.GRAY_BED, Blocks.RED_CARPET);
            case "fisherman", "cleric" -> new Style(Blocks.BIRCH_PLANKS, Blocks.STONE_BRICKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS,
                    Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.LIGHT_BLUE_BED, Blocks.CYAN_CARPET);
            case "fletcher", "mason" -> new Style(Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.OAK_LOG, Blocks.OAK_PLANKS,
                    Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB, Blocks.GREEN_BED, Blocks.MOSS_CARPET);
            default -> new Style(Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.DARK_OAK_LOG, Blocks.OAK_PLANKS,
                    Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.BLACK_BED, Blocks.GRAY_CARPET);
        };
    }

    private static boolean important(String kind) {
        if (kind.equals("player")) return true;
        for (HeroType type : HeroType.values()) if (type.id().equals(kind)) return true;
        return false;
    }

    /** Локальные координаты дома: x — поперёк фасада, z — к двери. */
    private BlockPos local(Lot lot, int x, int u, int z) {
        return pos(lot.r + x * lot.ff + z * lot.fr, lot.h + u, lot.f - x * lot.fr + z * lot.ff);
    }

    private Direction dir(Lot lot, int x, int z) {
        return toward(x * lot.ff + z * lot.fr, -x * lot.fr + z * lot.ff);
    }

    private void put(Lot lot, int x, int u, int z, BlockState state) {
        level.setBlock(local(lot, x, u, z), state, 2 | 16);
    }

    private void put(Lot lot, int x, int u, int z, Block block) {
        put(lot, x, u, z, block.defaultBlockState());
    }

    private void linked(Lot lot, int x, int u, int z, Block block) {
        link(lot.r + x * lot.ff + z * lot.fr, lot.h + u, lot.f - x * lot.fr + z * lot.ff, block);
    }

    private void joined(Lot lot, int x, int u, int z) {
        joinLater(lot.r + x * lot.ff + z * lot.fr, lot.h + u, lot.f - x * lot.fr + z * lot.ff);
    }

    /** Блок мебели, повёрнутый лицом в локальную сторону. */
    private void furniture(Lot lot, int x, int u, int z, Block block, int faceX, int faceZ) {
        BlockState state = block.defaultBlockState();
        Direction side = dir(lot, faceX, faceZ);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, side);
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, side);
        }
        put(lot, x, u, z, state);
    }

    private BlockState stairs(Lot lot, Block block, int x, int z) {
        return block.defaultBlockState().setValue(StairBlock.FACING, dir(lot, x, z));
    }

    private void house(Lot lot) {
        Style s = style(lot.kind);
        boolean big = important(lot.kind);
        int floors = big || noise(lot.r, 1, lot.f) < 55 ? 2 : 1;
        int roof = lot.kind.equals("player") ? 0 : Math.floorMod(lot.r * 7 + lot.f * 3 + lot.kind.length(), 3);
        int top = floors == 2 ? 9 : 4;

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                put(lot, x, -1, z, s.floor);
                put(lot, x, -2, z, Blocks.COBBLESTONE);
                for (int u = 0; u <= top + 7; u++) put(lot, x, u, z, Blocks.AIR);
            }
        }
        // стены с угловыми брёвнами и поясом между этажами
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
                boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
                for (int u = 0; u < top; u++) {
                    if (corner) put(lot, x, u, z, s.post);
                    else if (edge) put(lot, x, u, z, u == 0 ? s.trim : u == 4 ? s.trim : s.wall);
                    else if (u == 4) put(lot, x, u, z, s.floor);
                }
                if (floors == 1 && !edge) put(lot, x, 4, z, s.floor);
                if (floors == 1 && edge) put(lot, x, 4, z, corner ? s.post : s.trim);
            }
        }
        // окна
        for (int k = 0; k < floors; k++) {
            int u = k * 5 + 1;
            for (int side : new int[]{-2, 2}) {
                for (int h = 0; h <= 1; h++) {
                    linked(lot, side, u + h, 4, Blocks.GLASS_PANE);
                    linked(lot, side, u + h, -4, Blocks.GLASS_PANE);
                    linked(lot, 4, u + h, side, Blocks.GLASS_PANE);
                    linked(lot, -4, u + h, side, Blocks.GLASS_PANE);
                }
            }
        }
        door(lot, 0, 0, s);
        roof(lot, s, roof, top);
        porch(lot, s, floors);
        if (floors == 2) stairwell(lot, s);
        interior(lot, s, floors);
        if (big) nameSign(lot);
    }

    private void door(Lot lot, int x, int u, Style s) {
        Block door = s.floor == Blocks.MANGROVE_PLANKS ? Blocks.MANGROVE_DOOR
                : s.floor == Blocks.BIRCH_PLANKS ? Blocks.BIRCH_DOOR
                : s.floor == Blocks.SPRUCE_PLANKS ? Blocks.SPRUCE_DOOR
                : s.floor == Blocks.DARK_OAK_PLANKS ? Blocks.DARK_OAK_DOOR : Blocks.OAK_DOOR;
        BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, dir(lot, 0, -1));
        put(lot, x, u, 4, state);
        put(lot, x, u + 1, 4, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private void roof(Lot lot, Style s, int roof, int top) {
        if (roof == 2) {
            // плоская крыша-терраса с оградой и зеленью
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == 5) put(lot, x, top, z, s.slab);
                    else put(lot, x, top, z, s.floor);
                }
            }
            for (int i = -4; i <= 4; i++) {
                linked(lot, i, top + 1, -4, Blocks.OAK_FENCE);
                linked(lot, i, top + 1, 4, Blocks.OAK_FENCE);
                linked(lot, -4, top + 1, i, Blocks.OAK_FENCE);
                linked(lot, 4, top + 1, i, Blocks.OAK_FENCE);
            }
            for (int x : new int[]{-3, 3}) {
                for (int z : new int[]{-3, 3}) {
                    put(lot, x, top + 1, z, Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
                put(lot, x, top + 2, -3, Blocks.LANTERN);
            }
            // надстройка с крышей над беседкой
            for (int x : new int[]{-2, 2}) {
                for (int z : new int[]{-2, 2}) {
                    for (int u = 1; u <= 3; u++) linked(lot, x, top + u, z, Blocks.OAK_FENCE);
                }
            }
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) put(lot, x, top + 4, z, s.slab);
            }
            return;
        }
        if (roof == 0) {
            // двускатная крыша с фронтоном на фасад
            for (int i = 0; i <= 4; i++) {
                for (int z = -5; z <= 5; z++) {
                    put(lot, -5 + i, top + i, z, stairs(lot, s.stairs, 1, 0));
                    put(lot, 5 - i, top + i, z, stairs(lot, s.stairs, -1, 0));
                }
                for (int x = -(4 - i); x <= 4 - i; x++) {
                    put(lot, x, top + i, -4, s.wall);
                    put(lot, x, top + i, 4, s.wall);
                }
            }
            for (int z = -5; z <= 5; z++) put(lot, 0, top + 5, z, s.slab);
            linked(lot, 0, top + 1, 4, Blocks.GLASS_PANE);
            linked(lot, 0, top + 1, -4, Blocks.GLASS_PANE);
        } else {
            // шатровая крыша
            for (int i = 0; i <= 4; i++) {
                int w = 5 - i;
                for (int a = -w; a <= w; a++) {
                    put(lot, a, top + i, -w, stairs(lot, s.stairs, 0, 1));
                    put(lot, a, top + i, w, stairs(lot, s.stairs, 0, -1));
                    if (Math.abs(a) < w) {
                        put(lot, -w, top + i, a, stairs(lot, s.stairs, 1, 0));
                        put(lot, w, top + i, a, stairs(lot, s.stairs, -1, 0));
                    }
                }
                for (int a : new int[]{-w, w}) {
                    for (int c : new int[]{-w, w}) joined(lot, a, top + i, c);
                }
            }
            put(lot, 0, top + 4, 0, s.wall);
            put(lot, 0, top + 5, 0, s.slab);
        }
        // труба с дымком
        for (int u = top; u <= top + 5; u++) put(lot, 3, u, -3, Blocks.BRICKS);
        put(lot, 3, top + 6, -3, Blocks.CAMPFIRE);
    }

    private void porch(Lot lot, Style s, int floors) {
        for (int x = -2; x <= 2; x++) {
            for (int z = 5; z <= 6; z++) {
                put(lot, x, -1, z, s.floor);
                for (int u = 0; u <= 4; u++) put(lot, x, u, z, Blocks.AIR);
                if (floors == 2) put(lot, x, 4, z, s.floor);
                else put(lot, x, 3, z, s.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
        }
        int post = floors == 2 ? 3 : 2;
        for (int x : new int[]{-2, 2}) {
            for (int u = 0; u <= post; u++) linked(lot, x, u, 6, Blocks.OAK_FENCE);
        }
        put(lot, 1, floors == 2 ? 3 : 2, 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x : new int[]{-3, 3}) {
            put(lot, x, -1, 5, Blocks.MOSS_BLOCK);
            put(lot, x, 0, 5, noise(lot.r, x, lot.f) < 50 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
        }
        if (floors == 2) {
            // балкон над крыльцом
            for (int x = -2; x <= 2; x++) linked(lot, x, 5, 6, Blocks.OAK_FENCE);
            for (int x : new int[]{-2, 2}) linked(lot, x, 5, 5, Blocks.OAK_FENCE);
            door(lot, 0, 5, s);
            put(lot, -1, 5, 5, Blocks.POTTED_RED_TULIP);
        }
    }

    private void stairwell(Lot lot, Style s) {
        for (int z = -2; z <= 2; z++) put(lot, -3, 4, z, Blocks.AIR);
        for (int i = 0; i <= 4; i++) {
            int z = 2 - i;
            put(lot, -3, i, z, stairs(lot, s.stairs, 0, -1));
            for (int u = 0; u < i; u++) put(lot, -3, u, z, s.wall);
        }
        for (int z = -1; z <= 2; z++) linked(lot, -2, 5, z, Blocks.OAK_FENCE);
    }

    private static Block[] theme(String kind) {
        return switch (kind) {
            case "steve" -> new Block[]{Blocks.BLAST_FURNACE, Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.DEEPSLATE_DIAMOND_ORE};
            case "alex" -> new Block[]{Blocks.FLETCHING_TABLE, Blocks.TARGET, Blocks.BARREL, Blocks.COMPOSTER};
            case "noor" -> new Block[]{Blocks.BREWING_STAND, Blocks.CAULDRON, Blocks.BREWING_STAND, Blocks.POTTED_ALLIUM};
            case "sunny" -> new Block[]{Blocks.COMPOSTER, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.CAKE};
            case "ari" -> new Block[]{Blocks.SMITHING_TABLE, Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.NETHERITE_BLOCK};
            case "efe" -> new Block[]{Blocks.CARTOGRAPHY_TABLE, Blocks.LECTERN, Blocks.BARREL, Blocks.BOOKSHELF};
            case "makena" -> new Block[]{Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.LECTERN, Blocks.BOOKSHELF};
            case "zuri" -> new Block[]{Blocks.BARREL, Blocks.SEA_LANTERN, Blocks.PRISMARINE, Blocks.BARREL};
            case "kai" -> new Block[]{Blocks.BARREL, Blocks.CAULDRON, Blocks.SMOKER, Blocks.BARREL};
            case "player" -> new Block[]{Blocks.ENCHANTING_TABLE, Blocks.ANVIL, Blocks.BREWING_STAND, Blocks.SMITHING_TABLE};
            case "farmer" -> new Block[]{Blocks.COMPOSTER, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.PUMPKIN};
            case "librarian" -> new Block[]{Blocks.LECTERN, Blocks.BOOKSHELF, Blocks.BOOKSHELF, Blocks.BOOKSHELF};
            case "armorer" -> new Block[]{Blocks.BLAST_FURNACE, Blocks.ANVIL, Blocks.SMITHING_TABLE, Blocks.IRON_BLOCK};
            case "butcher" -> new Block[]{Blocks.SMOKER, Blocks.BARREL, Blocks.SMOKER, Blocks.HAY_BLOCK};
            case "cartographer" -> new Block[]{Blocks.CARTOGRAPHY_TABLE, Blocks.LECTERN, Blocks.BOOKSHELF, Blocks.BARREL};
            case "cleric" -> new Block[]{Blocks.BREWING_STAND, Blocks.CANDLE, Blocks.AMETHYST_BLOCK, Blocks.CAULDRON};
            case "fletcher" -> new Block[]{Blocks.FLETCHING_TABLE, Blocks.TARGET, Blocks.BARREL, Blocks.HAY_BLOCK};
            case "fisherman" -> new Block[]{Blocks.BARREL, Blocks.CAULDRON, Blocks.BARREL, Blocks.SMOKER};
            case "shepherd" -> new Block[]{Blocks.LOOM, Blocks.WHITE_WOOL, Blocks.RED_WOOL, Blocks.BLUE_WOOL};
            case "leatherworker" -> new Block[]{Blocks.CAULDRON, Blocks.BARREL, Blocks.CAULDRON, Blocks.LOOM};
            case "mason" -> new Block[]{Blocks.STONECUTTER, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_GRANITE, Blocks.CHISELED_STONE_BRICKS};
            case "toolsmith" -> new Block[]{Blocks.SMITHING_TABLE, Blocks.GRINDSTONE, Blocks.ANVIL, Blocks.BARREL};
            default -> new Block[]{Blocks.GRINDSTONE, Blocks.ANVIL, Blocks.BARREL, Blocks.SMITHING_TABLE};
        };
    }

    private void interior(Lot lot, Style s, int floors) {
        put(lot, 0, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x = -1; x <= 1; x++) {
            for (int z = 0; z <= 2; z++) put(lot, x, 0, z, s.carpet);
        }
        // стол со стульями
        linked(lot, 0, 0, 0, Blocks.OAK_FENCE);
        put(lot, 0, 1, 0, Blocks.OAK_PRESSURE_PLATE);
        put(lot, 1, 0, 0, stairs(lot, s.stairs, 1, 0));
        put(lot, -1, 0, 0, stairs(lot, s.stairs, -1, 0));
        // кухня у задней стены
        furniture(lot, 3, 0, -3, Blocks.CRAFTING_TABLE, 0, 1);
        furniture(lot, 2, 0, -3, Blocks.FURNACE, 0, 1);
        furniture(lot, 1, 0, -3, Blocks.SMOKER, 0, 1);
        put(lot, 1, 1, -3, Blocks.POTTED_FERN);
        Block[] theme = theme(lot.kind);
        for (int i = 0; i < theme.length; i++) furniture(lot, 3, 0, -1 + i, theme[i], -1, 0);

        if (floors == 2) {
            chest(lot, -1, 0, -3, lot.kind.equals("player"));
            bed(lot, 1, 5, -3, 1, s.bed);
            chest(lot, 3, 5, -3, false);
            put(lot, -1, 5, -3, Blocks.BOOKSHELF);
            put(lot, 0, 5, -3, Blocks.BOOKSHELF);
            put(lot, -1, 6, -3, Blocks.POTTED_AZURE_BLUET);
            put(lot, 0, 8, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            for (int x = 0; x <= 2; x++) {
                for (int z = -1; z <= 1; z++) put(lot, x, 5, z, s.carpet);
            }
            furniture(lot, 3, 5, 2, Blocks.LOOM, -1, 0);
            put(lot, 3, 5, 0, Blocks.BOOKSHELF);
            if (lot.kind.equals("player")) {
                for (int z = -1; z <= 1; z++) {
                    put(lot, 3, 5, z, Blocks.BOOKSHELF);
                    put(lot, 3, 6, z, Blocks.BOOKSHELF);
                }
                put(lot, 1, 5, 0, Blocks.ENCHANTING_TABLE);
            }
        } else {
            bed(lot, -2, 0, -3, -1, s.bed);
            chest(lot, 0, 0, -3, false);
        }
    }

    /** Кровать: ноги в (x), изголовье на шаг в сторону side. */
    private void bed(Lot lot, int x, int u, int z, int side, Block bed) {
        BlockState state = bed.defaultBlockState().setValue(BedBlock.FACING, dir(lot, side, 0));
        put(lot, x, u, z, state.setValue(BedBlock.PART, BedPart.FOOT));
        put(lot, x + side, u, z, state.setValue(BedBlock.PART, BedPart.HEAD));
    }

    private void chest(Lot lot, int x, int u, int z, boolean treasure) {
        Direction facing = dir(lot, 0, 1);
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        BlockPos at = local(lot, x, u, z);
        if (!treasure) {
            level.setBlock(at, state, 2 | 16);
            fillChest(at, new ItemStack(Items.BREAD, 8), new ItemStack(Items.TORCH, 16), new ItemStack(Items.OAK_PLANKS, 32));
            return;
        }
        BlockPos other = at.relative(facing.getClockWise());
        level.setBlock(at, state.setValue(ChestBlock.TYPE, ChestType.LEFT), 2 | 16);
        level.setBlock(other, state.setValue(ChestBlock.TYPE, ChestType.RIGHT), 2 | 16);
        fillChest(at, new ItemStack(Items.GOLDEN_APPLE, 8), new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.ARROW, 64),
                new ItemStack(Items.IRON_INGOT, 32), new ItemStack(Items.EMERALD, 24), new ItemStack(Items.COOKED_BEEF, 32));
        fillChest(other, new ItemStack(Items.DIAMOND, 8), new ItemStack(Items.OAK_LOG, 64), new ItemStack(Items.COBBLESTONE, 64),
                new ItemStack(Items.BOOK, 6), new ItemStack(Items.EXPERIENCE_BOTTLE, 16));
    }

    private void fillChest(BlockPos at, ItemStack... items) {
        if (level.getBlockEntity(at) instanceof ChestBlockEntity chest) {
            for (int i = 0; i < items.length; i++) chest.setItem(i * 4 + 1, items[i]);
        }
    }

    private void nameSign(Lot lot) {
        put(lot, 1, 1, 5, Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, dir(lot, 0, 1)));
        if (level.getBlockEntity(local(lot, 1, 1, 5)) instanceof SignBlockEntity sign) {
            sign.setMessage(1, Component.translatable(lot.kind.equals("player")
                    ? "sign.kosmoera.player" : "hero.kosmoera." + lot.kind));
            sign.setChanged();
        }
    }

    // ------------------------------------------------------------------ большие постройки

    private void church() {
        final int h = 8;
        for (int r = -7; r <= 7; r++) {
            for (int f = 56; f <= 78; f++) {
                set(r, h - 1, f, Blocks.POLISHED_ANDESITE);
                for (int u = h; u <= h + 18; u++) set(r, u, f, Blocks.AIR);
            }
        }
        // неф: стены, контрфорсы и высокие витражи
        Block[] glass = {Blocks.BLUE_STAINED_GLASS_PANE, Blocks.PURPLE_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE};
        for (int r = -6; r <= 6; r++) {
            for (int f = 57; f <= 77; f++) {
                if (Math.abs(r) != 6 && f != 57 && f != 77) continue;
                for (int u = 0; u < 9; u++) set(r, h + u, f, u == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
            }
        }
        for (int f = 61; f <= 73; f += 4) {
            for (int r : new int[]{-6, 6}) {
                for (int u = 2; u <= 6; u++) {
                    link(r, h + u, f, glass[(f / 4) % 3]);
                    link(r, h + u, f + 1, glass[(f / 4) % 3]);
                }
                int out = r > 0 ? r + 1 : r - 1;
                fill(out, h, f - 2, out, h + 6, f - 2, Blocks.STONE_BRICKS);
                set(out, h + 7, f - 2, Blocks.STONE_BRICK_SLAB);
            }
        }
        for (int r = -2; r <= 2; r++) {
            for (int u = 3; u <= 7; u++) {
                if (Math.abs(r) + Math.abs(u - 5) <= 3) link(r, h + u, 77, glass[Math.abs(r + u) % 3]);
            }
        }
        // крыша
        for (int i = 0; i <= 6; i++) {
            for (int f = 56; f <= 78; f++) {
                set(-7 + i, h + 9 + i, f, Blocks.DARK_PRISMARINE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(1, 0)));
                set(7 - i, h + 9 + i, f, Blocks.DARK_PRISMARINE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(-1, 0)));
            }
            for (int r = -(6 - i); r <= 6 - i; r++) {
                set(r, h + 9 + i, 57, Blocks.STONE_BRICKS);
                set(r, h + 9 + i, 77, Blocks.STONE_BRICKS);
            }
        }
        for (int f = 56; f <= 78; f++) set(0, h + 16, f, Blocks.DARK_PRISMARINE_SLAB);
        // колокольня над входом
        for (int r = -3; r <= 3; r++) {
            for (int f = 53; f <= 59; f++) {
                set(r, h - 1, f, Blocks.POLISHED_ANDESITE);
                boolean edge = Math.abs(r) == 3 || f == 53 || f == 59;
                for (int u = 0; u < 22; u++) {
                    boolean corner = Math.abs(r) == 3 && (f == 53 || f == 59);
                    if (edge) set(r, h + u, f, corner ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                    else set(r, h + u, f, u == 16 && (r != 0 || f != 56) ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                            : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // проёмы колокольни
        for (int r = -1; r <= 1; r++) {
            for (int u = 17; u <= 20; u++) {
                set(r, h + u, 53, Blocks.AIR);
                set(r, h + u, 59, Blocks.AIR);
                set(-3, h + u, 56 + r, Blocks.AIR);
                set(3, h + u, 56 + r, Blocks.AIR);
            }
        }
        fill(-2, h + 21, 56, 2, h + 21, 56, Blocks.SPRUCE_PLANKS);
        set(0, h + 20, 56, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        for (int i = 0; i <= 4; i++) {
            int w = 4 - i;
            for (int a = -w; a <= w; a++) {
                for (int b = -w; b <= w; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) == w) {
                        set(a, h + 22 + i * 2, 56 + b, Blocks.WAXED_OXIDIZED_CUT_COPPER);
                        set(a, h + 23 + i * 2, 56 + b, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB);
                    }
                }
            }
        }
        for (int u = 31; u <= 34; u++) link(0, h + u, 56, Blocks.IRON_BARS);
        // круглое окно и двери
        for (int r = -1; r <= 1; r++) {
            for (int u = 8; u <= 10; u++) link(r, h + u, 53, glass[Math.abs(r + u) % 3]);
        }
        fill(-1, h, 53, 1, h + 3, 53, Blocks.AIR);
        fill(-2, h, 57, 2, h + 5, 59, Blocks.AIR);
        for (int r : new int[]{-1, 1}) {
            BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, toward(0, 1));
            set(r, h, 53, door);
            set(r, h + 1, 53, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        fill(0, h, 53, 0, h + 1, 53, Blocks.AIR);
        fill(-1, h + 2, 53, 1, h + 3, 53, Blocks.CHISELED_STONE_BRICKS);
        // убранство: ковровая дорожка, лавки, алтарь, свечи, люстры
        for (int f = 54; f <= 72; f++) set(0, h, f, Blocks.RED_CARPET);
        BlockState pew = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(0, -1));
        for (int f = 61; f <= 70; f += 2) {
            for (int r = 2; r <= 4; r++) {
                set(-r, h, f, pew);
                set(r, h, f, pew);
            }
        }
        fill(-3, h, 74, 3, h, 76, Blocks.SMOOTH_QUARTZ);
        fill(-1, h + 1, 75, 1, h + 1, 75, Blocks.QUARTZ_PILLAR);
        for (int r : new int[]{-2, 2}) set(r, h + 1, 75, Blocks.CANDLE.defaultBlockState()
                .setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        set(0, h + 2, 75, Blocks.GOLD_BLOCK);
        set(-4, h, 73, Blocks.LECTERN);
        set(4, h, 73, Blocks.FLOWERING_AZALEA);
        for (int f = 61; f <= 73; f += 6) {
            for (int u = 12; u <= 15; u++) link(0, h + u, f, Blocks.CHAIN);
            set(0, h + 11, f, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            for (int r : new int[]{-5, 5}) lampAt(r, h, f);
        }
        for (int r : new int[]{-5, 5}) lampAt(r, h, 53);
    }

    private void park() {
        final int cr = -50, cf = 40, h = 2;
        for (int r = -18; r <= 18; r++) {
            for (int f = -18; f <= 18; f++) {
                double d = Math.hypot(r, f);
                if (d > 18) continue;
                if (d < 4.5 || Math.abs(d - 10) < 1.2 || (d > 4 && (Math.abs(r) <= 1 || Math.abs(f) <= 1))) {
                    set(cr + r, h - 1, cf + f, noise(r, 2, f) < 25 ? Blocks.GRAVEL : Blocks.DIRT_PATH);
                } else if (d > 17 && Math.abs(r) > 2 && Math.abs(f) > 2) {
                    link(cr + r, h, cf + f, Blocks.SPRUCE_FENCE);
                } else {
                    int n = noise(r, 4, f);
                    if (n < 14) set(cr + r, h, cf + f, Blocks.GRASS);
                    else if (n < 18) set(cr + r, h, cf + f, Blocks.POPPY);
                    else if (n < 22) set(cr + r, h, cf + f, Blocks.CORNFLOWER);
                    else if (n < 26) set(cr + r, h, cf + f, Blocks.ALLIUM);
                }
            }
        }
        // фонтан
        for (int r = -3; r <= 3; r++) {
            for (int f = -3; f <= 3; f++) {
                double d = Math.hypot(r, f);
                if (d > 3.3) continue;
                set(cr + r, h - 2, cf + f, Blocks.STONE_BRICKS);
                if (d > 2.3) set(cr + r, h, cf + f, Blocks.MOSSY_STONE_BRICK_SLAB);
                else set(cr + r, h - 1, cf + f, Blocks.WATER);
            }
        }
        fill(cr, h - 1, cf, cr, h + 2, cf, Blocks.QUARTZ_PILLAR);
        set(cr, h + 3, cf, Blocks.WATER);
        bench(cr + 7, h, cf + 7, 1, 0);
        bench(cr - 7, h, cf + 7, 0, 1);
        bench(cr - 7, h, cf - 7, -1, 0);
        bench(cr + 7, h, cf - 7, 0, -1);
        for (int[] l : new int[][]{{3, 12}, {-12, 3}, {-3, -12}, {12, -3}}) lampAt(cr + l[0], h, cf + l[1]);
        int[][] trees = {{8, 13}, {-13, 9}, {-9, -13}, {13, -8}, {6, -6}, {-6, 6}};
        for (int i = 0; i < trees.length; i++) {
            Block log = i % 2 == 0 ? Blocks.BIRCH_LOG : Blocks.OAK_LOG;
            tree(cr + trees[i][0], cf + trees[i][1], h, 5, log,
                    i % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : i % 2 == 0 ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES);
        }
        // беседка
        int gr = cr - 12, gf = cf - 1;
        fill(gr - 2, h - 1, gf - 2, gr + 2, h - 1, gf + 2, Blocks.SPRUCE_PLANKS);
        for (int a : new int[]{-2, 2}) {
            for (int b : new int[]{-2, 2}) {
                for (int u = 0; u <= 2; u++) link(gr + a, h + u, gf + b, Blocks.OAK_FENCE);
            }
        }
        fill(gr - 3, h + 3, gf - 3, gr + 3, h + 3, gf + 3, Blocks.DARK_OAK_SLAB);
        fill(gr - 1, h + 4, gf - 1, gr + 1, h + 4, gf + 1, Blocks.DARK_OAK_SLAB);
        set(gr, h + 3, gf, Blocks.DARK_OAK_PLANKS);
        set(gr, h + 2, gf, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void pond() {
        for (int r = -12; r <= 12; r++) {
            for (int f = -12; f <= 12; f++) {
                int wr = 54 + r, wf = 10 + f;
                if (mask(wr, wf) == ROAD) continue;
                double d = Math.hypot(r, f) + (Terrain.value(wr, wf, 5, 61) - 0.5) * 3;
                if (d > 10.5) {
                    if (d < 12.5 && mask(wr, wf) == FREE && noise(r, 6, f) < 20) set(wr, 0, wf, Blocks.FERN);
                    continue;
                }
                int depth = d < 5 ? 3 : d < 8 ? 2 : 1;
                for (int u = -depth; u <= -1; u++) set(wr, u, wf, Blocks.WATER);
                set(wr, -depth - 1, wf, noise(r, 7, f) < 40 ? Blocks.SAND.defaultBlockState()
                        : Blocks.CLAY.defaultBlockState());
                set(wr, -depth - 2, wf, Blocks.DIRT);
                if (mask(wr, wf) != BRIDGE && d > 6 && noise(r, 8, f) < 10) set(wr, 0, wf, Blocks.LILY_PAD);
            }
        }
        // мостки рыбака
        for (int f = 21; f >= 15; f--) {
            fill(53, 0, f, 55, 0, f, Blocks.SPRUCE_SLAB);
            if (f % 3 == 0) {
                fill(53, -3, f, 53, -1, f, Blocks.SPRUCE_LOG);
                fill(55, -3, f, 55, -1, f, Blocks.SPRUCE_LOG);
            }
        }
        set(55, 1, 20, Blocks.BARREL);
        link(53, 1, 15, Blocks.SPRUCE_FENCE);
        set(53, 2, 15, Blocks.LANTERN);
    }

    private void farms() {
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.WHEAT, Blocks.BEETROOTS, Blocks.PUMPKIN};
        for (int i = 0; i < 6; i++) {
            int r0 = -68 + (i % 3) * 11, f0 = -63 + (i / 3) * 12;
            for (int r = 0; r <= 8; r++) {
                for (int f = 0; f <= 9; f++) {
                    boolean border = r == 0 || r == 8 || f == 0 || f == 9;
                    if (border) {
                        set(r0 + r, -1, f0 + f, Blocks.STRIPPED_OAK_LOG);
                    } else if (r == 4) {
                        set(r0 + r, -1, f0 + f, Blocks.WATER);
                    } else if (crops[i] == Blocks.PUMPKIN) {
                        if (r % 2 == 1) {
                            set(r0 + r, -1, f0 + f, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                            set(r0 + r, 0, f0 + f, Blocks.MELON_STEM.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
                        } else if (f % 2 == 0) {
                            set(r0 + r, 0, f0 + f, f < 5 ? Blocks.PUMPKIN : Blocks.MELON);
                        }
                    } else {
                        set(r0 + r, -1, f0 + f, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                        CropBlock crop = (CropBlock) crops[i];
                        set(r0 + r, 0, f0 + f, crop.getStateForAge(Math.max(0, crop.getMaxAge() - noise(r, i, f) / 60)));
                    }
                }
            }
            set(r0, 0, f0, Blocks.COMPOSTER);
            // пугало
            if (i % 2 == 0) {
                link(r0 + 2, 0, f0 + 5, Blocks.OAK_FENCE);
                set(r0 + 2, 1, f0 + 5, Blocks.HAY_BLOCK);
                link(r0 + 1, 1, f0 + 5, Blocks.OAK_FENCE);
                link(r0 + 3, 1, f0 + 5, Blocks.OAK_FENCE);
                set(r0 + 2, 2, f0 + 5, Blocks.CARVED_PUMPKIN.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, toward(0, 1)));
            }
        }
        lampAt(-36, 0, -52);
        lampAt(-58, 0, -41);
        fill(-34, 0, -60, -34, 1, -57, Blocks.HAY_BLOCK);
        fill(-34, 0, -55, -34, 0, -54, Blocks.BARREL);
    }

    private void pens() {
        int[][] pen = {{40, -58}, {53, -58}, {40, -45}, {53, -45}};
        for (int[] p : pen) {
            for (int i = 0; i <= 10; i++) {
                link(p[0] + i, 1, p[1], Blocks.OAK_FENCE);
                link(p[0] + i, 1, p[1] + 10, Blocks.OAK_FENCE);
                link(p[0], 1, p[1] + i, Blocks.OAK_FENCE);
                link(p[0] + 10, 1, p[1] + i, Blocks.OAK_FENCE);
            }
            set(p[0] + 5, 1, p[1] + 10, Blocks.OAK_FENCE_GATE.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, toward(0, 1)));
            fill(p[0] + 2, 0, p[1] + 2, p[0] + 3, 0, p[1] + 2, Blocks.WATER);
            set(p[0] + 8, 1, p[1] + 2, Blocks.HAY_BLOCK);
            set(p[0], 2, p[1], Blocks.LANTERN);
            set(p[0] + 10, 2, p[1] + 10, Blocks.LANTERN);
        }
        // красный амбар
        final int h = 1;
        fill(47, h - 1, -75, 57, h - 1, -63, Blocks.COARSE_DIRT);
        for (int r = 47; r <= 57; r++) {
            for (int f = -75; f <= -63; f++) {
                boolean edge = r == 47 || r == 57 || f == -75 || f == -63;
                for (int u = 0; u <= 4; u++) {
                    boolean corner = (r == 47 || r == 57) && (f == -75 || f == -63);
                    if (edge) set(r, h + u, f, corner || u == 4 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.RED_TERRACOTTA);
                    else set(r, h + u, f, Blocks.AIR);
                }
            }
        }
        fill(50, h, -63, 54, h + 3, -63, Blocks.AIR);
        for (int i = 0; i <= 5; i++) {
            for (int f = -76; f <= -62; f++) {
                set(46 + i, h + 5 + i, f, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(1, 0)));
                set(58 - i, h + 5 + i, f, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, toward(-1, 0)));
            }
            for (int r = 47 + i; r <= 57 - i; r++) {
                set(r, h + 5 + i, -75, Blocks.RED_TERRACOTTA);
                set(r, h + 5 + i, -63, Blocks.RED_TERRACOTTA);
            }
        }
        for (int f = -76; f <= -62; f++) set(52, h + 10, f, Blocks.DARK_OAK_PLANKS);
        fill(48, h, -74, 49, h + 2, -71, Blocks.HAY_BLOCK);
        fill(55, h, -74, 56, h + 1, -72, Blocks.HAY_BLOCK);
        set(56, h, -65, Blocks.CAULDRON);
        set(48, h, -65, Blocks.BARREL);
        set(52, h + 9, -69, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int f : new int[]{-73, -69, -65}) {
            link(53, h, f, Blocks.OAK_FENCE);
            link(54, h, f, Blocks.OAK_FENCE);
        }
    }

    private void windmill() {
        final int cr = -30, cf = 80, h = 5;
        for (int u = -1; u <= 13; u++) {
            for (int r = -4; r <= 4; r++) {
                for (int f = -4; f <= 4; f++) {
                    double d = Math.hypot(r, f);
                    if (d > 4.3) continue;
                    if (u < 0) set(cr + r, h + u, cf + f, Blocks.COBBLESTONE);
                    else if (d > 3.2) set(cr + r, h + u, cf + f, u < 4 ? Blocks.COBBLESTONE : Blocks.WHITE_TERRACOTTA);
                    else set(cr + r, h + u, cf + f, Blocks.AIR);
                }
            }
        }
        for (int i = 0; i <= 5; i++) {
            double w = 5.3 - i;
            for (int r = -5; r <= 5; r++) {
                for (int f = -5; f <= 5; f++) {
                    if (Math.hypot(r, f) <= w) set(cr + r, h + 14 + i, cf + f, Blocks.DARK_OAK_PLANKS);
                }
            }
        }
        fill(cr, h, cf - 4, cr, h + 1, cf - 4, Blocks.AIR);
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, toward(0, 1));
        set(cr, h, cf - 4, door);
        set(cr, h + 1, cf - 4, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // крылья смотрят на город
        int hub = h + 11, face = cf - 5;
        set(cr, hub, cf - 4, Blocks.STRIPPED_SPRUCE_LOG);
        set(cr, hub, face, Blocks.STRIPPED_SPRUCE_LOG);
        for (int[] s : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int i = 1; i <= 8; i++) {
                set(cr + s[0] * i, hub + s[1] * i, face, Blocks.SPRUCE_PLANKS);
                if (i > 2) {
                    set(cr + s[0] * (i - 1), hub + s[1] * i, face, Blocks.WHITE_WOOL);
                    set(cr + s[0] * (i - 2), hub + s[1] * i, face, Blocks.WHITE_WOOL);
                }
            }
        }
        set(cr, h + 3, cf, Blocks.LANTERN);
        fill(cr - 2, h, cf + 1, cr - 1, h + 1, cf + 2, Blocks.HAY_BLOCK);
    }

    /** Южные ворота с флагами. */
    private void gate() {
        final int f = -92;
        int h = design(0, f);
        for (int side : new int[]{-1, 1}) {
            for (int r = 3; r <= 5; r++) {
                for (int b = -1; b <= 1; b++) {
                    for (int u = -2; u <= 8; u++) set(side * r, h + u, f + b, u == 3 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
                }
            }
            for (int r = 3; r <= 5; r += 2) {
                set(side * r, h + 9, f - 1, Blocks.STONE_BRICK_WALL);
                set(side * r, h + 9, f + 1, Blocks.STONE_BRICK_WALL);
            }
            set(side * 4, h + 9, f, Blocks.CAMPFIRE);
            for (int u = 4; u <= 6; u++) set(side * 4, h + u, f - 2, Blocks.PURPLE_WOOL);
            set(side * 4, h + 7, f - 2, Blocks.DARK_OAK_SLAB);
        }
        fill(-2, h + 6, f - 1, 2, h + 7, f + 1, Blocks.STONE_BRICKS);
        for (int r = -2; r <= 2; r += 2) set(r, h + 8, f, Blocks.STONE_BRICK_SLAB);
        set(0, h + 5, f, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Деревья, кусты и цветы везде, где не занято. */
    private void greenery() {
        for (int r = -INNER + 2; r < INNER - 2; r++) {
            for (int f = -INNER + 2; f < INNER - 2; f++) {
                if (r * r + f * f > (INNER - 2) * (INNER - 2) || mask(r, f) != FREE) continue;
                int n = noise(r, 21, f);
                if (n >= 16) continue;
                Block block = n < 9 ? Blocks.GRASS : n < 11 ? Blocks.DANDELION : n < 13 ? Blocks.POPPY
                        : n < 14 ? Blocks.OXEYE_DAISY : n < 15 ? Blocks.AZURE_BLUET : Blocks.FERN;
                int h = design(r, f);
                if (level.isEmptyBlock(pos(r, h, f))) set(r, h, f, block);
            }
        }
        for (int gr = -INNER; gr <= INNER; gr += 7) {
            for (int gf = -INNER; gf <= INNER; gf += 7) {
                int r = gr + noise(gr, 23, gf) % 5 - 2, f = gf + noise(gf, 24, gr) % 5 - 2;
                if (Math.hypot(r, f) > INNER - 2 || Math.hypot(r, f) < 25 || !open(r, f)) continue;
                int n = noise(r, 25, f), h = design(r, f);
                if (n < 22) continue;
                if (n < 45) tree(r, f, h, 4 + n % 3, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
                else if (n < 90) tree(r, f, h, 4 + n % 3, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
                else spruce(r, f, h, 6 + n % 3);
            }
        }
    }

    private boolean open(int r, int f) {
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                if (mask(r + a, f + b) != FREE) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ жители

    /** Постоянные обитатели: герои у своих домов, жители по профессиям, животные и големы. */
    void populate() {
        for (Lot lot : lots) {
            if (lot.kind.equals("player")) {
                stand(lot, 2, -2, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
                stand(lot, 2, 2, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
                continue;
            }
            if (important(lot.kind)) {
                hero(lot);
                continue;
            }
            villager(lot, profession(lot.kind), -1, 2);
            if (noise(lot.r, 31, lot.f) < 35) villager(lot, profession(lot.kind), 1, 7);
        }
        for (int[] g : new int[][]{{8, -14}, {-40, 44}, {2, 40}}) mob(EntityType.IRON_GOLEM.create(level), g[0], g[1]);
        for (int i = 0; i < 4; i++) {
            mob(EntityType.COW.create(level), 43 + i * 2, -54);
            mob(EntityType.SHEEP.create(level), 56 + i * 2, -53);
            mob(EntityType.PIG.create(level), 43 + i * 2, -40);
            mob(EntityType.CHICKEN.create(level), 55 + i * 2, -40);
            mob(EntityType.CHICKEN.create(level), 55 + i * 2, -38);
        }
        mob(EntityType.HORSE.create(level), 50, -67);
        mob(EntityType.HORSE.create(level), 50, -71);
        mob(EntityType.CAT.create(level), -6, 12);
        mob(EntityType.CAT.create(level), 14, -6);
        mob(EntityType.WOLF.create(level), -10, -9);
    }

    private static VillagerProfession profession(String kind) {
        return switch (kind) {
            case "farmer" -> VillagerProfession.FARMER;
            case "librarian" -> VillagerProfession.LIBRARIAN;
            case "armorer" -> VillagerProfession.ARMORER;
            case "butcher" -> VillagerProfession.BUTCHER;
            case "cartographer" -> VillagerProfession.CARTOGRAPHER;
            case "cleric" -> VillagerProfession.CLERIC;
            case "fletcher" -> VillagerProfession.FLETCHER;
            case "fisherman" -> VillagerProfession.FISHERMAN;
            case "shepherd" -> VillagerProfession.SHEPHERD;
            case "leatherworker" -> VillagerProfession.LEATHERWORKER;
            case "mason" -> VillagerProfession.MASON;
            case "toolsmith" -> VillagerProfession.TOOLSMITH;
            default -> VillagerProfession.WEAPONSMITH;
        };
    }

    private void villager(Lot lot, VillagerProfession job, int x, int z) {
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return;
        BlockPos at = local(lot, x, 0, z);
        villager.moveTo(at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, 0F, 0F);
        villager.setVillagerData(villager.getVillagerData().setProfession(job));
        villager.setVillagerXp(1); // чтобы не забыл профессию
        villager.setPersistenceRequired();
        level.addFreshEntity(villager);
    }

    private void hero(Lot lot) {
        HeroEntity hero = ModEntities.HERO.get().create(level);
        if (hero == null) return;
        for (HeroType type : HeroType.values()) if (type.id().equals(lot.kind)) hero.setHero(type);
        HeroGear.equip(hero);
        BlockPos at = local(lot, -1, 0, 8);
        Vec front = new Vec(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        Vec ground = CutsceneSession.ground(level, front);
        float yaw = dir(lot, 0, 1).toYRot();
        hero.moveTo(ground.x(), ground.y(), ground.z(), yaw, 0F);
        hero.setYHeadRot(yaw);
        hero.setYBodyRot(yaw);
        hero.setHome(new BlockPos(ground.x(), ground.y(), ground.z()));
        hero.setPersistenceRequired();
        level.addFreshEntity(hero);
    }

    private void stand(Lot lot, int x, int z, net.minecraft.world.item.Item head, net.minecraft.world.item.Item chest,
                       net.minecraft.world.item.Item legs, net.minecraft.world.item.Item feet) {
        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        if (stand == null) return;
        BlockPos at = local(lot, x, 0, z);
        stand.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, dir(lot, -1, 0).toYRot(), 0F);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(feet));
        level.addFreshEntity(stand);
    }

    private void mob(Mob mob, int r, int f) {
        if (mob == null) return;
        Vec at = stage.toWorld(new Vec(r, Math.round(land(r, f)) + 1, f));
        Vec ground = CutsceneSession.ground(level, at);
        mob.moveTo(ground.x(), ground.y(), ground.z(), noise(r, 41, f) * 3.6F, 0F);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }
}
