package com.magmaguy.freeminecraftmodels.customentity.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BonePlacementTest {

    private static final double DELTA = 1e-6;
    private static final double GROUND = 0.1;

    private final BonePlacement placement = new BonePlacement();
    private int teleports = 0;

    private void follow(double x, double y, double z, boolean moved) {
        double oldX = placement.x(), oldY = placement.y(), oldZ = placement.z();
        float oldOffsetX = placement.offsetX(), oldOffsetY = placement.offsetY(), oldOffsetZ = placement.offsetZ();
        placement.follow(x, y, z, GROUND, moved);
        assertEquals(x, placement.x() + placement.offsetX(), DELTA);
        assertEquals(y, placement.y() + placement.offsetY(), DELTA);
        assertEquals(z, placement.z() + placement.offsetZ(), DELTA);
        assertTrue(Math.abs(placement.offsetX()) <= BonePlacement.REACH + DELTA);
        assertTrue(placement.offsetY() <= BonePlacement.REACH + DELTA);
        assertTrue(placement.offsetY() >= -DELTA || placement.y() == GROUND);
        assertTrue(placement.y() >= GROUND);
        if (placement.x() == oldX && placement.y() == oldY && placement.z() == oldZ) return;
        teleports++;
        // On the same axis only one of them may change much, or the bone twitches
        if (oldX != placement.x()) assertEquals(oldOffsetX, placement.offsetX(), BonePlacement.REACH / 5);
        if (oldZ != placement.z()) assertEquals(oldOffsetZ, placement.offsetZ(), BonePlacement.REACH / 5);
        if (oldY != placement.y() && placement.y() > GROUND) assertEquals(oldOffsetY, placement.offsetY(), BonePlacement.REACH / 5);
    }

    @Test
    void aBoneThatOnlyTurnsIsNotTeleported() {
        follow(5, 2, 5, true);
        teleports = 0;
        for (int tick = 0; tick < 200; tick++) {
            double angle = 0.3 * Math.sin(tick * Math.PI / 20);
            follow(5 + 0.4 * Math.sin(angle), 2 + 0.4 * (1 - Math.cos(angle)), 5, false);
        }
        assertEquals(0, teleports);
    }

    /** It has to get as low as the bone once and can stay there. */
    @Test
    void aBoneThatBobsSettlesBelow() {
        follow(5, 2, 5, true);
        for (int tick = 0; tick < 40; tick++) follow(5, 2 - 0.1 * Math.sin(tick * Math.PI / 20), 5, false);
        teleports = 0;
        for (int tick = 0; tick < 200; tick++) follow(5, 2 - 0.1 * Math.sin(tick * Math.PI / 20), 5, false);
        assertEquals(0, teleports);
    }

    @Test
    void theDisplayFollowsAWideSwing() {
        follow(5, 2, 5, true);
        teleports = 0;
        for (int tick = 0; tick < 200; tick++) follow(5 + 2 * Math.sin(tick * Math.PI / 20), 2, 5, false);
        assertTrue(teleports > 0);
        assertTrue(teleports < 200);
    }

    @Test
    void theDisplayMovesWithTheModelAndGetsBackToTheBone() {
        follow(5, 2, 5, true);
        follow(5.2, 2.1, 4.8, false);
        assertEquals(0.2, placement.offsetX(), DELTA);
        double x = 5.2;
        teleports = 0;
        for (int tick = 0; tick < 20; tick++) follow(x += 0.2, 2.1, 4.8, true);
        assertEquals(20, teleports);
        assertEquals(0, placement.offsetX());
        assertEquals(0, placement.offsetY());
        assertEquals(0, placement.offsetZ());
        assertEquals(x, placement.x(), DELTA);
    }

    /** A display in the ground would be black. */
    @Test
    void aSunkBoneIsDrawnBelowItsDisplay() {
        follow(5, -0.5, 5, true);
        assertEquals(GROUND, placement.y());
        assertEquals(-0.6, placement.offsetY(), DELTA);
        for (double y = -0.5; y < 1; y += 0.05) follow(5, y, 5, false);
        assertTrue(placement.offsetY() >= 0);
        for (double y = 1; y > -1; y -= 0.05) follow(5, y, 5, true);
        assertEquals(GROUND, placement.y());
    }
}
