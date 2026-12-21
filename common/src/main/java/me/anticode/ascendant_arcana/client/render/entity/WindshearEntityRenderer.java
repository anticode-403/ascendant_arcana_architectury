package me.anticode.ascendant_arcana.client.render.entity;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.anticode.ascendant_arcana.entity.WindshearEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Random;

import java.io.IOException;
import java.io.InputStream;

public final class WindshearEntityRenderer extends EntityRenderer<WindshearEntity> {
    private static final ResourceLocation WIND = ResourceLocation.withDefaultNamespace("textures/entity/breeze/breeze_wind.png");
    private static final ResourceLocation CHARGE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/wind_charge.png");

    private static final float HALF_WIDTH = 1.5F, HALF_HEIGHT = 1.5F;
    private static final int BANDS = 6;
    private static final float SCALE_STEP = 0.2F;
    private static final float TARGET_DEPTH = 0.70F;
    private static final float PERIMETER = 4 * (HALF_WIDTH + HALF_HEIGHT);
    private static final float MIN_SPIN = 12F;
    private static final float MAX_SPIN = 32F;
    private static final float GAP_PER_TICK = 0.1F;
    private static final int[][] BAND_ROWS = {
            {18, 26},
            {40, 46},
            {62, 70},
            {76, 81},
            {88, 95}
    };

    private static final float TEXTURE_SIZE = 128.0F;

    private static final float[] X = {-HALF_WIDTH, HALF_WIDTH, HALF_WIDTH, -HALF_WIDTH, -HALF_WIDTH};
    private static final float[] Y = {-HALF_HEIGHT, -HALF_HEIGHT, HALF_HEIGHT, HALF_HEIGHT, -HALF_HEIGHT};
    private final float[] u;
    private static final float ACROSS = 2 * HALF_WIDTH / PERIMETER;
    private static final float[] U = {0, ACROSS, 0.5F, 0.5F + ACROSS, 1};

    private static final float CAP_V = 8.0F / 32.0F;
    private static final float CAP_GAP = 0.05F;
    private static final int CAP_WRAPS = 4;
    private static final float CAP_DEPTH = PERIMETER * 8.0F / (64.0F * CAP_WRAPS);
    private static final float CAP_FACE_U = HALF_WIDTH / HALF_HEIGHT * (8.0F / 64.0F);

    private final RenderType wind = RenderType.entityTranslucent(WIND);
    private final RenderType charge = RenderType.entityTranslucent(CHARGE);

    public WindshearEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        float aspect;
        try (InputStream stream = context.getResourceManager().open(WIND);
             NativeImage image = NativeImage.read(stream)) {
            aspect = (float) image.getHeight() / image.getWidth();
        } catch (IOException ignored) {
            aspect = 1.0F;
        }

        float naturalDepth = PERIMETER * aspect / BANDS;
        int rows = Math.max(1, Math.round(TARGET_DEPTH / naturalDepth));
        int wraps = Math.max(1, Math.round(naturalDepth * rows / TARGET_DEPTH));

        float across = wraps * (2 * HALF_WIDTH / PERIMETER);
        u = new float[]{0, across, wraps * 0.5F, wraps * 0.5F + across, wraps};
    }

    @Override
    public void render(WindshearEntity entity, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        Vec3 motion = entity.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-8) return;

        Vec3 forward = motion.normalize();
        Vec3 right = new Vec3(-forward.z, 0, forward.x).normalize();
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        Vec3 up = forward.cross(right).normalize();
        right = up.cross(forward);
        Matrix3f basis = new Matrix3f((float) right.x, (float) right.y, (float) right.z, (float) up.x, (float) up.y, (float) up.z, (float) forward.x, (float) forward.y, (float) forward.z);

        stack.pushPose();
        stack.mulPose(new Quaternionf().setFromNormalized(basis));
        VertexConsumer out = buffers.getBuffer(wind);
        float age = entity.tickCount + partialTick;
        float scroll = (age * 0.03F) % 1.0F;

        Random spins = new Random(entity.getUUID().getLeastSignificantBits());

        float near = 0.0F;
        float gap = age * GAP_PER_TICK;
        for (int k = 0; k < BAND_ROWS.length; k++) {
            float speed = MIN_SPIN + spins.nextFloat() * (MAX_SPIN - MIN_SPIN);
            stack.pushPose();
            stack.mulPose(Axis.ZP.rotationDegrees(age * speed));
            PoseStack.Pose pose = stack.last();

            float scale = 1.0F - k * SCALE_STEP;
            float v0 = BAND_ROWS[k][0] / TEXTURE_SIZE;
            float v1 = (BAND_ROWS[k][1] + 1) / TEXTURE_SIZE;
            float far = near + PERIMETER * scale * (v1 - v0);
            for (int i = 0; i < 4; i++) {
                float nx = Math.signum(Y[i + 1] - Y[i]);
                float ny = Math.signum(X[i] - X[i + 1]);
                vertex(pose, out, light, i,     far,  scale, scroll, v1, nx, ny);
                vertex(pose, out, light, i + 1, far,  scale, scroll, v1, nx, ny);
                vertex(pose, out, light, i + 1, near, scale, scroll, v0, nx, ny);
                vertex(pose, out, light, i,     near, scale, scroll, v0, nx, ny);
            }
            stack.popPose();
            near = far + gap;
        }

        float capSpeed = MIN_SPIN + spins.nextFloat() * (MAX_SPIN - MIN_SPIN);
        stack.mulPose(Axis.ZP.rotationDegrees(age * capSpeed));
        PoseStack.Pose pose = stack.last();
        VertexConsumer cap = buffers.getBuffer(charge);
        float front = CAP_GAP + CAP_DEPTH;
        for (int i = 0; i < 4; i++) {
            float nx = Math.signum(Y[i + 1] - Y[i]);
            float ny = Math.signum(X[i] - X[i + 1]);
            float u0 = U[i] * CAP_WRAPS + scroll;
            float u1 = U[i + 1] * CAP_WRAPS + scroll;
            capVertex(pose, cap, light, i,     CAP_GAP, u0, CAP_V, nx, ny, 0);
            capVertex(pose, cap, light, i + 1, CAP_GAP, u1, CAP_V, nx, ny, 0);
            capVertex(pose, cap, light, i + 1, front,   u1, 0,     nx, ny, 0);
            capVertex(pose, cap, light, i,     front,   u0, 0,     nx, ny, 0);
        }

        capVertex(pose, cap, light, 0, front, scroll, CAP_V, 0, 0, 1);
        capVertex(pose, cap, light, 1, front, scroll + CAP_FACE_U, CAP_V, 0, 0, 1);
        capVertex(pose, cap, light, 2, front, scroll + CAP_FACE_U, 0, 0, 0, 1);
        capVertex(pose, cap, light, 3, front, scroll, 0, 0, 0, 1);

        stack.popPose();
        super.render(entity, yaw, partialTick, stack, buffers, light);
    }

    private static void capVertex(PoseStack.Pose pose, VertexConsumer out, int light, int i, float z, float u, float v, float nx, float ny, float nz) {
        out.addVertex(pose, X[i], Y[i], z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer out, int light, int i, float depth, float scale, float scroll, float v, float nx, float ny) {
        out.addVertex(pose, X[i] * scale, Y[i] * scale, -depth).setColor(-1).setUv(u[i] + scroll, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, 0);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(WindshearEntity entity) {
        return WIND;
    }
}