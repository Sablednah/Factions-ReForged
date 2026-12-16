package com.sablednah.factions;

import java.util.Optional;

import com.sablednah.standards.api.groups.Claims;
import com.sablednah.standards.neoforge.Feedback;
import com.sablednah.standards.neoforge.Lang;

import com.sablednah.factions.platform.FabricHooks;
import com.sablednah.factions.platform.PlaceGuard;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;

/** Where Factions attaches to the game. */
public final class FactionsEvents {

    /**
     * FABRIC LINE: for a callback that must run after Standards' own.
     *
     * <p>On NeoForge our listeners register after Standards' because we depend on it. Fabric runs
     * entrypoints in mod order, which puts ours first, so on the events where the order matters it
     * is said out loud.</p>
     */
    static final Identifier AFTER_STANDARDS =
            Identifier.fromNamespaceAndPath(Factions.MODID, "after_standards");

    /**
     * FABRIC LINE: what {@code NeoForge.EVENT_BUS.register(FactionsEvents.class)} does with the
     * {@code @SubscribeEvent} methods, written out. Each handler keeps its NeoForge name so the
     * two lines can be read side by side. Where Fabric API has no event the slot is filled by a
     * mixin, through {@link FabricHooks} or {@link PlaceGuard}.
     */
    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
            // /f is the one people type; /factions is the one they can find.
            dispatcher.register(FactionCommands.build("f"));
            dispatcher.register(FactionCommands.build("factions"));
        });

        ServerLifecycleEvents.SERVER_STARTING.register(FactionsEvents::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_STANDARDS);
        ServerLifecycleEvents.SERVER_STARTED.register(AFTER_STANDARDS,
                FactionsEvents::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(FactionsEvents::onServerStopping);
        ServerLifecycleEvents.SERVER_STOPPING.register(FactionsEvents::onRaidsStopping);
        ServerTickEvents.END_SERVER_TICK.register(FactionsEvents::onTick);
        ServerPlayerEvents.LEAVE.register(FactionsEvents::onLogout);

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                onBreak(level, player, pos, state));
        PlaceGuard.rule = new PlaceGuard.Rule() {
            @Override
            public boolean refuse(ServerPlayer player, ServerLevel level,
                    net.minecraft.core.BlockPos pos,
                    net.minecraft.world.level.block.state.BlockState placing) {
                return refusePlace(player, level, pos, placing);
            }

            @Override
            public void placed(ServerPlayer player, ServerLevel level,
                    net.minecraft.core.BlockPos pos) {
                // Planting a captured flag in your own land IS flying it. Requiring a command as
                // well produced exactly the confusion it deserved: a player planted a trophy,
                // nothing happened, and there was no message to say why. The act is the declaration.
                FactionStandards.onPlaced(level, pos, player);
            }
        };
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                onRightClickBlock(player, level, hit));
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register(
                FactionsEvents::onUseItem);
        // One callback for both of NeoForge's entity-interact events: Fabric fires it for each.
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                guardEntity(player, level, entity));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                onAttackEntity(player, entity));
        FabricHooks.explosion = (explosion, blocks) ->
                onExplosion((net.minecraft.world.level.Explosion) explosion, blocks);

        ServerLivingEntityEvents.AFTER_DEATH.register(FactionsEvents::onPlayerDeath);
        FabricHooks.experience = (entity, amount) ->
                onExperienceDrop((net.minecraft.world.entity.LivingEntity) entity, amount);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> onItemJoin(entity));
    }

    static void onServerStarting(MinecraftServer server) {
        // Before anything reads the store: 26.1 moved it into a namespaced folder, and a world
        // upgraded from 1.21.11 would otherwise load with no factions at all and no error.
        FactionSaveMigration.run(server);
    }

    static void onServerStarted(MinecraftServer server) {
        FactionBridge.install(server);
        FactionChat.install();

        // Say out loud what came off disk. A store that failed to load is an empty one, and an
        // empty one looks exactly like a server nobody has played on yet — which is how a botched
        // save migration hides until somebody notices their faction is gone.
        FactionStore store = FactionStore.get(server);
        int claims = store.all().stream().mapToInt(f -> store.claimCount(f.id())).sum();
        Factions.LOGGER.info("Factions: loaded {} faction(s) holding {} claim(s).",
                store.all().size(), claims);
    }

    static void onServerStopping(MinecraftServer server) {
        FactionBridge.uninstall();
        // Statics outlive the server. In singleplayer the next world opens in the same game.
        FactionStandards.unmarkAll(server);
    }

    static void onTick(MinecraftServer server) {
        FactionStandards.dropsSettled();
        FactionBorders.tick(server);
        FactionAutoClaim.tick(server);
        FactionPowerEvents.tick(server);
    }

    static void onLogout(ServerPlayer player) {
        FactionBorders.forget(player.getUUID());
        FactionAutoClaim.forget(player.getUUID());
        FactionChat.forget(player.getUUID());
        FactionPowerEvents.forget(player.getUUID());
        FactionHarvest.forget(player.getUUID());
        FactionStandards.unmark(player.level().getServer(), player);
        // The one piece of state here that is MEANT to be lost. See FactionBypass: coming back
        // with the protection off, having forgotten, is the whole thing it exists to prevent.
        FactionBypass.forget(player.getUUID());
    }

    /**
     * A raid never survives a restart.
     *
     * <p>Deliberate, and the same reasoning as {@link FactionBypass}: a raid is a fight between
     * people who are present, and one that outlived a server bounce could expire while nobody was
     * online to defend it — a defeat nobody was there for.</p>
     */
    static void onRaidsStopping(MinecraftServer server) {
        FactionRaidEvents.forgetAll();
    }

    // --- protection ---

    /**
     * Block breaking, through Standards' claims seam rather than our own store.
     *
     * <p>Deliberately the long way round. Asking {@link Claims} means this mod is exercising the
     * same path ZombieMod and CityWorld will use — so if the seam is wrong, it is wrong for us
     * first and we find out immediately rather than when somebody else reports it.</p>
     */
    static boolean onBreak(net.minecraft.world.level.Level world,
            net.minecraft.world.entity.player.Player who, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state) {
        if (!(who instanceof ServerPlayer player) || !(world instanceof ServerLevel level)) {
            return true;
        }
        // Before the permission check, because taking a standard is allowed precisely where
        // breaking things is not, and the bookkeeping has to happen while the block still exists.
        if (FactionStandards.onBroken(level, pos, player)) {
            return true;
        }
        if (Claims.mayModify(player, level, pos)) {
            return true;
        }
        // An ally picking a ripe crop with a right-click: interaction, not building.
        if (FactionHarvest.mayBreak(player, level, pos, state)) {
            return true;
        }
        refuse(player, level, pos);
        return false;
    }

    /** The asking half of NeoForge's place event. See {@link PlaceGuard}. */
    static boolean refusePlace(ServerPlayer player, ServerLevel level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState placing) {
        if (Claims.mayModify(player, level, pos)) {
            return false;
        }
        // ...and the replant that follows a harvest.
        if (FactionHarvest.mayReplant(player, level, pos, placing)) {
            return false;
        }
        refuse(player, level, pos);
        return true;
    }

    /**
     * Doors, buttons, levers, chests, furnaces — everything a right-click reaches.
     *
     * <p>Cancelled outright rather than only denying the block half, so an item used against the
     * block cannot slip through either: a bucket, a flint and steel and a bone meal are all
     * "interaction" by any reading a landowner cares about.</p>
     */
    static InteractionResult onRightClickBlock(net.minecraft.world.entity.player.Player who,
            net.minecraft.world.level.Level world, net.minecraft.world.phys.BlockHitResult hit) {
        if (!(who instanceof ServerPlayer player) || !(world instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        if (FactionProtection.isPublic(level, pos)
                || FactionProtection.mayInteract(player, level, pos)) {
            return InteractionResult.PASS;
        }
        // The exact face they clicked, so the refusal appears under the cursor rather than
        // inside the block — which for a lever on a wall is where nobody can see it.
        refuse(player, level, pos, hit.getLocation());
        return InteractionResult.FAIL;
    }

    /** A bucket, which no block event covers. See {@link FactionProtection#bucketTrespass}. */
    static InteractionResult onUseItem(net.minecraft.world.entity.player.Player who,
            net.minecraft.world.level.Level world, net.minecraft.world.InteractionHand hand) {
        if (!(who instanceof ServerPlayer player) || !(world instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        net.minecraft.core.BlockPos pos =
                FactionProtection.bucketTrespass(player, level, player.getItemInHand(hand));
        if (pos == null) {
            return InteractionResult.PASS;
        }
        refuse(player, level, pos);
        return InteractionResult.FAIL;
    }

    /** Breaking a frame is a left-click, so it arrives as an attack rather than an interaction. */
    static InteractionResult onAttackEntity(net.minecraft.world.entity.player.Player who,
            net.minecraft.world.entity.Entity target) {
        if (!(who instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        // Only the furniture. Fighting is the pvp listener's business, and cancelling an attack
        // here would quietly disarm everybody standing in a claim.
        if (!(target instanceof net.minecraft.world.entity.decoration.HangingEntity)
                && !(target instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
            return InteractionResult.PASS;
        }
        if (FactionProtection.mayBuild(player, level, target.blockPosition())) {
            return InteractionResult.PASS;
        }
        // Aimed at the entity rather than the block it is standing in. An armour stand's
        // blockPosition is the floor under its feet, so the refusal appeared at ankle height —
        // out of shot for anybody stood close enough to have clicked it.
        refuse(player, level, target.blockPosition(), target.getBoundingBox().getCenter());
        return InteractionResult.FAIL;
    }

    /**
     * Item frames, armour stands, and the paintings somebody always takes.
     *
     * <p>Worth its own listener because none of these are blocks, so every block-shaped guard
     * misses them — and they are the first thing a visitor walks off with. An armour stand full
     * of diamond is a chest that forgot to be one.</p>
     */
    static InteractionResult guardEntity(net.minecraft.world.entity.player.Player who,
            net.minecraft.world.level.Level world, net.minecraft.world.entity.Entity target) {
        if (!(who instanceof ServerPlayer player) || !(world instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        // Animals are left alone: a claim is not a reason a wandering cow cannot be fed, and
        // leads and boats are how people get about.
        if (!(target instanceof net.minecraft.world.entity.decoration.HangingEntity)
                && !(target instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
            return InteractionResult.PASS;
        }
        if (FactionProtection.mayInteract(player, level, target.blockPosition())) {
            return InteractionResult.PASS;
        }
        // The calling card. Turning a frame that already holds something takes nothing and
        // changes nothing that cannot be turned back — but it is unmistakable evidence somebody
        // stood there, which on a roleplay server is worth more than anything they could steal.
        //
        // Only a frame that is already occupied: an EMPTY one is not being turned, it is being
        // filled, and putting your own item into somebody's wall is a change to their base.
        if (FactionsConfig.ANYONE_MAY_ROTATE_FRAMES.get()
                && target instanceof net.minecraft.world.entity.decoration.ItemFrame frame
                && !frame.getItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        refuse(player, level, target.blockPosition(), target.getBoundingBox().getCenter());
        return InteractionResult.FAIL;
    }

    /**
     * Explosions stop at the fence.
     *
     * <h3>Filtered, not cancelled</h3>
     *
     * <p>The affected-block list is edited rather than the event being called off, because an
     * explosion does not respect the border it straddles: a creeper on the wilderness side of your
     * wall should crater the wilderness and leave the wall standing. Cancelling the whole thing
     * would protect land nobody claimed, and would do it invisibly.</p>
     *
     * <h3>Blocks only</h3>
     *
     * <p>The entity list is left completely alone. Standing next to a creeper in your own base is
     * still a mistake, and a claim that made its owners immune to explosions would be a PvP
     * mechanic smuggled in as a building one.</p>
     *
     * <h3>Whose claim, not whose creeper</h3>
     *
     * <p>Every affected block is tested against the chunk it is in, one at a time, and the answer
     * does not depend on who lit it. That matters for TNT: a raider cannot get a cheaper result by
     * standing outside and throwing it in, which is exactly the workaround somebody finds within a
     * day of the first wall going up.</p>
     */
    static void onExplosion(net.minecraft.world.level.Explosion explosion,
            java.util.List<?> blocks) {
        ServerLevel level = explosion.level();
        boolean tnt = isTnt(explosion.getDirectSourceEntity());
        if (tnt ? !FactionsConfig.BLOCK_TNT.get() : !FactionsConfig.BLOCK_MOB_EXPLOSIONS.get()) {
            return;
        }
        FactionStore store = FactionStore.get(level.getServer());
        String dim = FactionBridge.dimensionOf(level);
        blocks.removeIf(at -> at instanceof net.minecraft.core.BlockPos pos
                && store.ownerOf(dim, pos.getX() >> 4, pos.getZ() >> 4).isPresent());
    }

    private static boolean isTnt(net.minecraft.world.entity.Entity source) {
        return source instanceof net.minecraft.world.entity.item.PrimedTnt
                || source instanceof net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
    }

    /**
     * Say whose land it is rather than just refusing.
     *
     * <p>A block that silently refuses to break reads as lag, and the player tries again — half a
     * dozen times, getting crosser. Naming the owner turns it into information, and quite often
     * into a conversation.</p>
     */
    private static void refuse(ServerPlayer player, ServerLevel level,
            net.minecraft.core.BlockPos pos) {
        refuse(player, level, pos, null);
    }

    private static void refuse(ServerPlayer player, ServerLevel level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.phys.Vec3 at) {
        String name = Claims.owner(level, ChunkPos.containing(pos))
                .map(com.sablednah.standards.api.groups.Group::name)
                .orElse("?");
        Feedback.actionBar(player, Lang.fmt("msg.factions.cannot_build", "name", name));
        deny(player, level, pos, at);
    }

    /** The same red the borders and the map use for an enemy. One palette, one meaning. */
    private static final int DENIED = 0xFF5555;

    /**
     * A puff of red where they clicked, and a correction for what their client already drew.
     *
     * <p>Two problems, and the first one told us about the second. A cancelled interaction is
     * <b>silent at the point of contact</b>: the action bar says whose land it is, but the action
     * bar is at the top of the screen and the disappointment is under the cursor, so the first
     * instinct is to click again — and the second, and the third — before anybody reads anything.
     * That is the same failure a teleport with no countdown has, and it wants the same answer:
     * say no <em>where the no happened</em>.</p>
     *
     * <p>The second problem is that the client has usually already drawn a <em>yes</em>. Minecraft
     * predicts an interaction locally before the server rules on it, which is why a denied lever
     * still throws its redstone spark — and can be left looking flipped when it is not. A block
     * that lies about its own state is worse than either a refusal or a lag spike, so the real
     * state is resent to that player alone. Neighbours too, because a door is two blocks and only
     * one of them was clicked.</p>
     *
     * <p>Sent to the one player. Everybody else watching a stranger fail to open a door should see
     * exactly what happened in the world, which is nothing.</p>
     */
    private static void deny(ServerPlayer player, ServerLevel level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.phys.Vec3 at) {
        net.minecraft.world.phys.Vec3 where = at != null
                ? at
                : net.minecraft.world.phys.Vec3.atCenterOf(pos);
        level.sendParticles(player,
                new net.minecraft.core.particles.DustParticleOptions(DENIED, 1.0F),
                true, false, where.x(), where.y, where.z(), 8, 0.15D, 0.15D, 0.15D, 0.0D);
        // To this player only — a sound played into the level would tell the landowner's
        // neighbours that somebody is rattling their door, which is a different feature.
        //
        // Full volume and pitched right down. At 0.4 it arrived, showed up in the subtitles, and
        // was inaudible under a door that was making its own noise at the same moment — which is
        // precisely when it needed to be heard. A cue that competes with the thing it is
        // explaining has to win.
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.Holder.direct(
                        net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value()),
                net.minecraft.sounds.SoundSource.BLOCKS,
                where.x(), where.y, where.z(), 1.0F, 0.5F, 0L));

        // And whatever it predicted about the player's own hands. Placing a block consumes it
        // client-side before the server rules, so a refused pressure plate vanished from the
        // hotbar and stayed gone until relog — which reads as the mod eating your items, and is
        // the single most alarming thing a protection plugin can appear to do. The inventory is
        // authoritative on the server the whole time; only the picture was wrong.
        player.containerMenu.sendAllDataToRemote();

        // Undo whatever the client predicted, for the block and the ones a door or a bed shares
        // its state with.
        player.connection.send(new net.minecraft.network.protocol.game
                .ClientboundBlockUpdatePacket(level, pos));
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
            player.connection.send(new net.minecraft.network.protocol.game
                    .ClientboundBlockUpdatePacket(level, pos.relative(dir)));
        }
    }


    private FactionsEvents() {}

    /**
     * A death costs power, if the mode says this kind of death counts.
     *
     * <p>Attribution comes from Standards' combat API rather than being worked out again here:
     * "was a player behind this" is exactly what it answers, arrows and pets included, and a
     * second implementation would eventually disagree with the first in a way that depended on
     * whether an arrow was involved.</p>
     */
    static void onPlayerDeath(net.minecraft.world.entity.LivingEntity entity,
            net.minecraft.world.damagesource.DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            FactionPowerEvents.onDeath(player, source);
        }
    }

    /** A mob dropping experience restores power to whoever killed it. */
    static void onExperienceDrop(net.minecraft.world.entity.LivingEntity entity, int amount) {
        if (entity.getLastHurtByPlayer() instanceof ServerPlayer killer) {
            FactionPowerEvents.onExperience(killer, amount);
        }
    }

    /**
     * Name a taken standard's drop, as it enters the world.
     *
     * <p>Vanilla's banner loot table does not copy a block entity's custom name onto the item, so
     * naming the block when it was designated is not enough: the drop has to be named again here,
     * where the item finally exists.</p>
     *
     * <p>NeoForge has {@code BlockDropsEvent} for this and Fabric has nothing like it. An item
     * entering the world at the exact block a standard has just been broken from is the same
     * moment; {@link FactionStandards#nameDrop} keeps it to that one tick.</p>
     */
    static void onItemJoin(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
            FactionStandards.nameDrop(item);
        }
    }
}
