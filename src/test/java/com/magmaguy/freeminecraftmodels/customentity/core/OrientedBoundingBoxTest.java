package com.magmaguy.freeminecraftmodels.customentity.core;

import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.util.Random;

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

    /** What is left out early must be exactly what the ray would miss anyway. */
    @Test
    void theQuickCheckMissesNoHit() {
        Random random = new Random(1);
        int hits = 0;
        for (int i = 0; i < 50_000; i++) {
            OrientedBoundingBox box = new OrientedBoundingBox(at(0, 0, 0, 0), 0.5 + random.nextDouble() * 6, 0.5 + random.nextDouble() * 6, 0.5 + random.nextDouble() * 6)
                    .update(at(random.nextDouble() * 20, random.nextDouble() * 5, random.nextDouble() * 20, random.nextFloat() * 360));
            Location eye = new Location(null, random.nextDouble() * 20, random.nextDouble() * 8, random.nextDouble() * 20, random.nextFloat() * 360, random.nextFloat() * 180 - 90);
            // Goes along the ray in small steps instead of calculating where it hits
            double distance = -1;
            var step = eye.getDirection().multiply(0.05);
            Location point = eye.clone();
            for (int steps = 0; steps <= 200 && distance < 0; steps++, point.add(step)) if (box.containsPoint(point)) distance = steps * 0.05;
            if (distance < 0) continue;
            hits++;
            double found = box.rayIntersection(eye, 10.1);
            assertTrue(found >= 0, "missed at " + distance);
            // From inside it is the way out
            if (distance > 0) assertEquals(distance, found, 0.06);
            assertTrue(eye.toVector().distance(new Vector(box.getCenter().x, box.getCenter().y - box.getHalfExtents().y, box.getCenter().z)) - distance <= box.getReach());
        }
        assertTrue(hits > 1000);
    }
}
