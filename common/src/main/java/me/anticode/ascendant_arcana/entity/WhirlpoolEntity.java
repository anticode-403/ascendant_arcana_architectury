package me.anticode.ascendant_arcana.entity;

import me.anticode.ascendant_arcana.init.AArcanaDamage;
import me.anticode.ascendant_arcana.init.AArcanaEntities;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WhirlpoolEntity extends OwnedEntity {
    public final static EntityDataAccessor<Integer> maxLife = SynchedEntityData.defineId(WhirlpoolEntity.class, EntityDataSerializers.INT);
    public final static EntityDataAccessor<Integer> life = SynchedEntityData.defineId(WhirlpoolEntity.class, EntityDataSerializers.INT);
    private int clientAnimationTime = -1;

    public WhirlpoolEntity(EntityType<? extends WhirlpoolEntity> entityType, Level level) {
        super(entityType, level);
        if (!level.isClientSide()) {
            entityData.set(maxLife, 30);
            entityData.set(life, 30);
        }
        this.noPhysics = true;
        this.noCulling = true;
    }

    public WhirlpoolEntity(Level level, @Nullable Entity owner, int singularityLevel) {
        super(AArcanaEntities.WHIRLPOOL_ENTITY.get(), level);
        entityData.set(maxLife, 30 * singularityLevel);
        entityData.set(life, 30 * singularityLevel);
        this.noPhysics = true;
        this.noCulling = true;
        if (owner != null) setOwner(owner);
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            if (entityData.get(maxLife) <= 0) return;

            if (clientAnimationTime < 0) {
                clientAnimationTime = Math.max(0, entityData.get(maxLife) - entityData.get(life));
            }

            clientAnimationTime++;
            return;
        }
        if (entityData.get(life).equals(entityData.get(maxLife))) {
            level().playSound(null, getX(), getY(), getZ(), AArcanaSoundEvents.WHIRLPOOL_SUMMON.get(), getSoundSource(), 2F, 1F);
            level().playSound(null, getX(), getY(), getZ(), AArcanaSoundEvents.WHIRLPOOL_IDLE.get(), getSoundSource(), 2F, 1F);
        } else if (getCyclicalLife() == 19) {
            level().playSound(null, getX(), getY(), getZ(), AArcanaSoundEvents.WHIRLPOOL_PULLS.get(), getSoundSource(), 2F, 1F);
        } else if (getCyclicalLife() == 15) {
            level().getEntities(getOwner(), AABB.unitCubeFromLowerCorner(position().subtract(0.5F, 0.5F, 0.5F)).inflate(5F), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(this::notOwnerAlly)).forEach(entity -> {
                LivingEntity livingEntity = (LivingEntity) entity;
                Vec3 offset = livingEntity.position().vectorTo(position());
                double knockbackStrength = Math.max(position().distanceTo(livingEntity.position()) / 5F, 0);
                Vec3 knockbackVector = offset.normalize();
                livingEntity.knockback(knockbackStrength, -knockbackVector.x, -knockbackVector.z);
                livingEntity.hurtMarked = true;
            });
        } else if (entityData.get(life) == 0) {
            discard();
        }
        if (entityData.get(life) % 5 == 0) {
            level().getEntities(getOwner(), AABB.unitCubeFromLowerCorner(position().subtract(0.5F, 0.5F, 0.5F)).inflate(0.05F), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(this::notOwnerAlly)).forEach(entity -> {
                LivingEntity livingEntity = (LivingEntity) entity;
                livingEntity.addEffect(new MobEffectInstance(AArcanaMobEffects.getHolder(AArcanaMobEffects.HOBBLED), 40, 2, false, false, true));
                livingEntity.hurt(AArcanaDamage.source(livingEntity.level(), AArcanaDamage.WHIRLPOOL), 1F);
            });
        }
        if (entityData.get(life) % 30 == 0) {
            level().playSound(null, this, AArcanaSoundEvents.WHIRLPOOL_IDLE.get(), getSoundSource(), 1.0F, 3.0F);
        }
        entityData.set(life, entityData.get(life) - 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(maxLife, 0);
        builder.define(life, 0);
    }

    public float getAnimationTime(float partialTick) {
        if (clientAnimationTime < 0) {
            return Math.max(0, entityData.get(maxLife) - entityData.get(life));
        }

        return Math.max(0F, clientAnimationTime - 1F + partialTick);
    }

    public int getCyclicalLife() {
        return entityData.get(life) % 30;
    }
}
