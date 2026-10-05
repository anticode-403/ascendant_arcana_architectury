package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record ServerboundShieldBashPacket(boolean status) implements CustomPacketPayload {
    public static ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "shield_bash_server");

    public static final CustomPacketPayload.Type<ServerboundShieldBashPacket> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, ServerboundShieldBashPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ServerboundShieldBashPacket::status,
            ServerboundShieldBashPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
