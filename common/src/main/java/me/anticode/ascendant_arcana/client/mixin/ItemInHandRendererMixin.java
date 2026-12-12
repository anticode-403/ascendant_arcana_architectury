package me.anticode.ascendant_arcana.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.client.render.anim.AArcanaUseAnimations;
import me.anticode.ascendant_arcana.client.render.anim.CustomUseAnim;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    protected abstract void applyItemArmTransform(PoseStack poseStack, HumanoidArm humanoidArm, float f);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void customUseAnimation(AbstractClientPlayer abstractClientPlayer, float f, float g, InteractionHand interactionHand, float h, ItemStack itemStack, float i, PoseStack poseStack, MultiBufferSource multiBufferSource, int j, CallbackInfo ci) {
        if (abstractClientPlayer.isScoping() || !abstractClientPlayer.isUsingItem() || abstractClientPlayer.getUsedItemHand() != interactionHand || itemStack.isEmpty()) return;

        if (!ItemStack.isSameItem(itemStack, abstractClientPlayer.getUseItem())) return;

        CustomUseAnim animation = AArcanaUseAnimations.get(itemStack);

        if (animation == null) return;

        HumanoidArm arm = interactionHand == InteractionHand.MAIN_HAND ? abstractClientPlayer.getMainArm() : abstractClientPlayer.getMainArm().getOpposite();

        boolean right = arm == HumanoidArm.RIGHT;
        float useTicks = abstractClientPlayer.getTicksUsingItem() + f;

        poseStack.pushPose();

        applyItemArmTransform(poseStack, arm, i);
        animation.firstPerson(poseStack, abstractClientPlayer, arm, useTicks, i);

        ((ItemInHandRenderer)(Object)this).renderItem(abstractClientPlayer, itemStack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right, poseStack, multiBufferSource, j);

        poseStack.popPose();

        ci.cancel();
    }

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