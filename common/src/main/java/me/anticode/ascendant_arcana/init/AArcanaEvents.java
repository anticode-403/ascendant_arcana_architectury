package me.anticode.ascendant_arcana.init;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import me.anticode.ascendant_arcana.enchantment.effects.DamageScalingEnchantmentEntityEffect;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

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
                if (attacker.hasEffect(AArcanaMobEffects.getHolder(attacker.registryAccess(), AArcanaMobEffects.MEGANEURA))) {
                    int meganeuraLevel = attacker.getEffect(AArcanaMobEffects.getHolder(attacker.registryAccess(), AArcanaMobEffects.MEGANEURA)).getAmplifier() + 1;
                    livingEntity.level().explode(attacker, livingEntity.getX(), (livingEntity.getY() + livingEntity.getEyeY()) / 2, livingEntity.getZ(), 1F + (0.4F * meganeuraLevel), Level.ExplosionInteraction.NONE);
                    attacker.removeEffect(AArcanaMobEffects.getHolder(attacker.registryAccess(), AArcanaMobEffects.MEGANEURA));
                }
            }
            return EventResult.pass();
        }));
    }
}
