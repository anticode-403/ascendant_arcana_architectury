package me.anticode.ascendant_arcana.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaRecipes;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public record EnchantmentRecipe(List<EnchantmentLevelRecipe> levels,
                                Holder<Enchantment> enchantment, int requiredPower) implements Recipe<EnchantingTableInput> {
    @Override
    public boolean matches(EnchantingTableInput inventory, Level level) {
        return false;
    }

    @Override
    public @NotNull ItemStack assemble(EnchantingTableInput recipeInput, HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 1;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull List<EnchantmentLevelRecipe> levels() {
        return levels;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return AArcanaRecipes.ENCHANTMENT_RECIPE_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return AArcanaRecipes.ENCHANTMENT_RECIPE_TYPE.get();
    }

    public record EnchantmentLevelRecipe(IngredientStack scrapStack, IngredientStack primaryIngredientStack,
                                         IngredientStack secondaryIngredientStack, int levelCost) {

        public static final MapCodec<EnchantmentLevelRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(IngredientStack.CODEC.codec().optionalFieldOf("scrap_stack").forGetter(recipe -> Optional.ofNullable(recipe.scrapStack())), IngredientStack.CODEC.codec().optionalFieldOf("primary_ingredient").forGetter(recipe -> Optional.ofNullable(recipe.primaryIngredientStack())), IngredientStack.CODEC.codec().optionalFieldOf("secondary_ingredient").forGetter(recipe -> Optional.ofNullable(recipe.secondaryIngredientStack())), Codec.INT.optionalFieldOf("level_cost", 0).forGetter(EnchantmentLevelRecipe::levelCost)).apply(instance, (scrap, primary, secondary, cost) -> new EnchantmentLevelRecipe(scrap.orElse(null), primary.orElse(null), secondary.orElse(null), cost)));
        public static final StreamCodec<RegistryFriendlyByteBuf, EnchantmentLevelRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(IngredientStack.STREAM_CODEC),
                recipe -> Optional.ofNullable(recipe.scrapStack()),
                ByteBufCodecs.optional(IngredientStack.STREAM_CODEC),
                recipe -> Optional.ofNullable(recipe.primaryIngredientStack()),
                ByteBufCodecs.optional(IngredientStack.STREAM_CODEC),
                recipe -> Optional.ofNullable(recipe.secondaryIngredientStack()),
                ByteBufCodecs.INT,
                EnchantmentLevelRecipe::levelCost,
                (scrap, primary, secondary, cost) -> new EnchantmentLevelRecipe(scrap.orElse(null), primary.orElse(null), secondary.orElse(null), cost)
        );
    }

    public static class Serializer implements RecipeSerializer<EnchantmentRecipe> {
        private static final StreamCodec<RegistryFriendlyByteBuf, Holder<Enchantment>> ENCHANTMENT_STREAM_CODEC = ByteBufCodecs.holderRegistry(Registries.ENCHANTMENT);
        private static final StreamCodec<RegistryFriendlyByteBuf, Holder<Enchantment>> RESOLVED_ENCHANTMENT_STREAM_CODEC = StreamCodec.of((buf, enchantment) -> ENCHANTMENT_STREAM_CODEC.encode(buf, buf.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment.unwrapKey().orElseThrow())), ENCHANTMENT_STREAM_CODEC);
        public static final MapCodec<EnchantmentRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(EnchantmentLevelRecipe.CODEC.codec().listOf().fieldOf("levels").forGetter(EnchantmentRecipe::levels), RegistryFixedCodec.create(Registries.ENCHANTMENT).fieldOf("enchantment").forGetter(EnchantmentRecipe::enchantment), Codec.INT.fieldOf("required_power").forGetter(EnchantmentRecipe::requiredPower)).apply(instance, EnchantmentRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, EnchantmentRecipe> STREAM_CODEC = StreamCodec.composite(
                EnchantmentLevelRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()),
                EnchantmentRecipe::levels,
                RESOLVED_ENCHANTMENT_STREAM_CODEC,
                EnchantmentRecipe::enchantment,
                ByteBufCodecs.INT,
                EnchantmentRecipe::requiredPower,
                EnchantmentRecipe::new
        );

        @Override
        public @NotNull MapCodec<EnchantmentRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, EnchantmentRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
