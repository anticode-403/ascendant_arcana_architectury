package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record TeleportToTargetEffect(boolean teleportToPosition, boolean targetMustBeLiving) implements EnchantmentEntityEffect {
    public static final MapCodec<TeleportToTargetEffect> CODEC = RecordCodecBuilder.mapCodec((instance) -> instance.group(Codec.BOOL.optionalFieldOf("use_position", true).forGetter(TeleportToTargetEffect::teleportToPosition), Codec.BOOL.optionalFieldOf("require_living_target", false).forGetter(TeleportToTargetEffect::targetMustBeLiving)).apply(instance, TeleportToTargetEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        LivingEntity teleportingEntity = enchantedItemInUse.owner();
        if (teleportingEntity == null) return;
        if (teleportToPosition()) {
            Vec3 teleTarget = vec3.add(vec3.subtract(teleportingEntity.position()).normalize());
            teleport(serverLevel, teleTarget, teleportingEntity);
        } else if (!targetMustBeLiving() || entity instanceof LivingEntity) {
            Vec3 teleTarget = entity.position().add(entity.position().subtract(teleportingEntity.position()).normalize());
            teleport(serverLevel, teleTarget, teleportingEntity);
        }
    }

    public void teleport(ServerLevel serverLevel, Vec3 teleTarget, LivingEntity teleportingEntity) {
        serverLevel.playSound(null, teleportingEntity, SoundEvents.PLAYER_TELEPORT, teleportingEntity.getSoundSource(), 1, 1);
        serverLevel.gameEvent(GameEvent.TELEPORT, teleportingEntity.position(), GameEvent.Context.of(teleportingEntity, teleportingEntity.getBlockStateOn()));
        teleportingEntity.teleportTo(teleTarget.x(), teleTarget.y(), teleTarget.z());
        serverLevel.broadcastEntityEvent(teleportingEntity, (byte)46);
        if (teleportingEntity instanceof PathfinderMob pathAware) {
            pathAware.getNavigation().stop();
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
