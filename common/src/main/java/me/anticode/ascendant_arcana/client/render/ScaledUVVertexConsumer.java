package me.anticode.ascendant_arcana.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jetbrains.annotations.NotNull;

public class ScaledUVVertexConsumer implements VertexConsumer {
    private final VertexConsumer delegate;

    private float scaleU = 1.0F;
    private float scaleV = 1.0F;

    public ScaledUVVertexConsumer(VertexConsumer delegate) {
        this.delegate = delegate;
    }

    public void setTextureSize(float width, float height) {
        this.scaleU = width / 64.0F;
        this.scaleV = height / 64.0F;
    }

    @Override
    public @NotNull VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public @NotNull VertexConsumer setColor(int red, int green, int blue, int alpha) {
        delegate.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public @NotNull VertexConsumer setUv(float u, float v) {
        delegate.setUv(u * scaleU, v * scaleV);
        return this;
    }

    @Override
    public @NotNull VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public @NotNull VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public @NotNull VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }

    @Override
    public void addVertex(float x, float y, float z, int color,
                          float u, float v, int overlay, int light,
                          float normalX, float normalY, float normalZ) {
        delegate.addVertex(x, y, z, color,
                u * scaleU, v * scaleV, overlay, light,
                normalX, normalY, normalZ);
    }
}
