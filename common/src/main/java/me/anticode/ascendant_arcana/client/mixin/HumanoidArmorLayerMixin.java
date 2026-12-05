package me.anticode.ascendant_arcana.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.render.MobEffectVisuals;
import me.anticode.ascendant_arcana.client.render.ScaledUVVertexConsumer;
import me.anticode.ascendant_arcana.client.render.types.AArcanaRenderTypes;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Unique
    private static final ResourceLocation SUNDERED_TEXTURE = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/entity/effect/sundered.png");

    @Unique
    private boolean ascendant_arcana$sundered;
    @Unique
    private int ascendant_arcana$color;
    @Unique
    private Model ascendant_arcana$armorModel;
    @Unique
    private PoseStack ascendant_arcana$poseStack;
    @Unique
    private MultiBufferSource ascendant_arcana$buffer;

    @Inject(method = "render", at = @At("HEAD"))
    private void beginArmorRender(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        ascendant_arcana$sundered = !entity.isInvisible() && MobEffectVisuals.hasEffect(entity, AArcanaParticles.SUNDERED.get());

        ascendant_arcana$armorModel = null;

        if (!ascendant_arcana$sundered) return;

        float pulse = 0.85F + Mth.sin(ageInTicks * 0.15F) * 0.15F;
        int channel = (int) (255 * pulse);

        ascendant_arcana$color = 0xFF000000 | (channel << 16) | (channel << 8) | channel;
    }

    @Inject(method = "renderModel*", at = @At("TAIL"))
    private void captureArmorModel(PoseStack poseStack, MultiBufferSource buffer, int packedLight, @Coerce Model model, int color, ResourceLocation texture, CallbackInfo ci) {
        if (!ascendant_arcana$sundered) return;

        ascendant_arcana$armorModel = model;
        ascendant_arcana$poseStack = poseStack;
        ascendant_arcana$buffer = buffer;
    }

    @Inject(method = "renderArmorPiece*", at = @At("TAIL"))
    private void renderSunderedArmor(CallbackInfo ci) {
        if (!ascendant_arcana$sundered || ascendant_arcana$armorModel == null) return;

        ascendant_arcana$armorModel.renderToBuffer(ascendant_arcana$poseStack, new ScaledUVVertexConsumer(ascendant_arcana$buffer.getBuffer(AArcanaRenderTypes.emissiveArmorDecal(SUNDERED_TEXTURE))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ascendant_arcana$color);

        ascendant_arcana$armorModel = null;
        ascendant_arcana$poseStack = null;
        ascendant_arcana$buffer = null;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void finishArmorRender(CallbackInfo ci) {
        ascendant_arcana$sundered = false;
        ascendant_arcana$armorModel = null;
        ascendant_arcana$poseStack = null;
        ascendant_arcana$buffer = null;
    }
}
