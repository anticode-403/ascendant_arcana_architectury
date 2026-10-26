package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.api.CrossbowAccess;
import me.anticode.ascendant_arcana.api.EnchantedRocket;
import me.anticode.ascendant_arcana.entity.BlazeboltEntity;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.ItemHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.networking.AddParticlesPacket;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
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
    @WrapOperation(
            method = "use",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;isEmpty()Z")
    )
    private boolean ascendant_arcana$loadMultiple(ChargedProjectiles instance, Operation<Boolean> original,
            @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int max = ItemHelper.getCrossbowMaxArrows(stack);
        if (max > 0 && player.isSecondaryUseActive() && ascendant_arcana$count(stack) < max) return true;
        return original.call(instance);
    }

    @WrapOperation(
            method = "releaseUsing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;isCharged(Lnet/minecraft/world/item/ItemStack;)Z")
    )
    private boolean ascendant_arcana$allowTopUp(ItemStack stack, Operation<Boolean> original) {
        int max = ItemHelper.getCrossbowMaxArrows(stack);
        if (max > 0 && ascendant_arcana$count(stack) < max) return false;
        return original.call(stack);
    }

    @WrapOperation(
            method = "releaseUsing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;tryLoadProjectiles(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z")
    )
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

    @WrapOperation(
            method = "performShooting",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;getItems()Ljava/util/List;")
    )
    private List<ItemStack> ascendant_arcana$repeatingFiresOne(ChargedProjectiles instance, Operation<List<ItemStack>> original,
            @Local(argsOnly = true) ItemStack weapon) {
        List<ItemStack> items = original.call(instance);
        if (items.size() <= 1) return items;
        if (AArcanaEnchantmentHelper.processEffect(weapon, AArcanaEnchantmentEffects.MAX_PROJECTILE_COUNT.get()) > 0) return items;

        weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.copyOf(items.subList(1, items.size()))));
        return List.of(items.get(0));
    }

    @WrapOperation(
            method = "getShootingPower",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/ChargedProjectiles;contains(Lnet/minecraft/world/item/Item;)Z")
    )
    private static boolean ascendant_arcana$onlyCheckNextProjectile(ChargedProjectiles instance, net.minecraft.world.item.Item item,
            Operation<Boolean> original) {
        if (instance.isEmpty()) return original.call(instance, item);
        return instance.getItems().get(0).is(item);
    }

    @Inject(method = "createProjectile", at = @At("RETURN"))
    private void ascendant_arcana$prepareProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo,
            boolean isCrit, CallbackInfoReturnable<Projectile> cir) {
        Projectile projectile = cir.getReturnValue();
        if (ammo.is(Items.BLAZE_ROD)) {
            projectile.addTag(ItemHelper.BLAZEBOLT_AMMO_TAG);
        } else if (ammo.is(Items.AMETHYST_SHARD)) {
            projectile.addTag(ItemHelper.SHATTERSHOT_AMMO_TAG);
        } else if (projectile instanceof AbstractArrow arrow) {
            ItemHelper.applyPpeRelicsAndEnchantments(arrow, weapon);
        }
    }

    @Inject(method = "shootProjectile", at = @At("HEAD"), cancellable = true)
    private void ascendant_arcana$alternateAmmo(LivingEntity shooter, Projectile projectile, int index, float velocity,
            float inaccuracy, float angle, @Nullable LivingEntity target, CallbackInfo ci) {
        boolean blaze = projectile.getTags().contains(ItemHelper.BLAZEBOLT_AMMO_TAG);
        boolean shatter = projectile.getTags().contains(ItemHelper.SHATTERSHOT_AMMO_TAG);
        if (!blaze && !shatter) return;

        ci.cancel();
        if (shooter.level().isClientSide) return;

        ItemStack weapon = ItemHelper.getHeldCrossbow(shooter);
        float soundPitch = ascendant_arcana$shotPitch(shooter.getRandom(), index);
        float damageMultiplier = (float) RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, 1, ItemHelper.getCustomTag(weapon));

        if (blaze) ascendant_arcana$fireBlazebolt(shooter, weapon, angle, soundPitch, damageMultiplier);
        else ascendant_arcana$fireShattershot(shooter, soundPitch, damageMultiplier);
    }

    @Inject(
            method = "shootProjectile",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V", shift = At.Shift.AFTER)
    )
    private void ascendant_arcana$applyEnchantments(LivingEntity shooter, Projectile projectile, int index, float velocity,
            float inaccuracy, float angle, @Nullable LivingEntity target, CallbackInfo ci) {
        RandomSource random = shooter.getRandom();

        float spread = AArcanaEnchantmentHelper.processEffect(shooter, AArcanaEnchantmentEffects.PROJECTILE_INACCURACY.get());
        if (spread > 0) {
            float pitchOffset = random.nextFloat() * spread * 2f * (random.nextBoolean() ? 1 : -1);
            float yawOffset = random.nextFloat() * spread * 2f * (random.nextBoolean() ? 1 : -1);
            Vec3 direction = projectile.getDeltaMovement();
            Vec3 rotated = direction.xRot(pitchOffset * Mth.DEG_TO_RAD).yRot(yawOffset * Mth.DEG_TO_RAD);
            projectile.shoot(rotated.x, rotated.y, rotated.z, (float) direction.length(), 0.0F);
        }

        if (AArcanaEnchantmentHelper.getEffect(shooter, AArcanaEnchantmentEffects.ROCKETRY.get()) != null && projectile instanceof FireworkRocketEntity rocket) {
            EnchantedRocket enchantedRocket = (EnchantedRocket) rocket;
            enchantedRocket.ascendant_arcana$setRocketryStatus(true);
            double damageMultiplier = RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, 1, ItemHelper.getCustomTag(weapon));
            enchantedRocket.asecndant_arcana$setDamageMultiplier((float) damageMultiplier);
        }
    }

    @WrapOperation(
            method = "releaseUsing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;getPowerForTime(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)F")
    )
    private float ascendant_arcana$modifyGetPower(int useTicks, ItemStack stack, LivingEntity entity, Operation<Float> original) {
        float hasteMultiplier = 1 + (float) (RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, ItemHelper.getCustomTag(stack)) / 2);
        float multiLoadMultiplier = CrossbowItem.isCharged(stack) ? 1.5F : 1F;
        return original.call(Mth.ceil(useTicks * hasteMultiplier * multiLoadMultiplier), stack, entity);
    }

    @ModifyReturnValue(method = "getChargeDuration", at = @At("RETURN"))
    private static int ascendant_arcana$modifyChargeDuration(int original, ItemStack stack, LivingEntity shooter) {
        float hasteMultiplier = 1 - ((float) RelicHelper.getAllRawBonusesOfType(RelicTypes.HASTE, ItemHelper.getCustomTag(stack)) / 2);
        float multiLoadMultiplier = CrossbowItem.isCharged(stack) ? 0.5F : 1F;
        return Math.max(1, Mth.ceil(original * hasteMultiplier * multiLoadMultiplier));
    }

    @Override
    public int ascendant_arcana$getChargedProjectilesCount(ItemStack itemStack) {
        return ascendant_arcana$count(itemStack);
    }

    @Unique
    private static int ascendant_arcana$count(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems().size();
    }

    @Unique
    private static float ascendant_arcana$shotPitch(RandomSource random, int index) {
        if (index == 0) return 1.0F;
        return 1.0F / (random.nextFloat() * 0.5F + 1.8F) + ((index & 1) == 1 ? 0.63F : 0.43F);
    }

    @Unique
    private void ascendant_arcana$fireBlazebolt(LivingEntity shooter, ItemStack weapon, float angle, float soundPitch, float damageMultiplier) {
        Level level = shooter.level();
        RandomSource random = shooter.getRandom();
        int maxLength = Mth.floor(AArcanaEnchantmentHelper.processEffect(weapon, AArcanaEnchantmentEffects.BLAZEBOLT_LENGTH.get()));

        float pitch = shooter.getXRot();
        float yaw = shooter.getYRot();
        float inaccuracy = AArcanaEnchantmentHelper.processEffect(weapon, AArcanaEnchantmentEffects.PROJECTILE_INACCURACY.get());
//        int maxLength = Mth.floor(16 * Math.pow(2, blazeboltLevel));
        int damage = 8;

        damageMultiplier += AArcanaEnchantmentHelper.processEffect(weapon, AArcanaEnchantmentEffects.PROJECTILE_DAMAGE_MULTIPLIER.get());
        if (ItemHelper.getCrossbowMaxArrows(weapon) > 0) {
            maxLength /= 4;
        } else if (!AArcanaEnchantmentHelper.getItemEffects(weapon, EnchantmentEffectComponents.PROJECTILE_SPREAD).isEmpty()) {
            yaw += angle;
            maxLength /= 4;
        }

        if (inaccuracy > 0) {
            float randPitch = random.nextFloat() * inaccuracy * 2f;
            float randYaw = random.nextFloat() * inaccuracy * 2f;
            pitch += random.nextBoolean() ? randPitch : -randPitch;
            yaw += random.nextBoolean() ? randYaw : -randYaw;
        }

        level.addFreshEntity(new BlazeboltEntity(level, shooter, maxLength, damage * damageMultiplier, pitch, yaw));
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                AArcanaSoundEvents.BLAZEBOLT_SHOT.get(), shooter.getSoundSource(), 1.0F, soundPitch);
    }

    @Unique
    private void ascendant_arcana$fireShattershot(LivingEntity shooter, float soundPitch, float damageMultiplier) {
        Level level = shooter.level();
        level.getEntities(shooter,
                AABB.unitCubeFromLowerCorner(shooter.getEyePosition().add(shooter.getLookAngle().scale(2))).inflate(2),
                EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(entity -> entity != shooter)
        ).forEach(entity -> {
            LivingEntity targetEntity = (LivingEntity) entity;
            targetEntity.hurt(AArcanaDamage.source(level, AArcanaDamage.SHATTERSHOT), 3 * damageMultiplier);
            Vec3 offset = shooter.getLookAngle().with(Direction.Axis.Y, 0).normalize();
            targetEntity.knockback(2, -offset.x, -offset.z);
            targetEntity.hurtMarked = true;
            targetEntity.addEffect(new MobEffectInstance(
                    BuiltInRegistries.MOB_EFFECT.wrapAsHolder(AArcanaMobEffects.SUNDERED.get()), 120, 0, false, false, true));
        });

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                    AArcanaSoundEvents.SHATTERSHOT.get(), shooter.getSoundSource(), 1.0F, soundPitch);
            Vec3 origin = shooter.getEyePosition().with(Direction.Axis.Y, shooter.getEyeY() - 0.3);
            NetworkManager.sendToPlayers(serverLevel.players(), new AddParticlesPacket(
                    BuiltInRegistries.PARTICLE_TYPE.getKey(ParticleTypes.BLOCK).toString(),
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_CLUSTER.defaultBlockState()),
                    20, origin, shooter.getLookAngle(), 0, 0.1F, 1));
            NetworkManager.sendToPlayers(serverLevel.players(), new AddParticlesPacket(
                    BuiltInRegistries.PARTICLE_TYPE.getKey(ParticleTypes.ENCHANTED_HIT).toString(),
                    ParticleTypes.ENCHANTED_HIT,
                    25, origin, shooter.getLookAngle(), 0.0F, 0.3F, 3));
        }
    }
}
