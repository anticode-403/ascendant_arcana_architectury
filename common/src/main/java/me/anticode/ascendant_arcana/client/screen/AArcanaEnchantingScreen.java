package me.anticode.ascendant_arcana.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaRecipes;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.EnchantingScreenRemoveRecipe;
import me.anticode.ascendant_arcana.networking.EnchantingScreenSendRecipe;
import me.anticode.ascendant_arcana.recipe.EnchantmentRecipe;
import me.anticode.ascendant_arcana.screenhandler.AArcanaEnchantingMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AArcanaEnchantingScreen extends AbstractContainerScreen<AArcanaEnchantingMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/gui/container/enchanting_table.png");
    private static final ResourceLocation OVERLAYS = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/gui/container/enchanting_table_elements.png");
    private final List<RecipeHolder<EnchantmentRecipe>> recipes = new ArrayList<>();
    private final List<EnchantmentTile> enchantments = new ArrayList<>();
    private List<Holder<Enchantment>> lastUnlockedTreasures = List.of();
    private LetsGoEnchantingButton enchantingButton;
    private boolean enchantingButtonEnabled;
    private float scrollPosition;
    private int scrollOffset;
    private int maxScrollOffset;
    private boolean scrollerClicked;
    private ItemStack lastItem;
    private int lastImageWidth;
    private int lastImageHeight;
    private int lastPower;
    private int selectedTile;
    private boolean anySelected;
    private boolean updateEnchantments;

    public AArcanaEnchantingScreen(AArcanaEnchantingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
        this.imageWidth = 229;
        this.imageHeight = 218;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics context, float delta, int mouseX, int mouseY) {
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        context.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics context, int mouseX, int mouseY) {
        super.renderLabels(context, mouseX, mouseY);

        ItemStack itemStack = getMenu().getSlot(0).getItem();
        boolean itemChanged = updateRecipes(itemStack);
        boolean update = hasScreenStateChanged(context, itemChanged);
        updateScrollMetrics();

        renderScrollbarAndProgress(context);

        if (itemStack.isEmpty()) {
            renderNoItem(context);
            return;
        }

        renderCapacity(context, itemStack);

        if (update) {
            updateEnchantmentTiles(itemStack, itemChanged);
        }

        renderSelectedEnchantment(context, itemStack, update);
    }

    private boolean updateRecipes(ItemStack itemStack) {
        if (lastItem != null && ItemStack.matches(lastItem, itemStack)) {
            return false;
        }

        recipes.clear();

        if (minecraft == null || minecraft.level == null) {
            lastItem = itemStack.copy();
            return true;
        }

        boolean canEnchantAnyItem = itemStack.is(Items.BOOK) || itemStack.is(Items.ENCHANTED_BOOK);
        for (RecipeHolder<EnchantmentRecipe> recipe : minecraft.level.getRecipeManager().getAllRecipesFor(AArcanaRecipes.ENCHANTMENT_RECIPE_TYPE.get())) {
            if (!itemStack.isEmpty() && (canEnchantAnyItem || recipe.value().enchantment().value().canEnchant(itemStack))) {
                recipes.add(recipe);
            }
        }

        recipes.sort(Comparator
                .<RecipeHolder<EnchantmentRecipe>>comparingInt(recipe -> recipe.value().enchantment().value().getWeight())
                .reversed()
                .thenComparing(recipe -> recipe.value().enchantment().is(EnchantmentTags.TREASURE))
                .thenComparing(recipe -> recipe.value().enchantment().value().description().getString()));

        lastItem = itemStack.copy();
        return true;
    }

    private boolean hasScreenStateChanged(GuiGraphics context, boolean itemChanged) {
        boolean update = itemChanged;

        if (lastImageHeight != context.guiHeight() || lastImageWidth != context.guiWidth()) {
            update = true;
            lastImageWidth = context.guiWidth();
            lastImageHeight = context.guiHeight();
        }

        if (getMenu().getEnchantmentPower() != lastPower) {
            update = true;
            lastPower = getMenu().getEnchantmentPower();
        }

        if (!lastUnlockedTreasures.equals(getMenu().getUnlockedTreasures())) {
            update = true;
            lastUnlockedTreasures = List.copyOf(getMenu().getUnlockedTreasures());
        }

        if (updateEnchantments) {
            update = true;
            updateEnchantments = false;
        }

        return update;
    }

    private void updateScrollMetrics() {
        maxScrollOffset = Math.max(0, recipes.size() * 19 - 122);
        scrollPosition = Mth.clamp(scrollPosition, 0.0F, 1.0F);
        scrollOffset = Mth.floor(maxScrollOffset * scrollPosition);
    }

    private void renderScrollbarAndProgress(GuiGraphics context) {
        boolean hasScrollableRecipes = recipes.size() > 6;
        int scrollOffset = (int) (94.0F * scrollPosition);
        context.blit(OVERLAYS, 153, 9 + scrollOffset, hasScrollableRecipes ? 0 : 6, 0, 6, 27);

        int progress = getEnchantingProgress(lastPower);
        context.blit(OVERLAYS, 64, 8 + (123 - progress), 89, 135 - progress, 5, progress);
    }

    private int getEnchantingProgress(int power) {
        int uncommonPower = AscendantArcana.config.uncommon_enchanting_power;
        int rarePower = AscendantArcana.config.rare_enchanting_power;
        int veryRarePower = AscendantArcana.config.very_rare_enchanting_power;

        if (power >= veryRarePower) {
            return 123;
        }

        if (power >= rarePower) {
            int range = veryRarePower - rarePower;
            if (range <= 0) {
                return 123;
            }

            return 82 + Mth.floor((float) (power - rarePower) / range * 41.0F);
        }

        if (power >= uncommonPower) {
            int range = rarePower - uncommonPower;
            if (range <= 0) {
                return 82;
            }

            return 41 + Mth.floor((float) (power - uncommonPower) / range * 41.0F);
        }

        if (uncommonPower <= 0) {
            return 0;
        }

        return Mth.floor((float) power / uncommonPower * 41.0F);
    }

    private void renderCapacity(GuiGraphics context, ItemStack stack) {
        int maxCapacity = AArcanaEnchantmentHelper.getEnchantmentCapacity(stack);
        int usedCapacity = AArcanaEnchantmentHelper.getEnchantmentUsage(stack);
        float capacityRatio = maxCapacity > 0 ? (float) usedCapacity / maxCapacity : 0.0F;
        capacityRatio = Mth.clamp(capacityRatio, 0.0F, 1.0F);

        int filledHeight = Mth.floor(32.0F * capacityRatio);
        context.blit(OVERLAYS, 11, 85 - filledHeight, 84, 44 - Mth.floor(31.0F * capacityRatio), 5, filledHeight);
    }

    private void updateEnchantmentTiles(ItemStack itemStack, boolean itemChanged) {
        boolean partialUpdate = !itemChanged && anySelected;

        if (partialUpdate) {
            partialClearEnchantments();
        } else {
            clearEnchantments();
        }

        scrollPosition = 0.0F;
        updateScrollMetrics();

        if (recipes.isEmpty()) {
            return;
        }

        for (int index = 0; index < recipes.size(); index++) {
            addEnchantment(recipes.get(index), leftPos + 68, topPos + 8 + (index * 19), index);
        }

        if (partialUpdate) {
            validateSelectedEnchantment(itemStack);
        }
    }

    private void validateSelectedEnchantment(ItemStack itemStack) {
        if (selectedTile < 0 || selectedTile >= enchantments.size() || selectedTile >= recipes.size()) {
            clearSelectionOnServer();
            return;
        }

        Holder<Enchantment> enchantment = enchantments.get(selectedTile).recipeHolder.value().enchantment();
        ItemEnchantments itemEnchantments = AArcanaEnchantmentHelper.getEnchantments(itemStack);

        if (itemEnchantments != null
                && itemEnchantments.getLevel(enchantment) >= enchantment.value().getMaxLevel()) {
            clearSelectionOnServer();
        }
    }

    private void clearSelectionOnServer() {
        anySelected = false;
        selectedTile = 0;
        NetworkManager.sendToServer(new EnchantingScreenRemoveRecipe(getMenu().containerId));
    }

    private void renderSelectedEnchantment(GuiGraphics context, ItemStack stack, boolean update) {
        if (!anySelected || enchantments.isEmpty() || selectedTile < 0
                || selectedTile >= enchantments.size() || selectedTile >= recipes.size()) {
            removeEnchantingButton();
            renderEmptySelection(context, stack);
            return;
        }

        EnchantmentTile tile = enchantments.get(selectedTile);
        EnchantmentRecipe recipe = tile.recipeHolder.value();
        EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe = tile.levelRecipe;
        boolean withinCapacity = AArcanaEnchantmentHelper.testEnchantmentCost(
                stack, AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()));

        renderSelectionStatus(context, tile, recipe, withinCapacity);

        context.pose().pushPose();
        context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);

        renderSelectedEnchantmentText(context, tile, recipe, levelRecipe, withinCapacity);
        context.pose().popPose();

        if (canEnchant(tile, withinCapacity)) {
            updateEnchantingButton(tile, levelRecipe, update);
        } else {
            removeEnchantingButton();
        }
    }

    private void renderSelectionStatus(
            GuiGraphics context,
            EnchantmentTile tile,
            EnchantmentRecipe recipe,
            boolean withinCapacity
    ) {
        int panelX = 161;
        int panelY = 9;

        if (canEnchant(tile, withinCapacity)) {
            if (isXpDisabled()) {
                context.blit(OVERLAYS, panelX + 1, panelY + 105, 12, 8, 9, 7);
            } else {
                int experienceTexture = getMenu().player.experienceLevel < tile.levelRecipe.levelCost() ? 19 : 12;
                int experienceWidth = experienceTexture == 19 ? 6 : 7;
                context.blit(OVERLAYS, panelX + 2, panelY + 105, experienceTexture, 0, experienceWidth, 7);
                context.blit(OVERLAYS, panelX + 1, panelY + 113, 12, 8, 9, 7);
            }
            return;
        }

        if (anySelected && (tile.locked || !withinCapacity || tile.incompatible)) {
            context.blit(OVERLAYS, panelX + 2, panelY + 47, 135, 0, 56, 57);
            context.pose().pushPose();
            context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
            context.drawWordWrap(font, getSelectionRestriction(tile, recipe, withinCapacity),
                    326, 218, 112, 5592405);
            context.pose().popPose();
        } else {
            context.blit(OVERLAYS, panelX + 2, panelY + 47, 191, 0, 56, 57);
        }
    }

    private MutableComponent getSelectionRestriction(
            EnchantmentTile tile,
            EnchantmentRecipe recipe,
            boolean withinCapacity
    ) {
        if (recipe.enchantment().is(EnchantmentTags.TREASURE) && tile.locked) {
            return Component.translatable("gui.enchanting.treasure");
        }
        if (recipe.requiredPower() > getMenu().getEnchantmentPower() && tile.locked) {
            return Component.translatable("gui.enchanting.low_level");
        }
        if (!withinCapacity) {
            return Component.translatable("gui.enchanting.max_capacity");
        }
        if (tile.incompatible) {
            return Component.translatable("gui.enchanting.incompatible");
        }
        return Component.empty();
    }

    private void renderSelectedEnchantmentText(
            GuiGraphics context,
            EnchantmentTile tile,
            EnchantmentRecipe recipe,
            EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe,
            boolean withinCapacity
    ) {
        int panelX = 322;
        int panelY = 18;
        int panelWidth = 112;

        MutableComponent title = recipe.enchantment().value().description().plainCopy()
                .withStyle(ChatFormatting.UNDERLINE);
        ResourceLocation enchantmentId = recipe.enchantment().unwrapKey().orElseThrow().location();
        MutableComponent description = Component.translatable(
                "enchantment." + enchantmentId.getNamespace() + "." + enchantmentId.getPath() + ".desc");

        if (tile.locked) {
            title.withStyle(ChatFormatting.OBFUSCATED);
            description.withStyle(ChatFormatting.OBFUSCATED);
        }

        context.drawCenteredString(font, title, panelX + panelWidth / 2, panelY + 2, 16777215);
        context.drawWordWrap(font, description, panelX + 2, panelY + 14, panelWidth, 5592405);

        if (!canEnchant(tile, withinCapacity)) {
            return;
        }

        ItemStack scrapStack = getMenu().getSlot(1).getItem();
        ItemStack primaryStack = getMenu().getSlot(2).getItem();
        ItemStack secondaryStack = getMenu().getSlot(3).getItem();

        if (!tile.bypassScrap && levelRecipe.scrapStack() != null) {
            renderIngredientCost(context, levelRecipe.scrapStack().ingredient(), levelRecipe.scrapStack().count(),
                    scrapStack, panelX + 42, panelY + 102);
        }
        if (levelRecipe.primaryIngredientStack() != null) {
            renderIngredientCost(context, levelRecipe.primaryIngredientStack().ingredient(),
                    levelRecipe.primaryIngredientStack().count(), primaryStack, panelX + 42, panelY + 138);
        }
        if (levelRecipe.secondaryIngredientStack() != null) {
            renderIngredientCost(context, levelRecipe.secondaryIngredientStack().ingredient(),
                    levelRecipe.secondaryIngredientStack().count(), secondaryStack, panelX + 42, panelY + 174);
        }

        int enchantmentCost = AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment());
        if (isXpDisabled()) {
            drawOutlinedCost(context, enchantmentCost, panelX + 14, panelY + 216, 16733525);
        } else {
            drawOutlinedCost(context, levelRecipe.levelCost(), panelX + 12, panelY + 216, 5635925);
            drawOutlinedCost(context, enchantmentCost, panelX + 14, panelY + 232, 16733525);
        }
    }

    private void renderIngredientCost(
            GuiGraphics context,
            Ingredient ingredient,
            int count,
            ItemStack inventoryStack,
            int x,
            int y
    ) {
        int color = ingredient.test(inventoryStack) ? 16777215 : 11141120;
        ItemStack[] matchingItems = ingredient.getItems();
        Component itemName = matchingItems.length == 0
                ? Component.empty()
                : Component.translatable(matchingItems[0].getDescriptionId());
        Component cost = Component.translatable("gui.enchanting.item_cost", count, itemName);
        context.drawWordWrap(font, cost, x, y, 76, color);
    }

    private void drawOutlinedCost(
            GuiGraphics context,
            int cost,
            int x,
            int y,
            int color
    ) {
        font.drawInBatch8xOutline(Component.literal(String.valueOf(cost)).getVisualOrderText(), x, y, color, 0, context.pose().last().pose(), context.bufferSource(), 15728880);
    }

    private void updateEnchantingButton(
            EnchantmentTile tile,
            EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe,
            boolean update
    ) {
        boolean buttonEnabled = isXpDisabled()
                || levelRecipe.levelCost() <= getMenu().player.experienceLevel;

        if (!tile.bypassScrap && levelRecipe.scrapStack() != null) {
            buttonEnabled &= levelRecipe.scrapStack().test(getMenu().getSlot(1).getItem());
        }
        if (levelRecipe.primaryIngredientStack() != null) {
            buttonEnabled &= levelRecipe.primaryIngredientStack().test(getMenu().getSlot(2).getItem());
        }
        if (levelRecipe.secondaryIngredientStack() != null) {
            buttonEnabled &= levelRecipe.secondaryIngredientStack().test(getMenu().getSlot(3).getItem());
        }

        if (enchantingButton != null && (update || enchantingButtonEnabled != buttonEnabled)) {
            removeEnchantingButton();
        }

        if (enchantingButton == null) {
            enchantingButtonEnabled = buttonEnabled;
            enchantingButton = new LetsGoEnchantingButton(leftPos + 193, topPos + 116, buttonEnabled);
            addRenderableWidget(enchantingButton);
        }
    }

    private boolean canEnchant(EnchantmentTile tile, boolean withinCapacity) {
        return anySelected && !tile.locked && !tile.maxLevel && withinCapacity && !tile.incompatible;
    }

    private boolean isXpDisabled() {
        return AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp;
    }

    private void renderEmptySelection(GuiGraphics context, ItemStack itemStack) {
        context.blit(OVERLAYS, 163, 56, 191, 0, 56, 57);
        context.pose().pushPose();
        context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
        renderEmptySelectionText(context, itemStack);
        context.pose().popPose();
    }

    private void renderEmptySelectionText(GuiGraphics context, ItemStack itemStack) {
        context.drawCenteredString(font, Component.translatable(itemStack.getDescriptionId()).withStyle(ChatFormatting.UNDERLINE), 378, 20, 16777215);
        context.drawWordWrap(font, Component.translatable("gui.enchanting.no_selection_body"), 324, 32, 112, 5592405);
    }

    private void renderNoItem(GuiGraphics context) {
        removeEnchantingButton();
        if (!enchantments.isEmpty() || anySelected) {
            clearEnchantments();
        }

        context.blit(OVERLAYS, 163, 56, 191, 0, 56, 57);
        context.pose().pushPose();
        context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
        context.drawCenteredString(font, Component.translatable("gui.enchanting.no_item_title").withStyle(ChatFormatting.UNDERLINE), 378, 20, 16777215);
        context.drawWordWrap(font, Component.translatable("gui.enchanting.no_item_body"), 324, 32, 112, 5592405);
        context.pose().popPose();
    }

    private void removeEnchantingButton() {
        if (enchantingButton != null) {
            removeWidget(enchantingButton);
            enchantingButton = null;
        }
    }

    private ItemStack createDisplayStack(Ingredient ingredient, int count) {
        ItemStack[] matchingItems = ingredient.getItems();
        return matchingItems.length == 0 ? ItemStack.EMPTY : new ItemStack(matchingItems[0].getItem(), count);
    }

    private void renderIngredientIcon(GuiGraphics context, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            context.renderItem(stack, x, y);
            context.renderItemDecorations(font, stack, x, y);
        }
    }

    public void addEnchantment(RecipeHolder<EnchantmentRecipe> recipeHolder, int buttonX, int buttonY, int i) {
        EnchantmentRecipe recipe = recipeHolder.value();
        boolean locked = false;
        boolean unlocked = getMenu().unlockedTreasures.contains(recipe.enchantment());
        if (getMenu().enchantmentPower[0] < recipe.requiredPower()) locked = true;
        if (!locked && recipe.enchantment().is(EnchantmentTags.TREASURE) && !unlocked) locked = true;
        ItemEnchantments appliedEnchantments = AArcanaEnchantmentHelper.getEnchantments(lastItem);
        boolean hasAppliedEnchantments = appliedEnchantments != null && !appliedEnchantments.isEmpty();
        boolean incompatible = hasAppliedEnchantments && !EnchantmentHelper.isEnchantmentCompatible(appliedEnchantments.keySet(), recipe.enchantment());
        EnchantmentRecipe.EnchantmentLevelRecipe enchantmentLevelRecipe;
        int appliedLevel = hasAppliedEnchantments ? appliedEnchantments.getLevel(recipe.enchantment()) : 0;
        if (appliedLevel > 0) {
            incompatible = false;
            int levelIndex = Math.min(appliedLevel, recipe.levels().size() - 1);
            enchantmentLevelRecipe = recipe.levels().get(levelIndex);
        } else {
            enchantmentLevelRecipe = recipe.levels().get(0);
        }
        EnchantmentTile tile = new EnchantmentTile(recipeHolder, enchantmentLevelRecipe, buttonX, buttonY, i, locked, incompatible, unlocked && AscendantArcana.config.books_remove_scrap_cost);
        enchantments.add(tile);
        addRenderableOnly(tile);
    }

    public void partialClearEnchantments() {
        for (EnchantmentTile tile : enchantments) {
            removeWidget(tile);
        }
        enchantments.clear();
    }

    public void clearEnchantments() {
        partialClearEnchantments();
        selectedTile = 0;
        anySelected = false;
    }

    @Override
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        renderBackground(drawContext, mouseX, mouseY, delta);
        super.render(drawContext, mouseX, mouseY, delta);
        renderTooltip(drawContext, mouseX, mouseY);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (EnchantmentTile tile : enchantments) {
                if (tile.visible && tile.active
                        && tile.getHeight() > 0
                        && tile.clicked(mouseX, mouseY)) {
                    tile.onPress();
                    return true;
                }
            }
        }

        scrollerClicked = false;

        if (recipes.size() > 6) {
            int x = leftPos + 152;
            int y = topPos + 8;

            if (mouseX >= x && mouseX < x + 9
                    && mouseY >= y && mouseY < y + 123) {
                scrollerClicked = true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.scrollerClicked && recipes.size() > 6) {
            int j = this.topPos + 9;
            int k = j + 121;
            this.scrollPosition = ((float) mouseY - j - 7.5F) / ((k - j) - 15.0F);
            this.scrollPosition = Mth.clamp(this.scrollPosition, 0.0F, 1.0F);
            updateScrollMetrics();
            return true;
        } else {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
    }

    @Override
    public boolean mouseReleased(double d, double e, int i) {
        scrollerClicked = false;
        return super.mouseReleased(d, e, i);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double other, double amount) {
        if (recipes.size() > 6) {
            int recipeSize = recipes.size();
            float scrollDelta = (float) amount / -recipeSize;
            this.scrollPosition = Mth.clamp(this.scrollPosition + scrollDelta, 0.0F, 1.0F);
            updateScrollMetrics();
        }

        return true;
    }

    private class EnchantmentTile extends AbstractButton {
        private final RecipeHolder<EnchantmentRecipe> recipeHolder;
        private final EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe;
        private final ItemStack scrapDisplayStack;
        private final ItemStack primaryDisplayStack;
        private final ItemStack secondaryDisplayStack;
        private final int i;
        private final Component enchantmentText;
        private final Component levelText;
        private final int enchantmentCost;
        protected boolean locked;
        protected boolean maxLevel = false;
        protected boolean incompatible = false;
        protected boolean bypassScrap = false;

        public EnchantmentTile(RecipeHolder<EnchantmentRecipe> recipeHolder, EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe, int x, int y, int i, boolean locked, boolean incompatible, boolean bypassScrap) {
            super(x, y, 84, 19, recipeHolder.value().enchantment().value().description());
            EnchantmentRecipe recipe = recipeHolder.value();
            this.locked = locked;
            this.incompatible = incompatible;
            this.bypassScrap = bypassScrap;
            this.i = i;
            this.recipeHolder = recipeHolder;
            this.levelRecipe = levelRecipe;
            this.scrapDisplayStack = !bypassScrap && levelRecipe.scrapStack() != null ? createDisplayStack(levelRecipe.scrapStack().ingredient(), levelRecipe.scrapStack().count()) : ItemStack.EMPTY;
            this.primaryDisplayStack = levelRecipe.primaryIngredientStack() != null ? createDisplayStack(levelRecipe.primaryIngredientStack().ingredient(), levelRecipe.primaryIngredientStack().count()) : ItemStack.EMPTY;
            this.secondaryDisplayStack = levelRecipe.secondaryIngredientStack() != null ? createDisplayStack(levelRecipe.secondaryIngredientStack().ingredient(), levelRecipe.secondaryIngredientStack().count()) : ItemStack.EMPTY;
            ItemEnchantments enchants = AArcanaEnchantmentHelper.getEnchantments(lastItem);
            int appliedLevel = enchants == null ? 0 : enchants.getLevel(recipe.enchantment());
            int maxLevel = recipe.enchantment().value().getMaxLevel();
            this.maxLevel = appliedLevel >= maxLevel;
            this.enchantmentCost = AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment());

            MutableComponent enchantmentText = fitTileText(recipe.enchantment().value().description());
            if (locked) enchantmentText.withStyle(ChatFormatting.OBFUSCATED);
            this.enchantmentText = enchantmentText;

            if (locked) {
                this.levelText = null;
            } else if (this.maxLevel && !incompatible) {
                this.levelText = fitTileText(Component.translatable("gui.enchanting.max_level"));
            } else {
                this.levelText = fitTileText(Component.translatable("gui.enchanting.level", Component.translatable("enchantment.level." + (appliedLevel + 1)), Component.translatable("enchantment.level." + maxLevel)));
            }
        }

        private MutableComponent fitTileText(Component text) {
            int maxWidth = 92;
            if (font.width(text) <= maxWidth) return text.copy();
            String suffix = "...";
            return Component.literal(font.plainSubstrByWidth(text.getString(), maxWidth - font.width(suffix))).append(suffix);
        }

        @Override
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            if (getVisibleHeight() == 0) return;

            int x = getX();
            int y = getY();
            int v = 27;
            if (selectedTile == i && anySelected) v += 57;
            if (locked || incompatible) v += 19;
            else if (maxLevel) v += 38;

            context.flush();
            context.enableScissor(leftPos + 68, topPos + 8, leftPos + 152, topPos + 130);
            context.blit(OVERLAYS, x, y, 0, v, width, height);

            boolean xpDisabled = isXpDisabled();
            if (!locked && !maxLevel) {
                if (xpDisabled) {
                    context.blit(OVERLAYS, x + 74, y + 11, 12, 8, 9, 7);
                } else {
                    if (levelRecipe.levelCost() > getMenu().player.experienceLevel) {
                        context.blit(OVERLAYS, x + 76, y + 11, 19, 0, 6, 7);
                    } else {
                        context.blit(OVERLAYS, x + 76, y + 11, 12, 0, 7, 7);
                    }
                    context.blit(OVERLAYS, x + 66, y + 11, 12, 8, 9, 7);
                }
            }

            context.pose().pushPose();
            context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
            Matrix4f positionMatrix = context.pose().last().pose();
            int scaledX = x * 2;
            int scaledY = y * 2;

            font.drawInBatch(enchantmentText, scaledX + 12, scaledY + 4, 5592405, false, positionMatrix, context.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            if (levelText != null) font.drawInBatch(levelText, scaledX + 12, scaledY + 14, 5592405, false, positionMatrix, context.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            if (!maxLevel && !locked && !incompatible) {
                int itemX = scaledX + 108;
                int itemY = scaledY + 4;
                renderIngredientIcon(context, scrapDisplayStack, itemX, itemY);
                renderIngredientIcon(context, primaryDisplayStack, itemX + 20, itemY);
                renderIngredientIcon(context, secondaryDisplayStack, itemX + 40, itemY);

                if (xpDisabled) {
                    drawOutlinedCost(context, enchantmentCost, scaledX + 166 - font.width(String.valueOf(enchantmentCost)), scaledY + 28, 16733525);
                } else {
                    int levelCost = levelRecipe.levelCost();
                    drawOutlinedCost(context, levelCost, scaledX + 166 - font.width(String.valueOf(levelCost)), scaledY + 28, 5635925);
                    drawOutlinedCost(context, enchantmentCost, scaledX + 150 - font.width(String.valueOf(enchantmentCost)), scaledY + 28, 16733525);
                }
            }

            context.pose().popPose();
            context.flush();
            context.disableScissor();
        }

        private int getVisibleHeight() {
            int visibleTop = Math.max(getY(), topPos + 8);
            int visibleBottom = Math.min(getY() + height, topPos + 130);
            return Math.max(0, visibleBottom - visibleTop);
        }

        @Override
        public int getY() {
            return super.getY() - scrollOffset;
        }

        @Override
        protected boolean clicked(double mouseX, double mouseY) {
            return this.active && this.visible && mouseX >= getX() && mouseX < getX() + width && mouseY >= Math.max(getY(), topPos + 8) && mouseY < Math.min(getY() + height, topPos + 130);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

        }

        @Override
        public void onPress() {
            if (getVisibleHeight() == 0) return;
            if (selectedTile == i && anySelected) {
                selectedTile = 0;
                anySelected = false;
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                NetworkManager.sendToServer(new EnchantingScreenRemoveRecipe(getMenu().containerId));
            } else {
                selectedTile = i;
                anySelected = true;
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                NetworkManager.sendToServer(new EnchantingScreenSendRecipe(getMenu().containerId, recipeHolder.id()));
            }
        }
    }

    private class LetsGoEnchantingButton extends AbstractButton {
        private final boolean enabled;

        public LetsGoEnchantingButton(int x, int y, boolean enabled) {
            super(x, y, 26, 12, Component.translatable("gui.enchanting.enchant"));
            this.enabled = enabled;
        }

        @Override
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            int u = 83;
            if (!enabled) u = 109;
            context.blit(OVERLAYS, getX(), getY(), u, 0, getWidth(), getHeight());
            context.pose().pushPose();
            context.pose().last().pose().scale(0.5F);
            context.drawCenteredString(font, getTitle(), (getX() + 13) * 2, (getY() + 4) * 2, 16777215);
            context.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

        }

        @Override
        public void onPress() {
            if (!enabled) return;
            assert minecraft != null;
            assert minecraft.gameMode != null;
            updateEnchantments = true;
            minecraft.gameMode.handleInventoryButtonClick(getMenu().containerId, 0);
        }
    }
}