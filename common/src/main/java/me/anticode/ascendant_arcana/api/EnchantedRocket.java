package me.anticode.ascendant_arcana.api;

import net.minecraft.world.item.ItemStack;

public interface EnchantedRocket {
    void ascendant_arcana$setRocketryStatus(boolean status);

    void asecndant_arcana$setDamageMultiplier(float multiplier);

    void ascendant_arcana$setWeaponItem(ItemStack weapon);

    ItemStack ascendant_arcana$getWeaponItem();
}
