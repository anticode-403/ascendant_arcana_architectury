package me.anticode.ascendant_arcana.client.sound;

import me.anticode.ascendant_arcana.api.CrossbowUserAccess;
import me.anticode.ascendant_arcana.entity.LensingEntity;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import me.anticode.ascendant_arcana.sound.LensingSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public class LensingSoundHandler {
    private static final Map<ChannelKey, ChannelSound> activeSounds = new HashMap<>();
    private static final Map<ChannelKey, Boolean> activeChannels = new HashMap<>();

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
            activeChannels.merge(key, lensing.isFiring(), (a, b) -> a || b);
        }

        activeSounds.entrySet().removeIf(entry -> {
            Boolean firing = activeChannels.get(entry.getKey());

            if (firing != null && firing == entry.getValue().firing()) return false;

            manager.stop(entry.getValue().instance());
            return true;
        });

        activeChannels.forEach((key, firing) -> {
            if (activeSounds.containsKey(key)) return;

            SoundEvent sound = firing ? AArcanaSoundEvents.LENSING_BEAM.get() : AArcanaSoundEvents.LENSING_CHARGE.get();
            LensingSoundInstance instance = new LensingSoundInstance(sound, key.owner(), firing);

            manager.play(instance);
            activeSounds.put(key, new ChannelSound(instance, firing));
        });
    }

    private record ChannelKey(LivingEntity owner, int useId) {}

    private record ChannelSound(LensingSoundInstance instance, boolean firing) {}
}