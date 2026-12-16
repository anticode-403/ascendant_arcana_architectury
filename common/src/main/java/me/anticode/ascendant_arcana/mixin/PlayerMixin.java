package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.architectury.networking.NetworkManager;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.api.AArcanaPlayer;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.init.AArcanaMobEffects;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.networking.ClientboundShieldBashPacket;
import me.anticode.ascendant_arcana.networking.ServerboundWhirlwindSync;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity implements AArcanaPlayer {
    @Shadow
    public abstract float getCurrentItemAttackStrengthDelay();

    @Unique
    private int ascendant_arcana$shieldBashTicks = 0;

    @Unique
    private float ascendant_arcana$shieldBashKnockback = 0;

    @Unique
    private float ascendant_arcana$shieldBashDistance = 0;

    @Unique
    private boolean ascendant_arcana$shieldBashing = false;

    @Unique
    private Vec3 ascendant_arcana$shieldBashDirection = Vec3.ZERO;

    @Unique
    private boolean ascendant_arcana$isWhirlwindCharging = false;

    @Unique
    private float ascendant_arcana$whirlwindCharge = 0;

    @Unique
    private boolean ascendant_arcana$isWhirlwinding = false;

    @Unique
    private int ascendant_arcana$whirlwindDuration = 0;

    @Unique
    private int ascendant_arcana$whirlwindCooldown = 0;

    @Unique
    private float ascendant_arcana$launchingCharge = 0;

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @ModifyReturnValue(method = "getXpNeededForNextLevel", at = @At("RETURN"))
    private int xp(int original) {
        if (AscendantArcana.config.xp_per_level <= 0) return original;
        return AscendantArcana.config.xp_per_level;
    }

    @ModifyReturnValue(method = "getAttackStrengthScale", at = @At("RETURN"))
    private float modifyAttackCooldownProgress(float original) {
        ItemStack mainStack = getMainHandItem();
        if (mainStack.getItem() instanceof TieredItem && mainStack.has(AArcanaDataComponents.RELICS.get())) {
            if (RelicHelper.containsAnyOfType(RelicTypes.HASTE, mainStack)) {
                float hasteMultiplier = 1 + ((float) RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, mainStack) / 2);
                if (original * hasteMultiplier > 1) return 1;
                return original * hasteMultiplier;
            }
        }
        return original;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAttackStrengthScale(F)F"))
    private void giveMeganeuraEffect(Entity entity, CallbackInfo ci) {
        Player player = (Player)(Object)this;
        if (player.level().isClientSide()) return;
        if (!(entity instanceof LivingEntity)) return;
        ServerLevel serverLevel = (ServerLevel) player.level();
        ItemStack stack = player.getWeaponItem();
        ItemEnchantments enchantments = stack.getEnchantments();
        DamageSource damageSource = player.damageSources().playerAttack(player);
        float perfectWindow = 1.05F;
        float attackStrength = ((float)attackStrengthTicker + 0.5F) / getCurrentItemAttackStrengthDelay();
        if (attackStrength < perfectWindow && attackStrength > 0.9F) {
            if (!enchantments.isEmpty()) {
                for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                    Enchantment enchantment = entry.getKey().value();
                    int enchantmentLevel = entry.getIntValue();
                    for(TargetedConditionalEffect<EnchantmentEntityEffect> conditionalEffect : enchantment.getEffects(AArcanaEnchantmentEffects.PERFECT_HIT.get())) {
                        Enchantment.doPostAttack(conditionalEffect, serverLevel, enchantmentLevel, new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, player), entity, damageSource);
                    }
                }
            }
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;tick()V"))
    private void shieldBash(CallbackInfo ci) {
        Player player = (Player)(Object)this;
        if (ascendant_arcana$shieldBashing && !player.level().isClientSide()) {
            if (ascendant_arcana$shieldBashDistance <= 0) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundShieldBashPacket(player.getUUID(), false));
                    ascendant_arcana$stopShieldBash();
                }
            } else {
                AABB shieldbashBox = player.getBoundingBox().move(ascendant_arcana$shieldBashDirection.scale(player.getBoundingBox().getXsize())).inflate(0.75);
                int stepLength = ascendant_arcana$shieldBashTicks >= 3 ? 2 : 1;
                for (int i = 0; i < stepLength; i++) {
                    boolean doBreak = false;
                    for (Entity entity : player.level().getEntities(player, shieldbashBox.move(ascendant_arcana$shieldBashDirection.scale(i)))) {
                        if (entity == player) continue;
                        if (entity instanceof LivingEntity livingEntity) {
                            livingEntity.hurt(player.damageSources().playerAttack(player), 4);
                            livingEntity.knockback(0.8 * ascendant_arcana$shieldBashKnockback, -ascendant_arcana$shieldBashDirection.x, -ascendant_arcana$shieldBashDirection.z);
                        }
                        if (player.level() instanceof ServerLevel serverLevel) {
                            NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundShieldBashPacket(player.getUUID(), false));
                            ascendant_arcana$stopShieldBash();
                        }
                        doBreak = true;
                        player.getUseItem().hurtAndBreak(2, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                    }
                    if (doBreak) {
                        player.level().playSound(null, player.position().x, player.position().y, player.position().z, AArcanaSoundEvents.SHIELD_BASH_HIT.get(), SoundSource.PLAYERS, 1f, 1f);
                        break;
                    }
                }
                Vec3 movement = ascendant_arcana$shieldBashDirection.scale(stepLength);
                player.setDeltaMovement(movement.x, player.getDeltaMovement().y, movement.z);

                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
                ascendant_arcana$shieldBashTicks--;
                if (ascendant_arcana$shieldBashTicks == 0) {
                    if (player.level() instanceof ServerLevel serverLevel) {
                        NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundShieldBashPacket(player.getUUID(), false));
                        ascendant_arcana$stopShieldBash();
                    }
                }
            }
        }
        if (hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.PREPARED)) && (!isUsingItem() || AArcanaEnchantmentHelper.getItemEffect(player.getUseItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PREPARED_SHOT.get()) == null)) {
            removeEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.PREPARED));
        }
        if (player.isCrouching() && player.onGround() && !player.isFallFlying() && !player.isSwimming() && AArcanaEnchantmentHelper.processEffect(player, AArcanaEnchantmentEffects.LAUNCHING_CHARGE.get()) > 0) {
            if (ascendant_arcana$launchingCharge - Mth.floor(ascendant_arcana$launchingCharge) + AArcanaEnchantmentHelper.processEffect(player, AArcanaEnchantmentEffects.LAUNCHING_CHARGE.get()) >= 1) {
                player.playSound(AArcanaSoundEvents.TICK.get(), 1F, 0.35F + (ascendant_arcana$launchingCharge * 0.66F));
            }
            ascendant_arcana$launchingCharge += AArcanaEnchantmentHelper.processEffect(player, AArcanaEnchantmentEffects.LAUNCHING_CHARGE.get());
            if (ascendant_arcana$launchingCharge >= 3) ascendant_arcana$launchingCharge = 3;
        } else if (ascendant_arcana$launchingCharge != 0) ascendant_arcana$launchingCharge = 0;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;crit(Lnet/minecraft/world/entity/Entity;)V"))
    private void applyJoltedEffectOnCrit(Entity entity, CallbackInfo ci) {
        if (entity instanceof LivingEntity livingEntity) {
            if (livingEntity.hasEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.JOLTED))) {
                AArcanaEnchantmentHelper.joltTargets(livingEntity, this, livingEntity.getEffect(AArcanaMobEffects.getHolder(AArcanaMobEffects.JOLTED)).getAmplifier() + 2);
            }
            if (!level().isClientSide()) {
                AArcanaEnchantmentHelper.processEffectType(this, AArcanaEnchantmentEffects.CRITICAL_HIT.get(), (conditional, enchantmentLevel, itemStack, slot) -> {
                    Enchantment.doPostAttack(conditional, (ServerLevel) level(), enchantmentLevel, new EnchantedItemInUse(getMainHandItem(), EquipmentSlot.MAINHAND, this), livingEntity, damageSources().playerAttack((Player)(Object)this));
                });
            }
        }
    }

    @Inject(method = "jumpFromGround", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;jumpFromGround()V", shift = At.Shift.AFTER))
    private void applyLaunchingJumpBoost(CallbackInfo ci) {
        double multiplier = 1 + (Mth.floor(ascendant_arcana$launchingCharge) * 0.5);
        if (multiplier > 1) {
            Player player = (Player)(Object)this;
            player.setDeltaMovement(player.getDeltaMovement().x, player.getDeltaMovement().y * multiplier, player.getDeltaMovement().z);
        }
    }

    @Inject(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;travel(Lnet/minecraft/world/phys/Vec3;)V", shift = At.Shift.AFTER))
    private void whirlwindInject(Vec3 vec3, CallbackInfo ci) {
        Player player = (Player)(Object)this;
        if (ascendant_arcana$whirlwindCooldown > 0) ascendant_arcana$whirlwindCooldown--;
        if (ascendant_arcana$isWhirlwinding) {
            ascendant_arcana$whirlwindDuration--;
            if (ascendant_arcana$whirlwindDuration <= 0) {
                ascendant_arcana$isWhirlwinding = false;
                NetworkManager.sendToServer(new ServerboundWhirlwindSync(false, false));
            }
            player.setDeltaMovement(player.getDeltaMovement().add(player.getLookAngle().scale(-0.3)));
        }
        if (!player.isFallFlying() || !player.isCrouching() || AArcanaEnchantmentHelper.getEffect(player, AArcanaEnchantmentEffects.WHIRLWIND.get()) == null) {
            if (player.isFallFlying() && ascendant_arcana$isWhirlwindCharging && AArcanaEnchantmentHelper.getEffect(player, AArcanaEnchantmentEffects.WHIRLWIND.get()) != null) {
                ascendant_arcana$isWhirlwindCharging = false;
                ascendant_arcana$isWhirlwinding = true;
                ascendant_arcana$whirlwindDuration = Mth.floor(ascendant_arcana$whirlwindCharge) * 4;
                ascendant_arcana$whirlwindCooldown = ascendant_arcana$whirlwindDuration + 300;
                player.setDeltaMovement(player.getLookAngle().scale(Mth.floor(ascendant_arcana$whirlwindCharge) * 2));
                NetworkManager.sendToServer(new ServerboundWhirlwindSync(false, true));
            }
            ascendant_arcana$whirlwindCharge = 0;
            return;
        }
        if (ascendant_arcana$whirlwindCooldown > 0) return;
        ascendant_arcana$isWhirlwinding = false;
        ascendant_arcana$whirlwindDuration = 0;
        Vec3 oldMovement = player.getDeltaMovement();
        player.setDeltaMovement(oldMovement.x * 0.9, oldMovement.y * 0.5, oldMovement.z * 0.9);
        if (!ascendant_arcana$isWhirlwindCharging) {
            ascendant_arcana$isWhirlwindCharging = true;
            NetworkManager.sendToServer(new ServerboundWhirlwindSync(true, false));
        }
        if (ascendant_arcana$whirlwindCharge - Mth.floor(ascendant_arcana$whirlwindCharge) + 0.05F >= 1) {
            player.playSound(AArcanaSoundEvents.TICK.get(), 1F, 0.35F + (ascendant_arcana$whirlwindCharge * 0.66F));
        }
        ascendant_arcana$whirlwindCharge += 0.05F;
        if (ascendant_arcana$whirlwindCharge >= 3) ascendant_arcana$whirlwindCharge = 3;

    }

    @Override
    public void ascendant_arcana$startShieldBash(float distance, float knockback) {
        if (ascendant_arcana$shieldBashing) return;
        Player player = (Player)(Object)this;
        ascendant_arcana$shieldBashing = true;
        if (!(player.getUseItem().getItem() instanceof ShieldItem)) {
            ascendant_arcana$shieldBashing = false;
            return;
        }
        ascendant_arcana$shieldBashTicks = 1 + (distance < 3 ? Mth.floor(distance) * 2 : 5);
        ascendant_arcana$shieldBashDirection = player.getLookAngle().with(Direction.Axis.Y, 0).normalize();
        ascendant_arcana$shieldBashKnockback = knockback;
        ascendant_arcana$shieldBashDistance = distance;
        if (!player.level().isClientSide()) {
            player.level().playSound(null, player, AArcanaSoundEvents.SHIELD_BASH_START.get(), SoundSource.PLAYERS, 1f, 2f);
            player.getUseItem().hurtAndBreak(3, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
    }

    @Override
    public void ascendant_arcana$startShieldBash() {
        // This should never be called by the server
        if (ascendant_arcana$shieldBashing) return;
        ascendant_arcana$shieldBashing = true;
    }

    @Override
    public void ascendant_arcana$stopShieldBash() {
        if (!ascendant_arcana$shieldBashing) return;
        Player player = (Player)(Object)this;
        ascendant_arcana$shieldBashing = false;
        if (!player.level().isClientSide()) {
            player.getCooldowns().addCooldown(Items.SHIELD, 400);
            player.stopUsingItem();
            if (ascendant_arcana$shieldBashTicks != 0) {
                player.move(MoverType.SELF, ascendant_arcana$shieldBashDirection);
            }
            ascendant_arcana$shieldBashTicks = 0;
            ascendant_arcana$shieldBashDirection = Vec3.ZERO;
            player.setDeltaMovement(player.getDeltaMovement().multiply(0, 1, 0));
        }
    }

    @Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
    private void infinityProjectile(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (!cir.getReturnValue().isEmpty() || !(weapon.getItem() instanceof ProjectileWeaponItem)) return;
        if (!EnchantmentHelper.has(weapon, EnchantmentEffectComponents.AMMO_USE)) return;

        Player player = (Player) (Object) this;
        ItemStack projectile = new ItemStack(Items.ARROW);

        if (player.level() instanceof ServerLevel level && EnchantmentHelper.processAmmoUse(level, weapon, projectile, 1) > 0) return;

        projectile.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        cir.setReturnValue(projectile);
    }

    @Override
    public void ascendant_arcana$setWhirlwindCharge(boolean status) {
        ascendant_arcana$isWhirlwindCharging = status;
    }

    @Override
    public boolean ascendant_arcana$isWhirlwindCharging() {
        return ascendant_arcana$isWhirlwindCharging;
    }

    @Override
    public int ascendant_arcana$getWhirlwindCharge() {
        return Mth.floor(ascendant_arcana$whirlwindCharge);
    }

    @Override
    public void ascendant_arcana$setWhirlwinding(boolean status) {
        ascendant_arcana$isWhirlwinding = status;
    }

    @Override
    public boolean ascendant_arcana$isWhirlwinding() {
        return ascendant_arcana$isWhirlwinding;
    }

    @Override
    public float ascendant_arcana$getWhirlwindCooldown() {
        return Math.min(1F, ((float)ascendant_arcana$whirlwindCooldown / 300F));
    }

    @Override
    public int ascendant_arcana$getLaunchingCharge() {
        return Mth.floor(ascendant_arcana$launchingCharge);
    }

    @Override
    public boolean ascendant_arcana$isLaunching() {
        return ascendant_arcana$launchingCharge != 0;
    }

    @Override
    public boolean ascendant_arcana$getShieldBashStatus() {
        return ascendant_arcana$shieldBashing;
    }

    @Override
    public int ascendant_arcana$getShieldBashTicks() {
        return ascendant_arcana$shieldBashTicks;
    }

    @Override
    public Vec3 ascendant_arcana$getShieldBashDirection() {
        return ascendant_arcana$shieldBashDirection;
    }
}
