package me.anticode.ascendant_arcana.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaItems;
import me.anticode.ascendant_arcana.init.AArcanaRecipes;
import me.anticode.ascendant_arcana.item.RelicItem;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class RelicCraftingRecipe extends CustomRecipe {
    public final String group;
    public final int strength;
    public final ResourceLocation relic;
    public final NonNullList<Ingredient> input;

    public RelicCraftingRecipe(String group, CraftingBookCategory category, int strength, ResourceLocation relic, NonNullList<Ingredient> input) {
        super(category);
        this.group = group;
        this.strength = strength;
        this.relic = relic;
        this.input = input;
    }

    @Override
    public @NotNull String getGroup() {
        return this.group;
    };

    @Override
    public boolean matches(CraftingInput inventory, Level level) {
        int i = 0;
        Map<Item, Integer> inputs = new HashMap<>();

        for (int j = 0; j < inventory.size(); ++j) {
            ItemStack itemStack = inventory.getItem(j);
            if (!itemStack.isEmpty()) {
                ++i;
                for (Ingredient ingredient : input) {
                    if (ingredient.test(itemStack)) {
                        Item item = itemStack.getItem();
                        if (itemStack.is(AArcanaItems.RELIC.get())) {
                            if (RelicItem.getRelicType(itemStack) == RelicRegistry.get(relic) && RelicItem.getRelicStrength(itemStack) == strength - 1) {
                                if (inputs.containsKey(item)) {
                                    inputs.put(item, inputs.get(item) + 1);
                                } else inputs.put(item, 1);
                            }
                        } else {
                            if (inputs.containsKey(item)) {
                                inputs.put(item, inputs.get(item) + 1);
                            } else inputs.put(item, 1);
                        }
                        break;
                    }
                }
            }
        }
        if (i == input.size()) {
            boolean matches = true;
            Map<Item, Integer> countedIngredients = new HashMap<>();
            for (Ingredient ingredient : input) {
                Item item = ingredient.getItems()[0].getItem();
                if (countedIngredients.containsKey(item)) {
                    countedIngredients.put(item, countedIngredients.get(item) + 1);
                } else countedIngredients.put(item, 1);
            }
            for (Map.Entry<Item, Integer> entry : countedIngredients.entrySet()) {
                boolean matchesAny = false;
                for (Map.Entry<Item, Integer> item : inputs.entrySet()) {
                    if (entry.getKey() == item.getKey()) {
                        if (Objects.equals(item.getValue(), entry.getValue())) {
                            matchesAny = true;
                            break;
                        }
                    }
                }
                if (!matchesAny) {
                    matches = false;
                    break;
                }
            }
            return matches;
        }
        return false;
    }

    @Override
    public @NotNull ItemStack assemble(CraftingInput recipeInput, HolderLookup.Provider provider) {
        return getOutput();
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.Provider provider) {
        return getOutput();
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return input;
    }

    public ItemStack getOutput() {
        ItemStack itemStack = new ItemStack(AArcanaItems.RELIC.get());
        RelicContents relics = new RelicContents(List.of(new RelicContents.RelicInstance(RelicRegistry.get(relic), strength)));
        itemStack.set(AArcanaDataComponents.STORED_RELICS.get(), relics);
        return itemStack;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= input.size();
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return AArcanaRecipes.RELIC_CRAFTING_RECIPE_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<RelicCraftingRecipe> {
        public static final MapCodec<RelicCraftingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Codec.STRING.fieldOf("group").forGetter(recipe -> recipe.group), CraftingBookCategory.CODEC.fieldOf("category").forGetter(RelicCraftingRecipe::category), Codec.INT.fieldOf("strength").forGetter(relic -> relic.strength), ResourceLocation.CODEC.fieldOf("relic").forGetter(recipe -> recipe.relic), Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").flatXmap((list) -> {
            Ingredient[] ingredients = list.stream().filter((ingredient) -> !ingredient.isEmpty()).toArray(Ingredient[]::new);
            if (ingredients.length == 0) {
                return DataResult.error(() -> "No ingredients for shapeless recipe");
            } else {
                return ingredients.length > 9 ? DataResult.error(() -> "Too many ingredients for shapeless recipe") : DataResult.success(NonNullList.of(Ingredient.EMPTY, ingredients));
            }
        }, DataResult::success).forGetter(recipe -> recipe.input)).apply(instance, RelicCraftingRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, RelicCraftingRecipe> STREAM_CODEC = StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public @NotNull MapCodec<RelicCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, RelicCraftingRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        public static @NotNull RelicCraftingRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
            String group = buf.readUtf();
            CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
            int strength = buf.readInt();
            ResourceLocation relic = buf.readResourceLocation();
            int i = buf.readVarInt();

            NonNullList<Ingredient> list = NonNullList.withSize(i, Ingredient.EMPTY);
            list.replaceAll(ignored -> Ingredient.CONTENTS_STREAM_CODEC.decode(buf));

            return new RelicCraftingRecipe(group, category, strength, relic, list);
        }

        public static void toNetwork(RegistryFriendlyByteBuf buf, RelicCraftingRecipe recipe) {
            buf.writeUtf(recipe.group);
            buf.writeEnum(recipe.category());
            buf.writeInt(recipe.strength);
            buf.writeResourceLocation(recipe.relic);
            buf.writeVarInt(recipe.input.size());

            for (Ingredient ingredient : recipe.input) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient);
            }
        }
    }
}
