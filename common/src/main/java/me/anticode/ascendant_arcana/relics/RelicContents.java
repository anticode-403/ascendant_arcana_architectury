package me.anticode.ascendant_arcana.relics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;
import java.util.List;

public record RelicContents(List<RelicInstance> relics) {
    public static final MapCodec<RelicContents> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(RelicInstance.CODEC.codec().listOf().fieldOf("relics").forGetter(RelicContents::relics)).apply(instance, RelicContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelicContents> STREAM_CODEC = StreamCodec.composite(
            RelicInstance.STREAM_CODEC.apply(ByteBufCodecs.list()),
            RelicContents::relics,
            RelicContents::new
    );

    public int getStrength (RelicEntry relicType) {
        for (RelicInstance relicInstance : relics) {
            if (relicInstance.relicType == relicType) {
                return relicInstance.strength;
            }
        }
        return 0;
    }

    public static RelicContents of(List<RelicInstance> relics) {
        return new RelicContents(List.of());
    }

    public int size() {
        return relics.size();
    }

    public boolean isEmpty() {
        return relics.isEmpty();
    }

    public @NotNull String toString() {
        return "RelicContents{relics=" + String.valueOf(relics) + "}";
    }

    public record RelicInstance(RelicEntry relicType, int strength) {
        public static final MapCodec<RelicInstance> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("relics").flatXmap(resourceLocation -> {
                RelicEntry relic = RelicRegistry.get(resourceLocation);
                if (relic == null) return DataResult.error(() -> "Unknown Relic " + resourceLocation);
                return DataResult.success(relic);
        }, relic -> DataResult.success(RelicRegistry.getId(relic))).forGetter(RelicInstance::relicType), Codec.INT.fieldOf("strength").forGetter(RelicInstance::strength)).apply(instance, RelicInstance::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, RelicInstance> STREAM_CODEC = StreamCodec.composite(
                RelicEntry.STREAM_CODEC, RelicInstance::relicType,
                ByteBufCodecs.INT, RelicInstance::strength,
                RelicInstance::new
        );

        public @NotNull String toString() {
            return "RelicInstance{relicType=" + relicType + ", strength=" + strength + "}";
        }
    }
}
