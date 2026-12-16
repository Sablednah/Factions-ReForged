package com.sablednah.factions;

import java.util.UUID;
import java.util.function.BiConsumer;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The self-test's hands: a fake player doing real things at a real border.
 *
 * <p>The rest of the self-test asks our own methods what they would answer. This asks the
 * <b>game</b>: the block is broken, placed, set alight and blown up through vanilla's own code, so
 * what is being tested is whether the loader ever calls us. That is the part that differs between
 * NeoForge, Forge and Fabric, and the part a compile says nothing about.</p>
 *
 * <p>Every refusal has its opposite beside it, done the same way one chunk over. A guard that
 * refused everything would pass the first half and nobody could play.</p>
 */
final class FactionsProtectionCheck {

    /** Far from anybody's test world, in the air, and either side of one chunk edge. */
    private static final int CLAIMED_X = 1_700_001;
    private static final int CHUNK_Z = 1_700_001;
    private static final int Y = 200;

    private final ServerLevel level;
    private final FactionStore store;
    private final BiConsumer<String, Boolean> check;
    private final ServerPlayer stranger;

    /** The first block inside the claim, and the one touching it outside. */
    private final BlockPos inside = new BlockPos(CLAIMED_X * 16, Y, CHUNK_Z * 16 + 8);
    private final BlockPos outside = inside.west();

    private FactionsProtectionCheck(MinecraftServer server, BiConsumer<String, Boolean> check) {
        this.level = server.overworld();
        this.store = FactionStore.get(server);
        this.check = check;
        GameProfile profile = new GameProfile(UUID.randomUUID(), "SelftestHands");
        this.stranger = fakePlayer(level, profile);
    }

