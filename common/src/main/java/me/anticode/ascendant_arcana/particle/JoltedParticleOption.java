package me.anticode.ascendant_arcana.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBuf;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public record JoltedParticleOption(int entityId) implements ParticleOptions {
    public static final MapCodec<JoltedParticleOption> CODEC =
            Codec.INT.fieldOf("entity_id")
                    .xmap(JoltedParticleOption::new, JoltedParticleOption::entityId);

    public static final StreamCodec<ByteBuf, JoltedParticleOption> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(JoltedParticleOption::new, JoltedParticleOption::entityId);

    @Override
    public @NotNull ParticleType<JoltedParticleOption> getType() {
        return AArcanaParticles.JOLTED.get();
    }
}
