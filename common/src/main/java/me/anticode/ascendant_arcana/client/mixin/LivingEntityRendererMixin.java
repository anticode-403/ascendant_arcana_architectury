package me.anticode.ascendant_arcana.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.anticode.ascendant_arcana.client.render.MeganeuraRenderer;
import me.anticode.ascendant_arcana.client.render.layer.SunderedLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected abstract boolean addLayer(RenderLayer<T, M> renderLayer);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void addEffectLayers(EntityRendererProvider.Context context, M entityModel, float f, CallbackInfo ci) {
        RenderLayerParent<T, M> renderer = (RenderLayerParent<T, M>) (Object) this;

        addLayer(new SunderedLayer<>(renderer));
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("TAIL"))
    private void renderMeganeura(LivingEntity livingEntity, float f, float g, PoseStack poseStack, MultiBufferSource multiBufferSource, int i, CallbackInfo ci) {
        MeganeuraRenderer.render(livingEntity, g, poseStack, multiBufferSource);
    }
}
