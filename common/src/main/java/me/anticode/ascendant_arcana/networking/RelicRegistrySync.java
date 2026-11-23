package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.relics.RelicEntry;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public record RelicRegistrySync(Map<ResourceLocation, RelicEntry> registrations) implements CustomPacketPayload {
    public static final ResourceLocation Id = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "relic_registry_sync");

    public static final CustomPacketPayload.Type<RelicRegistrySync> TYPE = new CustomPacketPayload.Type<>(Id);

    public static final StreamCodec<FriendlyByteBuf, RelicRegistrySync> CODEC = StreamCodec.of(
            (buf, packet) -> packet.write(buf),
            RelicRegistrySync::read
    );

    public FriendlyByteBuf write(FriendlyByteBuf buf) {
        buf.writeMap(registrations, FriendlyByteBuf::writeResourceLocation, RelicEntry.STREAM_CODEC);
        return buf;
    }

    public static RelicRegistrySync read(FriendlyByteBuf buf) {
        return new RelicRegistrySync(buf.readMap(FriendlyByteBuf::readResourceLocation, RelicEntry.STREAM_CODEC));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
