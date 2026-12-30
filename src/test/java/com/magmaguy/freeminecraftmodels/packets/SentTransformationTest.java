package com.magmaguy.freeminecraftmodels.packets;

import com.mojang.math.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentTransformationTest {

    private static Transformation pose(float x, Quaternionf rotation, float scale) {
        return new Transformation(new Vector3f(x, 0, 0), rotation, new Vector3f(scale), new Quaternionf());
    }

    private static final Transformation SENT = pose(0, new Quaternionf().rotateY(1), 1);

    @Test
    void whatNobodyCanSeeIsNotSent() {
        assertTrue(PacketEntity.isSame(SENT, pose(-0F, new Quaternionf().rotateY(1), 1)));
        assertTrue(PacketEntity.isSame(SENT, pose(0.00005F, new Quaternionf().rotateY(1.0001F), 1.00005F)));
        // The same rotation with all signs turned around
        assertTrue(PacketEntity.isSame(SENT, pose(0, new Quaternionf().rotateY(1).mul(-1), 1)));
    }

    @Test
    void everythingElseIs() {
        assertFalse(PacketEntity.isSame(SENT, pose(0.001F, new Quaternionf().rotateY(1), 1)));
        assertFalse(PacketEntity.isSame(SENT, pose(0, new Quaternionf().rotateY(1.001F), 1)));
        assertFalse(PacketEntity.isSame(SENT, pose(0, new Quaternionf().rotateY(-1), 1)));
        assertFalse(PacketEntity.isSame(SENT, pose(0, new Quaternionf().rotateY(1), 1.001F)));
    }
}
