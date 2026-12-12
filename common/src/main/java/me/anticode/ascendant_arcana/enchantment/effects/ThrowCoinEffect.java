package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.anticode.ascendant_arcana.entity.CoinEntity;
import me.anticode.ascendant_arcana.init.AArcanaEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public record ThrowCoinEffect(LevelBasedValue chainCount, LevelBasedValue chainLength) implements EnchantmentEntityEffect {
    public static final MapCodec<ThrowCoinEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(LevelBasedValue.CODEC.fieldOf("chain_count").forGetter(ThrowCoinEffect::chainCount), LevelBasedValue.CODEC.fieldOf("chain_length").forGetter(ThrowCoinEffect::chainLength)).apply(instance, ThrowCoinEffect::new));

    @Override
    public void apply(ServerLevel serverLevel, int i, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 vec3) {
        if (entity instanceof ServerPlayer serverPlayer) {
            CoinEntity coin = new CoinEntity(AArcanaEntities.COIN_ENTITY.get(), serverPlayer.level());
            serverPlayer.swing(InteractionHand.MAIN_HAND, true);

            coin.launch(serverPlayer, Mth.floor(chainCount().calculate(i)), Mth.floor(chainLength().calculate(i)));
            serverPlayer.level().addFreshEntity(coin);
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
