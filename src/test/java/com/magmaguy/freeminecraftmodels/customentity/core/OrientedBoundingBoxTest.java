package com.magmaguy.freeminecraftmodels.customentity.core;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrientedBoundingBoxTest {

    private static Location at(double x, double y, double z, float yaw) {
        return new Location(null, x, y, z, yaw, 0);
    }

    /** 1 wide, 2 high and 4 deep, standing on the ground. */
    private static OrientedBoundingBox box(float yaw) {
        return new OrientedBoundingBox(at(0, 0, 0, 0), 1, 2, 4).update(at(0, 0, 0, yaw));
    }

    @Test
    void aHitIsAsFarAsTheSide() {
        // Yaw 90 looks towards -X. The box is turned by 180 degrees then, so its sides are parallel to the axes
        assertEquals(4.5, box(90).rayIntersection(at(5, 1, 0, 90), 10), 1e-4);
        assertEquals(3, box(90).rayIntersection(at(0, 1, -5, 0), 10), 1e-4);
    }

    @Test
    void theBoxTurnsWithTheEntity() {
        assertEquals(3, box(0).rayIntersection(at(5, 1, 0, 90), 10), 1e-4);
        assertEquals(4.5, box(0).rayIntersection(at(0, 1, -5, 0), 10), 1e-4);
    }

    @Test
    void missesWhatIsBesideBehindOrTooFarAway() {
        assertEquals(-1, box(90).rayIntersection(at(5, 1, 2.1, 90), 10));
        assertEquals(-1, box(90).rayIntersection(at(5, 2.1, 0, 90), 10));
        assertEquals(-1, box(90).rayIntersection(at(5, 1, 0, -90), 10));
        assertEquals(-1, box(90).rayIntersection(at(5, 1, 0, 90), 4));
    }

    @Test
    void containsPointsFromTheGroundUp() {
        OrientedBoundingBox box = box(90);
        assertTrue(box.containsPoint(at(0.4, 0.1, 1.9, 0)));
        assertFalse(box.containsPoint(at(0.4, -0.1, 1.9, 0)));
        assertFalse(box.containsPoint(at(1.9, 0.1, 0.4, 0)));
    }

    @Test
    void movesWithTheEntity() {
        OrientedBoundingBox box = box(90);
        box.getCorners();
        box.update(at(100, 50, -20, 90));
        assertTrue(box.containsPoint(at(100, 51, -20, 0)));
        assertFalse(box.containsPoint(at(0, 1, 0, 0)));
        for (var corner : box.getCorners()) assertEquals(1, Math.abs(corner.y - 51), 1e-6);
    }
}
