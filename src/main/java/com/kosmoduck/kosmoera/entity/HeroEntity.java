package com.kosmoduck.kosmoera.entity;

import com.kosmoduck.kosmoera.cutscene.CutsceneSession;
import com.kosmoduck.kosmoera.dialogue.DialogueManager;
import com.kosmoduck.kosmoera.story.Gesture;
import com.kosmoduck.kosmoera.story.HeroType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;
import java.util.UUID;

/** Герой-ветеран: собеседник в мире и актёр в кат-сценах. */
public class HeroEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> HERO =
            SynchedEntityData.defineId(HeroEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GESTURE =
            SynchedEntityData.defineId(HeroEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(HeroEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private int gestureTicks;
    private int gestureSerial;
    /** Только на клиенте: когда начался жест и какой был до него (для плавных переходов). */
    public Gesture previousGesture = Gesture.NONE;
    private Gesture shownGesture = Gesture.NONE;
    public int gestureStart = -100;
    public int previousStart = -100;

    public HeroEntity(EntityType<? extends HeroEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HERO, 0);
        this.entityData.define(GESTURE, 0);
        this.entityData.define(OWNER, Optional.empty());
    }

    /** Дублёр игрока в кат-сцене: его скин берётся у самого игрока. */
    public void setOwner(UUID owner) {
        this.entityData.set(OWNER, Optional.of(owner));
    }

    public UUID getOwner() {
        return this.entityData.get(OWNER).orElse(null);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    public HeroType getHero() {
        return HeroType.byIndex(this.entityData.get(HERO));
    }

    public void setHero(HeroType hero) {
        this.entityData.set(HERO, hero.ordinal());
        setCustomName(Component.translatable(hero.nameKey()).withStyle(s -> s.withColor(hero.color)));
        setCustomNameVisible(true);
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(hero.item));
        if (item != null) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
            setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    public Gesture getGesture() {
        int i = this.entityData.get(GESTURE) & 0xFF;
        return i >= 0 && i < Gesture.values().length ? Gesture.values()[i] : Gesture.NONE;
    }

    public void setGesture(Gesture gesture, int ticks) {
        // счётчик нужен, чтобы тот же жест подряд запускал анимацию заново
        this.entityData.set(GESTURE, gesture.ordinal() | (++gestureSerial & 0xFFFF) << 8);
        this.gestureTicks = ticks;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GESTURE.equals(key) && this.level.isClientSide) {
            previousGesture = shownGesture;
            previousStart = gestureStart;
            shownGesture = getGesture();
            gestureStart = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level.isClientSide && gestureTicks > 0 && --gestureTicks == 0) {
            this.entityData.set(GESTURE, Gesture.NONE.ordinal());
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTags().contains(CutsceneSession.ACTOR_TAG)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DialogueManager.start(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(this.level.isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.isBypassInvul() && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Hero", getHero().id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (HeroType type : HeroType.values()) {
            if (type.id().equals(tag.getString("Hero"))) this.entityData.set(HERO, type.ordinal());
        }
    }
}
