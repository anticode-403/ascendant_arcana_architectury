package me.anticode.ascendant_arcana.relics;

import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.mojang.serialization.JsonOps;
import dev.architectury.registry.CreativeTabRegistry;
import io.netty.buffer.Unpooled;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaItems;
import me.anticode.ascendant_arcana.item.RelicItem;
import me.anticode.ascendant_arcana.networking.RelicRegistrySync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.util.*;
import java.util.function.Supplier;

public class RelicRegistry {
    static Map<ResourceLocation, RelicEntry> registrations = new HashMap<>();

    public static void register(ResourceLocation id, RelicEntry entry) {
        registrations.put(id, entry);
    }

    public static Map<ResourceLocation, RelicEntry> getAll() {
        return new HashMap<>(registrations);
    }

    public static RelicEntry get(ResourceLocation id) {
        return registrations.get(id);
    }

    public static ResourceLocation getId(RelicEntry relicEntry) {
        Optional<Map.Entry<ResourceLocation, RelicEntry>> entry = registrations.entrySet().stream().filter(e -> e.getValue().equals(relicEntry)).findFirst();
        return entry.map(Map.Entry::getKey).orElse(null);
    }

    public static void createCreativeTab() {
        CreativeTabRegistry.modify(AscendantArcana.ASCENDANT_ARCANA_TAB, (flags, output, permissions) -> {
            for (RelicEntry relicType : registrations.values()) {
                for (int strength = 1; strength <= 5; strength++) {
                    ItemStack relic = new ItemStack(AArcanaItems.RELIC.get());
                    RelicItem.writeRelicData(relic, relicType, strength);
                    output.accept(relic);
                }
            }
        });
    }

    public static void loadRelics(ResourceManager resourceManager) {
        for (Map.Entry<ResourceLocation, Resource> entry : resourceManager.listResources("relics", fileName -> fileName.getPath().endsWith(".json")).entrySet()) {
            try {
                JsonReader reader = new JsonReader(new InputStreamReader(entry.getValue().open()));
                String id = entry.getKey().toString().replace("relics/", "");
                id = id.substring(0, id.lastIndexOf('.'));
                registrations.put(ResourceLocation.tryParse(id), RelicEntry.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).resultOrPartial().get());
            } catch (Exception e) {
                System.err.println("Failed to parse: " + entry.getKey());
                e.printStackTrace();
            }
        }
    }

    public static RelicRegistrySync toNetwork() {
        return new RelicRegistrySync(registrations);
    }

    public static void fromNetwork(RelicRegistrySync packet) {
        registrations = packet.registrations();
    }
}
