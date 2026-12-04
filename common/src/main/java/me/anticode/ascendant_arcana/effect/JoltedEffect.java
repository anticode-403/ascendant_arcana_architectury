package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.particle.JoltedParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

public class JoltedEffect extends MobEffect {
    public JoltedEffect() {
        super(MobEffectCategory.HARMFUL, 0x17f1fc);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.tickCount % entity.getRandom().nextInt(12,18) == 0 && entity.level() instanceof ServerLevel level) {
            level.sendParticles(new JoltedParticleOption(entity.getId()), entity.getX(), entity.getY(0.5), entity.getZ(), entity.getRandom().nextInt(3, 7), 0.0, 0.0, 0.0, 0.0);
        }

        return true;
    }

    @Override
    public @NotNull ParticleOptions createParticleOptions(MobEffectInstance mobEffectInstance) {
        return super.createParticleOptions(mobEffectInstance);
    }
}
