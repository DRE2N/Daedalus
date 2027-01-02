package com.magmaguy.freeminecraftmodels.packets;

import com.magmaguy.freeminecraftmodels.customentity.core.BonePlacement;
import com.magmaguy.freeminecraftmodels.utils.DataAccessors;
import com.mojang.math.Transformation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.util.EulerAngle;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class PacketBoneEntity extends PacketEntity {

    private net.minecraft.world.item.ItemStack item;
    private Color color = Color.WHITE;
    /** Shown in place of the bone, or null. */
    private ItemStack shown;
    private boolean culled = true;

    public PacketBoneEntity(Location location) {
        super(EntityTypes.ITEM_DISPLAY, location);
    }

    public void initializeModel(String modelID) {
        synchedEntityData.set(DataAccessors.display_transformationInterpolationData, 1);
        synchedEntityData.set(DataAccessors.display_interpolationDelta, 0);
        synchedEntityData.set(DataAccessors.display_posRotInterpolationData, 1);
        synchedEntityData.set(DataAccessors.display_viewRangeData, 32f); // TODO: Configurable view range
        // One block, and as much more as the bone can be away from its display. Without a size the client always draws it
        synchedEntityData.set(DataAccessors.display_widthData, culled ? (float) (1 + 2 * BonePlacement.REACH) : 0f); // TODO: Configurable width
        synchedEntityData.set(DataAccessors.display_heightData, culled ? (float) (1 + BonePlacement.REACH) : 0f); // TODO: Configurable height

        item = new ItemStack(Items.LEATHER_HORSE_ARMOR);
        item.set(DataComponents.ITEM_MODEL, Identifier.parse(modelID));
        item.set(DataComponents.DYED_COLOR,new DyedItemColor(Color.WHITE.asRGB()));

        synchedEntityData.set(DataAccessors.itemDisplay_itemStackData, item);
        resendEntityDataForAll();
    }

    /** Ticks in which the client moves the bone to its next pose. Tells the viewers at once, as it has to be there before the pose. */
    public synchronized void setInterpolation(int ticks) {
        synchedEntityData.set(DataAccessors.display_transformationInterpolationData, ticks);
        synchedEntityData.set(DataAccessors.display_posRotInterpolationData, ticks);
        sendChangedData();
    }

    public void setHorseLeatherArmorColor(Color color) {
        colour(color);
        sendChanges();
    }

    /** The viewers are told with the next change of its pose or by {@link #sendChanges()}, so that it takes only one packet. */
    public synchronized void colour(Color color) {
        if (color.equals(this.color)) return;
        this.color = color;
        item = item.copy();
        item.set(DataComponents.DYED_COLOR, new DyedItemColor(color.asRGB()));
        if (shown == null) synchedEntityData.set(DataAccessors.itemDisplay_itemStackData, item);
    }

    /** Before the model is set. */
    public void setCulled(boolean culled) {
        this.culled = culled;
    }

    /**
     * Shows an item in place of the bone, as it lies in the hand of a player. The viewers are told with the next change of
     * the pose.
     *
     * @param shown null for the bone itself
     */
    public synchronized void show(ItemStack shown) {
        this.shown = shown;
        synchedEntityData.set(DataAccessors.itemDisplay_itemStackData, shown == null ? item : shown);
        synchedEntityData.set(DataAccessors.itemDisplay_viewContextData, (shown == null ? ItemDisplayContext.NONE : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).getId());
    }

    public void sendChanges() {
        sendChangedData();
    }

    public void sendLocationAndRotationPacket(Location location, EulerAngle eulerAngle) {
        teleport(location);
        Quaternionf quaternionf = eulerToQuaternion(
                Math.toDegrees(eulerAngle.getX()),
                Math.toDegrees(eulerAngle.getY()),
                Math.toDegrees(eulerAngle.getZ()));

        Transformation currentTransform = getTransformation();
        Transformation newTransformation = new Transformation(
                new Vector3f(0, 0, 0),
                quaternionf,
                currentTransform.scale(),
                new Quaternionf(0, 0, 0, 1)
        );
        setTransformation(newTransformation);
    }

    /**
     * @param translation how far from the position the bone is drawn
     * @param rotationX   in radians, like the others
     */
    public void place(double x, double y, double z, Vector3f translation, double rotationX, double rotationY, double rotationZ, float scale) {
        teleport(x, y, z);
        setTransformation(new Transformation(translation, radiansToQuaternion(rotationX, rotationY, rotationZ), new Vector3f(scale), getRightRotation()));
    }

    /** @param translation how far from the location the bone is drawn */
    public void sendLocationAndRotationAndScalePacket(Location location, Vector3f translation, EulerAngle eulerAngle, float scale) {
        teleport(location);
        Quaternionf quaternionf = eulerToQuaternion(
                Math.toDegrees(eulerAngle.getX()),
                Math.toDegrees(eulerAngle.getY()),
                Math.toDegrees(eulerAngle.getZ()));
        Transformation currentTrans = getTransformation();
        Transformation transformation = new Transformation(
                translation,
                quaternionf,
                new Vector3f(scale, scale, scale),
                currentTrans.rightRotation()
        );
        setTransformation(transformation);
    }


    public void sendRotationAndScalePacket(EulerAngle eulerAngle, float scale) {
        Quaternionf quaternionf = eulerToQuaternion(
                Math.toDegrees(eulerAngle.getX()),
                Math.toDegrees(eulerAngle.getY()),
                Math.toDegrees(eulerAngle.getZ()));
        Transformation currentTrans = getTransformation();
        Transformation transformation = new Transformation(
                currentTrans.translation(),
                quaternionf,
                new Vector3f(scale, scale, scale),
                currentTrans.rightRotation()
        );
        setTransformation(transformation);
    }

    public void sendTranslationRotationAndScalePacket(Vector3f translation, EulerAngle eulerAngle, float scale) {
        Quaternionf quaternionf = eulerToQuaternion(
                Math.toDegrees(eulerAngle.getX()),
                Math.toDegrees(eulerAngle.getY()),
                Math.toDegrees(eulerAngle.getZ()));
        Transformation currentTrans = getTransformation();
        Transformation transformation = new Transformation(
                translation,
                quaternionf,
                new Vector3f(scale, scale, scale),
                currentTrans.rightRotation()
        );
        setTransformation(transformation);
    }

}
