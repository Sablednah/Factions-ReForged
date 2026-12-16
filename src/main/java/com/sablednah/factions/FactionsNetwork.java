package com.sablednah.factions;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Factions' optional client channels: two clientbound payloads.
 *
 * <p>FABRIC 1.20.1: Fabric API 0.92 predates payload types. A channel is an id and a byte buffer,
 * declared by the client's {@code registerGlobalReceiver} ({@code FactionsClient}), so there is
 * nothing to register here. A vanilla client never declares them.</p>
 *
 * <p><b>The send lives here on this line</b>, where the newer ones call Standards'
 * {@code Net.sendIfAble}. Standards' version of that method can only encode Standards' own
 * payloads here, so ours needs the same guard over ours. Same name and same answer, so the call
 * sites read alike everywhere: it returns whether the payload went, and a caller with a text
 * fallback uses that.</p>
 */
public final class FactionsNetwork {

    public static final ResourceLocation PANEL =
            new ResourceLocation(Factions.MODID, "panel");
    public static final ResourceLocation CLAIMS =
            new ResourceLocation(Factions.MODID, "claims_nearby");

    /** Send it if this player's client has Factions; otherwise do nothing and say so. */
    public static boolean sendIfAble(ServerPlayer player, Object payload) {
        ResourceLocation channel = payload instanceof FactionPanelPayload ? PANEL : CLAIMS;
        // The fake-player and connection checks are Standards' Net.listening, for its reasons.
        if (player.connection == null
                || player instanceof net.fabricmc.fabric.api.entity.FakePlayer
                || !player.connection.isAcceptingMessages()
                || !ServerPlayNetworking.canSend(player, channel)) {
            return false;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        if (payload instanceof FactionPanelPayload panel) {
            FactionPanelPayload.encode(buf, panel);
        } else {
            ClaimsNearbyPayload.encode(buf, (ClaimsNearbyPayload) payload);
        }
        ServerPlayNetworking.send(player, channel, buf);
        return true;
    }

    /** For the client's receivers, which are in another package. */
    public static FactionPanelPayload readPanel(FriendlyByteBuf buf) {
        return FactionPanelPayload.decode(buf);
    }

    public static ClaimsNearbyPayload readClaims(FriendlyByteBuf buf) {
        return ClaimsNearbyPayload.decode(buf);
    }

    private FactionsNetwork() {}
}
