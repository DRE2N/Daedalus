package com.magmaguy.freeminecraftmodels.dataconverter;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.utils.LoopType;
import java.util.*;

public class AnimationBlueprint {

    private final HashMap<BoneBlueprint, List<Keyframe>> boneKeyframes = new HashMap<>();
    private final HashMap<BoneBlueprint, AnimationFrame[]> animationFrames = new HashMap<>();
    private LoopType loopType;
    private String animationName;
    private SkeletonBlueprint skeletonBlueprint;
    private int duration;

    public AnimationBlueprint(Object data, String modelName, SkeletonBlueprint skeletonBlueprint) {
        Map<String, Object> animationData;
        try {
            animationData = (Map<String, Object>) data;
        } catch (Exception e) {
            Daedalus.log("Failed to get animation data! Model format is not as expected, this version of BlockBench is not compatible with Daedalus!");
            e.printStackTrace();
            return;
        }

        this.skeletonBlueprint = skeletonBlueprint;
        initializeGlobalValues(animationData);

        if (animationData.get("animators") == null) return;
        //In BBModel files, each bone holds the data for their transformations, so data is stored from the bone's perspective
        ((Map<String, Object>) animationData.get("animators")).entrySet().forEach(pair -> initializeBones((Map<String, Object>) pair.getValue(), modelName, animationName));

        //Process the keyframes
        try {
            interpolateKeyframes();
        } catch (Exception e) {
            Daedalus.log("Failed to interpolate animations for model " + modelName + "! Animation name: " + animationName);
            e.printStackTrace();
        }
    }

    private void initializeGlobalValues(Map<String, Object> animationData) {
        //Parse global data for animation
        animationName = (String) animationData.get("name");
        loopType = LoopType.valueOf(((String) animationData.get("loop")).toUpperCase());
        duration = (int) Math.round(20 * (Double) animationData.get("length"));
    }

    private void initializeBones(Map<String, Object> animationData, String modelName, String animationName) {
        String boneName = (String) animationData.get("name");
        BoneBlueprint boneBlueprint = skeletonBlueprint.getBoneMap().get(boneName);
        //hitboxes do not get animated!
        if (boneName.equalsIgnoreCase("hitbox")) return;
        if (boneBlueprint == null) {
            Daedalus.log("Failed to get bone " + boneName + " from model " + modelName + "!");
            return;
        }
        List<Keyframe> keyframes = new ArrayList<>();
        for (Object keyframeData : (List) animationData.get("keyframes")) {
            keyframes.add(new Keyframe(keyframeData, modelName, animationName));
        }
        keyframes.sort(Comparator.comparingInt(Keyframe::getTimeInTicks));

        boneKeyframes.put(boneBlueprint, keyframes);
    }

    private void interpolateKeyframes() {
        boneKeyframes.forEach(this::interpolateBoneKeyframes);
    }

    private void interpolateBoneKeyframes(BoneBlueprint boneBlueprint, List<Keyframe> keyframes) {
        List<Keyframe> rotationKeyframes = new ArrayList<>();
        List<Keyframe> positionKeyframes = new ArrayList<>();
        List<Keyframe> scaleKeyframes = new ArrayList<>();
        for (Keyframe keyframe : keyframes) {
            switch (keyframe.getTransformationType()) {
                case ROTATION -> rotationKeyframes.add(keyframe);
                case POSITION -> positionKeyframes.add(keyframe);
                case SCALE -> scaleKeyframes.add(keyframe);
            }
        }

        AnimationFrame[] animationFramesArray = new AnimationFrame[duration];
        for (int i = 0; i < animationFramesArray.length; i++)
            animationFramesArray[i] = new AnimationFrame();

        //Interpolation time
        for (int tick = 0; tick < duration; tick++) {
            AnimationFrame frame = animationFramesArray[tick];
            float[] rotation = KeyframeSampler.sample(rotationKeyframes, tick);
            if (rotation != null) {
                frame.xRotation = rotation[0];
                frame.yRotation = rotation[1];
                frame.zRotation = rotation[2];
            }
            float[] position = KeyframeSampler.sample(positionKeyframes, tick);
            if (position != null) {
                frame.xPosition = position[0] / 16f;
                frame.yPosition = position[1] / 16f;
                frame.zPosition = position[2] / 16f;
            }
            float[] scale = KeyframeSampler.sample(scaleKeyframes, tick);
            if (scale != null) frame.scale = scale[0];
        }

        this.animationFrames.put(boneBlueprint, animationFramesArray);
    }

    // Getters
    public SkeletonBlueprint getSkeletonBlueprint() {
        return skeletonBlueprint;
    }

    public String getAnimationName() {
        return animationName;
    }
    public LoopType getLoopType() {
        return loopType;
    }

    public int getDuration() {
        return duration;
    }

    public HashMap<BoneBlueprint, AnimationFrame[]> getAnimationFrames() {
        return animationFrames;
    }

    public HashMap<BoneBlueprint, List<Keyframe>> getBoneKeyframes() {
        return boneKeyframes;
    }

}
