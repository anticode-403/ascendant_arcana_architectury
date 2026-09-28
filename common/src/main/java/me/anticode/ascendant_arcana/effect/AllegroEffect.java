package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class AllegroEffect extends MobEffect {
    public AllegroEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8803fc);
        addAttributeModifier(Attributes.ATTACK_SPEED, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "allegro"), 1.15D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
