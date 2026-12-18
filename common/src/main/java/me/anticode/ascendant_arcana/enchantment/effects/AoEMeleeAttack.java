package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.enchantment.values.ChargeBasedValue;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record AoEMeleeAttack(ChargeBasedValue charge, LevelBasedValue baseRange, LevelBasedValue rangeScaling, LevelBasedValue baseDamage, LevelBasedValue baseKnockback, LevelBasedValue horizontalSpread, LevelBasedValue verticalSpread, LevelBasedValue baseWidth, LevelBasedValue baseHeight) implements EnchantmentEntityEffect {
    public static final MapCodec<AoEMeleeAttack> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ChargeBasedValue.CODEC.fieldOf("charge").forGetter(AoEMeleeAttack::charge), LevelBasedValue.CODEC.optionalFieldOf("base_range", LevelBasedValue.constant(2.5F)).forGetter(AoEMeleeAttack::baseRange), LevelBasedValue.CODEC.optionalFieldOf("range_scaling", LevelBasedValue.constant(1.25F)).forGetter(AoEMeleeAttack::rangeScaling), LevelBasedValue.CODEC.optionalFieldOf("base_damage_scalar", LevelBasedValue.constant(1F)).forGetter(AoEMeleeAttack::baseDamage), LevelBasedValue.CODEC.optionalFieldOf("base_knockback", LevelBasedValue.constant(0.35F)).forGetter(AoEMeleeAttack::baseKnockback), LevelBasedValue.CODEC.optionalFieldOf("horizontal_spread", LevelBasedValue.constant(45F)).forGetter(AoEMeleeAttack::horizontalSpread), LevelBasedValue.CODEC.optionalFieldOf("vertical_spread", LevelBasedValue.constant(18F)).forGetter(AoEMeleeAttack::verticalSpread), LevelBasedValue.CODEC.optionalFieldOf("base_width", LevelBasedValue.constant(0.35F)).forGetter(AoEMeleeAttack::baseWidth), LevelBasedValue.CODEC.optionalFieldOf("base_height", LevelBasedValue.constant(0.55F)).forGetter(AoEMeleeAttack::baseHeight)).apply(instance, AoEMeleeAttack::new));

    private static final double[] HITBOX_SAMPLES = {0.05, 0.5, 0.95};

    private static final ThreadLocal<Boolean> ATTACKING = ThreadLocal.withInitial(() -> false);

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        if (entity instanceof LivingEntity livingEntity) {
            float charge = charge().calculate(livingEntity, enchantmentLevel);
            if (ATTACKING.get() || !livingEntity.isAlive()) {
                return;
            }

            ATTACKING.set(true);

            try {
                performAttack(level, livingEntity, item.itemStack(), charge, enchantmentLevel);
            } finally {
                ATTACKING.remove();
            }
        }
    }

    private void performAttack(ServerLevel level, LivingEntity livingEntity, ItemStack weapon, float charge, int enchantmentLevel) {
        double range = baseRange().calculate(enchantmentLevel) + rangeScaling().calculate(enchantmentLevel) * (charge - 1.0F);

        float damageMultiplier = baseDamage().calculate(enchantmentLevel) * charge;
        double knockback = baseKnockback().calculate(enchantmentLevel) * charge;

        Vec3 origin = livingEntity.getEyePosition();
        Vec3 forward = livingEntity.getViewVector(1.0F).normalize();

        double yaw = Math.toRadians(livingEntity.getViewYRot(1.0F));

        Vec3 horizontal = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));

        Vec3 vertical = forward.cross(horizontal).normalize();

        AABB searchBox = new AABB(origin, origin).inflate(range);

        DamageSource damageSource = livingEntity instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(livingEntity);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, target -> target != livingEntity && target.isAlive() && target.isAttackable() && !target.isSpectator() && !livingEntity.isAlliedTo(target))) {
            if (livingEntity instanceof Player player && target instanceof Player other && !player.canHarmPlayer(other)) {
                continue;
            }

            if (!intersectsAttack(level, livingEntity, target.getBoundingBox(), origin, forward, horizontal, vertical, range, enchantmentLevel)) {
                continue;
            }

            float damage = EnchantmentHelper.modifyDamage(level, weapon, target, damageSource, (float)livingEntity.getAttributeValue(Attributes.ATTACK_DAMAGE)) + weapon.getItem().getAttackDamageBonus(target, (float)livingEntity.getAttributeValue(Attributes.ATTACK_DAMAGE), damageSource);

            if (target.hurt(damageSource, damage * damageMultiplier)) {
                EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, damageSource, weapon);
                level.playSound(null, target, AArcanaSoundEvents.EVISCERATE_HITS.get(), livingEntity.getSoundSource(), 1, 1);
                double dx = livingEntity.getX() - target.getX();
                double dz = livingEntity.getZ() - target.getZ();

                if (dx * dx + dz * dz < 1.0E-6) {
                    dx = Math.sin(yaw);
                    dz = -Math.cos(yaw);
                }

                target.knockback(knockback, dx, dz);
            }
        }

        spawnAttackParticle(level, livingEntity, origin, forward, range);
    }

    private boolean intersectsAttack(ServerLevel level, LivingEntity attacker, AABB bounds, Vec3 origin, Vec3 forward, Vec3 horizontal, Vec3 vertical, double range, int enchantmentLevel) {
        Vec3 center = bounds.getCenter();

        double depth = Mth.clamp(center.subtract(origin).dot(forward), 0.0, range);

        Vec3 axisPoint = origin.add(forward.scale(depth));

        Vec3 nearestPoint = new Vec3(Mth.clamp(axisPoint.x, bounds.minX, bounds.maxX), Mth.clamp(axisPoint.y, bounds.minY, bounds.maxY), Mth.clamp(axisPoint.z, bounds.minZ, bounds.maxZ));

        if (canHitPoint(level, attacker, nearestPoint, origin, forward, horizontal, vertical, range, enchantmentLevel)) {
            return true;
        }

        for (double x : HITBOX_SAMPLES) {
            for (double y : HITBOX_SAMPLES) {
                for (double z : HITBOX_SAMPLES) {
                    Vec3 point = new Vec3(Mth.lerp(x, bounds.minX, bounds.maxX), Mth.lerp(y, bounds.minY, bounds.maxY), Mth.lerp(z, bounds.minZ, bounds.maxZ));

                    if (canHitPoint(level, attacker, point, origin, forward, horizontal, vertical, range, enchantmentLevel)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean canHitPoint(ServerLevel level, LivingEntity attacker, Vec3 point, Vec3 origin, Vec3 forward, Vec3 horizontal, Vec3 vertical, double range, int enchantmentLevel) {
        Vec3 offset = point.subtract(origin);

        if (offset.lengthSqr() > range * range) {
            return false;
        }

        double depth = offset.dot(forward);

        if (depth <= 0.0 || depth > range) {
            return false;
        }

        double x = offset.dot(horizontal);
        double y = offset.dot(vertical);

        double halfWidth = baseWidth().calculate(enchantmentLevel) + depth * Math.tan(Math.toRadians(horizontalSpread().calculate(enchantmentLevel)));
        double halfHeight = baseHeight().calculate(enchantmentLevel) + depth * Math.tan(Math.toRadians(verticalSpread().calculate(enchantmentLevel)));

        double normalizedX = x / halfWidth;
        double normalizedY = y / halfHeight;

        if (normalizedX * normalizedX + normalizedY * normalizedY > 1.0) {
            return false;
        }

        return level.clip(new ClipContext(origin, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker)).getType() == HitResult.Type.MISS;
    }

    private static void spawnAttackParticle(ServerLevel level, LivingEntity attacker, Vec3 origin, Vec3 forward, double range) {
        double distance = range * 0.5;

        Vec3 destination = origin.add(forward.scale(distance));

        HitResult obstruction = level.clip(new ClipContext(origin, destination, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker));

        if (obstruction.getType() != HitResult.Type.MISS) {
            distance = Math.max(0.0, origin.distanceTo(obstruction.getLocation()) - 0.15);
        }

        if (distance < 0.1) {
            return;
        }

        Vec3 particlePos = origin.add(forward.scale(distance));

        level.sendParticles(ParticleTypes.SWEEP_ATTACK, particlePos.x, particlePos.y, particlePos.z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
