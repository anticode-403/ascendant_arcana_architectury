package me.anticode.ascendant_arcana.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.ListCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ChainingLightningParticleOption implements ParticleOptions {
    public static final Codec<ChainingLightningParticleOption> CODEC = RecordCodecBuilder.create((instance) -> instance.group(new ListCodec<>(Codec.INT, 0, 20).fieldOf("entities").forGetter((particleOptions) -> particleOptions.entities)).apply(instance, ChainingLightningParticleOption::new));

    public ChainingLightningParticleOption(List<Integer> entities) {
        this.entities = entities;
    }

    private final List<Integer> entities;

    @Override
    public @NotNull ParticleType<?> getType() {
        return AArcanaParticles.CHAINING_LIGHTNING.get();
    }

    public static ChainingLightningParticleOption fromNetwork(FriendlyByteBuf friendlyByteBuf) {
        int length = friendlyByteBuf.readInt();
        List<Integer> entities = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            entities.add(friendlyByteBuf.readInt());
        }
        return new ChainingLightningParticleOption(entities);
    }

    public List<Entity> getEntities(Level level) {
        List<Entity> entities = new ArrayList<>();
        for (int entityId : this.entities) {
            entities.add(level.getEntity(entityId));
        }
        return entities;
    }
}
