package com.kosmoduck.kosmoera.cutscene;

import com.kosmoduck.kosmoera.entity.HeroEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.particles.SimpleParticleType;
import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.entity.DragonActor;
import com.kosmoduck.kosmoera.network.ModNetwork;
import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.registry.ModEntities;
import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.Gesture;
import com.kosmoduck.kosmoera.story.Opening;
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
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Серверная часть одной кат-сцены: актёры и их действия. */
public final class CutsceneSession {
    public static final String ACTOR_TAG = "kosmoera_actor";

    private record Moving(int start, int duration, Vec from, Vec to) {}
    private record Flight(int start, int duration, Vec from, Vec to, double arc) {}
    private record Spinning(int start, int duration, float from, float degrees) {}
    private record Breathing(int start, int duration, String actor, Vec to) {}

    private final ServerPlayer player;
    private final ServerLevel level;
    private final Cutscene def;
    private final Stage stage;
    private final Map<String, Mob> actors = new HashMap<>();
    private final Map<String, Moving> walks = new HashMap<>();
    private final Map<String, Entity> props = new HashMap<>();
    private final Map<String, Flight> flights = new HashMap<>();
    private final Map<Entity, Integer> arrows = new HashMap<>();
    private final Map<String, Spinning> spins = new HashMap<>();
    private final List<Breathing> breaths = new ArrayList<>();
    /** Пауза перед сценой в другом измерении, пока у клиента грузится декорация. */
    private int warmup;
    private int tick;

    CutsceneSession(ServerPlayer player, Cutscene def) {
        this.player = player;
        this.def = def;
        if (def.set() == null) {
            this.level = player.getLevel();
            this.stage = new Stage(new Vec(player.getX(), player.getY(), player.getZ()), player.getYRot());
        } else {
            Stage town = def.set().equals(Opening.CITY) ? TownData.get(player.server).stage() : null;
            if (town != null) {
                this.level = player.server.overworld();
                this.stage = town;
            } else {
                this.level = player.server.getLevel(StageSets.dimension(def.set()));
                this.stage = new Stage(StageSets.origin(def.set()), 0F);
            }
        }
    }

    Cutscene def() {
        return def;
    }

    void begin() {
        if (def.set() == null) {
            announce();
            return;
        }
        PlayerReturn.remember(player);
        int wait = def.set().equals("arena") ? 110 : 80;
        // экран остаётся чёрным, пока сцена не начнётся, сколько бы ни строилась декорация
        ModNetwork.toPlayer(player, new Packets.Blackout(2400));
        long started = System.nanoTime();
        // настоящий город достраивается и заселяется; остальные декорации строятся заново
        if (def.set().equals(Opening.CITY)) TownData.get(player.server).complete(player.server);
        else StageSets.build(level, def.set());
        KosmoEra.LOGGER.info("kosmoera set {} ready in {} ms", def.set(), (System.nanoTime() - started) / 1_000_000);
        // игрок висит зрителем над декорацией: прогружает её и никому не мешает
        player.setGameMode(GameType.SPECTATOR);
        Vec above = stage.toWorld(StageSets.center(def.set()).add(new Vec(0, def.set().equals(Opening.CITY) ? 45 : 30, 0)));
        player.teleportTo(level, above.x(), above.y(), above.z(), 0F, 60F);
        warmup = wait;
    }

    private void announce() {
        ModNetwork.toPlayer(player, new Packets.StartCutscene(def.id(),
                stage.origin().x(), stage.origin().y(), stage.origin().z(), stage.yaw()));
    }

    ServerPlayer player() {
        return player;
    }

    boolean valid() {
        return player.isAlive() && !player.hasDisconnected() && player.getLevel() == level;
    }

