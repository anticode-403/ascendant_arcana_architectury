package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.stream.Stream;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "getItemEnchantmentLevel", at = @At("RETURN"))
    private static int disableDisabledEnchantmentFunctionality(int original, @Local(argsOnly = true) Holder<Enchantment> holder) {
        if (!AArcanaEnchantmentHelper.isEnchantmentEnabled(holder)) {
            return 0;
        }
        return original;
    }

    @Inject(method = "selectEnchantment", at = @At(value = "RETURN", ordinal = 1))
    private static void enchantmentCapacity(RandomSource randomSource, ItemStack itemStack, int level, Stream<Holder<Enchantment>> stream, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        for (int i = cir.getReturnValue().size() - 1; i >= 0; i--) {
            EnchantmentInstance entry = cir.getReturnValue().get(i);
            if (AArcanaEnchantmentHelper.getEnchantmentUsage(itemStack) + (AArcanaEnchantmentHelper.getEnchantmentCost(entry.enchantment) * entry.level) > AArcanaEnchantmentHelper.getEnchantmentCapacity(itemStack)) {
                cir.getReturnValue().remove(i);
            }
        }
    }

    @ModifyVariable(method = "setEnchantments", at = @At("HEAD"), argsOnly = true)
    private static ItemEnchantments enchantmentCapacity(ItemEnchantments itemEnchantments, @Local(argsOnly = true) ItemStack itemStack) {
        ItemEnchantments.Mutable newEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Holder<Enchantment> enchantment : itemEnchantments.keySet()) {
            if (AArcanaEnchantmentHelper.isEnchantmentEnabled(enchantment)) {
                newEnchantments.set(enchantment, itemEnchantments.getLevel(enchantment));
            } else {
                Holder<Enchantment> replacement = AArcanaEnchantmentHelper.getReplacement(enchantment, itemStack);
                if (replacement != null) {
                    newEnchantments.set(replacement, Math.min(replacement.value().getMaxLevel(), itemEnchantments.getLevel(enchantment)));
                }

            }
        }
        int runningTotal = 0;
        ItemEnchantments replaced = newEnchantments.toImmutable();
        for (Holder<Enchantment> enchantment : replaced.keySet()) {
            int enchantCost = AArcanaEnchantmentHelper.getEnchantmentCost(enchantment) * replaced.getLevel(enchantment);
            if (runningTotal + enchantCost <= AArcanaEnchantmentHelper.getEnchantmentCapacity(itemStack)) {
                newEnchantments.set(enchantment, replaced.getLevel(enchantment));
                runningTotal += enchantCost;
            }
        }
        return newEnchantments.toImmutable();
    }

    @ModifyReturnValue(method = "modifyDamage", at = @At("RETURN"))
    private static float modifyDamage(float original, @Local(argsOnly = true) ItemStack itemStack) {
        return (float)RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, original, itemStack);
    }

    @ModifyVariable(method = "selectEnchantment", at = @At("HEAD"), argsOnly = true)
    private static Stream<Holder<Enchantment>> filterDisabledEnchantments(Stream<Holder<Enchantment>> stream) {
        return stream.filter(AArcanaEnchantmentHelper::isEnchantmentEnabled);
    }
}
