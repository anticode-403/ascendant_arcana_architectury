package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AreaEffectCloud;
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

public record SoulBurstEffect(LevelBasedValue radiusMultiplier) implements EnchantmentEntityEffect {
    public static final MapCodec<SoulBurstEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("radius_multiplier").forGetter(SoulBurstEffect::radiusMultiplier)).apply(instance, SoulBurstEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int level, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {

        if (!(entity instanceof LivingEntity livingEntity)) return;
        if (!(enchantedItemInUse.owner() instanceof LivingEntity attackingEntity)) return;

        float soulBurstDamage = livingEntity.getMaxHealth() * radiusMultiplier.calculate(level);
        float soulBurstRadius = 0.5f * soulBurstDamage;

        AreaEffectCloud areaEffectCloud = new AreaEffectCloud(livingEntity.level(), livingEntity.getX(), livingEntity.getRandomY(), livingEntity.getZ());
        areaEffectCloud.setOwner(attackingEntity);
        areaEffectCloud.setParticle(ParticleTypes.SCULK_SOUL);
        areaEffectCloud.setRadius(soulBurstRadius);
        areaEffectCloud.setDuration(0);
        livingEntity.level().addFreshEntity(areaEffectCloud);
        livingEntity.level().playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), SoundEvents.EVOKER_CAST_SPELL, attackingEntity.getSoundSource(), 1.0F, 1.0F);

        List<LivingEntity> targets = livingEntity.getCommandSenderWorld().getEntitiesOfClass(LivingEntity.class, new AABB(livingEntity.blockPosition()).inflate(soulBurstRadius), (LivingEntity e) -> {
            if (e == attackingEntity) return false;
            else return !(e instanceof OwnableEntity tameableEntity) || tameableEntity.getOwner() != attackingEntity;
        });

        for (LivingEntity target : targets) {
            target.hurt(attackingEntity.damageSources().explosion(livingEntity, attackingEntity), soulBurstDamage);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
