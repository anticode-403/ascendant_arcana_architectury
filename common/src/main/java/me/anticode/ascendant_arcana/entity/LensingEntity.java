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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class LensingEntity extends AbstractArrow {
    private static final float RANGE = 24F;
    private static final float DAMAGE = 0.75F;
    private static final float MAX_DAMAGE_MULTIPLIER = 4F;
    private static final int DAMAGE_BUILDUP_TIME = 40;
    private static final int DAMAGE_DECAY_TIME = 20;
    private static final int DAMAGE_INTERVAL = 5;
    private static final float CHARGE_MULTIPLIER = 1.5F;
    private static final float ORIGIN_OFFSET = 0.3F;
    private static final int MAX_BEAM_DURATION = 120;
    private static final float DRIFT_SPEED = 0.12F;
    private static final float DRIFT_TURN = 35F;
    private static final float DRIFT_BOUNDARY_START = 0.75F;
    private static final float DRIFT_BOUNDARY_TURN = 40F;
    private static final float DRIFT_RETURN_START = 0.75F;
    private static final float DRIFT_RETURN_END = 0.35F;
    private static final float DRIFT_RETURN_TURN = 10F;
    private static final int DRIFT_SUBSTEPS = 4;

    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DIRECTION = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> DRIFT_START = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> INACCURACY = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DAMAGE_BUILDUP = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BASE_BEAM_DAMAGE = SynchedEntityData.defineId(LensingEntity.class, EntityDataSerializers.FLOAT);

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
        super(AArcanaEntities.LENSING_ENTITY.get(), owner, level, new ItemStack(Items.AMETHYST_SHARD), weapon);

        this.weapon = weapon;
        hand = owner.getUsedItemHand();
        useId = ((CrossbowUserAccess) owner).ascendant_arcana$getCrossbowUseId();

        setBaseDamage(DAMAGE);
        pickup = Pickup.DISALLOWED;
        noCulling = true;
    }

    @Override
    protected @NotNull ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected boolean tryPickup(Player player) {
        return false;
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
        builder.define(DRIFT_START, -1L);
        builder.define(INACCURACY, 0F);
        builder.define(DAMAGE_BUILDUP, 0F);
        builder.define(BASE_BEAM_DAMAGE, DAMAGE);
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
        super.shoot(x, y, z, velocity, 0F);

        if (getOwner() instanceof LivingEntity owner) {
            setRelativeDirection(new Vec3(x, y, z), owner.getViewXRot(1F), owner.getViewYRot(1F));
        }

        setDriftInaccuracy(inaccuracy);
        entityData.set(DRIFT_START, level().getGameTime());
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void shootFromRotation(Entity entity, float pitch, float yaw, float roll, float velocity, float inaccuracy) {
        float x = -Mth.sin(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);
        float y = -Mth.sin((pitch + roll) * Mth.DEG_TO_RAD);
        float z = Mth.cos(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD);

        shoot(x, y, z, velocity, inaccuracy);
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

    private void updateDamageBuildup(boolean hitting) {
        float buildup = getDamageBuildup();

        buildup += hitting ? 1F / DAMAGE_BUILDUP_TIME : -1F / DAMAGE_DECAY_TIME;

        entityData.set(DAMAGE_BUILDUP, Mth.clamp(buildup, 0F, 1F));
        entityData.set(BASE_BEAM_DAMAGE, (float) getBaseDamage());
    }

    public float getDamageBuildup() {
        return entityData.get(DAMAGE_BUILDUP);
    }

    public float getBeamDamage() {
        return entityData.get(BASE_BEAM_DAMAGE) * Mth.lerp(getDamageBuildup(), 1F, MAX_DAMAGE_MULTIPLIER);
    }

    public void setDriftInaccuracy(float inaccuracy) {
        entityData.set(INACCURACY, Mth.clamp(inaccuracy, 0F, 89F));
    }

    private Vec3 getDriftDirection(Vec3 direction, float tickDelta) {
        float inaccuracy = entityData.get(INACCURACY);
        long start = entityData.get(DRIFT_START);

        if (inaccuracy <= 0F || start < 0L) return direction;

        double cone = inaccuracy * Mth.DEG_TO_RAD;
        if (cone < 0.00001D) return direction;

        double speed = cone * DRIFT_SPEED;
        double time = Mth.clamp(level().getGameTime() - start - 1D + tickDelta, 0D, MAX_BEAM_DURATION);

        long seed = getUUID().getMostSignificantBits() ^ getUUID().getLeastSignificantBits();
        RandomSource random = RandomSource.create(seed);

        Vec3 axis = Math.abs(direction.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = axis.cross(direction).normalize();
        Vec3 up = direction.cross(right).normalize();

        double heading = random.nextDouble() * Math.PI * 2;

        Vec3 point = direction;
        Vec3 tangent = right.scale(Math.cos(heading)).add(up.scale(Math.sin(heading)));

        double stepDistance = speed / DRIFT_SUBSTEPS;

        boolean returning = false;
        for (int i = 0; i < time; i++) {
            double turn = (random.nextDouble() * 2D - 1D) * DRIFT_TURN * Mth.DEG_TO_RAD / DRIFT_SUBSTEPS;

            for (int j = 0; j < DRIFT_SUBSTEPS; j++) {
                double progress = Mth.clamp((time - i) * DRIFT_SUBSTEPS - j, 0D, 1D);
                if (progress <= 0D) break;

                tangent = tangent.scale(Math.cos(turn)).add(point.cross(tangent).scale(Math.sin(turn))).normalize();

                DriftState state = advanceDrift(point, tangent, direction, cone, stepDistance, progress, returning);

                point = state.point();
                tangent = state.tangent();
                returning = state.returning();
            }
        }

        return point;
    }

    private static DriftState advanceDrift(Vec3 point, Vec3 tangent, Vec3 center, double cone, double distance, double progress, boolean returning) {
        double dot = Mth.clamp(point.dot(center), -1D, 1D);
        double radialDistance = Math.acos(dot);
        double radius = radialDistance / cone;

        if (returning) {
            if (radius <= DRIFT_RETURN_END) returning = false;
        } else if (radius >= DRIFT_RETURN_START) {
            returning = true;
        }

        Vec3 inward = center.subtract(point.scale(dot));
        double inwardLength = inward.length();

        if (inwardLength > 0.0000000001D) {
            inward = inward.scale(1D / inwardLength);

            Vec3 side = point.cross(inward).normalize();

            double heading = Math.atan2(tangent.dot(side), tangent.dot(inward));
            double strength = Mth.clamp((radialDistance / cone - DRIFT_BOUNDARY_START) / (1D - DRIFT_BOUNDARY_START), 0D, 1D);
            strength = strength * strength * (3D - 2D * strength);

            double preferredHeading = Math.PI * (0.5D - strength / 6D);
            double targetHeading = returning ? 0D : Mth.clamp(heading, -preferredHeading, preferredHeading);
            double turn = DRIFT_BOUNDARY_TURN * strength;

            if (returning) turn = Math.max(turn, DRIFT_RETURN_TURN);

            turn *= Mth.DEG_TO_RAD / DRIFT_SUBSTEPS;

            heading += Mth.clamp(targetHeading - heading, -turn, turn);

            double limit = (Math.cos(cone) - dot * Math.cos(distance)) / (inwardLength * Math.sin(distance));
            double safeHeading = Math.acos(Mth.clamp(limit, -1D, 1D));

            heading = Mth.clamp(heading, -safeHeading, safeHeading);

            tangent = inward.scale(Math.cos(heading)).add(side.scale(Math.sin(heading))).normalize();
        }

        distance *= progress;

        Vec3 next = point.scale(Math.cos(distance)).add(tangent.scale(Math.sin(distance))).normalize();
        tangent = tangent.scale(Math.cos(distance)).subtract(point.scale(Math.sin(distance))).normalize();

        return new DriftState(next, tangent, returning);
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
        updateDamageBuildup(hit != null);

        if (hit != null) {
            end = hit.getLocation();

            if (ticks % DAMAGE_INTERVAL == 0) {
                hit.getEntity().hurt(AArcanaDamage.source(level(), AArcanaDamage.LENSING, this, owner), getBeamDamage());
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
        return getBeamDirection(owner, 1F);
    }

    public Vec3 getBeamDirection(LivingEntity owner, float tickDelta) {
        Vector3f relativeDirection = entityData.get(DIRECTION);
        Vec3 direction = getDriftDirection(new Vec3(relativeDirection.x, relativeDirection.y, relativeDirection.z).normalize(), tickDelta);

        float pitch = owner.getViewXRot(tickDelta);
        float yaw = owner.getViewYRot(tickDelta);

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

    private record DriftState(Vec3 point, Vec3 tangent, boolean returning) {}
}
