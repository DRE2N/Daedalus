package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;
import com.magmaguy.freeminecraftmodels.thirdparty.BedrockChecker;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class Bone {
    /** Hecate marks players with it once they have loaded the resource pack. */
    private static final String PACK_LOADED = "erethon_skill_vfx_loaded";

    private final BoneBlueprint boneBlueprint;
    private final List<Bone> boneChildren = new ArrayList<>();
    private final Bone parent;
    private final Skeleton skeleton;
    private final BoneTransforms boneTransforms;
    private final Vector3f animationTranslation = new Vector3f();
    private final Vector3f animationRotation = new Vector3f();
    private float animationScale = -1;
    /** Whether the animation has moved it since the last pass. */
    private volatile boolean posed = true;
    /** What was asked for, by any thread. */
    private volatile boolean hidden = false;
    /** Like hidden, but what hangs on it can still be seen. */
    private volatile boolean leftOut = false;
    /** What the viewers have been told. Follows with the next tick of the model. */
    private boolean withheld = false;

    public Bone(BoneBlueprint boneBlueprint, Bone parent, Skeleton skeleton) {
        this.boneBlueprint = boneBlueprint;
        this.parent = parent;
        this.skeleton = skeleton;
        this.boneTransforms = new BoneTransforms(this, parent);
        for (BoneBlueprint child : boneBlueprint.getBoneBlueprintChildren())
            boneChildren.add(new Bone(child, this, skeleton));
    }

    public void updateAnimationTranslation(float x, float y, float z) {
        if (animationTranslation.equals(x, y, z)) return;
        animationTranslation.set(x, y, z);
        posed = true;
    }

    public void updateAnimationRotation(double x, double y, double z) {
        float radiansX = (float) Math.toRadians(x), radiansY = (float) Math.toRadians(y), radiansZ = (float) Math.toRadians(z);
        if (animationRotation.equals(radiansX, radiansY, radiansZ)) return;
        animationRotation.set(radiansX, radiansY, radiansZ);
        posed = true;
    }

    public void updateAnimationScale(float animationScale) {
        if (this.animationScale == animationScale) return;
        posed = true;
        this.animationScale = animationScale;
    }

    //Note that several optimizations might be possible here, but that syncing with a base entity is necessary.
    public void transform() {
        transform(true);
    }

    /**
     * Leaves everything out that is still where it was in the last pass.
     *
     * @param changed whether what it hangs on has changed
     */
    void transform(boolean changed) {
        changed |= posed || boneBlueprint.isHead() && skeleton.hasHeadTurned();
        if (changed) {
            posed = false;
            boneTransforms.transform();
        }
        for (Bone child : boneChildren) child.transform(changed);
        if (changed || skeleton.hasMoved()) skeleton.getSkeletonWatchers().sendPackets(this);
    }

    public void generateDisplay() {
        boneTransforms.generateDisplay();
        boneChildren.forEach(Bone::generateDisplay);
    }

    void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    void setLeftOut(boolean leftOut) {
        this.leftOut = leftOut;
    }

    /** Whether it or a bone it hangs on is hidden, or only itself is left out. */
    public boolean isHidden() {
        return leftOut || isTakenOff();
    }

    private boolean isTakenOff() {
        return hidden || parent != null && parent.isTakenOff();
    }

    /**
     * Takes the display away from its viewers or gives it back to them. Players who come later are covered by
     * {@link #displayTo}, which must not run in between.
     */
    synchronized void applyVisibility(SkeletonWatchers watchers) {
        boolean hide = isHidden();
        if (hide == withheld) return;
        withheld = hide;
        if (hide) {
            if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().hideFromAll();
            if (boneTransforms.getPacketTextDisplayEntity() != null) boneTransforms.getPacketTextDisplayEntity().hideFromAll();
            return;
        }
        boneTransforms.catchUp();
        // Only asked now, as others add viewers from their own threads.
        for (UUID viewer : watchers.getViewers()) {
            Player player = Bukkit.getPlayer(viewer);
            if (player != null) displayTo(player);
        }
    }

    public void setNameVisible(boolean visible) {
        boneChildren.forEach(child -> child.setNameVisible(visible));
    }

    public void remove() {
        if (boneTransforms.getPacketTextDisplayEntity() != null)
            boneTransforms.getPacketTextDisplayEntity().remove();
        if (boneTransforms.getPacketArmorStandEntity() != null) boneTransforms.getPacketArmorStandEntity().remove();
        if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().remove();
        boneChildren.forEach(Bone::remove);
    }

    protected void getAllChildren(HashMap<String, Bone> children) {
        boneChildren.forEach(child -> {
            children.put(child.getBoneBlueprint().getBoneName(), child);
            child.getAllChildren(children);
        });
    }

    public void sendUpdatePacket() {
        boneTransforms.sendUpdatePacket();
    }

    boolean warned = false;

    public synchronized void displayTo(Player player) {
        // It may have been hidden just now, before the viewers were told
        if (withheld || isHidden()) return;
        boolean isBedrock = BedrockChecker.isBedrock(player);
        if (isBedrock && DefaultConfig.sendCustomModelsToBedrockClients) return;
        if (boneBlueprint.isNameTag()) {
            if (boneTransforms.getPacketTextDisplayEntity() == null) {
                if (!warned) {
                    Daedalus.log("nametag bone did not spawn name tag");
                    warned = true;
                }
                return;
            }
            boneTransforms.getPacketTextDisplayEntity().displayTo(player);
        }
        else if (boneTransforms.getPacketDisplayEntity() != null)
            boneTransforms.getPacketDisplayEntity().displayTo(player);
    }

    public void hideFrom(UUID playerUUID) {
        Player player = Bukkit.getPlayer(playerUUID);
        if (player == null) forget(playerUUID);
        else hideFrom(player);
    }

    void hideFrom(Player player) {
        if (boneTransforms.getPacketTextDisplayEntity() != null)
            boneTransforms.getPacketTextDisplayEntity().hideFrom(player);
        if (boneTransforms.getPacketArmorStandEntity() != null)
            boneTransforms.getPacketArmorStandEntity().hideFrom(player);
        if (boneTransforms.getPacketDisplayEntity() != null)
            boneTransforms.getPacketDisplayEntity().hideFrom(player);
    }

    /** Somebody who has left the server does not count as a viewer anymore. */
    void forget(UUID player) {
        if (boneTransforms.getPacketTextDisplayEntity() != null) boneTransforms.getPacketTextDisplayEntity().forget(player);
        if (boneTransforms.getPacketArmorStandEntity() != null) boneTransforms.getPacketArmorStandEntity().forget(player);
        if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().forget(player);
    }

    void showItem(ItemStack item, float size) {
        boneTransforms.showItem(item, size);
        posed = true;
    }

    public void setHorseLeatherArmorColor(Color color) {
        // Bedrock support would colour the armor stand here
        if (boneTransforms.getPacketDisplayEntity() != null)
            boneTransforms.getPacketDisplayEntity().setHorseLeatherArmorColor(color);
    }

    void colour(Color color) {
        if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().colour(color);
    }

    void setInterpolation(int ticks) {
        if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().setInterpolation(ticks);
    }

    void sendChanges() {
        if (boneTransforms.getPacketDisplayEntity() != null) boneTransforms.getPacketDisplayEntity().sendChanges();
    }

    /** Only for viewers without the resource pack. Models tick on their own threads, where the world cannot be asked for players. */
    void spawnParticles(Particle particle, double speed, SkeletonWatchers watchers) {
        if (isHidden()) return;
        Location boneLocation;
        if (boneTransforms.getPacketDisplayEntity() != null) {
            boneLocation = boneTransforms.getDisplayEntityTargetLocation();
        } else if (boneTransforms.getPacketArmorStandEntity() != null) {
            boneLocation = boneTransforms.getArmorStandTargetLocation();
        } else {
            return;
        }
        if (boneLocation.getWorld() == null) return;
        for (UUID id : watchers.getViewers()) {
            Player viewer = Bukkit.getPlayer(id);
            if (viewer != null && !viewer.hasMetadata(PACK_LOADED)) viewer.spawnParticle(particle, boneLocation, 1, 1, 1, 1, speed);
        }
    }

    public void teleport() {
        sendTeleportPacket();
        boneChildren.forEach(Bone::teleport);
    }

    private void sendTeleportPacket() {
        if (boneTransforms.getPacketArmorStandEntity() != null) {
            boneTransforms.getPacketArmorStandEntity().teleport(boneTransforms.getArmorStandTargetLocation());
        }
        if (boneTransforms.getPacketDisplayEntity() != null) {
            boneTransforms.placeDisplay();
        }
    }

    // Getters
    public String getBoneName() {
        return boneBlueprint.getBoneName();
    }

    public Vector3f getAnimationTranslation() {
        return animationTranslation;
    }

    public Vector3f getAnimationRotation() {
        return animationRotation;
    }

    public float getAnimationScale() {
        return animationScale;
    }

    public BoneTransforms getBoneTransforms() {
        return boneTransforms;
    }

    public List<Bone> getBoneChildren() {
        return boneChildren;
    }

    public Bone getParent() {
        return parent;
    }

    public Skeleton getSkeleton() {
        return skeleton;
    }

    public BoneBlueprint getBoneBlueprint() {
        return boneBlueprint;
    }

}
