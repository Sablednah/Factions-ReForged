package com.sablednah.factions.client;


import com.sablednah.factions.ClaimsNearbyPayload;
import com.sablednah.factions.FactionPanelPayload;
import com.sablednah.factions.Factions;
import com.sablednah.factions.FactionsNetwork;
import com.sablednah.standards.api.actions.Actions;
import com.sablednah.standards.client.panels.Panels;

import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraftforge.fml.config.ModConfig;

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

        ForgeConfigRegistry.INSTANCE.register(Factions.MODID, ModConfig.Type.CLIENT,
                FactionsClientConfig.SPEC);

        // The receiving half of FactionsNetwork. 1.20.1: an id and a byte buffer, handled on the
        // NETTY thread, so decode here while the buffer is live and hand the result to the client
        // thread, which is where the newer API runs its handlers.
        ClientPlayNetworking.registerGlobalReceiver(FactionsNetwork.PANEL,
                (client, handler, buf, reply) -> {
                    FactionPanelPayload payload = FactionsNetwork.readPanel(buf);
                    client.execute(() -> FactionPanelData.accept(payload));
                });
        ClientPlayNetworking.registerGlobalReceiver(FactionsNetwork.CLAIMS,
                (client, handler, buf, reply) -> {
                    ClaimsNearbyPayload payload = FactionsNetwork.readClaims(buf);
                    client.execute(() -> ClaimGrid.accept(payload));
                });

        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_TRANSLUCENT.register(
                FactionsClient::onRenderLevel);
        onRegisterKeys();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClaimGrid.onLoggingOut();
            FactionPanelData.forget();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> onClientTick());
    }

    private static ClaimBorderRenderer borders;

    /**
     * The border, after everything translucent so it shows through water rather than under it.
     *
     * <p>The newer lines reach vanilla's debug gizmos instead; see {@link ClaimBorderRenderer}.</p>
     */
    private static void onRenderLevel(
            net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext context) {
        if (borders == null) {
            borders = new ClaimBorderRenderer(net.minecraft.client.Minecraft.getInstance());
        }
        borders.render(context.matrixStack().last(), context.camera().getPosition());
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
        KeyBindingHelper.registerKeyBinding(BORDER_KEY);
    }

    private static final net.minecraft.client.KeyMapping BORDER_KEY =
            new net.minecraft.client.KeyMapping("key.factions.border",
                    com.mojang.blaze3d.platform.InputConstants.KEY_APOSTROPHE,
                    // 1.21.1 names a category by its translation key, spelled as 1.21.11 derives
                    // it from an id so the lang file is the same on every line.
                    "key.category." + Factions.MODID + ".main");

    private static void onClientTick() {
        while (BORDER_KEY.consumeClick()) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.getConnection() != null) {
                mc.getConnection().sendCommand("f borders");
            }
        }
    }
}
