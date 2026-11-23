package me.anticode.ascendant_arcana.enchantment.conditional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.enchantment.effects.ProjectileHitBlockEnchantmentEntityEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.BlockHitResult;

public record ProjectileHitConditionalEffect<T> (T effect, EnchantmentTarget target, boolean allowRicochet, boolean missOnly) {
    public static <T> Codec<ProjectileHitConditionalEffect<T>> codec(Codec<T> effectCodec) {
        return RecordCodecBuilder.create(instance -> instance.group(effectCodec.fieldOf("effect").forGetter(ProjectileHitConditionalEffect::effect), EnchantmentTarget.CODEC.optionalFieldOf("target", EnchantmentTarget.DAMAGING_ENTITY).forGetter(ProjectileHitConditionalEffect::target), Codec.BOOL.optionalFieldOf("allow_ricochet", true).forGetter(ProjectileHitConditionalEffect::allowRicochet), Codec.BOOL.optionalFieldOf("miss_only", false).forGetter(ProjectileHitConditionalEffect::missOnly)).apply(instance, ProjectileHitConditionalEffect::new));
    }

    public void process(int maxRicochet, int ricochetBounces, boolean hitEntity, ServerLevel serverLevel, int enchantmentLevel, ItemStack firedFromWeapon, LivingEntity owner, Entity projectile, BlockHitResult blockHitResult) {
        if ((allowRicochet() && !missOnly())
                || (!missOnly() && !allowRicochet() && (maxRicochet == 0 || ricochetBounces >= maxRicochet))
                || (missOnly() && allowRicochet() && !hitEntity)
                || (!allowRicochet() && missOnly() && (maxRicochet == 0 || ricochetBounces >= maxRicochet) && !hitEntity)) {
            if (effect() instanceof ProjectileHitBlockEnchantmentEntityEffect projectileEffect) {
                projectileEffect.blockHitApply(serverLevel, enchantmentLevel, new EnchantedItemInUse(firedFromWeapon, EquipmentSlot.MAINHAND, owner), target() == EnchantmentTarget.DAMAGING_ENTITY ? projectile : owner, blockHitResult.getLocation(), blockHitResult);
            } else if (effect() instanceof EnchantmentEntityEffect entityEffect) {
                entityEffect.apply(serverLevel, enchantmentLevel, new EnchantedItemInUse(firedFromWeapon, EquipmentSlot.MAINHAND, owner), target() == EnchantmentTarget.DAMAGING_ENTITY ? projectile : owner, blockHitResult.getLocation());
            }
        }
    }
}
