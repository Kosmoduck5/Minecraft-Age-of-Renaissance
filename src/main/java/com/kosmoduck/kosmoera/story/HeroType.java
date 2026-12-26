package com.kosmoduck.kosmoera.story;

import java.util.Locale;

/** Девять героев-ветеранов: модель рук, цвет, «голос» (нотный блок) и предмет в руке. */
public enum HeroType {
    STEVE(false, 0x3FB8B8, "bass", 1.00F, "minecraft:iron_pickaxe"),
    ALEX(true, 0x8BC34A, "flute", 1.00F, "minecraft:bow"),
    NOOR(true, 0xB678E8, "chime", 1.10F, "minecraft:glass_bottle"),
    SUNNY(false, 0xF2C14E, "xylophone", 1.20F, "minecraft:bread"),
    ARI(false, 0xE06C4F, "guitar", 0.90F, "minecraft:shield"),
    EFE(true, 0x5C9DED, "harp", 1.25F, "minecraft:map"),
    MAKENA(true, 0xE879A6, "bell", 0.90F, "minecraft:book"),
    ZURI(false, 0x4FC3A1, "banjo", 1.05F, "minecraft:compass"),
    KAI(false, 0xF09A3E, "pling", 0.75F, "minecraft:fishing_rod");

    public final boolean slim;
    public final int color;
    public final String voice;
    public final float pitch;
    public final String item;

    HeroType(boolean slim, int color, String note, float pitch, String item) {
        this.slim = slim;
        this.color = color;
        this.voice = "minecraft:block.note_block." + note;
        this.pitch = pitch;
        this.item = item;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String nameKey() { return "hero.kosmoera." + id(); }

    public static HeroType byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : STEVE;
    }
}
