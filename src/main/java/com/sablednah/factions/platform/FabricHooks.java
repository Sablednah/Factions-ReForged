package com.sablednah.factions.platform;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Where Factions' Fabric mixins hand off. FABRIC LINES ONLY.
 *
 * <p>Each slot stands in for one NeoForge event that Fabric API does not have, and is filled by
 * {@code FactionsEvents.register()} or {@code FactionsClient}. Plain {@code Object}s and nothing
 * imported but {@code java.util}, for the reason Standards' {@code VanishGate} gives: a mixin's
 * class loads while the game is still being transformed, and whatever it names loads with it.</p>
 */
public final class FabricHooks {

    /** {@code ExplosionEvent.Detonate}: (explosion, the mutable list of blocks it will break). */
    public static volatile BiConsumer<Object, List<?>> explosion = (explosion, blocks) -> {};

    /** {@code LivingExperienceDropEvent}: (the dying entity, the experience it is worth). */
    public static volatile BiConsumer<Object, Integer> experience = (entity, amount) -> {};

    /** CLIENT. {@code RegisterDebugRenderersEvent}: the Minecraft instance in, a renderer out. */
    public static volatile Function<Object, Object> debugRenderer = minecraft -> null;

    private FabricHooks() {}
}
