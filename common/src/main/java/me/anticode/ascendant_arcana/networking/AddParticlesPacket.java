package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public record AddParticlesPacket(String particleType, ParticleOptions particleOptions, int count, Vec3 pos, Vec3 vel, float posVariance, float velVariance, float speed) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "add_particles");

    public static final CustomPacketPayload.Type<AddParticlesPacket> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, AddParticlesPacket> CODEC = StreamCodec.of(
            (buf, packet) -> packet.write(buf),
            AddParticlesPacket::read
    );

    public RegistryFriendlyByteBuf write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(particleType);
        ParticleTypes.STREAM_CODEC.encode(buf, particleOptions);
        buf.writeInt(count);
        buf.writeVector3f(pos.toVector3f());
        buf.writeVector3f(vel.toVector3f());
        buf.writeFloat(posVariance);
        buf.writeFloat(velVariance);
        buf.writeFloat(speed);
        return buf;
    }

    public static AddParticlesPacket read(RegistryFriendlyByteBuf buf) {
        String particleType = buf.readUtf();
        ParticleOptions particleOptions = ParticleTypes.STREAM_CODEC.decode(buf);
        int count = buf.readInt();
        Vector3f posVector3f = buf.readVector3f();
        Vec3 pos = new Vec3(posVector3f.x, posVector3f.y, posVector3f.z);
        Vector3f velVector3f = buf.readVector3f();
        Vec3 vel = new Vec3(velVector3f.x, velVector3f.y, velVector3f.z);
        float posVariance = buf.readFloat();
        float velVariance = buf.readFloat();
        float speed = buf.readFloat();
        return new AddParticlesPacket(particleType, particleOptions, count, pos, vel, posVariance, velVariance, speed);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
