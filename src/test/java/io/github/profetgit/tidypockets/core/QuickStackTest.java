package io.github.profetgit.tidypockets.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuickStackTest {
    @Test
    void nearestFirstAndTrappedSkipped() {
        List<QuickStack.Site> sites = List.of(
            new QuickStack.Site(1, 9.0, false),
            new QuickStack.Site(2, 1.0, true),
            new QuickStack.Site(3, 4.0, false));
        assertEquals(List.of(2, 0), QuickStack.order(sites, false));
        assertEquals(List.of(1, 2, 0), QuickStack.order(sites, true));
    }

    @Test
    void doubleChestIsOneSiteAtItsNearerHalf() {
        List<QuickStack.Site> sites = List.of(
            new QuickStack.Site(7, 16.0, false),
            new QuickStack.Site(7, 9.0, false),
            new QuickStack.Site(8, 12.0, false));
        assertEquals(List.of(1, 2), QuickStack.order(sites, false));
    }

    @Test
    void trappedDoubleHalfIsSkippedWhole() {
        List<QuickStack.Site> sites = List.of(new QuickStack.Site(5, 1.0, true), new QuickStack.Site(5, 2.0, true));
        assertTrue(QuickStack.order(sites, false).isEmpty());
        assertEquals(List.of(0), QuickStack.order(sites, true));
    }

    @Test
    void equalDistanceKeepsInputOrder() {
        List<QuickStack.Site> sites = List.of(new QuickStack.Site(1, 4.0, false), new QuickStack.Site(2, 4.0, false));
        assertEquals(List.of(0, 1), QuickStack.order(sites, false));
    }

    @Test
    void picksOnlyHeldUnlockedKinds() {
        List<QuickStack.Own<String>> mine = Arrays.asList(
            new QuickStack.Own<>("stone", false),
            new QuickStack.Own<>("dirt", false),
            null,
            new QuickStack.Own<>("stone", true),
            new QuickStack.Own<>("torch", false));
        assertEquals(List.of(0, 4), QuickStack.pick(Set.of("stone", "torch"), mine));
        assertTrue(QuickStack.pick(Set.<String>of(), mine).isEmpty());
    }

    @Test
    void safeModeWaitsLonger() {
        assertTrue(QuickStack.gapTicks(true) > QuickStack.gapTicks(false));
    }

    @Test
    void movingMoreThanABlockStops() {
        assertFalse(QuickStack.movedTooFar(0.5, 0, 0.5));
        assertTrue(QuickStack.movedTooFar(1.0, 0.5, 0));
    }
}
