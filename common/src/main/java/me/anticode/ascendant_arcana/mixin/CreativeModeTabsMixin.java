package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.anticode.ascendant_arcana.AscendantArcana;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin(CreativeModeTabs.class)
public class CreativeModeTabsMixin {
    @ModifyExpressionValue(method = {"generateEnchantmentBookTypesAllLevels", "generateEnchantmentBookTypesOnlyMaxLevel"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderLookup;listElements()Ljava/util/stream/Stream;"))
    private static Stream<Holder.Reference<Enchantment>> generateEnchantmentBookTypesAllLevels(Stream<Holder.Reference<Enchantment>> original) {
        return original.filter(ref -> !ref.is(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "empty"))));
    }
}
