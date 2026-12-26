package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.HeroType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Скин героя из мода, а если файла нет — стандартные Стив/Алекс из самой игры. */
final class HeroSkins {
    private static final Map<HeroType, Boolean> CACHE = new EnumMap<>(HeroType.class);

    private HeroSkins() {}

    static void clear() {
        CACHE.clear();
    }

    private static ResourceLocation own(HeroType hero) {
        return KosmoEra.id("textures/entity/hero/" + hero.id() + ".png");
    }

    static boolean has(HeroType hero) {
        return CACHE.computeIfAbsent(hero, h -> Minecraft.getInstance().getResourceManager().getResource(own(h)).isPresent());
    }

    static ResourceLocation texture(HeroType hero) {
        if (has(hero)) return own(hero);
        return new ResourceLocation(hero.slim ? "textures/entity/alex.png" : "textures/entity/steve.png");
    }

    /** Цветная туника отличает героев, пока их скины не импортированы. */
    static boolean needsTunic(HeroType hero) {
        return hero != HeroType.STEVE && hero != HeroType.ALEX && !has(hero);
    }
}
