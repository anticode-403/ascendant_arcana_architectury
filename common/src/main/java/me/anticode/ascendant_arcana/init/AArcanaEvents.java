package me.anticode.ascendant_arcana.init;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LootEvent;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.config.ServerConfig;
import me.anticode.ascendant_arcana.enchantment.effects.DamageScalingEnchantmentEntityEffect;
import me.anticode.ascendant_arcana.entity.CoinEntity;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.loot.PopulateRelicLootFunction;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import me.anticode.ascendant_arcana.sound.CoinSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.*;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class AArcanaEvents {

    public static void initialize() {
        EntityEvent.LIVING_HURT.register((livingEntity, source, amount) -> {
            if (livingEntity.level().isClientSide()) return EventResult.pass();
            ServerLevel level = (ServerLevel) livingEntity.level();
            Vec3 position = livingEntity.position();
            AtomicBoolean interrupt = new AtomicBoolean(false);
            AArcanaEnchantmentHelper.processEffectType(livingEntity, AArcanaEnchantmentEffects.DAMAGE_TAKEN.get(), (conditionalEffect, enchantmentLevel, stack, slot) -> {
                if (conditionalEffect.test(livingEntity, amount, enchantmentLevel)) {
                    conditionalEffect.effect().apply(level, enchantmentLevel, new EnchantedItemInUse(stack, slot, livingEntity), livingEntity, position);
                    if (conditionalEffect.effect() instanceof DamageScalingEnchantmentEntityEffect effect) {
                        if (effect.damageScalingApply(level, source, amount, enchantmentLevel, livingEntity, position)) {
                            if (conditionalEffect.block_damage()) interrupt.set(true);
                        }
                    } else {
                        if (conditionalEffect.block_damage()) interrupt.set(true);
                    }
                }
            });
            if (interrupt.get()) return EventResult.interruptFalse();
            return EventResult.pass();
        });

        EntityEvent.LIVING_DEATH.register(((livingEntity, damageSource) -> {
            if (livingEntity.level().isClientSide()) return EventResult.pass();
            ServerLevel level = (ServerLevel) livingEntity.level();
            Vec3 position = livingEntity.position();
            AArcanaEnchantmentHelper.processEffectType(livingEntity, AArcanaEnchantmentEffects.DIES.get(), ((enchantmentEntityEffect, integer, stack, equipmentSlot) -> enchantmentEntityEffect.apply(level, integer, new EnchantedItemInUse(stack, equipmentSlot, livingEntity), livingEntity, position)));
            if (damageSource.getEntity() != null && damageSource.getEntity() instanceof LivingEntity attacker) {
                AArcanaEnchantmentHelper.processEffectType(attacker, AArcanaEnchantmentEffects.ON_KILL.get(), ((enchantmentEntityEffect, integer, stack, equipmentSlot) -> enchantmentEntityEffect.apply(level, integer, new EnchantedItemInUse(stack, equipmentSlot, attacker), livingEntity, position)));
                if (attacker.hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA))) {
                    int meganeuraLevel = attacker.getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA)).getAmplifier() + 1;
                    livingEntity.level().explode(attacker, livingEntity.getX(), (livingEntity.getY() + livingEntity.getEyeY()) / 2, livingEntity.getZ(), 1F + (0.4F * meganeuraLevel), Level.ExplosionInteraction.NONE);
                    attacker.removeEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.MEGANEURA));
                }
            }
            return EventResult.pass();
        }));

        EntityEvent.ADD.register((entity, level) -> {
            if (level.isClientSide() && entity instanceof CoinEntity coin) {
                Minecraft.getInstance().getSoundManager().play(new CoinSoundInstance(coin));
            }

            return EventResult.pass();
        });


        LootEvent.MODIFY_LOOT_TABLE.register((resourceKey, context, builtin) -> {
            ServerConfig config = AscendantArcana.config;
            ResourceLocation resourceLocation = resourceKey.location();
            if (builtin && (config.add_boss_drops || config.add_relics_to_entities)) {
                if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/warden"))) {
                    if (config.add_boss_drops) {
                        LootPool.Builder heartPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.WARDEN_HEART.get()));
                        context.addPool(heartPool);
                    }
                    if (config.add_relics_to_entities) {
                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), List.of(RelicTypes.DAMAGE, RelicTypes.PROTECTION, RelicTypes.ENCHANTMENT_CAPACITY))));
                        context.addPool(relicPool);
                    }
                } else if (config.add_relics_to_entities) {
                    if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/witch"))) {
                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(1, 4), List.of(RelicTypes.ENCHANTMENT_CAPACITY))).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
                        context.addPool(poolBuilder);
                    } else if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/wither"))) {
                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), List.of(RelicTypes.DURABILITY, RelicTypes.PROTECTION, RelicTypes.HASTE))));
                        context.addPool(relicPool);
                    } else if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/ender_dragon"))) {
                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), List.of(RelicTypes.PROTECTION, RelicTypes.HASTE))));
                        context.addPool(relicPool);
                    } else if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/wither_skeleton"))) {
                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(1, 4), List.of(RelicTypes.DAMAGE))).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
                        context.addPool(poolBuilder);
                    } else if (resourceLocation.equals(ResourceLocation.tryBuild("minecraft", "entities/evoker"))) {
                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(1, 4), List.of(RelicTypes.ENCHANTMENT_CAPACITY))).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
                        context.addPool(poolBuilder);
                    }
                }
            }
        });
    }
}
