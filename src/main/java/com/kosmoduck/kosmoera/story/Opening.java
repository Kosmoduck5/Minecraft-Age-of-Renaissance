package com.kosmoduck.kosmoera.story;

import static com.kosmoduck.kosmoera.story.Cutscene.ActorKind.*;

/** Опенинг: бой с Драконом (2Б) и встреча в крепости (2В). Координаты: вправо, вверх, вперёд. */
public final class Opening {
    public static final String BATTLE = "battle";
    public static final String MEETING = "meeting";
    public static final String MONTAGE = "montage";
    public static final String VILLAGE = "village";

    /** Режимы актёра-Дракона. */
    public static final int FLY = 0, ROAR = 1, HURT = 2, DYING = 3, PERCH = 4;

    private Opening() {}

    private static Vec v(double right, double up, double forward) { return new Vec(right, up, forward); }

    static Cutscene battle() {
        Cutscene.Builder b = new Cutscene.Builder(BATTLE, 960).inSet("arena", MEETING)
                .fade(0, 30, 1F, 0F)
                // общий план арены, Дракон кружит
                .cut(0, v(-14, 12, -16), v(0, 6, 4))
                .move(70, v(-8, 9, -17), v(0, 7, 6))
                .move(139, v(-2, 6, -15), v(2, 6, 8))
                .mob("dragon", DRAGON, 0, v(16, 13, 14), 90)
                .mob("c1", CRYSTAL, 0, v(-9, 9, 12), 0)
                .mob("c2", CRYSTAL, 0, v(11, 12, 8), 0)
                .mob("c3", CRYSTAL, 0, v(0, 10, 17), 0)
                .mob("me", PLAYER, 0, v(-3, 0, -6), 0)
                .sound(20, "minecraft:entity.ender_dragon.growl", 0.9F)
                .action(new Cutscene.Fly(5, "dragon", v(-14, 11, 16), 75, 2))
                .action(new Cutscene.Fly(82, "dragon", v(-14, 10, -2), 40, 0))
                .action(new Cutscene.Walk(40, "me", v(0, 0, 3), 55));
        gear(b, 1);
        // пикирование и кувырок
        b.cut(140, v(7, 2.2, 1), v(0, 1.4, 4))
                .move(229, v(5.5, 1.8, -1), v(1, 1.4, 4))
                .action(new Cutscene.Fly(122, "dragon", v(0, 13, -16), 22, 0))
                .action(new Cutscene.Fly(146, "dragon", v(0, 2.2, 4), 34, 0))
                .action(new Cutscene.Face(150, "me", v(0, 1.6, -16)))
                .action(new Cutscene.Pose(168, "me", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(168, "me", v(4, 0, 4), 16))
                .sound(166, "minecraft:entity.ender_dragon.flap", 0.7F)
                .action(new Cutscene.Fly(180, "dragon", v(-4, 14, 20), 40, 0))
                // строит столб
                .cut(230, v(9, 3, 0), v(4, 2.5, 4))
                .move(319, v(10, 5, 1), v(4, 4, 4))
                .action(new Cutscene.Face(231, "me", v(-9, 9, 12)))
                .action(new Cutscene.Pose(236, "me", Gesture.BUILD, 60))
                .action(new Cutscene.Equip(236, "me", "mainhand", "minecraft:cobblestone"));
        for (int i = 0; i < 4; i++) {
            int t = 248 + i * 13;
            b.action(new Cutscene.Fly(t, "me", v(4, i + 1, 4), 4, 0.4))
                    .action(new Cutscene.Block(t + 3, v(4, i, 4), "minecraft:cobblestone"));
        }
        b.action(new Cutscene.Fly(240, "dragon", v(14, 12, 18), 90, 3))
                // выстрел в кристалл
                .cut(320, v(6.5, 6, 1.5), v(2, 5.5, 6))
                .move(379, v(6, 6.2, 2), v(0, 6, 7))
                .action(new Cutscene.Equip(320, "me", "mainhand", "minecraft:bow"))
                .action(new Cutscene.Face(321, "me", v(-9, 9.8, 12)))
                .action(new Cutscene.Pose(324, "me", Gesture.AIM_BOW, 62))
                .action(new Cutscene.Arrow(375, "me", v(-9, 9.6, 12), 17))
                .sound(375, "minecraft:entity.arrow.shoot", 1F)
                .cut(380, v(-3, 8, 5), v(-9, 9.5, 12))
                .move(429, v(-2, 8.5, 4), v(-9, 9.5, 12))
                .action(new Cutscene.Magic(393, v(-9, 9, 12), Cutscene.Effect.EXPLOSION))
                .action(new Cutscene.Remove(393, "c1"))
                // Дракон ранен и садится
                .action(new Cutscene.Mode(398, "dragon", HURT))
                .action(new Cutscene.Fly(398, "dragon", v(0, 8, 14), 32, 0))
                .cut(430, v(-10, 4, -1), v(0, 3, 9))
                .move(529, v(-8, 3, 1), v(0, 2.5, 9))
                .action(new Cutscene.Fly(432, "dragon", v(0, 2.2, 11), 50, 0))
                .action(new Cutscene.Face(480, "dragon", v(0, 2, 0)))
                .action(new Cutscene.Mode(484, "dragon", ROAR))
                .sound(486, "minecraft:entity.ender_dragon.growl", 0.7F)
                .action(new Cutscene.Equip(490, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Fly(496, "me", v(3, 0, 5), 14, 1.5))
                .action(new Cutscene.Mode(515, "dragon", PERCH))
                // ближний бой
                .action(new Cutscene.Walk(512, "me", v(0, 0, 5.2), 26))
                .cut(530, v(-5.5, 2, 2.5), v(0, 1.8, 7))
                .move(639, v(-3.5, 2.6, 1.5), v(0, 2.2, 8))
                .action(new Cutscene.Face(540, "me", v(0, 2, 11)))
                .action(new Cutscene.Pose(542, "me", Gesture.STRIKE, 96));
        for (int t = 551; t < 620; t += 16) {
            b.action(new Cutscene.Mode(t, "dragon", HURT))
                    .action(new Cutscene.Magic(t, v(0, 2.2, 7.5), Cutscene.Effect.HIT))
                    .sound(t, "minecraft:entity.ender_dragon.hurt", 1F)
                    .action(new Cutscene.Mode(t + 8, "dragon", PERCH));
        }
        // гибель
        b.cut(640, v(-11, 5, -3), v(0, 6, 10))
                .move(749, v(-7, 4, -7), v(0, 8, 9))
                .action(new Cutscene.Mode(636, "dragon", DYING))
                .sound(642, "minecraft:entity.ender_dragon.death", 1F)
                .action(new Cutscene.Fly(645, "dragon", v(0, 12, 8), 90, 0));
        for (int t = 660; t < 740; t += 12) {
            b.action(new Cutscene.Magic(t, v((t % 5) - 2, 5 + (t - 660) / 12.0, 9), Cutscene.Effect.EXPLOSION));
        }
        b.action(new Cutscene.Magic(742, v(0, 11, 8), Cutscene.Effect.BURST))
                .action(new Cutscene.Remove(743, "dragon"))
                .sound(744, "minecraft:ui.toast.challenge_complete", 1F)
                // яйцо и портал
                .action(new Cutscene.Block(746, v(0, 2, 0), "minecraft:dragon_egg"));
        for (int r = -2; r <= 2; r++) {
            for (int f = -2; f <= 2; f++) {
                if ((r != 0 || f != 0) && Math.abs(r) + Math.abs(f) < 4) {
                    b.action(new Cutscene.Block(748, v(r, 0, f), "minecraft:end_portal"));
                }
            }
        }
        return b.sound(748, "minecraft:block.end_portal.spawn", 1F)
                .action(new Cutscene.Fly(746, "me", v(0, 1, -3.2), 4, 0))
                .cut(750, v(3.5, 2.8, -5.5), v(0, 1.8, 0))
                .move(839, v(1.8, 3.2, -4.6), v(0, 2.4, -1))
                .action(new Cutscene.Face(752, "me", v(0, 2.3, 0)))
                .action(new Cutscene.Fly(770, "me", v(0, 1, -1.1), 30, 0))
                .action(new Cutscene.Pose(802, "me", Gesture.BUILD, 16))
                .action(new Cutscene.Block(810, v(0, 2, 0), "minecraft:air"))
                .action(new Cutscene.Equip(810, "me", "offhand", "minecraft:dragon_egg"))
                .sound(810, "minecraft:entity.item.pickup", 0.8F)
                .action(new Cutscene.Face(822, "me", v(0, 1.5, -6)))
                .action(new Cutscene.Pose(826, "me", Gesture.CHEER, 36))
                // прыжок в портал
                .cut(840, v(-5, 3.5, -3), v(0, 1.2, 0))
                .move(959, v(-3, 6, -2), v(0, 0.2, 0))
                .action(new Cutscene.Face(866, "me", v(0, 1, 5)))
                .action(new Cutscene.Fly(882, "me", v(0, 0.3, 1.2), 24, 2.2))
                .action(new Cutscene.Magic(904, v(0, 0.5, 1.2), Cutscene.Effect.PORTAL))
                .action(new Cutscene.Remove(905, "me"))
                .sound(905, "minecraft:block.portal.travel", 1.2F)
                .fade(920, 30, 0F, 1F)
                .build();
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
