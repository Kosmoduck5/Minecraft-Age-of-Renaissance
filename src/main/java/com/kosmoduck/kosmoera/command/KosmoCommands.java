package com.kosmoduck.kosmoera.command;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.cutscene.CutsceneManager;
import com.kosmoduck.kosmoera.cutscene.CutsceneSession;
import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.registry.ModEntities;
import com.kosmoduck.kosmoera.story.Cutscenes;
import com.kosmoduck.kosmoera.story.HeroType;
import com.kosmoduck.kosmoera.story.Opening;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import com.kosmoduck.kosmoera.veteran.VeteranKit;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class KosmoCommands {
    private KosmoCommands() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> hero = Commands.literal("hero");
        for (HeroType type : HeroType.values()) {
            hero.then(Commands.literal(type.id()).executes(c -> {
                spawn(c.getSource().getPlayerOrException(), type, 0, 3);
                return 1;
            }));
        }
        event.getDispatcher().register(Commands.literal("kosmoera")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("test").executes(c -> test(c.getSource())))
                .then(Commands.literal("opening").executes(c -> {
                    if (!CutsceneManager.start(c.getSource().getPlayerOrException(), Opening.BATTLE)) {
                        c.getSource().sendFailure(Component.translatable("command.kosmoera.no_stage"));
                    }
                    return 1;
                }))
                .then(Commands.literal("anim").executes(c -> {
                    CutsceneManager.start(c.getSource().getPlayerOrException(), Cutscenes.ANIM);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    CutsceneManager.stop(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("kit").executes(c -> {
                    VeteranKit.give(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(hero)
                .then(Commands.literal("heroes").executes(c -> heroes(c.getSource())))
                .then(Commands.literal("clear").executes(c -> clear(c.getSource()))));
    }

    private static int test(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (player.getLevel().getDifficulty() == Difficulty.PEACEFUL) {
            source.sendFailure(Component.translatable("command.kosmoera.peaceful"));
        }
        if (!CutsceneManager.start(player, Cutscenes.TEST)) {
            source.sendFailure(Component.translatable("command.kosmoera.busy"));
            return 0;
        }
        return 1;
    }

    /** @param side смещение вправо, forward — вперёд от игрока */
    private static void spawn(ServerPlayer player, HeroType type, double side, double forward) {
        Stage stage = new Stage(new Vec(player.getX(), player.getY(), player.getZ()), player.getYRot());
        Vec pos = CutsceneSession.ground(player.getLevel(), stage.toWorld(new Vec(side, 0, forward)));
        HeroEntity hero = ModEntities.HERO.get().create(player.getLevel());
        if (hero == null) return;
        hero.setHero(type);
        float yaw = Stage.yawTo(pos, stage.origin());
        hero.moveTo(pos.x(), pos.y(), pos.z(), yaw, 0);
        hero.setYHeadRot(yaw);
        hero.setYBodyRot(yaw);
        hero.setPersistenceRequired();
        player.getLevel().addFreshEntity(hero);
    }

    private static int heroes(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HeroType[] all = HeroType.values();
        for (int i = 0; i < all.length; i++) {
            double offset = i - (all.length - 1) / 2.0;
            spawn(player, all[i], offset * 1.5, 6 - offset * offset * 0.12);
        }
        return all.length;
    }

    private static int clear(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<HeroEntity> found = player.getLevel()
                .getEntitiesOfClass(HeroEntity.class, player.getBoundingBox().inflate(32));
        found.forEach(HeroEntity::discard);
        source.sendSuccess(Component.translatable("command.kosmoera.cleared", found.size()), false);
        return found.size();
    }
}
