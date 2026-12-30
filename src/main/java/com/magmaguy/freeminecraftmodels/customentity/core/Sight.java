package com.magmaguy.freeminecraftmodels.customentity.core;

import java.util.function.IntPredicate;

/**
 * Whether a player can see a model or only blocks in front of it. Looking takes a ray through the world for each point of
 * the model, so this decides when to look and at which points.
 */
final class Sight {

    /** The middle of the model and four of its corners. */
    static final int POINTS = 5;
    /** Up to here it has to show up at once. Further away one corner at a time is enough after the first look. */
    static final double NEAR = 32;
    /** Ticks until somebody who sees the model is asked again. Nothing is lost if it stays a bit longer behind a wall. */
    static final int SEEN = 20;
    /** So many times in a row it has to be out of sight before it is taken away. Otherwise it would come and go behind trees. */
    static final int LOST = 2;
    /** Ticks until a hidden model is looked for again if neither of the two has moved. Somebody may have broken the wall. */
    static final int RESTING = 20;

    private boolean visible = false;
    /** Where it was seen last, most likely it still is there. */
    private int point = 0;
    private int corner = 0;
    private int lost = 0;
    private int next = Integer.MIN_VALUE;
    /** Whether all points were hidden the last time, and from where. */
    private boolean nothingToSee = false;
    private int failedCorners = 0;
    private double way = Double.NaN;

    /** It is so close that no wall counts. */
    void seen(int now) {
        visible = true;
        lost = 0;
        nothingToSee = false;
        failedCorners = 0;
        next = now + SEEN;
    }

    /**
     * @param now   ticks of the model
     * @param place changes whenever the player or the model moves
     * @param sees  looks at one of the points
     */
    boolean check(int now, double distance, double place, IntPredicate sees) {
        boolean first = Double.isNaN(way);
        boolean moved = place != way;
        way = place;
        if (moved) {
            nothingToSee = false;
            failedCorners = 0;
        }
        if (visible ? now < next : nothingToSee && now < next) return visible;
        if (visible) return checkViewer(now, sees);

        if (first || distance <= NEAR) {
            if (looksAround(sees)) {
                seen(now);
                return true;
            }
            hidden(now);
            return false;
        }
        int next = 1 + corner;
        corner = (corner + 1) % (POINTS - 1);
        if (looksAt(0, sees) || looksAt(next, sees)) {
            seen(now);
            return true;
        }
        if (++failedCorners >= POINTS - 1) hidden(now);
        return false;
    }

    private boolean checkViewer(int now, IntPredicate sees) {
        if (looksAround(sees)) {
            seen(now);
            return true;
        }
        next = now + SEEN;
        if (++lost < LOST) return true;
        visible = false;
        hidden(now);
        return false;
    }

    private void hidden(int now) {
        nothingToSee = true;
        failedCorners = 0;
        next = now + RESTING;
    }

    private boolean looksAround(IntPredicate sees) {
        if (looksAt(point, sees)) return true;
        int first = point;
        for (int i = 0; i < POINTS; i++) if (i != first && looksAt(i, sees)) return true;
        return false;
    }

    private boolean looksAt(int point, IntPredicate sees) {
        if (!sees.test(point)) return false;
        this.point = point;
        return true;
    }
}
