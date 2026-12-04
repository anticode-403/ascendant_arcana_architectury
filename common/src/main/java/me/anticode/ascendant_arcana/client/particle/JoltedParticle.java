package me.anticode.ascendant_arcana.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.anticode.ascendant_arcana.particle.JoltedParticleOption;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class JoltedParticle extends TextureSheetParticle {
    private final LivingEntity entity;
    private final double perimeterOffset;
    private final double offsetY;

    protected JoltedParticle(ClientLevel level, LivingEntity entity, SpriteSet sprites) {
        super(level, entity.getX(), entity.getY(), entity.getZ());

        this.entity = entity;
        this.lifetime = 6;
        this.quadSize = 0.08F + random.nextFloat() * 0.06F;
        this.roll = random.nextFloat() * (float) (Math.PI * 2);
        this.oRoll = roll;
        this.hasPhysics = false;

        this.perimeterOffset = random.nextDouble() * 4.0;
        this.offsetY = 0.1 + random.nextDouble() * 0.8;

        pickSprite(sprites);
        updatePosition();

        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    private void updatePosition() {
        double radius = entity.getBbWidth() * 0.5 + 0.08;
        double perimeter = perimeterOffset + (radius * 2.0);
        perimeter -= Math.floor(perimeter / 4.0) * 4.0;

        int side = (int) perimeter;
        double offset = (perimeter - side) * 2.0 - 1.0;

        double offsetX = switch (side) {
            case 0 -> offset;
            case 1 -> 1.0;
            case 2 -> -offset;
            default -> -1.0;
        };

        double offsetZ = switch (side) {
            case 0 -> -1.0;
            case 1 -> offset;
            case 2 -> 1.0;
            default -> -offset;
        };

        double y = Mth.clamp(entity.getY(offsetY), entity.getY(0.1), entity.getY(0.9));

        setPos(entity.getX() + offsetX * radius, y, entity.getZ() + offsetZ * radius);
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
        this.oRoll = roll;

        updatePosition();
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

    public record Provider(SpriteSet sprites) implements ParticleProvider<JoltedParticleOption> {
        @Override
        public Particle createParticle(JoltedParticleOption option, ClientLevel level,
                                       double x, double y, double z,
                                       double xd, double yd, double zd) {
            if (!(level.getEntity(option.entityId()) instanceof LivingEntity entity)) return null;

            return new JoltedParticle(level, entity, sprites);
        }
    }
}