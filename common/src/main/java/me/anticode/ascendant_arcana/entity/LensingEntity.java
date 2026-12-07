package me.anticode.ascendant_arcana.entity;

import me.anticode.ascendant_arcana.init.AArcanaDamage;
import me.anticode.ascendant_arcana.init.AArcanaEntities;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import net.minecraft.core.component.DataComponents;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class LensingEntity extends AbstractArrow {
    private static final float RANGE = 24F;
    private static final float DAMAGE = 1.5F;
    private static final int DAMAGE_INTERVAL = 5;
    private static final float CHARGE_MULTIPLIER = 1.5F;
    private static final float ORIGIN_OFFSET = 0.3F;
    private static final int MAX_BEAM_DURATION = 120;

    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DIRECTION = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.VECTOR3);

    private ChargedProjectiles chargeAmmo;
    private float chargeVelocity;
    private float chargeInaccuracy;
    private ItemStack weapon = ItemStack.EMPTY;
    private InteractionHand hand;
    private int useId;
    private int chargeDuration;
    private int age;

    public LensingEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
        noCulling = true;
        pickup = Pickup.DISALLOWED;
    }

    public LensingEntity(LivingEntity owner, Level level, ItemStack weapon) {
        super(AArcanaEntities.LENSING_ENTITY.get(), owner, level, ItemStack.EMPTY, weapon);

        this.weapon = weapon;
        hand = owner.getUsedItemHand();
        useId = ((CrossbowUserAccess) owner).ascendant_arcana$getCrossbowUseId();

        setBaseDamage(DAMAGE);
        pickup = Pickup.DISALLOWED;
        noCulling = true;
    }

    public static LensingEntity beginCharge(LivingEntity owner, Level level, ItemStack weapon, float velocity, float inaccuracy) {
        LensingEntity entity = new LensingEntity(owner, level, weapon);
        entity.chargeAmmo = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        entity.chargeVelocity = velocity;
        entity.chargeInaccuracy = inaccuracy;
        entity.chargeDuration = Mth.floor(CrossbowItem.getChargeDuration(weapon, owner) * CHARGE_MULTIPLIER);
        entity.entityData.set(CHARGE, 0F);
        entity.setPos(getBeamOrigin(owner, 1F));

        return entity;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGE, 1F);
        builder.define(LENGTH, 0F);
        builder.define(DIRECTION, new Vector3f(0, 0, 1));
    }

    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull SoundSource getSoundSource() {
        if (getOwner() != null) return getOwner().getSoundSource();
        else return super.getSoundSource();
    }

    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        super.shoot(x, y, z, velocity, inaccuracy);

        if (getOwner() instanceof LivingEntity owner) {
            setRelativeDirection(getDeltaMovement(), owner.getViewXRot(1F), owner.getViewYRot(1F));
        }

        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void shootFromRotation(Entity entity, float pitch, float yaw, float roll, float velocity, float inaccuracy) {
        float x = -Mth.sin(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);
        float y = -Mth.sin((pitch + roll) * Mth.DEG_TO_RAD);
        float z = Mth.cos(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);

        super.shoot(x, y, z, velocity, inaccuracy);

        setRelativeDirection(getDeltaMovement(), entity.getXRot(), entity.getYRot());
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void tick() {
        baseTick();
        setDeltaMovement(Vec3.ZERO);

        if (isRemoved() || level().isClientSide()) return;

        if (!(getOwner() instanceof LivingEntity owner) || !isChannelValid(owner)) {
            playStopSound();
            discard();
            return;
        }

        setPos(getBeamOrigin(owner, 1F));
        setCritArrow(false);

        if (chargeAmmo != null) {
            tickCharging(owner);
            return;
        }

        if (age >= MAX_BEAM_DURATION) {
            owner.stopUsingItem();
            playStopSound();
            discard();
            return;
        }

        tickBeam(owner, age++);
    }

    private boolean isChannelValid(LivingEntity owner) {
        if (!owner.isAlive() || owner.isRemoved() || owner.level() != level()) return false;
        if (useId == 0 || ((CrossbowUserAccess) owner).ascendant_arcana$getCrossbowUseId() != useId) return false;
        if (!owner.isUsingItem() || owner.getUsedItemHand() != hand) return false;

        if (weapon.isEmpty() || owner.getItemInHand(hand) != weapon || owner.getUseItem() != weapon) {
            owner.stopUsingItem();
            return false;
        }

        return true;
    }

    private void tickBeam(LivingEntity owner, int ticks) {
        Vec3 start = position();
        Vec3 end = start.add(getBeamDirection(owner).scale(RANGE));

        end = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, start, end, new AABB(start, end).inflate(1), entity -> entity != owner && entity.isAlive() && entity.isPickable() && !entity.isSpectator());

        if (hit != null) {
            end = hit.getLocation();

            if (ticks % DAMAGE_INTERVAL == 0) {
                hit.getEntity().hurt(AArcanaDamage.source(level(), AArcanaDamage.LENSING, this, getOwner()), (float) getBaseDamage());
            }
        }

        entityData.set(LENGTH, (float) start.distanceTo(end));

        if (ticks > 0 && ticks % 20 == 0) {
            EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            weapon.hurtAndBreak(1, owner, slot);

            if (weapon.isEmpty()) owner.stopUsingItem();
        }
    }

    private void tickCharging(LivingEntity owner) {
        if (weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY) != chargeAmmo) {
            owner.stopUsingItem();
            playStopSound();
            discard();
            return;
        }

        if (++age < chargeDuration) {
            entityData.set(CHARGE, (float) age / chargeDuration);
            return;
        }

        discard();

        if (weapon.getItem() instanceof CrossbowItem crossbow) {
            crossbow.performShooting(level(), owner, hand, weapon, chargeVelocity, chargeInaccuracy, null);
        }
    }

    private void playStopSound() {
        if (age < chargeDuration) playCancelSound();
        else playBeamConclusion();
    }

    private void playBeamConclusion() {
        if (getOwner() != null) level().playSound(null, getOwner(), AArcanaSoundEvents.LENSING_STOP.get(), getSoundSource(), 0.25F, 0.75F);
        else level().playSound(null, getX(), getY(), getZ(), AArcanaSoundEvents.LENSING_STOP.get(), getSoundSource(), 0.25F, 0.75F);
    }

    private void playCancelSound() {
        if (getOwner() != null) level().playSound(null, getOwner(), AArcanaSoundEvents.LENSING_COOLDOWN.get(), getSoundSource(), 1F, 1.25F);
        else level().playSound(null, getX(), getY(), getZ(), AArcanaSoundEvents.LENSING_COOLDOWN.get(), getSoundSource(), 1F, 1.25F);
    }

    private void setRelativeDirection(Vec3 direction, float pitch, float yaw) {
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 right = Vec3.directionFromRotation(0F, yaw - 90F);
        Vec3 up = forward.cross(right).normalize();

        direction = direction.normalize();

        entityData.set(DIRECTION, new Vector3f((float) direction.dot(right), (float) direction.dot(up), (float) direction.dot(forward)));
    }

    public static Vec3 getBeamOrigin(LivingEntity owner, float tickDelta) {
        return owner.getEyePosition(tickDelta).add(0, -ORIGIN_OFFSET, 0);
    }

    public Vec3 getBeamDirection(LivingEntity owner) {
        return getBeamDirection(owner, owner.getXRot(), owner.getYRot());
    }

    public Vec3 getBeamDirection(LivingEntity owner, float tickDelta) {
        return getBeamDirection(owner, owner.getViewXRot(tickDelta), owner.getViewYRot(tickDelta));
    }

    private Vec3 getBeamDirection(LivingEntity owner, float pitch, float yaw) {
        Vector3f direction = entityData.get(DIRECTION);

        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 right = Vec3.directionFromRotation(0F, yaw - 90F);
        Vec3 up = forward.cross(right).normalize();

        return right.scale(direction.x).add(up.scale(direction.y)).add(forward.scale(direction.z)).normalize();
    }

    public float getChargeProgress() {
        return entityData.get(CHARGE);
    }

    public float getBeamLength() {
        return entityData.get(LENGTH);
    }

    public boolean isFiring() {
        return getChargeProgress() >= 1F;
    }
}
