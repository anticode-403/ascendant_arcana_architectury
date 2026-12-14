package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ModifyCharge(ResourceLocation identifier, LevelBasedValue maxCharge, LevelBasedValue minCharge, LevelBasedValue change) implements EnchantmentEntityEffect {
    public static final MapCodec<ModifyCharge> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("id").forGetter(ModifyCharge::identifier), LevelBasedValue.CODEC.optionalFieldOf("maximum", LevelBasedValue.constant(100F)).forGetter(ModifyCharge::maxCharge), LevelBasedValue.CODEC.optionalFieldOf("minimum", LevelBasedValue.constant(0F)).forGetter(ModifyCharge::minCharge), LevelBasedValue.CODEC.fieldOf("change").forGetter(ModifyCharge::change)).apply(instance, ModifyCharge::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof LivingEntity livingEntity) {
            float original = AArcanaEnchantmentHelper.getChargedResource(livingEntity, identifier(), minCharge().calculate(i));
            float applied = Math.min(Math.max(minCharge().calculate(i), original + change().calculate(i)), maxCharge().calculate(i));
            AArcanaEnchantmentHelper.setChargedResource(livingEntity, identifier(), applied);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
