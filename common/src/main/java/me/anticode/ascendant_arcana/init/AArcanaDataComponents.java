package me.anticode.ascendant_arcana.init;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.relics.RelicContents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

import java.util.function.UnaryOperator;

public class AArcanaDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.DATA_COMPONENT_TYPE);

    public static final RegistrySupplier<DataComponentType<RelicContents>> RELICS = register("relics", (builder) -> builder.persistent(RelicContents.CODEC.codec()).networkSynchronized(RelicContents.STREAM_CODEC));
    public static final RegistrySupplier<DataComponentType<RelicContents>> STORED_RELICS = register("stored_relics", (builder) -> builder.persistent(RelicContents.CODEC.codec()).networkSynchronized(RelicContents.STREAM_CODEC));
    public static final RegistrySupplier<DataComponentType<Integer>> BONUS_RELIC_CAPACITY = register("bonus_relic_capacity", (builder) -> builder.persistent(ExtraCodecs.intRange(0, 99)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final RegistrySupplier<DataComponentType<Integer>> BONUS_ENCHANTMENT_CAPACITY = register("bonus_enchantment_capacity", (builder) -> builder.persistent(ExtraCodecs.intRange(0, 99)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static <T> RegistrySupplier<DataComponentType<T>> register(String id, UnaryOperator<DataComponentType.Builder<T>> component) {
        return DATA_COMPONENTS.register(id, () -> component.apply(DataComponentType.builder()).build());
    }

    public static void initialize() {
        DATA_COMPONENTS.register();
    }
}
