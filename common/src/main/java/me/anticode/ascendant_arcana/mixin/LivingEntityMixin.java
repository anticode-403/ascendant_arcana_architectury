package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.Pair;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.enchantment.conditional.ReplaceUseActionConditionalEffect;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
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
    @Nullable
    public abstract MobEffectInstance getEffect(Holder<MobEffect> arg);

    @Shadow
    public abstract boolean removeEffect(Holder<MobEffect> arg);

    @Unique
    private int ascendant_arcana$crossbowUseId;

    @Unique
    private static final EntityDataAccessor<Integer> CROSSBOW_USE_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);

    @Unique
    private ReplaceUseActionConditionalEffect<EnchantmentEntityEffect> ascendant_arcana$replacementUse;

    @Unique
    private ItemStack ascendant_arcana$replacementUseStack = ItemStack.EMPTY;

    @Unique
    private InteractionHand ascendant_arcana$replacementUseHand;


    @Inject(method = "startUsingItem", at = @At("RETURN"))
    private void startReplacementUse(InteractionHand hand, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity)(Object)this;

        if (entity.level().isClientSide() || !entity.isUsingItem() || entity.getUsedItemHand() != hand || ascendant_arcana$replacementUse != null) return;

        ItemStack stack = entity.getUseItem();

        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        ascendant_arcana$replacementUse = enchant.left();
        ascendant_arcana$replacementUseStack = stack;
        ascendant_arcana$replacementUseHand = hand;
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void stopReplacementUse(CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity)(Object)this;

        if (ascendant_arcana$replacementUse == null) return;
        ItemStack stack = ascendant_arcana$replacementUseStack;

        ascendant_arcana$replacementUse = null;
        ascendant_arcana$replacementUseStack = ItemStack.EMPTY;
        ascendant_arcana$replacementUseHand = null;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        if (!livingEntity.level().isClientSide()) {
            for (EnchantmentEntityEffect effect : enchant.left().stopUsing()) {
                effect.apply((ServerLevel) livingEntity.level(), enchant.right(), new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, livingEntity), livingEntity, livingEntity.position());
            }
        }
    }

    @Inject(method = "updateUsingItem", at = @At("HEAD"), cancellable = true)
    private void validateReplacementUse(ItemStack stack, CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity)(Object)this;

        if (ascendant_arcana$replacementUse == null) return;

        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        if (!ascendant_arcana$replacementUse.equals(enchant.left())) {
            ci.cancel();
            livingEntity.stopUsingItem();
        }
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void ascendant_arcana$defineCrossbowData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CROSSBOW_USE_ID, 0);
    }

    @Inject(method = "setLastHurtMob", at = @At("HEAD"))
    private void removeCrossCounterOnAttack(Entity entity, CallbackInfo ci) {
        if (getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.CROSS_COUNTER)) != null) {
            removeEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.CROSS_COUNTER));
        }
    }

    @Inject(method = "blockUsingShield", at = @At("HEAD"))
    private void addCrossCounterOnParry(LivingEntity attacker, CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity)(Object)this;
        if (livingEntity.level().isClientSide()) return;
        ServerLevel serverLevel = (ServerLevel)livingEntity.level();
        int useTime = getTicksUsingItem();
        if (useTime <= 0) return;
        AArcanaEnchantmentHelper.processEffectType(livingEntity, AArcanaEnchantmentEffects.DAMAGE_BLOCKED.get(), (conditional, enchantLevel, itemStack, slot) -> {
            int window = Mth.ceil(conditional.blockWindow().calculate(enchantLevel));
            if (window <= 0 || window >= useTime) {
                LivingEntity target = switch (conditional.target()) {
                    case VICTIM -> livingEntity;
                    case ATTACKER, DAMAGING_ENTITY -> attacker;
                };
                for (EnchantmentEntityEffect effect : conditional.effects()) {
                    effect.apply(serverLevel, enchantLevel, new EnchantedItemInUse(itemStack, slot, livingEntity), target, target.position());
                }
            }
        });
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
        MobEffectInstance hobbled = getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.HOBBLED));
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

    @ModifyConstant(method = "isBlocking", constant = @Constant(intValue = 5))
    private int noShieldDelay(int value) {
        return 0;
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void ascendant_arcana$endCrossbowChannel(CallbackInfo ci) {
        if (ascendant_arcana$getCrossbowUseId() != 0 && (Object) this instanceof ServerPlayer player) {
            ItemStack stack = player.getUseItem();

            if (!stack.isEmpty()) {
                player.getCooldowns().addCooldown(stack.getItem(), 20);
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
