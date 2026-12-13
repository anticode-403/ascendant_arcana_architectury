package me.anticode.ascendant_arcana.client.render.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HeavySwingAnim implements CustomUseAnim {
    private static final float STRIKE_DURATION = 1.4F;
    private static final float HOLD_DURATION = 5.0F;
    private static final HeavyAttackUseAnim CHARGE_ANIMATION = new HeavyAttackUseAnim();

    private Quaternionf getRotation(ModelPart part) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    private void setRotation(ModelPart part, Quaternionf rotation) {
        Matrix3d matrix = new Matrix3d().rotation(new Quaterniond(rotation).normalize());

        double cosY = Math.hypot(matrix.m00(), matrix.m01());

        float x;
        float y = (float)Math.atan2(-matrix.m02(), cosY);
        float z;

        if (cosY > 1.0E-6) {
            x = (float)Math.atan2(matrix.m12(), matrix.m22());
            z = (float)Math.atan2(matrix.m01(), matrix.m00());
        } else {
            x = (float)Math.atan2(-matrix.m21(), matrix.m11());
            z = 0.0F;
        }

        part.setRotation(x, y, z);
    }

    private float smooth(float progress) {
        progress = Mth.clamp(progress, 0.0F, 1.0F);
        return progress * progress * (3.0F - 2.0F * progress);
    }

    private float getWeight(float elapsedTicks, float duration) {
        float recoveryStart = STRIKE_DURATION + HOLD_DURATION;
        float recoveryDuration = Math.max(1.0F, duration - recoveryStart);

        return 1.0F - smooth((elapsedTicks - recoveryStart) / recoveryDuration);
    }

    private float getSwing(float elapsedTicks) {
        float progress = Mth.clamp(elapsedTicks / STRIKE_DURATION, 0.0F, 1.0F);
        return 1.0F - (1.0F - progress) * (1.0F - progress);
    }

    @Override
    public void firstPersonTimed(PoseStack poseStack, LivingEntity entity, HumanoidArm arm, float elapsedTicks, float duration, float equipProgress) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        float weight = getWeight(elapsedTicks, duration);
        float swing = getSwing(elapsedTicks);

        poseStack.translate(side * Mth.lerp(swing, -0.80F, 0.05F) * weight, -0.10F * weight, 0.15F * weight);

        poseStack.mulPose(Axis.YP.rotationDegrees(-side * 145.0F * swing * weight));

        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 65.0F * weight));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 25.0F * weight));
        poseStack.mulPose(Axis.XP.rotationDegrees(-15.0F * weight));
    }

    @Override
    public void thirdPersonTimed(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm, float elapsedTicks, float duration) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;

        ModelPart activeArm = right ? model.rightArm : model.leftArm;
        ModelPart passiveArm = right ? model.leftArm : model.rightArm;

        Quaternionf idleRotation = getRotation(activeArm);
        Quaternionf passiveIdleRotation = getRotation(passiveArm);

        CHARGE_ANIMATION.thirdPerson(model, entity, arm, 12.0F);

        Quaternionf chargeRotation = getRotation(activeArm);
        Quaternionf passiveChargeRotation = getRotation(passiveArm);

        Vector3f direction = chargeRotation.transform(new Vector3f(0.0F, 1.0F, 0.0F));

        float startAngle = (float)Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG;
        float endAngle = -side * 90.0F;
        float sweepAngle = Mth.wrapDegrees(endAngle - startAngle) * Mth.DEG_TO_RAD;

        Quaternionf strikeRotation = new Quaternionf().rotationY(sweepAngle).mul(chargeRotation);

        float recoveryStart = STRIKE_DURATION + HOLD_DURATION;
        Quaternionf rotation;

        if (elapsedTicks < STRIKE_DURATION) {
            rotation = new Quaternionf().rotationY(sweepAngle * getSwing(elapsedTicks)).mul(chargeRotation);
        } else if (elapsedTicks < recoveryStart) {
            rotation = strikeRotation;
        } else {
            float recovery = smooth((elapsedTicks - recoveryStart) / Math.max(1.0F, duration - recoveryStart));

            rotation = strikeRotation.slerp(idleRotation, recovery);
            passiveChargeRotation.slerp(passiveIdleRotation, recovery);
        }

        setRotation(activeArm, rotation);
        setRotation(passiveArm, passiveChargeRotation);
    }
}