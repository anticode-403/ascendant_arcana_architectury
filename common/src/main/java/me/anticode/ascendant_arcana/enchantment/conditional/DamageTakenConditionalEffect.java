package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

public record DamageTakenConditionalEffect<T>(boolean is_relative_to_health, LevelBasedValue threshold,  T effect, boolean block_damage) {
    public static <T> Codec<DamageTakenConditionalEffect<T>> codec(Codec<T> effect, LootContextParamSet lootContextParamSet) {
        return RecordCodecBuilder.create(instance -> instance.group(Codec.BOOL.fieldOf("is_relative_to_health").forGetter(DamageTakenConditionalEffect::is_relative_to_health), LevelBasedValue.CODEC.fieldOf("threshold").forGetter(DamageTakenConditionalEffect::threshold), effect.fieldOf("effect").forGetter(DamageTakenConditionalEffect::effect), Codec.BOOL.fieldOf("block_damage").forGetter(DamageTakenConditionalEffect::block_damage)).apply(instance, DamageTakenConditionalEffect::new));
    }

    public boolean test(LivingEntity entity, float damage, int level) {
        if (is_relative_to_health) {
            float futureHealth = entity.getHealth() - damage;
            float currentHealth = entity.getHealth();
            float targetHealth = entity.getMaxHealth() * threshold.calculate(level);
            return currentHealth > targetHealth && futureHealth <= targetHealth;
        } else return damage > threshold.calculate(level);
    }
}
