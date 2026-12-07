package me.anticode.ascendant_arcana.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.render.types.AArcanaRenderTypes;
import me.anticode.ascendant_arcana.entity.LensingEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class LensingEntityRenderer extends ArrowRenderer<LensingEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/entity/lensing.png");
    private static final ResourceLocation CHARGE_TEXTURE = ResourceLocation.tryBuild(AscendantArcana.MOD_ID, "textures/entity/lensing_charge.png");

    private static final float CHARGE_WIDTH = 0.3F;
    private static final float CHARGE_DISTANCE = 0.65F;
    private static final float CHARGE_ROTATION_SPEED = 16F;
    private static final float WIDTH = 0.1F;
    private static final float ROTATION_SPEED = 30F;
    private static final float SCROLL_SPEED = 0.25F;
    private static final float TEXTURE_DENSITY = 4F;

    public LensingEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(LensingEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(LensingEntity entity, float yaw, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        if (!(entity.getOwner() instanceof LivingEntity owner)) return;

        Vec3 direction = entity.getBeamDirection(owner, tickDelta);
        Vec3 origin = LensingEntity.getBeamOrigin(owner, tickDelta).subtract(Mth.lerp(tickDelta, entity.xOld, entity.getX()), Mth.lerp(tickDelta, entity.yOld, entity.getY()), Mth.lerp(tickDelta, entity.zOld, entity.getZ()));

        float beamYaw = (float) Math.toDegrees(Mth.atan2(direction.x, direction.z));
        float beamPitch = (float) Math.toDegrees(Mth.atan2(direction.horizontalDistance(), direction.y));
        float time = Math.floorMod(entity.level().getGameTime(), 360L) + tickDelta;

        matrices.pushPose();
        matrices.translate(origin.x, origin.y, origin.z);
        matrices.mulPose(Axis.YP.rotationDegrees(beamYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(beamPitch));

        if (!entity.isFiring()) {
            drawCharge(matrices, vertexConsumers.getBuffer(AArcanaRenderTypes.emissive(CHARGE_TEXTURE)), entity.getChargeProgress(), time);
        } else {
            float length = entity.getBeamLength();

            if (length > 0F) {
                float v = time * SCROLL_SPEED;
                float u = v - length * TEXTURE_DENSITY;

                matrices.mulPose(Axis.YP.rotationDegrees(time * ROTATION_SPEED));
                drawBox(matrices.last(), vertexConsumers.getBuffer(AArcanaRenderTypes.emissive(TEXTURE)), WIDTH, length, u, v);
            }
        }

        matrices.popPose();
    }

    private static void drawCharge(PoseStack matrices, VertexConsumer vertices, float charge, float time) {
        float width = CHARGE_WIDTH * Mth.lerp(charge, 0.1F, 1F);

        matrices.pushPose();
        matrices.translate(0, CHARGE_DISTANCE, 0);
        matrices.mulPose(Axis.YP.rotationDegrees(time * CHARGE_ROTATION_SPEED));

        PoseStack.Pose entry = matrices.last();

        drawVertex(entry, vertices, -width, 0, -width, 0, 0);
        drawVertex(entry, vertices, -width, 0, width, 0, 1);
        drawVertex(entry, vertices, width, 0, width, 1, 1);
        drawVertex(entry, vertices, width, 0, -width, 1, 0);

        matrices.popPose();
    }

    private static void drawBox(PoseStack.Pose entry, VertexConsumer vertices, float width, float length, float u, float v) {
        drawQuad(entry, vertices, -width, width, width*2, length, u, v, true);
        drawQuad(entry, vertices, -width, -width, width*2, length, u, v, false);
        drawQuad(entry, vertices, -width, -width, width*2, length, u, v, true);
        drawQuad(entry, vertices, width, -width, width*2, length, u, v, false);
    }

    private static void drawQuad(PoseStack.Pose entry, VertexConsumer vertices, float x, float z, float width, float length, float u, float v, boolean renderDown) {
        drawVertex(entry, vertices, x, length, z, 1, u);
        drawVertex(entry, vertices, x, 0, z, 1, v);
        if (renderDown) x += width;
        else z += width;
        drawVertex(entry, vertices, x, 0, z, 0, v);
        drawVertex(entry, vertices, x, length, z, 0, u);
    }

    private static void drawVertex(PoseStack.Pose entry, VertexConsumer vertices, float x, float y, float z, float u, float v) {
        vertices.addVertex(entry.pose(), x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
    }
}