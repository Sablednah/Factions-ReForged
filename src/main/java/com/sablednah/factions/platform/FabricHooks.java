package com.sablednah.factions.platform;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Where Factions' Fabric mixins hand off. FABRIC LINES ONLY.
 *
 * <p>Each slot stands in for one NeoForge event that Fabric API does not have, and is filled by
 * {@code FactionsEvents.register()} or {@code FactionsClient}. Plain {@code Object}s and nothing
 * imported but {@code java.util}, for the reason Standards' {@code VanishGate} gives: a mixin's
 * class loads while the game is still being transformed, and whatever it names loads with it.</p>
 */
public final class FabricHooks {

    /** {@code ExplosionEvent.Detonate}: (level, explosion, the mutable list of blocks it will break). */
    public static volatile ExplosionBlocks explosion = (level, explosion, blocks) -> {};

    @FunctionalInterface
    public interface ExplosionBlocks {
        void edit(Object level, Object explosion, List<?> blocks);
    }

    /** {@code LivingExperienceDropEvent}: (the player who last hit it, or null, and what it is worth). */
    public static volatile BiConsumer<Object, Integer> experience = (killer, amount) -> {};

    /** {@code PlayerLoggedInEvent}: Fabric API 0.92 has no {@code ServerPlayerEvents.JOIN}. */
    public static volatile Consumer<Object> playerJoined = player -> {};

    private FabricHooks() {}
}
