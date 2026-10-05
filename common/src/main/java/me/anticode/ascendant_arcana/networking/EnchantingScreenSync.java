package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record EnchantingScreenSync(int syncId, List<Enchantment> treasures) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "enchanting_screen_sync");

    public static final CustomPacketPayload.Type<EnchantingScreenSync> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantingScreenSync> CODEC = StreamCodec.of(
            (buf, packet) -> packet.write(buf),
            EnchantingScreenSync::read
    );

    public FriendlyByteBuf write(FriendlyByteBuf buf) {
        buf.writeInt(syncId);
        buf.writeInt(treasures.size());
        for (Enchantment enchantment : treasures) {
            buf.writeUtf(BuiltInRegistries.ENCHANTMENT.getKey(enchantment).toString());
        }
        return buf;
    }

    public static EnchantingScreenSync read(FriendlyByteBuf buf) {
        int syncId = buf.readInt();
        int i = buf.readInt();
        List<Enchantment> treasures = new ArrayList<>();
        for (int j = 0; j < i; ++j) {
            ResourceLocation enchantId = ResourceLocation.tryParse(buf.readUtf());
            Enchantment enchantment = BuiltInRegistries.ENCHANTMENT.get(enchantId);
            treasures.add(enchantment);
        }
        return new EnchantingScreenSync(syncId, treasures);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
