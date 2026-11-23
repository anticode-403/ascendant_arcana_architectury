package me.anticode.ascendant_arcana.client.emi.recipes;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.emi.AscendantArcanaEmi;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.recipe.EnchantmentRecipe;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EmiEnchantmentLevelRecipe implements EmiRecipe {
    private final ResourceLocation id;
    private final boolean isFinal;
    private final int levelCost;
    private final int level;
    private final int requiredPower;
    private final EmiIngredient scrapStack;
    private final EmiIngredient primaryStack;
    private final EmiIngredient secondaryStack;
    private final Holder<Enchantment> output;
    private final EmiIngredient targets;

    public EmiEnchantmentLevelRecipe(RecipeHolder<EnchantmentRecipe> recipe, EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe, int level) {
        this.id = recipe.id().withPrefix("/").withSuffix("/" + level);
        this.level = level;
        this.output = recipe.value().enchantment();
        this.levelCost = levelRecipe.levelCost();
        this.requiredPower = recipe.value().requiredPower();
        if (levelRecipe.scrapStack() != null) {
            this.scrapStack = EmiIngredient.of(levelRecipe.scrapStack().ingredient(), levelRecipe.scrapStack().count());
        } else scrapStack = null;
        if (levelRecipe.primaryIngredientStack() != null) {
            this.primaryStack = EmiIngredient.of(levelRecipe.primaryIngredientStack().ingredient(), (long)levelRecipe.primaryIngredientStack().count());
        } else primaryStack = null;
        if (levelRecipe.secondaryIngredientStack() != null) {
            this.secondaryStack = EmiIngredient.of(levelRecipe.secondaryIngredientStack().ingredient(), (long)levelRecipe.secondaryIngredientStack().count());
        } else secondaryStack = null;

        this.targets = EmiIngredient.of(BuiltInRegistries.ITEM.stream().filter((item) -> output.value().canEnchant(new ItemStack(item))).map((item) -> EmiStack.of(new ItemStack(item))).toList());
        this.isFinal = recipe.value().levels().size() == level;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return AscendantArcanaEmi.ENCHANTING;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> inputs = new ArrayList<>();
        if (scrapStack != null) inputs.add(scrapStack);
        if (primaryStack != null) inputs.add(primaryStack);
        if (secondaryStack != null) inputs.add(secondaryStack);
        inputs.add(targets);
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        List<EmiStack> outputs = new ArrayList<>();
        for (int i = 0; i + level <= this.output.value().getMaxLevel(); i++) {
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            ItemEnchantments.Mutable itemEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            itemEnchantments.set(output, level + i);
            book.set(DataComponents.STORED_ENCHANTMENTS, itemEnchantments.toImmutable());
            outputs.add(EmiStack.of(book));
            if (!isFinal) break;
        }
        outputs.addAll(targets.getEmiStacks());
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 106;
    }

    @Override
    public int getDisplayHeight() {
        return 27;
    }

    @Override
    public void addWidgets(WidgetHolder widgetHolder) {
        widgetHolder.addSlot(scrapStack, 0, 0);
        EmiIngredient primaryDisplayStack = EmiStack.EMPTY;
        if (primaryStack != null) {
            primaryDisplayStack = primaryStack;
        }
        widgetHolder.addSlot(primaryDisplayStack, 18, 0);
        EmiIngredient secondaryDisplayStack = EmiStack.EMPTY;
        if (secondaryStack != null) {
            secondaryDisplayStack = secondaryStack;
        }
        widgetHolder.addSlot(secondaryDisplayStack, 36, 0);
        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        enchantedBook.enchant(output, level);
        widgetHolder.addTexture(EmiTexture.EMPTY_ARROW, 59, 1);
        widgetHolder.addSlot(EmiStack.of(enchantedBook, 1), 88, 0).recipeContext(this);

        // Enchanting Power
        widgetHolder.addTexture(AscendantArcanaEmi.EMI_SPRITES, 0, 19, 7, 7, 7, 0);
        Component requiredPowerText = Component.literal(String.valueOf(requiredPower));
        widgetHolder.addText(requiredPowerText, 8, 19, 5592405, false);
        List<Component> enchantingPowerTooltip = List.of(
                Component.translatable("gui.emi.ascendant_arcana.enchanting_power")
        );
        widgetHolder.addTooltipText(enchantingPowerTooltip, 0, 19, 20, 8);

        // Enchantment Capacity
        widgetHolder.addTexture(AscendantArcanaEmi.EMI_SPRITES, 27, 19, 9, 7, 14, 0);
        widgetHolder.addText(Component.literal(String.valueOf(AArcanaEnchantmentHelper.getEnchantmentCost(output))), 37, 19, 5592405, false);
        widgetHolder.addTooltipText(List.of(Component.translatable("gui.emi.ascendant_arcana.capacity_cost")), 27, 19, 20, 8);

        // XP
        if (!AscendantArcana.config.disable_xp) {
            widgetHolder.addTexture(AscendantArcanaEmi.EMI_SPRITES, 48, 19, 7, 7, 0, 0);
            List<Component> levelCostTooltip = List.of(
                    Component.translatable("gui.emi.ascendant_arcana.level_cost")
            );
            widgetHolder.addText(Component.literal(String.valueOf(levelCost)), 56, 19, 5592405, false);
            widgetHolder.addTooltipText(levelCostTooltip, 48, 19, 20, 8);
        }
    }
}
