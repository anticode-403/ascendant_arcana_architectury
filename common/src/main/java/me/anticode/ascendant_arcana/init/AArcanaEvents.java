package me.anticode.ascendant_arcana.init;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.anticode.ascendant_arcana.enchantment.effects.DamageScalingEnchantmentEntityEffect;
import me.anticode.ascendant_arcana.enchantment.effects.DamageTakenConditionalEffect;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

public class AArcanaEvents {

    public static void initialize() {
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            ServerLevel level = (ServerLevel) entity.level();
            Vec3 position = entity.position();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (!slot.isArmor()) continue;
                ItemStack stack = entity.getItemBySlot(slot);
                ItemEnchantments enchantments = stack.getEnchantments();
                if (!enchantments.isEmpty()) {
                    for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                        Enchantment enchantment = entry.getKey().value();
                        int enchantmentLevel = entry.getIntValue();
                        for(DamageTakenConditionalEffect<EnchantmentEntityEffect> conditionalEffect : enchantment.getEffects(AArcanaEnchantmentEffects.DAMAGE_TAKEN.get())) {
                            if (conditionalEffect.test(entity, amount, enchantmentLevel)) {
                                conditionalEffect.effect().apply(level, enchantmentLevel, new EnchantedItemInUse(stack, slot, entity), entity, position);
                                if (conditionalEffect.effect() instanceof DamageScalingEnchantmentEntityEffect effect) {
                                    if (effect.damageScalingApply(level, source, amount, enchantmentLevel, entity, position)) {
                                        if (conditionalEffect.block_damage()) return EventResult.interruptTrue();
                                    }
                                } else {
                                    if (conditionalEffect.block_damage()) return EventResult.interruptTrue();
                                }
                            }
                        }
                    }
                }
            }
            return EventResult.pass();
        });
    }
}
