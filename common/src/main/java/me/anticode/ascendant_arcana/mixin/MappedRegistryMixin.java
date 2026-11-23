package me.anticode.ascendant_arcana.mixin;

import com.mojang.serialization.Lifecycle;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MappedRegistry.class)
public abstract class MappedRegistryMixin<T> {
    @Shadow
    public abstract HolderOwner<T> holderOwner();

    @Inject(method = "<init>(Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Lifecycle;Z)V", at = @At("TAIL"))
    private void disableEnchantments(ResourceKey<?> resourceKey, Lifecycle lifecycle, boolean bl, CallbackInfo ci) {
        if (resourceKey.equals(Registries.ENCHANTMENT)) {
            AArcanaEnchantmentHelper.HOLDER_OWNER = holderOwner();
        }
    }
}
