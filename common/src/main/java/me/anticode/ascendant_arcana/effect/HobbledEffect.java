package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class HobbledEffect extends MobEffect {
    public HobbledEffect() {
        super(MobEffectCategory.HARMFUL, 0x7e14b3);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "hobbled"), -0.1D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
