package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.api.AArcanaHorse;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import me.anticode.ascendant_arcana.networking.ChargingSync;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ChargingEffect() implements EnchantmentEntityEffect {
    public static final MapCodec<ChargingEffect> CODEC = MapCodec.unit(new ChargingEffect());

    public static final ResourceLocation CHARGING_ID =
            ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "charging");
    private static final double MAX_BONUS = 2D;
    private static final double STEP = 0.01D;

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 origin) {
        if (!(entity instanceof Horse horse) || !horse.isAlive()) return;
        AArcanaHorse access = (AArcanaHorse) horse;

        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;

        LivingEntity rider = horse.getControllingPassenger();
        if (rider == null) return;

        boolean tooSlow = rider.getDeltaMovement().with(Direction.Axis.Y, 0).length() * 43 < speed.getBaseValue();
        if (tooSlow || horse.isStanding() || horse.horizontalCollision || horse.hurtMarked) {
            reset(level, horse, speed, access);
            return;
        }

        AttributeModifier old = speed.getModifier(CHARGING_ID);
        double oldAmount = old == null ? 0 : old.amount();
        if (old != null) speed.removeModifier(CHARGING_ID);
        double target = oldAmount < MAX_BONUS ? oldAmount + STEP : MAX_BONUS;
        speed.addTransientModifier(new AttributeModifier(CHARGING_ID, target, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

        if (target >= MAX_BONUS && !access.ascendant_arcana$getCharging()) {
            level.playSound(null, horse, AArcanaSoundEvents.BUFF_ACTIVATED.get(), horse.getSoundSource(), 1F, 2F);
            access.ascendant_arcana$setCharging(true);
            sync(level, horse, true);
        }

        if (access.ascendant_arcana$getCharging()) {
            Vec3 dir = rider.getDeltaMovement().normalize();
            AABB box = horse.getBoundingBox().move(dir.scale(horse.getBoundingBox().getXsize())).inflate(0.75);
            for (int i = 0; i < 2; i++) {
                for (Entity target1 : level.getEntities(horse, box.move(dir.scale(i)))) {
                    if (target1 == rider || target1 == horse) continue;
                    if (target1 instanceof LivingEntity living) {
                        living.hurt(horse.damageSources().mobAttack(rider), 4);
                        living.knockback(1, -dir.x, -dir.z);
                    }
                }
            }
        }
    }

    private static void reset(ServerLevel level, Horse horse, AttributeInstance speed, AArcanaHorse access) {
        if (speed.hasModifier(CHARGING_ID)) {
            speed.removeModifier(CHARGING_ID);
            access.ascendant_arcana$setCharging(false);
            sync(level, horse, false);
        }
    }

    private static void sync(ServerLevel level, Horse horse, boolean charging) {
        NetworkManager.sendToPlayers(level.players(), new ChargingSync(horse.getId(), charging));
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
