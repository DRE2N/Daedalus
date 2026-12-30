package com.magmaguy.freeminecraftmodels.utils;

import org.joml.Matrix4d;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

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

    /** Every step gives the same as the matrices of JOML. */
    @Test
    void agreesWithJoml() {
        Random random = new Random(1);
        for (int round = 0; round < 200; round++) {
            TransformationMatrix matrix = new TransformationMatrix();
            Matrix4d expected = new Matrix4d();
            for (int step = 0; step < 12; step++) {
                float x = random.nextFloat() * 4 - 2, y = random.nextFloat() * 4 - 2, z = random.nextFloat() * 4 - 2;
                switch (random.nextInt(6)) {
                    case 0 -> {
                        matrix.translateLocal(x, y, z);
                        expected.translate(x, y, z);
                    }
                    case 1 -> {
                        matrix.rotateLocal(x, y, z);
                        expected.rotateZ(z).rotateY(y).rotateX(x);
                    }
                    case 2 -> {
                        matrix.scale(x, y, z);
                        expected.scale(x, y, z);
                    }
                    case 3 -> {
                        Quaternionf rotation = new Quaternionf().rotationXYZ(x, y, z);
                        matrix.rotate(rotation);
                        expected.rotate(rotation);
                    }
                    case 4 -> {
                        TransformationMatrix parent = new TransformationMatrix();
                        parent.translateLocal(x, y, z);
                        parent.rotateX(z);
                        TransformationMatrix result = new TransformationMatrix();
                        TransformationMatrix.multiplyMatrices(parent, matrix, result);
                        matrix.set(result);
                        expected = new Matrix4d().translate(x, y, z).rotateX(z).mul(expected);
                    }
                    default -> matrix.rotateLocal(0, 0, 0);
                }
            }
            // Through a point off every axis, so that no value can be wrong
            for (Vector3d point : new Vector3d[]{new Vector3d(), new Vector3d(1, 0, 0), new Vector3d(0, 1, 0), new Vector3d(0, 0, 1)}) {
                TransformationMatrix moved = new TransformationMatrix();
                moved.set(matrix);
                moved.translateLocal((float) point.x, (float) point.y, (float) point.z);
                Vector3d place = expected.transformPosition(point);
                assertArrayEquals(new double[]{place.x, place.y, place.z}, moved.getTranslation(), 1e-3);
            }
            assertArrayEquals(matrix.getTranslation(), new double[]{matrix.getX(), matrix.getY(), matrix.getZ()});
            assertEquals(matrix.getScale()[0], matrix.getScaleX());
        }
    }
}
