package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import me.anticode.ascendant_arcana.particle.AnimatedEntityParticleOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class HobbledEffect extends MobEffect {
    public HobbledEffect() {
        super(MobEffectCategory.HARMFUL, 0x7e14b3);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "hobbled"), -0.1D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.tickCount % 20 == 0 && entity.level() instanceof ServerLevel level) {
            level.sendParticles(new AnimatedEntityParticleOption(AArcanaParticles.BONDS.get(), entity.getId()), entity.getX(), entity.getY(0.5), entity.getZ(), 4, 0.0, 0.0, 0.0, 0.0);
        }

        return true;
    }
}
