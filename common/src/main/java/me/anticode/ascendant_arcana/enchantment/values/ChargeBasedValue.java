package me.anticode.ascendant_arcana.enchantment.values;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.LevelBasedValue;

public record ChargeBasedValue(ResourceLocation identifier, LevelBasedValue multiplier, LevelBasedValue minimum, LevelBasedValue maximum) {
    public static final Codec<ChargeBasedValue> CODEC = RecordCodecBuilder.<ChargeBasedValue>mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("id").forGetter(ChargeBasedValue::identifier), LevelBasedValue.CODEC.optionalFieldOf("multiplier", LevelBasedValue.constant(1F)).forGetter(ChargeBasedValue::multiplier), LevelBasedValue.CODEC.optionalFieldOf("minimum", LevelBasedValue.constant(0F)).forGetter(ChargeBasedValue::minimum), LevelBasedValue.CODEC.optionalFieldOf("maximum", LevelBasedValue.constant(100F)).forGetter(ChargeBasedValue::maximum)).apply(instance, ChargeBasedValue::new)).codec();

    public float calculate(LivingEntity entity, int enchantmentLevel) {
        return Math.min(Math.max(minimum().calculate(enchantmentLevel), AArcanaEnchantmentHelper.getChargedResource(entity, identifier(), minimum().calculate(enchantmentLevel)) * multiplier().calculate(enchantmentLevel)), maximum().calculate(enchantmentLevel));
    }
}
