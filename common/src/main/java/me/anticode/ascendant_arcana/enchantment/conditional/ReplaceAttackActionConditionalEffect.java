package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

public record ReplaceAttackActionConditionalEffect<T> (T effect, boolean whileUsingOnly, boolean requireAttackCooldown, boolean resetAttackCooldown) {
    public static <T> Codec<ReplaceAttackActionConditionalEffect<T>> codec(Codec<T> effect, LootContextParamSet lootContextParamSet) {
        return RecordCodecBuilder.create(instance -> instance.group(effect.fieldOf("effect").forGetter(ReplaceAttackActionConditionalEffect::effect), Codec.BOOL.optionalFieldOf("while_using_only", false).forGetter(ReplaceAttackActionConditionalEffect::whileUsingOnly), Codec.BOOL.optionalFieldOf("require_attack_cooldown", false).forGetter(ReplaceAttackActionConditionalEffect::requireAttackCooldown), Codec.BOOL.optionalFieldOf("reset_attack_cooldown", false).forGetter(ReplaceAttackActionConditionalEffect::resetAttackCooldown)).apply(instance, ReplaceAttackActionConditionalEffect::new));
    }
}
