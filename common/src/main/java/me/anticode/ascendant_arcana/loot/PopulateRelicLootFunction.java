package me.anticode.ascendant_arcana.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaLootFunctionTypes;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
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
import java.util.List;

public class PopulateRelicLootFunction extends LootItemConditionalFunction{
    public static final MapCodec<PopulateRelicLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).and(instance.group(NumberProviders.CODEC.fieldOf("strength").forGetter(function -> function.strength), ResourceLocation.CODEC.listOf().fieldOf("relics").forGetter(function -> function.relicEntries))).apply(instance, PopulateRelicLootFunction::new));
    final NumberProvider strength;
    final List<ResourceLocation> relicEntries;

    protected PopulateRelicLootFunction(List<LootItemCondition> conditions, NumberProvider strength, List<ResourceLocation> relicTypes) {
        super(conditions);
        this.strength = strength;
        this.relicEntries = relicTypes;
    }

    @Override
    protected @NotNull ItemStack run(ItemStack stack, LootContext context) {
        RandomSource random = context.getRandom();
        List<ResourceLocation> relics = new ArrayList<>();
        int str = strength.getInt(context);
        for (ResourceLocation relicEntry : this.relicEntries) {
            if (RelicHelper.canApplyRelic(stack, RelicRegistry.get(relicEntry), str)) relics.add(relicEntry);
        }
        stack.set(AArcanaDataComponents.STORED_RELICS.get(), new RelicContents(List.of(new RelicContents.RelicInstance(RelicRegistry.get(relics.get(random.nextIntBetweenInclusive(0, relics.size() - 1))), str))));
        return stack;
    }

    @Override
    public @NotNull LootItemFunctionType getType() {
        return AArcanaLootFunctionTypes.POPULATE_RELIC.get();
    }

    public static Builder builder(NumberProvider strength, List<ResourceLocation> relicTypes) {
        return new Builder(strength, relicTypes);
    }

    public static class Builder extends LootItemConditionalFunction.Builder<Builder> {
        public final NumberProvider strength;
        public final List<ResourceLocation> relicTypes;

        public Builder(NumberProvider strength, List<ResourceLocation> relicTypes) {
            this.strength = strength;
            this.relicTypes = relicTypes;
        }

        @Override
        public @NotNull LootItemFunction build() {
            return new PopulateRelicLootFunction(this.getConditions(), this.strength, this.relicTypes);
        }

        @Override
        protected @NotNull Builder getThis() {
            return this;
        }
    }
}
