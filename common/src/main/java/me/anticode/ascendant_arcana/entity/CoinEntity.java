package me.anticode.ascendant_arcana.entity;

import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

import java.util.Collections;
import java.util.List;

public class CoinEntity extends Projectile {
    private static final int CROSSHAIR_TICKS = 30;
    private static final int MAX_LIFETIME = 1000;

    private static final double GRAVITY = 0.02;
    private static final double CROSSHAIR_DISTANCE = 8.0;
    private static final double SPAWN_DISTANCE = 0.5;
    private static final double SPAWN_Y_OFFSET = -0.4;

    private static final EntityDataAccessor<Integer> CHAIN_COUNT = SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHAIN_LENGTH = SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> COIN_RANGE = SynchedEntityData.defineId(CoinEntity.class, EntityDataSerializers.FLOAT);

    public CoinEntity(EntityType<? extends CoinEntity> type, Level level) {
        super(type, level);
    }

    public void launch(ServerPlayer player, int count, int length) {
        setOwner(player);

        getEntityData().set(CHAIN_COUNT, count);
        getEntityData().set(CHAIN_LENGTH, length);

        Vec3 look = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        Vec3 movement = player.getKnownMovement();

        Vec3 origin = eye.add(look.scale(SPAWN_DISTANCE)).add(0, SPAWN_Y_OFFSET, 0);

        Vec3 target = eye.add(look.scale(CROSSHAIR_DISTANCE));

        Vec3 velocity = target.subtract(origin).scale(1.0 / CROSSHAIR_TICKS).add(0, GRAVITY * (CROSSHAIR_TICKS - 1) / 2.0, 0).add(movement);

        setPos(origin.x, origin.y - getBbHeight() / 2.0, origin.z);
        setDeltaMovement(velocity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CHAIN_COUNT, 2);
        builder.define(CHAIN_LENGTH, 1);
        builder.define(COIN_RANGE, 8F);
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 velocity = getDeltaMovement();

        if (!level().isClientSide()) {
            if (tickCount >= MAX_LIFETIME) {
                discard();
                return;
            }

            HitResult hitResult = findCollision(velocity);

            if (hitResult.getType() != HitResult.Type.MISS) {
                onHit(hitResult);
                return;
            }
        }

        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);

        setDeltaMovement(velocity.add(0, -GRAVITY, 0));
    }

    private HitResult findCollision(Vec3 velocity) {
        Vec3 start = getBoundingBox().getCenter();
        Vec3 end = start.add(velocity);

        BlockHitResult blockHit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));

        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level(), this, start, end, getBoundingBox().expandTowards(velocity).inflate(1.0), this::canHitEntity);

        return entityHit != null ? entityHit : blockHit;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && super.canHitEntity(entity);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof AbstractArrow arrow) {
            onShot(arrow);
        }

        discard();
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return isAlive();
    }

    @Override
    public float getPickRadius() {
        return 0.1F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved()) return false;

        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            if (!level().isClientSide()) {
                onShot(arrow);
                discard();
            }

            return true;
        }

        return false;
    }

    protected void onShot(AbstractArrow arrow) {
        if (!level().isClientSide()){
            ServerLevel serverLevel = (ServerLevel) level();
            List<Entity> potentialTargets = level().getEntities(getOwner(), AABB.unitCubeFromLowerCorner(position().subtract(0.5F, 0.5F, 0.5F)).inflate(getEntityData().get(COIN_RANGE)), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(entity -> AArcanaEnchantmentHelper.notAllyToEntity(getOwner(), entity)));
            if (!potentialTargets.isEmpty()) {
                Collections.shuffle(potentialTargets);
                List<Entity> targets = getEntityData().get(CHAIN_COUNT) > potentialTargets.size() ? potentialTargets.subList(0, potentialTargets.size()) : potentialTargets.subList(0, getEntityData().get(CHAIN_COUNT));
                for (Entity target : targets) {
                    AArcanaEnchantmentHelper.joltTargets((LivingEntity) target, (LivingEntity) getOwner(), this, getEntityData().get(CHAIN_LENGTH));
                }
            }
            arrow.setDeltaMovement(0, -3, 0);
        }
        discard();
    }
}