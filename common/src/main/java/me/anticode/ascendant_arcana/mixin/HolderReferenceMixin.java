package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Holder.Reference.class)
public abstract class HolderReferenceMixin<T> {
    @Shadow
    @Nullable
    private ResourceKey<T> key;

    @Shadow
    @Final
    private HolderOwner<T> owner;

    @Shadow
    @Nullable
    private T value;

    @Inject(method = {"value", "key", "isBound"}, at = @At("HEAD"), cancellable = true)
    private void disableEnchantments(CallbackInfoReturnable<T> cir) {
        if (owner.equals(AArcanaEnchantmentHelper.HOLDER_OWNER)) {
            if (key == null || value == null) {
                key = (ResourceKey<T>) AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT;
                value = (T) new Enchantment.Builder(Enchantment.definition(HolderSet.empty(), 1, 1, Enchantment.constantCost(0), Enchantment.constantCost(0), 0)).build(AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT.location());
            }
        }
    }
}
