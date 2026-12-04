package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaAttributes;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

public class SunderedEffect extends MobEffect {
    public SunderedEffect() {
        super(MobEffectCategory.HARMFUL, 0x7e14b3);
        addAttributeModifier(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "sundered"), -0.25D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "sundered"), -0.25D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(AArcanaAttributes.DAMAGE_TAKEN, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "sundered"), 0.15D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public @NotNull ParticleOptions createParticleOptions(MobEffectInstance mobEffectInstance) {
        return AArcanaParticles.SUNDERED.get();
    }
}
