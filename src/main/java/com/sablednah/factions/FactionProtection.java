package com.sablednah.factions;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Who may touch what, in whose land.
 *
 * <h2>Building and touching are different questions</h2>
 *
 * <p>An ally is somebody you have agreed not to fight, and usually somebody you want walking
 * through your front door. That is not the same as somebody who may take your walls down. The two
 * got answered together at first, which quietly made every alliance a demolition permit — so they
 * are separate now, and they default differently:</p>
 *
 * <ul>
 *   <li><b>Building and breaking: members only.</b> The original's default, and the safer one. An
 *       alliance is a diplomatic position, and diplomatic positions change; the blocks should not
 *       be hostage to the week somebody fell out.</li>
 *   <li><b>Interacting: members and allies.</b> Doors, buttons, levers, chests. An ally who cannot
 *       open your gate is an ally who stands outside it.</li>
 * </ul>
 *
 * <h2>Interaction is the protection that actually matters</h2>
 *
 * <p>Guarding block-breaking alone protects the walls and leaves everything behind them open. A
 * stranger who cannot mine your chest can still <em>open</em> it, which is the theft the claim was
 * bought to prevent — and can flip your levers, open your doors, and empty your furnaces on the
 * way out.</p>
 *
 * <p>So the rule is the blunt one: <b>right-clicking a block in somebody's claim does nothing.</b>
 * Not a list of protected materials, which is a list somebody has to maintain and which every
 * modded block is missing from by default. The original shipped exactly that list — door,
 * trapdoor, chest, furnace, dispenser, repeater — and it was already incomplete for vanilla by the
 * time anyone read it.</p>
 *
 * <p>The escape hatch it leaves is deliberate and dates back just as far: <b>pressure plates still
 * work</b>, because standing on one is not a right-click. A landowner who wants visitors puts a
 * plate outside the door. Protection you can deliberately open a hole in beats protection you have
 * to switch off.</p>
 */
public final class FactionProtection {

    /** Break, place, and anything else that changes the world's blocks. */
    public static boolean mayBuild(ServerPlayer player, ServerLevel level, BlockPos pos) {
        // The one deliberate hole in the protection, and the whole reason a standard is worth
        // planting: an enemy may take your flag. Without this the banner would be as unbreakable
        // as every other block you own, and the feature would be a decoration.
        //
        // Only a standard, only an enemy, and only where it stands — which is out in the open,
        // because a standard must see the sky. So the flag is defended by architecture and by
        // people, and never by being unbreakable.
        if (mayTakeStandard(player, level, pos)) {
            return true;
        }
        return may(player, level, pos, FactionsConfig.ALLIES_MAY_BUILD.get());
    }

    /** Whether this player is an enemy of whoever is flying a standard at this exact block. */
    public static boolean mayTakeStandard(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!FactionPower.Mode.of(FactionsConfig.POWER_MODE.get()).active()) {
            return false;
        }
        // ⚠ Before any block read. Another mod's claims check may ask about a chunk nobody has
        // loaded, and reading its block entity would load — or generate — it on the server thread.
        // An unloaded block is not a flag anybody is in the middle of taking.
        if (!level.isLoaded(pos)) {
            return false;
        }
        FactionStore store = FactionStore.get(level.getServer());
        String dim = FactionBridge.dimensionOf(level);

        // Your own flag is yours to take back wherever it is standing and whether or not anybody
        // registered it. Checked from the BLOCK rather than the registry, because a captured
        // standard planted in an enemy's land was otherwise an ordinary banner to us — protected,
        // unreclaimable, and silently doing nothing for anybody.
        Optional<String> named = FactionStandards.whoseStandardBlock(level, pos);
        Optional<FactionStore.Faction> claimant = store.of(player.getUUID());
        if (claimant.isPresent() && named.map(claimant.get().id()::equals).orElse(false)) {
            return true;
        }

        Optional<String> flying = store.standardAt(dim, pos);
        if (flying.isEmpty()) {
            return false;
        }
        Optional<FactionStore.Faction> mine = claimant;
        if (mine.isEmpty() || mine.get().id().equals(flying.get())) {
            return false;
        }

        // Taking back your OWN flag is always allowed, whatever the relation and whatever either
        // side has declared. Recovering your property is not an act of aggression, and without
        // this exception there is a lock: capture a faction's standard, and if either of you then
        // goes peaceful they can neither reclaim it nor raise another, for ever.
        if (store.standardOwnerAt(dim, pos).map(mine.get().id()::equals).orElse(false)) {
            return true;
        }

