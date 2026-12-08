package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

public record ReplaceAttackActionConditionalEffect<T> (T effect, boolean whileUsingOnly) {
    public static <T> Codec<ReplaceAttackActionConditionalEffect<T>> codec(Codec<T> effect, LootContextParamSet lootContextParamSet) {
        return RecordCodecBuilder.create(instance -> instance.group(effect.fieldOf("effect").forGetter(ReplaceAttackActionConditionalEffect::effect), Codec.BOOL.fieldOf("while_using_only").forGetter(ReplaceAttackActionConditionalEffect::whileUsingOnly)).apply(instance, ReplaceAttackActionConditionalEffect::new));
    }
}
