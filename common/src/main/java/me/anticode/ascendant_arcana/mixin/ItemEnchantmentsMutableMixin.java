package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEnchantments.Mutable.class)
public class ItemEnchantmentsMutableMixin {
    @Inject(method = {"set", "upgrade"}, at = @At("HEAD"), cancellable = true)
    private void disableEnchantmentsSet(Holder<Enchantment> holder, int i, CallbackInfo ci) {
        if (holder == null) {
            ci.cancel();
        } else if (!AArcanaEnchantmentHelper.isEnchantmentEnabled(holder)) {
            ci.cancel();
        }
    }
}
