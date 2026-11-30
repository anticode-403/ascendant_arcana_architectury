package me.anticode.ascendant_arcana.mixin;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.api.AArcanaHorse;
import me.anticode.ascendant_arcana.enchantment.effects.ChargingEffect;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.ChargingSync;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractHorse.class)
public class AbstractHorseMixin implements AArcanaHorse {
    @Shadow
    protected SimpleContainer inventory;

    @Unique
    private boolean ascendant_arcana$chargingMaxSpeed = false;

    @Inject(method = "tick", at = @At("TAIL"))
    private void ascendant_arcana$clearCharging(CallbackInfo ci) {
        if (!(((Object) this) instanceof Horse horse) || horse.level().isClientSide()) return;
        if (!ascendant_arcana$chargingMaxSpeed && !horse.getAttributes().hasModifier(Attributes.MOVEMENT_SPEED, ChargingEffect.CHARGING_ID)) return;
        if (AArcanaEnchantmentHelper.getItemEffect(inventory.getItem(1), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PRESERVE_CHARGING.get()) != null) return;

        horse.getAttributes().getInstance(Attributes.MOVEMENT_SPEED).removeModifier(ChargingEffect.CHARGING_ID);
        ascendant_arcana$chargingMaxSpeed = false;
        NetworkManager.sendToPlayers(((ServerLevel) horse.level()).players(), new ChargingSync(horse.getId(), false));
    }

    @Override
    public void ascendant_arcana$setCharging(boolean status) {
        ascendant_arcana$chargingMaxSpeed = status;
    }

    @Override
    public boolean ascendant_arcana$getCharging() {
        return ascendant_arcana$chargingMaxSpeed;
    }
}
