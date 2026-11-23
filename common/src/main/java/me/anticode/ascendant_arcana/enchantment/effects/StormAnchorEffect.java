package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.api.EnchantedTrident;
import me.anticode.ascendant_arcana.entity.LightningTurretEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record StormAnchorEffect(boolean stick) implements ProjectileHitBlockEnchantmentEntityEffect {
    public static final MapCodec<StormAnchorEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Codec.BOOL.optionalFieldOf("stick", true).forGetter(StormAnchorEffect::stick)).apply(instance, StormAnchorEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        BlockPos blockPos = new BlockPos(new Vec3i((int)Math.floor(vec3.x), (int)Math.floor(vec3.y), (int)Math.floor(vec3.z))).below();
        BlockState blockState = serverLevel.getBlockState(blockPos);
        BlockHitResult blockHitResult = new BlockHitResult(vec3, Direction.DOWN, blockPos, false);
        if (blockState.isSolidRender(serverLevel, blockHitResult.getBlockPos())) createTurret(serverLevel, entity, blockHitResult);
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }

    @Override
    public void blockHitApply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3, BlockHitResult blockHitResult) {
        BlockState blockState = serverLevel.getBlockState(blockHitResult.getBlockPos());
        if (blockState.isSolidRender(serverLevel, blockHitResult.getBlockPos())) createTurret(serverLevel, entity, blockHitResult);
    }

    public void createTurret(ServerLevel serverLevel, Entity entity, BlockHitResult blockHitResult) {
        LivingEntity owner;
        if (entity instanceof LivingEntity livingEntity) owner = livingEntity;
        else if (entity instanceof AbstractArrow projectile) owner = (LivingEntity) projectile.getOwner();
        else owner = null;
        LightningTurretEntity lightningTurret = new LightningTurretEntity(serverLevel, owner, blockHitResult.getDirection().getOpposite());
        lightningTurret.setPos(blockHitResult.getLocation().relative(blockHitResult.getDirection(), 0.9));
        serverLevel.addFreshEntity(lightningTurret);
        if (entity instanceof EnchantedTrident enchantedTrident && stick()) enchantedTrident.ascendant_arcana$stickEntity(lightningTurret);
    }
}
