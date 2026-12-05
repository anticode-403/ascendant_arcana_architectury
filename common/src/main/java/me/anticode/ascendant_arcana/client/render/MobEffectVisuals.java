package me.anticode.ascendant_arcana.client.render;

import me.anticode.ascendant_arcana.client.mixin.LivingEntityAccessor;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public final class MobEffectVisuals {
    private MobEffectVisuals() {}

    public static boolean hasEffect(LivingEntity entity, ParticleType<?> type) {
        List<ParticleOptions> particles = entity.getEntityData().get(LivingEntityAccessor.getEffectParticlesAccessor());

        for (ParticleOptions particle : particles) {
            if (particle.getType() == type) return true;
        }

        return false;
    }
}