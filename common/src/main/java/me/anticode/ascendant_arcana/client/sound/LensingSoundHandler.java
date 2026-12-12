package me.anticode.ascendant_arcana.client.sound;

import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.entity.LensingEntity;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import me.anticode.ascendant_arcana.sound.LensingSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public class LensingSoundHandler {
    private static final Map<ChannelKey, ChannelSound> activeSounds = new HashMap<>();
    private static final Map<ChannelKey, ChannelState> activeChannels = new HashMap<>();
    private static final float MIN_BEAM_PITCH = 1F;
    private static final float MAX_BEAM_PITCH = 1.8F;

    private static ClientLevel lastLevel;

    public static void tick(Minecraft client) {
        SoundManager manager = client.getSoundManager();

        if (lastLevel != client.level) {
            activeSounds.values().forEach(sound -> manager.stop(sound.instance()));
            activeSounds.clear();
            activeChannels.clear();
            lastLevel = client.level;
        }

        if (client.level == null) return;

        activeChannels.clear();

        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LensingEntity lensing) || lensing.isRemoved()) continue;
            if (!(lensing.getOwner() instanceof LivingEntity owner) || !owner.isAlive()) continue;

            int useId = ((CrossbowUserAccess) owner).ascendant_arcana$getCrossbowUseId();
            if (useId == 0) continue;

            ChannelKey key = new ChannelKey(owner, useId);
            boolean firing = lensing.isFiring();
            float damage = firing ? lensing.getBeamDamage() : 0F;
            float pitch = firing ? Mth.lerp(lensing.getDamageBuildup(), MIN_BEAM_PITCH, MAX_BEAM_PITCH) : 1F;

            activeChannels.merge(key, new ChannelState(firing, damage, pitch), (a, b) -> {
                if (a.firing() != b.firing()) return a.firing() ? a : b;
                if (a.damage() == b.damage()) return a.pitch() >= b.pitch() ? a : b;
                return a.damage() > b.damage() ? a : b;
            });
        }

        activeSounds.entrySet().removeIf(entry -> {
            ChannelState channelState = activeChannels.get(entry.getKey());

            if (channelState != null && channelState.firing() == entry.getValue().firing()) return false;

            manager.stop(entry.getValue().instance());
            return true;
        });

        activeChannels.forEach((key, state) -> {
            ChannelSound active = activeSounds.get(key);

            if (active != null) {
                active.instance().setPitch(state.pitch());
                return;
            }

            SoundEvent sound = state.firing() ? AArcanaSoundEvents.LENSING_BEAM.get() : AArcanaSoundEvents.LENSING_CHARGE.get();
            LensingSoundInstance instance = new LensingSoundInstance(sound, key.owner(), state.firing());

            instance.setPitch(state.pitch());

            manager.play(instance);
            activeSounds.put(key, new ChannelSound(instance, state.firing()));
        });
    }

    private record ChannelState(boolean firing, float damage, float pitch) {}

    private record ChannelKey(LivingEntity owner, int useId) {}

    private record ChannelSound(LensingSoundInstance instance, boolean firing) {}
}