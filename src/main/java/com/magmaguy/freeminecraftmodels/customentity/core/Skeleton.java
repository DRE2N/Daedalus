package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntitiesClock;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.SkeletonBlueprint;
import com.magmaguy.freeminecraftmodels.packets.PacketBatch;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.joml.Quaternionfc;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;

public class Skeleton {

    private final List<BoneBlueprint> mainModel = new ArrayList<>();
    //In BlockBench models are referred to by name for animations, and names are unique
    private final HashMap<String, Bone> boneMap = new HashMap<>();
    private final SkeletonBlueprint skeletonBlueprint;
    private final SkeletonWatchers skeletonWatchers;
    private final List<Bone> nametags = new ArrayList<>();
    private float currentHeadPitch = 0;
    private float currentHeadYaw = 0;
//    private BukkitTask damageTintTask = null;
//    @Getter
//    @Setter
//    private DynamicEntity dynamicEntity = null; //todo: this wasn't in use?
    private ModeledEntity modeledEntity = null;
    private Bone rootBone = null;
    private boolean isMounted = false; // Track if bones are mounted as passengers

    public Skeleton(SkeletonBlueprint skeletonBlueprint, ModeledEntity modeledEntity) {
        this.skeletonBlueprint = skeletonBlueprint;
        this.modeledEntity = modeledEntity;
        skeletonBlueprint.getBoneMap().forEach((key, value) -> {
            if (value.getParent() == null) {
                Bone bone = new Bone(value, null, this);
                boneMap.put(key, bone);
                bone.getAllChildren(boneMap);
                rootBone = bone;
            }
        });
        skeletonWatchers = new SkeletonWatchers(this);
    }

    @Nullable
    public Location getCurrentLocation() {
       return modeledEntity.getLocation();
    }

    private static final double STILL = 1.0E-4;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private double lastZ = Double.NaN;
    private boolean moved = false;
    /** Where the model is during this pass. The same for all bones. */
    private Location place;
    private float lastHeadPitch = Float.NaN;
    private float lastHeadYaw = Float.NaN;
    private boolean headTurned = false;
    private Stance stance;

    /** What turns or changes the model as a whole. */
    private record Stance(float yaw, Quaternionfc rotation, Quaternionfc lean, boolean upsideDown, double scale, boolean mounted) {
    }

    /** Whether the whole model is somewhere else than in the last pass, not only parts of it. */
    boolean hasMoved() {
        return moved;
    }

    boolean hasHeadTurned() {
        return headTurned;
    }

    Location getPlace() {
        return place;
    }

    /** @return whether all bones have to be calculated again */
    private boolean beginPass(Location location) {
        place = location;
        float pitch = currentHeadPitch, yaw = currentHeadYaw;
        headTurned = pitch != lastHeadPitch || yaw != lastHeadYaw;
        lastHeadPitch = pitch;
        lastHeadYaw = yaw;
        checkMovement(location);
        Stance next = new Stance(location.getYaw(), modeledEntity.getRotation(), modeledEntity.getLean(), modeledEntity.isUpsideDown(), modeledEntity.getScaleModifier(), isMounted);
        boolean changed = !next.equals(stance);
        stance = next;
        return changed;
    }

    /** Moves the bones for everybody who sees them. */
    private void pass() {
        Location location = getCurrentLocation();
        if (location != null) rootBone.transform(beginPass(location));
    }

    private void checkMovement(Location location) {
        moved = !(Math.abs(location.getX() - lastX) < STILL && Math.abs(location.getY() - lastY) < STILL && Math.abs(location.getZ() - lastZ) < STILL);
        if (!moved) return;
        lastX = location.getX();
        lastY = location.getY();
        lastZ = location.getZ();
    }

    public void generateDisplays() {
        if (modeledEntity.getAnimationComponent() != null) modeledEntity.getAnimationComponent().catchUp();
        place = getCurrentLocation();
        rootBone.generateDisplay();
        boneMap.values().forEach(bone -> {
            if (bone.getBoneBlueprint().isNameTag()) nametags.add(bone);
        });
        spawned = true;
    }

    public void remove() {
        // Whatever that thread holds, waiting for it would keep the server from saving
        if (ModeledEntitiesClock.isStuck()) return;
        skeletonWatchers.close(() -> boneMap.values().forEach(Bone::remove));
    }

    public List<Bone> getNametags() {
        List<Bone> nametags = new ArrayList<>();
        for (Bone value : boneMap.values()) {
            if (value.getBoneBlueprint().isNameTag())
                nametags.add(value);
        }
        return nametags;
    }

    /**
     * Returns the map of bones the Skeleton has
     *
     * @return
     */
    public Collection<Bone> getBones() {
        return boneMap.values();
    }

    /** The clock already knows the model before the main thread has made its displays. */
    private volatile boolean spawned = false;
    private volatile boolean visibilityChanged = false;

    /**
     * @param hidden whether the matching bones should be gone or back
     * @param bones  gets the names from Blockbench
     */
    public void setBonesHidden(Predicate<String> bones, boolean hidden) {
        for (Bone bone : boneMap.values()) {
            if (bones.test(bone.getBoneBlueprint().getOriginalBoneName())) bone.setHidden(hidden);
        }
        visibilityChanged = true;
    }

    /** @param item null for the bones themselves */
    public void showItem(Predicate<String> bones, ItemStack item, float size) {
        for (Bone bone : boneMap.values()) {
            if (bones.test(bone.getBoneBlueprint().getOriginalBoneName())) bone.showItem(item, size);
        }
    }

