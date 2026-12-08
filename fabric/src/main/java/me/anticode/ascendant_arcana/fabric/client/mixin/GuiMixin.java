package me.anticode.ascendant_arcana.fabric.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Gui.class)
public class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapOperation(method = "renderHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderHeart(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Gui$HeartType;IIZZZ)V"))
    private void moveHealthBarDown(Gui instance, GuiGraphics context, Gui.HeartType type, int x, int y, boolean v, boolean blinking, boolean halfHeart, Operation<Void> original) {
        if (!AscendantArcana.config.disable_xp || !AscendantArcana.clientConfig.hide_xp_bar || (minecraft.player != null && minecraft.player.jumpableVehicle() != null)) {
            original.call(instance, context, type, x, y, v, blinking, halfHeart);
            return;
        }

        original.call(instance, context, type, x, y + 6, v, blinking, halfHeart);
    }

    @ModifyArg(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"), index = 2)
    private int moveAirBarDown(int i) {
        if (!AscendantArcana.config.disable_xp || !AscendantArcana.clientConfig.hide_xp_bar || (minecraft.player != null && minecraft.player.jumpableVehicle() != null)) return i;
        return i + 6;
    }

    @ModifyArg(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderArmor(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIII)V"), index = 2)
    private int moveArmorBarDown(int i) {
        if (!AscendantArcana.config.disable_xp || !AscendantArcana.clientConfig.hide_xp_bar || (minecraft.player != null && minecraft.player.jumpableVehicle() != null)) return i;
        return i + 6;
    }

    @ModifyArg(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderFood(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;II)V"), index = 2)
    private int moveFoodBarDown(int i) {
        if (!AscendantArcana.config.disable_xp || !AscendantArcana.clientConfig.hide_xp_bar || (minecraft.player != null && minecraft.player.jumpableVehicle() != null)) return i;
        return i + 6;
    }
}
