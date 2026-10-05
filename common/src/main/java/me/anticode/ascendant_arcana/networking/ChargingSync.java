package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;


public record ChargingSync(int entityId, boolean charging) implements CustomPacketPayload {
    public static ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "charging_sync");

    public static final CustomPacketPayload.Type<ChargingSync> TYPE =
            new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargingSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChargingSync::entityId,
            ByteBufCodecs.BOOL, ChargingSync::charging,
            ChargingSync::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static ChargingSync read(FriendlyByteBuf buf) {
        return new ChargingSync(buf.readInt(), buf.readBoolean());
    }
}