        // Otherwise the ordinary rules. Peaceful both ways: a faction that opted out of fighting
        // neither raids nor is raided, and its flag is part of that promise.
        Optional<FactionStore.Faction> theirs = store.byId(flying.get());
        if (mine.get().peaceful() || theirs.map(FactionStore.Faction::peaceful).orElse(false)) {
            return false;
        }
        return store.relation(mine.get().id(), flying.get()) == FactionStore.Relation.ENEMY;
    }

    /**
     * Blocks anybody may right-click in anybody's land: {@code #factions:public_interact}.
     *
     * <p><b>Ships empty.</b> A modpack that wants visitors walking through its gates adds
     * {@code #minecraft:fence_gates}; a server that never asked keeps exactly the protection it
     * had. The same hole as the pressure plate outside the door, opened by the pack author rather
     * than by every landowner — which is what an NPC-run camp needs, since nobody will ever log in
     * to place the plate.</p>
     */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> PUBLIC_INTERACT =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("factions",
                            "public_interact"));

    /** Whether the block here is one of those — asked before any ownership question. */
    public static boolean isPublic(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(PUBLIC_INTERACT);
    }

    /** Right-clicking: doors, buttons, containers, item frames. */
    public static boolean mayInteract(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!FactionsConfig.PROTECT_INTERACTION.get()) {
            return true;
        }
        return may(player, level, pos, FactionsConfig.ALLIES_MAY_INTERACT.get());
    }

    /**
     * Picking a ripe crop with a right-click: the one break an ally may make.
     *
     * <p>Its own switch rather than {@link #mayInteract}, deliberately. With
     * {@code protectInteraction} off, everybody may right-click everything — and a door anybody can
     * open is a different promise from a field anybody can strip. So this asks only "member or
     * ally", whatever the interaction rules say.</p>
     */
    public static boolean mayHarvest(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return FactionsConfig.ALLIES_MAY_HARVEST.get() && may(player, level, pos, true);
    }

    private static boolean may(ServerPlayer player, ServerLevel level, BlockPos pos,
            boolean alliesToo) {
        FactionStore store = FactionStore.get(level.getServer());
        Optional<String> owner = store.ownerOf(FactionBridge.dimensionOf(level),
                pos.getX() >> 4, pos.getZ() >> 4);
        if (owner.isEmpty()) {
            return true; // wilderness belongs to nobody and is defended by nobody
        }
        // Staff who have deliberately turned the override on. NOT an operator check: an always-on
        // override means every op spends every session able to break somebody's base by accident.
        // See FactionBypass — it is a state you enter, and it is dropped when you log out.
        if (FactionBypass.isActive(player.getUUID())) {
            return true;
        }
        Optional<FactionStore.Faction> mine = store.of(player.getUUID());
        if (mine.isEmpty()) {
            return false;
        }
        String id = mine.get().id();
        if (id.equals(owner.get())) {
            return true;
        }
        return alliesToo
                && store.relation(id, owner.get()) == FactionStore.Relation.ALLY;
    }

    /**
     * Where a bucket in this hand would pour, or would scoop from, if that is land this player may
     * not change. Null when there is nothing to refuse.
     *
     * <p>⚠ <b>A bucket never places through a block click.</b> Refusing the click on the block does
     * not stop it: the client follows with "use the item in my hand", and the bucket then looks
     * along the player's nose for itself. No loader has a placement event for it either, so until
     * 1.13.2 anybody could empty lava into anybody's claim. Found by the self-test's fake player,
     * and the aim below is the bucket's own, not a guess at it.</p>
     */
    public static BlockPos bucketTrespass(ServerPlayer player, ServerLevel level,
            net.minecraft.world.item.ItemStack held) {
        if (!(held.getItem() instanceof net.minecraft.world.item.BucketItem)) {
            return null;
        }
        boolean empty = held.is(net.minecraft.world.item.Items.BUCKET);
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.BlockHitResult hit = level.clip(
                new net.minecraft.world.level.ClipContext(eye,
                        eye.add(player.getViewVector(1.0F).scale(player.blockInteractionRange())),
                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                        empty ? net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY
                                : net.minecraft.world.level.ClipContext.Fluid.NONE,
                        player));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return null;
        }
        // Filling takes the block looked at; emptying goes in front of it, or into it when it can
        // be waterlogged.
        BlockPos target = empty || level.getBlockState(hit.getBlockPos()).getBlock()
                instanceof net.minecraft.world.level.block.LiquidBlockContainer
                ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        return com.sablednah.standards.api.groups.Claims.mayModify(player, level, target)
                ? null : target;
    }

    private FactionProtection() {}
}
