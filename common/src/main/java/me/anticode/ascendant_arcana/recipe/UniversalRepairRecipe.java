package me.anticode.ascendant_arcana.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record UniversalRepairRecipe(Ingredient ingredient, float repairAmount,
                                    boolean addition) implements Recipe<AnvilInput> {

    @Override
    public boolean matches(AnvilInput container, Level level) {
        return false;
    }

    @Override
    public @NotNull ItemStack assemble(AnvilInput container, HolderLookup.Provider registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int i, int j) {
        return false;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.Provider registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return AArcanaRecipes.REPAIR_RECIPE_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return AArcanaRecipes.REPAIR_RECIPE_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<UniversalRepairRecipe> {
        public static final MapCodec<UniversalRepairRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Ingredient.CODEC.fieldOf("ingredient").forGetter(UniversalRepairRecipe::ingredient), Codec.FLOAT.fieldOf("repair_amount").forGetter(UniversalRepairRecipe::repairAmount), Codec.BOOL.fieldOf("addition").forGetter(UniversalRepairRecipe::addition)).apply(instance, UniversalRepairRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, UniversalRepairRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC,
                UniversalRepairRecipe::ingredient,
                ByteBufCodecs.FLOAT,
                UniversalRepairRecipe::repairAmount,
                ByteBufCodecs.BOOL,
                UniversalRepairRecipe::addition,
                UniversalRepairRecipe::new
        );

        @Override
        public @NotNull MapCodec<UniversalRepairRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, UniversalRepairRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
