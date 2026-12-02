package io.github.profetgit.tidypockets.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The pure decisions of quick stack: which containers, in what order, which player slots to move, how long to wait. */
public final class QuickStack {
    public static final int GAP_TICKS = 0, SAFE_GAP_TICKS = 10;
    public static final double MAX_MOVE = 1.0;

    private QuickStack() {}

    /** A container block in reach. Both halves of a double chest share a {@code group}. */
    public record Site(long group, double distSq, boolean trapped) {}

    /** A main-inventory slot: its kind (equal kinds merge in vanilla) and whether it is locked. */
    public record Own<K>(K kind, boolean locked) {}

    /** Indices into {@code sites} to visit, nearest first: trapped ones dropped unless allowed, one site per group (its nearest). */
    public static List<Integer> order(List<Site> sites, boolean allowTrapped) {
        Map<Long, Integer> best = new HashMap<>();
        for (int i = 0; i < sites.size(); i++) {
            Site s = sites.get(i);
            if (s.trapped && !allowTrapped) continue;
            Integer old = best.get(s.group);
            if (old == null || s.distSq < sites.get(old).distSq) best.put(s.group, i);
        }
        List<Integer> out = new ArrayList<>(best.values());
        out.sort(Comparator.comparingDouble((Integer i) -> sites.get(i).distSq).thenComparingInt(i -> i));
        return out;
    }

    /** Indices into {@code mine} of the unlocked stacks whose kind the container already holds, in slot order. */
    public static <K> List<Integer> pick(Set<K> held, List<Own<K>> mine) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < mine.size(); i++) {
            Own<K> o = mine.get(i);
            if (o != null && !o.locked && held.contains(o.kind)) out.add(i);
        }
        return out;
    }

    public static int gapTicks(boolean safeMode) {
        return safeMode ? SAFE_GAP_TICKS : GAP_TICKS;
    }

    public static boolean movedTooFar(double dx, double dy, double dz) {
        return dx * dx + dy * dy + dz * dz > MAX_MOVE * MAX_MOVE;
    }
}
