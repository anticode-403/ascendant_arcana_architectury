package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record ServerboundWhirlwindSync(boolean charging, boolean whirlwinding) implements CustomPacketPayload {
    public static ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "whirlwind_server");

    public static final CustomPacketPayload.Type<ServerboundWhirlwindSync> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, ServerboundWhirlwindSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ServerboundWhirlwindSync::charging,
            ByteBufCodecs.BOOL, ServerboundWhirlwindSync::whirlwinding,
            ServerboundWhirlwindSync::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
