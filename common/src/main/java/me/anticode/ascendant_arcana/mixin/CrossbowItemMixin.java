package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.anticode.ascendant_arcana.api.CrossbowAccess;
import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.api.EnchantedRocket;
import me.anticode.ascendant_arcana.entity.BlazeboltEntity;
import me.anticode.ascendant_arcana.entity.LensingEntity;
import me.anticode.ascendant_arcana.entity.WindshearEntity;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = CrossbowItem.class, priority = 1500)
public class CrossbowItemMixin implements CrossbowAccess {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$preventChannelingUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        CrossbowUserAccess access = (CrossbowUserAccess) player;

        if (!player.isUsingItem()) {
            access.ascendant_arcana$endCrossbowUse();
            return;
        }

        if (access.ascendant_arcana$getCrossbowUseId() != 0) {
            cir.setReturnValue(InteractionResultHolder.consume(player.getItemInHand(hand)));
        }
    }

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;performShooting(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FFLnet/minecraft/world/entity/LivingEntity;)V"))
    private void ascendant_arcana$beginLensing(CrossbowItem instance, Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy, LivingEntity target, Operation<Void> original) {
        if (ascendant_arcana$willFireAmethyst(weapon)) {
            if (shooter.isUsingItem()) return;

            CrossbowUserAccess access = (CrossbowUserAccess) shooter;
            access.ascendant_arcana$beginCrossbowUse();
            shooter.startUsingItem(hand);

            if (!shooter.isUsingItem()) {
                access.ascendant_arcana$endCrossbowUse();
                return;
            }
            if (!level.isClientSide && !level.addFreshEntity(LensingEntity.beginCharge(shooter, level, weapon, velocity, inaccuracy))) {
                shooter.stopUsingItem();
            }
            return;
        }
        original.call(instance, level, shooter, hand, weapon, velocity, inaccuracy, target);
    }

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;isEmpty()Z"))
    private boolean ascendant_arcana$loadMultiple(ChargedProjectiles instance, Operation<Boolean> original,
            @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int max = AArcanaEnchantmentHelper.getCrossbowMaxArrows(stack);
        if (max > 0 && player.isSecondaryUseActive() && ascendant_arcana$getChargedProjectilesCount(stack) < max) return true;
        return original.call(instance);
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;isCharged(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean ascendant_arcana$allowTopUp(ItemStack stack, Operation<Boolean> original) {
        int max = AArcanaEnchantmentHelper.getCrossbowMaxArrows(stack);
        if (max > 0 && ascendant_arcana$getChargedProjectilesCount(stack) < max) return false;
        return original.call(stack);
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;tryLoadProjectiles(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean ascendant_arcana$appendProjectiles(LivingEntity shooter, ItemStack stack, Operation<Boolean> original) {
        List<ItemStack> existing = new ArrayList<>(
                stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems());
        if (!original.call(shooter, stack)) return false;
        if (!existing.isEmpty()) {
            existing.addAll(stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems());
            stack.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(existing));
        }
        return true;
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$releaseLensing(ItemStack stack, Level level, LivingEntity entity, int timeLeft, CallbackInfo ci) {
        if (((CrossbowUserAccess) entity).ascendant_arcana$getCrossbowUseId() != 0) {
            ci.cancel();
        }
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$getLensingUseDuration(ItemStack stack, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (((CrossbowUserAccess) entity).ascendant_arcana$getCrossbowUseId() != 0) {
            cir.setReturnValue(72000);
        }
    }

    @Inject(method = "onUseTick", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$preventChannelingLoad(Level level, LivingEntity entity, ItemStack stack, int count, CallbackInfo ci) {
        if (((CrossbowUserAccess) entity).ascendant_arcana$getCrossbowUseId() != 0) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "performShooting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;getItems()Ljava/util/List;"))
    private List<ItemStack> ascendant_arcana$repeatingFiresOne(ChargedProjectiles instance, Operation<List<ItemStack>> original,
            @Local(argsOnly = true) ItemStack weapon) {
        List<ItemStack> items = original.call(instance);
        if (items.size() <= 1) return items;
        if (AArcanaEnchantmentHelper.processEffect(weapon, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.MAX_PROJECTILE_COUNT.get()) > 0) {
            int projectilesPerShot = Mth.floor(AArcanaEnchantmentHelper.processEffect(weapon, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILES_PER_SHOT.get()));
            projectilesPerShot = Mth.clamp(projectilesPerShot, 0, items.size());
            if (projectilesPerShot == 0) return items;

            weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.copyOf(items.subList(projectilesPerShot, items.size()))));
            return List.copyOf(items.subList(0, projectilesPerShot));
        }
        return items;
    }

    @WrapOperation(method = "getShootingPower", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;contains(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean ascendant_arcana$onlyCheckNextProjectile(ChargedProjectiles instance, net.minecraft.world.item.Item item,
            Operation<Boolean> original) {
        if (instance.isEmpty()) return original.call(instance, item);
        return instance.getItems().get(0).is(item);
    }

    @Inject(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V", shift = At.Shift.AFTER))
    private void ascendant_arcana$prepareProjectile(LivingEntity livingEntity, Projectile projectile, int i, float f, float g, float h, LivingEntity livingEntity2, CallbackInfo ci) {
        if (projectile instanceof AbstractArrow arrow) {
            AArcanaEnchantmentHelper.applyPpeRelicsAndEnchantments(arrow, arrow.getWeaponItem());
        }
        RandomSource random = livingEntity.getRandom();

        float inaccuracy = AArcanaEnchantmentHelper.processEffect(livingEntity, AArcanaEnchantmentEffects.PROJECTILE_INACCURACY.get());
        if (projectile instanceof LensingEntity lensing) {
            lensing.setDriftInaccuracy((g / 2) + Math.max(0F, inaccuracy) * 2F);
        } else if (inaccuracy > 0) {
            float rand_pitch = random.nextFloat();
            float rand_yaw = random.nextFloat();
            float total = Math.abs(rand_pitch) + Math.abs(rand_yaw);
            float target = random.nextFloat() * inaccuracy * 2F;
            rand_pitch = (rand_pitch / total) * target;
            rand_yaw = (rand_yaw / total) * target;
            float pitch = livingEntity.getXRot() + (random.nextBoolean() ? rand_pitch : -rand_pitch);
            float yaw = livingEntity.getYRot() + (random.nextBoolean() ? rand_yaw : -rand_yaw);
            projectile.shootFromRotation(livingEntity, pitch, yaw, f, g + 2.2F, h);
        }

        if (AArcanaEnchantmentHelper.getEffect(livingEntity, AArcanaEnchantmentEffects.ROCKETRY.get()) != null && projectile instanceof FireworkRocketEntity rocket) {
            EnchantedRocket enchantedRocket = (EnchantedRocket) rocket;
            enchantedRocket.ascendant_arcana$setRocketryStatus(true);
            double damageMultiplier = RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, 1, enchantedRocket.ascendant_arcana$getWeaponItem());
            enchantedRocket.asecndant_arcana$setDamageMultiplier((float) damageMultiplier);
        }
    }

    @Inject(method = "createProjectile", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$createCustomProjectiles(Level level, LivingEntity livingEntity, ItemStack itemStack, ItemStack itemStack2, boolean bl, CallbackInfoReturnable<Projectile> cir) {
        if (!itemStack2.is(Items.BLAZE_ROD) && !itemStack2.is(Items.AMETHYST_SHARD) && !itemStack2.is(Items.BREEZE_ROD)) return;
        if (level.isClientSide) return;

        if (itemStack2.is(Items.BLAZE_ROD)) {
            cir.setReturnValue(new BlazeboltEntity(livingEntity, level, itemStack));
        }
        else if (itemStack2.is(Items.AMETHYST_SHARD)) {
            cir.setReturnValue(new LensingEntity(livingEntity, level, itemStack));
        } else if (itemStack2.is(Items.BREEZE_ROD)) {
            cir.setReturnValue(new WindshearEntity(livingEntity));
        }
    }

    @Inject(method = "createProjectile", at = @At("RETURN"))
    private void ascendant_arcana$setWeaponItem(Level level, LivingEntity livingEntity, ItemStack itemStack, ItemStack itemStack2, boolean bl, CallbackInfoReturnable<Projectile> cir) {
        if (cir.getReturnValue() instanceof EnchantedRocket enchantedRocket) {
            enchantedRocket.ascendant_arcana$setWeaponItem(itemStack);
        }
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;getPowerForTime(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)F"))
    private float ascendant_arcana$modifyGetPower(int useTicks, ItemStack stack, LivingEntity entity, Operation<Float> original) {
        float hasteMultiplier = 1 + (float) (RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, stack) / 2);
        float multiLoadMultiplier = CrossbowItem.isCharged(stack) ? 1.5F : 1F;
        return original.call(Mth.ceil(useTicks * hasteMultiplier * multiLoadMultiplier), stack, entity);
    }

    @ModifyReturnValue(method = "getChargeDuration", at = @At("RETURN"))
    private static int ascendant_arcana$modifyChargeDuration(int original, ItemStack stack, LivingEntity shooter) {
        float hasteMultiplier = 1 - ((float) RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, stack) / 2);
        float multiLoadMultiplier = CrossbowItem.isCharged(stack) ? 0.5F : 1F;
        return Math.max(1, Mth.ceil(original * hasteMultiplier * multiLoadMultiplier));
    }

    @Override
    public int ascendant_arcana$getChargedProjectilesCount(ItemStack itemStack) {
        return itemStack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems().size();
    }

    @Unique
    private static boolean ascendant_arcana$isAmethystLoaded(ItemStack stack) {
        ChargedProjectiles projectiles = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        return !projectiles.isEmpty() && projectiles.getItems().getFirst().is(Items.AMETHYST_SHARD);
    }

    @Unique
    private boolean ascendant_arcana$willFireAmethyst(ItemStack weapon) {
        ChargedProjectiles projectiles = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);

        if (!projectiles.contains(Items.AMETHYST_SHARD)) return false;

        List<ItemStack> items = projectiles.getItems();
        int count = items.size();

        if (AArcanaEnchantmentHelper.processEffect(weapon, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.MAX_PROJECTILE_COUNT.get()) > 0) {
            int projectilesPerShot = Mth.floor(AArcanaEnchantmentHelper.processEffect(weapon, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILES_PER_SHOT.get()));
            if (projectilesPerShot > 0) count = Math.min(count, projectilesPerShot);
        }

        for (int i = 0; i < count; i++) {
            if (items.get(i).is(Items.AMETHYST_SHARD)) return true;
        }

        return false;
    }

    @Unique
    private static boolean ascendant_arcana$consumeAmethyst(ItemStack stack) {
        List<ItemStack> projectiles = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems();

        if (projectiles.isEmpty() || !projectiles.getFirst().is(Items.AMETHYST_SHARD)) return false;

        stack.set(DataComponents.CHARGED_PROJECTILES,
                projectiles.size() == 1 ? ChargedProjectiles.EMPTY : ChargedProjectiles.of(projectiles.subList(1, projectiles.size())));
        return true;
    }
}
