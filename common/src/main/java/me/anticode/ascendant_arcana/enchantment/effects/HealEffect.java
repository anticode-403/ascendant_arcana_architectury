package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record HealEffect(LevelBasedValue amount, boolean undeadInverted) implements EnchantmentEntityEffect {
    public static final MapCodec<HealEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("amount").forGetter(HealEffect::amount), Codec.BOOL.optionalFieldOf("undead_inverted", true).forGetter(HealEffect::undeadInverted)).apply(instance, HealEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof LivingEntity livingEntity) {
            float damageMultiplier = 1 + (float) RelicHelper.getAllRawBonusesOfType(RelicTypes.DAMAGE, enchantedItemInUse.itemStack());
            if (livingEntity.isInvertedHealAndHarm() && undeadInverted()) livingEntity.hurt(livingEntity.damageSources().magic(), amount().calculate(i) * damageMultiplier);
            else livingEntity.heal(amount().calculate(i) * damageMultiplier);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
