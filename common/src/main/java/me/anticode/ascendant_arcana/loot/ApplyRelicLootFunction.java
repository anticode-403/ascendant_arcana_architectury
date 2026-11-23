package me.anticode.ascendant_arcana.loot;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaLootFunctionTypes;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicEntry;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ApplyRelicLootFunction extends LootItemConditionalFunction {
    public static final MapCodec<ApplyRelicLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(NumberProviders.CODEC.fieldOf("count").forGetter(function -> function.count), NumberProviders.CODEC.fieldOf("strength").forGetter(function -> function.strength), ResourceLocation.CODEC.listOf().fieldOf("relics").flatXmap(resourceLocations -> {
        List<RelicEntry> relics = new LinkedList<>();
        for (ResourceLocation resourceLocation : resourceLocations) {
            RelicEntry relic = RelicRegistry.get(resourceLocation);
            if (relic == null) return DataResult.error(() -> "Unknown Relic " + resourceLocation);
            relics.add(relic);
        }
        return DataResult.success(relics);
    }, relicEntries -> DataResult.success(relicEntries.stream().map(RelicRegistry::getId).toList())).forGetter(function -> function.relicTypes))).apply(instance, ApplyRelicLootFunction::new));
    final NumberProvider count;
    final NumberProvider strength;
    final List<RelicEntry> relicTypes;

    protected ApplyRelicLootFunction(List<LootItemCondition> conditions, NumberProvider count, NumberProvider strength, List<RelicEntry> relicTypes) {
        super(conditions);
        this.count = count;
        this.strength = strength;
        this.relicTypes = relicTypes;
    }

    @Override
    protected @NotNull ItemStack run(ItemStack stack, LootContext context) {
        RandomSource random = context.getRandom();
        List<RelicEntry> relics = new ArrayList<>();
        int total = count.getInt(context);
        if (RelicHelper.getRelicCapacity(stack) > total) total = RelicHelper.getRelicCapacity(stack);
        for (int i = 0; i < total; i++) {
            int nextStr = strength.getInt(context);
            for (RelicEntry relic : this.relicTypes) {
                if (RelicHelper.canApplyRelic(stack, relic, nextStr)) relics.add(relic);
            }
            RelicEntry nextRelic = relics.get(random.nextInt(0, relics.size() - 1));
            RelicHelper.infuseRelic(stack, nextRelic, nextStr);
        }
        return stack;
    }

    @Override
    public @NotNull LootItemFunctionType getType() {
        return AArcanaLootFunctionTypes.APPLY_RELICS.get();
    }

    public static Builder builder(NumberProvider count, NumberProvider strength, List<ResourceLocation> relicTypes) {
        return new Builder(count, strength, relicTypes);
    }

    public static class Builder extends LootItemConditionalFunction.Builder<Builder> {
        final NumberProvider count;
        public final NumberProvider strength;
        public final List<ResourceLocation> relicTypes;

        public Builder(NumberProvider count, NumberProvider strength, List<ResourceLocation> relicTypes) {
            this.count = count;
            this.strength = strength;
            this.relicTypes = relicTypes;
        }

        @Override
        public @NotNull LootItemFunction build() {
            List<RelicEntry> relicTypes = new LinkedList<>();
            for (ResourceLocation relicType : this.relicTypes) {
                relicTypes.add(RelicRegistry.get(relicType));
            }
            return new ApplyRelicLootFunction(this.getConditions(), this.count, this.strength, relicTypes);
        }

        @Override
        protected @NotNull Builder getThis() {
            return this;
        }
    }
}
