package me.anticode.ascendant_arcana.client.render.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

public interface CustomUseAnim {
    default void firstPerson(PoseStack poseStack, LivingEntity entity, HumanoidArm arm, float useTicks, float equipProgress) {}

    default void thirdPerson(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm, float useTicks) {}

    default void firstPersonTimed(PoseStack poseStack, LivingEntity entity, HumanoidArm arm, float elapsedTicks, float duration, float equipProgress) {
        firstPerson(poseStack, entity, arm, elapsedTicks, equipProgress);
    }

    default void thirdPersonTimed(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm, float elapsedTicks, float duration) {
        thirdPerson(model, entity, arm, elapsedTicks);
    }

    default boolean holdForTransition() {
        return false;
    }

    default boolean twoHanded() {
        return false;
    }
}
