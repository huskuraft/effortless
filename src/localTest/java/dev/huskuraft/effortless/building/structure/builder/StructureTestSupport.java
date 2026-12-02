package dev.huskuraft.effortless.building.structure.builder;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Direction;

public final class StructureTestSupport {

    private StructureTestSupport() {
    }

    /** A context whose interactions hit the given blocks, as a player clicking them would. */
    public static Context context(BlockPosition... positions) {
        var context = Context.defaultSet();
        for (var position : positions) {
            context = context.withNextInteraction(new BlockInteraction(position.getCenter(), Direction.UP, position, false));
        }
        return context;
    }

    public static Set<BlockPosition> set(Stream<BlockPosition> stream) {
        return stream.collect(Collectors.toCollection(HashSet::new));
    }

    public static Set<BlockPosition> box(int x1, int y1, int z1, int x2, int y2, int z2) {
        var set = new HashSet<BlockPosition>();
        for (var x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (var y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (var z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set.add(new BlockPosition(x, y, z));
                }
            }
        }
        return set;
    }

    /** Every block has a face neighbour in the set: the shape is one connected piece. */
    public static boolean faceConnected(Set<BlockPosition> set) {
        if (set.isEmpty()) {
            return true;
        }
        var seen = new HashSet<BlockPosition>();
        var pending = new java.util.ArrayDeque<BlockPosition>();
        pending.add(set.iterator().next());
        while (!pending.isEmpty()) {
            var next = pending.poll();
            if (!seen.add(next)) {
                continue;
            }
            for (var direction : Direction.values()) {
                var neighbour = next.relative(direction);
                if (set.contains(neighbour) && !seen.contains(neighbour)) {
                    pending.add(neighbour);
                }
            }
        }
        return seen.size() == set.size();
    }

}
