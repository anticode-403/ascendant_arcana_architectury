package me.anticode.ascendant_arcana.api;

import net.minecraft.world.entity.Entity;

public interface EnchantedTrident {
    Entity ascendant_arcana$getStuckEntity();

    boolean ascendant_arcana$wasStuck();

    float ascendant_arcana$getStabTicks();

    int ascendant_arcana$getLoyaltyLevel();

    void ascendant_arcana$setClientStuckEntity(int stuck);

    void ascendant_arcana$stickEntity(Entity entity);
}
