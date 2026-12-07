package me.anticode.ascendant_arcana.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;isUsingItem()Z"))
    private boolean ascendant_arcana$preventLensingAnimation(boolean original, @Local(argsOnly = true) AbstractClientPlayer abstractClientPlayer, @Local(argsOnly = true) ItemStack itemStack, @Local(argsOnly = true) InteractionHand interactionHand) {
        if (original && itemStack.getItem() instanceof CrossbowItem && abstractClientPlayer.getUsedItemHand() == interactionHand && ((CrossbowUserAccess) abstractClientPlayer).ascendant_arcana$getCrossbowUseId() != 0) return false;
        return original;
    }

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;isCharged(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean ascendant_arcana$retainLensingPose(boolean original, @Local(argsOnly = true) AbstractClientPlayer abstractClientPlayer, @Local(argsOnly = true) InteractionHand interactionHand) {
        if (original) return true;

        return abstractClientPlayer.isUsingItem() && abstractClientPlayer.getUsedItemHand() == interactionHand
                && ((CrossbowUserAccess) abstractClientPlayer).ascendant_arcana$getCrossbowUseId() != 0;
    }
}