    /** The one line that differs between loaders. */
    private static ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
    }

    static void run(MinecraftServer server, BiConsumer<String, Boolean> check) {
        new FactionsProtectionCheck(server, check).run();
    }

    private void run() {
        FactionStore.Faction owner = store.create(
                "Selftest Land " + UUID.randomUUID().toString().substring(0, 4), UUID.randomUUID())
                .orElseThrow();
        String dim = FactionBridge.dimensionOf(level);
        // Loaded first: an unloaded chunk answers with defaults and proves nothing.
        level.getChunk(CLAIMED_X, CHUNK_Z);
        level.getChunk(CLAIMED_X - 1, CHUNK_Z);
        try {
            store.claim(dim, CLAIMED_X, CHUNK_Z, owner.id());
            stranger.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            stranger.setPos(outside.getX() - 1.5D, Y + 1.0D, outside.getZ() + 0.5D);
            breaking();
            placing();
            lighting();
            pouring();
            exploding();
            armourStand();
            takingAStandard(owner, dim);
        } finally {
            level.getEntitiesOfClass(ItemEntity.class, new AABB(inside).inflate(12))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            for (BlockPos pos : BlockPos.betweenClosed(inside.offset(-8, -4, -8),
                    inside.offset(8, 6, 8))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            store.clearStandardAt(dim, inside);
            store.unclaimAll(owner.id());
            store.disband(owner.id());
        }
    }

    private void breaking() {
        put(inside, Blocks.DIRT);
        put(outside, Blocks.DIRT);
        stranger.gameMode.destroyBlock(inside);
        check.accept("a stranger cannot break a claimed block", is(inside, Blocks.DIRT));
        stranger.gameMode.destroyBlock(outside);
        check.accept("...and can break the unclaimed one beside it", is(outside, Blocks.AIR));
    }

    private void placing() {
        put(inside, Blocks.AIR);
        put(outside, Blocks.STONE);
        ItemStack held = hold(new ItemStack(Items.DIRT, 5));
        use(held, outside, Direction.EAST);
        check.accept("a block cannot be placed over the border from outside",
                is(inside, Blocks.AIR));
        check.accept("...and is not used up by trying", held.getCount() == 5);
        use(held, outside, Direction.UP);
        check.accept("...and can be placed on the unclaimed side",
                is(outside.above(), Blocks.DIRT) && held.getCount() == 4);
        put(outside.above(), Blocks.AIR);
    }

    /** Not a block item, which is how a guard on block items alone would be caught out. */
    private void lighting() {
        put(inside.below(), Blocks.NETHERRACK);
        put(outside, Blocks.NETHERRACK);
        ItemStack held = hold(new ItemStack(Items.FLINT_AND_STEEL));
        use(held, outside, Direction.EAST);
        check.accept("flint and steel cannot light the claimed side of the border",
                is(inside, Blocks.AIR));
        use(held, outside, Direction.UP);
        check.accept("...and can light the unclaimed side", is(outside.above(), Blocks.FIRE));
        put(outside.above(), Blocks.AIR);
        put(inside.below(), Blocks.AIR);
    }

    /** A bucket never goes through a block click: it looks along the player's nose by itself. */
    private void pouring() {
        put(inside, Blocks.STONE);
        put(outside, Blocks.STONE);
        pour(inside);
        check.accept("a stranger cannot empty a bucket into a claim",
                is(inside.above(), Blocks.AIR));
        pour(outside);
        check.accept("...and can empty one outside it", is(outside.above(), Blocks.WATER));
        check.accept("...which empties it", stranger.getMainHandItem().is(Items.BUCKET));
        // Scooping is the other half: an empty bucket takes the first source it looks at.
        put(outside.above(), Blocks.AIR);
        put(inside.above(), Blocks.AIR);
        put(inside, Blocks.WATER);
        scoop(inside);
        check.accept("a stranger cannot take the water out of a claim", is(inside, Blocks.WATER));
        put(inside, Blocks.AIR);
        put(outside, Blocks.WATER);
        scoop(outside);
        check.accept("...and can take it from outside", is(outside, Blocks.AIR));
    }

    private void scoop(BlockPos from) {
        use(new ItemStack(Items.BUCKET), from);
    }

    private void pour(BlockPos onto) {
        use(new ItemStack(Items.WATER_BUCKET), onto);
    }

    /** Use what is in hand, looking at this block: not a click on it. */
    private void use(ItemStack stack, BlockPos onto) {
        ItemStack held = hold(stack);
        // Straight down from just above, so there is one block to hit and no aiming to get wrong.
        stranger.setPos(onto.getX() + 0.5D, onto.getY() + 1.0D, onto.getZ() + 0.5D);
        stranger.setXRot(90.0F);
        stranger.gameMode.useItem(stranger, level, held, InteractionHand.MAIN_HAND);
    }

    private void exploding() {
        put(inside, Blocks.DIRT);
        put(outside, Blocks.DIRT);
        // Outside, and no TNT behind it: a creeper's rules.
        level.explode(null, outside.getX() + 0.5D, Y + 1.5D, outside.getZ() + 0.5D, 3.0F,
                Level.ExplosionInteraction.BLOCK);
        check.accept("an explosion stops at the border", is(inside, Blocks.DIRT));
        check.accept("...and still breaks the unclaimed side", !is(outside, Blocks.DIRT));
    }

    private void armourStand() {
        var stand = new net.minecraft.world.entity.decoration.ArmorStand(level,
                inside.getX() + 0.5D, Y + 1.0D, inside.getZ() + 0.5D);
        level.addFreshEntity(stand);
        hold(ItemStack.EMPTY);
        // Two blows, which is what it takes to break one.
        stranger.attack(stand);
        stranger.attack(stand);
        check.accept("a stranger cannot break a claimed armour stand", !stand.isRemoved());
        stand.setPos(outside.getX() + 0.5D, Y + 1.0D, outside.getZ() + 0.5D);
        stranger.attack(stand);
        stranger.attack(stand);
        check.accept("...and can break one outside", stand.isRemoved());
        stand.discard();
    }

    /** The drop has to come out named, and that goes through a different door on every loader. */
    private void takingAStandard(FactionStore.Faction owner, String dim) {
        FactionStore.Faction thief = store.create(
                "Selftest Thief " + UUID.randomUUID().toString().substring(0, 4),
                stranger.getUUID()).orElseThrow();
        try {
            put(inside.below(), Blocks.STONE);
            put(inside, Blocks.BANNER.pick(net.minecraft.world.item.DyeColor.RED));
            store.setStandard(owner.id(), dim, inside, net.minecraft.world.item.DyeColor.RED,
                    net.minecraft.world.level.block.entity.BannerPatternLayers.EMPTY,
                    java.util.Optional.empty());
            hold(ItemStack.EMPTY);
            stranger.gameMode.destroyBlock(inside);
            check.accept("an enemy can take a standard out of claimed land",
                    is(inside, Blocks.AIR) && !store.hasStandard(owner.id()));
            check.accept("...and what drops is marked as that faction's",
                    level.getEntitiesOfClass(ItemEntity.class, new AABB(inside).inflate(2)).stream()
                            .anyMatch(item -> FactionStandards.standardMarker(item.getItem())
                                    .filter(owner.id()::equals).isPresent()));
        } finally {
            store.disband(thief.id());
        }
    }

    private ItemStack hold(ItemStack stack) {
        stranger.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stranger.getItemInHand(InteractionHand.MAIN_HAND);
    }

    private void use(ItemStack held, BlockPos on, Direction face) {
        Vec3 at = Vec3.atCenterOf(on).relative(face, 0.5D);
        stranger.gameMode.useItemOn(stranger, level, held, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, face, on, false));
    }

    private void put(BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
    }

    private boolean is(BlockPos pos, Block block) {
        return level.getBlockState(pos).is(block);
    }
}
