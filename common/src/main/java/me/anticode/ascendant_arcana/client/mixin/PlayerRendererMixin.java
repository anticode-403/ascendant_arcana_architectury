package me.anticode.ascendant_arcana.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    @ModifyReturnValue(method = "getArmPose", at = @At("RETURN"))
    private static HumanoidModel.ArmPose ascendant_arcana$preventLensingArmPose(HumanoidModel.ArmPose original, AbstractClientPlayer player, InteractionHand hand) {
        if (original != HumanoidModel.ArmPose.CROSSBOW_CHARGE) return original;
        if (((CrossbowUserAccess) player).ascendant_arcana$getCrossbowUseId() == 0) return original;

        return HumanoidModel.ArmPose.CROSSBOW_HOLD;
    }
}