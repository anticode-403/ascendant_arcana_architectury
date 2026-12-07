package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record SlayingTempoEffect(LevelBasedValue explosionScale) implements EnchantmentEntityEffect {
    public static final MapCodec<SlayingTempoEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("explosion_scale").forGetter(SlayingTempoEffect::explosionScale)).apply(instance, SlayingTempoEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (!(entity instanceof LivingEntity livingEntity)) return;
        if (!(enchantedItemInUse.owner() instanceof LivingEntity attackingEntity)) return;
        if (attackingEntity.hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA))) {
            int meganeuraLevel = attackingEntity.getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA)).getAmplifier() + 1;
            livingEntity.level().explode(attackingEntity, livingEntity.getX(), (livingEntity.getY() + livingEntity.getEyeY()) / 2, livingEntity.getZ(), 1F + (explosionScale.calculate(i) * meganeuraLevel), Level.ExplosionInteraction.NONE);
            attackingEntity.removeEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA));
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
