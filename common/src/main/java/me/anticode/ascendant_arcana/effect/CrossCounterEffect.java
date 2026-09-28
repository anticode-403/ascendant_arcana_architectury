package me.anticode.ascendant_arcana.effect;


import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class CrossCounterEffect extends MobEffect {
    public CrossCounterEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x00cbd6);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "cross_counter"), 4D, AttributeModifier.Operation.ADD_VALUE);
    }
}
