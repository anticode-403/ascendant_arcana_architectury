package me.anticode.ascendant_arcana.neoforge.api;

import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

public interface LootPoolAccess {
    LootPoolEntryContainer[] getEntries();
}
