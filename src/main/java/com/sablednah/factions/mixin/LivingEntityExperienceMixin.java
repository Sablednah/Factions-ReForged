package com.sablednah.factions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.sablednah.factions.platform.FabricHooks;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FABRIC LINES ONLY: NeoForge's {@code LivingExperienceDropEvent}. Fabric API says who died and not
 * what they were worth. The value is read on its way past and never changed.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityExperienceMixin {

    @Shadow
    protected Player lastHurtByPlayer;

    @ModifyExpressionValue(method = "dropExperience", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)I"))
    private int factions$experienceDropped(int amount) {
        FabricHooks.experience.accept(lastHurtByPlayer, amount);
        return amount;
    }
}
