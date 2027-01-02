package com.kosmoduck.kosmoera.entity;

import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.Gesture;
import com.kosmoduck.kosmoera.story.HeroType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Тренировочный бой: ударь героя — и он ответит. Бой идёт до половины здоровья игрока
 * или пока не кончится стойкость героя; никто не умирает и ничего не теряет.
 */
@Mod.EventBusSubscriber(modid = KosmoEra.MOD_ID)
public final class HeroSpar {
    private final HeroEntity hero;
    private final UUID foe;
    private final float max;
    private float stamina;
    private int cooldown = 30;
    private int swing;
    private boolean shooting;
    private boolean heroWon;

    private HeroSpar(HeroEntity hero, ServerPlayer player) {
        this.hero = hero;
        this.foe = player.getUUID();
        this.max = hero.getHero() == HeroType.ARI ? 60F : 40F;
        this.stamina = max;
    }

    static HeroSpar start(HeroEntity hero, ServerPlayer player) {
        HeroSpar spar = new HeroSpar(hero, player);
        spar.say(player, "spar.kosmoera.start");
        hero.setGesture(Gesture.WAVE, 25);
        return spar;
    }

    boolean with(ServerPlayer player) {
        return player.getUUID().equals(foe);
    }

    /** @return true, когда бой окончен */
    boolean struck(ServerPlayer player, float amount) {
        stamina -= amount;
        hero.level.broadcastEntityEvent(hero, (byte) 2);
        hero.knockback(0.35, player.getX() - hero.getX(), player.getZ() - hero.getZ());
        sound(SoundEvents.PLAYER_ATTACK_STRONG, 1F);
        if (stamina <= 0) {
            say(player, "spar.kosmoera.lose");
            hero.setGesture(Gesture.CHEER, 40);
            finish(player);
            return true;
        }
        bars(player);
        return false;
    }

    private void bars(ServerPlayer player) {
        int full = (int) Math.ceil(stamina / max * 10);
        player.displayClientMessage(Component.translatable(hero.getHero().nameKey())
                .withStyle(s -> s.withColor(hero.getHero().color))
                .append(Component.literal("  " + "\u25A0".repeat(full)).withStyle(ChatFormatting.RED))
                .append(Component.literal("\u25A1".repeat(10 - full)).withStyle(ChatFormatting.DARK_GRAY)), true);
    }

    private void say(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.literal("<").append(Component.translatable(hero.getHero().nameKey())
                .withStyle(s -> s.withColor(hero.getHero().color))).append("> ").append(Component.translatable(key)));
        sound(new SoundEvent(new ResourceLocation(hero.getHero().voice)), hero.getHero().pitch);
    }

    private void sound(SoundEvent sound, float pitch) {
        hero.level.playSound(null, hero.getX(), hero.getY(), hero.getZ(), sound, SoundSource.NEUTRAL, 1F, pitch);
    }

    private void finish(ServerPlayer player) {
        hero.getNavigation().stop();
        hero.stopUsingItem();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
    }

    /** @return true, когда бой окончен */
    boolean tick() {
        if (!(hero.level.getPlayerByUUID(foe) instanceof ServerPlayer player) || !player.isAlive()
                || player.isSpectator() || hero.distanceToSqr(player) > 30 * 30) {
            hero.getNavigation().stop();
            hero.stopUsingItem();
            return true;
        }
        if (heroWon) {
            say(player, "spar.kosmoera.win");
            hero.setGesture(Gesture.CHEER, 40);
            finish(player);
            return true;
        }
        hero.getLookControl().setLookAt(player, 30F, 30F);
        double distance = hero.distanceTo(player);
        HeroType type = hero.getHero();
        boolean archer = type == HeroType.ALEX || type == HeroType.NOOR;
        if (cooldown > 0) cooldown--;

        if (swing > 0) {
            face(player);
            if (--swing == 0) {
                if (shooting) shoot(player);
                else if (distance < 3.6 && player.hurt(DamageSource.mobAttack(hero), type == HeroType.ARI ? 9F : 7F)) {
                    player.knockback(0.5, hero.getX() - player.getX(), hero.getZ() - player.getZ());
                    player.hurtMarked = true;
                }
                hero.stopUsingItem();
                cooldown = 16 + hero.getRandom().nextInt(14);
            }
        } else if (archer && distance > 6) {
            hero.getNavigation().stop();
            face(player);
            if (cooldown == 0) {
                shooting = true;
                swing = 22;
                hero.setGesture(Gesture.AIM_BOW, 26);
                hero.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        } else if (distance > 2.7) {
            if (hero.tickCount % 5 == 0) hero.getNavigation().moveTo(player, type == HeroType.ARI ? 1.05 : 1.3);
        } else {
            hero.getNavigation().stop();
            face(player);
            if (cooldown == 0) {
                shooting = false;
                swing = 8;
                hero.setGesture(Gesture.STRIKE, 15);
            }
        }
        return false;
    }

    private void face(ServerPlayer player) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(player.getX() - hero.getX()), player.getZ() - hero.getZ()));
        hero.setYRot(yaw);
        hero.setYBodyRot(yaw);
        hero.setYHeadRot(yaw);
    }

    private void shoot(ServerPlayer player) {
        Arrow arrow = new Arrow(hero.level, hero);
        arrow.setBaseDamage(2.0);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        double dx = player.getX() - hero.getX(), dz = player.getZ() - hero.getZ();
        double dy = player.getY(0.33) - arrow.getY() + Math.sqrt(dx * dx + dz * dz) * 0.2;
        arrow.shoot(dx, dy, dz, 1.6F, 5F);
        hero.level.addFreshEntity(arrow);
        sound(SoundEvents.ARROW_SHOOT, 1F);
    }

    /** Тренировочный удар никогда не опускает здоровье ниже половины. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof HeroEntity hero) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        float floor = player.getMaxHealth() / 2;
        float room = Math.max(0F, player.getHealth() - floor);
        if (event.getAmount() >= room) {
            event.setAmount(room);
            if (hero.spar() != null) hero.spar().heroWon = true;
        }
    }
}
