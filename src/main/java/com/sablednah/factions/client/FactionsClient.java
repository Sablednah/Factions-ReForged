package com.sablednah.factions.client;


import com.sablednah.factions.ClaimsNearbyPayload;
import com.sablednah.factions.FactionPanelPayload;
import com.sablednah.factions.Factions;
import com.sablednah.factions.platform.FabricHooks;
import com.sablednah.standards.api.actions.Actions;
import com.sablednah.standards.client.panels.Panels;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.neoforged.fml.config.ModConfig;

/**
 * Factions' client half — one screen, and nothing a dedicated server may load.
 *
 * <p>Nothing here is load-bearing. With this class absent, {@code /f panel} prints the same facts
 * as text and every other command is unchanged, which is the rule the whole client half of this
 * pair is built on.</p>
 */
public class FactionsClient implements ClientModInitializer {

    /** FABRIC LINE: the {@code client} entrypoint, where NeoForge has a second {@code @Mod}. */
    @Override
    public void onInitializeClient() {
        // The panel button toggles a pane on the inventory screen rather than opening a screen, so
        // it registers a HANDLER rather than a screen: "make one and show it" cannot express an
        // second press putting it away. Guarded because Standards is a hard dependency but an
        // older one has no handler seam, and that should cost a button rather than the mod.
        // No event handlers of our own: the pane draws nothing until Standards hands it a
        // rectangle, and Standards owns every screen event it needs. One place to look for "what
        // draws on the inventory screen", which is the entire point of the seam.
        try {
            Panels.register(FactionPanel.ID, Panels.Area.LEFT, FactionPanel.INSTANCE);
            Actions.registerHandler(FactionPanel.ID, FactionPanel::toggle);
            // ...and the bar lights the button while the pane is open. The server cannot answer
            // this one — whether a pane is showing is not a fact it has — so the client claims the
            // question. Without it the panel button would be the only toggle on the bar that never
            // shows its own state.
            Actions.registerClientState(FactionPanel.ID, FactionPanel::isOpen);
        } catch (LinkageError e) {
            Factions.LOGGER.info("Factions: Standards has no panel seam; the panel button will "
                    + "send its command and print as text instead ({})",
                    e.getClass().getSimpleName());
        }
        // The handler still asks the server with the same "f panel" a vanilla client sends, and
        // draws only what comes back — so the two paths are the same command, differing only in
        // whether anybody was listening for the answer.

        ConfigRegistry.INSTANCE.register(Factions.MODID, ModConfig.Type.CLIENT,
                FactionsClientConfig.SPEC);

        // The receiving half of FactionsNetwork; the types themselves are registered from common code.
        ClientPlayNetworking.registerGlobalReceiver(FactionPanelPayload.TYPE,
                (payload, context) -> FactionPanelData.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(ClaimsNearbyPayload.TYPE,
                (payload, context) -> ClaimGrid.accept(payload));

        onRegisterDebugRenderers();
        onRegisterKeys();
        // After the client config has loaded, which this entrypoint may be too early for.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> ShaderPackCompat.install());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClaimGrid.onLoggingOut();
            FactionPanelData.forget();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> onClientTick());
    }

    /**
     * ⚠ Registered as a DEBUG renderer, which is not what it sounds like.
     *
     * <p>It is the only way into a {@code GizmoCollector} — vanilla's line and rect primitives
     * throw without one — and a mod-registered renderer is added unconditionally and ticked every
     * frame with no F3 gate. See {@link ClaimBorderRenderer} for why borrowing vanilla's own
     * primitives matters on the one surface in this mod that draws in the world.</p>
     */
    private static void onRegisterDebugRenderers() {
        FabricHooks.debugRenderer = minecraft ->
                new ClaimBorderRenderer((net.minecraft.client.Minecraft) minecraft);
    }

    /**
     * Bound to {@code '} by default, and the key runs the COMMAND.
     *
     * <p>⚠ <b>The default binding is the owner's call, made after using it.</b> The standing rule
     * is that a mod claiming a key on install is how conflicts start, and this shipped unbound
     * because of it — which meant the feature had a keybind nobody had ever pressed, and a broken
     * one at that. Apostrophe is not a vanilla binding, it is next to the hand already on the
     * movement keys, and a border display is checked often enough that "go and bind it first" is
     * the wrong toll. Anybody it does collide with re-binds it in one screen; nobody re-binds a
     * key they never learned existed.</p>
     *
     * <p>The other half is not a preference: a key that toggled the grid locally would be a second
     * source of truth about whether borders are on, which is exactly how a button and a command
     * come to disagree. This sends {@code f borders}, so the server decides and a vanilla client
     * typing it gets the same answer in particles.</p>
     *
     * <p>⚠ And it is {@code borders}, plural, because <b>a brigadier literal is not a prefix
     * match</b>. This sent {@code f border} for its whole life and could not have worked; the key
     * was unbound then, so nothing had ever pressed it. The command now answers to both.</p>
     */
    private static void onRegisterKeys() {
        KeyMappingHelper.registerKeyMapping(BORDER_KEY);
    }

    // FABRIC LINE: the category is registered with vanilla, which is how it gets a place in the
    // controls list. NeoForge does that itself.
    private static final net.minecraft.client.KeyMapping BORDER_KEY =
            new net.minecraft.client.KeyMapping("key.factions.border",
                    com.mojang.blaze3d.platform.InputConstants.KEY_APOSTROPHE,
                    net.minecraft.client.KeyMapping.Category.register(
                            net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                    Factions.MODID, "main")));

    private static void onClientTick() {
        while (BORDER_KEY.consumeClick()) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.getConnection() != null) {
                mc.getConnection().sendCommand("f borders");
            }
        }
    }
}