    /** @param bones gets the names from Blockbench. Only the matching bones and what hangs on them are left */
    public void showOnly(Predicate<String> bones) {
        for (Bone bone : boneMap.values()) {
            boolean kept = false;
            for (Bone part = bone; part != null && !kept; part = part.getParent()) kept = bones.test(part.getBoneBlueprint().getOriginalBoneName());
            bone.setLeftOut(!kept);
        }
        visibilityChanged = true;
    }

    private boolean tinting = false;
    private int tintCounter = 0;
    private volatile float tintStrength = 1;

    /**
     * This updates animations. The plugin runs this automatically, don't use it unless you know what you're doing!
     */
    public void tick() {
        if (!spawned) return;
        // Before the watchers, so that a bone hidden from the start is never seen
        if (visibilityChanged) {
            visibilityChanged = false;
            if (!skeletonWatchers.exclusively(() -> boneMap.values().forEach(bone -> bone.applyVisibility(skeletonWatchers))))
                visibilityChanged = true;
        }
        // The owner of a model is the main thread, which has no time to look for walls. The clock does that, see watch()
        if (!modeledEntity.isTickedByOwner()) skeletonWatchers.tick();

        // handle tint animation
        boolean tinted = tinting;
        if (tinting) {
            tintCounter++;

            if (tintCounter <= 10) {
                // ramp from red (255,0,0) toward white (255,255,255)
                // At tintCounter=1: gAndB=0 -> Color(255,0,0) = red
                // At tintCounter=10: gAndB=255 -> Color(255,255,255) = white
                int gAndB = (int) (255 - tintStrength * (10 - tintCounter) * 255.0 / 9.0);
                Color tint = Color.fromRGB(255, gAndB, gAndB);
                boneMap.values().forEach(b -> b.colour(tint));
            } else {
                // after frame 10, either keep poofing (if dying) or finish
                if (!modeledEntity.isDying()) {
                    // done
                    tinting = false;
                    boneMap.values().forEach(b -> b.colour(Color.WHITE));
                } else if (modeledEntity.isRemoved()) {
                    // entity gone, cancel
                    tinting = false;
                } else {
                    // still dying: emit poofs every 5 ticks
                    if (tintCounter % 5 == 0) {
                        boneMap.values().forEach(b -> b.spawnParticles(Particle.POOF, .1, getSkeletonWatchers()));
                    }
                }
            }
        }

        if (getSkeletonWatchers().hasObservers()) {
            modeledEntity.getAnimationComponent().catchUp();
            if (!isPassDue(tinted)) return;
            pass();
            // Bones that did not move still have their colour to tell
            if (tinted) boneMap.values().forEach(Bone::sendChanges);
        }
    }

    /** Ticks between two passes, and what the clients take for each. */
    private int passInterval = 1;
    private int sincePass = 0;

    private boolean isPassDue(boolean tinted) {
        // Whoever moves a model by itself needs every frame
        boolean calm = !tinted && !modeledEntity.isTickedByOwner() && !modeledEntity.isDying() && modeledEntity.getLean() == null && !modeledEntity.getAnimationComponent().isBusy();
        int wanted = passInterval(calm, skeletonWatchers.getNearest());
        if (wanted != passInterval) {
            passInterval = wanted;
            sincePass = 0;
            boneMap.values().forEach(bone -> bone.setInterpolation(wanted));
            return true;
        }
        if (++sincePass < wanted) return false;
        sincePass = 0;
        return true;
    }

    static int passInterval(boolean calm, double nearest) {
        if (!calm) return 1;
        return nearest > DefaultConfig.distantUpdateDistance ? Math.max(DefaultConfig.calmUpdateInterval, DefaultConfig.distantUpdateInterval) : DefaultConfig.calmUpdateInterval;
    }

    /** Only finds out who sees the model. For the clock, while somebody else moves it. */
    public void watch() {
        if (spawned) skeletonWatchers.tick();
    }

    /**
     * @param strength how red it gets when it is hit, from 0 to 1. Something that is hit all the time should only blush.
     */
    public void setTintStrength(float strength) {
        tintStrength = Math.clamp(strength, 0, 1);
    }

    public void tint() {
        if (tintStrength == 0) return;
        // start (or restart) the tint animation
        tinting = true;
        tintCounter = 0;
    }

    public void teleport() {
        PacketBatch.together(() -> {
            rootBone.teleport();
            skeletonWatchers.resync(true);
        });
    }

    // Getters and Setters

    public SkeletonWatchers getSkeletonWatchers() {
        return skeletonWatchers;
    }

    public ModeledEntity getModeledEntity() {
        return modeledEntity;
    }

    public void setModeledEntity(ModeledEntity modeledEntity) {
        this.modeledEntity = modeledEntity;
    }

    public Bone getRootBone() {
        return rootBone;
    }

    public void setRootBone(Bone rootBone) {
        this.rootBone = rootBone;
    }

    public List<BoneBlueprint> getMainModel() {
        return mainModel;
    }

    public HashMap<String, Bone> getBoneMap() {
        return boneMap;
    }

    public SkeletonBlueprint getSkeletonBlueprint() {
        return skeletonBlueprint;
    }

    public float getCurrentHeadPitch() {
        return currentHeadPitch;
    }

    public void setCurrentHeadPitch(float currentHeadPitch) {
        this.currentHeadPitch = currentHeadPitch;
    }

    public float getCurrentHeadYaw() {
        return currentHeadYaw;
    }

    public void setCurrentHeadYaw(float currentHeadYaw) {
        this.currentHeadYaw = currentHeadYaw;
    }

    public boolean isMounted() {
        return isMounted;
    }

    public void setMounted(boolean mounted) {
        isMounted = mounted;
    }

}
