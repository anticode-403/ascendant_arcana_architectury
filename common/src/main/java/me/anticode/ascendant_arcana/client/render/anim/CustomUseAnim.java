package me.anticode.ascendant_arcana.client.render.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

public interface CustomUseAnim {
    default void firstPerson(PoseStack poseStack, LivingEntity entity, HumanoidArm arm, float useTicks, float equipProgress) {}

    default void thirdPerson(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm, float useTicks) {}

    default boolean twoHanded() {
        return false;
    }
}
