package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.networking.ClientboundPlayAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record PlayAnimationEffect(ResourceLocation animation, LevelBasedValue duration, boolean animateOwner) implements EnchantmentEntityEffect {
    public static final MapCodec<PlayAnimationEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceLocation.CODEC.fieldOf("animation").forGetter(PlayAnimationEffect::animation), LevelBasedValue.CODEC.fieldOf("duration").forGetter(PlayAnimationEffect::duration), Codec.BOOL.optionalFieldOf("animate_owner", false).forGetter(PlayAnimationEffect::animateOwner)).apply(instance, PlayAnimationEffect::new));

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 pos) {
        Entity target = animateOwner ? item.owner() : entity;

        if (!(target instanceof Player player)) return;

        int ticks = Math.max(1, (int)duration.calculate(enchantmentLevel));

        boolean offhand = item.owner() == player && item.inSlot() == EquipmentSlot.OFFHAND;

        NetworkManager.sendToPlayers(level.players(), new ClientboundPlayAnimationPacket(player.getId(), animation, ticks, offhand));
    }

    @Override
    public @NotNull MapCodec<PlayAnimationEffect> codec() {
        return CODEC;
    }
}
