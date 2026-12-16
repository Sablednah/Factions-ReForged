package com.sablednah.factions.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * NeoForge's {@code BlockEvent.EntityPlaceEvent}, rebuilt for a player. FABRIC LINES ONLY.
 *
 * <p>Fabric API has no placement event. {@code UseBlockCallback} is not one: it says which block
 * was <em>clicked</em>, and a block placed from your own land or the wilderness lands in the one
 * next door.</p>
 *
 * <h2>What it covers</h2>
 *
 * <p>Not only blocks being placed. On NeoForge the event fires for any item used on a block that
 * changes a block: a hoe tilling, an axe stripping a log, a shovel cutting a path, flint and
 * steel, bone meal. An ally may open your doors without being allowed to do any of those, so a
 * guard on {@code BlockItem} alone would have protected less here than there.</p>
 *
 * <h2>How</h2>
 *
 * <p>NeoForge lets the item act, records what changed, asks, and puts it all back on a no. This
 * asks at the <b>first block the item tries to change</b>, which is the position NeoForge's event
 * reports, and on a no makes every change in that use fail. Nothing is written, so there is
 * nothing to undo and no neighbour is told. On a yes the rest goes through unasked: those are
 * redstone and physics following from an allowed placement, and refusing one of them because it
 * crosses a border would refuse the placement that caused it.</p>
 */
public final class PlaceGuard {

    /** Who decides, and who hears about it afterwards. Filled by {@code FactionsEvents}. */
    public interface Rule {
        boolean refuse(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState placing);

        void placed(ServerPlayer player, ServerLevel level, BlockPos pos);
    }

    public static volatile Rule rule;

    private static final class Use {
        final ServerPlayer player;
        final ServerLevel level;
        BlockPos first;
        boolean refused;

        Use(ServerPlayer player, ServerLevel level) {
            this.player = player;
            this.level = level;
        }
    }

    /**
     * The use in progress, or null, which is nearly always: {@code setBlock} reads this on every
     * block change in the game. Only ever written on the server thread. A client world setting a
     * block at the same moment sees a level that is not its own and passes by.
     */
    private static Use current;

    /** Run an item's {@code useOn} with every block it changes asked about. */
    public static InteractionResult during(ItemStack stack, UseOnContext context,
            java.util.function.Supplier<InteractionResult> useOn) {
        if (rule == null || !(context.getPlayer() instanceof ServerPlayer player)
                || !(context.getLevel() instanceof ServerLevel level)) {
            return useOn.get();
        }
        ItemStack before = stack.copy();
        Use outer = current;
        Use use = new Use(player, level);
        current = use;
        InteractionResult result;
        try {
            result = useOn.get();
        } finally {
            current = outer;
        }
        if (use.refused) {
            // A hoe has been worn and bone meal spent on a change that did not happen.
            stack.setCount(before.getCount());
            stack.applyComponents(before.getComponents());
            return InteractionResult.FAIL;
        }
        if (use.first != null && result.consumesAction()) {
            rule.placed(player, level, use.first);
        }
        return result;
    }

    /** Asked by {@code Level.setBlock}: should this change fail? */
    public static boolean refuses(Level level, BlockPos pos, BlockState state) {
        Use use = current;
        if (use == null || use.level != level) {
            return false;
        }
        if (use.first == null) {
            use.first = pos.immutable();
            use.refused = rule.refuse(use.player, use.level, use.first, state);
        }
        return use.refused;
    }

    private PlaceGuard() {}
}
