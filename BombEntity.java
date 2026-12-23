package com.b2;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;

public class BombEntity extends Entity {
    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        setDeltaMovement(getDeltaMovement().multiply(0.99, 0.99, 0.99).add(0, -0.05, 0));
        move(MoverType.SELF, getDeltaMovement());
        if (onGround() || horizontalCollision || verticalCollision || isInWater()) {
            Nuke.detonate(server, position());
            discard();
        } else if (getY() < level().getMinBuildHeight()) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
