package com.sablednah.factions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sablednah.factions.platform.PlaceGuard;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FABRIC LINES ONLY: {@link PlaceGuard}'s question, asked inside vanilla's own "is this position
 * in the world at all". That check already fails a {@code setBlock} cleanly, and hanging ours on
 * it costs one field read per block change rather than a callback object per block change.
 */
@Mixin(Level.class)
public abstract class LevelSetBlockMixin {

    @ModifyExpressionValue(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/world/level/Level;isOutsideBuildHeight(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean factions$refusePlacing(boolean outside, @Local(argsOnly = true) BlockPos pos,
            @Local(argsOnly = true) BlockState state) {
        return outside || PlaceGuard.refuses((Level) (Object) this, pos, state);
    }
}
