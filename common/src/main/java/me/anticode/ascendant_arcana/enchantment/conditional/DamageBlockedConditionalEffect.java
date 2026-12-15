package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

import java.util.List;

public record DamageBlockedConditionalEffect<T>(List<T> effects, LevelBasedValue blockWindow, EnchantmentTarget target) {
    public static <T> Codec<DamageBlockedConditionalEffect<T>> codec(Codec<T> effect, LootContextParamSet lootContextParamSet) {
        return RecordCodecBuilder.create(instance -> instance.group(effect.listOf().fieldOf("effects").forGetter(DamageBlockedConditionalEffect::effects), LevelBasedValue.CODEC.optionalFieldOf("block_window", LevelBasedValue.constant(0F)).forGetter(DamageBlockedConditionalEffect::blockWindow), EnchantmentTarget.CODEC.optionalFieldOf("target", EnchantmentTarget.VICTIM).forGetter(DamageBlockedConditionalEffect::target)).apply(instance, DamageBlockedConditionalEffect::new));
    }
}
