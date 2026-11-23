package me.anticode.ascendant_arcana.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaRecipes;
import me.anticode.ascendant_arcana.init.AArcanaTags;
import me.anticode.ascendant_arcana.item.RelicItem;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicEntry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record InfusionRecipe(Holder<Item> template, int maxTier) implements SmithingRecipe {

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        if (AscendantArcana.config.anvil_relics) return false;
        return stack.is(template);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        if (AscendantArcana.config.anvil_relics) return false;
        if (stack.is(AArcanaTags.Items.INFUSION_BLACKLIST)) return false;
        if (stack.isEnchantable() || stack.isDamageableItem() || stack.getItem() instanceof ArmorItem || stack.getItem() instanceof TieredItem || stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof TridentItem) {
            if (!stack.has(AArcanaDataComponents.RELICS.get())) return true;
            return stack.get(AArcanaDataComponents.RELICS.get()).size() < RelicHelper.getRelicCapacity(stack);
        }
        return false;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        if (AscendantArcana.config.anvil_relics) return false;
        return stack.is(AArcanaTags.Items.RELICS) && RelicItem.getRelicStrength(stack) <= maxTier;
    }

    @Override
    public boolean matches(SmithingRecipeInput recipeInput, Level level) {
        if (AscendantArcana.config.anvil_relics) return false;
        if (!(this.isTemplateIngredient(recipeInput.getItem(0)) && this.isBaseIngredient(recipeInput.getItem(1)) && this.isAdditionIngredient(recipeInput.getItem(2))))
            return false;
        ItemStack baseStack = recipeInput.getItem(1);
        ItemStack relicStack = recipeInput.getItem(2);
        return matches(baseStack, relicStack);
    }

    public boolean matches(ItemStack baseStack, ItemStack relicStack) {
        if (AscendantArcana.config.anvil_relics) return false;
        return RelicHelper.canApplyRelic(baseStack, relicStack);
    }

    public ItemStack getOutput(ItemStack baseStack, ItemStack relicStack) {
        ItemStack newStack = baseStack.copy();
        int relicStrength = RelicItem.getRelicStrength(relicStack);
        RelicEntry relicType = RelicItem.getRelicType(relicStack);
        RelicHelper.infuseRelic(newStack, relicType, relicStrength);
        return newStack;
    }

    @Override
    public @NotNull ItemStack assemble(SmithingRecipeInput recipeInput, HolderLookup.Provider provider) {
        return getOutput(recipeInput.getItem(1), recipeInput.getItem(2));
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return AArcanaRecipes.INFUSION_RECIPE_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<InfusionRecipe> {
        public static final MapCodec<InfusionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(RegistryFixedCodec.create(Registries.ITEM).fieldOf("template_id").forGetter(InfusionRecipe::template), Codec.INT.fieldOf("max_tier").forGetter(InfusionRecipe::maxTier)).apply(instance, InfusionRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, InfusionRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.holderRegistry(Registries.ITEM),
                InfusionRecipe::template,
                ByteBufCodecs.INT,
                InfusionRecipe::maxTier,
                InfusionRecipe::new
        );

        @Override
        public @NotNull MapCodec<InfusionRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, InfusionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
