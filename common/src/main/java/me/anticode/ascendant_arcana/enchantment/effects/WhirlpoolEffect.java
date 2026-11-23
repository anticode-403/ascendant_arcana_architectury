package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.api.EnchantedTrident;
import me.anticode.ascendant_arcana.entity.WhirlpoolEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record WhirlpoolEffect(boolean stick) implements EnchantmentEntityEffect {
    public static final MapCodec<WhirlpoolEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Codec.BOOL.optionalFieldOf("stick", true).forGetter(WhirlpoolEffect::stick)).apply(instance, WhirlpoolEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        WhirlpoolEntity singularity = new WhirlpoolEntity(serverLevel, entity, i);
        singularity.setPos(vec3);
        serverLevel.addFreshEntity(singularity);
        if (stick() && entity instanceof EnchantedTrident enchantedTrident) enchantedTrident.ascendant_arcana$stickEntity(singularity);
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
