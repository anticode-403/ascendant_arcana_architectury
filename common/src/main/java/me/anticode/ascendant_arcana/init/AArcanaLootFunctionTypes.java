package me.anticode.ascendant_arcana.init;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.loot.ApplyRelicLootFunction;
import me.anticode.ascendant_arcana.loot.PopulateRelicLootFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

public class AArcanaLootFunctionTypes {
    private static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTION_TYPES = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.LOOT_FUNCTION_TYPE);

    public static final RegistrySupplier<LootItemFunctionType<?>> APPLY_RELICS = register("apply_relics", ApplyRelicLootFunction.CODEC);
    public static final RegistrySupplier<LootItemFunctionType<?>> POPULATE_RELIC = register("populate_relic", PopulateRelicLootFunction.CODEC);

    private static RegistrySupplier<LootItemFunctionType<?>> register(String id, MapCodec<?> codec) {
        return LOOT_FUNCTION_TYPES.register(id, () -> new LootItemFunctionType(codec));
    }

    public static void initialize() {
        LOOT_FUNCTION_TYPES.register();
    }
}
