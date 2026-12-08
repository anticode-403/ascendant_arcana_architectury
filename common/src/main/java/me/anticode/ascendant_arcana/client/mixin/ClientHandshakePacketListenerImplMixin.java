package me.anticode.ascendant_arcana.client.mixin;

import me.anticode.ascendant_arcana.networking.ServerConfigHandshake;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.charset.StandardCharsets;

@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientHandshakePacketListenerImplMixin {
    @Shadow @Final private Connection connection;

    @Inject(method = "handleRequestCookie", at = @At("HEAD"), cancellable = true)
    private void sendServerConfig(ClientboundCookieRequestPacket clientboundCookieRequestPacket, CallbackInfo ci) {
        if (!ServerConfigHandshake.ID.equals(clientboundCookieRequestPacket.key()))
            return;

        ci.cancel();

        connection.send(new ServerboundCookieResponsePacket(ServerConfigHandshake.ID, ServerConfigHandshake.getResponse().getBytes(StandardCharsets.UTF_8)));
    }
}