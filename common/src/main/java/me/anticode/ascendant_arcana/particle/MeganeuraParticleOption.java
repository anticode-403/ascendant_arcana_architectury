package me.anticode.ascendant_arcana.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.ByteBuf;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record MeganeuraParticleOption(int count) implements ParticleOptions {
    public static final MapCodec<MeganeuraParticleOption> CODEC = Codec.INT.fieldOf("count").xmap(MeganeuraParticleOption::new, MeganeuraParticleOption::count);

    public static final StreamCodec<ByteBuf, MeganeuraParticleOption> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(MeganeuraParticleOption::new, MeganeuraParticleOption::count);

    @Override
    public ParticleType<?> getType() {
        return AArcanaParticles.MEGANEURA.get();
    }
}
