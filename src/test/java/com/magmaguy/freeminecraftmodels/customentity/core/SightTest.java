package com.magmaguy.freeminecraftmodels.customentity.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SightTest {

    private static final int INTERVAL = 4;
    private static final double FAR = Sight.NEAR + 1;

    private final Sight sight = new Sight();
    private final Set<Integer> open = new HashSet<>();
    private int now = 0;
    private int rays = 0;
    private double place = 0;

    private boolean check(double distance) {
        now += INTERVAL;
        return sight.check(now, distance, place, point -> {
            rays++;
            return open.contains(point);
        });
    }

    @Test
    void everyCornerIsSeenAtOnceNearby() {
        for (int point = 0; point < Sight.POINTS; point++) {
            open.clear();
            open.add(point);
            assertTrue(new Sight().check(0, 20, 0, open::contains));
        }
    }

    @Test
    void everyCornerIsFoundFarAway() {
        for (int point = 0; point < Sight.POINTS; point++) {
            open.clear();
            open.add(point);
            assertTrue(new Sight().check(0, FAR, 0, open::contains));
            Sight sight = new Sight();
            assertFalse(sight.check(0, FAR, -1, ignored -> false));
            boolean seen = false;
            for (int i = 0; i < Sight.POINTS - 1; i++) seen |= sight.check(i, FAR, i, open::contains);
            assertTrue(seen);
        }
    }

    @Test
    void whoeverSeesItIsRarelyAskedAgain() {
        open.add(3);
        assertTrue(check(20));
        rays = 0;
        for (int i = 0; i < 25; i++) assertTrue(check(20));
        // 100 ticks, one ray each time at the point that worked before
        assertEquals(100 / Sight.SEEN, rays);
    }

    @Test
    void itStaysForAMomentBehindATree() {
        open.add(0);
        assertTrue(check(20));
        open.clear();
        int until = now + Sight.SEEN;
        while (now < until) assertTrue(check(20));
        open.add(0);
        until = now + Sight.SEEN;
        while (now < until) assertTrue(check(20));
    }

    @Test
    void itIsGoneAfterAWhileBehindAWall() {
        open.add(0);
        check(20);
        open.clear();
        int start = now;
        while (check(20)) assertTrue(now < 1000);
        assertEquals(Sight.SEEN * Sight.LOST, now - start);
    }

    @Test
    void nobodyLooksAgainWhileBothStandStill() {
        for (double distance : new double[]{20, FAR}) {
            for (int i = 0; i < 4; i++) assertFalse(check(distance));
            rays = 0;
            for (int i = 0; i < 50; i++) assertFalse(check(distance));
            // Five rays every four ticks before
            assertTrue(rays <= 250 / 4, rays + " rays");
            open.add(1);
            for (int i = 0; i < Sight.RESTING; i++) check(distance);
            assertTrue(check(distance));
            open.clear();
            while (check(distance)) place++;
        }
    }

    @Test
    void itShowsUpAtOnceIfSomebodyMoves() {
        for (int i = 0; i < 4; i++) assertFalse(check(20));
        open.add(4);
        place++;
        assertTrue(check(20));
    }

    @Test
    void walkingFarAwayTakesTwoRays() {
        check(FAR);
        rays = 0;
        for (int i = 0; i < 100; i++) {
            place++;
            assertFalse(check(FAR));
        }
        assertEquals(200, rays);
    }
}
