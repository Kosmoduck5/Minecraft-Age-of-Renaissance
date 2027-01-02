package com.kosmoduck.kosmoera.network;

import com.kosmoduck.kosmoera.client.ClientPackets;
import com.kosmoduck.kosmoera.cutscene.CutsceneManager;
import com.kosmoduck.kosmoera.dialogue.DialogueManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Packets {
    private Packets() {}

    private static void onClient(Supplier<NetworkEvent.Context> ctx, Runnable task) {
        ctx.get().enqueueWork(task);
        ctx.get().setPacketHandled(true);
    }

    private static void onServer(Supplier<NetworkEvent.Context> ctx, Consumer<ServerPlayer> task) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) task.accept(sender);
        });
        context.setPacketHandled(true);
    }

    public record StartCutscene(String id, double x, double y, double z, float yaw) {
        static void encode(StartCutscene m, FriendlyByteBuf b) {
            b.writeUtf(m.id);
            b.writeDouble(m.x);
            b.writeDouble(m.y);
            b.writeDouble(m.z);
            b.writeFloat(m.yaw);
        }

        static StartCutscene decode(FriendlyByteBuf b) {
            return new StartCutscene(b.readUtf(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat());
        }

        static void handle(StartCutscene m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.start(m)));
        }
    }

    public record StopCutscene() {
        static void encode(StopCutscene m, FriendlyByteBuf b) {}
        static StopCutscene decode(FriendlyByteBuf b) { return new StopCutscene(); }
        static void handle(StopCutscene m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.stop()));
        }
    }

    /** Сколько тиков сцены прошло на сервере. */
    public record Sync(int tick) {
        static void encode(Sync m, FriendlyByteBuf b) {
            b.writeVarInt(m.tick);
        }

        static Sync decode(FriendlyByteBuf b) {
            return new Sync(b.readVarInt());
        }

        static void handle(Sync m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.sync(m.tick)));
        }
    }

    /** Чёрный экран, пока грузится декорация следующей сцены. */
    public record Blackout(int ticks) {
        static void encode(Blackout m, FriendlyByteBuf b) {
            b.writeVarInt(m.ticks);
        }

        static Blackout decode(FriendlyByteBuf b) {
            return new Blackout(b.readVarInt());
        }

        static void handle(Blackout m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.blackout(m.ticks)));
        }
    }

    public record OpenDialogue(int entityId, int hero, String node) {
        static void encode(OpenDialogue m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeVarInt(m.hero);
            b.writeUtf(m.node);
        }

        static OpenDialogue decode(FriendlyByteBuf b) {
            return new OpenDialogue(b.readVarInt(), b.readVarInt(), b.readUtf());
        }

        static void handle(OpenDialogue m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.open(m)));
        }
    }

    public record CloseDialogue() {
        static void encode(CloseDialogue m, FriendlyByteBuf b) {}
        static CloseDialogue decode(FriendlyByteBuf b) { return new CloseDialogue(); }
        static void handle(CloseDialogue m, Supplier<NetworkEvent.Context> ctx) {
            onClient(ctx, () -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPackets.close()));
        }
    }

    public record SkipCutscene() {
        static void encode(SkipCutscene m, FriendlyByteBuf b) {}
        static SkipCutscene decode(FriendlyByteBuf b) { return new SkipCutscene(); }
        static void handle(SkipCutscene m, Supplier<NetworkEvent.Context> ctx) {
            onServer(ctx, CutsceneManager::stop);
        }
    }

    public record ChooseOption(int entityId, String node, int index) {
        static void encode(ChooseOption m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeUtf(m.node);
            b.writeVarInt(m.index);
        }

        static ChooseOption decode(FriendlyByteBuf b) {
            return new ChooseOption(b.readVarInt(), b.readUtf(64), b.readVarInt());
        }

        static void handle(ChooseOption m, Supplier<NetworkEvent.Context> ctx) {
            onServer(ctx, p -> DialogueManager.choose(p, m.entityId, m.node, m.index));
        }
    }

    public record LeaveDialogue() {
        static void encode(LeaveDialogue m, FriendlyByteBuf b) {}
        static LeaveDialogue decode(FriendlyByteBuf b) { return new LeaveDialogue(); }
        static void handle(LeaveDialogue m, Supplier<NetworkEvent.Context> ctx) {
            onServer(ctx, DialogueManager::leave);
        }
    }
}
