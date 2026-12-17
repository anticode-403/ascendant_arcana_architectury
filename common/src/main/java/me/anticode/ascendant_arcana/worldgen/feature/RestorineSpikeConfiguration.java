package me.anticode.ascendant_arcana.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public record RestorineSpikeConfiguration(BlockStateProvider stone, BlockStateProvider budding, BlockStateProvider buds, TagKey<Block> validTerrain, IntProvider width, IntProvider height, IntProvider baseHeight, IntProvider buddingCount, float additionalBudChance, float ceilingChance, float irregularity, int minimumY, int foundationDepth, int ravineSearchRadius, int ravineWallHeight, int ceilingThickness) implements FeatureConfiguration {

    public static final Codec<RestorineSpikeConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BlockStateProvider.CODEC.fieldOf("stone").forGetter(RestorineSpikeConfiguration::stone),
        BlockStateProvider.CODEC.fieldOf("budding").forGetter(RestorineSpikeConfiguration::budding),
        BlockStateProvider.CODEC.fieldOf("buds").forGetter(RestorineSpikeConfiguration::buds),
        TagKey.hashedCodec(Registries.BLOCK).fieldOf("valid_terrain").forGetter(RestorineSpikeConfiguration::validTerrain),
        IntProvider.codec(1, 15).fieldOf("width").forGetter(RestorineSpikeConfiguration::width),
        IntProvider.codec(1, 64).fieldOf("height").forGetter(RestorineSpikeConfiguration::height),
        IntProvider.codec(1, 16).fieldOf("base_height").forGetter(RestorineSpikeConfiguration::baseHeight),
        IntProvider.codec(0, 64).fieldOf("budding_count").forGetter(RestorineSpikeConfiguration::buddingCount),
        Codec.floatRange(0.0F, 1.0F).fieldOf("additional_bud_chance").forGetter(RestorineSpikeConfiguration::additionalBudChance),
        Codec.floatRange(0.0F, 1.0F).fieldOf("ceiling_chance").forGetter(RestorineSpikeConfiguration::ceilingChance),
        Codec.floatRange(0.0F, 2.0F).fieldOf("irregularity").forGetter(RestorineSpikeConfiguration::irregularity),
        Codec.INT.fieldOf("minimum_y").forGetter(RestorineSpikeConfiguration::minimumY),
        Codec.intRange(0, 16).fieldOf("foundation_depth").forGetter(RestorineSpikeConfiguration::foundationDepth),
        Codec.intRange(1, 16).fieldOf("ravine_search_radius").forGetter(RestorineSpikeConfiguration::ravineSearchRadius),
        Codec.intRange(1, 64).fieldOf("ravine_wall_height").forGetter(RestorineSpikeConfiguration::ravineWallHeight),
        Codec.intRange(1, 32).fieldOf("ceiling_thickness").forGetter(RestorineSpikeConfiguration::ceilingThickness)
    ).apply(instance, RestorineSpikeConfiguration::new));
}