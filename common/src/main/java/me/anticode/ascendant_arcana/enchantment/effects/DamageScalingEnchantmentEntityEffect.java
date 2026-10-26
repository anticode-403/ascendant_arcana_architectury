package me.anticode.ascendant_arcana.enchantment.effects;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

public interface DamageScalingEnchantmentEntityEffect extends EnchantmentEntityEffect {
    boolean damageScalingApply(ServerLevel serverLevel, DamageSource source, float amount, int enchantmentLevel, Entity entity, Vec3 position);
}
