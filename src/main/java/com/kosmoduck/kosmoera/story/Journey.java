package com.kosmoduck.kosmoera.story;

import static com.kosmoduck.kosmoera.story.Cutscene.ActorKind.*;
import static com.kosmoduck.kosmoera.story.Cutscene.Effect.*;

/** 2Г: монтаж приключений и прибытие в деревню. */
public final class Journey {
    private static final String K = "cutscene.kosmoera.";

    private Journey() {}

    private static Vec v(double right, double up, double forward) { return new Vec(right, up, forward); }

    private static void geared(Cutscene.Builder b, String actor, int t, String weapon) {
        b.action(new Cutscene.Equip(t, actor, "chest", "minecraft:iron_chestplate"))
                .action(new Cutscene.Equip(t, actor, "legs", "minecraft:iron_leggings"))
                .action(new Cutscene.Equip(t, actor, "feet", "minecraft:iron_boots"))
                .action(new Cutscene.Equip(t, actor, "mainhand", "minecraft:" + weapon));
    }

    private static void hit(Cutscene.Builder b, int t, String enemy, Vec at) {
        b.action(new Cutscene.Mode(t, enemy, Opening.HURT))
                .action(new Cutscene.Magic(t, at.add(v(0, 1.2, 0)), HIT))
                .sound(t, "minecraft:entity.player.attack.strong", 1F);
    }

    private static void fall(Cutscene.Builder b, int t, String enemy) {
        b.action(new Cutscene.Mode(t, enemy, Opening.DYING))
                .action(new Cutscene.Remove(t + 18, enemy));
    }

    /** Монтаж снят одним сценарием и разрезан на четыре части: у каждой своя большая декорация. */
    static Cutscene montage(int part) {
        String[] ids = {Opening.MONTAGE, Opening.MONTAGE + "2", Opening.MONTAGE + "3", Opening.MONTAGE + "4"};
        String[] sets = {"swamp", "desert", "plains", "igloo"};
        int[] from = {0, 230, 470, 700, 1160};
        String next = part < 3 ? ids[part + 1] : Opening.VILLAGE;
        return montage().slice(ids[part], sets[part], next, from[part], from[part + 1]);
    }

