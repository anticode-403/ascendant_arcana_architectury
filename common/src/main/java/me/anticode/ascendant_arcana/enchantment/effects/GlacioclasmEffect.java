package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.entity.GlacioclasmEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record GlacioclasmEffect(LevelBasedValue delay, LevelBasedValue strength) implements EnchantmentEntityEffect {
    public static final MapCodec<GlacioclasmEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("delay").forGetter(GlacioclasmEffect::delay), LevelBasedValue.CODEC.fieldOf("strength").forGetter(GlacioclasmEffect::strength)).apply(instance, GlacioclasmEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        GlacioclasmEntity glacioclasm = new GlacioclasmEntity(serverLevel, enchantedItemInUse.owner(), (int)delay.calculate(i), (int)strength.calculate(i));
        glacioclasm.setPos(vec3);
        serverLevel.addFreshEntity(glacioclasm);
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
