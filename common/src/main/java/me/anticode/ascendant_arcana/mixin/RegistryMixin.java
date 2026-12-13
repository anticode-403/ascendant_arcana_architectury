package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(Registry.class)
public interface RegistryMixin <T> {
    @Shadow
    ResourceKey<? extends Registry<T>> key();

    @Shadow
    Optional<Holder.Reference<T>> getHolder(ResourceKey<T> resourceKey);

    @ModifyExpressionValue(method = "getHolderOrThrow", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Registry;getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;"))
    private Optional<Holder.Reference<T>> disableEnchantment(Optional<Holder.Reference<T>> original, ResourceKey<T> resourceKey) {
        if (original.isEmpty() && key().equals(Registries.ENCHANTMENT) && !AArcanaEnchantmentHelper.isEnchantmentEnabled(resourceKey.location())) {
            return getHolder((ResourceKey<T>) AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT);
        }

        return original;
    }
}
