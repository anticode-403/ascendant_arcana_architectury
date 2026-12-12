package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

import java.util.List;
import java.util.Locale;

public record ReplaceUseActionConditionalEffect<T>(List<T> startUsing, List<T> stopUsing, List<T> useTick, List<T> finishUsing, List<T> releaseUsing, LevelBasedValue useDuration, UseAnim useAnim) {
    private static final Codec<UseAnim> USE_ANIMATION_CODEC = Codec.STRING.xmap(name -> UseAnim.valueOf(name.toUpperCase(Locale.ROOT)), animation -> animation.name().toLowerCase(Locale.ROOT));

    public static <T> Codec<ReplaceUseActionConditionalEffect<T>> codec(Codec<T> effect, LootContextParamSet lootContextParamSet) {
        return RecordCodecBuilder.create(instance -> instance.group(effect.listOf().optionalFieldOf("start_using", List.of()).forGetter(ReplaceUseActionConditionalEffect::startUsing), effect.listOf().optionalFieldOf("stop_using", List.of()).forGetter(ReplaceUseActionConditionalEffect::stopUsing), effect.listOf().optionalFieldOf("use_tick", List.of()).forGetter(ReplaceUseActionConditionalEffect::useTick), effect.listOf().optionalFieldOf("finish_using", List.of()).forGetter(ReplaceUseActionConditionalEffect::finishUsing), effect.listOf().optionalFieldOf("release_using", List.of()).forGetter(ReplaceUseActionConditionalEffect::releaseUsing), LevelBasedValue.CODEC.optionalFieldOf("use_duration", LevelBasedValue.constant(0)).forGetter(ReplaceUseActionConditionalEffect::useDuration), USE_ANIMATION_CODEC.optionalFieldOf("animation", UseAnim.NONE).forGetter(ReplaceUseActionConditionalEffect::useAnim)).apply(instance, ReplaceUseActionConditionalEffect::new));
    }
}
