package com.kosmoduck.kosmoera.citest;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.client.ClientCutscene;
import com.kosmoduck.kosmoera.client.DialogueScreen;
import com.kosmoduck.kosmoera.dialogue.DialogueManager;
import com.kosmoduck.kosmoera.entity.HeroEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Consumer;

/** Только для автотеста на GitHub (-Pcitest). В обычный jar не попадает. */
@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID, value = Dist.CLIENT)
public final class SmokeTest {
    private static boolean created;
    private static int tick;

    private SmokeTest() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        try {
            if (!created) {
                if (mc.screen instanceof TitleScreen && ++tick > 40) create(mc);
                return;
            }
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
            step(mc, ++tick);
        } catch (Throwable t) {
            fail(t.toString());
        }
    }

    private static void create(Minecraft mc) {
        created = true;
        tick = 0;
        LevelSettings settings = new LevelSettings("citest", GameType.CREATIVE, false, Difficulty.EASY, true,
                new GameRules(), DataPackConfig.DEFAULT);
        RegistryAccess.Frozen access = RegistryAccess.builtinCopy().freeze();
        WorldGenSettings gen = access.registryOrThrow(Registry.WORLD_PRESET_REGISTRY)
                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldGenSettings(0L, false, false);
        mc.createWorldOpenFlows().createFreshLevel("citest", settings, access, gen);
    }

    private static void step(Minecraft mc, int t) {
        if (t == 200) {
            check(mc.player.getInventory().armor.get(2).is(Items.NETHERITE_CHESTPLATE), "no netherite chestplate");
            shot(mc, "01-kit");
            server(mc, p -> command(mc, p, "kosmoera test"));
        }
        if (t == 260) check(ClientCutscene.isActive(), "cutscene did not start");
        int[] frames = {60, 170, 270, 380, 470, 545, 640};
        for (int i = 0; i < frames.length; i++) {
            if (t == 200 + frames[i]) shot(mc, "0" + (2 + i) + "-scene");
        }
        if (t == 960) {
            check(!ClientCutscene.isActive(), "cutscene did not finish");
            check(mc.getCameraEntity() == mc.player, "camera not restored");
            server(mc, p -> command(mc, p, "kosmoera heroes"));
        }
        if (t == 1040) {
            shot(mc, "20-heroes");
            server(mc, p -> {
                var heroes = p.getLevel().getEntitiesOfClass(HeroEntity.class, p.getBoundingBox().inflate(16));
                check(heroes.size() == 9, "expected 9 heroes, got " + heroes.size());
                HeroEntity near = heroes.stream()
                        .min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElseThrow();
                DialogueManager.start(p, near);
            });
        }
        if (t == 1140) {
            check(mc.screen instanceof DialogueScreen, "dialogue did not open");
            shot(mc, "30-dialogue");
        }
        if (t == 1190) {
            mc.setScreen(null);
            server(mc, p -> {
                p.getLevel().getEntitiesOfClass(HeroEntity.class, p.getBoundingBox().inflate(32))
                        .forEach(HeroEntity::discard);
                command(mc, p, "kosmoera anim");
            });
        }
        int[] poses = {40, 70, 175, 235, 325, 400, 480, 575};
        for (int i = 0; i < poses.length; i++) {
            if (t == 1190 + poses[i]) shot(mc, "4" + i + "-anim");
        }
        if (t == 1250) check(ClientCutscene.isActive(), "animation scene did not start");
        if (t == 1880) check(!ClientCutscene.isActive(), "animation scene did not finish");
        if (t == 1885) server(mc, p -> command(mc, p, "kosmoera opening"));
        if (t == 1900) {
            server(mc, p -> {
                StringBuilder levels = new StringBuilder();
                p.server.levelKeys().forEach(k -> levels.append(k.location()).append(' '));
                check(levels.toString().contains("kosmoera:stage"), "no stage dimension, levels: " + levels);
            });
        }
        int start = 1885 + 55;
        if (t == start + 40) {
            check(ClientCutscene.isActive(), "battle did not start, client level "
                    + mc.level.dimension().location() + ", spectator " + mc.player.isSpectator());
        }
        int[] battle = {60, 175, 290, 370, 410, 505, 590, 700, 800, 890};
        for (int i = 0; i < battle.length; i++) {
            if (t == start + battle[i]) shot(mc, "5" + i + "-battle");
        }
        int second = start + 960 + 55;
        int[] meet = {60, 150, 230, 390, 590, 730, 800};
        for (int i = 0; i < meet.length; i++) {
            if (t == second + meet[i]) shot(mc, "6" + i + "-meeting");
        }
        if (t == second + 200) check(ClientCutscene.isActive(), "meeting scene did not start");
        if (t == second + 1000) {
            check(!ClientCutscene.isActive(), "opening did not finish");
            check(mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, "player not returned");
            check(mc.player.isCreative(), "game mode not restored");
            System.out.println("SMOKE TEST PASSED");
            mc.stop();
        }
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> task) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            try {
                task.accept(server.getPlayerList().getPlayer(id));
            } catch (Throwable e) {
                fail(e.toString());
            }
        });
    }

    private static void command(Minecraft mc, ServerPlayer player, String command) {
        mc.getSingleplayerServer().getCommands()
                .performPrefixedCommand(player.createCommandSourceStack().withPermission(4), command);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
    }

    private static void check(boolean ok, String message) {
        if (!ok) fail(message);
    }

    private static void fail(String message) {
        System.out.println("::error title=Smoke test::" + message.replace('\n', ' '));
        Runtime.getRuntime().halt(2);
    }
}
