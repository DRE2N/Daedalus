package com.magmaguy.freeminecraftmodels.utils;

import org.joml.Matrix3f;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/** Works in place, as every moving bone goes through this 20 times per second. */
public class TransformationMatrix {
    private final double[][] matrix = new double[4][4];

    public TransformationMatrix() {
        // Initialize with identity matrix
        resetToIdentityMatrix();
    }

    /** @param resultMatrix must be neither of the others */
    public static void multiplyMatrices(TransformationMatrix firstMatrix, TransformationMatrix secondMatrix, TransformationMatrix resultMatrix) {
        // Assume resultMatrix is already initialized to the correct dimensions (4x4)
        for (int row = 0; row < 4; row++) {
            double[] first = firstMatrix.matrix[row];
            double[] result = resultMatrix.matrix[row];
            for (int col = 0; col < 4; col++) {
                double sum = 0;
                for (int i = 0; i < 4; i++) sum += first[i] * secondMatrix.matrix[i][col];
                result[col] = sum;
            }
        }
    }

    public void set(TransformationMatrix other) {
        for (int row = 0; row < 4; row++) System.arraycopy(other.matrix[row], 0, matrix[row], 0, 4);
    }

    public void resetToIdentityMatrix() {
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                matrix[i][j] = (i == j) ? 1 : 0;
            }
        }
    }

    public void translateLocal(Vector3f vector) {
        translateLocal(vector.x, vector.y, vector.z);
    }

    public void translateLocal(float x, float y, float z) {
        for (double[] row : matrix) row[3] = row[0] * x + row[1] * y + row[2] * z + row[3];
    }

    public void scale(double x, double y, double z) {
        for (double[] row : matrix) {
            row[0] *= x;
            row[1] *= y;
            row[2] *= z;
        }
    }

    /**
     * Rotates the matrix by x y z coordinates. Must be in radian!
     */
    public void rotateLocal(double x, double y, double z) {
        rotateZ(z);
        rotateY(y);
        rotateX(x);
    }

    public void rotate(Quaternionfc rotation) {
        Matrix3f values = new Matrix3f().rotation(rotation);
        for (double[] row : matrix) {
            double x = row[0], y = row[1], z = row[2];
            for (int column = 0; column < 3; column++) {
                row[column] = x * values.get(column, 0) + y * values.get(column, 1) + z * values.get(column, 2);
            }
        }
    }

    public void rotateAnimation(double x, double y, double z) {
        rotateLocal(x, y, z);
    }

    /**
     * Extracts the scale factors from the transformation matrix
     *
     * @return [scaleX, scaleY, scaleZ]
     */
    public double[] getScale() {
        double[] scale = new double[3];

        // Extract scale by calculating the magnitude of the basis vectors
        scale[0] = Math.sqrt(
                matrix[0][0] * matrix[0][0] +
                        matrix[1][0] * matrix[1][0] +
                        matrix[2][0] * matrix[2][0]
        );

        scale[1] = Math.sqrt(
                matrix[0][1] * matrix[0][1] +
                        matrix[1][1] * matrix[1][1] +
                        matrix[2][1] * matrix[2][1]
        );

        scale[2] = Math.sqrt(
                matrix[0][2] * matrix[0][2] +
                        matrix[1][2] * matrix[1][2] +
                        matrix[2][2] * matrix[2][2]
        );

        return scale;
    }

    /** The first value of {@link #getScale()}. Bones have the same scale in all directions. */
    public double getScaleX() {
        return Math.sqrt(matrix[0][0] * matrix[0][0] + matrix[1][0] * matrix[1][0] + matrix[2][0] * matrix[2][0]);
    }

    public void rotateX(double angleRadians) {
        rotateColumns(1, 2, angleRadians);
    }

    public void rotateY(double angleRadians) {
        rotateColumns(2, 0, angleRadians);
    }

    public void rotateZ(double angleRadians) {
        rotateColumns(0, 1, angleRadians);
    }

    /** Turns the first axis towards the second one. */
    private void rotateColumns(int first, int second, double angleRadians) {
        if (angleRadians == 0) return;
        double sin = Math.sin(angleRadians);
        double cos = Math.cos(angleRadians);
        for (double[] row : matrix) {
            double a = row[first];
            double b = row[second];
            row[first] = a * cos + b * sin;
            row[second] = b * cos - a * sin;
        }
    }

    /**
     * Extracts a xyz position
     *
     * @return [x, y, z]
     */
    public double[] getTranslation() {
        // Extract translation components directly from the matrix
        return new double[]{matrix[0][3], matrix[1][3], matrix[2][3]};
    }

    public double getX() {
        return matrix[0][3];
    }

    public double getY() {
        return matrix[1][3];
    }

    public double getZ() {
        return matrix[2][3];
    }

    /**
     * Extracts a rotation in radians
     *
     * @return [x, y, z]
     */
    public double[] getRotation() {
        double[] rotation = new double[3];

        // First, extract the scale factors to normalize the rotation matrix
        double scaleX = Math.sqrt(matrix[0][0] * matrix[0][0] + matrix[1][0] * matrix[1][0] + matrix[2][0] * matrix[2][0]);
        double scaleY = Math.sqrt(matrix[0][1] * matrix[0][1] + matrix[1][1] * matrix[1][1] + matrix[2][1] * matrix[2][1]);
        double scaleZ = Math.sqrt(matrix[0][2] * matrix[0][2] + matrix[1][2] * matrix[1][2] + matrix[2][2] * matrix[2][2]);

        // Avoid division by zero - if scale is zero, there's no rotation to extract
        if (scaleX < 1e-10 || scaleY < 1e-10 || scaleZ < 1e-10) {
            return new double[]{0, 0, 0};
        }

        // Normalize the matrix elements by dividing by scale to get pure rotation
        double m00 = matrix[0][0] / scaleX;
        double m01 = matrix[0][1] / scaleY;
        double m02 = matrix[0][2] / scaleZ;
        double m10 = matrix[1][0] / scaleX;
        double m11 = matrix[1][1] / scaleY;
        double m12 = matrix[1][2] / scaleZ;
        double m20 = matrix[2][0] / scaleX;
        double m21 = matrix[2][1] / scaleY;
        double m22 = matrix[2][2] / scaleZ;

        // Extract rotations in ZYX order (matching how rotations are applied)
        // This assumes rotations are applied as: rotateZ, then rotateY, then rotateX

        // Check for gimbal lock with a more appropriate threshold
        double sinY = -m20;

        // Gimbal lock occurs when sinY is close to ±1
        if (Math.abs(sinY) >= 0.99999) {
            // Gimbal lock case
            rotation[1] = Math.asin(Math.max(-1.0, Math.min(1.0, sinY))); // Y rotation (yaw)
            rotation[0] = Math.atan2(-m12, m11); // X rotation (pitch)
            rotation[2] = 0; // Z rotation (roll) - set to zero in gimbal lock
        } else {
            // Normal case
            rotation[1] = Math.asin(Math.max(-1.0, Math.min(1.0, sinY))); // Y rotation (yaw)
            rotation[0] = Math.atan2(m21, m22); // X rotation (pitch)
            rotation[2] = Math.atan2(m10, m00); // Z rotation (roll)
        }

        return rotation; // Returns rotations in radians
    }

    /** Also resets the scale and keeps the position. */
    public void resetRotation() {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) matrix[row][column] = row == column ? 1 : 0;
        }
    }
}
