package me.anticode.ascendant_arcana.sound;

import me.anticode.ascendant_arcana.entity.CoinEntity;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class CoinSoundInstance extends AbstractTickableSoundInstance {
    private final CoinEntity coin;

    public CoinSoundInstance(CoinEntity coin) {
        super(AArcanaSoundEvents.COIN_SPIN.get(), SoundSource.PLAYERS, RandomSource.create());

        this.coin = coin;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.25F;
        this.pitch = 1.0F;
        this.relative = false;
        this.attenuation = SoundInstance.Attenuation.LINEAR;

        updatePosition();
    }

    @Override
    public void tick() {
        if (coin.isRemoved() || coin.level() != Minecraft.getInstance().level) {
            stop();
            return;
        }

        updatePosition();
    }

    private void updatePosition() {
        this.x = coin.getX();
        this.y = coin.getY() + coin.getBbHeight() / 2.0;
        this.z = coin.getZ();
    }
}