package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record EnchantingScreenSendRecipe(int syncId, ResourceLocation recipe) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "enchanting_screen_send_recipe");

    public static final CustomPacketPayload.Type<EnchantingScreenSendRecipe> TYPE =
            new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantingScreenSendRecipe> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, EnchantingScreenSendRecipe::syncId,
            ResourceLocation.STREAM_CODEC, EnchantingScreenSendRecipe::recipe,
            EnchantingScreenSendRecipe::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
