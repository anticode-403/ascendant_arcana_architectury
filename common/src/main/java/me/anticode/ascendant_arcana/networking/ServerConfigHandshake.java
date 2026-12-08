package me.anticode.ascendant_arcana.networking;

import me.anticode.ascendant_arcana.config.ServerConfigFingerprint;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class ServerConfigHandshake {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("ascendant_arcana", "config_check");

    public static final String RESTART_REQUIRED = "restart_required";

    public static String getResponse() {
        return ServerConfigFingerprint.requiresRestart() ? RESTART_REQUIRED : ServerConfigFingerprint.getStartupFingerprint();
    }

    public static Component validate(String fingerprint) {
        if (ServerConfigFingerprint.requiresRestart()) {
            return Component.translatableWithFallback("disconnect.ascendant_arcana.server_config_restart", "The server's Ascendant Arcana config requires a restart.");
        }

        if (fingerprint.isEmpty()) {
            return Component.translatableWithFallback("disconnect.ascendant_arcana.config_timeout", "Ascendant Arcana could not verify your config.");
        }

        if (fingerprint.equals(RESTART_REQUIRED)) {
            return Component.translatableWithFallback("disconnect.ascendant_arcana.config_restart", "You have modified your Ascendant Arcana config. Please restart Minecraft.");
        }

        if (!ServerConfigFingerprint.getStartupFingerprint().equals(fingerprint)) {
            return Component.translatableWithFallback("disconnect.ascendant_arcana.config_mismatch", "Your Ascendant Arcana config does not match the server's config.");
        }

        return null;
    }
}