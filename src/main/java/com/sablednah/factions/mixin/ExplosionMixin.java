package com.sablednah.factions.mixin;

import java.util.List;

import com.sablednah.factions.platform.FabricHooks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FABRIC LINES ONLY: NeoForge's {@code ExplosionEvent.Detonate}. Fabric API has no explosion
 * event. This is the list of blocks vanilla has decided to break (and to set alight), edited
 * before it uses it; the entity half is never touched.
 */
@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {

    @Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
    private void factions$stopAtTheFence(CallbackInfoReturnable<List<BlockPos>> cir) {
        FabricHooks.explosion.accept(this, cir.getReturnValue());
    }
}
