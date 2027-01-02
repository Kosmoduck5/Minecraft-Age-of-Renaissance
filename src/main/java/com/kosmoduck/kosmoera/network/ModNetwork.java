package com.kosmoduck.kosmoera.network;

import com.kosmoduck.kosmoera.KosmoEra;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            KosmoEra.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {}

    public static void register() {
        Optional<NetworkDirection> toClient = Optional.of(NetworkDirection.PLAY_TO_CLIENT);
        Optional<NetworkDirection> toServer = Optional.of(NetworkDirection.PLAY_TO_SERVER);
        CHANNEL.registerMessage(0, Packets.StartCutscene.class, Packets.StartCutscene::encode, Packets.StartCutscene::decode, Packets.StartCutscene::handle, toClient);
        CHANNEL.registerMessage(1, Packets.StopCutscene.class, Packets.StopCutscene::encode, Packets.StopCutscene::decode, Packets.StopCutscene::handle, toClient);
        CHANNEL.registerMessage(2, Packets.OpenDialogue.class, Packets.OpenDialogue::encode, Packets.OpenDialogue::decode, Packets.OpenDialogue::handle, toClient);
        CHANNEL.registerMessage(3, Packets.CloseDialogue.class, Packets.CloseDialogue::encode, Packets.CloseDialogue::decode, Packets.CloseDialogue::handle, toClient);
        CHANNEL.registerMessage(4, Packets.SkipCutscene.class, Packets.SkipCutscene::encode, Packets.SkipCutscene::decode, Packets.SkipCutscene::handle, toServer);
        CHANNEL.registerMessage(5, Packets.ChooseOption.class, Packets.ChooseOption::encode, Packets.ChooseOption::decode, Packets.ChooseOption::handle, toServer);
        CHANNEL.registerMessage(6, Packets.LeaveDialogue.class, Packets.LeaveDialogue::encode, Packets.LeaveDialogue::decode, Packets.LeaveDialogue::handle, toServer);
        CHANNEL.registerMessage(7, Packets.Blackout.class, Packets.Blackout::encode, Packets.Blackout::decode, Packets.Blackout::handle, toClient);
        CHANNEL.registerMessage(8, Packets.Sync.class, Packets.Sync::encode, Packets.Sync::decode, Packets.Sync::handle, toClient);
    }

    public static void toPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
