package com.sablednah.factions.mixin;

import com.sablednah.factions.platform.FabricHooks;

import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FABRIC 1.20.1 ONLY: NeoForge's {@code PlayerLoggedInEvent}, fired where it fires - at the end of
 * {@code placeNewPlayer}, once the player is in the world and has been sent the player list.
 *
 * <p>Fabric API 0.92 has no {@code ServerPlayerEvents.JOIN}, which the newer lines use at this same
 * point. Its {@code ServerPlayConnectionEvents.JOIN} is not a substitute: it fires before the
 * player is in the world, and the map layer is pushed for the world they are standing in.</p>
 */
@Mixin(PlayerList.class)
public abstract class PlayerListJoinMixin {

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void factions$joined(Connection connection, ServerPlayer player, CallbackInfo ci) {
        FabricHooks.playerJoined.accept(player);
    }
}
