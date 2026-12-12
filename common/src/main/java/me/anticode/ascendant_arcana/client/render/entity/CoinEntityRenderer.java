package me.anticode.ascendant_arcana.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.anticode.ascendant_arcana.entity.CoinEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class CoinEntityRenderer extends EntityRenderer<CoinEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("ascendant_arcana", "textures/entity/coin.png");

    private static final float SIZE = 0.3F;
    private static final float SPIN_SPEED = 36.0F;

    public CoinEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CoinEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();

        poseStack.translate(0, entity.getBbHeight() / 2.0F, 0);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partialTick) * SPIN_SPEED));

        float halfSize = SIZE / 2.0F;

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        vertex(consumer, pose, -halfSize, -halfSize, 0, 1, packedLight);
        vertex(consumer, pose, halfSize, -halfSize, 1, 1, packedLight);
        vertex(consumer, pose, halfSize, halfSize, 1, 0, packedLight);
        vertex(consumer, pose, -halfSize, halfSize, 0, 0, packedLight);

        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v, int packedLight) {
        consumer.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, 0, 0, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(CoinEntity entity) {
        return TEXTURE;
    }
}