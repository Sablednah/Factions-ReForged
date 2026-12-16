package com.sablednah.factions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.sablednah.factions.platform.PlaceGuard;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FABRIC LINES ONLY: opens and closes {@link PlaceGuard}'s window around an item being used. */
@Mixin(ItemStack.class)
public abstract class ItemStackUseOnMixin {

    @WrapOperation(method = "useOn", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/Item;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult factions$guardPlacing(Item item, UseOnContext context,
            Operation<InteractionResult> original) {
        return PlaceGuard.during((ItemStack) (Object) this, context,
                () -> original.call(item, context));
    }
}
