package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.api.AArcanaPlayer;
import me.anticode.ascendant_arcana.networking.ClientboundShieldBashPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ShieldBashEffect(LevelBasedValue distance, LevelBasedValue knockback) implements EnchantmentEntityEffect {
    public static final MapCodec<ShieldBashEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("distance").forGetter(ShieldBashEffect::distance), LevelBasedValue.CODEC.fieldOf("knockback").forGetter(ShieldBashEffect::knockback)).apply(instance, ShieldBashEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof Player player) {
            if (!player.isUsingItem()) return;
            AArcanaPlayer aPlayer = (AArcanaPlayer) player;
            aPlayer.ascendant_arcana$startShieldBash(distance().calculate(i), knockback().calculate(i));
            NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundShieldBashPacket(player.getUUID(), true));
        }
    }

    @Override
    public @NotNull MapCodec<? extends ShieldBashEffect> codec() {
        return CODEC;
    }
}
