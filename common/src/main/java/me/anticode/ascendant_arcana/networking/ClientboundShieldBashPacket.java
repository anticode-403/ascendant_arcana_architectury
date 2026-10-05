package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record ClientboundShieldBashPacket(UUID playerId, boolean status) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "shield_bash_client");

    public static final CustomPacketPayload.Type<ClientboundShieldBashPacket> TYPE =
            new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, ClientboundShieldBashPacket> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ClientboundShieldBashPacket::playerId,
            ByteBufCodecs.BOOL, ClientboundShieldBashPacket::status,
            ClientboundShieldBashPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
