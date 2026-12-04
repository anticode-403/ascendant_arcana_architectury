package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {
    @Shadow
    public abstract Holder<MobEffect> getEffect();

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void hideJoltedParticles(CallbackInfoReturnable<Boolean> cir) {
        if (getEffect().is(AArcanaMobEffects.JOLTED.unwrapKey().orElseThrow()) || getEffect().is(AArcanaMobEffects.ECHOING_DAMAGE.unwrapKey().orElseThrow()) || getEffect().is(AArcanaMobEffects.HOBBLED.unwrapKey().orElseThrow())) {
            cir.setReturnValue(false);
        }
    }
}
