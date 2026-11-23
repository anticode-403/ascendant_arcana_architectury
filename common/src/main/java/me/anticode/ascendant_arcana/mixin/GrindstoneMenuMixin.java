package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaItems;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
    @Inject(method = "removeNonCursesFrom", at = @At("HEAD"), cancellable = true)
    private void grind(ItemStack itemStack, CallbackInfoReturnable<ItemStack> cir) {
        ItemEnchantments enchantments;
        if (itemStack.is(Items.ENCHANTED_BOOK)) enchantments = itemStack.get(DataComponents.STORED_ENCHANTMENTS);
        else enchantments = itemStack.get(DataComponents.ENCHANTMENTS);
        RelicContents relics;
        if (itemStack.is(AArcanaItems.RELIC)) relics = itemStack.get(AArcanaDataComponents.STORED_RELICS.get());
        else relics = itemStack.get(AArcanaDataComponents.RELICS.get());
        if (enchantments == null && relics == null) {
            ItemStack copyStack = itemStack.copy();
            // TODO: Test that this fully repairs the damaged item.
            copyStack.set(DataComponents.DAMAGE, 0);
            cir.setReturnValue(itemStack);
            cir.cancel();
        } else if (enchantments != null) {
            // TODO: Make this properly grind relics too.
            cir.setReturnValue(AArcanaEnchantmentHelper.convertEnchantmentsToScrap(enchantments));
            cir.cancel();
        }
    }
}
