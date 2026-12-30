package com.magmaguy.freeminecraftmodels.animation;

import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.customentity.core.Bone;
import com.magmaguy.freeminecraftmodels.dataconverter.AnimationBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.AnimationFrame;
import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;

import java.util.HashMap;

public class Animation {
    private final AnimationBlueprint animationBlueprint;
    private final ModeledEntity modeledEntity;
    /** Only there once it plays. A boss has dozens of animations and most models never get past the first two. */
    private HashMap<Bone, AnimationFrame[]> animationFrames;
    private int counter = 0;

    public void incrementCounter() {
        counter++;
    }

    public Animation(AnimationBlueprint animationBlueprint, ModeledEntity modeledEntity) {
        this.animationBlueprint = animationBlueprint;
        this.modeledEntity = modeledEntity;
    }

    public void resetCounter() {
        counter = 0;
    }

    public AnimationBlueprint getAnimationBlueprint() {
        return animationBlueprint;
    }

    /** @return the frames for every bone, or null for those that it does not move */
    public synchronized HashMap<Bone, AnimationFrame[]> getAnimationFrames() {
        if (animationFrames == null) {
            animationFrames = new HashMap<>();
            HashMap<BoneBlueprint, AnimationFrame[]> frames = animationBlueprint.getAnimationFrames();
            for (Bone bone : modeledEntity.getSkeleton().getBones()) animationFrames.put(bone, frames.get(bone.getBoneBlueprint()));
        }
        return animationFrames;
    }

    public AnimationFrame[] getAnimationFramesForBone(Bone bone) {
        return getAnimationFrames().get(bone);
    }

    public int getCounter() {
        return counter;
    }
}
