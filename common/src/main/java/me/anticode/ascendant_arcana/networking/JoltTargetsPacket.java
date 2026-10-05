package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record JoltTargetsPacket(int victim, int attacker, int indirectEntity, int chainLength) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "jolt_sync");

    public static final CustomPacketPayload.Type<JoltTargetsPacket> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, JoltTargetsPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, JoltTargetsPacket::victim,
            ByteBufCodecs.INT, JoltTargetsPacket::attacker,
            ByteBufCodecs.INT, JoltTargetsPacket::indirectEntity,
            ByteBufCodecs.INT, JoltTargetsPacket::chainLength,
            JoltTargetsPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
