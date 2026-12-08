package me.anticode.ascendant_arcana.enchantment;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.enchantment.LevelBasedValue;

public record BuffIndirectDamageType(LevelBasedValue duration, LevelBasedValue amount, HolderSet<DamageType> damageTypes) {
    public static final MapCodec<BuffIndirectDamageType> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("duration").forGetter(BuffIndirectDamageType::duration), LevelBasedValue.CODEC.fieldOf("amount").forGetter(BuffIndirectDamageType::amount), RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE).fieldOf("damage_type").forGetter(BuffIndirectDamageType::damageTypes)).apply(instance, BuffIndirectDamageType::new));
}
