package com.magmaguy.freeminecraftmodels.customentity.core;

/**
 * Splits the place of a bone into the position of its display and the offset at which the display draws it.
 * <p>
 * A bone turns around its pivot, so its middle moves with every rotation. The offset is sent together with the rotation, a
 * new position is a packet of its own. As long as the model stands still, the display stays where it is and only the offset
 * changes. If the bone gets too far away from it, the display follows at that distance.
 * <p>
 * Client light and culling depend on the position of the display, so it stays close to the bone. The client also glides from
 * the last frame it has drawn to a new offset, but from the full last position to a new one. If a longer way moved from one
 * to the other, the bone would twitch, so only one of them ever changes much at a time.
 */
public final class BonePlacement {

    /** How far the bone can be away from its display to each side and upwards. It is only below it where it is sunk. */
    public static final double REACH = 0.25;
    /** The display gets back to the middle of the bone by that much per tick while the model moves anyway. */
    static final double RETURN = 0.02;

    private boolean placed = false;
    private double x;
    private double y;
    private double z;
    private double offsetX;
    private double offsetY;
    private double offsetZ;

    /**
     * @param lowest height below which there must be no display
     * @param moved  whether the model has moved since the last time
     */
    void follow(double boneX, double boneY, double boneZ, double lowest, boolean moved) {
        if (!placed) {
            placed = true;
            x = boneX;
            y = boneY;
            z = boneZ;
        }
        offsetX = offset(boneX - x, offsetX, -REACH, moved);
        offsetY = offset(boneY - y, offsetY, 0, moved);
        offsetZ = offset(boneZ - z, offsetZ, -REACH, moved);
        // While the display stays, the offset is the rest of the way and this gives back the same position
        if (offsetX != boneX - x) x = boneX - offsetX;
        if (offsetY != boneY - y) y = boneY - offsetY;
        if (offsetZ != boneZ - z) z = boneZ - offsetZ;
        if (y < lowest) {
            y = lowest;
            offsetY = boneY - lowest;
        }
    }

    /** @param way from the display to the bone if the display stayed */
    private static double offset(double way, double last, double least, boolean moved) {
        if (!moved && way >= least && way <= REACH) return way;
        double kept = Math.clamp(last, least, REACH);
        if (!moved) return kept;
        return kept > 0 ? Math.max(0, kept - RETURN) : Math.min(0, kept + RETURN);
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    float offsetX() {
        return (float) offsetX;
    }

    float offsetY() {
        return (float) offsetY;
    }

    float offsetZ() {
        return (float) offsetZ;
    }
}
