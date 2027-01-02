package com.kosmoduck.kosmoera.citest;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.client.ClientCutscene;
import com.kosmoduck.kosmoera.client.DialogueScreen;
import com.kosmoduck.kosmoera.client.HeroSkins;
import com.kosmoduck.kosmoera.dialogue.DialogueManager;
import com.kosmoduck.kosmoera.entity.HeroEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Только для автотеста на GitHub (-Pcitest). В обычный jar не попадает. */
@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID, value = Dist.CLIENT)
public final class SmokeTest {
    private static boolean created;
    private static boolean joined;
    private static int tick;

    private SmokeTest() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        try {
            if (mc.player == null && mc.screen != null) {
                menus(mc);
                return;
            }
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
            if (!joined) {
                joined = true;
                tick = 0;
            }
            step(mc, ++tick);
        } catch (Throwable t) {
            fail(t.toString());
        }
    }

    /** Мир создаётся как у игрока: через экран «Создать новый мир». */
    private static void menus(Minecraft mc) {
        if (++tick % 40 != 0) return;
        System.out.println("smoke screen: " + mc.screen.getClass().getName());
        if (!created && mc.screen instanceof TitleScreen) {
            CreateWorldScreen.openFresh(mc, mc.screen);
        } else if (mc.screen instanceof CreateWorldScreen) {
            press(mc, "selectWorld.create");
            created = true;
        } else if (mc.screen instanceof ConfirmScreen) {
            press(mc, null);
        }
    }

    /** Нажимает кнопку с нужной подписью, а без подписи — первую (подтверждение). */
    private static void press(Minecraft mc, String key) {
        for (var child : mc.screen.children()) {
            if (child instanceof AbstractButton button && (key == null
                    || button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key))) {
                button.onPress();
                return;
            }
        }
    }

    /** Кадры опенинга: сцена -> тики, на которых снимать. */
    private static final Map<String, int[]> SHOTS = Map.of(
            "battle", new int[]{40, 150, 230, 300, 345, 380, 422, 530, 565, 660, 720, 775, 822, 858, 940, 990, 1080, 1110,
                    1200, 1220, 1370, 1420, 1505, 1600, 1690, 1830, 1940, 2030, 2115, 2190, 2225},
            "meeting", new int[]{150, 600},
            "montage", new int[]{60, 100, 190},
            "montage2", new int[]{60, 100, 190},
            "montage3", new int[]{60, 150},
            "montage4", new int[]{60, 160, 370},
            "village", new int[]{40, 210, 420},
            "city", new int[]{40, 110, 180, 260, 340, 420, 480, 525});
    private static final List<String> ORDER = List.of("battle", "meeting", "montage", "montage2", "montage3", "montage4",
            "village", "city");
    private static int reached = -1;
    private static int done;

    private static void step(Minecraft mc, int t) {
        String scene = ClientCutscene.sceneId();
        if (!scene.isEmpty()) {
            int index = ORDER.indexOf(scene);
            if (index > reached) {
                check(index == reached + 1, "scene skipped before " + scene);
                reached = index;
                System.out.println("smoke scene: " + scene);
            }
            int at = ClientCutscene.sceneTick();
            for (int shotTick : SHOTS.getOrDefault(scene, new int[0])) {
                if (at == shotTick) shot(mc, (char) ('a' + index) + "-" + scene + "-" + String.format("%04d", at));
            }
            done = 0;
            return;
        }
        if (reached < ORDER.size() - 1) {
            // между сценами пауза на загрузку и стройку; долгая тишина означает, что опенинг застрял
            check(++done < 4000, "opening stuck after scene index " + reached);
            return;
        }
        done++;
        if (done == 100) {
            check(mc.level.dimension() == Level.OVERWORLD, "player not in the city: " + mc.level.dimension().location());
            check(mc.player.getInventory().armor.get(2).is(Items.NETHERITE_CHESTPLATE), "no netherite chestplate");
            shot(mc, "p-city-arrival");
            check(HeroSkins.missing() == 0, "hero skins missing: " + HeroSkins.missing());
            server(mc, p -> {
                var heroes = p.getLevel().getEntitiesOfClass(HeroEntity.class, p.getBoundingBox().inflate(130));
                check(heroes.size() == 9, "expected 9 heroes in the city, got " + heroes.size());
                HeroEntity near = heroes.stream()
                        .min((x, y) -> Double.compare(x.distanceToSqr(p), y.distanceToSqr(p))).orElseThrow();
                partner = near.getUUID();
                p.teleportTo(near.getX(), near.getY(), near.getZ() - 3);
                DialogueManager.start(p, near);
            });
        }
        if (done == 160) {
            check(mc.screen instanceof DialogueScreen, "dialogue did not open");
            shot(mc, "p-dialogue");
            mc.setScreen(null);
        }
        if (done == 190) {
            server(mc, p -> {
                HeroEntity hero = (HeroEntity) p.getLevel().getEntity(partner);
                DialogueManager.leave(p);
                p.attack(hero);
                check(hero.isSparring(), "hitting a hero did not start a spar");
            });
        }
        if (done == 240) shot(mc, "p-spar");
        if (done == 400) {
            server(mc, p -> {
                System.out.println("smoke spar health: " + p.getHealth());
                check(p.isAlive() && p.getHealth() >= p.getMaxHealth() / 2 - 0.1F, "spar took too much health: " + p.getHealth());
            });
        }
        // вид сверху на город с четырёх сторон и прогулка по улицам
        double[][] views = {{0, 60, -110, 0, 35}, {0, 150, 0, 0, 90}, {-75, 30, 5, 0, 30}, {60, 28, -20, 0, 35},
                {0, 3, -44, 0, 0}, {-22, 4, -30, 0, 10}, {28, 40, 55, 150, 35}, {-6, 2, -30, -50, 0}};
        for (int i = 0; i < views.length; i++) {
            double[] view = views[i];
            if (done == 420 + i * 100) {
                server(mc, p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    var spawn = p.getLevel().getSharedSpawnPos();
                    p.teleportTo(p.getLevel(), spawn.getX() + view[0], spawn.getY() + view[1],
                            spawn.getZ() + 15 + view[2], (float) view[3], (float) view[4]);
                });
            }
            if (done == 500 + i * 100) shot(mc, "q-view-" + i);
        }
        if (done == 1240) {
            System.out.println("SMOKE TEST PASSED");
            mc.stop();
        }
    }

    private static java.util.UUID partner;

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
