package com.kosmoduck.kosmoera.story;

import java.util.ArrayList;
import java.util.List;

/** Описание кат-сцены. Одинаково для сервера (актёры) и клиента (камера, субтитры, звук). Время в тиках. */
public record Cutscene(String id, String set, String next, int duration, CameraPath camera, List<Actor> actors, List<Line> lines,
                       List<Fade> fades, List<Title> titles, List<Action> actions) {

    public enum ActorKind { HERO, EVOKER, ILLUSIONER, VILLAGER, PLAYER, DRAGON, CRYSTAL,
        WITCH, PILLAGER, VINDICATOR, WOLF, HORSE, ZOMBIE_VILLAGER }
    public enum Effect { SPELL, EXPLOSION, HIT, BURST, PORTAL, HEART, HAPPY, SPLASH }

    public record Actor(String name, ActorKind kind, HeroType hero, int tick, Vec pos, float yaw) {}
    /** typing = true: герой «печатает» текст нотами; иначе звучит голос моба. */
    public record Line(int tick, int duration, String actor, String speakerKey, String textKey, int color,
                       boolean typing, String sound, float pitch) {}
    public record Fade(int tick, int duration, float from, float to) {}
    public record Title(int tick, int duration, String titleKey, String subtitleKey) {}

    public sealed interface Action permits Walk, Face, Pose, Magic, Remove, Equip, Fly, Block, Arrow, Sound, Mode { int tick(); }
    public record Walk(int tick, String actor, Vec to, int duration) implements Action {}
    public record Face(int tick, String actor, Vec point) implements Action {}
    public record Pose(int tick, String actor, Gesture gesture, int duration) implements Action {}
    /** Частицы и звук заклинания. */
    public record Magic(int tick, Vec pos, Effect effect) implements Action {
        public Magic(int tick, Vec pos) { this(tick, pos, Effect.SPELL); }
    }
    /** Перелёт по воздуху; arc — высота дуги прыжка. */
    public record Fly(int tick, String actor, Vec to, int duration, double arc) implements Action {}
    public record Block(int tick, Vec pos, String block) implements Action {}
    public record Arrow(int tick, String actor, Vec target, int duration) implements Action {}
    public record Sound(int tick, String sound, float pitch) implements Action {}
    public record Mode(int tick, String actor, int mode) implements Action {}
    public record Remove(int tick, String actor) implements Action {}
    /** Дать актёру предмет; slot: mainhand, head, chest, legs, feet. */
    public record Equip(int tick, String actor, String slot, String item) implements Action {}

    public float fadeAlpha(float t) {
        float alpha = 0;
        for (Fade f : fades) {
            if (t >= f.tick()) {
                float k = Math.min(1F, (t - f.tick()) / f.duration());
                alpha = f.from() + (f.to() - f.from()) * k;
            }
        }
        return alpha;
    }

    public static final class Builder {
        private final String id;
        private final int duration;
        private final List<CameraPath.Key> keys = new ArrayList<>();
        private final List<Actor> actors = new ArrayList<>();
        private final List<Line> lines = new ArrayList<>();
        private final List<Fade> fades = new ArrayList<>();
        private final List<Title> titles = new ArrayList<>();
        private final List<Action> actions = new ArrayList<>();

        public Builder(String id, int duration) {
            this.id = id;
            this.duration = duration;
        }

        private String set;
        private String next;

        /** Сцена в своей декорации; next — какая идёт следом. */
        public Builder inSet(String set, String next) {
            this.set = set;
            this.next = next;
            return this;
        }

        public Builder sound(int tick, String sound, float pitch) { return action(new Sound(tick, sound, pitch)); }

        public Builder cut(int tick, Vec pos, Vec look) { keys.add(new CameraPath.Key(tick, pos, look, true)); return this; }
        public Builder move(int tick, Vec pos, Vec look) { keys.add(new CameraPath.Key(tick, pos, look, false)); return this; }

        public Builder hero(String name, HeroType hero, int tick, Vec pos, float yaw) {
            actors.add(new Actor(name, ActorKind.HERO, hero, tick, pos, yaw));
            return this;
        }

        public Builder mob(String name, ActorKind kind, int tick, Vec pos, float yaw) {
            actors.add(new Actor(name, kind, null, tick, pos, yaw));
            return this;
        }

        public Builder say(int tick, int len, String actor, HeroType hero, String textKey) {
            lines.add(new Line(tick, len, actor, hero.nameKey(), textKey, hero.color, true, hero.voice, hero.pitch));
            return this;
        }

        public Builder voice(int tick, int len, String actor, String speakerKey, String textKey, int color,
                             String sound, float pitch) {
            lines.add(new Line(tick, len, actor, speakerKey, textKey, color, false, sound, pitch));
            return this;
        }

        public Builder fade(int tick, int len, float from, float to) { fades.add(new Fade(tick, len, from, to)); return this; }
        public Builder title(int tick, int len, String key, String sub) { titles.add(new Title(tick, len, key, sub)); return this; }
        public Builder action(Action action) { actions.add(action); return this; }

        public Cutscene build() {
            return new Cutscene(id, set, next, duration, new CameraPath(List.copyOf(keys)), List.copyOf(actors),
                    List.copyOf(lines), List.copyOf(fades), List.copyOf(titles), List.copyOf(actions));
        }
    }
}
