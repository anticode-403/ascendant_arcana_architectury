package me.anticode.ascendant_arcana.client.mixin;

import me.anticode.ascendant_arcana.client.render.anim.AArcanaUseAnimations;
import me.anticode.ascendant_arcana.client.render.anim.CustomUseAnim;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim*", at = @At("TAIL"))
    private void customUseAnimation(T livingEntity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!livingEntity.isUsingItem()) return;

        CustomUseAnim animation = AArcanaUseAnimations.get(livingEntity.getUseItem());

        if (animation == null) return;

        HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;

        HumanoidArm arm = livingEntity.getUsedItemHand() == InteractionHand.MAIN_HAND ? livingEntity.getMainArm() : livingEntity.getMainArm().getOpposite();

        float partialTick = Mth.clamp(ageInTicks - livingEntity.tickCount, 0.0F, 1.0F);
        float useTicks = livingEntity.getTicksUsingItem() + partialTick;

        animation.thirdPerson(model, livingEntity, arm, useTicks);
    }
}
