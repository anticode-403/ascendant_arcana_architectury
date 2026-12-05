package me.anticode.ascendant_arcana.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.mixin.LivingEntityAccessor;
import me.anticode.ascendant_arcana.particle.MeganeuraParticleOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

public final class MeganeuraRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/particle/meganeura.png");

    private static final RenderType RENDER_TYPE = RenderType.entityTranslucentEmissive(TEXTURE, false);

    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    private static final float SIZE = 0.12F;
    private static final float HEIGHT = 0.75F;
    private static final float PADDING = 0.25F;

    public static void render(LivingEntity entity, PoseStack poseStack, MultiBufferSource bufferSource) {
        int count = getParticleCount(entity);
        if (count <= 0) return;

        double radius = entity.getBbWidth() * 0.5 + PADDING;
        double height = entity.getBbHeight() * HEIGHT;

        Quaternionf rotation = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        VertexConsumer consumer = bufferSource.getBuffer(RENDER_TYPE);

        for (int i = 0; i < count; i++) {
            double angle = i * GOLDEN_ANGLE;

            poseStack.pushPose();
            poseStack.translate(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            poseStack.mulPose(rotation);

            PoseStack.Pose pose = poseStack.last();

            vertex(consumer, pose, -SIZE, -SIZE, 0, 1);
            vertex(consumer, pose,  SIZE, -SIZE, 1, 1);
            vertex(consumer, pose,  SIZE,  SIZE, 1, 0);
            vertex(consumer, pose, -SIZE,  SIZE, 0, 0);

            poseStack.popPose();
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose,
                               float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 0, 1);
    }

    private static int getParticleCount(LivingEntity entity) {
        for (ParticleOptions particle : entity.getEntityData().get(LivingEntityAccessor.getEffectParticles())) {
            if (particle instanceof MeganeuraParticleOption(int count)) {
                return count;
            }
        }

        return 0;
    }
}
