package me.anticode.ascendant_arcana.effect;

import me.anticode.ascendant_arcana.particle.MeganeuraParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.NotNull;

public class MeganeuraEffect extends MobEffect {
    public MeganeuraEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xdb772a);
    }

    @Override
    public @NotNull ParticleOptions createParticleOptions(MobEffectInstance effect) {
        return new MeganeuraParticleOption(effect.getAmplifier() + 1);
    }
}
