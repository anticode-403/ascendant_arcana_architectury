package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record DebilitatingChainEffect(LevelBasedValue radius) implements EnchantmentEntityEffect {
    public static final MapCodec<DebilitatingChainEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("radius").forGetter(DebilitatingChainEffect::radius)).apply(instance, DebilitatingChainEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int level, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        float searchRadius = radius.calculate(level);
        if (!(entity instanceof LivingEntity livingEntity)) return;
        if (!(enchantedItemInUse.owner() instanceof LivingEntity attackingEntity)) return;

        List<LivingEntity> targets = livingEntity.getCommandSenderWorld().getEntitiesOfClass(LivingEntity.class, new AABB(livingEntity.blockPosition()).inflate(searchRadius), (LivingEntity e) -> {
            if (e == attackingEntity) return false;
            else if (e == livingEntity) return false;
            else return !(e instanceof OwnableEntity tameableEntity) || tameableEntity.getOwner() != attackingEntity;
        });

        LivingEntity target = null;
        for (LivingEntity potentialTarget : targets) {
            if (target == null) {
                target = potentialTarget;
                continue;
            }
            if (livingEntity.position().distanceTo(potentialTarget.position()) < livingEntity.position().distanceTo(target.position())) target = potentialTarget;
        }

        if (target != null) {
            for (MobEffectInstance effect : livingEntity.getActiveEffects()) {
                target.addEffect(effect, attackingEntity);
            }
            if (!livingEntity.getActiveEffects().isEmpty()) {
                if (!livingEntity.level().isClientSide()) {
                    for (int i = 0; i < livingEntity.getEyePosition().distanceTo(target.getEyePosition()) * 4; i++) {
                        double delta = ((double)i) / (livingEntity.getEyePosition().distanceTo(target.getEyePosition()) * 4);
                        Vec3 particlePos = livingEntity.getEyePosition().lerp(target.getEyePosition(), delta);
                        ((ServerLevel)attackingEntity.level()).sendParticles(ParticleTypes.ENCHANTED_HIT, particlePos.x, particlePos.y, particlePos.z, 1, 0, 0, 0, 0);
                    }
                    Vec3 soundPos = livingEntity.position().lerp(target.position(), 0.5D);
                    livingEntity.level().playSound(null, soundPos.x(), soundPos.y(), soundPos.z(), SoundEvents.CHORUS_FRUIT_TELEPORT, attackingEntity.getSoundSource(), 0.8F, 0.1F);
                }
            }
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
