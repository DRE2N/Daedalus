package com.magmaguy.freeminecraftmodels.props;

import com.google.gson.Gson;
import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.dataconverter.AnimationBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.CubeBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.FileModelConverter;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A model as one item, so that a single display shows all of it. The item puts the bones of the model together in the
 * pose that they have in Blockbench, and uses the same files in the resource pack as the animated model.
 *
 * @param min      the lowest corner in blocks, seen from the point where the prop stands
 * @param animations the names of the animations that a prop of this model can play
 * @param problems what someone who made the model should know
 */
public record PropModel(String id, Vector3fc min, Vector3fc max, List<String> animations, List<String> problems) {

    /** Bones are smaller in the resource pack, so that more fits between the borders of the format. */
    private static final float PACK_SCALE = 1 / BoneBlueprint.ARMOR_STAND_HEAD_SIZE_MULTIPLIER;
    private static final Gson GSON = new Gson();

    private static volatile Map<String, PropModel> models = Map.of();

    public static @Nullable PropModel get(String id) {
        return models.get(id);
    }

    public static Collection<String> ids() {
        return models.keySet();
    }

    /** What it does while nothing happens, or null if it has no animations. */
    public @Nullable String usualAnimation() {
        return animations.stream().filter("idle"::equalsIgnoreCase).findFirst().orElse(animations.isEmpty() ? null : animations.getFirst());
    }

    static NamespacedKey itemKey(String id) {
        return new NamespacedKey("erethon", "prop/" + id);
    }

    /** Writes the items of all models into the resource pack. */
    public static void generate(Collection<FileModelConverter> converters, Path items) {
        Map<String, PropModel> generated = new TreeMap<>();
        for (FileModelConverter converter : converters) {
            try {
                PropModel model = generate(converter, items.resolve("prop"));
                if (model != null) generated.put(model.id, model);
            } catch (IOException | RuntimeException e) {
                Daedalus.log("Model " + converter.getID() + " cannot be used as a prop: " + e);
            }
        }
        models = generated;
    }

    private static @Nullable PropModel generate(FileModelConverter converter, Path folder) throws IOException {
        List<BoneBlueprint> bones = new ArrayList<>(converter.getSkeletonBlueprint().getBoneMap().values());
        bones.removeIf(bone -> bone.getCubes().isEmpty() || bone.getOriginalBoneName().startsWith("b_")
                || bone.getOriginalBoneName().equalsIgnoreCase("hitbox"));
        if (bones.isEmpty()) return null;
        // Players download the pack again if anything in it changes, also the order.
        bones.sort(Comparator.comparing(BoneBlueprint::getBoneName));

        Matrix4f origin = new Matrix4f();
        if (converter.isBlockFormat()) origin.translate(-0.5f, 0, -0.5f);
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY), max = new Vector3f(Float.NEGATIVE_INFINITY);
        List<String> problems = new ArrayList<>();
        List<Map<String, Object>> parts = new ArrayList<>();
        for (BoneBlueprint bone : bones) {
            Matrix4f place = origin.mul(rest(bone), new Matrix4f()).scale(PACK_SCALE).translate(-0.5f, -0.5f, -0.5f);
            for (CubeBlueprint cube : bone.getCubes()) addCorners(place, cube, min, max);
            parts.add(part(bone.getBoneName(), new Matrix4f().translation(0.5f, 0.5f, 0.5f).mul(place)));
            if (bone.isTooLarge()) {
                String name = bone == converter.getSkeletonBlueprint().getLooseCubes() ? "The cubes outside of any group are"
                        : "The group \"" + bone.getOriginalBoneName() + "\" is";
                problems.add(name + " larger than 7.5 blocks, which Minecraft cannot show. Split it into several groups.");
            }
        }
        List<String> animations = converter.getAnimationsBlueprint() == null ? List.of()
                : converter.getAnimationsBlueprint().getAnimations().values().stream().filter(animation -> animation.getDuration() > 0)
                .map(AnimationBlueprint::getAnimationName).sorted().toList();
        if (!animations.isEmpty() && converter.getSkeletonBlueprint().getLooseCubes() != null) {
            problems.add("Some cubes are outside of any group. They are missing while the prop plays an animation.");
        }
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("type", "minecraft:composite");
        model.put("models", parts);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(converter.getID() + ".json"), GSON.toJson(Map.of("model", model)));
        return new PropModel(converter.getID(), min, max, animations, List.copyOf(problems));
    }

    /** Where the middle of a bone is and how it is turned while no animation plays. */
    private static Matrix4f rest(BoneBlueprint bone) {
        BoneBlueprint parent = bone.getParent();
        Matrix4f matrix = parent == null ? new Matrix4f() : rest(parent).translate(parent.getModelCenter().negate());
        Vector3f toMiddle = bone.getBlueprintModelPivot();
        Vector3f rotation = bone.getBlueprintOriginalBoneRotation();
        return matrix.translate(bone.getModelCenter().sub(toMiddle))
                .rotateZYX(rotation.z, rotation.y, rotation.x)
                .translate(toMiddle);
    }

    private static void addCorners(Matrix4fc place, CubeBlueprint cube, Vector3f min, Vector3f max) {
        for (int corner = 0; corner < 8; corner++) {
            Vector3f point = new Vector3f((corner & 1) == 0 ? cube.getFrom().x : cube.getTo().x,
                    (corner & 2) == 0 ? cube.getFrom().y : cube.getTo().y,
                    (corner & 4) == 0 ? cube.getFrom().z : cube.getTo().z).div(16);
            place.transformPosition(point);
            min.min(point);
            max.max(point);
        }
    }

    private static Map<String, Object> part(String model, Matrix4f place) {
        Vector3f translation = place.getTranslation(new Vector3f());
        Quaternionf rotation = place.getNormalizedRotation(new Quaternionf());
        Vector3f scale = place.getScale(new Vector3f());
        Map<String, Object> transformation = new LinkedHashMap<>();
        transformation.put("translation", rounded(translation.x, translation.y, translation.z));
        transformation.put("left_rotation", rounded(rotation.x, rotation.y, rotation.z, rotation.w));
        transformation.put("scale", rounded(scale.x, scale.y, scale.z));
        transformation.put("right_rotation", List.of(0, 0, 0, 1));
        Map<String, Object> tint = new LinkedHashMap<>();
        tint.put("type", "minecraft:dye");
        tint.put("default", -1);
        Map<String, Object> part = new LinkedHashMap<>();
        part.put("type", "minecraft:model");
        part.put("model", model);
        part.put("tints", List.of(tint));
        part.put("transformation", transformation);
        return part;
    }

    private static List<Double> rounded(float... values) {
        List<Double> result = new ArrayList<>();
        for (float value : values) result.add(Math.round(value * 1e6) / 1e6);
        return result;
    }
}
