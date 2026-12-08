package me.anticode.ascendant_arcana.mixin;

import com.mojang.authlib.GameProfile;
import me.anticode.ascendant_arcana.networking.ServerConfigHandshake;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.charset.StandardCharsets;

@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class ServerLoginPacketListenerImplMixin {
    @Shadow @Final Connection connection;

    @Shadow public abstract void disconnect(Component reason);

    @Unique
    private static final int CONFIG_TIMEOUT = 200;

    @Unique
    private volatile boolean ascendant_arcana$configRequested;

    @Unique
    private boolean ascendant_arcana$configVerified;

    @Unique
    private int ascendant_arcana$configWaitTicks;

    @Unique
    private volatile String ascendant_arcana$configResponse;

    @Inject(method = "verifyLoginAndFinishConnectionSetup", at = @At("HEAD"), cancellable = true)
    private void verifyServerConfig(GameProfile gameProfile, CallbackInfo ci) {
        if (ascendant_arcana$configVerified) return;

        if (!connection.isConnected()) {
            ci.cancel();
            return;
        }

        if (!ascendant_arcana$configRequested) {
            ascendant_arcana$configRequested = true;
            connection.send(new ClientboundCookieRequestPacket(ServerConfigHandshake.ID));
            ci.cancel();
            return;
        }

        if (ascendant_arcana$configResponse == null) {
            if (++ascendant_arcana$configWaitTicks >= CONFIG_TIMEOUT) disconnect(Component.translatableWithFallback("disconnect.ascendant_arcana.config_timeout", "Ascendant Arcana could not verify your configuration."));

            ci.cancel();
            return;
        }

        Component error = ServerConfigHandshake.validate(ascendant_arcana$configResponse);

        if (error != null) {
            ci.cancel();
            disconnect(error);
            return;
        }

        ascendant_arcana$configVerified = true;
    }

    @Inject(method = "handleCookieResponse", at = @At("HEAD"), cancellable = true)
    private void receiveServerConfig(ServerboundCookieResponsePacket serverboundCookieResponsePacket, CallbackInfo ci) {
        if (!ServerConfigHandshake.ID.equals(serverboundCookieResponsePacket.key())) return;

        ci.cancel();

        if (!ascendant_arcana$configRequested || ascendant_arcana$configResponse != null) return;

        byte[] payload = serverboundCookieResponsePacket.payload();

        ascendant_arcana$configResponse = payload == null || payload.length > 64 ? "" : new String(payload, StandardCharsets.UTF_8);
    }
}