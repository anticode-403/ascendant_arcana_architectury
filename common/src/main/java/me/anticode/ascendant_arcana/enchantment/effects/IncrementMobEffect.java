package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record IncrementMobEffect(HolderSet<MobEffect> to_apply, LevelBasedValue duration_per_apply, LevelBasedValue max_duration, LevelBasedValue amplifier_per_apply, LevelBasedValue max_amplifier) implements EnchantmentEntityEffect {
    public static final MapCodec<IncrementMobEffect> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(RegistryCodecs.homogeneousList(Registries.MOB_EFFECT).fieldOf("to_apply").forGetter(IncrementMobEffect::to_apply), LevelBasedValue.CODEC.fieldOf("duration_per_apply").forGetter(IncrementMobEffect::duration_per_apply), LevelBasedValue.CODEC.fieldOf("max_duration").forGetter(IncrementMobEffect::max_duration), LevelBasedValue.CODEC.fieldOf("amplifier_per_apply").forGetter(IncrementMobEffect::amplifier_per_apply), LevelBasedValue.CODEC.fieldOf("max_amplifier").forGetter(IncrementMobEffect::max_amplifier)).apply(instance, IncrementMobEffect::new));

    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof LivingEntity livingEntity) {
            for (Holder<MobEffect> effect : to_apply) {
                int duration = Mth.floor(duration_per_apply.calculate(i));
                int amplifier = Math.max(Mth.floor(amplifier_per_apply.calculate(i)) - 1, 0);

                if (livingEntity.hasEffect(effect)) {
                    duration += livingEntity.getEffect(effect).getDuration();
                    amplifier += livingEntity.getEffect(effect).getAmplifier() + 1;
                }

                if (duration >= Mth.floor(max_duration.calculate(i))) duration = Mth.floor(max_duration.calculate(i));
                if (amplifier >= Mth.floor(max_amplifier.calculate(i))) amplifier = Mth.floor(max_amplifier.calculate(i));

                livingEntity.addEffect(new MobEffectInstance(effect, duration, amplifier));
            }
        }

    }

    public @NotNull MapCodec<IncrementMobEffect> codec() {
        return CODEC;
    }
}