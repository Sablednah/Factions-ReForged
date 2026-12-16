package com.sablednah.factions.mixin;

import com.sablednah.factions.platform.FabricHooks;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FABRIC LINES ONLY: NeoForge's {@code ExplosionEvent.Detonate}. Fabric API has no explosion
 * event. This is the list of blocks vanilla has decided to break (and to set alight), edited
 * before it uses it; the entity half is never touched.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {

    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private ObjectArrayList<BlockPos> toBlow;

    @Inject(method = "explode", at = @At("RETURN"))
    private void factions$stopAtTheFence(CallbackInfo ci) {
        FabricHooks.explosion.edit(level, this, toBlow);
    }
}
