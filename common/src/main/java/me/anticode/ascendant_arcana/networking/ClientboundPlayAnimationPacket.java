package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record ClientboundPlayAnimationPacket(int entityId, ResourceLocation animation, int duration, boolean offhand) implements CustomPacketPayload {
    public static final Type<ClientboundPlayAnimationPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "play_animation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundPlayAnimationPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClientboundPlayAnimationPacket::entityId,
            ResourceLocation.STREAM_CODEC, ClientboundPlayAnimationPacket::animation,
            ByteBufCodecs.VAR_INT, ClientboundPlayAnimationPacket::duration,
            ByteBufCodecs.BOOL, ClientboundPlayAnimationPacket::offhand,
            ClientboundPlayAnimationPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}