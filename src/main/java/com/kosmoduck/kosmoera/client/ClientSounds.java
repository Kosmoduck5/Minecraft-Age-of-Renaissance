package com.kosmoduck.kosmoera.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

final class ClientSounds {
    private ClientSounds() {}

    static void play(String id, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(new SoundEvent(new ResourceLocation(id)), pitch, volume));
    }
}
