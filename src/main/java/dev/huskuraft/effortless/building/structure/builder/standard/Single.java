package dev.huskuraft.effortless.building.structure.builder.standard;

import java.util.ArrayDeque;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.google.common.collect.Sets;

import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BucketItem;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.core.InteractionHand;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.effortless.building.BuildState;
import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.structure.BuildFeature;
import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.effortless.building.structure.Connected;
import dev.huskuraft.effortless.building.structure.builder.BlockStructure;
import dev.huskuraft.effortless.building.structure.builder.Structure;

public record Single(
        Connected connected
) implements BlockStructure {

    // a preview searches every tick, so even a high build limit stops here
    private static final int MAX_CONNECTED_SEARCH = 65536;

    public Single() {
        this(Connected.OFF);
    }

    @Override
    public Structure withFeature(BuildFeature feature) {
        return switch (feature.getType()) {
            case CONNECTED -> new Single((Connected) feature);
            default -> this;
        };
    }

    protected static BlockInteraction traceSingle(Player player, Context context) {
        return traceSingle(player, context.buildState(), context.replace().isQuick(), context.maxReachDistance(player), context.maxNextReachDistance());
    }

    protected static BlockInteraction traceSingle(Player player, Context context, double maxReachDistance) {
        return traceSingle(player, context.buildState(), context.replace().isQuick(), maxReachDistance, context.maxNextReachDistance());
    }

    protected static BlockInteraction traceSingle(Player player, BuildState buildState, boolean relative, double maxReachDistance, double maxTraceDistance) {
        var isHoldingEmptyBucket = player.getItemStack(InteractionHand.MAIN).getItem() instanceof BucketItem bucketItem && bucketItem.isEmpty();
        var isHoldingNonBlockItem = player.getItemStack(InteractionHand.MAIN).getItem() instanceof BucketItem bucketItem && !bucketItem.isEmpty();

        var interaction = player.raytrace(maxReachDistance, 0, isHoldingEmptyBucket);
        if (interaction.isMiss()) {
            // select the block actually looked at, still out of reach, rather than a point in the air
            var farInteraction = player.raytrace(maxTraceDistance, 0, isHoldingEmptyBucket);
            if (farInteraction.isMiss()) {
                return null;
            }
            interaction = farInteraction.withMiss(true);
        }

        var startBlockPosition = interaction.getBlockPosition();

        var isTracingTarget = buildState == BuildState.BREAK_BLOCK || buildState == BuildState.INTERACT_BLOCK || buildState == BuildState.COPY_STRUCTURE;
        var isReplaceBlock = relative || player.getWorld().getBlockState(startBlockPosition).canBeReplaced(player, interaction);

        if ((isHoldingNonBlockItem && buildState == BuildState.INTERACT_BLOCK || !isTracingTarget) && !isReplaceBlock) {
            return interaction.withBlockPosition(startBlockPosition.relative(interaction.getDirection()));
        }

        return interaction;
    }

    public static Stream<BlockPosition> collectSingleBlocks(Context context) {
        return Stream.of(context.getPosition(0));
    }

    public static void addSingleBlock(Set<BlockPosition> set, BlockPosition pos1) {
        set.add(pos1);
    }

    public static void addSingleBlock(Set<BlockPosition> set, int x1, int y1, int z1) {
        set.add(new BlockPosition(x1, y1, z1));
    }

    // the blocks like the start connected to it on its layer; none when they run past the limit, as an open area does
    public static Set<BlockPosition> collectConnectedBlocks(BlockPosition start, Predicate<BlockPosition> isSame, int limit) {
        Set<BlockPosition> set = Sets.newLinkedHashSet();
        var queue = new ArrayDeque<BlockPosition>();
        set.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            var position = queue.poll();
            for (var direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                var next = position.relative(direction);
                if (!set.contains(next) && isSame.test(next)) {
                    if (set.size() >= limit) {
                        return Set.of();
                    }
                    set.add(next);
                    queue.add(next);
                }
            }
        }
        return set;
    }

    @Override
    public Stream<BlockPosition> collect(Context context, World world) {
        if (connected != Connected.ON || context.interactionsSize() < 1) {
            return collect(context);
        }
        var start = context.getPosition(0);
        var block = world.getBlockState(start).getBlock();
        var limit = Math.min(context.getMaxVolume(), MAX_CONNECTED_SEARCH);
        return collectConnectedBlocks(start, position -> world.getBlockState(position).getBlock().equals(block), limit).stream();
    }

    public BlockInteraction trace(Player player, Context context, int index) {
        return switch (index) {
            case 0 -> Single.traceSingle(player, context);
            default -> null;
        };
    }

    public Stream<BlockPosition> collect(Context context, int index) {
        return switch (index) {
            case 1 -> Single.collectSingleBlocks(context);
            default -> Stream.empty();
        };
    }

    @Override
    public int traceSize(Context context) {
        return 1;
    }

    @Override
    public BuildMode getMode() {
        return BuildMode.SINGLE;
    }
}
