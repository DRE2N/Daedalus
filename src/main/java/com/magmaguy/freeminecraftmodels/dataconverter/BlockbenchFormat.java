package com.magmaguy.freeminecraftmodels.dataconverter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the files of Blockbench 5 into what older versions wrote, which is what everything else here reads. Since
 * version 5, bones are in a list of their own and the outliner only refers to them, and keyframes turn and move the
 * other way around on some axes.
 */
final class BlockbenchFormat {

    private BlockbenchFormat() {
    }

    static void normalize(Map<?, ?> model) {
        if (!(model.get("meta") instanceof Map<?, ?> meta) || !(meta.get("format_version") instanceof String version)) return;
        if (major(version) < 5) return;
        if (model.get("groups") instanceof List<?> groups && model.get("outliner") instanceof List<?> outliner) {
            Map<Object, Map<String, Object>> bones = new HashMap<>();
            for (Object group : groups) {
                if (group instanceof Map<?, ?> bone) bones.put(bone.get("uuid"), cast(bone));
            }
            fill(outliner, bones);
        }
        if (!(model.get("animations") instanceof List<?> animations)) return;
        for (Object animation : animations) {
            if (!(animation instanceof Map<?, ?> data) || !(data.get("animators") instanceof Map<?, ?> animators)) continue;
            for (Object animator : animators.values()) {
                if (!(animator instanceof Map<?, ?> bone)) continue;
                // Bones without keyframes have no list at all.
                if (!(bone.get("keyframes") instanceof List<?> keyframes)) {
                    cast(bone).put("keyframes", List.of());
                    continue;
                }
                for (Object keyframe : keyframes) turnAround(cast((Map<?, ?>) keyframe));
            }
        }
    }

    private static int major(String version) {
        try {
            return Integer.parseInt(version.split("\\.")[0]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void fill(List<?> nodes, Map<Object, Map<String, Object>> bones) {
        for (Object node : nodes) {
            if (!(node instanceof Map<?, ?> entry)) continue;
            Map<String, Object> target = cast(entry);
            Map<String, Object> bone = bones.get(target.get("uuid"));
            if (bone != null) {
                bone.forEach((key, value) -> {
                    // The list of bones has empty children, and only the outliner knows the real ones.
                    if (!key.equals("children")) target.put(key, value);
                });
            }
            if (target.get("children") instanceof List<?> children) fill(children, bones);
        }
    }

    private static void turnAround(Map<String, Object> keyframe) {
        if (!(keyframe.get("data_points") instanceof List<?> points)) return;
        String[] axes = "rotation".equals(keyframe.get("channel")) ? new String[]{"x", "y"}
                : "position".equals(keyframe.get("channel")) ? new String[]{"x"} : new String[0];
        for (Object point : points) {
            Map<String, Object> values = cast((Map<?, ?>) point);
            for (String axis : axes) values.computeIfPresent(axis, (key, value) -> negate(value));
        }
    }

    private static Object negate(Object value) {
        if (value instanceof Double number) return -number;
        if (value instanceof String text) {
            try {
                return String.valueOf(-Double.parseDouble(text.trim()));
            } catch (NumberFormatException e) {
                // Expressions are reported when the keyframe is read.
                return value;
            }
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }
}
