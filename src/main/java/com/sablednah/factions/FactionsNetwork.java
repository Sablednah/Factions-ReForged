package com.sablednah.factions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Factions' optional client channel.
 *
 * <p>Two clientbound payloads, plain records on one {@code SimpleChannel}, which is how Forge
 * 1.20.1 carries them. {@code acceptMissingOr} on both sides is what makes it optional: a vanilla
 * client, or one without Factions, joins and simply never receives them.</p>
 *
 * <p><b>The send lives here on this line</b>, where the newer ones call Standards'
 * {@code Net.sendIfAble}. Standards' version of that method sends on Standards' own channel and
 * can only name Standards' own payloads, so ours needs the same guard over ours. Same name and
 * same answer, so the call sites read alike everywhere: it returns whether the payload went, and
 * a caller with a text fallback uses that.</p>
 */
public final class FactionsNetwork {

    public static final String VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Factions.MODID, "main"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

    /** Called from the mod constructor; Forge 47 registers channels then, not from an event. */
    public static void register() {
        CHANNEL.messageBuilder(FactionPanelPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buf) -> FactionPanelPayload.encode(buf, payload))
                .decoder(FactionPanelPayload::decode)
                .consumerMainThread((payload, context) -> {
                    com.sablednah.factions.client.FactionPanelData.accept(payload);
                    context.get().setPacketHandled(true);
                })
                .add();
        // The claims around the player, for a client that can draw them as geometry. The
        // particles stay for everybody else — see FactionBorders.sendGrid.
        CHANNEL.messageBuilder(ClaimsNearbyPayload.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buf) -> ClaimsNearbyPayload.encode(buf, payload))
                .decoder(ClaimsNearbyPayload::decode)
                .consumerMainThread((payload, context) -> {
                    com.sablednah.factions.client.ClaimGrid.accept(payload);
                    context.get().setPacketHandled(true);
                })
                .add();
    }

    /** Send it if this player's client has Factions; otherwise do nothing and say so. */
    public static boolean sendIfAble(ServerPlayer player, Object payload) {
        // The fake-player and connection checks are Standards' Net.listening, for its reasons.
        if (player.connection == null || player instanceof FakePlayer
                || !player.connection.connection.isConnected()
                || !CHANNEL.isRemotePresent(player.connection.connection)) {
            return false;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        return true;
    }

    private FactionsNetwork() {}
}
