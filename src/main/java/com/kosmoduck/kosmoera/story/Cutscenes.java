package com.kosmoduck.kosmoera.story;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.kosmoduck.kosmoera.story.Cutscene.ActorKind.*;

public final class Cutscenes {
    public static final String TEST = "test";
    public static final String ANIM = "anim";
    private static final Map<String, Cutscene> ALL = Stream.of(test(), anim(), Opening.battle(), Opening.meeting(),
                    Journey.montage(0), Journey.montage(1), Journey.montage(2), Journey.montage(3),
                    Journey.village(), Journey.city())
            .collect(Collectors.toMap(Cutscene::id, c -> c));

    private Cutscenes() {}

    public static Cutscene get(String id) { return ALL.get(id); }

    private static Vec v(double right, double up, double forward) { return new Vec(right, up, forward); }

    /** Показ анимаций (этап 2А). */
    private static Cutscene anim() {
        String k = "cutscene.kosmoera.anim.";
        Cutscene.Builder b = new Cutscene.Builder(ANIM, 620)
                .fade(0, 15, 1F, 0F)
                // бег и кувырок
                .hero("steve", HeroType.STEVE, 0, v(7, 0, 7), 90)
                .cut(0, v(0.5, 1.8, 0.5), v(2, 1.1, 7))
                .move(105, v(-1.5, 1.8, 1.5), v(-2.5, 1, 7))
                .action(new Cutscene.Equip(1, "steve", "chest", "minecraft:netherite_chestplate"))
                .action(new Cutscene.Equip(1, "steve", "legs", "minecraft:diamond_leggings"))
                .action(new Cutscene.Equip(1, "steve", "feet", "minecraft:diamond_boots"))
                .action(new Cutscene.Equip(1, "steve", "mainhand", "minecraft:diamond_sword"))
                .action(new Cutscene.Walk(20, "steve", v(-1, 0, 7), 40))
                .action(new Cutscene.Pose(60, "steve", Gesture.ROLL, 18))
                .action(new Cutscene.Walk(60, "steve", v(-3.5, 0, 7), 16))
                // лук
                .hero("alex", HeroType.ALEX, 108, v(0, 0, 6), 100)
                .cut(110, v(-0.8, 1.7, 2.8), v(-0.4, 1.3, 6))
                .move(199, v(0.6, 1.7, 3.0), v(-0.4, 1.3, 6))
                .action(new Cutscene.Pose(125, "alex", Gesture.AIM_BOW, 70))
                .action(new Cutscene.Remove(108, "steve"))
                // удар и стройка
                .hero("efe", HeroType.EFE, 198, v(-1.3, 0, 6), 150)
                .hero("ari", HeroType.ARI, 198, v(1.3, 0, 6), 210)
                .action(new Cutscene.Remove(199, "alex"))
                .action(new Cutscene.Equip(200, "efe", "mainhand", "minecraft:iron_sword"))
                .action(new Cutscene.Equip(200, "ari", "mainhand", "minecraft:oak_planks"))
                .cut(200, v(-0.5, 1.8, 2.2), v(0, 1.1, 6))
                .move(299, v(0.5, 1.8, 2.4), v(0, 1.1, 6))
                .action(new Cutscene.Pose(205, "efe", Gesture.STRIKE, 90))
                .action(new Cutscene.Pose(205, "ari", Gesture.BUILD, 90))
                // встреча: удивление и объятия
                .hero("noor", HeroType.NOOR, 299, v(-2.5, 0, 6), 270)
                .hero("kai", HeroType.KAI, 299, v(2.5, 0, 6), 90)
                .action(new Cutscene.Remove(299, "efe"))
                .action(new Cutscene.Remove(299, "ari"))
                .cut(300, v(0, 1.8, 1.5), v(0, 1.2, 6))
                .move(440, v(0.8, 1.6, 2.8), v(0, 1.25, 6))
                .action(new Cutscene.Pose(305, "noor", Gesture.SURPRISE, 30))
                .action(new Cutscene.Pose(308, "kai", Gesture.SURPRISE, 30))
                .action(new Cutscene.Walk(340, "noor", v(-0.33, 0, 6), 18))
                .action(new Cutscene.Walk(340, "kai", v(0.33, 0, 6), 18))
                .action(new Cutscene.Pose(358, "noor", Gesture.HUG, 70))
                .action(new Cutscene.Pose(358, "kai", Gesture.HUG, 70))
                // разговор: головы поворачиваются к говорящему, радость
                .hero("sunny", HeroType.SUNNY, 440, v(-1.8, 0, 6.3), 165)
                .hero("zuri", HeroType.ZURI, 440, v(0, 0, 7), 180)
                .hero("makena", HeroType.MAKENA, 440, v(1.8, 0, 6.3), 195)
                .action(new Cutscene.Remove(440, "noor"))
                .action(new Cutscene.Remove(440, "kai"))
                .cut(441, v(0, 1.8, 2), v(0, 1.3, 6.5))
                .move(619, v(0, 2.2, 1), v(0, 1.2, 6.5))
                .say(450, 60, "sunny", HeroType.SUNNY, k + "sunny")
                .say(512, 40, "makena", HeroType.MAKENA, k + "makena")
                .action(new Cutscene.Pose(553, "sunny", Gesture.CHEER, 50))
                .action(new Cutscene.Pose(553, "zuri", Gesture.WAVE, 50))
                .action(new Cutscene.Pose(553, "makena", Gesture.CHEER, 50))
                .fade(595, 25, 0F, 1F);
        return b.build();
    }

