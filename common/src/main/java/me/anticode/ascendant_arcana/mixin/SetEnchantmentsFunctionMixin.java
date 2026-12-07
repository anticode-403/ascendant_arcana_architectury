package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.stream.Stream;

@Mixin(SetEnchantmentsFunction.class)
public abstract class SetEnchantmentsFunctionMixin {
    @Shadow
    @Final
    private Map<Holder<Enchantment>, NumberProvider> enchantments;

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;", remap = false))
    private static MapCodec<SetEnchantmentsFunction> disableEnchantments(MapCodec<SetEnchantmentsFunction> original) {
        return new MapCodec<>() {
            @Override
            public <T> DataResult<SetEnchantmentsFunction> decode(DynamicOps<T> ops, MapLike<T> input) {
                T filtered = ops.createMap(input.entries().map(entry -> {
                    if (ops.getStringValue(entry.getFirst()).result().filter("enchantments"::equals).isEmpty()) return entry;
                    T enchantments = ops.getMapValues(entry.getSecond()).result().map(entries -> ops.createMap(entries.filter(enchantment -> isEnchantmentEnabled(ops, enchantment.getFirst())))).orElse(entry.getSecond());
                    return Pair.of(entry.getFirst(), enchantments);
                }));
                return ops.getMap(filtered).flatMap(map -> original.decode(ops, map));
            }

            @Override
            public <T> RecordBuilder<T> encode(SetEnchantmentsFunction input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return original.encode(input, ops, prefix);
            }

            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return original.keys(ops);
            }

            private <T> boolean isEnchantmentEnabled(DynamicOps<T> ops, T key) {
                return ops.getStringValue(key).result().map(ResourceLocation::tryParse).map(AArcanaEnchantmentHelper::isEnchantmentEnabled).orElse(true);
            }
        };
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void skipEmptyEnchantments(ItemStack itemStack, LootContext lootContext, CallbackInfoReturnable<ItemStack> cir) {
        if (enchantments.isEmpty()) cir.setReturnValue(itemStack);
    }
}