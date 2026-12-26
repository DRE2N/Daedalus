package com.magmaguy.freeminecraftmodels.dataconverter;

import com.magmaguy.freeminecraftmodels.utils.InterpolationType;
import com.magmaguy.freeminecraftmodels.utils.MathToolkit;

import java.util.List;

/**
 * Reads the value between keyframes the way Blockbench shows it.
 */
final class KeyframeSampler {

    private KeyframeSampler() {
    }

    /**
     * @param keyframes the keyframes of one channel, sorted by time
     * @return x, y and z at that tick, or null without keyframes. Before the first and after the last one, their values hold.
     */
    static float[] sample(List<Keyframe> keyframes, int tick) {
        if (keyframes.isEmpty()) return null;
        int next = 0;
        while (next < keyframes.size() && keyframes.get(next).getTimeInTicks() <= tick) next++;
        if (next == 0) return values(keyframes.getFirst());
        if (next == keyframes.size()) return values(keyframes.getLast());
        Keyframe from = keyframes.get(next - 1);
        Keyframe to = keyframes.get(next);
        float t = (tick - from.getTimeInTicks()) / (float) (to.getTimeInTicks() - from.getTimeInTicks());
        float[] a = values(from);
        float[] b = values(to);
        if (from.getInterpolationType() == InterpolationType.STEP) return a;
        boolean curve = from.getInterpolationType() == InterpolationType.CATMULLROM || to.getInterpolationType() == InterpolationType.CATMULLROM;
        float[] before = curve && next > 1 ? values(keyframes.get(next - 2)) : a;
        float[] after = curve && next + 1 < keyframes.size() ? values(keyframes.get(next + 1)) : b;
        boolean bezier = to.getInterpolationType() == InterpolationType.BEZIER;
        float[] result = new float[3];
        for (int i = 0; i < 3; i++) {
            if (curve) result[i] = catmullRom(before[i], a[i], b[i], after[i], t);
            else if (bezier) result[i] = MathToolkit.bezierLerp(a[i], b[i], t, 0.42f, 0.58f);
            else result[i] = MathToolkit.lerp(a[i], b[i], t);
        }
        return result;
    }

    private static float[] values(Keyframe keyframe) {
        return new float[]{keyframe.getDataX(), keyframe.getDataY(), keyframe.getDataZ()};
    }

    private static float catmullRom(float before, float a, float b, float after, float t) {
        float in = (b - before) / 2;
        float out = (after - a) / 2;
        return (2 * a - 2 * b + in + out) * t * t * t + (-3 * a + 3 * b - 2 * in - out) * t * t + in * t + a;
    }
}