    /** Пробная сцена Части 1: проверяет все возможности движка. */
    private static Cutscene test() {
        String k = "cutscene.kosmoera.test.";
        return new Cutscene.Builder(TEST, 690)
                .fade(0, 30, 1F, 0F)
                .title(25, 80, k + "title", k + "subtitle")
                // план 1: общий наезд из-за спины игрока
                .cut(0, v(-4, 4.2, -4.5), v(0, 1.2, 6))
                .move(65, v(-3.4, 3.4, -2.8), v(0.2, 1.2, 6))
                .move(129, v(-2, 2.4, -0.8), v(0.5, 1.3, 6))
                .hero("steve", HeroType.STEVE, 0, v(4, 0, 11), 180)
                .hero("alex", HeroType.ALEX, 0, v(-1.5, 0, 6), 180)
                .mob("villager", VILLAGER, 0, v(3.5, 0, 6), 160)
                .action(new Cutscene.Walk(30, "steve", v(1.2, 0, 5), 90))
                .action(new Cutscene.Face(122, "steve", v(0, 1.6, 0)))
                // план 2: Стив
                .cut(130, v(-0.6, 1.8, 2.6), v(1.2, 1.5, 5))
                .move(219, v(-0.3, 1.75, 3.0), v(1.2, 1.5, 5))
                .say(135, 80, "steve", HeroType.STEVE, k + "steve1")
                // план 3: Алекс
                .cut(220, v(0.6, 1.7, 3.4), v(-1.5, 1.45, 6))
                .move(314, v(0.2, 1.7, 3.7), v(-1.5, 1.45, 6))
                .action(new Cutscene.Pose(224, "alex", Gesture.WAVE, 30))
                .say(230, 82, "alex", HeroType.ALEX, k + "alex1")
                // план 4: появляется Вызыватель
                .cut(315, v(-8, 3, 6), v(0, 1.3, 8))
                .move(424, v(-6.5, 2.4, 9), v(0, 1.4, 9))
                .action(new Cutscene.Magic(320, v(0, 0, 9.5)))
                .mob("evoker", EVOKER, 324, v(0, 0, 9.5), 180)
                .action(new Cutscene.Face(330, "steve", v(0, 1.6, 9.5)))
                .action(new Cutscene.Face(334, "alex", v(0, 1.6, 9.5)))
                .action(new Cutscene.Face(334, "villager", v(0, 1.6, 9.5)))
                .voice(340, 82, "evoker", "entity.minecraft.evoker", k + "evoker", 0xC77DFF,
                        "minecraft:entity.evoker.ambient", 0.8F)
                // план 5: Иллюзионер
                .action(new Cutscene.Magic(422, v(-3, 0, 8)))
                .mob("illusioner", ILLUSIONER, 425, v(-3, 0, 8), 180)
                .cut(426, v(-4.6, 1.9, 4.8), v(-3, 1.6, 8))
                .move(504, v(-4.0, 1.85, 5.6), v(-3, 1.6, 8))
                .voice(430, 72, "illusioner", "entity.minecraft.illusioner", k + "illusioner", 0x6FA8FF,
                        "minecraft:entity.illusioner.ambient", 1.2F)
                // план 6: житель
                .cut(505, v(1.8, 1.7, 4), v(3.5, 1.5, 6))
                .move(579, v(2.1, 1.7, 4.3), v(3.5, 1.5, 6))
                .action(new Cutscene.Face(505, "villager", v(1.8, 1.6, 4)))
                .voice(510, 68, "villager", "entity.minecraft.villager", k + "villager", 0x7BD66B,
                        "minecraft:entity.villager.ambient", 1.1F)
                // план 7: маги исчезают, камера отъезжает
                .cut(580, v(0, 3, -4), v(0, 1.2, 7))
                .move(689, v(0, 5, -7.5), v(0, 1, 7))
                .action(new Cutscene.Magic(584, v(0, 0, 9.5)))
                .action(new Cutscene.Remove(586, "evoker"))
                .action(new Cutscene.Magic(590, v(-3, 0, 8)))
                .action(new Cutscene.Remove(592, "illusioner"))
                .action(new Cutscene.Face(595, "steve", v(0, 1.6, 0)))
                .say(600, 70, "steve", HeroType.STEVE, k + "steve2")
                .action(new Cutscene.Pose(645, "alex", Gesture.CHEER, 40))
                .fade(650, 35, 0F, 1F)
                .build();
    }
}
