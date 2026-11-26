package me.anticode.ascendant_arcana.effect;


import me.anticode.ascendant_arcana.init.AArcanaDamage;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class EchoingDamageEffect extends MobEffect {
    public EchoingDamageEffect() {
        super(MobEffectCategory.HARMFUL, 0x07522f);
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        return livingEntity.hurt(AArcanaDamage.source(livingEntity.level(), AArcanaDamage.ECHOING), 1 + amplifier);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int k = 20 >> amplifier;
        if (k > 0) {
            return duration % k == 0;
        } else {
            return true;
        }
    }
}
