package me.anticode.ascendant_arcana.sound;

import me.anticode.ascendant_arcana.entity.LensingEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class LensingSoundInstance extends AbstractTickableSoundInstance {
    private final LivingEntity owner;

    public LensingSoundInstance(SoundEvent sound, LivingEntity owner, boolean looping) {
        super(sound, owner.getSoundSource(), owner.getRandom());

        this.owner = owner;
        this.looping = looping;
        this.delay = 0;
        this.volume = looping ? 0.35F : 1F;
        this.pitch = looping ? 1F : 1.125F;

        Vec3 position = LensingEntity.getBeamOrigin(owner, 1F);

        x = position.x;
        y = position.y;
        z = position.z;
    }

    @Override
    public void tick() {
        if (owner.isRemoved() || !owner.isAlive()) {
            stop();
            return;
        }

        Vec3 position = LensingEntity.getBeamOrigin(owner, 1F);

        x = position.x;
        y = position.y;
        z = position.z;
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
    }
}
