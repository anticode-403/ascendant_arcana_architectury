package me.anticode.ascendant_arcana.effect;


import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class ArchersGambitEffect extends MobEffect {
    public ArchersGambitEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xdba213);
        if (AArcanaAttributes.DRAW_SPEED.isPresent()) addAttributeModifier(AArcanaAttributes.DRAW_SPEED, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "archers_gambit"), 0.3d, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}