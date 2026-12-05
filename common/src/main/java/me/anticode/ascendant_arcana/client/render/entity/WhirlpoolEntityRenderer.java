package me.anticode.ascendant_arcana.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.model.entity.WhirlpoolModel;
import me.anticode.ascendant_arcana.client.render.types.AArcanaRenderTypes;
import me.anticode.ascendant_arcana.entity.WhirlpoolEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class WhirlpoolEntityRenderer extends EntityRenderer<WhirlpoolEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "textures/entity/whirlpool.png");
    private final WhirlpoolModel singularity;

    public WhirlpoolEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        singularity = new WhirlpoolModel(context.bakeLayer(WhirlpoolModel.LAYER_LOCATION));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(WhirlpoolEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(WhirlpoolEntity entity, float f, float g, PoseStack poseStack, MultiBufferSource multiBufferSource, int i) {
        int maxLife = entity.getEntityData().get(WhirlpoolEntity.maxLife);
        if (maxLife <= 0) return;

        float time = entity.getAnimationTime(g);
        float life = Math.max(0F, maxLife - time);
        float cyclicalTime = time % 30F;

        float scale = Mth.clamp(time / 3F, 0F, 1F);
        float ringScale;

        if (time < 10F) {
            ringScale = easeInOutQuad(time / 10F) * 10F;
        } else if (cyclicalTime < 15F) {
            ringScale = 10F;
        } else if (cyclicalTime < 18F) {
            ringScale = Mth.lerp(smoothstep((cyclicalTime - 15F) / 3F), 10F, 1F);
        } else if (cyclicalTime < 18.5F) {
            ringScale = 1F;
        } else if (life >= 30F) {
            ringScale = Mth.lerp(easeInOutQuad((cyclicalTime - 18.5F) / 11.5F), 1F, 10F);
        } else {
            ringScale = 1F;
        }

        if (life <= 5F) {
            ringScale = life / 5F;
            scale = ringScale;
        }

        poseStack.pushPose();
        poseStack.scale(ringScale, 1, ringScale);
        poseStack.mulPose(Axis.YP.rotation((entity.tickCount + g) * -0.2F));
        singularity.ring.render(poseStack, multiBufferSource.getBuffer(AArcanaRenderTypes.emissive(TEXTURE)), i, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.YP.rotation((entity.tickCount + g) * -0.1F));
        singularity.outline.render(poseStack, multiBufferSource.getBuffer(AArcanaRenderTypes.emissiveBackfaceCull(TEXTURE)), i, OverlayTexture.NO_OVERLAY);
        singularity.singularity.render(poseStack, multiBufferSource.getBuffer(AArcanaRenderTypes.emissive(TEXTURE)), i, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, f, g, poseStack, multiBufferSource, i);
    }

    private float easeInOutQuad(float x) {
        return x < 0.5F ? 2F * x * x : 1F - 2F * (1F - x) * (1F - x);
    }

    private float smoothstep(float x) {
        return x * x * (3F - 2F * x);
    }
}
