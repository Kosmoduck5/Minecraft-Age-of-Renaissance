package com.kosmoduck.kosmoera.veteran;

import com.kosmoduck.kosmoera.KosmoEra;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class VeteranEvents {
    private static final String FLAG = "kosmoera:veteran";

    private VeteranEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // PlayerPersisted переживает смерть игрока, поэтому набор выдаётся один раз на мир
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(FLAG)) return;
        persisted.putBoolean(FLAG, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        VeteranKit.give(player);
        // в новом мире приветствие покажет конец опенинга
        if (player.getLevel().getGameTime() >= 6000) welcome(player);
    }

    public static void welcome(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 140, 30));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.kosmoera.welcome.subtitle")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.kosmoera.welcome.title")));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.0F);
    }
}
