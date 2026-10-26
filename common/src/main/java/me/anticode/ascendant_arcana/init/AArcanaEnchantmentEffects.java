package me.anticode.ascendant_arcana.init;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.enchantment.effects.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.TargetedConditionalEffect;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;
import java.util.function.UnaryOperator;

public class AArcanaEnchantmentEffects {
    public static final DeferredRegister<MapCodec<? extends EnchantmentEntityEffect>> EFFECTS = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.ENCHANTMENT_ENTITY_EFFECT_TYPE);
    public static final DeferredRegister<DataComponentType<?>> TYPES = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE);

    public static final RegistrySupplier<MapCodec<DepthsCurseEffect>> DEPTHS_CURSE = register("depths_curse", DepthsCurseEffect.CODEC);
    public static final RegistrySupplier<MapCodec<GlacioclasmEffect>> GLACIOCLASM = register("glacioclasm", GlacioclasmEffect.CODEC);
    public static final RegistrySupplier<MapCodec<ProtectiveEchoEffect>> PROTECTIVE_ECHO = register("protective_echo", ProtectiveEchoEffect.CODEC);
    public static final RegistrySupplier<MapCodec<IncrementMobEffect>> INCREMENT_MOB_EFFECT = register("increment_mob_effect", IncrementMobEffect.CODEC);
    public static final RegistrySupplier<MapCodec<ChargingEffect>> CHARGING = register("charging", ChargingEffect.CODEC);
    public static final RegistrySupplier<MapCodec<EvokersWrathEffect>> EVOKERS_WRATH_EFFECT = register("evokers_wrath_effect", EvokersWrathEffect.CODEC);

    public static final RegistrySupplier<DataComponentType<List<DamageTakenConditionalEffect<EnchantmentEntityEffect>>>> DAMAGE_TAKEN = register("damage_taken", (builder) -> builder.persistent(DamageTakenConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<TargetedConditionalEffect<EnchantmentEntityEffect>>>> PERFECT_HIT = register("perfect_hit", (builder) -> builder.persistent(TargetedConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> USE_ITEM_MOVEMENT_SPEED_PENALTY_RESISTANCE = register("use_item_movement_speed_penalty_resistance", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> MOVEMENT_PENALTY_RESISTANCE = register("movement_penalty_resistance", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> PROJECTILE_INACCURACY = register("projectile_inaccuracy", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> MAX_PROJECTILE_COUNT = register("max_projectile_count", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> PROJECTILE_DAMAGE_MULTIPLIER = register("projectile_damage_multiplier", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> LAUNCHING_CHARGE = register("launching_charge", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> BASHING_KNOCKBACK = register("bashing_knockback", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> BASHING_DISTANCE = register("bashing_distance", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> RICOCHET = register("ricochet", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> BLAZEBOLT_LENGTH = register("blazebolt_length", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> GUIDING = register("guiding", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> PRESERVE_CHARGING = register("preserve_charging", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> WHIRLWIND = register("whirlwind", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> PREPARED_SHOT = register("prepared_shot", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ROCKETRY = register("rocketry", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ROCKET_RIDING = register("rocket_riding", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> STRAFE = register("strafe", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> SMELT_BLOCKS = register("smelt_blocks", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> REJUVENATING_SHOT = register("rejuvenating_shot", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ALCHEMISTS_HEART = register("alchemists_heart", (builder) -> builder.persistent(Unit.CODEC));


    public static <T extends EnchantmentEntityEffect> RegistrySupplier<MapCodec<T>> register(String id, MapCodec<T> codec) {
        return EFFECTS.register(id, () -> codec);
    }

    public static <T> RegistrySupplier<DataComponentType<T>> register(String id, UnaryOperator<DataComponentType.Builder<T>> unaryOperator) {
        return TYPES.register(id, () -> unaryOperator.apply(DataComponentType.builder()).build());

    }

    public static void initialize() {

        TYPES.register();
        EFFECTS.register();
    }
}
