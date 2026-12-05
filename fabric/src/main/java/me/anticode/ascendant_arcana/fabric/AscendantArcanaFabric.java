package me.anticode.ascendant_arcana.fabric;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaLootInjector;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;

public final class AscendantArcanaFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // This code runs as soon as Minecraft is in a mod-load-ready state.
        // However, some things (like resources) may still be uninitialized.
        // Proceed with mild caution.

        // Run our common setup.
        AscendantArcana.initialize();

        ServerLifecycleEvents.SERVER_STARTING.register((minecraftServer) -> {
            RelicRegistry.loadRelics(minecraftServer.getResourceManager());
        });

        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(((serverPlayer, b) -> NetworkManager.sendToPlayer(serverPlayer, RelicRegistry.toNetwork())));

        LootTableEvents.MODIFY.register(((resourceKey, builder, lootTableSource, provider) -> {
            ResourceLocation resourceLocation = resourceKey.location();

            if (lootTableSource.isBuiltin()) {
                LootPoolSingletonContainer.Builder<?> entry = AArcanaLootInjector.createSpecialRelicEntry(resourceLocation);

                if (entry != null) {
                    builder.modifyPools(pool -> pool.add(entry));
                }
            }

            if (AArcanaLootInjector.shouldModify(resourceLocation)) {
                AArcanaLootInjector.buildInjectedPools(resourceLocation, builder.build()).forEach(builder::withPool);
            }
        }));
    }
}
