package com.kosmoduck.kosmoera.story;

import static com.kosmoduck.kosmoera.story.Cutscene.ActorKind.*;

/** Опенинг: бой с Драконом (2Б) и встреча в крепости (2В). Координаты: вправо, вверх, вперёд. */
public final class Opening {
    public static final String BATTLE = "battle";
    public static final String MEETING = "meeting";
    public static final String MONTAGE = "montage";
    public static final String VILLAGE = "village";

    /** Режимы актёра-Дракона. */
    public static final int FLY = 0, ROAR = 1, HURT = 2, DYING = 3, PERCH = 4, BREATH = 5, BITE = 6, TAIL = 7;
    public static final String CITY = "city";

    private Opening() {}

    private static Vec v(double right, double up, double forward) { return new Vec(right, up, forward); }

    /**
     * Бой с Драконом: выход на остров, эндермен, дыхание, три столба (киркой, стрелой, жемчугом),
     * укус, удары хвостом, прыжок с мечом, гибель, яйцо и прыжок в портал.
     */
    static Cutscene battle() {
        Cutscene.Builder b = new Cutscene.Builder(BATTLE, 2285).inSet("arena", MEETING)
                .fade(0, 30, 1F, 0F)
                .mob("dragon", DRAGON, 0, v(34, 32, 30), 120)
                .mob("me", PLAYER, 0, v(0, 0, -46), 0)
                .mob("c1", CRYSTAL, 0, v(-24, 22, 14), 0)
                .mob("c2", CRYSTAL, 0, v(26, 26, 18), 0)
                .mob("c3", CRYSTAL, 0, v(6, 30, 36), 0)
                .mob("c4", CRYSTAL, 0, v(-8, 34, 40), 0)
                .mob("c5", CRYSTAL, 0, v(38, 24, 2), 0)
                .mob("c6", CRYSTAL, 0, v(-36, 28, 24), 0)
                .mob("e1", ENDERMAN, 0, v(5, 0, -20), 200)
                .mob("e2", ENDERMAN, 0, v(-14, 0, -18), 150)
                .mob("e3", ENDERMAN, 0, v(16, 0, -30), 250)
                .mob("e4", ENDERMAN, 0, v(-22, 0, -2), 90)
                .mob("e5", ENDERMAN, 0, v(18, 0, 8), 240)
                .mob("e6", ENDERMAN, 0, v(-12, 0, 28), 170)
                .mob("e7", ENDERMAN, 0, v(22, 0, -12), 300)
                .action(new Cutscene.Walk(20, "e2", v(-9, 0, -24), 260))
                .action(new Cutscene.Walk(30, "e3", v(12, 0, -36), 300))
                .action(new Cutscene.Walk(10, "e7", v(14, 0, -6), 400));
        gear(b, 1);

        // 1. остров с высоты, Дракон кружит у столбов
        b.cut(0, v(-42, 30, -56), v(0, 8, 6))
                .move(110, v(-20, 16, -58), v(0, 10, 4))
                .move(179, v(-6, 5, -53), v(2, 10, 0))
                .action(new Cutscene.Fly(5, "dragon", v(-30, 28, 22), 60, 3))
                .action(new Cutscene.Fly(66, "dragon", v(-26, 22, -20), 55, -3))
                .action(new Cutscene.Fly(122, "dragon", v(20, 28, -16), 58, 4))
                .action(new Cutscene.Walk(40, "me", v(0, 0, -32), 130))
                .sound(30, "minecraft:entity.ender_dragon.growl", 0.9F)
                .sound(120, "minecraft:entity.ender_dragon.flap", 0.8F)
                .cut(180, v(1.8, 2.6, -35.5), v(2, 12, -8))
                .move(249, v(1.4, 2.4, -34.5), v(-4, 14, 0))
                .action(new Cutscene.Face(182, "me", v(6, 14, -10)))
                .action(new Cutscene.Fly(182, "dragon", v(-18, 14, -6), 66, 2))
                .sound(205, "minecraft:entity.ender_dragon.growl", 0.75F);

        // 2. бой с эндерменом
        b.cut(250, v(-8, 2.6, -31), v(2, 1.8, -24))
                .move(289, v(-6, 2.4, -30), v(2, 1.8, -24))
                .action(new Cutscene.Face(252, "me", v(5, 2.6, -20)))
                .action(new Cutscene.Face(258, "e1", v(0, 1.6, -32)))
                .action(new Cutscene.Mode(264, "e1", 1))
                .sound(264, "minecraft:entity.enderman.stare", 1F)
                .action(new Cutscene.Equip(262, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Fly(260, "dragon", v(-36, 26, 20), 90, 0))
                .cut(290, v(2.4, 2.4, -25.5), v(5, 2.6, -20))
                .move(317, v(3.2, 2.6, -23.6), v(5, 2.6, -20))
                .sound(296, "minecraft:entity.enderman.scream", 1F)
                // телепорт за спину
                .cut(318, v(6, 2.6, -29), v(-2, 1.7, -35))
                .move(351, v(4.5, 2.4, -30), v(0, 1.5, -33))
                .action(new Cutscene.Magic(320, v(5, 0, -20), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Fly(320, "e1", v(-2, 0, -36), 1, 0))
                .action(new Cutscene.Magic(322, v(-2, 0, -36), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Face(327, "me", v(-2, 2.6, -36)))
                .action(new Cutscene.Walk(328, "e1", v(-1, 0, -33.6), 14))
                .action(new Cutscene.Pose(336, "me", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(336, "me", v(3, 0, -30), 15))
                .cut(352, v(9, 2.8, -34), v(3, 1.6, -30))
                .move(403, v(8, 2.4, -26), v(3, 1.6, -30))
                .action(new Cutscene.Magic(354, v(-1, 0, -33.6), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Fly(354, "e1", v(4.6, 0, -28.6), 1, 0))
                .action(new Cutscene.Magic(356, v(4.6, 0, -28.6), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Face(358, "me", v(4.6, 2.4, -28.6)))
                .action(new Cutscene.Face(358, "e1", v(3, 1.6, -30)))
                .action(new Cutscene.Pose(360, "me", Gesture.STRIKE, 34));
        enemyHit(b, 369, "e1", v(4.6, 0, -28.6));
        enemyHit(b, 385, "e1", v(4.6, 0, -28.6));
        b.action(new Cutscene.Magic(397, v(4.6, 0, -28.6), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Fly(397, "e1", v(0, 0, -33), 1, 0))
                .action(new Cutscene.Magic(399, v(0, 0, -33), Cutscene.Effect.TELEPORT))
                .cut(404, v(-6, 2.2, -28), v(1, 1.6, -31.5))
                .move(469, v(-7, 3.5, -30), v(0, 2, -30))
                .action(new Cutscene.Face(404, "me", v(0, 2.4, -33)))
                .action(new Cutscene.Face(404, "e1", v(3, 1.6, -30)))
                .action(new Cutscene.Walk(405, "me", v(1.2, 0, -31.8), 8))
                .action(new Cutscene.Pose(413, "me", Gesture.LEAP, 24));
        enemyHit(b, 425, "e1", v(0, 0, -33));
        b.action(new Cutscene.Mode(427, "e1", DYING))
                .sound(427, "minecraft:entity.enderman.death", 1F)
                .action(new Cutscene.Remove(446, "e1"))
                .action(new Cutscene.Magic(446, v(0, 0, -33), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Face(448, "me", v(10, 20, 10)));

        // 3. Дракон идёт в атаку с дыханием
        b.cut(470, v(3.5, 2.2, -38), v(0, 9, -12))
                .move(534, v(4, 2.6, -37), v(0, 5, -20))
                .action(new Cutscene.Fly(436, "dragon", v(4, 20, 8), 44, 0))
                .action(new Cutscene.Fly(482, "dragon", v(0, 7, -14), 44, 0))
                .action(new Cutscene.Face(484, "me", v(0, 6, -14)))
                .sound(484, "minecraft:entity.ender_dragon.growl", 0.7F)
                .action(new Cutscene.Mode(500, "dragon", BREATH))
                .sound(514, "minecraft:entity.ender_dragon.shoot", 0.8F)
                .action(new Cutscene.Breath(514, "dragon", v(1, 0, -30), 44))
                .action(new Cutscene.Pose(524, "me", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(524, "me", v(-8, 0, -29), 18))
                .cut(535, v(-14, 7, -22), v(0, 3, -26))
                .move(639, v(-16, 10, -30), v(2, 8, -28))
                .action(new Cutscene.Mode(560, "dragon", FLY))
                .action(new Cutscene.Fly(560, "dragon", v(8, 13, -44), 36, 2))
                .sound(566, "minecraft:entity.ender_dragon.flap", 0.9F)
                .action(new Cutscene.Fly(598, "dragon", v(34, 26, -18), 50, 0))
                .action(new Cutscene.Face(566, "me", v(8, 12, -44)));

        // 4. первый столб: решётку ломает киркой
        b.cut(640, v(4, 12, -20), v(-24, 16, 14))
                .move(669, v(-4, 9, -12), v(-24, 16, 14))
                .action(new Cutscene.Fly(641, "me", v(-24, 0, 10), 1, 0))
                .action(new Cutscene.Face(643, "me", v(-24, 2, 14)))
                .action(new Cutscene.Equip(642, "me", "mainhand", "minecraft:cobblestone"))
                .action(new Cutscene.Fly(650, "dragon", v(20, 30, 30), 110, 0))
                .cut(670, v(-36, 3, 0), v(-24, 5, 10))
                .move(737, v(-36, 23, 0), v(-24, 22, 10))
                .action(new Cutscene.Pose(670, "me", Gesture.BUILD, 68));
        for (int i = 0; i < 22; i++) {
            int t = 671 + i * 3;
            b.action(new Cutscene.Fly(t, "me", v(-24, i + 1, 10), 3, 0.35))
                    .action(new Cutscene.Block(t + 2, v(-24, i, 10), "minecraft:cobblestone"))
                    .sound(t + 2, "minecraft:block.stone.place", 1F);
        }
        b.cut(738, v(-31, 26, 6), v(-23.5, 23, 12))
                .move(799, v(-30, 25, 8), v(-23.5, 23, 12.5))
                .action(new Cutscene.Equip(738, "me", "mainhand", "minecraft:iron_pickaxe"))
                .action(new Cutscene.Fly(739, "me", v(-24, 22, 11), 8, 0.3))
                .action(new Cutscene.Face(749, "me", v(-24, 23.4, 12)))
                .action(new Cutscene.Pose(750, "me", Gesture.STRIKE, 46));
        int[][] bars = {{-24, 23}, {-24, 22}, {-23, 23}, {-23, 22}};
        for (int i = 0; i < bars.length; i++) {
            int t = 759 + i * 11;
            b.action(new Cutscene.Block(t, v(bars[i][0], bars[i][1], 12), "minecraft:air"))
                    .action(new Cutscene.Magic(t, v(bars[i][0], bars[i][1], 12), Cutscene.Effect.BREAK));
        }
        b.cut(800, v(-32, 26, 8), v(-24, 23, 13))
                .move(817, v(-31, 25, 8), v(-24, 23, 13))
                .action(new Cutscene.Equip(800, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Fly(800, "me", v(-24, 22, 12), 6, 0))
                .action(new Cutscene.Face(807, "me", v(-24, 22.6, 14)))
                .action(new Cutscene.Pose(807, "me", Gesture.STRIKE, 14))
                // взрыв сбрасывает со столба
                .action(new Cutscene.Magic(818, v(-24, 23, 14), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(818, "c1"))
                .action(new Cutscene.Pose(819, "me", Gesture.KNOCKED, 34))
                .action(new Cutscene.Fly(819, "me", v(-24, 0, 0), 40, 3))
                .cut(819, v(-40, 16, -6), v(-24, 18, 8))
                .move(849, v(-34, 5, -9), v(-24, 5, 2))
                // водяное ведро в последний миг
                .action(new Cutscene.Equip(838, "me", "mainhand", "minecraft:water_bucket"))
                .action(new Cutscene.Block(850, v(-24, 0, 0), "minecraft:water"))
                .sound(850, "minecraft:item.bucket.empty", 1F)
                .cut(850, v(-30, 2.4, -6), v(-24, 1, 0))
                .move(899, v(-28, 2, -7), v(-24, 1.4, 0))
                .action(new Cutscene.Magic(859, v(-24, 0, 0), Cutscene.Effect.WATER))
                .action(new Cutscene.Block(878, v(-24, 0, 0), "minecraft:air"))
                .sound(878, "minecraft:item.bucket.fill", 1F)
                .action(new Cutscene.Equip(878, "me", "mainhand", "minecraft:bucket"));

        // 5. второй столб: выстрел из лука
        // крупно: натягивает лук, потом общий план с целью и сам взрыв сверху
        b.cut(900, v(7, 1.9, -3), v(14, 2.6, 2))
                .move(929, v(7.6, 1.8, -2.4), v(14, 3, 2.5))
                .cut(930, v(4, 1.6, -9), v(17, 9, 8))
                .move(957, v(5, 1.6, -8), v(18, 11, 10))
                .action(new Cutscene.Fly(900, "me", v(12, 0, 0), 1, 0))
                .action(new Cutscene.Equip(900, "me", "mainhand", "minecraft:bow"))
                .action(new Cutscene.Face(902, "me", v(26, 26.6, 18)))
                .action(new Cutscene.Pose(904, "me", Gesture.AIM_BOW, 58))
                .action(new Cutscene.Fly(906, "dragon", v(34, 24, -6), 90, 0))
                .action(new Cutscene.Arrow(956, "me", v(26, 26.8, 18), 18))
                .sound(956, "minecraft:entity.arrow.shoot", 1F)
                .cut(958, v(15, 33, 5), v(26, 26.5, 18))
                .move(1029, v(19, 31, 7), v(26, 26.5, 18))
                .action(new Cutscene.Magic(975, v(26, 27, 18), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(975, "c2"));

        // 6. третий столб: эндер-жемчуг
        b.cut(1030, v(-5, 2.2, 9), v(5, 5, 24))
                .move(1059, v(-5, 3, 10), v(5, 9, 27))
                .move(1093, v(-12, 36, 20), v(6, 31, 34))
                .action(new Cutscene.Fly(1030, "me", v(4, 0, 18), 1, 0))
                .action(new Cutscene.Equip(1030, "me", "mainhand", "minecraft:ender_pearl"))
                .action(new Cutscene.Face(1032, "me", v(6, 31, 34)))
                .action(new Cutscene.Pose(1044, "me", Gesture.THROW, 20))
                .action(new Cutscene.Toss(1056, "me", v(6, 32, 33), 34))
                .sound(1056, "minecraft:entity.ender_pearl.throw", 1F)
                .action(new Cutscene.Equip(1057, "me", "mainhand", "minecraft:air"))
                .action(new Cutscene.Magic(1091, v(4, 0, 18), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Fly(1092, "me", v(6, 30, 33), 1, 0))
                .action(new Cutscene.Magic(1094, v(6, 30, 33), Cutscene.Effect.TELEPORT))
                .cut(1094, v(0, 33, 27), v(6, 31, 35))
                .move(1123, v(1.5, 32.4, 28), v(6, 31, 35.5))
                .action(new Cutscene.Equip(1095, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Face(1096, "me", v(6, 30.6, 36)))
                .action(new Cutscene.Pose(1102, "me", Gesture.STRIKE, 22))
                .action(new Cutscene.Magic(1118, v(6, 31, 36), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(1118, "c3"))
                .cut(1124, v(-14, 22, 14), v(5, 26, 30))
                .move(1179, v(-10, 8, 6), v(2, 4, 16))
                .action(new Cutscene.Fly(1124, "me", v(2, 16, 24), 26, 3))
                .action(new Cutscene.Pose(1124, "me", Gesture.THROW, 20))
                .action(new Cutscene.Toss(1136, "me", v(0, 0.6, 12), 16))
                .sound(1136, "minecraft:entity.ender_pearl.throw", 1F)
                .action(new Cutscene.Magic(1153, v(2, 16, 24), Cutscene.Effect.TELEPORT))
                .action(new Cutscene.Fly(1154, "me", v(0, 0, 12), 1, 0))
                .action(new Cutscene.Magic(1156, v(0, 0, 12), Cutscene.Effect.TELEPORT));

        // 7. оставшиеся кристаллы: три выстрела подряд
        b.cut(1180, v(4, 1.8, 10), v(-1, 2.4, 14))
                .move(1209, v(3.4, 1.8, 10.4), v(-1.4, 2.8, 15))
                .action(new Cutscene.Equip(1180, "me", "mainhand", "minecraft:bow"))
                .action(new Cutscene.Face(1181, "me", v(-8, 34.6, 40)))
                .action(new Cutscene.Pose(1182, "me", Gesture.AIM_BOW, 110))
                .action(new Cutscene.Arrow(1196, "me", v(-8, 34.8, 40), 18))
                .sound(1196, "minecraft:entity.arrow.shoot", 1F)
                .cut(1210, v(2, 41, 28), v(-8, 34.5, 40))
                .move(1229, v(0, 40, 30), v(-8, 34.5, 40))
                .action(new Cutscene.Magic(1216, v(-8, 35, 40), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(1216, "c4"))
                .action(new Cutscene.Face(1222, "me", v(38, 24.6, 2)))
                .action(new Cutscene.Arrow(1230, "me", v(38, 24.8, 2), 18))
                .sound(1230, "minecraft:entity.arrow.shoot", 1.05F)
                .cut(1236, v(28, 30, -7), v(38, 24.5, 2))
                .move(1263, v(29, 30, -5), v(38, 24.5, 2))
                .action(new Cutscene.Magic(1250, v(38, 25, 2), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(1250, "c5"))
                .action(new Cutscene.Face(1256, "me", v(-36, 28.6, 24)))
                .action(new Cutscene.Arrow(1264, "me", v(-36, 28.8, 24), 18))
                .sound(1264, "minecraft:entity.arrow.shoot", 1.1F)
                .cut(1270, v(-24, 35, 13), v(-36, 28.5, 24))
                .move(1294, v(-26, 34, 15), v(-36, 28.5, 24))
                .action(new Cutscene.Magic(1284, v(-36, 29, 24), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(1284, "c6"));

        // 8. Дракон в ярости садится и кусает
        b.cut(1295, v(-7, 2.4, 0), v(0, 12, 14))
                .move(1379, v(-9, 3, 3), v(0, 4, 16))
                .action(new Cutscene.Fly(1285, "dragon", v(0, 14, 24), 30, 0))
                .action(new Cutscene.Equip(1296, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Walk(1298, "me", v(0, 0, 8), 24))
                .action(new Cutscene.Mode(1316, "dragon", ROAR))
                .sound(1318, "minecraft:entity.ender_dragon.growl", 0.6F)
                .action(new Cutscene.Face(1320, "me", v(0, 10, 20)))
                .action(new Cutscene.Fly(1338, "dragon", v(0, 2.2, 17), 38, 0))
                .action(new Cutscene.Face(1377, "dragon", v(0, 1, 8)))
                .action(new Cutscene.Mode(1378, "dragon", PERCH))
                .sound(1378, "minecraft:entity.generic.explode", 0.5F)
                .cut(1380, v(-13, 3.6, 9), v(0, 2.4, 13))
                .move(1479, v(-11, 3, 5), v(0, 2.2, 12))
                .action(new Cutscene.Face(1381, "me", v(0, 2, 16)))
                .action(new Cutscene.Mode(1390, "dragon", ROAR))
                .sound(1392, "minecraft:entity.ender_dragon.growl", 0.8F)
                .action(new Cutscene.Mode(1412, "dragon", BITE))
                .action(new Cutscene.Fly(1412, "dragon", v(0, 2.2, 13.2), 6, 0))
                .action(new Cutscene.Pose(1413, "me", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(1413, "me", v(-4.5, 0, 8), 14))
                .sound(1417, "minecraft:entity.evoker_fangs.attack", 0.6F)
                .action(new Cutscene.Mode(1428, "dragon", PERCH))
                .action(new Cutscene.Fly(1430, "dragon", v(0, 2.2, 16.5), 12, 0))
                .action(new Cutscene.Walk(1440, "me", v(-1.6, 0, 11), 14))
                .action(new Cutscene.Face(1455, "me", v(0, 2.4, 14)))
                .action(new Cutscene.Pose(1456, "me", Gesture.STRIKE, 22));
        dragonHit(b, 1465, v(-1, 2.4, 13), PERCH);

        // 9. удар хвостом с разворота: первый достаёт, второй игрок перепрыгивает
        b.cut(1480, v(-12, 6, -1), v(0, 2, 11))
                .move(1549, v(-10, 4.5, -3), v(-2, 1.6, 7))
                .action(new Cutscene.Walk(1480, "me", v(0, 0, 10), 10))
                .action(new Cutscene.Face(1491, "me", v(0, 2, 16)))
                .action(new Cutscene.Mode(1492, "dragon", TAIL))
                .action(new Cutscene.Spin(1494, "dragon", 360, 28))
                .sound(1494, "minecraft:entity.ender_dragon.flap", 0.6F)
                .action(new Cutscene.Magic(1507, v(0, 1.4, 10), Cutscene.Effect.HIT))
                .sound(1507, "minecraft:entity.player.hurt", 1F)
                .action(new Cutscene.Pose(1507, "me", Gesture.KNOCKED, 46))
                .action(new Cutscene.Fly(1507, "me", v(-4, 0, 2), 20, 2.4))
                .action(new Cutscene.Mode(1526, "dragon", PERCH))
                .cut(1550, v(-6.5, 1.8, -1), v(0, 2.4, 13))
                .move(1584, v(-5.5, 1.8, 0), v(0, 2.4, 13))
                .action(new Cutscene.Face(1556, "me", v(0, 2, 16)))
                .action(new Cutscene.Walk(1560, "me", v(0, 0, 9.5), 22))
                .cut(1585, v(10, 2.4, 5), v(0, 2.4, 13))
                .move(1639, v(9, 3.4, 3), v(0, 2.2, 13))
                .action(new Cutscene.Mode(1588, "dragon", TAIL))
                .action(new Cutscene.Spin(1590, "dragon", -360, 28))
                .sound(1590, "minecraft:entity.ender_dragon.flap", 0.6F)
                .action(new Cutscene.Pose(1595, "me", Gesture.ROLL, 16))
                .action(new Cutscene.Fly(1595, "me", v(0, 0, 11.4), 17, 3.4))
                .action(new Cutscene.Mode(1620, "dragon", PERCH))
                .action(new Cutscene.Pose(1620, "me", Gesture.STRIKE, 20));
        dragonHit(b, 1630, v(0, 2.4, 13), PERCH);

        // 10. дыхание в упор: игрок уходит по дуге
        b.cut(1640, v(-13, 10, 1), v(0, 1.5, 11))
                .move(1779, v(-11, 7, -4), v(-1, 2, 12))
                .action(new Cutscene.Walk(1640, "me", v(0, 0, 7), 10))
                .action(new Cutscene.Face(1650, "dragon", v(0, 1, 7)))
                .action(new Cutscene.Mode(1652, "dragon", BREATH))
                .sound(1664, "minecraft:entity.ender_dragon.shoot", 0.7F)
                .action(new Cutscene.Breath(1664, "dragon", v(0, 0, 7), 46))
                .action(new Cutscene.Pose(1666, "me", Gesture.ROLL, 16))
                .action(new Cutscene.Walk(1666, "me", v(-6, 0, 9), 16))
                .action(new Cutscene.Walk(1686, "me", v(-7, 0, 15), 22))
                .action(new Cutscene.Face(1708, "dragon", v(-7, 1, 15)))
                .action(new Cutscene.Breath(1712, "dragon", v(-7, 0, 15), 26))
                .action(new Cutscene.Walk(1714, "me", v(-3, 0, 6), 22))
                .action(new Cutscene.Mode(1742, "dragon", PERCH));

        // 11. последний удар в прыжке
        b.cut(1780, v(2, 2, 0), v(0, 2.8, 15))
                .move(1809, v(1.6, 2, 2), v(0, 3, 15))
                .action(new Cutscene.Face(1780, "dragon", v(0, 1, 4)))
                .action(new Cutscene.Fly(1781, "me", v(0, 0, 4), 1, 0))
                .action(new Cutscene.Face(1783, "me", v(0, 2.4, 16)))
                .action(new Cutscene.Walk(1796, "me", v(0, 0, 10), 16))
                .cut(1810, v(-8, 2.6, 10), v(0, 3.2, 12.5))
                .move(1859, v(-7, 4, 8), v(0, 3.4, 12.5))
                .action(new Cutscene.Pose(1813, "me", Gesture.LEAP, 30))
                .action(new Cutscene.Fly(1813, "me", v(0, 3.4, 12.6), 20, 2.2))
                .sound(1813, "minecraft:entity.player.attack.sweep", 0.8F)
                .action(new Cutscene.Magic(1833, v(0, 3.4, 13), Cutscene.Effect.BURST));
        dragonHit(b, 1832, v(0, 3.6, 13), DYING);
        b.action(new Cutscene.Fly(1842, "me", v(0, 0, 6), 18, 0.8));

        // 12. гибель Дракона
        b.cut(1860, v(-18, 6, -8), v(0, 7, 13))
                .move(1994, v(-11, 5, -14), v(0, 13, 11))
                .sound(1862, "minecraft:entity.ender_dragon.death", 1F)
                .action(new Cutscene.Fly(1864, "dragon", v(0, 15, 10), 120, 0))
                .action(new Cutscene.Face(1866, "me", v(0, 12, 10)));
        for (int t = 1876; t < 1980; t += 11) {
            b.action(new Cutscene.Magic(t, v((t % 7) - 3, 4 + (t - 1876) / 9.0, 11), Cutscene.Effect.EXPLOSION));
        }
        b.action(new Cutscene.Magic(1988, v(0, 15, 10), Cutscene.Effect.BURST))
                .action(new Cutscene.Remove(1990, "dragon"))
                .sound(1992, "minecraft:ui.toast.challenge_complete", 1F);

        // 13. портал открылся: ступеньки из блоков, яйцо, прыжок вниз
        b.action(new Cutscene.Block(1994, v(0, 4, 0), "minecraft:dragon_egg"));
        for (int r = -2; r <= 2; r++) {
            for (int f = -2; f <= 2; f++) {
                if ((r != 0 || f != 0) && Math.abs(r) + Math.abs(f) < 4) {
                    b.action(new Cutscene.Block(1996, v(r, 0, f), "minecraft:end_portal"));
                }
            }
        }
        b.sound(1996, "minecraft:block.end_portal.spawn", 1F)
                .cut(1996, v(8, 7, -11), v(0, 2, 0))
                .move(2049, v(6.5, 5, -8), v(0, 2.4, -1))
                .action(new Cutscene.Fly(1997, "me", v(0, 0, -7), 1, 0))
                .action(new Cutscene.Face(1999, "me", v(0, 4.4, 0)))
                .action(new Cutscene.Walk(2012, "me", v(0, 0, -4), 26))
                .action(new Cutscene.Fly(2042, "me", v(0, 1, -3), 10, 0.7))
                .cut(2050, v(6, 3.6, -2.5), v(0, 2.6, -1.5))
                .move(2159, v(5, 5, -3), v(0, 3.4, -0.5))
                .action(new Cutscene.Equip(2054, "me", "mainhand", "minecraft:cobblestone"))
                .action(new Cutscene.Face(2055, "me", v(0, 1, 0)));
        int[][] steps = {{2062, 1, -2}, {2086, 1, -1}, {2110, 2, -1}};
        for (int[] s : steps) {
            b.action(new Cutscene.Pose(s[0] - 6, "me", Gesture.BUILD, 12))
                    .action(new Cutscene.Block(s[0], v(0, s[1], s[2]), "minecraft:cobblestone"))
                    .sound(s[0], "minecraft:block.stone.place", 1F)
                    .action(new Cutscene.Fly(s[0] + 8, "me", v(0, s[1] + 1, s[2]), 10, 0.6));
        }
        return b.action(new Cutscene.Equip(2128, "me", "mainhand", "minecraft:air"))
                .action(new Cutscene.Face(2130, "me", v(0, 4.4, 0)))
                .action(new Cutscene.Pose(2138, "me", Gesture.BUILD, 16))
                .action(new Cutscene.Block(2148, v(0, 4, 0), "minecraft:air"))
                .action(new Cutscene.Equip(2148, "me", "offhand", "minecraft:dragon_egg"))
                .sound(2148, "minecraft:entity.item.pickup", 0.8F)
                .cut(2160, v(-4.5, 6.4, -5), v(0, 3.8, -0.8))
                .move(2204, v(-3.6, 5.6, -4), v(0, 3.8, -0.8))
                .action(new Cutscene.Face(2162, "me", v(-4, 4.6, -5)))
                .action(new Cutscene.Pose(2164, "me", Gesture.CHEER, 34))
                // прыжок вниз, в портал
                .cut(2205, v(6.5, 7.5, -3), v(1, 2, 0))
                .move(2270, v(4, 7, -1), v(1.6, 0.4, 0.3))
                .action(new Cutscene.Face(2205, "me", v(2, 0.5, 0)))
                .action(new Cutscene.Fly(2214, "me", v(2, 0.2, 0), 22, 1.5))
                .action(new Cutscene.Magic(2236, v(2, 0.5, 0), Cutscene.Effect.PORTAL))
                .action(new Cutscene.Remove(2237, "me"))
                .sound(2237, "minecraft:block.portal.travel", 1.2F)
                .fade(2250, 30, 0F, 1F)
                .build();
    }

    private static void enemyHit(Cutscene.Builder b, int t, String enemy, Vec at) {
        b.action(new Cutscene.Mode(t, enemy, HURT))
                .action(new Cutscene.Magic(t, at.add(v(0, 1.4, 0)), Cutscene.Effect.HIT))
                .sound(t, "minecraft:entity.player.attack.strong", 1F)
                .sound(t, "minecraft:entity.enderman.hurt", 1F);
    }

    private static void dragonHit(Cutscene.Builder b, int t, Vec at, int after) {
        b.action(new Cutscene.Mode(t, "dragon", HURT))
                .action(new Cutscene.Magic(t, at, Cutscene.Effect.HIT))
                .sound(t, "minecraft:entity.player.attack.crit", 1F)
                .sound(t, "minecraft:entity.ender_dragon.hurt", 1F)
                .action(new Cutscene.Mode(t + 9, "dragon", after));
    }

    private static void gear(Cutscene.Builder b, int t) {
        String[][] items = {{"head", "iron_helmet"}, {"chest", "iron_chestplate"}, {"legs", "iron_leggings"},
                {"feet", "iron_boots"}, {"mainhand", "iron_sword"}};
        for (String[] i : items) b.action(new Cutscene.Equip(t, "me", i[0], "minecraft:" + i[1]));
    }

    static Cutscene meeting() {
        String k = "cutscene.kosmoera.meeting.";
        Cutscene.Builder b = new Cutscene.Builder(MEETING, 860).inSet("hall", MONTAGE)
                .fade(0, 30, 1F, 0F)
                // зал крепости, каждый занят своим делом
                .cut(0, v(-8, 6, -7), v(2, 2, 6))
                .move(99, v(-3, 5, -7.5), v(0, 2, 7))
                .hero("steve", HeroType.STEVE, 0, v(-4, 0, 3), 40)
                .hero("alex", HeroType.ALEX, 0, v(4, 0, 2), -30)
                .hero("noor", HeroType.NOOR, 0, v(-7, 0, 8), 90)
                .hero("sunny", HeroType.SUNNY, 0, v(7, 0, 8), -90)
                .hero("ari", HeroType.ARI, 0, v(-6, 0, -1), 20)
                .hero("efe", HeroType.EFE, 0, v(6, 0, -1), -20)
                .hero("makena", HeroType.MAKENA, 0, v(-6, 0, 13), 120)
                .hero("zuri", HeroType.ZURI, 0, v(6, 0, 13), -120)
                .hero("kai", HeroType.KAI, 0, v(0, 0, 13), 180)
                .action(new Cutscene.Pose(10, "ari", Gesture.BUILD, 80))
                .action(new Cutscene.Pose(10, "efe", Gesture.TALK, 80))
                // тот самый звук
                .sound(80, "minecraft:block.end_portal.spawn", 1F)
                .action(new Cutscene.Magic(82, v(0, 2.2, 6), Cutscene.Effect.BURST));
        String[] all = {"steve", "alex", "noor", "sunny", "ari", "efe", "makena", "zuri", "kai"};
        for (int i = 0; i < all.length; i++) {
            b.action(new Cutscene.Face(86 + i, all[i], v(0, 2.5, 6)))
                    .action(new Cutscene.Pose(88 + i, all[i], Gesture.SURPRISE, 40));
        }
        // игрок выходит из портала
        b.cut(100, v(2.8, 2.8, -1.8), v(0, 2.2, 6))
                .move(189, v(1.8, 2.4, -1.2), v(0, 1.8, 4))
                .mob("me", PLAYER, 110, v(0, 0.6, 6), 180)
                .action(new Cutscene.Magic(110, v(0, 2, 6), Cutscene.Effect.PORTAL))
                .action(new Cutscene.Equip(111, "me", "chest", "minecraft:iron_chestplate"))
                .action(new Cutscene.Equip(111, "me", "legs", "minecraft:iron_leggings"))
                .action(new Cutscene.Equip(111, "me", "feet", "minecraft:iron_boots"))
                .action(new Cutscene.Equip(111, "me", "offhand", "minecraft:dragon_egg"))
                .action(new Cutscene.Fly(114, "me", v(0, 0, 2), 26, 2.6))
                // реплики
                .cut(190, v(-2, 1.8, -0.5), v(-3, 1.5, 3))
                .move(269, v(-1.5, 1.8, -0.2), v(-3, 1.5, 3))
                .action(new Cutscene.Face(188, "steve", v(0, 1.6, 2)))
                .say(195, 72, "steve", HeroType.STEVE, k + "steve")
                .cut(270, v(2, 1.8, -0.5), v(3.4, 1.5, 2))
                .move(349, v(1.6, 1.8, -0.8), v(3.4, 1.5, 2))
                .action(new Cutscene.Face(268, "alex", v(0, 1.6, 2)))
                .say(275, 70, "alex", HeroType.ALEX, k + "alex")
                .cut(350, v(-3, 2.2, 3), v(-6, 1.5, 7.5))
                .move(429, v(-3.4, 2.1, 3.6), v(-6, 1.5, 7.5))
                .action(new Cutscene.Walk(352, "noor", v(-4.5, 0, 6), 30))
                .action(new Cutscene.Face(384, "noor", v(0, 1.6, 2)))
                .say(358, 68, "noor", HeroType.NOOR, k + "noor")
                .cut(430, v(1.5, 2, -3.5), v(0, 1.4, 2))
                .move(509, v(1, 2, -3), v(0, 1.4, 2))
                .action(new Cutscene.Face(430, "me", v(0, 1.6, -4)))
                .say(435, 70, "kai", HeroType.KAI, k + "kai");
        // радость и объятия
        b.action(new Cutscene.Walk(510, "steve", v(-0.65, 0, 2), 34))
                .action(new Cutscene.Walk(510, "alex", v(1.7, 0, 1.2), 34))
                .action(new Cutscene.Face(511, "me", v(-4, 1.6, 3)))
                .action(new Cutscene.Face(545, "steve", v(0, 1.6, 2)))
                .action(new Cutscene.Face(545, "me", v(-0.65, 1.6, 2)))
                .action(new Cutscene.Pose(548, "steve", Gesture.HUG, 70))
                .action(new Cutscene.Pose(548, "me", Gesture.HUG, 70))
                .action(new Cutscene.Face(546, "alex", v(0, 1.6, 2)))
                .action(new Cutscene.Pose(548, "alex", Gesture.CHEER, 90));
        String[] others = {"noor", "sunny", "ari", "efe", "makena", "zuri", "kai"};
        double[][] ring = {{-2.6, 3}, {2.8, 3}, {-2.8, 0}, {2.8, -0.2}, {-1.8, 4.4}, {1.8, 4.4}, {2.2, 1.8}};
        for (int i = 0; i < others.length; i++) {
            b.action(new Cutscene.Walk(512 + i * 3, others[i], v(ring[i][0], 0, ring[i][1]), 40))
                    .action(new Cutscene.Face(556 + i * 3, others[i], v(0, 1.6, 2)))
                    .action(new Cutscene.Pose(560 + i * 3, others[i], i % 3 == 2 ? Gesture.WAVE : Gesture.CHEER, 90));
        }
        return b.cut(510, v(-5, 3.5, -3), v(0, 1.2, 2))
                .move(639, v(0, 3.2, -4.5), v(0, 1.2, 2))
                .move(700, v(4, 3.6, -3.5), v(0, 1.2, 2))
                .sound(560, "minecraft:entity.player.levelup", 0.8F)
                .cut(701, v(0.4, 1.9, -1.2), v(0, 1.6, 2))
                .move(759, v(-0.4, 1.9, -0.9), v(0, 1.6, 2))
                .action(new Cutscene.Face(690, "steve", v(0, 1.6, 2)))
                .say(668, 90, "sunny", HeroType.SUNNY, k + "sunny")
                .cut(760, v(0, 3.5, -5), v(0, 2, 6))
                .move(859, v(0, 7, -8), v(0, 1.5, 7))
                .title(770, 80, k + "title", k + "subtitle")
                .fade(820, 35, 0F, 1F)
                .build();
    }
}
