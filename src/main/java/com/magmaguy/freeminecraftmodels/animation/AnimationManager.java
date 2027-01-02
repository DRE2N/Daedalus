package com.magmaguy.freeminecraftmodels.animation;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.customentity.core.Bone;
import com.magmaguy.freeminecraftmodels.dataconverter.AnimationFrame;
import com.magmaguy.freeminecraftmodels.dataconverter.AnimationsBlueprint;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class AnimationManager {
    private final Map<AnimationStateType, IAnimState> states = new EnumMap<>(AnimationStateType.class);
    private final ModeledEntity modeledEntity;
    private final Animations animations;
    private IAnimState current;
    private IAnimState nextQueued;
    private AnimationStateType lastCommitted;
    /** Ticks in which one animation passes into the next. */
    private static final int FADE_TICKS = 4;
    private final Map<Bone, Pose> fadeFrom = new HashMap<>();
    /** What the model would show if somebody had seen the last tick, or null if it does. */
    private Animation skippedAnimation;
    private int skippedFrame;
    private boolean skippedMix;
    private int fade;
    private int fadeTicks;

    private record Pose(Quaternionf rotation, Vector3f translation, float scale) {
    }

    public AnimationManager(ModeledEntity modeledEntity, AnimationsBlueprint bp) {
        this.modeledEntity = modeledEntity;
        this.animations = new Animations(bp, modeledEntity);

        // register states
        if (animations.getAnimations().get("idle") != null)
            states.put(AnimationStateType.IDLE, new IdleState(modeledEntity, new AnimationStateConfig(animations.getAnimations().get("idle"), true)));
        if (animations.getAnimations().get("walk") != null)
            states.put(AnimationStateType.WALK, new WalkState(modeledEntity, new AnimationStateConfig(animations.getAnimations().get("walk"), true)));
        if (animations.getAnimations().get("attack") != null)
            states.put(AnimationStateType.ATTACK, new AttackState(new AnimationStateConfig(animations.getAnimations().get("attack"), false)));
        if (animations.getAnimations().get("death") != null)
            states.put(AnimationStateType.DEATH, new DeathState(modeledEntity, new AnimationStateConfig(animations.getAnimations().get("death"), false)));
        if (animations.getAnimations().get("spawn") != null)
            states.put(AnimationStateType.SPAWN, new SpawnState(new AnimationStateConfig(animations.getAnimations().get("spawn"), false)));
        lastCommitted = null;

        // start with spawn or idle
        current = states.get(AnimationStateType.SPAWN) != null
                ? states.get(AnimationStateType.SPAWN)
                : states.get(AnimationStateType.IDLE);
        if (current != null) {
            current.enter();
            // Otherwise it would show up in the pose it was built in, before the first frame moves it.
            skippedAnimation = current.getAnimation();
        }
    }

    private void transitionTo(IAnimState target) {
        transitionTo(target, FADE_TICKS);
    }

    private void transitionTo(IAnimState target, int fadeTicks) {
        if (target == null || target == current) return;
        beginFade(fadeTicks);
        if (current == null) {
            current = target;
            current.enter();
            //Daedalus.log("Entering new animation state: " + current.getClass().getSimpleName());
            return;
        }
        current.exit();
        if (!(current instanceof CustomAnimationState)) {
            lastCommitted = current.getType();
        }
        current = target;
        current.enter();
        //Daedalus.log("Transitioning to " + current.getClass().getSimpleName());
    }

    /**
     * Play either a built-in state (idle, walk, attack, death, spawn)
     * or a data-driven animation by name.
     *
     * @param name           name of the animation/state (case-insensitive)
     * @param blendAnimation if true, queue it behind the current; if false, interrupt immediately
     * @param loop           only applies for custom animations
     * @return true if the animation exists and was scheduled
     */
    public synchronized boolean play(String name, boolean blendAnimation, boolean loop) {
        return play(name, blendAnimation, loop, FADE_TICKS);
    }

    /**
     * @param fadeTicks how long it takes to pass from the pose it has now into the animation
     */
    public synchronized boolean play(String name, boolean blendAnimation, boolean loop, int fadeTicks) {
        // 1) try built-in
        AnimationStateType st = null;
        try {
            st = AnimationStateType.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ignored) {
        }

        if (st != null && states.containsKey(st)) {
            IAnimState builtIn = states.get(st);
            if (blendAnimation) nextQueued = builtIn;
            else transitionTo(builtIn, fadeTicks);
            return true;
        }

        // 2) fallback to custom
        Animation anim = animations.getAnimations().get(name);
        if (anim == null) {
            Daedalus.log("Failed to play animation: " + name + " - animation not found.");
            return false;
        }

        CustomAnimationState custom = new CustomAnimationState(
                modeledEntity,
                anim,
                loop,
                lastCommitted != null ? lastCommitted : AnimationStateType.IDLE
        );

        if (blendAnimation) nextQueued = custom;
        else transitionTo(custom, fadeTicks);
        //Daedalus.log("Playing animation: " + name);
        return true;
    }


    /** Plays only this animation from now on, without what usually belongs to names such as "walk" or "death". */
    public synchronized boolean loop(String name) {
        Animation animation = animations.getAnimations().get(name);
        if (animation == null) return false;
        nextQueued = null;
        current = new CustomAnimationState(modeledEntity, animation, true, AnimationStateType.IDLE);
        current.enter();
        return true;
    }

    public synchronized void stop() {
        transitionTo(states.get(AnimationStateType.IDLE));
    }

    /**
     * @return whether something plays that walking or standing must not interrupt
     */
    public synchronized boolean isBusy() {
        if (current == null || current == states.get(AnimationStateType.IDLE) || current == states.get(AnimationStateType.WALK)) return false;
        return current.isLoop() || current.getType() == AnimationStateType.DEATH || current.getAnimation().getCounter() < current.getAnimation().getAnimationBlueprint().getDuration();
    }

    public synchronized AnimationStateType getCurrentType() {
        return current == null ? null : current.getType();
    }

    /** Poses the model as if somebody had seen it all the time. */
    public synchronized void catchUp() {
        if (skippedAnimation == null) return;
        pose(skippedAnimation, skippedFrame);
        if (skippedMix) mix();
        skippedAnimation = null;
    }

    private void beginFade(int ticks) {
        catchUp();
        fadeFrom.clear();
        fade = 0;
        fadeTicks = current == null ? 0 : ticks;
        if (fadeTicks <= 0) return;
        for (Bone bone : modeledEntity.getSkeleton().getBones()) {
            Vector3f rotation = bone.getAnimationRotation();
            fadeFrom.put(bone, new Pose(new Quaternionf().rotationZYX(rotation.z, rotation.y, rotation.x), new Vector3f(bone.getAnimationTranslation()), Math.abs(bone.getAnimationScale())));
        }
    }

    /** Mixes the new animation with the pose that the model had when it began. */
    private void mix() {
        float t = fade / (float) (fadeTicks + 1);
        float share = t * t * (3 - 2 * t);
        fadeFrom.forEach((bone, from) -> {
            Vector3f rotation = bone.getAnimationRotation();
            Vector3f mixed = new Quaternionf(from.rotation()).slerp(new Quaternionf().rotationZYX(rotation.z, rotation.y, rotation.x), share).getEulerAnglesZYX(new Vector3f());
            bone.updateAnimationRotation(Math.toDegrees(mixed.x), Math.toDegrees(mixed.y), Math.toDegrees(mixed.z));
            Vector3f moved = new Vector3f(from.translation()).lerp(bone.getAnimationTranslation(), share);
            bone.updateAnimationTranslation(moved.x, moved.y, moved.z);
            bone.updateAnimationScale(from.scale() + (Math.abs(bone.getAnimationScale()) - from.scale()) * share);
        });
    }

    public synchronized void tick() {
        if (current == null) return; //todo: this is probably not the best solution as it would block playing animations if there's no idle probably

        // 1) let the state update its own “finished” logic
        current.update();

        // 2) render one frame of whatever the current state holds
        renderCurrentFrame();

        // 3) handle transitions (including blends)
        if (nextQueued != null) {
            transitionTo(nextQueued);
            nextQueued = null;
        } else {
            current.nextState().ifPresent(stateType -> {
                IAnimState next = states.get(stateType);
                transitionTo(next);
            });
        }
    }

    private void renderCurrentFrame() {
        Animation anim = current.getAnimation();
        boolean loop = current.isLoop();
        int duration = anim.getAnimationBlueprint().getDuration();
        long counter = anim.getCounter();

        if (duration == 0) return; //todo: this is just a temp solution, I have to look into the ability to switch

        // if non-looping and we’re past the end, just don’t render further
        if (!loop && counter >= duration) {
            return;
        }

        // compute frame index: either modulo (loop) or clamp to last frame
        int frame;
        if (loop) {
            frame = (int) (counter % duration);
        } else {
            frame = (int) Math.min(counter, duration - 1);
        }

        boolean mixes = fade < fadeTicks;
        if (mixes) fade++;
        if (modeledEntity.getSkeleton().getSkeletonWatchers().hasObservers()) {
            skippedAnimation = null;
            pose(anim, frame);
            if (mixes) mix();
        } else {
            skippedAnimation = anim;
            skippedFrame = frame;
            skippedMix = mixes;
        }

        // advance the counter for next tick
        anim.incrementCounter();
    }

    /** Applies rotations/translations/scales in one pass. */
    private static void pose(Animation anim, int frame) {
        anim.getAnimationFrames().forEach((part, frames) -> {
            if (frames == null || frames.length <= frame) {
                // reset to default
                part.updateAnimationRotation(0, 0, 0);
                part.updateAnimationTranslation(0, 0, 0);
                part.updateAnimationScale(1f);
            } else {
                AnimationFrame f = frames[frame];
                part.updateAnimationRotation(f.xRotation, f.yRotation, f.zRotation);
                part.updateAnimationTranslation(f.xPosition, f.yPosition, f.zPosition);
                part.updateAnimationScale(f.scale != null ? f.scale : 1f);
            }
        });
    }

    public boolean hasAnimation(String animationName) {
        return animations.getAnimations().containsKey(animationName);
    }
}