    private static Cutscene montage() {
        Cutscene.Builder b = new Cutscene.Builder(Opening.MONTAGE, 1160)
                .fade(0, 20, 1F, 0F);

        // болото: центр (32, -32)
        Vec w1 = v(30, 0, -28), w2 = v(35, 0, -29);
        b.cut(0, v(21, 5, -42), v(32, 1.5, -29))
                .move(119, v(26, 3, -40), v(32, 1.3, -29))
                .move(229, v(40, 3.2, -37), v(32, 1.3, -30))
                .mob("w1", WITCH, 0, w1, 180)
                .mob("w2", WITCH, 0, w2, 160)
                .mob("me", PLAYER, 0, v(30, 0, -37), 0)
                .hero("ari", HeroType.ARI, 0, v(34, 0, -38), 0)
                .hero("noor", HeroType.NOOR, 0, v(27, 0, -36), 20);
        geared(b, "me", 1, "iron_sword");
        geared(b, "ari", 1, "iron_sword");
        b.action(new Cutscene.Walk(20, "me", v(30, 0, -29.6), 36))
                .action(new Cutscene.Walk(20, "ari", v(35, 0, -30.6), 40))
                .say(25, 80, "noor", HeroType.NOOR, K + "montage.swamp")
                .action(new Cutscene.Magic(55, w1.add(v(0, 0, -1.5)), SPLASH))
                .action(new Cutscene.Face(60, "me", w1.add(v(0, 1.6, 0))))
                .action(new Cutscene.Face(62, "ari", w2.add(v(0, 1.6, 0))))
                .action(new Cutscene.Pose(64, "me", Gesture.STRIKE, 60))
                .action(new Cutscene.Pose(68, "ari", Gesture.STRIKE, 60))
                .action(new Cutscene.Pose(110, "noor", Gesture.CHEER, 80));
        for (int t = 73; t < 120; t += 16) {
            hit(b, t, "w1", w1);
            hit(b, t + 4, "w2", w2);
        }
        fall(b, 124, "w1");
        fall(b, 130, "w2");
        b.action(new Cutscene.Pose(150, "me", Gesture.CHEER, 70))
                .action(new Cutscene.Pose(154, "ari", Gesture.CHEER, 70))
                .fade(215, 15, 0F, 1F);

        // пустыня: центр (-32, -32)
        Vec p1 = v(-28, 0, -27), p2 = v(-35, 0, -25), vin = v(-32, 0, -29);
        b.fade(232, 15, 1F, 0F)
                .cut(230, v(-40, 4, -42), v(-32, 1.3, -30))
                .move(339, v(-35, 2.2, -39), v(-32, 1.4, -30))
                .move(469, v(-24, 2.6, -37), v(-32, 1.3, -29))
                .mob("me", PLAYER, 230, v(-30, 0, -36), 0)
                .mob("p1", PILLAGER, 230, p1, 190)
                .mob("p2", PILLAGER, 230, p2, 170)
                .mob("vin", VINDICATOR, 230, vin, 180)
                .hero("steve", HeroType.STEVE, 230, v(-33, 0, -36), 0)
                .hero("alex", HeroType.ALEX, 230, v(-28, 0, -38), 0)
                .action(new Cutscene.Equip(231, "p1", "mainhand", "minecraft:crossbow"))
                .action(new Cutscene.Equip(231, "me", "chest", "minecraft:iron_chestplate"))
                .action(new Cutscene.Equip(231, "me", "legs", "minecraft:iron_leggings"))
                .action(new Cutscene.Equip(231, "me", "feet", "minecraft:iron_boots"))
                .action(new Cutscene.Equip(231, "me", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Equip(231, "p2", "mainhand", "minecraft:crossbow"))
                .action(new Cutscene.Equip(231, "vin", "mainhand", "minecraft:iron_axe"))
                .action(new Cutscene.Fly(231, "me", v(-30, 0, -36), 1, 0))
                .action(new Cutscene.Equip(231, "alex", "mainhand", "minecraft:bow"))
                .action(new Cutscene.Equip(231, "steve", "mainhand", "minecraft:iron_sword"))
                .say(240, 80, "steve", HeroType.STEVE, K + "montage.desert")
                .action(new Cutscene.Walk(245, "vin", v(-31, 0, -32), 50))
                .action(new Cutscene.Walk(250, "steve", v(-31.3, 0, -33.4), 40))
                .action(new Cutscene.Face(250, "alex", p1.add(v(0, 1.6, 0))))
                .action(new Cutscene.Pose(252, "alex", Gesture.AIM_BOW, 60))
                .sound(296, "minecraft:entity.arrow.shoot", 1F)
                .action(new Cutscene.Arrow(296, "alex", p1.add(v(0, 1.3, 0)), 8))
                .action(new Cutscene.Pose(296, "steve", Gesture.STRIKE, 80))
                .action(new Cutscene.Pose(290, "me", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(290, "me", v(-33.5, 0, -28.5), 16));
        hit(b, 305, "p1", p1);
        fall(b, 310, "p1");
        hit(b, 305, "vin", v(-31, 0, -32));
        hit(b, 321, "vin", v(-31, 0, -32));
        hit(b, 337, "vin", v(-31, 0, -32));
        fall(b, 342, "vin");
        b.action(new Cutscene.Face(320, "me", p2.add(v(0, 1.6, 0))))
                .action(new Cutscene.Walk(322, "me", v(-34.6, 0, -26.4), 14))
                .action(new Cutscene.Pose(336, "me", Gesture.STRIKE, 48));
        hit(b, 345, "p2", p2);
        hit(b, 361, "p2", p2);
        fall(b, 368, "p2");
        b.action(new Cutscene.Pose(395, "steve", Gesture.CHEER, 60))
                .action(new Cutscene.Pose(398, "me", Gesture.CHEER, 60))
                .action(new Cutscene.Pose(401, "alex", Gesture.WAVE, 60))
                .fade(455, 15, 0F, 1F);

        // равнина: центр (32, 32)
        Vec horse = v(28, 0, 36), wolf = v(33, 0, 31), trader = v(37.5, 0, 35);
        b.fade(472, 15, 1F, 0F)
                .cut(470, v(32, 4, 20), v(32, 1, 33))
                .move(579, v(29, 2.2, 25), v(31, 1.1, 33))
                .cut(580, v(34, 2, 29), v(37, 1.4, 35))
                .move(699, v(34.8, 1.9, 29.6), v(37, 1.4, 35))
                .mob("me", PLAYER, 470, v(32.6, 0, 28.6), 0)
                .mob("horse", HORSE, 470, horse, 120)
                .mob("wolf", WOLF, 470, wolf, 180)
                .mob("trader", VILLAGER, 470, trader, 160)
                .hero("sunny", HeroType.SUNNY, 470, v(35, 0, 33), 45)
                .hero("zuri", HeroType.ZURI, 470, v(24, 0, 31), -40)
                .action(new Cutscene.Fly(471, "me", v(32.6, 0, 28.6), 1, 0))
                .action(new Cutscene.Equip(471, "me", "mainhand", "minecraft:bone"))
                .action(new Cutscene.Equip(471, "me", "chest", "minecraft:iron_chestplate"))
                .action(new Cutscene.Equip(471, "me", "legs", "minecraft:iron_leggings"))
                .action(new Cutscene.Equip(471, "me", "feet", "minecraft:iron_boots"))
                .action(new Cutscene.Face(472, "me", wolf.add(v(0, 0.6, 0))))
                .say(478, 84, "sunny", HeroType.SUNNY, K + "montage.plains")
                .action(new Cutscene.Walk(480, "zuri", v(26.6, 0, 34.8), 40))
                .action(new Cutscene.Pose(500, "me", Gesture.BUILD, 40))
                .action(new Cutscene.Mode(530, "wolf", 1))
                .action(new Cutscene.Magic(531, wolf, HEART))
                .sound(531, "minecraft:entity.wolf.ambient", 1.2F)
                .action(new Cutscene.Magic(545, horse.add(v(0, 1, 0)), HEART))
                .sound(545, "minecraft:entity.horse.ambient", 1F)
                .action(new Cutscene.Face(582, "sunny", trader.add(v(0, 1.6, 0))))
                .action(new Cutscene.Face(582, "trader", v(35, 1.6, 33)))
                .action(new Cutscene.Equip(585, "sunny", "mainhand", "minecraft:emerald"))
                .action(new Cutscene.Equip(585, "trader", "mainhand", "minecraft:bread"))
                .action(new Cutscene.Pose(588, "sunny", Gesture.TALK, 70))
                .sound(595, "minecraft:entity.villager.trade", 1F)
                .action(new Cutscene.Magic(620, trader.add(v(0, 0.8, 0)), HAPPY))
                .sound(625, "minecraft:entity.villager.yes", 1F)
                .fade(685, 15, 0F, 1F);

        // иглу: центр (-32, 32), подвал на 7 блоков ниже
        Vec captive = v(-32, -7, 39);
        b.mob("me", PLAYER, 700, v(-32.5, 0, 26), 0);
        geared(b, "me", 701, "iron_sword");
        b.fade(702, 15, 1F, 0F)
                // снаружи
                .cut(700, v(-24, 5, 18), v(-32, 1.5, 34))
                .move(809, v(-30, 2.5, 26), v(-32, 1.2, 35))
                .action(new Cutscene.Fly(701, "me", v(-32.5, 0, 26), 1, 0))
                .hero("efe", HeroType.EFE, 700, v(-31, 0, 25), 0)
                .action(new Cutscene.Walk(710, "me", v(-32.3, 0, 32), 80))
                .action(new Cutscene.Walk(716, "efe", v(-31.2, 0, 31), 80))
                // в подвале
                .cut(810, v(-30, -5, 32.6), v(-33, -6, 36))
                .move(929, v(-30.6, -5.2, 33.4), v(-31, -5.8, 37))
                .action(new Cutscene.Fly(808, "me", v(-34.6, -7, 36), 1, 0))
                .action(new Cutscene.Fly(808, "efe", v(-31, -7, 34.8), 1, 0))
                .mob("sick", ZOMBIE_VILLAGER, 808, captive, 180)
                .action(new Cutscene.Face(812, "me", captive.add(v(0, 1.6, 0))))
                .action(new Cutscene.Face(812, "efe", v(-28, -6.2, 34)))
                .sound(815, "minecraft:entity.zombie_villager.ambient", 1F)
                .action(new Cutscene.Walk(830, "efe", v(-29.4, -7, 34.5), 28))
                .action(new Cutscene.Pose(862, "efe", Gesture.BUILD, 24))
                .action(new Cutscene.Equip(880, "efe", "mainhand", "minecraft:splash_potion"))
                .action(new Cutscene.Equip(880, "efe", "offhand", "minecraft:golden_apple"))
                .sound(880, "minecraft:entity.item.pickup", 0.9F)
                .say(882, 100, "efe", HeroType.EFE, K + "montage.find")
                // лечение
                .cut(930, v(-32.6, -5, 33), v(-31.5, -6, 38))
                .move(1049, v(-32.2, -5.2, 34.6), v(-32, -5.8, 39))
                .action(new Cutscene.Walk(985, "efe", v(-29.6, -7, 37.2), 24))
                .action(new Cutscene.Face(1010, "efe", captive.add(v(0, 1.6, 0))))
                .action(new Cutscene.Magic(1015, captive, SPLASH))
                .action(new Cutscene.Magic(1032, captive.add(v(0, 0.6, 0)), HAPPY))
                .sound(1020, "minecraft:entity.zombie_villager.cure", 1F)
                .action(new Cutscene.Remove(1045, "sick"))
                .mob("cured", VILLAGER, 1045, captive, 180)
                .action(new Cutscene.Magic(1046, captive, BURST))
                .sound(1052, "minecraft:entity.villager.celebrate", 1F)
                .cut(1050, v(-31.6, -5.3, 35), v(-32, -6, 39))
                .move(1159, v(-31.8, -5.1, 33.6), v(-32, -6, 39))
                .say(1054, 70, "efe", HeroType.EFE, K + "montage.cured")
                .action(new Cutscene.Pose(1058, "me", Gesture.CHEER, 80))
                .action(new Cutscene.Pose(1060, "efe", Gesture.CHEER, 80))
                .fade(1135, 25, 0F, 1F);
        return b.build();
    }

    static Cutscene village() {
        Cutscene.Builder b = new Cutscene.Builder(Opening.VILLAGE, 520).inSet("village", Opening.CITY)
                .fade(0, 30, 1F, 0F)
                // кран сверху вниз на площадь
                .cut(0, v(9, 20, -30), v(0, 2, 2))
                .move(129, v(0, 9, -28), v(0, 1.5, -8))
                // отряд идёт по улице
                .cut(130, v(-2.5, 2.4, -10), v(0, 1.4, -19))
                .move(279, v(-2, 2.2, -5), v(0, 1.4, -12))
                .cut(280, v(4.8, 4.5, -13), v(0, 1.4, -7))
                .move(379, v(4, 3.2, -4), v(0, 1.4, -6))
                // прощальный подъём над городом
                .cut(380, v(0, 3, -14), v(0, 2, 2))
                .move(519, v(0, 20, -24), v(0, 1, 6))
                .sound(5, "minecraft:block.bell.use", 1F)
                .sound(40, "minecraft:block.bell.use", 1F);

        String[] squad = {"me", "steve", "alex", "noor", "sunny", "ari", "efe", "makena", "zuri", "kai"};
        HeroType[] types = HeroType.values();
        double[][] spot = {{0, -16}, {-1.2, -17.5}, {1.2, -17.5}, {-1.8, -19}, {0, -19}, {1.8, -19},
                {-1.5, -20.5}, {0, -22}, {1.5, -20.5}, {0, -20.5}};
        for (int i = 0; i < squad.length; i++) {
            Vec from = v(spot[i][0], 0, spot[i][1] - 4);
            if (i == 0) b.mob("me", PLAYER, 0, from, 0);
            else b.hero(squad[i], types[i - 1], 0, from, 0);
            b.action(new Cutscene.Walk(60, squad[i], v(spot[i][0], 0, spot[i][1] + 10), 230))
                    .action(new Cutscene.Pose(392 + i * 3, squad[i], i % 3 == 0 ? Gesture.WAVE : Gesture.CHEER, 80));
        }
        geared(b, "me", 1, "iron_sword");

        double[][] folk = {{-4, -14}, {4, -13}, {-4.5, -9}, {4.5, -8}, {-5, -3}, {5, -4}, {-4.5, -18}, {4.5, -17}};
        for (int i = 0; i < folk.length; i++) {
            String name = "v" + i;
            b.mob(name, VILLAGER, 0, v(folk[i][0], 0, folk[i][1]), folk[i][0] < 0 ? 40 : -40);
            // оборачиваются вслед отряду
            for (int t = 90 + i * 4, z = -18; t < 340; t += 50, z += 3) {
                b.action(new Cutscene.Face(t, name, v(0, 1.6, z)));
            }
            b.action(new Cutscene.Magic(180 + i * 14, v(folk[i][0], 1.4, folk[i][1]), i % 2 == 0 ? HEART : HAPPY));
        }
        return b.voice(150, 100, "v0", "entity.minecraft.villager", K + "village.villager", 0x7BD66B,
                        "minecraft:entity.villager.celebrate", 1.0F)
                .say(290, 80, "steve", HeroType.STEVE, K + "village.steve")
                .fade(440, 30, 0F, 1F)
                .title(465, 55, K + "village.title", K + "village.subtitle")
                .sound(466, "minecraft:ui.toast.challenge_complete", 1F)
                .build();
    }

    /** Показ города через 15 лет: общий план, церковь, парк, поля, загоны и улица к площади. */
    static Cutscene city() {
        return new Cutscene.Builder(Opening.CITY, 560).inSet("city", null)
                .fade(0, 30, 1F, 0F)
                .cut(0, v(0, 52, -118), v(0, 0, -12))
                .move(129, v(0, 40, -64), v(0, 3, 8))
                .cut(130, v(-26, 26, 30), v(0, 17, 64))
                .move(219, v(-8, 28, 34), v(0, 17, 64))
                .cut(220, v(-26, 15, 18), v(-50, 4, 40))
                .move(299, v(-32, 12, 54), v(-52, 4, 40))
                .cut(300, v(-26, 16, -24), v(-52, 1, -52))
                .move(379, v(-70, 14, -28), v(-52, 1, -52))
                .cut(380, v(28, 15, -26), v(52, 1, -52))
                .move(449, v(42, 17, -18), v(54, 1, -58))
                .cut(450, v(0, 15, -44), v(0, 3, 0))
                .move(559, v(0, 3.2, -17), v(0, 3, 0))
                .sound(5, "minecraft:block.bell.use", 0.9F)
                .sound(135, "minecraft:block.bell.use", 1F)
                .sound(165, "minecraft:block.bell.use", 1F)
                .sound(240, "minecraft:entity.experience_orb.pickup", 0.6F)
                .sound(330, "minecraft:entity.villager.celebrate", 1F)
                .sound(390, "minecraft:entity.cow.ambient", 1F)
                .sound(410, "minecraft:entity.sheep.ambient", 1F)
                .sound(455, "minecraft:entity.villager.ambient", 1.1F)
                .fade(535, 25, 0F, 1F)
                .build();
    }
}
