package me.anticode.ascendant_arcana.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.anticode.ascendant_arcana.client.render.ScaledUVVertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(ModelPart.Cube.class)
public abstract class ModelPartCubeMixin {
    @Unique
    private float ascendant_arcana$textureWidth;

    @Unique
    private float ascendant_arcana$textureHeight;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void captureTextureSize(int i, int j, float x, float y, float z, float sizeX, float sizeY, float sizeZ, float extraX, float extraY, float extraZ, boolean mirror, float textureWidth, float textureHeight, Set<Direction> faces, CallbackInfo ci) {
        this.ascendant_arcana$textureWidth = textureWidth;
        this.ascendant_arcana$textureHeight = textureHeight;
    }

    @Inject(method = "compile", at = @At("HEAD"))
    private void applyTextureScale(PoseStack.Pose pose, VertexConsumer consumer, int packedLight, int packedOverlay, int color, CallbackInfo ci) {
        if (consumer instanceof ScaledUVVertexConsumer scaledConsumer) {
            scaledConsumer.setTextureSize(
                    ascendant_arcana$textureWidth,
                    ascendant_arcana$textureHeight
            );
        }
    }
}
