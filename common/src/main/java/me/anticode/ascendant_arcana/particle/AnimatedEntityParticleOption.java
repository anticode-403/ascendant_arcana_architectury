package me.anticode.ascendant_arcana.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public record AnimatedEntityParticleOption(ParticleType<AnimatedEntityParticleOption> type, int entityId) implements ParticleOptions {

    @Override
    public @NotNull ParticleType<AnimatedEntityParticleOption> getType() {
        return type;
    }

    public static ParticleType<AnimatedEntityParticleOption> createType() {
        return new ParticleType<>(false) {
            private final MapCodec<AnimatedEntityParticleOption> codec = Codec.INT.fieldOf("entity_id").xmap(id -> new AnimatedEntityParticleOption(this, id), AnimatedEntityParticleOption::entityId);

            private final StreamCodec<ByteBuf, AnimatedEntityParticleOption> streamCodec = ByteBufCodecs.VAR_INT.map(id -> new AnimatedEntityParticleOption(this, id), AnimatedEntityParticleOption::entityId);

            @Override
            public @NotNull MapCodec<AnimatedEntityParticleOption> codec() {
                return codec;
            }

            @Override
            public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, AnimatedEntityParticleOption> streamCodec() {
                return streamCodec;
            }
        };
    }
}