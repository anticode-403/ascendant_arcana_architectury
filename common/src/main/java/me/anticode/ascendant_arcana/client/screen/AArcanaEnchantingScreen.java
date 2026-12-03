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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private int unlockedTreasuresSize;
    private LetsGoEnchantingButton enchantingButton;
    private boolean enchantingButtonEnabled;
    private float scrollPosition;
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
    protected void init() {
        super.init();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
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
        boolean update = false;
        boolean partialUpdate = true;
        ItemStack itemStack = getMenu().getSlot(0).getItem();
        if (lastItem == null || !ItemStack.matches(lastItem, itemStack)) {
            update = true;
            partialUpdate = false;
            recipes.clear();
            assert minecraft != null;
            assert minecraft.level != null;
            for (RecipeHolder<EnchantmentRecipe> recipe : minecraft.level.getRecipeManager().getAllRecipesFor(AArcanaRecipes.ENCHANTMENT_RECIPE_TYPE.get())) {
                if (recipe.value().enchantment().value().canEnchant(itemStack) || itemStack.is(Items.BOOK) || itemStack.is(Items.ENCHANTED_BOOK)) {
                    recipes.add(recipe);
                }
            }
            recipes.sort(
                    Comparator.<RecipeHolder<EnchantmentRecipe>>comparingInt(recipe -> recipe.value().enchantment().value().getWeight())
                    .reversed()
                    .thenComparing(recipe -> recipe.value().enchantment().is(EnchantmentTags.TREASURE))
                    .thenComparing(recipe -> recipe.value().enchantment().value().description().getString()));
        }
        lastItem = itemStack.copy();

        if (lastImageHeight != context.guiHeight() || lastImageWidth != context.guiWidth()) {
            update = true;
            lastImageWidth = context.guiWidth();
            lastImageHeight = context.guiHeight();
        }

        if (getMenu().enchantmentPower[0] != lastPower) {
            update = true;
            lastPower = getMenu().enchantmentPower[0];
        }

        if (getMenu().unlockedTreasures.size() != unlockedTreasuresSize) {
            update = true;
            unlockedTreasuresSize = getMenu().unlockedTreasures.size();
        }

        if (!update && updateEnchantments) {
            update = true;
            updateEnchantments = false;
        }

        int panelX = 161;
        int panelY = 9;
        int scaledPanelX = panelX * 2;
        int scaledPanelY = panelY * 2;
        int scaledPanelWidth = 112;

        int k = (int)(94.0F * this.scrollPosition);
        boolean hasRecipes = !recipes.isEmpty();
        context.blit(OVERLAYS, 153, 9 + k, (hasRecipes && recipes.size() > 6 ? 0 : 6), 0, 6, 27);

        int progress = getProgress();
        context.blit(OVERLAYS, 64, 8 + (123 - progress), 89, 135-progress, 5, progress);

        ItemStack stack = getMenu().getSlot(0).getItem();

        if (!stack.isEmpty()) {

            int maxCapacity = AArcanaEnchantmentHelper.getEnchantmentCapacity(stack);
            int usedCapacity = AArcanaEnchantmentHelper.getEnchantmentUsage(stack);
            float multiplier = maxCapacity > 0 ? (float) usedCapacity / maxCapacity : 0.0F;
            multiplier = Mth.clamp(multiplier, 0.0F, 1.0F);

            context.blit(OVERLAYS, 11, 53 + (32 - Mth.floor(32 * multiplier)), 84, 44 - Mth.floor(31 * multiplier), 5, Mth.floor(32 * multiplier));

            if (update) {
                if (!anySelected) partialUpdate = false;
                if (partialUpdate) partialClearEnchantments();
                else clearEnchantments();
                scrollPosition = 0;
            }
            if (hasRecipes && update) {
                int i = 0;
                for (RecipeHolder<EnchantmentRecipe> recipe : recipes) {
                    addEnchantment(recipe, leftPos + 68, topPos + 8 + (i * 19), i);
                    i++;
                }
                if (partialUpdate) {
                    if (anySelected && selectedTile >= 0 && selectedTile < enchantments.size() && selectedTile < recipes.size()) {
                        Holder<Enchantment> enchantment = enchantments.get(selectedTile).recipeHolder.value().enchantment();
                        ItemEnchantments itemEnchantments = AArcanaEnchantmentHelper.getEnchantments(itemStack);
                        if (itemEnchantments != null && itemEnchantments.keySet().contains(enchantment)) {
                            if (enchantment.value().getMaxLevel() <= itemEnchantments.getLevel(enchantment)) {
                                anySelected = false;
                                selectedTile = 0;
                                NetworkManager.sendToServer(new EnchantingScreenRemoveRecipe(getMenu().containerId));
                            }
                        }
                    } else {
                        anySelected = false;
                        selectedTile = 0;
                        NetworkManager.sendToServer(new EnchantingScreenRemoveRecipe(getMenu().containerId));
                    }
                }
            }

            if (!enchantments.isEmpty() && selectedTile >= 0 && selectedTile < enchantments.size() && selectedTile < recipes.size()) {
                EnchantmentTile tile = enchantments.get(selectedTile);
                RecipeHolder<EnchantmentRecipe> recipeHolder = recipes.get(selectedTile);
                EnchantmentRecipe recipe = recipeHolder.value();
                EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe = tile.levelRecipe;
                boolean withinCapacity = AArcanaEnchantmentHelper.testEnchantmentCost(stack, AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()));

                if (anySelected && !tile.locked && !tile.maxLevel && withinCapacity && !tile.incompatible) {
                    if (AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp) {
                        context.blit(OVERLAYS, panelX + 1, panelY + 105, 12, 8, 9, 7);
                    } else {
                        if (getMenu().player.experienceLevel < levelRecipe.levelCost()) {
                            context.blit(OVERLAYS, panelX + 2, panelY + 105, 19, 0, 6, 7);
                        } else {
                            context.blit(OVERLAYS, panelX + 2, panelY + 105, 12, 0, 7, 7);
                        }
                        context.blit(OVERLAYS, panelX + 1, panelY + 113, 12, 8, 9, 7);
                    }
                } else if (anySelected && (tile.locked || !withinCapacity || tile.incompatible)) {
                    context.blit(OVERLAYS, panelX + 2, panelY + 47, 135, 0, 56, 57);
                    context.pose().pushPose();
                    context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
                    MutableComponent text = Component.empty();
                    if (recipe.enchantment().is(EnchantmentTags.TREASURE) && tile.locked) {
                        text = Component.translatable("gui.enchanting.treasure");
                    } else if (recipe.requiredPower() > getMenu().enchantmentPower[0] && tile.locked) {
                        text = Component.translatable("gui.enchanting.low_level");
                    } else if (!withinCapacity) {
                        text = Component.translatable("gui.enchanting.max_capacity");
                    } else if (tile.incompatible) {
                        text = Component.translatable("gui.enchanting.incompatible");
                    }
                    context.drawWordWrap(font, text, scaledPanelX + 4, scaledPanelY + 100, scaledPanelWidth, 5592405);
                    context.pose().popPose();
                } else {
                    context.blit(OVERLAYS, panelX + 2, panelY + 47, 191, 0, 56, 57);
                }
                context.pose().pushPose();
                context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
                if (anySelected) {
                    MutableComponent enchantmentTitle = recipe.enchantment().value().description().plainCopy().withStyle(ChatFormatting.UNDERLINE);
                    ResourceLocation enchantmentId = recipe.enchantment().unwrapKey().get().location();
                    MutableComponent enchantmentDescription = Component.translatable("enchantment." + enchantmentId.getNamespace() + "." + enchantmentId.getPath() + ".desc");
                    if (tile.locked) {
                        enchantmentTitle.withStyle(ChatFormatting.OBFUSCATED);
                        enchantmentDescription.withStyle(ChatFormatting.OBFUSCATED);
                    }
                    context.drawCenteredString(font, enchantmentTitle, scaledPanelX + 60, scaledPanelY + 2, 16777215);
                    context.drawWordWrap(font, enchantmentDescription, scaledPanelX + 2, scaledPanelY + 14, scaledPanelWidth, 5592405);
                    if (!tile.locked && !tile.maxLevel && withinCapacity && !tile.incompatible) {
                        ItemStack scrapStack = getMenu().getSlot(1).getItem();
                        if (!tile.bypassScrap && levelRecipe.scrapStack() != null) {
                            int scrapColor = 16777215;
                            if (!levelRecipe.scrapStack().test(scrapStack)) {
                                scrapColor = 11141120;
                            }
                            context.drawWordWrap(font, Component.translatable("gui.enchanting.item_cost", levelRecipe.scrapStack().count(), Component.translatable(levelRecipe.scrapStack().ingredient().getItems()[0].getDescriptionId())), scaledPanelX + 42, scaledPanelY + 102, 76,scrapColor);
                        }
                        ItemStack primaryItemStack = getMenu().getSlot(2).getItem();
                        if (levelRecipe.primaryIngredientStack() != null) {
                            int color = 16777215;
                            if (!levelRecipe.primaryIngredientStack().test(primaryItemStack)) {
                                color = 11141120;
                            }
                            context.drawWordWrap(font, Component.translatable("gui.enchanting.item_cost", levelRecipe.primaryIngredientStack().count(), Component.translatable(levelRecipe.primaryIngredientStack().ingredient().getItems()[0].getDescriptionId())), scaledPanelX + 42, scaledPanelY + 138, 76, color);
                        }
                        ItemStack secondaryItemStack = getMenu().getSlot(3).getItem();
                        if (levelRecipe.secondaryIngredientStack() != null) {
                            int color = 16777215;
                            if (!levelRecipe.secondaryIngredientStack().test(secondaryItemStack)) {
                                color = 11141120;
                            }
                            context.drawWordWrap(font, Component.translatable("gui.enchanting.item_cost", levelRecipe.secondaryIngredientStack().count(), Component.translatable(levelRecipe.secondaryIngredientStack().ingredient().getItems()[0].getDescriptionId())), scaledPanelX + 42, scaledPanelY + 174, 76, color);
                        }
                        if (AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp) {
                            font.drawInBatch8xOutline(Component.literal(String.valueOf(AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))).getVisualOrderText(), scaledPanelX + 14, scaledPanelY + 216, 16733525, 0, context.pose().last().pose(), context.bufferSource(), 15728880);
                        } else {
                            font.drawInBatch8xOutline(Component.literal(String.valueOf(levelRecipe.levelCost())).getVisualOrderText(), scaledPanelX + 12, scaledPanelY + 216, 5635925, 0, context.pose().last().pose(), context.bufferSource(), 15728880);
                            font.drawInBatch8xOutline(Component.literal(String.valueOf(AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))).getVisualOrderText(), scaledPanelX + 14, scaledPanelY + 232, 16733525, 0, context.pose().last().pose(), context.bufferSource(), 15728880);
                        }
                        context.pose().popPose();

                        boolean buttonEnabled = AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp || levelRecipe.levelCost() <= getMenu().player.experienceLevel;
                        if (levelRecipe.scrapStack() != null && !tile.bypassScrap) {
                            if (!levelRecipe.scrapStack().test(scrapStack)) buttonEnabled = false;
                        }
                        if (levelRecipe.primaryIngredientStack() != null) {
                            if (!levelRecipe.primaryIngredientStack().test(primaryItemStack)) buttonEnabled = false;
                        }
                        if (levelRecipe.secondaryIngredientStack() != null) {
                            if (!levelRecipe.secondaryIngredientStack().test(secondaryItemStack)) buttonEnabled = false;
                        }

                        if (update || enchantingButtonEnabled != buttonEnabled) {
                            removeWidget(enchantingButton);
                            enchantingButton = null;
                        }
                        if (enchantingButton == null) {
                            enchantingButtonEnabled = buttonEnabled;
                            enchantingButton = new LetsGoEnchantingButton(leftPos + 193, topPos + 116, buttonEnabled);
                            addRenderableWidget(enchantingButton);
                        }
                    } else {
                        removeWidget(enchantingButton);
                        enchantingButton = null;
                        context.pose().popPose();
                    }
                } else {
                    removeWidget(enchantingButton);
                    enchantingButton = null;
                    context.drawCenteredString(font, Component.translatable(itemStack.getDescriptionId()).withStyle(ChatFormatting.UNDERLINE), scaledPanelX + 60, scaledPanelY + 2, 16777215);
                    context.drawWordWrap(font, Component.translatable("gui.enchanting.no_selection_body"), scaledPanelX + 2, scaledPanelY + 14, scaledPanelWidth, 5592405);
                    context.pose().popPose();
                }
            }
        } else {
            removeWidget(enchantingButton);
            enchantingButton = null;
            clearEnchantments();
            context.blit(OVERLAYS, panelX + 2, panelY + 47, 191, 0, 56, 57);
            context.pose().pushPose();
            context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
            context.drawCenteredString(font, Component.translatable("gui.enchanting.no_item_title").withStyle(ChatFormatting.UNDERLINE), scaledPanelX + 60, scaledPanelY + 2, 16777215);
            context.drawWordWrap(font, Component.translatable("gui.enchanting.no_item_body"), scaledPanelX + 2, scaledPanelY + 14, scaledPanelWidth, 5592405);
            context.pose().popPose();
        }
    }

    private int getProgress() {
        int progress;
        if (lastPower >= AscendantArcana.config.uncommon_enchanting_power) {
            if (lastPower >= AscendantArcana.config.rare_enchanting_power) {
                if (lastPower >= AscendantArcana.config.very_rare_enchanting_power) {
                    progress = 123;
                } else {
                    int relativePartial = lastPower - AscendantArcana.config.rare_enchanting_power;
                    int relativeGoal = AscendantArcana.config.very_rare_enchanting_power - AscendantArcana.config.rare_enchanting_power;
                    progress = 82 + Mth.floor((float)relativePartial / (float)relativeGoal * 41);
                }
            } else {
                int relativePartial = lastPower - AscendantArcana.config.uncommon_enchanting_power;
                int relativeGoal = AscendantArcana.config.rare_enchanting_power - AscendantArcana.config.uncommon_enchanting_power;
                int relative = Mth.floor(((float)relativePartial / (float)relativeGoal) * 41);
                progress = 41 + relative;
            }
        } else {
            progress = Mth.floor((float)lastPower / (float)AscendantArcana.config.uncommon_enchanting_power * 41F);
        }
        return progress;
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
        if (hasAppliedEnchantments && appliedEnchantments.getLevel(recipe.enchantment()) > 0) {
            incompatible = false;
            int appliedLevel = appliedEnchantments.getLevel(recipe.enchantment());
            if (recipe.levels().size() > appliedLevel) enchantmentLevelRecipe = recipe.levels().get(appliedLevel);
            else enchantmentLevelRecipe = recipe.levels().get(recipe.levels().size() - 1);
        } else enchantmentLevelRecipe = recipe.levels().get(0);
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
        }

        return true;
    }

    private class EnchantmentTile extends AbstractButton {
        private final RecipeHolder<EnchantmentRecipe> recipeHolder;
        private final EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe;
        private final int i;
        protected boolean locked;
        protected boolean maxLevel = false;
        protected boolean incompatible = false;
        protected boolean bypassScrap = false;

        public EnchantmentTile(RecipeHolder<EnchantmentRecipe> recipeHolder, EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe, int x, int y, int i, boolean locked, boolean incompatible, boolean bypassScrap) {
            super(x, y, 0, 27, recipeHolder.value().enchantment().value().description());
            EnchantmentRecipe recipe = recipeHolder.value();
            this.locked = locked;
            this.incompatible = incompatible;
            this.bypassScrap = bypassScrap;
            this.i = i;
            this.recipeHolder = recipeHolder;
            this.levelRecipe = levelRecipe;
            this.width = 84;
            this.height = 19;
            ItemEnchantments enchants = AArcanaEnchantmentHelper.getEnchantments(lastItem);
            this.maxLevel = enchants != null && enchants.getLevel(recipe.enchantment()) >= recipe.enchantment().value().getMaxLevel();
        }

        @Override
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            int v = 27;
            if (selectedTile == i && anySelected) v += 57;
            if (locked || incompatible) v += 19;
            else if (maxLevel) v += 38;


            context.blit(OVERLAYS, getX(), getY(), 0, v + getClippingOffset(), width, getHeight());

            if (getHeight() == 0) return;
            if (height == getHeight() && !locked && !maxLevel) {
                if (AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp) {
                    context.blit(OVERLAYS, getX() + 74, getY() + 11, 12, 8, 9, 7);
                } else {
                    if (levelRecipe.levelCost() > getMenu().player.experienceLevel) {
                        context.blit(OVERLAYS, getX() + 76, getY() + 11, 19, 0, 6, 7);
                    } else {
                        context.blit(OVERLAYS, getX() + 76, getY() + 11, 12, 0, 7, 7);
                    }
                    context.blit(OVERLAYS, getX() + 66, getY() + 11, 12, 8, 9, 7);
                }
            }
            context.pose().pushPose();
            context.pose().last().pose().scale(0.5F, 0.5F, 0.5F);
            Matrix4f positionMatrix = context.pose().last().pose();
            int scaledX = getX() * 2;
            int scaledY = getY() * 2;
            EnchantmentRecipe recipe = recipeHolder.value();
            MutableComponent enchantComponent = recipe.enchantment().value().description().copy();
            if (enchantComponent.getString().length() > 15) enchantComponent = Component.literal(enchantComponent.getString(14)).append("...");
            if (locked) enchantComponent.withStyle(ChatFormatting.OBFUSCATED);
            if (getHeight() > 6) font.drawInBatch(enchantComponent, scaledX + 12, scaledY + 4, 5592405, false, positionMatrix, context.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            MutableComponent levelText = null;
            if (maxLevel && !locked && !incompatible) levelText = Component.translatable("gui.enchanting.max_level");
            else if (!locked && height == getHeight()) {
                int level = 1;
                ItemEnchantments itemEnchantments = AArcanaEnchantmentHelper.getEnchantments(lastItem);
                if (itemEnchantments != null && itemEnchantments.keySet().contains(recipe.enchantment())) level = itemEnchantments.getLevel(recipe.enchantment()) + 1;
                levelText = Component.translatable("gui.enchanting.level", Component.translatable("enchantment.level." + level), Component.translatable("enchantment.level." + recipe.enchantment().value().getMaxLevel()));
            }
            if (levelText != null) font.drawInBatch(levelText, scaledX + 12, scaledY + 14, 5592405, false, positionMatrix, context.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            if (!maxLevel && !locked && !incompatible && (getHeight() > 10 && getClippingOffset() == 0)) {
                int itemX = scaledX + 108;
                int itemY = scaledY + 4;
                if (!bypassScrap && levelRecipe.scrapStack() != null) {
                    ItemStack magicalScraps = new ItemStack(levelRecipe.scrapStack().ingredient().getItems()[0].getItem(), levelRecipe.scrapStack().count());
                    context.renderItem(magicalScraps, itemX, itemY);
                    context.renderItemDecorations(font, magicalScraps, itemX, itemY);
                }
                if (levelRecipe.primaryIngredientStack() != null) {
                    Item primaryIngredientItem = levelRecipe.primaryIngredientStack().ingredient().getItems()[0].getItem();
                    ItemStack primaryIngredient = new ItemStack(primaryIngredientItem, levelRecipe.primaryIngredientStack().count());
                    context.renderItem(primaryIngredient, itemX + 20, itemY);
                    context.renderItemDecorations(font, primaryIngredient, itemX + 20, itemY);
                }
                if (levelRecipe.secondaryIngredientStack() != null) {
                    Item secondaryIngredientItem = levelRecipe.secondaryIngredientStack().ingredient().getItems()[0].getItem();
                    ItemStack secondaryIngredient = new ItemStack(secondaryIngredientItem, levelRecipe.secondaryIngredientStack().count());
                    context.renderItem(secondaryIngredient, itemX + 40, itemY);
                    context.renderItemDecorations(font, secondaryIngredient, itemX + 40, itemY);
                }
                if (getHeight() == height) {
                    if (AscendantArcana.config.disable_xp || !AscendantArcana.config.recipes_use_xp) {
                        font.drawInBatch8xOutline(Component.literal(String.valueOf(AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))).getVisualOrderText(), scaledX + 160, scaledY + 28, 16733525, 0, positionMatrix, context.bufferSource(), 15728880);
                    } else {
                        if (levelRecipe.levelCost() < 10) {
                            font.drawInBatch8xOutline(Component.literal(String.valueOf(levelRecipe.levelCost())).getVisualOrderText(), scaledX + 160, scaledY + 28, 5635925, 0, positionMatrix, context.bufferSource(), 15728880);
                        } else {
                            font.drawInBatch8xOutline(Component.literal(String.valueOf(levelRecipe.levelCost())).getVisualOrderText(), scaledX + 154, scaledY + 28, 5635925, 0, positionMatrix, context.bufferSource(), 15728880);
                        }
                        font.drawInBatch8xOutline(Component.literal(String.valueOf(AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))).getVisualOrderText(), scaledX + 144, scaledY + 28, 16733525, 0, positionMatrix, context.bufferSource(), 15728880);
                    }
                }
            }

            context.pose().popPose();
        }

        private int getScrollOffset() {
            int absoluteMax = recipes.size() * super.getHeight();
            return (int) ((absoluteMax * scrollPosition) - (122 * scrollPosition));
        }

        private int getVisibleHeight() {
            int originalHeight = super.getHeight();
            int absolutePositionTop = i * originalHeight;
            int absolutePositionBottom = absolutePositionTop + originalHeight;

            int scrollTop = getScrollOffset();
            int scrollBottom = scrollTop + 122;

            int visibleTop = Math.max(absolutePositionTop, scrollTop);
            int visibleBottom = Math.min(absolutePositionBottom, scrollBottom);

            return Math.max(0, visibleBottom - visibleTop);
        }

        private int getClippingOffset() {
            int originalHeight = super.getHeight();
            int absolutePositionTop = i * originalHeight;
            int scrollTop = getScrollOffset();

            return Math.max(0, scrollTop - absolutePositionTop);
        }

        @Override
        public int getHeight() {
            return getVisibleHeight();
        }

        @Override
        public int getY() {
            return super.getY() - getScrollOffset();
        }


        @Override
        protected boolean clicked(double mouseX, double mouseY) {
            return this.active && this.visible && getVisibleHeight() > 0 && mouseX >= (double)this.getX() && mouseY >= (double)this.getY() && mouseX < (double)(this.getX() + this.width) && mouseY < (double)(this.getY() + this.getHeight());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

        }

        @Override
        public void onPress() {
            if (getHeight() == 0) return;
            if (selectedTile == i && anySelected) {
                selectedTile = 0;
                anySelected = false;
                NetworkManager.sendToServer(new EnchantingScreenRemoveRecipe(getMenu().containerId));
            } else {
                selectedTile = i;
                anySelected = true;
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
