package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import com.kosmoduck.kosmoera.network.ModNetwork;
import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.registry.ModEntities;
import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.Gesture;
import com.kosmoduck.kosmoera.story.Stage;
import com.kosmoduck.kosmoera.story.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/** Серверная часть одной кат-сцены: актёры и их действия. */
public final class CutsceneSession {
    public static final String ACTOR_TAG = "kosmoera_actor";

    private record Moving(int start, int duration, Vec from, Vec to) {}

    private final ServerPlayer player;
    private final ServerLevel level;
    private final Cutscene def;
    private final Stage stage;
    private final Map<String, Mob> actors = new HashMap<>();
    private final Map<String, Moving> walks = new HashMap<>();
    private int tick;

    CutsceneSession(ServerPlayer player, Cutscene def) {
        this.player = player;
        this.level = player.getLevel();
        this.def = def;
        this.stage = new Stage(new Vec(player.getX(), player.getY(), player.getZ()), player.getYRot());
    }

    void begin() {
        ModNetwork.toPlayer(player, new Packets.StartCutscene(def.id(),
                stage.origin().x(), stage.origin().y(), stage.origin().z(), stage.yaw()));
    }

    boolean valid() {
        return player.isAlive() && !player.hasDisconnected() && player.getLevel() == level;
    }

    /** @return true, когда сцена закончилась */
    boolean tick() {
        for (Cutscene.Actor actor : def.actors()) {
            if (actor.tick() == tick) spawn(actor);
        }
        for (Cutscene.Line line : def.lines()) {
            if (line.tick() != tick) continue;
            Mob speaker = actors.get(line.actor());
            if (speaker == null) continue;
            if (speaker instanceof HeroEntity hero) {
                hero.stopUsingItem();
                hero.setGesture(Gesture.TALK, Math.max(10, line.duration() - 15));
            }
            actors.values().forEach(other -> {
                if (other != speaker) lookAt(other, speaker);
            });
        }
        for (Cutscene.Action action : def.actions()) {
            if (action.tick() == tick) run(action);
        }
        walks.entrySet().removeIf(e -> step(e.getKey(), e.getValue()));
        return ++tick >= def.duration();
    }

    void end() {
        actors.values().forEach(Mob::discard);
        actors.clear();
        walks.clear();
        if (!player.hasDisconnected()) ModNetwork.toPlayer(player, new Packets.StopCutscene());
    }

    private void spawn(Cutscene.Actor actor) {
        Mob mob = switch (actor.kind()) {
            case HERO -> ModEntities.HERO.get().create(level);
            case EVOKER -> EntityType.EVOKER.create(level);
            case ILLUSIONER -> EntityType.ILLUSIONER.create(level);
            case VILLAGER -> EntityType.VILLAGER.create(level);
        };
        if (mob == null) return;
        if (mob instanceof HeroEntity hero) hero.setHero(actor.hero());
        mob.addTag(ACTOR_TAG);
        mob.setNoAi(true);
        mob.setInvulnerable(true);
        mob.setSilent(true);
        mob.setPersistenceRequired();
        place(mob, ground(level, stage.toWorld(actor.pos())), stage.worldYaw(actor.yaw()), 0);
        level.addFreshEntity(mob);
        actors.put(actor.name(), mob);
    }

    private void run(Cutscene.Action action) {
        if (action instanceof Cutscene.Walk walk) {
            Mob mob = actors.get(walk.actor());
            if (mob != null) {
                walks.put(walk.actor(), new Moving(tick, walk.duration(),
                        new Vec(mob.getX(), mob.getY(), mob.getZ()), stage.toWorld(walk.to())));
            }
        } else if (action instanceof Cutscene.Face face) {
            Mob mob = actors.get(face.actor());
            if (mob != null) {
                Vec eyes = new Vec(mob.getX(), mob.getEyeY(), mob.getZ());
                Vec target = stage.toWorld(face.point());
                place(mob, new Vec(mob.getX(), mob.getY(), mob.getZ()),
                        Stage.yawTo(eyes, target), Stage.pitchTo(eyes, target));
            }
        } else if (action instanceof Cutscene.Pose pose) {
            if (actors.get(pose.actor()) instanceof HeroEntity hero) {
                hero.setGesture(pose.gesture(), pose.duration());
                // натянутый лук показывается, пока предмет «используется»
                if (pose.gesture() == Gesture.AIM_BOW) hero.startUsingItem(InteractionHand.MAIN_HAND);
                else hero.stopUsingItem();
            }
        } else if (action instanceof Cutscene.Equip equip) {
            Mob mob = actors.get(equip.actor());
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(equip.item()));
            if (mob != null && item != null) {
                mob.setItemSlot(EquipmentSlot.byName(equip.slot()), new ItemStack(item));
            }
        } else if (action instanceof Cutscene.Magic magic) {
            Vec p = ground(level, stage.toWorld(magic.pos()));
            level.sendParticles(ParticleTypes.WITCH, p.x(), p.y() + 1, p.z(), 60, 0.4, 0.8, 0.4, 0.05);
            level.sendParticles(ParticleTypes.POOF, p.x(), p.y() + 0.8, p.z(), 25, 0.3, 0.6, 0.3, 0.02);
            level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.0F);
        } else if (action instanceof Cutscene.Remove remove) {
            Mob mob = actors.remove(remove.actor());
            if (mob != null) mob.discard();
            walks.remove(remove.actor());
        }
    }

    /** Поворот головы на говорящего, не дальше, чем позволяет шея. */
    private static void lookAt(Mob mob, Mob target) {
        float yaw = Stage.yawTo(new Vec(mob.getX(), mob.getY(), mob.getZ()),
                new Vec(target.getX(), target.getY(), target.getZ()));
        float turn = Mth.clamp(Mth.wrapDegrees(yaw - mob.yBodyRot), -70F, 70F);
        mob.setYHeadRot(mob.yBodyRot + turn);
    }

    private boolean step(String name, Moving m) {
        Mob mob = actors.get(name);
        if (mob == null) return true;
        float k = Mth.clamp((tick - m.start()) / (float) m.duration(), 0F, 1F);
        Vec p = m.from().add(m.to().sub(m.from()).scale(k));
        place(mob, ground(level, new Vec(p.x(), mob.getY(), p.z())), Stage.yawTo(m.from(), m.to()), 0);
        return k >= 1F;
    }

    private static void place(Mob mob, Vec p, float yaw, float pitch) {
        mob.moveTo(p.x(), p.y(), p.z(), yaw, pitch);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }

    /** Ближайшая по высоте площадка, где актёр не окажется внутри блока. */
    public static Vec ground(ServerLevel level, Vec v) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int base = Mth.floor(v.y() + 0.01);
        for (int i = 0; i <= 12; i++) {
            int dy = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
            pos.set(Mth.floor(v.x()), base + dy, Mth.floor(v.z()));
            BlockPos below = pos.below();
            VoxelShape floor = level.getBlockState(below).getCollisionShape(level, below);
            if (!floor.isEmpty() && free(level, pos) && free(level, pos.above())) {
                return new Vec(v.x(), below.getY() + floor.max(Direction.Axis.Y), v.z());
            }
        }
        return v;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
