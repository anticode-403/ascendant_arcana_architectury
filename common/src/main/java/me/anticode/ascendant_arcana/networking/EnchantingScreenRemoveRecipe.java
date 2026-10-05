package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record EnchantingScreenRemoveRecipe(int syncId) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "enchanting_screen_remove_recipe");

    public static final CustomPacketPayload.Type<EnchantingScreenRemoveRecipe> TYPE =
            new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, EnchantingScreenRemoveRecipe> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, EnchantingScreenRemoveRecipe::syncId,
            EnchantingScreenRemoveRecipe::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
