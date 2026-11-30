package me.anticode.ascendant_arcana.client.mixin;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.ServerboundShieldBashPacket;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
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
        if (!player.isUsingItem()) return;
        boolean canShieldBash = AArcanaEnchantmentHelper.processEffect(player.getUseItem(), player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, AArcanaEnchantmentEffects.BASHING_DISTANCE.get()) > 0 || AArcanaEnchantmentHelper.processEffect(player.getUseItem(), player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, AArcanaEnchantmentEffects.BASHING_KNOCKBACK.get()) > 0;
        if (canShieldBash && !player.isFallFlying()) {
            while (options.keyAttack.consumeClick()) {
                NetworkManager.sendToServer(new ServerboundShieldBashPacket(true));
            }
        }
    }
}
