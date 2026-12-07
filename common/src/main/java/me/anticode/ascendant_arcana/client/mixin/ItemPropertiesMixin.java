package me.anticode.ascendant_arcana.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemProperties.class)
public class ItemPropertiesMixin {
    @ModifyReturnValue(method = "method_27890", at = @At("RETURN"))
    private static float modifyBowPullView(float original, @Local(argsOnly = true) ItemStack itemStack, @Local(argsOnly = true) LivingEntity livingEntity) {
        return ascendant_arcana$applyHasteRelic(original, itemStack, livingEntity);
    }

    @ModifyReturnValue(method = "method_27888", at = @At("RETURN"))
    private static float modifyCrossbowPullView(float original, @Local(argsOnly = true) ItemStack itemStack, @Local(argsOnly = true) LivingEntity livingEntity) {
        return ascendant_arcana$applyHasteRelic(original, itemStack, livingEntity);
    }

    @ModifyReturnValue(method = "getProperty", at = @At("RETURN"))
    private static ItemPropertyFunction ascendant_arcana$preventLensingPulling(ItemPropertyFunction original, ItemStack stack, ResourceLocation location) {
        if (original == null || !(stack.getItem() instanceof CrossbowItem)) return original;
        if (!location.getNamespace().equals("minecraft")) return original;
        if (!location.getPath().equals("pull") && !location.getPath().equals("pulling")) return original;

        return (itemStack, level, entity, seed) -> {
            if (entity != null && entity.isUsingItem() && entity.getUseItem() == itemStack
                    && ((CrossbowUserAccess) entity).ascendant_arcana$getCrossbowUseId() != 0) return 0F;
            return original.call(itemStack, level, entity, seed);
        };
    }

    @Unique
    private static float ascendant_arcana$applyHasteRelic(float original, ItemStack itemStack, LivingEntity livingEntity) {
        if (original == 0 || original == 1) return original;
        float hasteMultiplier = (float) RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, itemStack) / 2;
        float playerMultiplier = 0F;
        MobEffectInstance effectInstance = livingEntity.getEffect(AArcanaMobEffects.getHolder(livingEntity.registryAccess(), AArcanaMobEffects.ARCHERS_GAMBIT));
        if (effectInstance != null) playerMultiplier = (float)(effectInstance.getAmplifier() + 1) * 0.3F;
        float newValue = (original * (1 + playerMultiplier)) * (1 + hasteMultiplier);
        if (newValue > 1) return 1;
        return newValue;
    }
}
