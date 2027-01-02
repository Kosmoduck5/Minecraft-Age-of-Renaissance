package com.kosmoduck.kosmoera.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** Дракон Края только для кат-сцен: без урона, боссбара и разрушений. */
public class DragonActor extends PathfinderMob {
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(DragonActor.class, EntityDataSerializers.INT);

    public DragonActor(EntityType<? extends DragonActor> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(MODE, 0);
    }

    /** Только на клиенте: с какого тика идёт текущий режим. */
    public int modeStart;

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key) && level.isClientSide) modeStart = tickCount;
    }

    public int getMode() {
        return this.entityData.get(MODE);
    }

    public void setMode(int mode) {
        this.entityData.set(MODE, mode);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }
}
