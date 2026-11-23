package me.anticode.ascendant_arcana.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.ListCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record ChainingLightningParticleOption(List<Integer> entities) implements ParticleOptions {
    public static final MapCodec<ChainingLightningParticleOption> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(new ListCodec<>(Codec.INT, 0, 20).fieldOf("entities").forGetter((particleOptions) -> particleOptions.entities)).apply(instance, ChainingLightningParticleOption::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChainingLightningParticleOption> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT.apply(ByteBufCodecs.list()),
            ChainingLightningParticleOption::entities,
            ChainingLightningParticleOption::new
    );

    @Override
    public @NotNull ParticleType<?> getType() {
        return AArcanaParticles.CHAINING_LIGHTNING.get();
    }

    public List<Entity> getEntities(Level level) {
        List<Entity> entities = new ArrayList<>();
        for (int entityId : this.entities) {
            entities.add(level.getEntity(entityId));
        }
        return entities;
    }
}
