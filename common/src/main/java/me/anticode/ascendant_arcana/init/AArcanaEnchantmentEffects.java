package me.anticode.ascendant_arcana.init;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.enchantment.BuffIndirectDamageType;
import me.anticode.ascendant_arcana.enchantment.conditional.*;
import me.anticode.ascendant_arcana.enchantment.effects.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.item.crafting.Ingredient;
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
    public static final RegistrySupplier<MapCodec<EvokersWrathEffect>> EVOKERS_WRATH_EFFECT = register("evokers_wrath", EvokersWrathEffect.CODEC);
    public static final RegistrySupplier<MapCodec<DebilitatingChainEffect>> DEBILITATING_CHAIN_EFFECT = register("debilitating_chain", DebilitatingChainEffect.CODEC);
    public static final RegistrySupplier<MapCodec<SoulBurstEffect>> SOUL_BURST_EFFECT = register("soul_burst", SoulBurstEffect.CODEC);
    public static final RegistrySupplier<MapCodec<SlayingTempoEffect>> SLAYING_TEMPO_EFFECT = register("slaying_tempo", SlayingTempoEffect.CODEC);
    public static final RegistrySupplier<MapCodec<CleanseMobEffect>> CLEANSE_MOB_EFFECT = register("cleanse_mob_effect", CleanseMobEffect.CODEC);
    public static final RegistrySupplier<MapCodec<MiasmaEffect>> MIASMA_EFFECT = register("miasma", MiasmaEffect.CODEC);
    public static final RegistrySupplier<MapCodec<StormAnchorEffect>> STORM_ANCHOR_EFFECT = register("storm_anchor", StormAnchorEffect.CODEC);
    public static final RegistrySupplier<MapCodec<WhirlpoolEffect>> WHIRLPOOL_EFFECT = register("whirlpool", WhirlpoolEffect.CODEC);
    public static final RegistrySupplier<MapCodec<TeleportToTargetEffect>> TELEPORT_EFFECT = register("teleport_to_target", TeleportToTargetEffect.CODEC);
    public static final RegistrySupplier<MapCodec<HealEffect>> HEAL_EFFECT = register("heal", HealEffect.CODEC);
    public static final RegistrySupplier<MapCodec<ShieldBashEffect>> SHIELD_BASH_EFFECT = register("shield_bash", ShieldBashEffect.CODEC);
    public static final RegistrySupplier<MapCodec<ApplyItemCooldown>> ITEM_COOLDOWN_EFFECT = register("item_cooldown", ApplyItemCooldown.CODEC);
    public static final RegistrySupplier<MapCodec<ThrowCoinEffect>> THROW_COIN_EFFECT = register("throw_coin", ThrowCoinEffect.CODEC);
    public static final RegistrySupplier<MapCodec<PlayAnimationEffect>> PLAY_ANIMATION_EFFECT = register("play_animation", PlayAnimationEffect.CODEC);
    public static final RegistrySupplier<MapCodec<SwingHandEffect>> SWING_HAND_EFFECT = register("swing_hand", SwingHandEffect.CODEC);
    public static final RegistrySupplier<MapCodec<AoEMeleeAttack>> AOE_ATTACK_EFFECT = register("aoe_melee_attack", AoEMeleeAttack.CODEC);
    public static final RegistrySupplier<MapCodec<ChargeConditionalEffect>> CHARGE_CONDITIONAL_EFFECT = register("require_charge", ChargeConditionalEffect.CODEC);
    public static final RegistrySupplier<MapCodec<ClearCharge>> CLEAR_CHARGE_EFFECT = register("clear_charge", ClearCharge.CODEC);
    public static final RegistrySupplier<MapCodec<ModifyCharge>> MODIFY_CHARGE_EFFECT = register("modify_charge", ModifyCharge.CODEC);
    public static final RegistrySupplier<MapCodec<ApplyKnockbackEffect>> APPLY_KNOCKBACK_EFFECT = register("apply_knockback", ApplyKnockbackEffect.CODEC);

    public static final RegistrySupplier<DataComponentType<List<DamageTakenConditionalEffect<EnchantmentEntityEffect>>>> DAMAGE_TAKEN = register("damage_taken", (builder) -> builder.persistent(DamageTakenConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<TargetedConditionalEffect<EnchantmentEntityEffect>>>> PERFECT_HIT = register("perfect_hit", (builder) -> builder.persistent(TargetedConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<TargetedConditionalEffect<EnchantmentEntityEffect>>>> CRITICAL_HIT = register("critical_hit", (builder) -> builder.persistent(TargetedConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<EnchantmentEntityEffect>>> ON_KILL = register("on_kill", (builder) -> builder.persistent(EnchantmentEntityEffect.CODEC.listOf()));
    public static final RegistrySupplier<DataComponentType<List<EnchantmentEntityEffect>>> DIES = register("dies", (builder) -> builder.persistent(EnchantmentEntityEffect.CODEC.listOf()));
    public static final RegistrySupplier<DataComponentType<List<ProjectileHitConditionalEffect<EnchantmentEntityEffect>>>> PROJECTILE_BLOCK_HIT = register("projectile_block_hit", (builder) -> builder.persistent(ProjectileHitConditionalEffect.codec(EnchantmentEntityEffect.CODEC).listOf()));
    public static final RegistrySupplier<DataComponentType<List<TargetedConditionalEffect<EnchantmentEntityEffect>>>> TRIDENT_STICK_TICK = register("trident_stick_tick", (builder) -> builder.persistent(TargetedConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<ReplaceAttackActionConditionalEffect<EnchantmentEntityEffect>>>> REPLACE_ATTACK = register("replace_attack", (builder) -> builder.persistent(ReplaceAttackActionConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>>> REPLACE_USE = register("replace_use", (builder) -> builder.persistent(ReplaceUseActionConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY)));
    public static final RegistrySupplier<DataComponentType<List<DamageBlockedConditionalEffect<EnchantmentEntityEffect>>>> DAMAGE_BLOCKED = register("damage_blocked", (builder) -> builder.persistent(DamageBlockedConditionalEffect.codec(EnchantmentEntityEffect.CODEC, LootContextParamSets.ENCHANTED_ENTITY).listOf()));
    public static final RegistrySupplier<DataComponentType<List<BuffIndirectDamageType>>> BUFF_INDIRECT_DAMAGE = register("buff_indirect_damage", (builder) -> builder.persistent(BuffIndirectDamageType.CODEC.codec().listOf()));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> USE_ITEM_MOVEMENT_SPEED_PENALTY_RESISTANCE = register("use_item_movement_speed_penalty_resistance", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> MOVEMENT_PENALTY_RESISTANCE = register("movement_penalty_resistance", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> PROJECTILE_INACCURACY = register("projectile_inaccuracy", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> MAX_PROJECTILE_COUNT = register("max_projectile_count", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> PROJECTILES_PER_SHOT = register("projectiles_per_shot", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> PROJECTILE_DAMAGE_MULTIPLIER = register("projectile_damage_multiplier", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> LAUNCHING_CHARGE = register("launching_charge", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> RICOCHET = register("ricochet", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> BLAZEBOLT_LENGTH = register("blazebolt_length", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> STOPPING_POWER = register("stopping_power", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<LevelBasedValue>> EXCAVATING = register("excavating", (builder) -> builder.persistent(LevelBasedValue.CODEC));
    public static final RegistrySupplier<DataComponentType<Ingredient>> REPLACE_AMMO_TYPE = register("replace_ammo_type", (builder) -> builder.persistent(Ingredient.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> GUIDING = register("guiding", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> PRESERVE_CHARGING = register("preserve_charging", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> WHIRLWIND = register("whirlwind", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> PREPARED_SHOT = register("prepared_shot", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ROCKETRY = register("rocketry", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ALLOW_ELYTRA_ROCKET = register("allow_elytra_rocket", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> STRAFE = register("strafe", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> SMELT_BLOCKS = register("smelt_blocks", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> REJUVENATING_SHOT = register("rejuvenating_shot", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> ALCHEMISTS_HEART = register("alchemists_heart", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> TURTLE_HEART = register("turtle_heart", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> WITCH_HEART = register("witch_heart", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> BLADEHEART = register("bladeheart", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> PINCUSHION = register("pincushion", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> SURROUNDED = register("surrounded", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> DEFLECT = register("deflect", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> TRIDENT_STICK_ON_HIT = register("trident_stick_on_hit", (builder) -> builder.persistent(Unit.CODEC));
    public static final RegistrySupplier<DataComponentType<Unit>> SONIC_BLAST = register("sonic_blast", (builder) -> builder.persistent(Unit.CODEC));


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
