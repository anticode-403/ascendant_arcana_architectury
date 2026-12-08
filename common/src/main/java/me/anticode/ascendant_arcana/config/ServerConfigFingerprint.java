package me.anticode.ascendant_arcana.config;

import com.google.gson.*;
import me.shedaniel.autoconfig.AutoConfig;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

public class ServerConfigFingerprint {
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static String startupFingerprint;

    public static void initialize() {
        startupFingerprint = generate();
    }

    public static String getStartupFingerprint() {
        return startupFingerprint;
    }

    public static boolean requiresRestart() {
        return !startupFingerprint.equals(generate());
    }

    public static String generate() {
        ServerConfig config = AutoConfig.getConfigHolder(ServerConfigWrapper.class).getConfig().server;

        String json = GSON.toJson(sort(GSON.toJsonTree(config)));

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(json.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonElement sort(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject result = new JsonObject();

            element.getAsJsonObject().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> result.add(entry.getKey(), sort(entry.getValue())));

            return result;
        }

        if (element.isJsonArray()) {
            JsonArray result = new JsonArray();

            for (JsonElement child : element.getAsJsonArray()) {
                result.add(sort(child));
            }

            return result;
        }

        return element;
    }
}