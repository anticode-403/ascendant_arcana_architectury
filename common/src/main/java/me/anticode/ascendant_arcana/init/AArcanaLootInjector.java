package me.anticode.ascendant_arcana.init;

import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.loot.PopulateRelicLootFunction;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.*;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.ArrayList;
import java.util.List;

public class AArcanaLootInjector {
    private static final ResourceLocation PIGLIN_BARTERING = ResourceLocation.withDefaultNamespace("gameplay/piglin_bartering");

    public static boolean shouldModify(ResourceLocation resourceLocation) {
        return resourceLocation.getPath().startsWith("chests/") && (AscendantArcana.config.add_relics_to_chests || AscendantArcana.config.add_restorine_to_chests);
    }

    public static List<LootPool.Builder> buildInjectedPools(ResourceLocation resourceLocation, LootTable lootTable) {
        if (!shouldModify(resourceLocation)) return List.of();

        boolean addRelics = AscendantArcana.config.add_relics_to_chests;
        boolean addRestorine = AscendantArcana.config.add_restorine_to_chests;

        int tableLimit = addRelics ? getEnchantmentLimit(lootTable.functions, 0) : 0;
        List<LootPool.Builder> pools = new ArrayList<>();

        for (LootPool pool : lootTable.pools) {
            LootPool.Builder builder = createInjectedPool(pool, tableLimit, addRelics, addRestorine);
            if (builder != null) pools.add(builder);
        }

        return pools;
    }

    public static void injectSpecialRelic(LootTable lootTable, LootPoolSingletonContainer.Builder<?> builder) {
        LootPoolEntryContainer entry = builder.build();

        for (LootPool pool : lootTable.pools) {
            List<LootPoolEntryContainer> entries = new ArrayList<>(pool.entries.size() + 1);
            entries.addAll(pool.entries);
            entries.add(entry);
            pool.entries = List.copyOf(entries);
        }
    }

    private static int getRelicLimit(LootItem entry, int inheritedLimit) {
        Item item = entry.item.value();

        if (item != Items.BOOK && item != Items.ENCHANTED_BOOK) return 0;

        int limit = getEnchantmentLimit(entry.functions, inheritedLimit);

        if (limit == 0 && item == Items.ENCHANTED_BOOK) return 3;

        return limit;
    }

    private static int getEnchantmentLimit(List<LootItemFunction> functions, int fallback) {
        for (LootItemFunction function : functions) {
            if (function instanceof EnchantRandomlyFunction) return 4;
            if (function instanceof EnchantWithLevelsFunction) return 3;
        }

        return fallback;
    }

    private static LootPool.Builder createInjectedPool(LootPool source, int inheritedLimit, boolean addRelics, boolean addRestorine) {
        int poolLimit = addRelics ? getEnchantmentLimit(source.functions, inheritedLimit) : 0;

        LootPool.Builder builder = LootPool.lootPool().setRolls(source.rolls).setBonusRolls(source.bonusRolls);

        boolean modified = false;

        for (LootPoolEntryContainer entry : source.entries) {
            MirroredEntry mirrored = mirrorEntry(entry, poolLimit, addRelics, addRestorine);

            if (mirrored == null) return null;

            builder.add(mirrored.builder());
            modified |= mirrored.modified();
        }

        if (!modified) return null;

        for (LootItemCondition condition : source.conditions) {
            builder.when(() -> condition);
        }

        return builder;
    }

    private static MirroredEntry mirrorEntry(LootPoolEntryContainer entry, int inheritedLimit, boolean addRelics, boolean addRestorine) {
        if (entry instanceof CompositeEntryBase composite) {
            return mirrorCompositeEntry(composite, inheritedLimit, addRelics, addRestorine);
        }

        if (!(entry instanceof LootPoolSingletonContainer leaf)) return null;
        if (leaf instanceof TagEntry tag && tag.expand) return null;

        LootPoolSingletonContainer.Builder<?> empty = EmptyLootItem.emptyItem()
                .setWeight(leaf.weight)
                .setQuality(leaf.quality);

        LootPoolEntryContainer.Builder<?> builder = empty;

        if (leaf instanceof LootItem lootItem) {
            Item item = lootItem.item.value();
            int relicLimit = addRelics ? getRelicLimit(lootItem, inheritedLimit) : 0;

            if (relicLimit > 0) {
                builder = createRelicEntry(leaf, relicLimit);
            } else if (addRestorine && item == Items.DIAMOND) {
                builder = createRestorineEntry(leaf, empty, 0.25F);
            } else if (addRestorine && item == Items.AMETHYST_SHARD) {
                builder = createRestorineEntry(leaf, empty, 0.5F);
            }
        }

        for (LootItemCondition condition : entry.conditions) {
            builder.when(() -> condition);
        }

        return new MirroredEntry(builder, builder != empty);
    }

    private static LootPoolSingletonContainer.Builder<?> createRelicEntry(LootPoolSingletonContainer source, int limit) {
        return createRelicEntry(1, limit, List.of(RelicTypes.DAMAGE, RelicTypes.DURABILITY, RelicTypes.PROTECTION, RelicTypes.HASTE, RelicTypes.ENCHANTMENT_CAPACITY)).setWeight(source.weight).setQuality(source.quality);
    }

    private static LootPoolSingletonContainer.Builder<?> createRelicEntry(int min, int max, List<ResourceLocation> types) {
        return LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(min, max), types));
    }

    public static LootPoolSingletonContainer.Builder<?> createSpecialRelicEntry(ResourceLocation resourceLocation) {
        if (!AscendantArcana.config.add_relics_to_entities) return null;

        if (resourceLocation.equals(PIGLIN_BARTERING)) {
            return createRelicEntry(2, 4, List.of(RelicTypes.HASTE)).setWeight(5);
        }

        if (resourceLocation.getPath().startsWith("archaeology/")) {
            return createRelicEntry(1, 5, List.of(RelicTypes.DURABILITY));
        }

        return null;
    }

    private static LootPoolEntryContainer.Builder<?> createRestorineEntry(LootPoolSingletonContainer source, LootPoolSingletonContainer.Builder<?> empty, float chance) {
        return AlternativesEntry.alternatives(LootItem.lootTableItem(AArcanaItems.RESTORINE.get()).setWeight(source.weight).setQuality(source.quality).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 15))).when(LootItemRandomChanceCondition.randomChance(chance)), empty);
    }

    private static MirroredEntry mirrorCompositeEntry(CompositeEntryBase composite, int inheritedLimit, boolean addRelics, boolean addRestorine) {
        LootPoolEntryContainer.Builder<?>[] children = new LootPoolEntryContainer.Builder<?>[composite.children.size()];
        boolean modified = false;

        for (int i = 0; i < children.length; i++) {
            MirroredEntry mirrored = mirrorEntry(composite.children.get(i), inheritedLimit, addRelics, addRestorine);

            if (mirrored == null) return null;

            children[i] = mirrored.builder();
            modified |= mirrored.modified();
        }

        LootPoolEntryContainer.Builder<?> builder;

        switch (composite) {
            case AlternativesEntry alternativesEntry -> builder = AlternativesEntry.alternatives(children);
            case SequentialEntry sequentialEntry -> builder = SequentialEntry.sequential(children);
            case EntryGroup entryGroup -> builder = EntryGroup.list(children);
            default -> {
                return null;
            }
        }

        for (LootItemCondition condition : composite.conditions) {
            builder.when(() -> condition);
        }

        return new MirroredEntry(builder, modified);
    }

    private record MirroredEntry(LootPoolEntryContainer.Builder<?> builder, boolean modified) {}
}
