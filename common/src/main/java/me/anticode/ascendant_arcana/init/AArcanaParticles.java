package me.anticode.ascendant_arcana.init;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.particle.AnimatedEntityParticleOption;
import me.anticode.ascendant_arcana.particle.ChainingLightningParticleOption;
import me.anticode.ascendant_arcana.particle.JoltedParticleOption;
import me.anticode.ascendant_arcana.particle.MeganeuraParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public class AArcanaParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.PARTICLE_TYPE);

    public static final RegistrySupplier<ParticleType<ChainingLightningParticleOption>> CHAINING_LIGHTNING = PARTICLES.register("chaining_lightning", () -> new ParticleType<>(true) {
        @Override
        public @NotNull MapCodec<ChainingLightningParticleOption> codec() {
            return ChainingLightningParticleOption.CODEC;
        }

        @Override
        public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, ChainingLightningParticleOption> streamCodec() {
            return ChainingLightningParticleOption.STREAM_CODEC;
        }
    });
    public static final RegistrySupplier<ParticleType<JoltedParticleOption>> JOLTED = PARTICLES.register("jolted", () -> new ParticleType<>(false) {
        @Override
        public @NotNull MapCodec<JoltedParticleOption> codec() {
            return JoltedParticleOption.CODEC;
        }

        @Override
        public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, JoltedParticleOption> streamCodec() {
            return JoltedParticleOption.STREAM_CODEC;
        }
    });
    public static final RegistrySupplier<ParticleType<MeganeuraParticleOption>> MEGANEURA =
            PARTICLES.register("meganeura", () -> new ParticleType<>(false) {
                @Override
                public @NotNull MapCodec<MeganeuraParticleOption> codec() {
                    return MeganeuraParticleOption.CODEC;
                }

                @Override
                public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, MeganeuraParticleOption> streamCodec() {
                    return MeganeuraParticleOption.STREAM_CODEC;
                }
            });
    public static final RegistrySupplier<ParticleType<AnimatedEntityParticleOption>> SHATTER = PARTICLES.register("shatter", AnimatedEntityParticleOption::createType);
    public static final RegistrySupplier<ParticleType<AnimatedEntityParticleOption>> BONDS = PARTICLES.register("bonds", AnimatedEntityParticleOption::createType);

    public static final RegistrySupplier<SimpleParticleType> SUNDERED = PARTICLES.register("sundered", () -> new SimpleParticleType(false) {});

    public static void initialize() {
        PARTICLES.register();
    }
}
