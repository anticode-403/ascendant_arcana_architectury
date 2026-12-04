package me.anticode.ascendant_arcana.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.anticode.ascendant_arcana.particle.AnimatedEntityParticleOption;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class AnimatedEntityParticle extends TextureSheetParticle {
    private final LivingEntity entity;
    private final SpriteSet sprites;
    private final double offsetX;
    private final double offsetY;
    private final double offsetZ;
    private final int frames;
    private final int frameDuration;

    protected AnimatedEntityParticle(ClientLevel level, LivingEntity entity, SpriteSet sprites, double minHeight, double maxHeight, int frames, int frameDuration) {
        super(level, entity.getX(), entity.getY(), entity.getZ());

        this.entity = entity;
        this.sprites = sprites;
        this.frames = frames;
        this.frameDuration = frameDuration;
        this.lifetime = frames * frameDuration;
        this.quadSize = 0.08F + random.nextFloat() * 0.06F;
        this.hasPhysics = false;

        double offset = random.nextDouble() * 2.0 - 1.0;
        int side = random.nextInt(4);

        this.offsetX = switch (side) {
            case 0 -> -1.0;
            case 1 -> 1.0;
            default -> offset;
        };

        this.offsetZ = switch (side) {
            case 2 -> -1.0;
            case 3 -> 1.0;
            default -> offset;
        };

        this.offsetY = Mth.lerp(random.nextDouble(), minHeight, maxHeight);

        updateSprite();
        updatePosition();

        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    private void updatePosition() {
        double radius = entity.getBbWidth() * 0.5 + 0.08;

        setPos(entity.getX() + offsetX * radius, entity.getY(offsetY), entity.getZ() + offsetZ * radius);
    }

    private void updateSprite() {
        setSprite(sprites.get(age / frameDuration, Math.max(1, frames - 1)));
    }

    @Override
    public void tick() {
        if (!entity.isAlive() || entity.isRemoved() || ++age >= lifetime) {
            remove();
            return;
        }

        this.xo = x;
        this.yo = y;
        this.zo = z;

        updatePosition();

        if (age % frameDuration == 0) updateSprite();
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        this.alpha = 1.0F;

        if (!camera.isDetached() && camera.getEntity() == entity) {
            double distance = camera.getPosition().distanceTo(new Vec3(Mth.lerp(partialTick, xo, x), Mth.lerp(partialTick, yo, y), Mth.lerp(partialTick, zo, z)));

            this.alpha = Mth.clamp((float) ((distance - 0.5) / 0.5), 0.0F, 1.0F);
            if (alpha <= 0.0F) return;
        }

        super.render(consumer, camera, partialTick);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites, double minHeight, double maxHeight, int frames, int frameDuration) implements ParticleProvider<AnimatedEntityParticleOption> {

        @Override
        public Particle createParticle(AnimatedEntityParticleOption option, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            if (!(level.getEntity(option.entityId()) instanceof LivingEntity entity)) return null;

            return new AnimatedEntityParticle(
                    level, entity, sprites, minHeight, maxHeight, frames, frameDuration
            );
        }
    }
}