package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Tier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Tier.class)
public interface TierMixin {
    @ModifyExpressionValue(method = "createToolProperties", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Tier;getSpeed()F"))
    default float getSpeed(float original) {
        AscendantArcana.initializeConfigIfNull();
        if (original < 6) return Mth.floor(original * Math.max(1 + ((AscendantArcana.config.mining_speed_multiplier - 1)*0.6F), 1F));
        else return Mth.floor(original * Math.max(1F, AscendantArcana.config.mining_speed_multiplier));
    }
}
