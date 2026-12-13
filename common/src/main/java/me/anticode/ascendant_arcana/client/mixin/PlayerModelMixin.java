package me.anticode.ascendant_arcana.client.mixin;

import me.anticode.ascendant_arcana.client.render.anim.AArcanaUseAnimations;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void customUseAnimation(T livingEntity, float f, float g, float h, float i, float j, CallbackInfo ci) {
        float partialTick = Mth.clamp(h - livingEntity.tickCount, 0.0F, 1.0F);

        var frame = AArcanaUseAnimations.getFrame(livingEntity, partialTick);

        if (frame == null) return;

        PlayerModel<?> model = (PlayerModel<?>)(Object)this;
        HumanoidArm arm = frame.arm(livingEntity);

        if (frame.timed()) {
            frame.animation().thirdPersonTimed(model, livingEntity, arm, frame.elapsedTicks(), frame.duration());
        } else {
            frame.animation().thirdPerson(model, livingEntity, arm, frame.elapsedTicks());
        }

        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }
}
