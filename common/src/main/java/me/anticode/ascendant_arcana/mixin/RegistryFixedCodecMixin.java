package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(RegistryFixedCodec.class)
public class RegistryFixedCodecMixin<T> {
    @Shadow
    @Final
    private ResourceKey<? extends Registry<T>> registryKey;

    @ModifyReturnValue(method = "decode", at = @At("RETURN"))
    private <S> DataResult<Pair<Holder<T>, S>> disableEnchantments(DataResult<Pair<Holder<T>, S>> original, DynamicOps<S> dynamicOps, S object) {
        if (!original.hasResultOrPartial() && registryKey.equals(Registries.ENCHANTMENT) && dynamicOps instanceof RegistryOps<S> registryOps) {
            Optional<HolderGetter<T>> optional = registryOps.getter(registryKey);
            Optional<Holder.Reference<T>> referenceOptional = optional.flatMap(lookup -> lookup.get((ResourceKey<T>) AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT));
            Optional<DataResult<Pair<Holder<T>, S>>> optionalReturn = referenceOptional.map(entry -> DataResult.success(Pair.of((Holder<T>) entry, object)));
            return optionalReturn.orElseThrow();
        }
        return original;
    }
}
