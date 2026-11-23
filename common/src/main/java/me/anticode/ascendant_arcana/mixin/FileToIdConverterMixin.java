package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.Map;

@Mixin(FileToIdConverter.class)
public abstract class FileToIdConverterMixin {
    @Shadow
    public abstract ResourceLocation fileToId(ResourceLocation resourceLocation);

    @ModifyReturnValue(method = "listMatchingResources", at = @At("RETURN"))
    private Map<ResourceLocation, Resource> disableEnchantments(Map<ResourceLocation, Resource> original) {
        Map<ResourceLocation, Resource> map = new HashMap<>();
        original.forEach((key, value) -> {
            if (!key.getPath().startsWith("enchantment/") || AArcanaEnchantmentHelper.isEnchantmentEnabled(fileToId(key)) || fileToId(key).equals(AArcanaEnchantmentHelper.EMPTY_ENCHANTMENT.location())) {
                map.put(key, value);
            }
        });
        return map;
    }
}
