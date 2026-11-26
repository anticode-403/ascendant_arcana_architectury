package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record TridentSync(int tridentEntityId, int stuckEntityId) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "trident_sync");

    public static final CustomPacketPayload.Type<TridentSync> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, TridentSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, TridentSync::tridentEntityId,
            ByteBufCodecs.INT, TridentSync::stuckEntityId,
            TridentSync::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
