package me.anticode.ascendant_arcana.client.mixin;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.ServerboundAttackReplacementPacket;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Final
    public Options options;

    @Inject(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0, shift = At.Shift.AFTER))
    private void injectShieldBashAction(CallbackInfo ci) {
        assert player != null;
        while (options.keyAttack.consumeClick()) {
            if (!AArcanaEnchantmentHelper.getEffects(player, AArcanaEnchantmentEffects.REPLACE_ATTACK.get()).isEmpty()) {
                NetworkManager.sendToServer(new ServerboundAttackReplacementPacket());
            }
        }
    }
}