    /** @return true, когда сцена закончилась */
    boolean tick() {
        if (warmup > 0) {
            if (--warmup == 0) announce();
            return false;
        }
        arrows.entrySet().removeIf(e -> {
            if (e.getValue() > tick) return false;
            e.getKey().discard();
            return true;
        });
        flights.entrySet().removeIf(e -> soar(e.getKey(), e.getValue()));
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
        spins.entrySet().removeIf(e -> spin(e.getKey(), e.getValue()));
        breaths.removeIf(this::breathe);
        if (tick % 2 == 0) beams();
        // за жемчугом тянется след, иначе в небе его не разглядеть
        for (Entity e : arrows.keySet()) {
            if (e instanceof ThrownEnderpearl) {
                level.sendParticles(player, ParticleTypes.PORTAL, true, e.getX(), e.getY(), e.getZ(), 14, 0.15, 0.15, 0.15, 0.4);
                level.sendParticles(player, ParticleTypes.END_ROD, true, e.getX(), e.getY(), e.getZ(), 2, 0.05, 0.05, 0.05, 0.01);
            }
        }
        // камера не должна убегать вперёд, если сервер занят стройкой
        if (tick % 5 == 0) ModNetwork.toPlayer(player, new Packets.Sync(tick));
        return ++tick >= def.duration();
    }

    void end() {
        actors.values().forEach(Mob::discard);
        props.values().forEach(Entity::discard);
        arrows.keySet().forEach(Entity::discard);
        actors.clear();
        walks.clear();
        if (!player.hasDisconnected()) ModNetwork.toPlayer(player, new Packets.StopCutscene());
    }

