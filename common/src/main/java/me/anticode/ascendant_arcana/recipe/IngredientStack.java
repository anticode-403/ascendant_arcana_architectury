package me.anticode.ascendant_arcana.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.function.Predicate;

public record IngredientStack(Ingredient ingredient, int count) implements Predicate<ItemStack> {
    public static final MapCodec<IngredientStack> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Ingredient.CODEC.fieldOf("ingredient").forGetter(IngredientStack::ingredient), Codec.INT.fieldOf("count").forGetter(IngredientStack::count)).apply(instance, IngredientStack::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, IngredientStack> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC,
            IngredientStack::ingredient,
            ByteBufCodecs.INT,
            IngredientStack::count,
            IngredientStack::new
    );

    @Override
    public boolean test(ItemStack itemStack) {
        return ingredient.test(itemStack) && count <= itemStack.getCount();
    }

    public static IngredientStack of(ItemLike item) {
        return new IngredientStack(Ingredient.of(item), 1);
    }

    public static IngredientStack of(TagKey<Item> tag) {
        return new IngredientStack(Ingredient.of(tag), 1);
    }

    public static IngredientStack of(ItemLike item, int count) {
        return new IngredientStack(Ingredient.of(item), count);
    }

    public static IngredientStack of(TagKey<Item> tag, int count) {
        return new IngredientStack(Ingredient.of(tag), count);
    }
}
