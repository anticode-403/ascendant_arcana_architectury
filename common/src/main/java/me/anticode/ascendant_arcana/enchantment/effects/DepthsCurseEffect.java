package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record DepthsCurseEffect() implements EnchantmentEntityEffect {
    public static final MapCodec<DepthsCurseEffect> CODEC = MapCodec.unit(new DepthsCurseEffect());

    @Override
    public void apply(ServerLevel serverLevel, int level, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if(entity instanceof Player player && player.getAbilities().flying) return;

        if(entity.isInWaterOrBubble())
        {
            entity.setSwimming(false);
            entity.setSprinting(false);
            Vec3 vel = entity.getDeltaMovement();
            if(vel.y > -1F)
            {
                double max = 0.2 * level;
                double yV = Math.max(-max, vel.y - max);
                entity.setDeltaMovement(vel.x, yV, vel.z);
                entity.hurtMarked = true;
            }
        }
    }

    @Override
    public @NotNull MapCodec<DepthsCurseEffect> codec() {
        return CODEC;
    }
}
