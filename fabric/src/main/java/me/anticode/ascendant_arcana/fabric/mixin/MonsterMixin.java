package me.anticode.ascendant_arcana.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(Monster.class)
public class MonsterMixin {
    @WrapOperation(method = "getProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ProjectileWeaponItem;getSupportedHeldProjectiles()Ljava/util/function/Predicate;"))
    private Predicate<ItemStack> getHeldProjectileType(ProjectileWeaponItem instance, Operation<Predicate<ItemStack>> original, @Local(argsOnly = true) ItemStack itemStack) {
        return AArcanaEnchantmentHelper.getAmmoItems(itemStack);
    }

    @Inject(method = "getProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"), cancellable = true)
    private void vanillaEntitiesUseEnchantedProjectiles(ItemStack itemStack, CallbackInfoReturnable<ItemStack> cir, @Local Predicate<ItemStack> predicate) {
        if (predicate instanceof Ingredient ingredient && itemStack.isEmpty()) {
            cir.setReturnValue(ingredient.getItems()[0]);
        }
    }
}
