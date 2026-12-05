package me.anticode.ascendant_arcana.client.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import me.anticode.ascendant_arcana.client.render.MobEffectVisuals;
import me.anticode.ascendant_arcana.client.render.ScaledUVVertexConsumer;
import me.anticode.ascendant_arcana.client.render.types.AArcanaRenderTypes;
import me.anticode.ascendant_arcana.init.AArcanaParticles;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class SunderedLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("ascendant_arcana", "textures/entity/effect/sundered.png");

    private static final RenderType RENDER_TYPE = AArcanaRenderTypes.emissiveDecal(TEXTURE);

    public SunderedLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) return;
        if (!MobEffectVisuals.hasEffect(entity, AArcanaParticles.SUNDERED.get())) return;

        float pulse = 0.85F + Mth.sin(ageInTicks * 0.15F) * 0.15F;

        int channel = (int) (255 * pulse);
        int color = 0xFF000000 | (channel << 16) | (channel << 8) | channel;

        getParentModel().renderToBuffer(poseStack, new ScaledUVVertexConsumer(buffer.getBuffer(RENDER_TYPE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
    }
}
