package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.api.EnchantedArrow;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(BowItem.class)
public class BowItemMixin {
    @Inject(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Projectile;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER))
    private void applyEnchantmentValues(
            LivingEntity livingEntity, Projectile projectile, int i, float f, float g, float h, LivingEntity livingEntity2, CallbackInfo ci, @Local(argsOnly = true, ordinal = 2) float j) {
        ItemStack stack = projectile.getWeaponItem();
        if (projectile instanceof AbstractArrow arrow) {
            AArcanaEnchantmentHelper.applyPpeRelicsAndEnchantments(arrow, stack);

            if (AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PREPARED_SHOT.get()) != null && livingEntity.hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.PREPARED))) {
                int prepared = livingEntity.getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.PREPARED)).getAmplifier() + 1;
                ((EnchantedArrow) projectile).ascendant_arcana$setPreparedLevel(prepared);
                livingEntity.removeEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.PREPARED));
            }
        }

        RandomSource random = RandomSource.createNewThreadLocalInstance();
        float inaccuracy = AArcanaEnchantmentHelper.processEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILE_INACCURACY.get());
        if (inaccuracy == 0) return;
        float rand_pitch = random.nextFloat() * inaccuracy * 2f;
        float rand_yaw = random.nextFloat() * inaccuracy * 2f;
        float pitch = livingEntity.getXRot() + (random.nextBoolean() ? rand_pitch : -rand_pitch);
        float yaw = livingEntity.getYRot() + (random.nextBoolean() ? rand_yaw : -rand_yaw);
        projectile.shootFromRotation(livingEntity, pitch, yaw + j, f, g, h);
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
    private float modifyGetPower(int i, Operation<Float> original, @Local(argsOnly = true) ItemStack itemStack) {
        float hasteMultiplier = 1 + ((float) RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, itemStack) / 2);
        return original.call(Mth.ceil(i * hasteMultiplier));
    }
}
