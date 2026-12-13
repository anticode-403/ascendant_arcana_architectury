package me.anticode.ascendant_arcana.client.render.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

public class HeavyAttackUseAnim implements CustomUseAnim {
    private static final float WINDUP_DURATION = 12.0F;

    private float getProgress(float useTicks) {
        float progress = Mth.clamp(useTicks / WINDUP_DURATION, 0.0F, 1.0F);
        return progress * progress * (3.0F - 2.0F * progress);
    }

    @Override
    public void firstPerson(PoseStack poseStack, LivingEntity entity, HumanoidArm arm, float useTicks, float equipProgress) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float progress = getProgress(useTicks);

        float bob = Mth.sin(useTicks * 0.12F) * 0.0075F * progress;

        poseStack.translate(-side * 0.80F * progress, -0.10F * progress + bob, 0.15F * progress);

        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 65.0F * progress));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 25.0F * progress));
        poseStack.mulPose(Axis.XP.rotationDegrees(-15.0F * progress));
    }

    @Override
    public void thirdPerson(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm, float useTicks) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        float progress = getProgress(useTicks);

        ModelPart activeArm = right ? model.rightArm : model.leftArm;
        ModelPart passiveArm = right ? model.leftArm : model.rightArm;

        float bob = Mth.sin(useTicks * 0.12F) * 0.015F;

        activeArm.xRot = Mth.lerp(progress, activeArm.xRot, -2.72F + bob);
        activeArm.yRot = Mth.lerp(progress, activeArm.yRot, side * 0.16F);
        activeArm.zRot = Mth.lerp(progress, activeArm.zRot, side * 2.04F);

        if (entity.getItemInHand(entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).isEmpty()) {
            passiveArm.xRot = Mth.lerp(progress, passiveArm.xRot, 0.35F);
            passiveArm.yRot = Mth.lerp(progress, passiveArm.yRot, -side * 0.15F);
            passiveArm.zRot = Mth.lerp(progress, passiveArm.zRot, side * 0.20F);
        }
    }

    @Override
    public boolean holdForTransition() {
        return true;
    }
}
