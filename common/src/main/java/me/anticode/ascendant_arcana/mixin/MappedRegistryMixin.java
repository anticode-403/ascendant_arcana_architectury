package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(MappedRegistry.class)
public abstract class MappedRegistryMixin<T> {
    @Shadow
    public abstract ResourceKey<? extends Registry<T>> key();

    @ModifyReturnValue(method = "createRegistrationLookup", at = @At("RETURN"))
    private HolderGetter<T> disableEnchantments(HolderGetter<T> original) {
        if (!key().equals(Registries.ENCHANTMENT)) return original;

        return new HolderGetter<>() {
            @Override
            public @NotNull Optional<Holder.Reference<T>> get(ResourceKey<T> resourceKey) {
                if (!AArcanaEnchantmentHelper.isEnchantmentEnabled(resourceKey.location())) {
                    return original.get((ResourceKey<T>) AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT);
                }

                return original.get(resourceKey);
            }

            @Override
            public @NotNull Optional<HolderSet.Named<T>> get(TagKey<T> tagKey) {
                return original.get(tagKey);
            }
        };
    }
}
