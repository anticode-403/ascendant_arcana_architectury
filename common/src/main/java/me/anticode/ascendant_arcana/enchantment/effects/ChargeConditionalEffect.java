package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record ChargeConditionalEffect(ResourceLocation identifier, LevelBasedValue requiredCharge, List<EnchantmentEntityEffect> effects, List<EnchantmentEntityEffect> failures, LevelBasedValue range) implements EnchantmentEntityEffect {
    public static final MapCodec<ChargeConditionalEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("id").forGetter(ChargeConditionalEffect::identifier), LevelBasedValue.CODEC.fieldOf("required").forGetter(ChargeConditionalEffect::requiredCharge), EnchantmentEntityEffect.CODEC.listOf().fieldOf("effects").forGetter(ChargeConditionalEffect::effects), EnchantmentEntityEffect.CODEC.listOf().optionalFieldOf("else", List.of()).forGetter(ChargeConditionalEffect::effects), LevelBasedValue.CODEC.optionalFieldOf("range", LevelBasedValue.constant(0F)).forGetter(ChargeConditionalEffect::range)).apply(instance, ChargeConditionalEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof LivingEntity livingEntity) {
            float range = range().calculate(i);
            float required = requiredCharge().calculate(i);
            float charge = AArcanaEnchantmentHelper.getChargedResource(livingEntity, identifier(), -99F);
            if (range == 0 && charge > required) {
                processEffects(effects(), serverLevel, i, enchantedItemInUse, entity, vec3);
            } else if (charge > required - range && charge < required + range) {
                processEffects(effects(), serverLevel, i, enchantedItemInUse, entity, vec3);
            } else {
                processEffects(failures(), serverLevel, i, enchantedItemInUse, entity, vec3);
            }
        }
    }

    private void processEffects(List<EnchantmentEntityEffect> effects, ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        effects.forEach(effect -> effect.apply(serverLevel, i, enchantedItemInUse, entity, vec3));
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
