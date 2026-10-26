package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.api.PotionArrow;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Set;

@Mixin(Arrow.class)
public abstract class ArrowAccessor implements PotionArrow {
    @Shadow
    protected abstract PotionContents getPotionContents();

    public PotionContents ascendant_arcana$getPotion() {
        return getPotionContents();
    }
}
