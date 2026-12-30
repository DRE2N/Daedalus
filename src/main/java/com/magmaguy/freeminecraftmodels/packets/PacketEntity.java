package com.magmaguy.freeminecraftmodels.packets;

import com.magmaguy.freeminecraftmodels.utils.DataAccessors;
import com.magmaguy.freeminecraftmodels.utils.DataMappings;
import com.mojang.math.Transformation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PacketEntity {

    protected EntityType entityType;
    protected int entityId;
    protected UUID uuid;
    /** Players join on the main thread while the model moves on its own. */
    protected Set<ServerPlayer> viewers = ConcurrentHashMap.newKeySet();
    protected SynchedEntityData synchedEntityData;
    protected volatile boolean isRemoved = false;
    protected EntityDataAccessor<Byte> sharedFlags;

    private static final double STILL = 1.0E-4;
    private boolean sentPosition;
    /** Counts what the viewers were told. */
    private int updates = 0;

    double x;
    double y;
    double z;
    float yaw;
    float pitch;

    public PacketEntity(EntityType entityType, Location location) {
        synchedEntityData = DataMappings.getSynchedEntityData(entityType);
        this.entityType = entityType;
        this.entityId = Bukkit.getUnsafe().nextEntityId(location.getWorld());
        this.uuid = UUID.randomUUID();
        this.sharedFlags = DataMappings.getAccessor(Entity.class, "DATA_SHARED_FLAGS_ID");
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
    }

    public void displayTo(Player player) {
        addNewViewer(((CraftPlayer) player).getHandle());
    }

    public synchronized void addNewViewer(ServerPlayer serverPlayer) {
        if (isRemoved) return;
        // Somebody who was here before a relog
        viewers.removeIf(viewer -> viewer != serverPlayer && viewer.getUUID().equals(serverPlayer.getUUID()));
        viewers.add(serverPlayer);
        int shown = updates;
        PacketBatch.afterSending(() -> catchUp(serverPlayer, shown));
        ClientboundAddEntityPacket addEntityPacket = new ClientboundAddEntityPacket(entityId, uuid, x, y, z, pitch, yaw, entityType, 0, Vec3.ZERO, 0);
        ClientboundSetEntityDataPacket entityDataPacket = null;
        if (synchedEntityData != null) {
            entityDataPacket = new ClientboundSetEntityDataPacket(entityId, synchedEntityData.packAll());
        }
        if (entityDataPacket != null) {
            ClientboundBundlePacket bundlePacket = new ClientboundBundlePacket(List.of(addEntityPacket, entityDataPacket));
            PacketBatch.send(serverPlayer, bundlePacket);
            return;
        }
        ClientboundBundlePacket bundlePacket = new ClientboundBundlePacket(List.of(addEntityPacket));
        PacketBatch.send(serverPlayer, bundlePacket);
    }

    /**
     * Another thread may have sent an update before the entity itself was sent, and the client has ignored that. It gets the
     * latest state once more. Sent while nobody can change it, so all later updates also arrive later.
     */
    private synchronized void catchUp(ServerPlayer viewer, int shown) {
        if (isRemoved || updates == shown || !viewers.contains(viewer)) return;
        if (synchedEntityData == null) PacketBatch.sendNow(viewer, teleportPacket());
        else PacketBatch.sendNow(viewer, new ClientboundBundlePacket(List.of(teleportPacket(), new ClientboundSetEntityDataPacket(entityId, synchedEntityData.packAll()))));
    }

    private ClientboundTeleportEntityPacket teleportPacket() {
        return new ClientboundTeleportEntityPacket(entityId, new PositionMoveRotation(new Vec3(x, y, z), new Vec3(0, 0, 0), yaw, pitch), new HashSet<>(), false);
    }

    public void hideFrom(Player player) {
        removeViewer(((CraftPlayer) player).getHandle());
    }

    public synchronized void removeViewer(ServerPlayer serverPlayer) {
        ClientboundRemoveEntitiesPacket removeEntityPacket = new ClientboundRemoveEntitiesPacket(entityId);
        PacketBatch.send(serverPlayer, removeEntityPacket);
        viewers.remove(serverPlayer);
    }

    /** Somebody who has left needs no packets anymore. They would pile up in the closed connection. */
    public void forget(UUID player) {
        viewers.removeIf(viewer -> viewer.getUUID().equals(player));
    }

    public void hideFromAll() {
        viewers.forEach(this::removeViewer);
    }

    public synchronized void remove() {
        if (isRemoved) return;
        isRemoved = true;
        ClientboundRemoveEntitiesPacket removeEntityPacket = new ClientboundRemoveEntitiesPacket(entityId);
        sendPacketToAllViewers(removeEntityPacket);
    }

    public synchronized void resendEntityData(ServerPlayer serverPlayer) {
        if (synchedEntityData != null) {
            updates++;
            ClientboundSetEntityDataPacket entityDataPacket = new ClientboundSetEntityDataPacket(entityId, synchedEntityData.packAll());
            PacketBatch.send(serverPlayer, entityDataPacket);
        }
    }

    public void resendEntityDataForAll() {
        for (ServerPlayer viewer : viewers) {
            resendEntityData(viewer);
        }
    }

    /** Tells the viewers only what has changed since the last time. */
    protected synchronized void sendChangedData() {
        List<SynchedEntityData.DataValue<?>> changes = synchedEntityData.packDirty();
        if (changes == null) return;
        updates++;
        sendPacketToAllViewers(new ClientboundSetEntityDataPacket(entityId, changes));
    }

    public boolean hasViewers() {
        return !viewers.isEmpty();
    }

    protected synchronized void setSharedFlag(int flag, boolean set) {
        byte b = synchedEntityData.get(sharedFlags);
        if (set) {
            synchedEntityData.set(sharedFlags, (byte)(b | 1 << flag));
        } else {
            synchedEntityData.set(sharedFlags, (byte)(b & ~(1 << flag)));
        }
    }

    public void teleport(Location location) {
        teleport(location.getX(), location.getY(), location.getZ());
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
    }

    public synchronized void teleport(double x, double y, double z) {
        if (sentPosition && Math.abs(this.x - x) < STILL && Math.abs(this.y - y) < STILL && Math.abs(this.z - z) < STILL) return;
        sentPosition = true;
        this.x = x;
        this.y = y;
        this.z = z;
        updates++;
        sendPacketToAllViewers(teleportPacket());
    }

    public void setView(double yaw, double pitch) {
        ClientboundMoveEntityPacket moveEntityPacket = new ClientboundMoveEntityPacket.Rot(entityId, (byte) (yaw * 256 / 360), (byte) (pitch * 256 / 360), true);
        sendPacketToAllViewers(moveEntityPacket);
    }

    private void sendPacketToAllViewers(Packet<?> packet) {
        for (ServerPlayer viewer : viewers) {
            PacketBatch.send(viewer, packet);
        }
    }

    public int getEntityId() {
        return entityId;
    }

    public EntityType<?> getEntityType() {
        return entityType;
    }

    public SynchedEntityData getSynchedEntityData() {
        return synchedEntityData;
    }

    public boolean isRemoved() {
        return isRemoved;
    }

    public void setGlowing(boolean glowing) {
        setSharedFlag(6, glowing);
        resendEntityDataForAll();
    }

    public void setInvisible(boolean b) {
        setSharedFlag(5, b);
        resendEntityDataForAll();
    }

    public void setSilent(boolean b) {
        setSharedFlag(4, b);
        resendEntityDataForAll();
    }

    // Util method for client flags
    public byte setBit(byte oldBit, int offset, boolean value) {
        if (value) {
            oldBit = (byte)(oldBit | offset);
        } else {
            oldBit = (byte)(oldBit & ~offset);
        }

        return oldBit;
    }

    public Transformation getTransformation() {
        Transformation nms = Display.createTransformation(synchedEntityData);
        return new Transformation(nms.translation(), nms.leftRotation(), nms.scale(), nms.rightRotation());
    }

    protected synchronized void setTransformation(Transformation transformation) {
        if (!isSame(getTransformation(), transformation)) {
            synchedEntityData.set(DataAccessors.display_translationData, transformation.translation());
            synchedEntityData.set(DataAccessors.display_leftRotationData, transformation.leftRotation());
            synchedEntityData.set(DataAccessors.display_rightRotationData, transformation.rightRotation());
            synchedEntityData.set(DataAccessors.display_scaleData, transformation.scale());
            // The client only glides to the new rotation if it is told each time when to begin.
            synchedEntityData.set(DataAccessors.display_interpolationDelta, 0, true);
        }
        sendChangedData();
    }

    /** Whether nobody can see a difference. Compared with what was sent last, so small steps still add up. */
    static boolean isSame(Transformation sent, Transformation next) {
        return sent.translation().equals(next.translation(), (float) STILL) && sent.scale().equals(next.scale(), (float) STILL)
                && isSame(sent.leftRotation(), next.leftRotation()) && isSame(sent.rightRotation(), next.rightRotation());
    }

    private static boolean isSame(Quaternionfc sent, Quaternionfc next) {
        // The same rotation can be written with all signs turned around
        float sign = sent.dot(next) < 0 ? -1 : 1;
        return Math.abs(sent.x() - sign * next.x()) < STILL && Math.abs(sent.y() - sign * next.y()) < STILL
                && Math.abs(sent.z() - sign * next.z()) < STILL && Math.abs(sent.w() - sign * next.w()) < STILL;
    }

    public void setScale(float scale) {
        setScale(new Vector3f(scale, scale, scale));
    }

    public void setScale(Vector3f scale) {
        Transformation transformation = getTransformation();
        Transformation newTransformation = new Transformation(transformation.translation(), transformation.leftRotation(), scale, transformation.rightRotation());
        setTransformation(newTransformation);
    }

    public Vector3fc getScale() {
        return getTransformation().scale();
    }

    public Vector3fc getTranslation() {
        return getTransformation().translation();
    }

    public void setTranslation(Vector3f translation) {
        Transformation transformation = getTransformation();
        Transformation newTransformation = new Transformation(translation, transformation.leftRotation(), transformation.scale(), transformation.rightRotation());
        setTransformation(newTransformation);
    }

    public Quaternionfc getLeftRotation() {
        return getTransformation().leftRotation();
    }

    public void setLeftRotation(Quaternionf rotation) {
        Transformation transformation = getTransformation();
        Transformation newTransformation = new Transformation(transformation.translation(), rotation, transformation.scale(), transformation.rightRotation());
        setTransformation(newTransformation);
    }

    public Quaternionfc getRightRotation() {
        return getTransformation().rightRotation();
    }

    public void setRightRotation(Quaternionf rotation) {
        Transformation transformation = getTransformation();
        Transformation newTransformation = new Transformation(transformation.translation(), transformation.leftRotation(), transformation.scale(), rotation);
        setTransformation(newTransformation);
    }

    protected void rotate(Quaternionf rotation) {
        if (rotation == null) return;
        setLeftRotation(rotation);
    }

    protected static Quaternionf eulerToQuaternion(double originalX, double originalY, double originalZ) {
        return radiansToQuaternion(Math.toRadians(originalX), Math.toRadians(originalY), Math.toRadians(originalZ));
    }

    protected static Quaternionf radiansToQuaternion(double roll, double pitch, double yaw) {
        double cy = Math.cos(yaw * 0.5);
        double sy = Math.sin(yaw * 0.5);
        double cp = Math.cos(pitch * 0.5);
        double sp = Math.sin(pitch * 0.5);
        double cr = Math.cos(roll * 0.5);
        double sr = Math.sin(roll * 0.5);

        double w = cr * cp * cy + sr * sp * sy;
        double x = sr * cp * cy - cr * sp * sy;
        double y = cr * sp * cy + sr * cp * sy;
        double z = cr * cp * sy - sr * sp * cy;

        return new Quaternionf(x, y, z, w);
    }
}
