package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;
import com.magmaguy.freeminecraftmodels.packets.PacketArmorStand;
import com.magmaguy.freeminecraftmodels.packets.PacketBoneEntity;
import com.magmaguy.freeminecraftmodels.packets.PacketTextDisplayEntity;
import com.magmaguy.freeminecraftmodels.utils.TransformationMatrix;
import net.kyori.adventure.text.Component;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public class BoneTransforms {

    private static final double ABOVE_GROUND = 0.1;

    private final Bone parent;
    private final Bone bone;
    private final TransformationMatrix localMatrix = new TransformationMatrix();
    private final TransformationMatrix globalMatrix = new TransformationMatrix();
    private final TransformationMatrix globalMatrixNoYaw = new TransformationMatrix(); // For mounted entities
    // The blueprint makes a copy each time it is asked
    private final Vector3f pivot;
    private final Vector3f modelCenter;
    private final Vector3f originalRotation;
    private final BonePlacement placement = new BonePlacement();
    private PacketArmorStand packetArmorStandEntity = null;
    private PacketBoneEntity packetDisplayEntity = null;
    private PacketTextDisplayEntity packetTextDisplayEntity = null;
    private final TransformationMatrix gripMatrix = new TransformationMatrix();
    /** How large an item is in place of the bone, 0 while there is none. */
    private volatile float itemSize = 0;

    public BoneTransforms(Bone bone, Bone parent) {
        this.bone = bone;
        this.parent = parent;
        pivot = bone.getBoneBlueprint().getBlueprintModelPivot();
        modelCenter = bone.getBoneBlueprint().getModelCenter();
        originalRotation = bone.getBoneBlueprint().getBlueprintOriginalBoneRotation();
    }

    public void setTextDisplayText(Component text) {
        if (packetTextDisplayEntity == null) return;
        packetTextDisplayEntity.setText(text);
    }

    public void setTextDisplayVisible(boolean visible) {
        if (packetTextDisplayEntity == null) return;
    }

    public void transform() {
        updateLocalTransform();
        updateGlobalTransform();
    }

    public void updateGlobalTransform() {
        if (parent != null) {
            TransformationMatrix.multiplyMatrices(parent.getBoneTransforms().globalMatrix, localMatrix, globalMatrix);
            if (bone.getSkeleton().isMounted()) {
                TransformationMatrix.multiplyMatrices(parent.getBoneTransforms().globalMatrixNoYaw, getLocalMatrixNoYaw(), globalMatrixNoYaw);
            }
            if (bone.getBoneBlueprint().isHead() && bone.getSkeleton().getModeledEntity().getRotation() == null) {
                double[] inheritedScale = globalMatrix.getScale();

                globalMatrix.resetRotation();
                float yaw = -bone.getSkeleton().getCurrentHeadYaw() + 180;
                globalMatrix.rotateY((float) Math.toRadians(yaw));
                globalMatrix.rotateX(-(float) Math.toRadians(bone.getSkeleton().getCurrentHeadPitch()));

                // Reapply the inherited scale
                globalMatrix.scale(inheritedScale[0], inheritedScale[1], inheritedScale[2]);

                if (bone.getSkeleton().isMounted()) {
                    // Do the same for the no-yaw matrix
                    double[] inheritedScaleNoYaw = globalMatrixNoYaw.getScale();
                    globalMatrixNoYaw.resetRotation();
                    globalMatrixNoYaw.rotateY((float) Math.toRadians(yaw));
                    globalMatrixNoYaw.rotateX(-(float) Math.toRadians(bone.getSkeleton().getCurrentHeadPitch()));
                    globalMatrixNoYaw.scale(inheritedScaleNoYaw[0], inheritedScaleNoYaw[1], inheritedScaleNoYaw[2]);
                }
            }
        } else {
            // Root bone case - copy localMatrix to globalMatrix
            globalMatrix.set(localMatrix);
            if (bone.getSkeleton().isMounted()) {
                // For root bone when mounted, use the no-yaw local matrix
                globalMatrixNoYaw.set(getLocalMatrixNoYaw());
            }
        }
    }

    private TransformationMatrix getLocalMatrixNoYaw() {
        TransformationMatrix matrixNoYaw = new TransformationMatrix();
        transformLocally(matrixNoYaw);
        return matrixNoYaw;
    }

    public void updateLocalTransform() {
        localMatrix.resetToIdentityMatrix();
        transformLocally(localMatrix);
        rotateByEntityYaw();
    }

    /** Everything but the direction of the whole model. */
    private void transformLocally(TransformationMatrix matrix) {
        matrix.translateLocal(-pivot.x, -pivot.y, -pivot.z);

        //Shift to model center
        matrix.translateLocal(modelCenter);
        //The bone is relative to its parent, so remove the offset of the parent
        if (parent != null) {
            Vector3f parentCenter = parent.getBoneTransforms().modelCenter;
            matrix.translateLocal(-parentCenter.x, -parentCenter.y, -parentCenter.z);
        }

        Vector3f translation = bone.getAnimationTranslation();
        matrix.translateLocal(-translation.x, translation.y, translation.z);

        // Blockbench looks the other way, so this is turned around by half a turn
        Vector3f rotation = bone.getAnimationRotation();
        matrix.rotateAnimation(-rotation.x, -rotation.y, rotation.z);

        matrix.rotateLocal(originalRotation.x, originalRotation.y, originalRotation.z);

        float scale = getDisplayEntityScale() / 2.5f;
        matrix.scale(scale, scale, scale);

        //Remove the pivot point, go back to the model center
        matrix.translateLocal(pivot);
    }

    public void generateDisplay() {
        transform();
        if (bone.getBoneBlueprint().isDisplayModel()) {
            if (bone.getBoneBlueprint().isNameTag()) {
                initializeTextDisplayBone();
                return;
            }
            initializeDisplayEntityBone();
            //initializeArmorStandBone(); - For bedrock support, this would be used instead
        }
    }

    private void initializeTextDisplayBone() {
        Location textDisplayLocation = getArmorStandTargetLocation();
        packetTextDisplayEntity = new PacketTextDisplayEntity(textDisplayLocation);
    }

    private void initializeDisplayEntityBone() {
        Location displayEntityLocation = getDisplayEntityTargetLocation();
        packetDisplayEntity = new PacketBoneEntity(displayEntityLocation);
        packetDisplayEntity.setCulled(bone.getSkeleton().getModeledEntity().isCulled());
        packetDisplayEntity.initializeModel(bone.getBoneBlueprint().getModelID());
        //packetDisplayEntity.sendLocationAndRotationPacket(displayEntityLocation, getDisplayEntityRotation());
        placeDisplay();
    }

    private void rotateByEntityYaw() {
        //rotate by yaw amount
        if (parent == null) {
            Quaternionfc lean = bone.getSkeleton().getModeledEntity().getLean();
            if (lean != null) localMatrix.rotate(lean);
            Quaternionfc rotation = bone.getSkeleton().getModeledEntity().getRotation();
            if (rotation != null) {
                localMatrix.rotate(rotation);
                localMatrix.rotateY(Math.PI);
                return;
            }
            localMatrix.rotateLocal(0, (float) -Math.toRadians(bone.getSkeleton().getPlace().getYaw() + 180), 0);
            if (bone.getSkeleton().getModeledEntity().isUpsideDown()) localMatrix.rotateLocal(0, 0, Math.PI);
        }
    }

    protected Location getArmorStandTargetLocation() {
        double[] translatedGlobalMatrix = globalMatrix.getTranslation();
        Location armorStandLocation = new Location(bone.getSkeleton().getPlace().getWorld(),
                translatedGlobalMatrix[0],
                translatedGlobalMatrix[1],
                translatedGlobalMatrix[2])
                .add(bone.getSkeleton().getPlace());
        armorStandLocation.setYaw(180);
        armorStandLocation.subtract(new Vector(0, BoneBlueprint.ARMOR_STAND_PIVOT_POINT_HEIGHT, 0));
        return armorStandLocation;
    }

    protected Location getDisplayEntityTargetLocation() {
        double[] translatedGlobalMatrix = globalMatrix.getTranslation();
        Location displayLocation = new Location(bone.getSkeleton().getPlace().getWorld(),
                translatedGlobalMatrix[0],
                translatedGlobalMatrix[1],
                translatedGlobalMatrix[2])
                .add(bone.getSkeleton().getPlace());
        displayLocation.setYaw(180);
        return displayLocation;
    }

    protected EulerAngle getDisplayEntityRotation() {
        double[] rotation = globalMatrix.getRotation();
        return new EulerAngle(-rotation[0], rotation[1], -rotation[2]);
    }

    protected EulerAngle getDisplayEntityRotationNoYaw() {
        double[] rotation = globalMatrixNoYaw.getRotation();
        return new EulerAngle(-rotation[0], rotation[1], -rotation[2]);
    }

    public void sendUpdatePacket() {

        if (packetArmorStandEntity != null && packetArmorStandEntity.hasViewers()) {
            //sendArmorStandUpdatePacket(); Bedrock support would use this
        }
        if (packetDisplayEntity != null && packetDisplayEntity.hasViewers()) {
            sendDisplayEntityUpdatePacket();
        }
        if (packetTextDisplayEntity != null && packetTextDisplayEntity.hasViewers()) {
            sendTextDisplayUpdatePacket();
        }
    }

    /** Nothing moves a display without viewers, so before it is shown again it has to catch up with the bone. */
    void catchUp() {
        if (packetDisplayEntity != null) sendDisplayEntityUpdatePacket();
        if (packetTextDisplayEntity != null) sendTextDisplayUpdatePacket();
    }

    private void sendTextDisplayUpdatePacket() {
        packetTextDisplayEntity.sendLocationAndRotationAndScalePacket(
                getArmorStandTargetLocation(),
                new EulerAngle(0, 0, 0),
                1f);
    }


    protected float getDisplayEntityScale() {
        float scale = bone.getAnimationScale() == -1 ? 2.5f : bone.getAnimationScale() * 2.5f;
        //Only the root bone/head should be scaling up globally like this, otherwise the scale will be inherited by each bone and then become progressively larger or smaller
        if (bone.getParent() == null) {
            double scaleModifier = bone.getSkeleton().getModeledEntity().getScaleModifier();
            if (bone.getSkeleton().getModeledEntity().getUnderlyingEntity() != null && bone.getSkeleton().getModeledEntity() instanceof LivingEntity livingEntity && livingEntity.getAttribute(Attribute.SCALE) != null)
                scaleModifier *= livingEntity.getAttribute(Attribute.SCALE).getValue();
            scale *= (float) scaleModifier;
        }
        return scale;
    }


    /**
     * The client takes the light from the block a display is in. A bone that turns around a point in the ground, for example
     * of someone who kneels, would be black, so its display stays above the ground and is drawn further down.
     */
    void placeDisplay() {
        Location model = bone.getSkeleton().getPlace();
        TransformationMatrix middle = globalMatrix;
        float size = itemSize, scale = size > 0 ? size : 2.5f;
        if (size > 0) {
            // An item has its grip where the bone has its pivot
            gripMatrix.set(globalMatrix);
            gripMatrix.translateLocal(-pivot.x, -pivot.y, -pivot.z);
            middle = gripMatrix;
        }
        placement.follow(middle.getX() + model.getX(), middle.getY() + model.getY(), middle.getZ() + model.getZ(),
                model.getY() + ABOVE_GROUND, bone.getSkeleton().hasMoved());
        double[] rotation = globalMatrix.getRotation();
        // The client also turns the offset by the yaw of the display, which is always 180
        packetDisplayEntity.place(placement.x(), placement.y(), placement.z(),
                new Vector3f(-placement.offsetX(), placement.offsetY(), -placement.offsetZ()),
                -rotation[0], rotation[1], -rotation[2], (float) globalMatrix.getScaleX() * scale);
    }

    void showItem(ItemStack item, float size) {
        if (packetDisplayEntity == null) return;
        itemSize = item == null ? 0 : size;
        packetDisplayEntity.show(item);
    }

    private void sendDisplayEntityUpdatePacket() {
        if (packetDisplayEntity != null) {
            if (bone.getSkeleton().isMounted()) {
                double[] translatedGlobalMatrix = globalMatrixNoYaw.getTranslation();

                // Don't ask me why we need to negate X and Z here, but we do
                Vector3f translation = new Vector3f(
                        (float) -translatedGlobalMatrix[0],
                        (float) translatedGlobalMatrix[1],
                        (float) -translatedGlobalMatrix[2]
                );

                packetDisplayEntity.sendTranslationRotationAndScalePacket(
                        translation,
                        getDisplayEntityRotationNoYaw(),
                        (float) globalMatrixNoYaw.getScale()[0] * 2.5f);
                return;
            }
            placeDisplay();
        }
    }

    // Getters
    public Bone getParent() {
        return parent;
    }

    public Bone getBone() {
        return bone;
    }

    public TransformationMatrix getLocalMatrix() {
        return localMatrix;
    }

    public TransformationMatrix getGlobalMatrix() {
        return globalMatrix;
    }

    public PacketArmorStand getPacketArmorStandEntity() {
        return packetArmorStandEntity;
    }

    public PacketBoneEntity getPacketDisplayEntity() {
        return packetDisplayEntity;
    }

    public PacketTextDisplayEntity getPacketTextDisplayEntity() {
        return packetTextDisplayEntity;
    }

}
