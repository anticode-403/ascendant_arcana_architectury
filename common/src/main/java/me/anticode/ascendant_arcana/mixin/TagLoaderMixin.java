package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.anticode.ascendant_arcana.api.TagEntryAccess;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Mixin(TagLoader.class)
public class TagLoaderMixin {
    @Shadow
    @Final
    private String directory;

    @WrapOperation(method = "build(Lnet/minecraft/tags/TagEntry$Lookup;Ljava/util/List;)Lcom/mojang/datafixers/util/Either;", at = @At(value = "INVOKE", target = "Lnet/minecraft/tags/TagEntry;build(Lnet/minecraft/tags/TagEntry$Lookup;Ljava/util/function/Consumer;)Z"))
    private <T> boolean disableEnchantments(TagEntry instance, TagEntry.Lookup<T> lookup, Consumer<T> consumer, Operation<Boolean> original) {
        TagEntryAccess access = (TagEntryAccess) instance;

        if (directory.equals("tags/enchantment") && !access.ascendant_arcana$isTag() && !AArcanaEnchantmentHelper.isEnchantmentEnabled(access.ascendant_arcana$getId())) {
            return true;
        }

        return original.call(instance, lookup, consumer);
    }

    @Inject(method = "load", at = @At("RETURN"), order = 900)
    private void removeDisabledEnchantments(ResourceManager resourceManager, CallbackInfoReturnable<Map<ResourceLocation, List<TagLoader.EntryWithSource>>> cir) {
        if (!directory.equals("tags/enchantment")) return;

        cir.getReturnValue().values().forEach(entries -> entries.removeIf(entry -> {
            TagEntryAccess access = (TagEntryAccess) entry.entry();
            return !access.ascendant_arcana$isTag() && !AArcanaEnchantmentHelper.isEnchantmentEnabled(access.ascendant_arcana$getId());
        }));
    }
}
