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
    private static final float PADDING = 0.35F;
    private static final double ROTATION_SPEED = 0.0125;
    private static final double DRIFT_SPEED = 0.065;
    private static final double DRIFT_AMOUNT = 0.065;
    private static final double SWAY_SPEED = 0.045;
    private static final double SWAY_AMOUNT = 0.1;
    private static final double BOB_SPEED = 0.065;
    private static final double BOB_AMOUNT = 0.065;

    public static void render(LivingEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        int count = getParticleCount(entity);
        if (count <= 0) return;

        double radius = entity.getBbWidth() * 0.5 + PADDING;
        double height = entity.getBbHeight() * HEIGHT;

        Quaternionf rotation = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        VertexConsumer consumer = bufferSource.getBuffer(RENDER_TYPE);

        double time = (double) entity.tickCount + partialTick;
        double rotationAngle = time * ROTATION_SPEED;

        for (int i = 0; i < count; i++) {
            double phase = i * GOLDEN_ANGLE;

            double angle = phase + rotationAngle
                    + Math.sin(time * SWAY_SPEED + phase) * SWAY_AMOUNT;

            double distance = radius
                    + Math.sin(time * DRIFT_SPEED + phase) * DRIFT_AMOUNT;

            double elevation = height
                    + Math.sin(time * BOB_SPEED + phase) * BOB_AMOUNT;

            poseStack.pushPose();
            poseStack.translate(Math.cos(angle) * distance, elevation, Math.sin(angle) * distance);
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
