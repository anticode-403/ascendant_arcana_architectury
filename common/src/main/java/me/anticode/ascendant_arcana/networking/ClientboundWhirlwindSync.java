package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record ClientboundWhirlwindSync(UUID playerId, boolean charging, boolean whirlwinding) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "whirlwind_client");

    public static final CustomPacketPayload.Type<ClientboundWhirlwindSync> TYPE =
            new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundWhirlwindSync> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ClientboundWhirlwindSync::playerId,
            ByteBufCodecs.BOOL, ClientboundWhirlwindSync::charging,
            ByteBufCodecs.BOOL, ClientboundWhirlwindSync::whirlwinding,
            ClientboundWhirlwindSync::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
