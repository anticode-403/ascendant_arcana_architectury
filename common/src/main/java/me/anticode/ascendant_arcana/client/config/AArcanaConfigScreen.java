package me.anticode.ascendant_arcana.client.config;

import me.anticode.ascendant_arcana.config.*;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.gui.DefaultGuiProviders;
import me.shedaniel.autoconfig.gui.DefaultGuiTransformers;
import me.shedaniel.autoconfig.gui.registry.*;
import me.shedaniel.autoconfig.gui.registry.api.GuiRegistryAccess;
import me.shedaniel.autoconfig.util.Utils;
import me.shedaniel.clothconfig2.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Modifier;
import java.util.*;

public class AArcanaConfigScreen {
    private static final String PREFIX = "text.autoconfig.ascendant_arcana";

    public static Screen create(Screen parent) {
        var clientHolder = AutoConfig.getConfigHolder(ClientConfigWrapper.class);
        var serverHolder = AutoConfig.getConfigHolder(ServerConfigWrapper.class);

        ConfigBuilder builder = ConfigBuilder.create().setParentScreen(parent).setTitle(Component.translatable(PREFIX + ".title")).setSavingRunnable(() -> {
                    clientHolder.save();
                    serverHolder.save();
                });

        ConfigCategory client = builder.getOrCreateCategory(Component.translatable(PREFIX + ".category.client"));

        ConfigCategory server = builder.getOrCreateCategory(Component.translatable(PREFIX + ".category.server"));

        server.addEntry(builder.entryBuilder().startTextDescription(Component.translatable(PREFIX + ".restart_warning")).build());

        addEntries(client, clientHolder.getConfig().clientConfig, new ClientConfig(), ClientConfigWrapper.class, "clientConfig", false);

        addEntries(server, serverHolder.getConfig().server, new ServerConfig(), ServerConfigWrapper.class, "server", true);

        return builder.build();
    }

    private static void addEntries(ConfigCategory category, ConfigData config, ConfigData defaults, Class<? extends ConfigData> wrapper, String name, boolean requiresRestart) {
        try {
            defaults.validatePostLoad();
        } catch (ConfigData.ValidationException e) {
            throw new IllegalStateException(e);
        }

        GuiRegistryAccess registry = new ComposedGuiRegistryAccess(AutoConfig.getGuiRegistry(wrapper), DefaultGuiTransformers.apply(DefaultGuiProviders.apply(new GuiRegistry())), new DefaultGuiRegistryAccess());

        for (var field : config.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers()))
                continue;

            String key = PREFIX + ".option." + name + "." + field.getName();

            for (var entry : registry.getAndTransform(key, field, config, defaults, registry)) {
                entry.setRequiresRestart(requiresRestart);

                if (requiresRestart && Minecraft.getInstance().level != null) entry.setEditable(false);

                category.addEntry(entry);
            }
        }
    }

    public static void initialize() {
        AutoConfig.getGuiRegistry(ServerConfigWrapper.class).registerTypeProvider((key, field, config, defaults, registry) -> {
            Map<String, Integer> values = Utils.getUnsafely(field, config);
            Map<String, Integer> defaultValues = Utils.getUnsafely(field, defaults);

            return Collections.singletonList(ConfigEntryBuilder.create().startStrList(Component.translatable(key), mapToList(values)).setDefaultValue(() -> mapToList(defaultValues)).setErrorSupplier(AArcanaConfigScreen::validateMapEntries).setSaveConsumer(entries -> Utils.setUnsafely(field, config, listToMap(entries))).requireRestart().build());
        }, Map.class);
    }

    private static List<String> mapToList(Map<String, Integer> map) {
        return map.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry -> entry.getKey() + "=" + entry.getValue()).toList();
    }

    private static Map<String, Integer> listToMap(List<String> entries) {
        Map<String, Integer> map = new HashMap<>();

        for (String entry : entries) {
            String[] split = entry.split("=", 2);
            String key = split[0].trim();
            int value = Integer.parseInt(split[1].trim());

            map.put(key, value);
        }

        return map;
    }

    private static Optional<Component> validateMapEntries(List<String> entries) {
        Set<String> keys = new HashSet<>();

        for (String entry : entries) {
            String[] split = entry.split("=", 2);

            if (split.length != 2) return Optional.of(Component.literal("Expected namespace:item=value"));

            String key = split[0].trim();

            if (key.isEmpty() || ResourceLocation.tryParse(key) == null) return Optional.of(Component.literal("Invalid item identifier: " + key));

            if (!keys.add(key)) return Optional.of(Component.literal("Duplicate item identifier: " + key));

            try {
                Integer.parseInt(split[1].trim());
            } catch (NumberFormatException e) {
                return Optional.of(Component.literal("Invalid capacity value"));
            }
        }

        return Optional.empty();
    }
}