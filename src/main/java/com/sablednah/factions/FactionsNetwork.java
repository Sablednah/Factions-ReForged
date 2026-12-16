package com.sablednah.factions;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Factions' optional client channel: two clientbound payloads.
 *
 * <p>FABRIC LINE: the payload <b>types</b>, registered on both sides from the common entrypoint.
 * The receivers are the client entrypoint's, so no client class is named from code a dedicated
 * server runs. There is no {@code optional()} as on NeoForge, because Fabric has no required
 * channels: a vanilla client never declares these. Every send still goes through Standards'
 * {@code Net.sendIfAble}, which asks first.</p>
 */
public final class FactionsNetwork {

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(FactionPanelPayload.TYPE, FactionPanelPayload.CODEC);
        // The claims around the player, for a client that can draw them as geometry. The
        // particles stay for everybody else — see FactionBorders.sendGrid.
        PayloadTypeRegistry.clientboundPlay().register(ClaimsNearbyPayload.TYPE, ClaimsNearbyPayload.CODEC);
    }

    private FactionsNetwork() {}
}
