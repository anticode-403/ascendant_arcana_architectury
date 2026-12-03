package me.anticode.ascendant_arcana.screenhandler;

import dev.architectury.networking.NetworkManager;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaBlocks;
import me.anticode.ascendant_arcana.init.AArcanaItems;
import me.anticode.ascendant_arcana.init.AArcanaMenus;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.EnchantingScreenSync;
import me.anticode.ascendant_arcana.recipe.EnchantmentRecipe;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class AArcanaEnchantingMenu extends AbstractContainerMenu {
    private static final int INPUT_SLOT_COUNT = 4;
    private static final int PLAYER_INVENTORY_START = INPUT_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = 40;

    private final Container inventory;
    private final ContainerLevelAccess context;
    public final int[] enchantmentPower = { 0 };
    public final List<Holder<Enchantment>> unlockedTreasures = new ArrayList<>();
    public final Player player;

    private Item lastTargetItem = Items.AIR;
    private boolean dumpingContents;

    public RecipeHolder<EnchantmentRecipe> recipeHolder;

    public AArcanaEnchantingMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, ContainerLevelAccess.NULL);
    }

    public AArcanaEnchantingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess context) {
        super(AArcanaMenus.ENCHANTING.get(), containerId);
        this.context = context;
        this.player = playerInventory.player;
        this.inventory = new SimpleContainer(INPUT_SLOT_COUNT) {
            @Override
            public void setChanged() {
                super.setChanged();
                AArcanaEnchantingMenu.this.slotsChanged(this);
            }
        };

        inventory.startOpen(player);
        addSlot(new EnchantableToolSlot(inventory, 0, 22, 61));
        addSlot(new MagicalScrapSlot(inventory, 1, 164, 60));
        addSlot(new EnchantmentIngredientSlot(inventory, 2, 164, 78));
        addSlot(new EnchantmentIngredientSlot(inventory, 3, 164, 96));
        addDataSlot(DataSlot.shared(enchantmentPower, 0));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9,
                        36 + column * 18, 137 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 36 + column * 18, 195));
        }

        updatePower();
    }

    public int getEnchantmentPower() {
        return enchantmentPower[0];
    }

    public List<Holder<Enchantment>> getUnlockedTreasures() {
        return Collections.unmodifiableList(unlockedTreasures);
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void slotsChanged(Container changedContainer) {
        super.slotsChanged(changedContainer);
        if (changedContainer != inventory || dumpingContents) {
            return;
        }

        ItemStack target = inventory.getItem(0);
        if (lastTargetItem == target.getItem()) {
            return;
        }

        if (lastTargetItem != Items.AIR) {
            dumpContents(true);
        }
        recipeHolder = null;
        lastTargetItem = target.getItem();
    }

    private void updatePower() {
        context.execute((level, tablePos) -> {
            int power = 0;
            List<Holder<Enchantment>> newlyUnlocked = new ArrayList<>();
            int width = Math.max(2, AscendantArcana.config.bookshelf_detection_width);
            int height = Math.max(1, AscendantArcana.config.bookshelf_detection_height);

            for (int y = -height; y <= height; y++) {
                for (int z = -width; z <= width; z++) {
                    for (int x = -width; x <= width; x++) {
                        if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                            continue;
                        }

                        BlockPos shelfPos = tablePos.offset(x, y, z);
                        if (!level.getBlockState(shelfPos).is(BlockTags.ENCHANTMENT_POWER_PROVIDER)) {
                            continue;
                        }

                        ChiseledBookShelfBlockEntity bookshelf = level
                                .getBlockEntity(shelfPos, BlockEntityType.CHISELED_BOOKSHELF)
                                .orElse(null);
                        if (bookshelf == null) {
                            power++;
                            continue;
                        }

                        for (int slot = 0; slot < bookshelf.getContainerSize(); slot++) {
                            ItemEnchantments stored = bookshelf.getItem(slot).get(DataComponents.STORED_ENCHANTMENTS);
                            if (stored == null || stored.isEmpty()) {
                                continue;
                            }

                            for (Object2IntMap.Entry<Holder<Enchantment>> entry : stored.entrySet()) {
                                Holder<Enchantment> enchantment = entry.getKey();
                                int levelValue = entry.getIntValue();
                                power += AArcanaEnchantmentHelper.getEnchantmentCost(enchantment, levelValue)
                                        * levelValue;

                                boolean unlocksTreasure = enchantment.is(EnchantmentTags.TREASURE)
                                        || AscendantArcana.config.books_remove_scrap_cost
                                        || AscendantArcana.config.books_tier_bypass != 0;
                                if (unlocksTreasure && !newlyUnlocked.contains(enchantment)) {
                                    newlyUnlocked.add(enchantment);
                                }
                            }
                        }
                    }
                }
            }

            if (level.getBlockState(tablePos).is(AArcanaBlocks.COPPER_ENCHANTING_TABLE.get())) {
                power = Math.min(power, AscendantArcana.config.uncommon_enchanting_power);
            }

            enchantmentPower[0] = power;
            unlockedTreasures.clear();
            unlockedTreasures.addAll(newlyUnlocked);

            if (player instanceof ServerPlayer serverPlayer) {
                NetworkManager.sendToPlayer(serverPlayer,
                        new EnchantingScreenSync(containerId, power, List.copyOf(unlockedTreasures)));
            }
        });
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot sourceSlot = slots.get(index);
        if (!sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack source = sourceSlot.getItem();
        ItemStack original = source.copy();
        boolean moved;

        if (index < INPUT_SLOT_COUNT) {
            moved = moveItemStackTo(source, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true);
        } else if (isEnchantTarget(source)) {
            moved = moveItemStackTo(source, 0, 1, false);
        } else if (source.is(AArcanaItems.ENCHANTED_SCRAP.get()) || source.is(Items.LAPIS_LAZULI)) {
            moved = moveItemStackTo(source, 1, 2, false);
        } else {
            moved = moveItemStackTo(source, 2, 4, false);
        }

        if (!moved) {
            return ItemStack.EMPTY;
        }

        if (source.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(player, source);
        return original;
    }

    private static boolean isEnchantTarget(ItemStack stack) {
        return stack.isEnchantable() || stack.isEnchanted() || stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
    }

    @Override
    public boolean stillValid(Player player) {
        return inventory.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        dumpContents(false);
        inventory.stopOpen(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || recipeHolder == null) return false;

        ItemStack target = inventory.getItem(0);
        EnchantmentRecipe recipe = recipeHolder.value();
        if (target.isEmpty() || recipe.levels().isEmpty() || !isEnchantTarget(target)) return false;

        ItemEnchantments currentEnchantments = AArcanaEnchantmentHelper.getEnchantments(target);
        Set<Holder<Enchantment>> existing = currentEnchantments == null ? Set.of() : currentEnchantments.keySet();
        int appliedLevel = currentEnchantments == null ? 0 : currentEnchantments.getLevel(recipe.enchantment());
        boolean alreadyHasEnchantment = appliedLevel > 0;

        if (!recipe.enchantment().value().canEnchant(target) && !target.is(Items.BOOK) && !target.is(Items.ENCHANTED_BOOK)) return false;
        if (alreadyHasEnchantment && appliedLevel >= recipe.enchantment().value().getMaxLevel()) return false;
        if (!alreadyHasEnchantment && !EnchantmentHelper.isEnchantmentCompatible(existing, recipe.enchantment())) return false;

        EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe = recipe.levels().get(Math.min(appliedLevel, recipe.levels().size() - 1));
        ItemStack scrap = inventory.getItem(1);
        ItemStack primary = inventory.getItem(2);
        ItemStack secondary = inventory.getItem(3);
        boolean bypassScrap = shouldBypassScrap(recipe.enchantment());

        if (isXpEnabled() && levelRecipe.levelCost() > player.experienceLevel) return false;
        if (!AArcanaEnchantmentHelper.testEnchantmentCost(target, AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))) return false;
        if (!bypassScrap && levelRecipe.scrapStack() != null && !levelRecipe.scrapStack().test(scrap)) return false;
        if (levelRecipe.primaryIngredientStack() != null && !levelRecipe.primaryIngredientStack().test(primary)) return false;
        if (levelRecipe.secondaryIngredientStack() != null && !levelRecipe.secondaryIngredientStack().test(secondary)) return false;

        context.execute((level, tablePos) -> applyEnchantment(player, target, recipe, levelRecipe, currentEnchantments, appliedLevel, scrap, primary, secondary, bypassScrap, level, tablePos));
        return true;
    }

    private boolean isXpEnabled() {
        return !AscendantArcana.config.disable_xp && AscendantArcana.config.recipes_use_xp;
    }

    private boolean shouldBypassScrap(Holder<Enchantment> enchantment) {
        return AscendantArcana.config.books_remove_scrap_cost && unlockedTreasures.contains(enchantment);
    }

    private void applyEnchantment(Player player, ItemStack target, EnchantmentRecipe recipe, EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe,
                                  ItemEnchantments currentEnchantments, int appliedLevel, ItemStack scrap, ItemStack primary, ItemStack secondary,
                                  boolean bypassScrap, Level level, BlockPos tablePos) {
        if (inventory.getItem(0) != target || recipeHolder == null || recipeHolder.value() != recipe) return;
        if (isXpEnabled() && levelRecipe.levelCost() > player.experienceLevel) return;
        if (!AArcanaEnchantmentHelper.testEnchantmentCost(target, AArcanaEnchantmentHelper.getEnchantmentCost(recipe.enchantment()))) return;
        if (!bypassScrap && levelRecipe.scrapStack() != null && !levelRecipe.scrapStack().test(scrap)) return;
        if (levelRecipe.primaryIngredientStack() != null && !levelRecipe.primaryIngredientStack().test(primary)) return;
        if (levelRecipe.secondaryIngredientStack() != null && !levelRecipe.secondaryIngredientStack().test(secondary)) return;

        if (isXpEnabled()) player.onEnchantmentPerformed(target, levelRecipe.levelCost());
        if (!bypassScrap && levelRecipe.scrapStack() != null) shrinkInput(1, scrap, levelRecipe.scrapStack().count());
        if (levelRecipe.primaryIngredientStack() != null) shrinkInput(2, primary, levelRecipe.primaryIngredientStack().count());
        if (levelRecipe.secondaryIngredientStack() != null) shrinkInput(3, secondary, levelRecipe.secondaryIngredientStack().count());

        ItemStack result;
        if (target.is(Items.BOOK)) result = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(recipe.enchantment(), 1));
        else {
            ItemEnchantments.Mutable updated = new ItemEnchantments.Mutable(currentEnchantments == null ? ItemEnchantments.EMPTY : currentEnchantments);
            updated.set(recipe.enchantment(), appliedLevel + 1);
            result = target.copy();

            if (target.is(Items.ENCHANTED_BOOK)) result.set(DataComponents.STORED_ENCHANTMENTS, updated.toImmutable());
            else result.set(DataComponents.ENCHANTMENTS, updated.toImmutable());
        }

        player.awardStat(Stats.ENCHANT_ITEM);
        if (player instanceof ServerPlayer serverPlayer) CriteriaTriggers.ENCHANTED_ITEM.trigger(serverPlayer, result, levelRecipe.levelCost());

        getSlot(0).set(result);
        inventory.setChanged();
        level.playSound(null, tablePos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.1F + 0.9F);
    }

    private void shrinkInput(int slot, ItemStack stack, int amount) {
        stack.shrink(amount);
        if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
    }

    public void dumpContents(boolean skipFirst) {
        if (dumpingContents) return;

        dumpingContents = true;
        try {
            int firstSlot = skipFirst ? 1 : 0;
            for (int slot = firstSlot; slot < INPUT_SLOT_COUNT; slot++) {
                ItemStack stack = inventory.removeItemNoUpdate(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true)) {
                    player.drop(stack, false);
                }
            }
            inventory.setChanged();
        } finally {
            dumpingContents = false;
        }
    }

    private EnchantmentRecipe.EnchantmentLevelRecipe getCurrentLevelRecipe() {
        if (recipeHolder == null || recipeHolder.value().levels().isEmpty()) return null;

        ItemEnchantments enchantments = AArcanaEnchantmentHelper.getEnchantments(inventory.getItem(0));
        int appliedLevel = enchantments == null ? 0 : enchantments.getLevel(recipeHolder.value().enchantment());
        return recipeHolder.value().levels().get(
                Math.min(appliedLevel, recipeHolder.value().levels().size() - 1));
    }

    public static List<BlockPos> getOffsetsForTable(Level level, BlockPos pos) {
        int width = Math.max(2, AscendantArcana.config.bookshelf_detection_width);
        int height = Math.max(1, AscendantArcana.config.bookshelf_detection_height);
        List<BlockPos> offsets = new ArrayList<>();
        for (int y = -height; y <= height; y++) {
            for (int z = -width; z <= width; z++) {
                for (int x = -width; x <= width; x++) {
                    if (Math.abs(x) > 1 || Math.abs(z) > 1) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return offsets;
    }

    private static class EnchantableToolSlot extends Slot {
        private EnchantableToolSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isEnchantTarget(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private class MagicalScrapSlot extends Slot {
        private MagicalScrapSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return recipeHolder != null;
        }
    }

    private class EnchantmentIngredientSlot extends Slot {
        private EnchantmentIngredientSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            EnchantmentRecipe.EnchantmentLevelRecipe levelRecipe = getCurrentLevelRecipe();
            if (levelRecipe == null) {
                return false;
            }
            return getContainerSlot() == 2 ? levelRecipe.primaryIngredientStack() != null : levelRecipe.secondaryIngredientStack() != null;
        }
    }
}

