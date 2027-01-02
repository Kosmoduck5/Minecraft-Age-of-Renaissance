package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.registry.ModEntities;
import com.kosmoduck.kosmoera.story.HeroType;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Центральная площадь города: фонтан, дома, ратуша, лавки и жители. В Части 3 город вырастет вокруг неё. */
final class Town extends Builder3d {
    static final int RADIUS = 26;

    Town(ServerLevel level, Stage stage) {
        super(level, stage);
    }

    /** Декорация для сцены прибытия: та же деревня посреди холмов с лесом. */
    void buildOnHills() {
        final int core = 38, rim = 84, peak = 20;
        for (int r = -rim; r <= rim; r++) {
            for (int f = -rim; f <= rim; f++) {
                if (r * r + f * f > rim * rim) continue;
                int h = hillHeight(r, f, Math.sqrt(r * r + f * f), core, rim, peak, 8, 97);
                fill(r, h - 5, f, r, h - 2, f, Blocks.DIRT);
                set(r, h - 1, f, Blocks.GRASS_BLOCK);
            }
        }
        for (int gr = -rim; gr <= rim; gr += 6) {
            for (int gf = -rim; gf <= rim; gf += 6) {
                int r = gr + noise(gr, 3, gf) % 5 - 2, f = gf + noise(gf, 4, gr) % 5 - 2;
                double d = Math.sqrt(r * r + f * f);
                if (d < core + 3 || d > rim - 2) continue;
                int base = hillHeight(r, f, d, core, rim, peak, 8, 97);
                tree(r, f, base, 4 + noise(r, 5, f) % 3, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
            }
        }
        build();
    }

    void build() {
        fill(-RADIUS, -7, -RADIUS, RADIUS, -2, RADIUS, Blocks.DIRT);
        fill(-RADIUS, -1, -RADIUS, RADIUS, -1, RADIUS, Blocks.GRASS_BLOCK);
        fill(-RADIUS, 0, -RADIUS, RADIUS, 22, RADIUS, Blocks.AIR);
        plaza();
        fountain();
        // дома по сторонам; южная улица (откуда приходит отряд) свободна
        house(-18, -10, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_LOG, Blocks.LOOM);
        house(18, -10, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_LOG, Blocks.SMOKER);
        house(-19, 2, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_LOG, Blocks.LECTERN);
        house(19, 2, Blocks.OAK_PLANKS, Blocks.BRICK_STAIRS, Blocks.OAK_LOG, Blocks.BLAST_FURNACE);
        house(-18, 14, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE_STAIRS, Blocks.OAK_LOG, Blocks.FLETCHING_TABLE);
        house(18, 14, Blocks.BIRCH_PLANKS, Blocks.OAK_STAIRS, Blocks.SPRUCE_LOG, Blocks.CARTOGRAPHY_TABLE);
        house(-9, -19, Blocks.OAK_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.OAK_LOG, Blocks.STONECUTTER);
        house(9, -19, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.SPRUCE_LOG, Blocks.GRINDSTONE);
        townHall();
        stall(-9, 6, Blocks.RED_WOOL);
        stall(9, 6, Blocks.BLUE_WOOL);
        for (int[] l : new int[][]{{-6, -6}, {6, -6}, {-12, 0}, {12, 0}, {-6, 10}, {6, 10}, {-4, -14}, {4, -14}, {-4, -23}, {4, -23}}) {
            lamp(l[0], l[1]);
        }
        for (int[] t : new int[][]{{-23, -20}, {23, -20}, {-23, 23}, {23, 23}, {-24, -4}, {24, 8}}) tree(t[0], t[1], 5);
        connect();
    }

    private void plaza() {
        for (int r = -14; r <= 14; r++) {
            for (int f = -14; f <= 14; f++) {
                if (r * r + f * f > 200) continue;
                int n = noise(r, 9, f);
                set(r, -1, f, n < 20 ? Blocks.COBBLESTONE : n < 35 ? Blocks.ANDESITE : Blocks.STONE_BRICKS);
            }
        }
        fill(-2, -1, -RADIUS, 2, -1, -12, Blocks.DIRT_PATH);
    }

    private void fountain() {
        for (int r = -3; r <= 3; r++) {
            for (int f = -3; f <= 3; f++) {
                if (Math.abs(r) == 3 || Math.abs(f) == 3) set(r, 0, f, Blocks.STONE_BRICK_SLAB);
                else set(r, -1, f, Blocks.WATER);
                if (Math.abs(r) == 3 && Math.abs(f) == 3) set(r, 0, f, Blocks.STONE_BRICKS);
            }
        }
        fill(0, -1, 0, 0, 2, 0, Blocks.CHISELED_STONE_BRICKS);
        set(0, 3, 0, Blocks.DRAGON_EGG); // память о победе
    }

    private void lamp(int r, int f) {
        for (int u = 0; u <= 2; u++) link(r, u, f, Blocks.SPRUCE_FENCE);
        set(r, 3, f, Blocks.LANTERN);
    }

    private void stall(int r, int f, Block wool) {
        for (int a : new int[]{-2, 2}) {
            for (int b : new int[]{-1, 1}) {
                for (int u = 0; u <= 2; u++) link(r + a, u, f + b, Blocks.OAK_FENCE);
            }
        }
        for (int a = -2; a <= 2; a++) fill(r + a, 3, f - 1, r + a, 3, f + 1, a % 2 == 0 ? wool : Blocks.WHITE_WOOL);
        fill(r - 1, 0, f + 1, r + 1, 0, f + 1, Blocks.BARREL);
    }

    /** Дом 7x7 дверью к центру площади. */
    private void house(int cr, int cf, Block wall, Block roof, Block post, Block work) {
        Direction out = toward(-cr, -cf);
        boolean sideways = Math.abs(cr) > Math.abs(cf);
        int dr = sideways ? -Integer.signum(cr) : 0, df = sideways ? 0 : -Integer.signum(cf);
        fill(cr - 3, -1, cf - 3, cr + 3, -1, cf + 3, Blocks.SPRUCE_PLANKS);
        for (int r = -3; r <= 3; r++) {
            for (int f = -3; f <= 3; f++) {
                boolean edge = Math.abs(r) == 3 || Math.abs(f) == 3;
                boolean corner = Math.abs(r) == 3 && Math.abs(f) == 3;
                if (!edge) continue;
                set(cr + r, 0, cf + f, corner ? post : Blocks.COBBLESTONE);
                for (int u = 1; u <= 3; u++) set(cr + r, u, cf + f, corner ? post : wall);
                if (!corner && (r == 0 || f == 0)) link(cr + r, 2, cf + f, Blocks.GLASS_PANE);
            }
        }
        // шатровая крыша
        for (int i = 0; i <= 4; i++) {
            int w = 4 - i, u = 4 + i;
            for (int a = -w; a <= w; a++) {
                set(cr + a, u, cf - w, roof.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                set(cr + a, u, cf + w, roof.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
                if (Math.abs(a) < w) {
                    set(cr - w, u, cf + a, roof.defaultBlockState().setValue(StairBlock.FACING, toward(1, 0)));
                    set(cr + w, u, cf + a, roof.defaultBlockState().setValue(StairBlock.FACING, toward(-1, 0)));
                }
            }
        }
        set(cr, 8, cf, wall);
        for (int i = 0; i <= 3; i++) {
            int w = 4 - i;
            for (int a : new int[]{-w, w}) {
                for (int c : new int[]{-w, w}) joinLater(cr + a, 4 + i, cf + c);
            }
        }
        // дверь и крыльцо
        int doorR = cr + dr * 3, doorF = cf + df * 3;
        set(doorR, 0, doorF, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite()));
        set(doorR, 1, doorF, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite())
                .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(doorR, 2, doorF, wall);
        fill(doorR + dr, -1, doorF + df, doorR + dr * 2, -1, doorF + df * 2, Blocks.DIRT_PATH);
        // кровать, рабочее место, свет
        Direction head = toward(1, 0);
        set(cr, 0, cf - 2, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, head).setValue(BedBlock.PART, BedPart.FOOT));
        set(cr + 1, 0, cf - 2, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, head).setValue(BedBlock.PART, BedPart.HEAD));
        set(cr - dr * 2 - df * 2, 0, cf - df * 2 + dr * 2, work);
        set(cr, 3, cf, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(cr, 4, cf, wall);
    }

    /** Ратуша в глубине площади с башней и колоколом. */
    private void townHall() {
        fill(-8, -1, 16, 8, -1, 24, Blocks.POLISHED_ANDESITE);
        fill(-8, 0, 16, 8, 6, 24, Blocks.STONE_BRICKS);
        fill(-7, 0, 17, 7, 6, 23, Blocks.AIR);
        for (int r : new int[]{-8, -4, 4, 8}) fill(r, 0, 16, r, 6, 16, Blocks.OAK_LOG);
        fill(-9, 7, 15, 9, 7, 25, Blocks.DARK_OAK_SLAB);
        fill(-3, 7, 18, 3, 12, 22, Blocks.STONE_BRICKS);
        fill(-2, 8, 19, 2, 12, 21, Blocks.AIR);
        fill(-2, 10, 18, 2, 11, 18, Blocks.AIR);
        fill(-4, 13, 17, 4, 13, 23, Blocks.DARK_OAK_SLAB);
        set(0, 11, 19, Blocks.BELL);
        fill(-1, 0, 16, 1, 3, 16, Blocks.AIR);
        for (int r : new int[]{-6, -2, 2, 6}) {
            for (int u = 4; u <= 5; u++) link(r, u, 16, Blocks.GLASS_PANE);
            set(r, 6, 15, Blocks.PURPLE_WOOL);
        }
        for (int r : new int[]{-5, 0, 5}) set(r, 6, 20, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        fill(-7, 0, 23, 7, 2, 23, Blocks.BOOKSHELF);
    }

    /** Постоянные жители: появляются после того, как отыграла сцена прибытия. */
    void populate() {
        int[][] folk = {{-10, -4}, {10, -4}, {-12, 8}, {12, 8}, {-5, 12}, {5, 12}, {-13, -11}, {13, -11}, {-8, 3}, {8, 3}};
        for (int[] p : folk) resident(EntityType.VILLAGER.create(level), p[0], p[1]);
        resident(EntityType.IRON_GOLEM.create(level), 11, -13);
        int[][] heroes = {{-4, -5}, {4, -5}, {-7, 0}, {7, 0}, {-5, 8}, {5, 8}, {0, 13}, {-11, -1}, {11, -1}};
        HeroType[] types = HeroType.values();
        for (int i = 0; i < types.length; i++) {
            HeroEntity hero = ModEntities.HERO.get().create(level);
            if (hero == null) continue;
            hero.setHero(types[i]);
            resident(hero, heroes[i][0], heroes[i][1]);
        }
    }

    private void resident(Mob mob, int r, int f) {
        if (mob == null) return;
        Vec at = stage.toWorld(new Vec(r, 0, f));
        mob.moveTo(at.x(), at.y(), at.z(), Stage.yawTo(at, stage.origin()), 0F);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }
}
