package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.network.ModNetwork;
import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.story.CameraPath;
import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.Cutscenes;
import com.kosmoduck.kosmoera.story.Opening;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.TextReveal;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Клиентская часть кат-сцены: камера-невидимка, озвучка и пропуск. */
public final class ClientCutscene {
    static final float CHARS_PER_TICK = 1.2F;
    static final int SKIP_TICKS = 20;

    private static Cutscene def;
    private static Stage stage;
    private static Entity camera;
    private static ClientLevel level;
    private static CameraType oldCameraType;
    private static boolean oldHideGui;
    static int tick;
    static int skipHeld;
    static int outro;

    private ClientCutscene() {}

    public static boolean isActive() {
        return def != null;
    }

    public static String sceneId() {
        return def == null ? "" : def.id();
    }

    public static int sceneTick() {
        return tick;
    }

    static Cutscene current() {
        return def;
    }

    static void start(String id, Vec origin, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        Cutscene next = Cutscenes.get(id);
        if (next == null || mc.level == null || mc.player == null) return;
        if (isActive()) stop();
        if (mc.screen instanceof DialogueScreen) mc.setScreen(null);

        def = next;
        stage = new Stage(origin, yaw);
        level = mc.level;
        camera = EntityType.MARKER.create(level);
        oldCameraType = mc.options.getCameraType();
        oldHideGui = mc.options.hideGui;
        tick = 0;
        serverTick = 0;
        skipHeld = 0;
        outro = 0;
        moveCamera(0, true);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = false;
        mc.setCameraEntity(camera);
        freeze(mc.player);
    }

    /** Пока камера не у игрока, игра не обновляет его ввод, и без этого он продолжал бы идти. */
    private static void freeze(LocalPlayer player) {
        player.xxa = 0F;
        player.zza = 0F;
        player.setJumping(false);
        player.setSprinting(false);
        player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
    }

    static void stop() {
        if (!isActive()) return;
        Minecraft mc = Minecraft.getInstance();
        def = null;
        camera = null;
        level = null;
        outro = 15;
        mc.options.setCameraType(oldCameraType);
        mc.options.hideGui = oldHideGui;
        if (mc.player != null) mc.setCameraEntity(mc.player);
    }

    private static int serverTick;

    static void sync(int tick) {
        serverTick = tick;
    }

    static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (!isActive()) {
            if (outro > 0) outro--;
            return;
        }
        if (mc.level != level || mc.player == null) {
            stop();
            return;
        }
        if (mc.isPaused()) return;
        // сервер сообщает тик каждые 5; убежали дальше — ждём
        if (tick > serverTick + 9 && tick < def.duration()) return;

        freeze(mc.player);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = false;
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
        moveCamera(tick, def.camera().isCut(tick));
        mc.getToasts().clear(); // подсказки и достижения не должны лезть в кадр
        playVoices();

        skipHeld = mc.screen == null && mc.options.keyJump.isDown() ? skipHeld + 1 : 0;
        if (skipHeld == SKIP_TICKS) ModNetwork.CHANNEL.sendToServer(new Packets.SkipCutscene());

        tick++;
        // сервер сам присылает конец; это страховка на случай зависания
        if (tick > def.duration() + 100) stop();
    }

    private static void playVoices() {
        for (Cutscene.Line line : def.lines()) {
            int t = tick - line.tick();
            if (t < 0 || t >= line.duration()) continue;
            if (line.typing()) {
                String text = I18n.get(line.textKey());
                if (TextReveal.click(text, (int) ((t - 1) * CHARS_PER_TICK), (int) (t * CHARS_PER_TICK))) {
                    ClientSounds.play(line.sound(), line.pitch(), 0.35F);
                }
            } else if (t == 0) {
                ClientSounds.play(line.sound(), line.pitch(), 1.0F);
            } else if (t == 36 && line.duration() > 55) {
                ClientSounds.play(line.sound(), line.pitch() * 1.08F, 0.8F);
            }
        }
    }

    private static void moveCamera(int time, boolean cut) {
        CameraPath.Sample sample = def.camera().sample(time);
        Vec look = stage.toWorld(sample.look());
        // пролёт над городом идёт высоко и сквозь кроны: камеру не придвигаем
        Vec pos = def.id().equals(Opening.CITY) ? stage.toWorld(sample.pos()) : avoidWalls(look, stage.toWorld(sample.pos()));
        float yaw = Stage.yawTo(pos, look);
        float pitch = Stage.pitchTo(pos, look);

        camera.xo = camera.xOld = camera.getX();
        camera.yo = camera.yOld = camera.getY();
        camera.zo = camera.zOld = camera.getZ();
        camera.yRotO = camera.getYRot();
        camera.xRotO = camera.getXRot();
        camera.setPos(pos.x(), pos.y(), pos.z());
        camera.setYRot(camera.yRotO + Mth.wrapDegrees(yaw - camera.yRotO));
        camera.setXRot(pitch);
        if (cut) {
            camera.xo = camera.xOld = pos.x();
            camera.yo = camera.yOld = pos.y();
            camera.zo = camera.zOld = pos.z();
            camera.yRotO = camera.getYRot();
            camera.xRotO = pitch;
        }
    }

    /** Если между целью и камерой стена или холм — камера придвигается ближе. */
    private static Vec avoidWalls(Vec look, Vec pos) {
        Vec3 from = new Vec3(look.x(), look.y(), look.z());
        Vec3 to = new Vec3(pos.x(), pos.y(), pos.z());
        HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, Minecraft.getInstance().player));
        if (hit.getType() == HitResult.Type.MISS) return pos;
        double k = hit.getLocation().distanceTo(from) / to.distanceTo(from) - 0.08;
        return k > 0.3 ? look.add(pos.sub(look).scale(k)) : pos;
    }
}
