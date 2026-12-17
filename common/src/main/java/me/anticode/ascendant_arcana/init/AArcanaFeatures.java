package me.anticode.ascendant_arcana.init;

import dev.architectury.registry.level.biome.BiomeModifications;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.worldgen.feature.RestorineSpikeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class AArcanaFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.FEATURE);

    public static final RegistrySupplier<RestorineSpikeFeature> RESTORINE_SPIKE = FEATURES.register("restorine_spike", RestorineSpikeFeature::new);
    public static final ResourceKey<PlacedFeature> RESTORINE_SPIKE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "restorine_spike"));

    public static void initialize() {
        FEATURES.register();

        BiomeModifications.addProperties((biomeContext, mutable) -> {
            if (biomeContext.hasTag(BiomeTags.IS_OVERWORLD) && !biomeContext.hasTag(BiomeTags.IS_OCEAN)) {
                mutable.getGenerationProperties().addFeature(
                        GenerationStep.Decoration.UNDERGROUND_ORES,
                        RESTORINE_SPIKE_PLACED
                );
            }
        });
    }
}
