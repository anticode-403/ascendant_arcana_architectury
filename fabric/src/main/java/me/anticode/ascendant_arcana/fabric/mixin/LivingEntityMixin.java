package me.anticode.ascendant_arcana.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.init.AArcanaAttributes;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void createLivingAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        if (!AArcanaAttributes.DAMAGE_TAKEN.isPresent()) AArcanaAttributes.initialize();
        cir.getReturnValue().add(AArcanaAttributes.DAMAGE_TAKEN).add(AArcanaAttributes.DRAW_SPEED);
    }

    @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
    private float applyProtectionStat(float original, @Local(argsOnly = true) DamageSource damageSource) {
        if (damageSource.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) return original;
        double protectionStrength = 0F;
        LivingEntity livingEntity = (LivingEntity)(Object)this;
        for (ItemStack stack : livingEntity.getArmorSlots()) {
            protectionStrength += RelicHelper.getAllRawBonusesOfType(RelicTypes.PROTECTION, stack);
        }
        float multiplier = 1F - (float) protectionStrength;
        return original * multiplier;
    }
}
