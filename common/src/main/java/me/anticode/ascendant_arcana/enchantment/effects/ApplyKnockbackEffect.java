package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ApplyKnockbackEffect(LevelBasedValue knockbackAmount) implements EnchantmentEntityEffect {
    public static final MapCodec<ApplyKnockbackEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("amount").forGetter(ApplyKnockbackEffect::knockbackAmount)).apply(instance, ApplyKnockbackEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof LivingEntity target) {
            Vec3 offset = enchantedItemInUse.owner().position().vectorTo(target.position());
            double knockbackStrength = Math.max(1 - (offset.length() / 5.0F), 0);
            Vec3 knockbackVector = offset.with(Direction.Axis.Y, 0).normalize().add(0, 0.2F, 0).scale(knockbackStrength * 2D);
            target.knockback(knockbackStrength, -knockbackVector.x, -knockbackVector.z);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
