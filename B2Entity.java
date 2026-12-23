package com.b2;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class B2Entity extends Entity {
    float speed;              // blocks per tick, changed by W and S
    private int cooldown;
    private Vec3 last, velocity = Vec3.ZERO;

    public B2Entity(EntityType<? extends B2Entity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) cooldown--;
        if (last != null) velocity = position().subtract(last);
        last = position();
        if (!isControlledByLocalInstance()) return;
        if (getControllingPassenger() instanceof Player p) {
            speed = Math.max(0f, Math.min(1.6f, speed + p.zza * 0.02f));
            setRot(p.getYRot(), Math.max(-35f, Math.min(35f, p.getXRot())));
            setDeltaMovement(Vec3.directionFromRotation(getXRot(), getYRot()).scale(speed));
            move(MoverType.SELF, getDeltaMovement());
        } else {
            speed = 0;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    void drop() {
        if (cooldown > 0) return;
        cooldown = 200;
        BombEntity bomb = new BombEntity(B2Mod.BOMB, level());
        bomb.moveTo(getX(), getY() - 2, getZ(), getYRot(), 0);
        // carry on forwards at the plane's speed
        bomb.setDeltaMovement(velocity.scale(0.8));
        level().addFreshEntity(bomb);
        if (getControllingPassenger() instanceof Player p) {
            p.displayClientMessage(Component.literal("Bomb away!"), true);
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player p && p.isCreative()) discard();
        return true;
    }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(14); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
