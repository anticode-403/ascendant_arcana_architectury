package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements CrossbowUserAccess {
    @Shadow
    public abstract AttributeMap getAttributes();

    @Shadow
    public abstract boolean hurt(DamageSource source, float amount);

    @Shadow
    public abstract int getTicksUsingItem();

    @Shadow
    public abstract boolean addEffect(MobEffectInstance effect, @Nullable Entity source);

    @Shadow
    protected int useItemRemaining;

    @Shadow
    protected ItemStack useItem;

    @Shadow
    public abstract LivingEntity getLastAttacker();

    @Shadow
    public abstract float getMaxHealth();

    @Shadow
    public abstract float getHealth();

    @Shadow
    @Nullable
    public abstract MobEffectInstance getEffect(Holder<MobEffect> arg);

    @Shadow
    public abstract boolean removeEffect(Holder<MobEffect> arg);

    @Unique
    private int ascendant_arcana$crossbowUseId;

    @Unique
    private static final EntityDataAccessor<Integer> CROSSBOW_USE_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);

    @Unique
    private Map<TagKey<DamageType>, Integer> heartAttackers = new HashMap<>();

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void ascendant_arcana$defineCrossbowData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CROSSBOW_USE_ID, 0);
    }

    @Inject(method = "setLastHurtMob", at = @At("HEAD"))
    private void removeCrossCounterOnAttack(Entity entity, CallbackInfo ci) {
        if (getEffect(AArcanaMobEffects.CROSS_COUNTER) != null) {
            removeEffect(AArcanaMobEffects.CROSS_COUNTER);
        }
    }

    @Inject(method = "blockUsingShield", at = @At("HEAD"))
    private void addCrossCounterOnParry(LivingEntity attacker, CallbackInfo ci) {
        int duration = Mth.ceil(AArcanaEnchantmentHelper.processEffect((LivingEntity)(Object)this, AArcanaEnchantmentEffects.CROSS_COUNTER.get()));
        if (duration <= 0) return;
        int useTime = getTicksUsingItem();
        if (useTime <= 0) return;
        if (useTime > duration) return;
        MobEffectInstance crossCounter = new MobEffectInstance(AArcanaMobEffects.CROSS_COUNTER, duration * 3 - useTime, 0, false, false, true);
        addEffect(crossCounter, (LivingEntity)(Object)this);
    }

    @ModifyReturnValue(method = "getAttributeValue", at = @At("RETURN"))
    private double implementSurefootMovementResistance(double original, @Local(argsOnly = true) Holder<Attribute> attribute) {
        if (attribute != Attributes.MOVEMENT_SPEED) return original;
        LivingEntity livingEntity = (LivingEntity)(Object)this;
        float resistance = AArcanaEnchantmentHelper.processEffect(livingEntity, AArcanaEnchantmentEffects.MOVEMENT_PENALTY_RESISTANCE.get());
        if (resistance <= 0) return original;
        double baseValue = livingEntity.getAttributeBaseValue(attribute);
        if (original >= baseValue) return original;
        return baseValue - ((baseValue - original) * (1 - resistance));
    }

    @ModifyReturnValue(method = "getJumpPower(F)F", at = @At("RETURN"))
    private float modifyJumpVelocity(float original) {
        MobEffectInstance hobbled = getEffect(AArcanaMobEffects.getHolder(((LivingEntity)(Object)this).registryAccess(), AArcanaMobEffects.HOBBLED));
        if (hobbled != null) {
            return original * (1F - (0.1F * hobbled.getAmplifier()));
        }
        return original;
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean bypassCooldownSameAttacker(DamageSource instance, TagKey<DamageType> tag, Operation<Boolean> original) {
        if (tag.equals(DamageTypeTags.BYPASSES_COOLDOWN)) return original.call(instance, tag) || (instance.is(AArcanaTags.DamageTypes.BYPASSES_HIT_IMMUNITY) && Objects.equals(instance.getEntity(), getLastAttacker()));
        else return original.call(instance, tag);
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void doNotKnockbackNoImpacts(LivingEntity instance, double d, double e, double f, Operation<Void> original, @Local(argsOnly = true) DamageSource damageSource) {
        if (!damageSource.is(DamageTypeTags.NO_IMPACT)) {
            original.call(instance, d, e, f);
        }
    }

    @Inject(method = "getUseItemRemainingTicks", at = @At("HEAD"), cancellable = true)
    private void getItemUseTimeLeft(CallbackInfoReturnable<Integer> info) {
        var value  = useItemRemaining;
        var entity = (LivingEntity)(Object)this;
        if (entity.isUsingItem())  {
            var useAction = useItem.getUseAnimation();
            if (useAction == UseAnim.BOW || useAction == UseAnim.CROSSBOW || useAction == UseAnim.SPEAR) {
                var progress = useItem.getUseDuration(entity) - value;
                var haste = entity.getAttributeValue(AArcanaAttributes.DRAW_SPEED);
                haste += RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, useItem) / 2;
                var newProgress = (int) (progress * haste);
                info.setReturnValue(useItem.getUseDuration(entity) - newProgress);
            }
        }
    }

    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private MobEffectInstance injectMobEffectModifiers(MobEffectInstance effect) {
        MobEffectInstance newInstance = new MobEffectInstance(effect);
        if (AArcanaEnchantmentHelper.getEffect((LivingEntity) (Object)this, AArcanaEnchantmentEffects.ALCHEMISTS_HEART.get()) != null
                && newInstance.getEffect().value().isBeneficial()) {
            newInstance = new MobEffectInstance(newInstance.getEffect(), newInstance.getDuration(), newInstance.getAmplifier() + 1, newInstance.isAmbient(), newInstance.isVisible());
        }
        return newInstance;
    }

    @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("TAIL"))
    private float injectDamageModifiers(float damage, @Local(argsOnly = true) DamageSource source) {
        LivingEntity livingEntity = (LivingEntity)(Object)this;
        if (heartAttackers == null) {
            heartAttackers = new HashMap<>();
        }
        if (source.getEntity() != null && source.getEntity() instanceof LivingEntity attacker) {
            if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.NETHER_HEART.get()) != null)
                heartAttackers.put(DamageTypeTags.IS_FIRE, 0);
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.COLDHEART.get()) != null)
                heartAttackers.put(DamageTypeTags.IS_FREEZING, 0);
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.STORM_HEART.get()) != null)
                heartAttackers.put(DamageTypeTags.IS_LIGHTNING, 0);
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.TURTLE_HEART.get()) != null)
                damage *= 0.75F;
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.WITCH_HEART.get()) != null
                    && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)))
                damage *= 1.2F;
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.BLADEHEART.get()) != null
                    && (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.PLAYER_ATTACK)))
                damage *= 1.2F;
            if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.PINCUSHION.get()) != null) {
                damage *= 0.9F + (0.1F * livingEntity.getArrowCount());
            }
            else if (AArcanaEnchantmentHelper.getEffect(attacker, AArcanaEnchantmentEffects.STOPPING_POWER.get()) != null && getHealth() / getMaxHealth() <= 0.3) {
                damage *= (1 + AArcanaEnchantmentHelper.processEffect(attacker, AArcanaEnchantmentEffects.STOPPING_POWER.get()));
            }
        }

        if (source.is(DamageTypeTags.BYPASSES_EFFECTS) || damage >= 1.1342745E38F) return damage;

        double damage_taken = getAttributes().getValue(AArcanaAttributes.DAMAGE_TAKEN);
        damage *= (float) damage_taken;

        if (source.is(DamageTypeTags.IS_FIRE)) {
            if (heartAttackers.containsKey(DamageTypeTags.IS_FIRE)) {
                damage *= 2;
            }
        }
        if (source.is(DamageTypeTags.IS_LIGHTNING) && heartAttackers.containsKey(DamageTypeTags.IS_LIGHTNING))
            damage *= 2;
        if (source.is(DamageTypeTags.IS_FREEZING) && heartAttackers.containsKey(DamageTypeTags.IS_FREEZING))
            damage *= 2;
        if (AArcanaEnchantmentHelper.getEffect(livingEntity, AArcanaEnchantmentEffects.SURROUNDED.get()) != null) {
            if (livingEntity.level().getEntities(livingEntity, AABB.unitCubeFromLowerCorner(livingEntity.position().subtract(0.5, 0.5, 0.5)).inflate(5), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(EntitySelector.NO_CREATIVE_OR_SPECTATOR).and((entity) -> {
                if (entity instanceof OwnableEntity ownableEntity) {
                    return ownableEntity.getOwner() != livingEntity;
                }
                return true;
            })).size() >= 3) {
                damage *= 0.7F;
            }
        }
        return damage;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tick(CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity)(Object)this;
        if(!livingEntity.level().isClientSide()) {
            if (heartAttackers != null) {
                for (TagKey<DamageType> damageType : heartAttackers.keySet()) {
                    if (heartAttackers.get(damageType) > 300) heartAttackers.remove(damageType);
                    else heartAttackers.put(damageType, heartAttackers.get(damageType) + 1);
                }
            } else {
                heartAttackers = new HashMap<>();
            }
        }
    }

    @ModifyConstant(method = "isBlocking", constant = @Constant(intValue = 5))
    private int noShieldDelay(int value) {
        return 0;
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void ascendant_arcana$endCrossbowChannel(CallbackInfo ci) {
        if (ascendant_arcana$getCrossbowUseId() != 0 && (Object) this instanceof ServerPlayer player) {
            ItemStack stack = player.getUseItem();

            if (!stack.isEmpty()) {
                player.getCooldowns().addCooldown(stack.getItem(), 60);
            }
        }

        ascendant_arcana$endCrossbowUse();
    }

    @Override
    public int ascendant_arcana$getCrossbowUseId() {
        return ((LivingEntity) (Object) this).getEntityData().get(CROSSBOW_USE_ID);
    }

    @Override
    public void ascendant_arcana$beginCrossbowUse() {
        if (++ascendant_arcana$crossbowUseId == 0) ++ascendant_arcana$crossbowUseId;
        ((LivingEntity) (Object) this).getEntityData().set(CROSSBOW_USE_ID, ascendant_arcana$crossbowUseId);
    }

    @Override
    public void ascendant_arcana$endCrossbowUse() {
        ((LivingEntity) (Object) this).getEntityData().set(CROSSBOW_USE_ID, 0);
    }
}
