package com.magmaguy.freeminecraftmodels.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class TransformationMatrixTest {

    private static final double DELTA = 1e-6;

    @Test
    void givesBackTheRotation() {
        for (double x = -170; x <= 170; x += 34) for (double y = -80; y <= 80; y += 20) for (double z = -170; z <= 170; z += 34) {
            TransformationMatrix matrix = new TransformationMatrix();
            double[] rotation = {Math.toRadians(x), Math.toRadians(y), Math.toRadians(z)};
            matrix.rotateLocal(rotation[0], rotation[1], rotation[2]);
            assertArrayEquals(rotation, matrix.getRotation(), DELTA, x + " " + y + " " + z);
        }
    }

    @Test
    void scaleDoesNotChangeTheRotation() {
        TransformationMatrix matrix = new TransformationMatrix();
        matrix.rotateLocal(0.3, -0.5, 1.1);
        matrix.scale(2, 0.5, 3);
        assertArrayEquals(new double[]{0.3, -0.5, 1.1}, matrix.getRotation(), DELTA);
        assertArrayEquals(new double[]{2, 0.5, 3}, matrix.getScale(), DELTA);
    }

    /** A bone moves along with the rotation of the bone it hangs on. */
    @Test
    void aChildTurnsAroundItsParent() {
        TransformationMatrix parent = new TransformationMatrix();
        parent.translateLocal(1, 2, 3);
        parent.rotateY(Math.PI / 2);
        TransformationMatrix child = new TransformationMatrix();
        child.translateLocal(1, 0, 0);
        TransformationMatrix result = new TransformationMatrix();
        TransformationMatrix.multiplyMatrices(parent, child, result);
        assertArrayEquals(new double[]{1, 2, 2}, result.getTranslation(), DELTA);
    }

    @Test
    void resettingTheRotationKeepsThePosition() {
        TransformationMatrix matrix = new TransformationMatrix();
        matrix.translateLocal(4, 5, 6);
        matrix.rotateLocal(0.3, -0.5, 1.1);
        matrix.resetRotation();
        assertArrayEquals(new double[]{0, 0, 0}, matrix.getRotation(), DELTA);
        assertArrayEquals(new double[]{4, 5, 6}, matrix.getTranslation(), DELTA);
    }
}
