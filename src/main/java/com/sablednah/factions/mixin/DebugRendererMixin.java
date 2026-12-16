package com.sablednah.factions.mixin;

import java.util.List;

import com.sablednah.factions.platform.FabricHooks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FABRIC LINES ONLY, CLIENT: NeoForge's {@code RegisterDebugRenderersEvent}, at the same moment.
 * It is the way into a {@code GizmoCollector}; see {@code ClaimBorderRenderer} for why that is
 * worth a mixin.
 */
@Mixin(DebugRenderer.class)
public abstract class DebugRendererMixin {

    @Shadow
    @Final
    private List<DebugRenderer.SimpleDebugRenderer> renderers;

    @Inject(method = "refreshRendererList", at = @At("TAIL"))
    private void factions$addBorders(CallbackInfo ci) {
        if (FabricHooks.debugRenderer.apply(Minecraft.getInstance())
                instanceof DebugRenderer.SimpleDebugRenderer ours) {
            renderers.add(ours);
        }
    }
}