    private void spawn(Cutscene.Actor actor) {
        if (actor.kind() == Cutscene.ActorKind.CRYSTAL) {
            EndCrystal crystal = EntityType.END_CRYSTAL.create(level);
            if (crystal == null) return;
            Vec at = stage.toWorld(actor.pos());
            crystal.moveTo(at.x(), at.y(), at.z(), 0, 0);
            crystal.setShowBottom(false);
            crystal.setInvulnerable(true);
            crystal.addTag(ACTOR_TAG);
            level.addFreshEntity(crystal);
            props.put(actor.name(), crystal);
            return;
        }
        Mob mob = switch (actor.kind()) {
            case HERO -> ModEntities.HERO.get().create(level);
            case EVOKER -> EntityType.EVOKER.create(level);
            case ILLUSIONER -> EntityType.ILLUSIONER.create(level);
            case VILLAGER -> EntityType.VILLAGER.create(level);
            case PLAYER -> ModEntities.HERO.get().create(level);
            case DRAGON -> ModEntities.DRAGON.get().create(level);
            case CRYSTAL -> null;
            case WITCH -> EntityType.WITCH.create(level);
            case PILLAGER -> EntityType.PILLAGER.create(level);
            case VINDICATOR -> EntityType.VINDICATOR.create(level);
            case WOLF -> EntityType.WOLF.create(level);
            case HORSE -> EntityType.HORSE.create(level);
            case ZOMBIE_VILLAGER -> EntityType.ZOMBIE_VILLAGER.create(level);
            case ENDERMAN -> EntityType.ENDERMAN.create(level);
        };
        if (mob == null) return;
        if (mob instanceof HeroEntity hero) {
            if (actor.kind() == Cutscene.ActorKind.PLAYER) hero.setOwner(player.getUUID());
            else hero.setHero(actor.hero());
        }
        if (mob instanceof Raider) mob.setAggressive(true);
        mob.addTag(ACTOR_TAG);
        mob.setNoAi(true);
        mob.setInvulnerable(true);
        mob.setSilent(true);
        mob.setPersistenceRequired();
        Vec at = stage.toWorld(actor.pos());
        place(mob, actor.kind() == Cutscene.ActorKind.DRAGON ? at : ground(level, at), stage.worldYaw(actor.yaw()), 0);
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
            effect(magic);
        } else if (action instanceof Cutscene.Fly fly) {
            Mob mob = actors.get(fly.actor());
            if (mob != null) {
                walks.remove(fly.actor());
                flights.put(fly.actor(), new Flight(tick, fly.duration(),
                        new Vec(mob.getX(), mob.getY(), mob.getZ()), stage.toWorld(fly.to()), fly.arc()));
            }
        } else if (action instanceof Cutscene.Block block) {
            net.minecraft.world.level.block.Block type = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(block.block()));
            Vec p = block.pos();
            if (type != null) {
                level.setBlock(StageSets.pos(stage, (int) p.x(), (int) p.y(), (int) p.z()), type.defaultBlockState(), 2);
            }
        } else if (action instanceof Cutscene.Arrow shot) {
            Mob mob = actors.get(shot.actor());
            if (mob != null) {
                Arrow arrow = new Arrow(level, mob.getX(), mob.getEyeY() - 0.15, mob.getZ());
                Vec aim = stage.toWorld(shot.target());
                arrow.setNoGravity(true);
                arrow.addTag(ACTOR_TAG);
                Vec3 way = new Vec3(aim.x() - arrow.getX(), aim.y() - arrow.getY(), aim.z() - arrow.getZ());
                double speed = way.length() / (shot.duration() + 1);
                arrow.shoot(way.x, way.y, way.z, (float) speed, 0F);
                level.addFreshEntity(arrow);
                arrows.put(arrow, tick + shot.duration());
            }
        } else if (action instanceof Cutscene.Sound sound) {
            player.playNotifySound(new SoundEvent(new ResourceLocation(sound.sound())), SoundSource.MASTER, 1F, sound.pitch());
        } else if (action instanceof Cutscene.Mode mode) {
            Mob mob = actors.get(mode.actor());
            if (mob instanceof DragonActor dragon) dragon.setMode(mode.mode());
            else if (mob instanceof EnderMan enderman && mode.mode() == 1) {
                // открытая пасть и дрожь, как когда на него посмотрели
                enderman.setTarget(actors.get("me"));
            } else if (mob instanceof Wolf wolf) {
                wolf.setTame(true);
                wolf.setInSittingPose(true);
            } else if (mob != null) {
                // обычные мобы: 2 — вздрогнуть от удара, 3 — упасть
                level.broadcastEntityEvent(mob, (byte) (mode.mode() == Opening.DYING ? 3 : 2));
            }
        } else if (action instanceof Cutscene.Spin turn) {
            Mob mob = actors.get(turn.actor());
            if (mob != null) spins.put(turn.actor(), new Spinning(tick, turn.duration(), mob.getYRot(), turn.degrees()));
        } else if (action instanceof Cutscene.Breath breath) {
            breaths.add(new Breathing(tick, breath.duration(), breath.actor(), stage.toWorld(breath.to())));
        } else if (action instanceof Cutscene.Toss toss) {
            Mob mob = actors.get(toss.actor());
            ThrownEnderpearl pearl = EntityType.ENDER_PEARL.create(level);
            if (mob != null && pearl != null) {
                pearl.setPos(mob.getX(), mob.getEyeY(), mob.getZ());
                Vec aim = stage.toWorld(toss.to());
                Vec3 way = new Vec3(aim.x() - pearl.getX(), aim.y() - pearl.getY(), aim.z() - pearl.getZ());
                pearl.setNoGravity(true);
                pearl.addTag(ACTOR_TAG);
                pearl.shoot(way.x, way.y, way.z, (float) (way.length() / (toss.duration() + 1)), 0F);
                level.addFreshEntity(pearl);
                arrows.put(pearl, tick + toss.duration());
            }
        } else if (action instanceof Cutscene.Remove remove) {
            Mob mob = actors.remove(remove.actor());
            if (mob != null) mob.discard();
            Entity prop = props.remove(remove.actor());
            if (prop != null) prop.discard();
            walks.remove(remove.actor());
            flights.remove(remove.actor());
            spins.remove(remove.actor());
        }
    }

    private void effect(Cutscene.Magic magic) {
        Vec p = stage.toWorld(magic.pos());
        switch (magic.effect()) {
            case SPELL -> {
                p = ground(level, p);
                particles(ParticleTypes.WITCH, p, 1, 60, 0.4, 0.05);
                particles(ParticleTypes.POOF, p, 0.8, 25, 0.3, 0.02);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1F, 1F);
            }
            case EXPLOSION -> {
                particles(ParticleTypes.EXPLOSION_EMITTER, p, 0.5, 1, 0, 0);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4F, 1F);
            }
            case HIT -> particles(ParticleTypes.CRIT, p, 0, 30, 0.5, 0.4);
            case BURST -> {
                particles(ParticleTypes.END_ROD, p, 0, 220, 0.6, 0.35);
                particles(ParticleTypes.FLASH, p, 0, 3, 0.5, 0);
            }
            case HEART -> particles(ParticleTypes.HEART, p, 0.4, 8, 0.4, 0);
            case HAPPY -> particles(ParticleTypes.HAPPY_VILLAGER, p, 0.6, 25, 0.5, 0);
            case SPLASH -> {
                particles(ParticleTypes.WITCH, p, 0.6, 60, 0.5, 0.1);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.5F, 1F);
            }
            case BREAK -> {
                level.sendParticles(player, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BARS.defaultBlockState()),
                        true, p.x(), p.y() + 0.5, p.z(), 40, 0.3, 0.3, 0.3, 0.1);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.METAL_BREAK, SoundSource.BLOCKS, 4F, 0.9F);
            }
            case TELEPORT -> {
                particles(ParticleTypes.PORTAL, p, 1.2, 90, 0.4, 0.8);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 4F, 1F);
            }
            case WATER -> {
                particles(ParticleTypes.SPLASH, p, 0.4, 120, 0.6, 0.2);
                level.playSound(null, p.x(), p.y(), p.z(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 3F, 1F);
            }
            case PORTAL -> {
                particles(ParticleTypes.PORTAL, p, 0.5, 200, 0.6, 1.2);
                particles(ParticleTypes.REVERSE_PORTAL, p, 0.5, 80, 0.3, 0.1);
            }
        }
    }

    private boolean spin(String name, Spinning s) {
        Mob mob = actors.get(name);
        if (mob == null) return true;
        float k = Mth.clamp((tick - s.start()) / (float) s.duration(), 0F, 1F);
        float smooth = k * k * (3 - 2 * k);
        place(mob, new Vec(mob.getX(), mob.getY(), mob.getZ()), s.from() + s.degrees() * smooth, 0);
        return k >= 1F;
    }

    private boolean breathe(Breathing b) {
        Mob dragon = actors.get(b.actor());
        int t = tick - b.start();
        if (t > b.duration() + 40) return true;
        if (dragon != null && t <= b.duration()) {
            double yaw = Math.toRadians(dragon.getYRot());
            double x = dragon.getX() - Math.sin(yaw) * 5.6, y = dragon.getY() + 0.3, z = dragon.getZ() + Math.cos(yaw) * 5.6;
            Vec3 way = new Vec3(b.to().x() - x, b.to().y() - y, b.to().z() - z);
            double speed = way.length() / 20.0;
            Vec3 dir = way.normalize();
            for (int i = 0; i < 9; i++) {
                level.sendParticles(player, ParticleTypes.DRAGON_BREATH, true, x, y, z, 0,
                        dir.x + level.random.nextGaussian() * 0.09, dir.y + level.random.nextGaussian() * 0.06,
                        dir.z + level.random.nextGaussian() * 0.09, speed);
            }
        }
        // облако на земле держится ещё немного после выдоха
        if (t > 8) particles(ParticleTypes.DRAGON_BREATH, b.to(), 0.3, 14, 1.4, 0.01);
        return false;
    }

    /** Ближайший кристалл тянет луч к Дракону и лечит его, как в самой игре. */
    private void beams() {
        Mob dragon = actors.get("dragon");
        EndCrystal nearest = null;
        double best = 45 * 45;
        for (Entity prop : props.values()) {
            if (!(prop instanceof EndCrystal crystal)) continue;
            crystal.setBeamTarget(null);
            if (dragon != null && crystal.distanceToSqr(dragon) < best) {
                best = crystal.distanceToSqr(dragon);
                nearest = crystal;
            }
        }
        if (nearest != null && !(dragon instanceof DragonActor d && d.getMode() == Opening.DYING)) {
            nearest.setBeamTarget(new BlockPos(dragon.getX(), dragon.getY() - 1.5, dragon.getZ()));
        }
    }

    private void particles(SimpleParticleType type, Vec p, double up, int count, double spread, double speed) {
        level.sendParticles(player, type, true, p.x(), p.y() + up, p.z(), count, spread, spread, spread, speed);
    }

    private boolean soar(String name, Flight f) {
        Mob mob = actors.get(name);
        if (mob == null) return true;
        float k = Mth.clamp((tick - f.start()) / (float) f.duration(), 0F, 1F);
        float smooth = f.arc() > 0 ? k : k * k * (3 - 2 * k);
        Vec p = f.from().add(f.to().sub(f.from()).scale(smooth)).add(new Vec(0, f.arc() * Math.sin(Math.PI * k), 0));
        Vec way = f.to().sub(f.from());
        float yaw = Math.hypot(way.x(), way.z()) > 0.5 ? Stage.yawTo(f.from(), f.to()) : mob.getYRot();
        place(mob, p, yaw, 0);
        return k >= 1F;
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
