package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect;
import net.minecraft.world.phys.Vec3;

public record StormAnchorEffect() implements EnchantmentLocationBasedEffect {
    @Override
    public void onChangedBlock(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3, boolean bl) {

    }

    @Override
    public MapCodec<? extends EnchantmentLocationBasedEffect> codec() {
        return null;
    }
}
