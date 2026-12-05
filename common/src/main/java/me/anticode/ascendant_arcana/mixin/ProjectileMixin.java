package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Unique
    private final static ProjectileDeflection DEFLECT_SHIELD = (projectile, entity, damageSource) -> {
        if (entity != null) {
            Vec3 vec3 = entity.getLookAngle().normalize();
            projectile.setDeltaMovement(vec3.scale(projectile.getDeltaMovement().length()));
            projectile.hasImpulse = true;
        }
    };

    @Shadow
    @Nullable
    private Entity lastDeflectedBy;

    @Shadow
    public abstract boolean deflect(ProjectileDeflection projectileDeflection, @Nullable Entity entity, @Nullable Entity entity2, boolean bl);

    @Inject(method = "hitTargetOrDeflectSelf", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;deflection(Lnet/minecraft/world/entity/projectile/Projectile;)Lnet/minecraft/world/entity/projectile/ProjectileDeflection;"), cancellable = true)
    private void reflectIfBlocked(HitResult hitResult, CallbackInfoReturnable<ProjectileDeflection> cir, @Local Entity entity) {
        if (entity instanceof LivingEntity livingEntity && AArcanaEnchantmentHelper.getEffect(livingEntity, AArcanaEnchantmentEffects.DEFLECT.get()) != null) {
            Projectile projectile = (Projectile)(Object)this;
            LivingEntity owner = projectile.getOwner() instanceof LivingEntity ? (LivingEntity) projectile.getOwner() : livingEntity;
            if (livingEntity.isDamageSourceBlocked(projectile.damageSources().mobProjectile(projectile, owner))) {
                cir.setReturnValue(DEFLECT_SHIELD);
                ItemStack shield = livingEntity.getUseItem();
                if (entity != this.lastDeflectedBy && deflect(DEFLECT_SHIELD, entity, owner, true)) {
                    this.lastDeflectedBy = entity;
                }
                livingEntity.level().playSound(null, livingEntity.blockPosition(), SoundEvents.SHIELD_BLOCK, livingEntity.getSoundSource(), 1, 1);
                if (projectile instanceof AbstractHurtingProjectile) {
                    livingEntity.canDisableShield();
                    shield.hurtAndBreak(3, livingEntity, EquipmentSlot.MAINHAND);
                    livingEntity.stopUsingItem();
                    if (livingEntity instanceof Player player) {
                        player.getCooldowns().addCooldown(shield.getItem(), 40);
                    }
                } else {
                    shield.hurtAndBreak(1, livingEntity, EquipmentSlot.MAINHAND);
                }
            }
        }
    }
}
