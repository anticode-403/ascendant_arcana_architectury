package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ProtectiveEchoEffect() implements DamageScalingEnchantmentEntityEffect {
    public static final MapCodec<ProtectiveEchoEffect> CODEC = MapCodec.unit(new ProtectiveEchoEffect());

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {

    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }

    @Override
    public boolean damageScalingApply(ServerLevel serverLevel, DamageSource source, float amount, int enchantmentLevel, Entity entity, Vec3 position) {
        if (source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_EFFECTS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (entity instanceof LivingEntity livingEntity) {
            if (livingEntity.hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.ECHOING_DAMAGE))) return false;
            int duration = 100 * Math.max((int)amount / 10, 1);
            int amplifier = (int)amount / (duration / 20) - 1;
            livingEntity.addEffect(new MobEffectInstance(AArcanaMobEffects.getHolder(AArcanaMobEffects.ECHOING_DAMAGE), duration + 20, amplifier, true, false, true));
            return true;
        }
        return false;
    }
}
