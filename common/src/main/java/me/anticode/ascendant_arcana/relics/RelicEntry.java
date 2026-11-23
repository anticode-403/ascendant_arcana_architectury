package me.anticode.ascendant_arcana.relics;

import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;

public record RelicEntry(ResourceLocation type, AttributeModifier.Operation operation, List<Float> strengths, List<EquipmentSlotGroup> slots) {
    public static final MapCodec<RelicEntry> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("type").forGetter(RelicEntry::type), AttributeModifier.Operation.CODEC.fieldOf("operation").forGetter(RelicEntry::operation), Codec.FLOAT.listOf().fieldOf("strengths").forGetter(RelicEntry::strengths), EquipmentSlotGroup.CODEC.listOf().fieldOf("slots").forGetter(RelicEntry::slots)).apply(instance, RelicEntry::new));
    public static final StreamCodec<FriendlyByteBuf, RelicEntry> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, RelicEntry::type,
            AttributeModifier.Operation.STREAM_CODEC, RelicEntry::operation,
            ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list()), RelicEntry::strengths,
            EquipmentSlotGroup.STREAM_CODEC.apply(ByteBufCodecs.list()), RelicEntry::slots,
            RelicEntry::new);

    public Float getStrength(int strength) {
        return strengths.get(strength - 1);
    }

    public double applyOperation(double input, int strength) {
        return (operation == AttributeModifier.Operation.ADD_VALUE) ? input + strengths.get(strength - 1) : input * (1 + strengths.get(strength - 1));
    }

    public static RelicEntry fromJson(JsonReader reader) {
        return new Gson().fromJson(reader, RelicEntry.class);
    }
}
