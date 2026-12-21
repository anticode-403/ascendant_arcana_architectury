package me.anticode.ascendant_arcana.entity;

import me.anticode.ascendant_arcana.init.AArcanaEntities;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WindshearEntity extends Projectile {
    private static final double HALF_WIDTH = 1.75;
    private static final double HALF_HEIGHT = 1.75;
    private static final double PUSH = 1.8;
    private static final float DAMAGE = 2.0F;
    private static final int LIFETIME = 10;

    private final Set<UUID> hit = new HashSet<>();

    public WindshearEntity(EntityType<? extends WindshearEntity> type, Level level) {
        super(type, level);
    }

    public WindshearEntity(LivingEntity owner) {
        this(AArcanaEntities.WINDSHEAR_ENTITY.get(), owner.level());

        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        Vec3 start = position();
        Vec3 velocity = getDeltaMovement();

        if (velocity.lengthSqr() < 1.0E-8) {
            if (!level().isClientSide) discard();
            return;
        }
        BlockHitResult block = level().clip(new ClipContext(start, start.add(velocity), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getLocation();
        Vec3 forward = velocity.normalize();
        Vec3 right = new Vec3(-forward.z, 0, forward.x).normalize();
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        Vec3 up = forward.cross(right);
        if (!level().isClientSide) sweep(start, end, right, up, forward);
        setPos(end);
        updateRotation();

        if (block.getType() == HitResult.Type.BLOCK) {
            if (!level().isClientSide) {
                onHitBlock(block);
                discard();
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }

        if (level().isClientSide) {
            for (int i = -5; i <= 5; i++) {
                double t = i / 5.0;
                Vec3 p = position().add(right.scale(t * HALF_WIDTH)).add(up.scale((random.nextDouble() - 0.5) * HALF_HEIGHT * 2)).subtract(forward.scale(0.45 * t * t));
                level().addParticle(ParticleTypes.SMALL_GUST, p.x, p.y, p.z, -forward.x * 0.04, -forward.y * 0.04, -forward.z * 0.04);
            }
            level().addParticle(ParticleTypes.CLOUD, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount >= LIFETIME) {
            discard();
        }
    }

    private void sweep(Vec3 start, Vec3 end, Vec3 right, Vec3 up, Vec3 forward) {
        Entity owner = getOwner();

        AABB area = new AABB(start, end).inflate(HALF_WIDTH + HALF_HEIGHT);

        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, area)) {
            if (!AArcanaEnchantmentHelper.notAllyToEntity(owner, target) || !super.canHitEntity(target) || hit.contains(target.getUUID()) || (owner != null && owner.isAlliedTo(target))) continue;

            AABB box = target.getBoundingBox();
            Vec3 offset = box.getCenter().subtract(start);

            double distance = offset.dot(forward);

            if (distance < -extent(box, forward) || distance > start.distanceTo(end) + extent(box, forward) || Math.abs(offset.dot(right)) > HALF_WIDTH + extent(box, right) || Math.abs(offset.dot(up)) > HALF_HEIGHT + extent(box, up)) continue;

            if (level().clip(new ClipContext(start, box.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;

            hit.add(target.getUUID());

            if (!target.hurt(damageSources().thrown(this, owner), DAMAGE)) continue;

            target.addEffect(new MobEffectInstance(AArcanaMobEffects.getHolder(AArcanaMobEffects.SUNDERED), 120, 0), owner);
            double strength = PUSH * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            target.push(forward.x * strength, (forward.y * 0.65 + 0.18) * strength, forward.z * strength);
            target.hurtMarked = true;
        }
    }

    private static double extent(AABB box, Vec3 axis) {
        return 0.5 * (Math.abs(axis.x) * (box.maxX - box.minX) + Math.abs(axis.y) * (box.maxY - box.minY) + Math.abs(axis.z) * (box.maxZ - box.minZ));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
