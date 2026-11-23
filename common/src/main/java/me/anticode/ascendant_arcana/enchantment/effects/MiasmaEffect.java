package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.api.PotionArrow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedList;
import java.util.List;

public record MiasmaEffect(LevelBasedValue radius, LevelBasedValue radiusOnUse, LevelBasedValue radiusPerTick, boolean discard) implements EnchantmentEntityEffect {
    public static final MapCodec<MiasmaEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("radius").forGetter(MiasmaEffect::radius), LevelBasedValue.CODEC.fieldOf("radius_on_use").forGetter(MiasmaEffect::radiusOnUse), LevelBasedValue.CODEC.fieldOf("radius_per_tick").forGetter(MiasmaEffect::radiusPerTick), Codec.BOOL.optionalFieldOf("discard", false).forGetter(MiasmaEffect::discard)).apply(instance, MiasmaEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        PotionContents potion = PotionContents.EMPTY;
        if (entity instanceof Projectile projectile) {
            if (projectile instanceof Arrow arrow) {
                potion = ((PotionArrow) arrow).ascendant_arcana$getPotion();
            } else if (projectile instanceof SpectralArrow) {
                potion = new PotionContents(null, null, List.of(new MobEffectInstance(MobEffects.GLOWING, 200, 0)));
            }
        } else if (entity instanceof LivingEntity livingEntity) {
            List<MobEffectInstance> effects = new LinkedList<>(livingEntity.getActiveEffects());
            if (!effects.isEmpty()) {
                potion = new PotionContents(null, null, effects);
            }
        }
        if (potion != PotionContents.EMPTY) {
            AreaEffectCloud areaEffectCloud = new AreaEffectCloud(serverLevel, vec3.x, vec3.y, vec3.z);
            areaEffectCloud.setRadius(radius().calculate(i));
            areaEffectCloud.setRadiusOnUse(radiusOnUse().calculate(i));
            areaEffectCloud.setWaitTime(10);
            areaEffectCloud.setRadiusPerTick(-areaEffectCloud.getRadius() / ((float)areaEffectCloud.getDuration() / radiusPerTick().calculate(i)));
            areaEffectCloud.setPotionContents(potion);

            if (entity instanceof Projectile projectile) {
                Entity owner = projectile.getOwner();
                if (owner instanceof LivingEntity) {
                    areaEffectCloud.setOwner((LivingEntity)owner);
                }
            }

            if (discard()) {
                entity.discard();
            }

            serverLevel.addFreshEntity(areaEffectCloud);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
