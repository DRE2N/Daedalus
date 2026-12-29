package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.customentity.PropEntity;
import com.magmaguy.freeminecraftmodels.thirdparty.BedrockChecker;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;
import org.joml.Vector3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ThreadLocalRandom;

public class SkeletonWatchers implements Listener {
    /** Counts how often the client of a player has dropped all of its entities. Written on the main thread, read by the clock. */
    private static final Map<UUID, Integer> clientResets = new ConcurrentHashMap<>();
    /** The count at the time the model was shown to a viewer. */
    private final Map<UUID, Integer> shownAt = new ConcurrentHashMap<>();
    private final Skeleton skeleton;
    private final Set<UUID> viewers = new CopyOnWriteArraySet<>();

    public HashSet<UUID> getViewers() {
        return new HashSet<>(viewers);
    }

    // Reused collections to avoid constant reallocation
    private final List<UUID> newPlayers = new ArrayList<>();
    private final List<UUID> toRemove = new ArrayList<>();
    private final int resetTimer = 20 * 60;
    private int counter = ThreadLocalRandom.current().nextInt(20 * 60);

    public SkeletonWatchers(Skeleton skeleton) {
        this.skeleton = skeleton;
        tick();
    }
    private boolean updateWatchers = true;

    public boolean hasObservers() {
        return !viewers.isEmpty();
    }

    private int watcherUpdateCounter = 0;
    private static final int UPDATE_INTERVAL = 4;

    public void tick() {
        watcherUpdateCounter++;
        if (watcherUpdateCounter >= UPDATE_INTERVAL) {
            updateWatcherList();
            watcherUpdateCounter = 0;
        }
        //resync(false);
    }

    /** Shows the model to everybody around at once instead of at the next check. */
    public void refresh() {
        updateWatcherList();
        watcherUpdateCounter = 0;
    }

    private volatile long lastResyncTime = 0L;

    // Clients gets a bit of drift due to some inaccuracies, this resyncs the skeleton
    public void resync(boolean force) {
        long now = System.currentTimeMillis();

        // throttle: if not forced and we ran <1s ago, skip entirely
        if (!force && now - lastResyncTime < 1_000) {
            return;
        }

        counter++;
        // your existing random / timer logic
        if (force || (counter > resetTimer && ThreadLocalRandom.current().nextBoolean())) {
            // update timestamp and reset counter
            lastResyncTime = now;
            counter = 0;

            // do the actual hide/display
            Set<UUID> tempViewers = Collections.synchronizedSet(new HashSet<>(viewers));
            tempViewers.forEach(viewer -> {
                hideFrom(viewer);
                Player p = Bukkit.getPlayer(viewer);
                if (p != null) {
                    displayTo(p);
                }
            });
        }
    }

    private static final int MIN_VIEW_DISTANCE = 10;

    /** The client removes all entities when its player respawns, so every model has to be sent to it again. */
    public static void onClientReset(UUID player) {
        clientResets.merge(player, 1, Integer::sum);
    }

    private boolean hasForgotten(UUID viewer) {
        return !clientResets.getOrDefault(viewer, 0).equals(shownAt.get(viewer));
    }

    private void updateWatcherList() {
        if (skeleton.getCurrentLocation() == null) return;

        // Clear reused collections instead of creating new ones
        newPlayers.clear();
        toRemove.clear();

        double sightCheckDistanceMin = Math.pow(MIN_VIEW_DISTANCE, 2);
        double maxViewDistanceSquared = Math.pow(skeleton.getModeledEntity().getViewDistance(), 2);

        for (Player player : skeleton.getCurrentLocation().getWorld().getPlayers()) {
            if (!skeleton.getModeledEntity().isShownTo(player)) continue;
            double distance = player.getLocation().distanceSquared(skeleton.getCurrentLocation());

            if (distance < sightCheckDistanceMin ||
                    distance < maxViewDistanceSquared && isModelInSight(player)) {
                newPlayers.add(player.getUniqueId());
                if (!viewers.contains(player.getUniqueId()) || hasForgotten(player.getUniqueId())) displayTo(player);
            }
        }

        for (UUID viewer : viewers) {
            if (!newPlayers.contains(viewer)) {
                toRemove.add(viewer);
            }
        }

        toRemove.forEach(viewers::remove);
        toRemove.forEach(shownAt::remove);
        toRemove.forEach(this::hideFrom);
    }

    /**
     * Checks if any part of the skeleton model is in the player's line of sight.
     * Tests the center and strategic corners of the bounding box, going from top to bottom.
     *
     * @param player the player to check for
     * @return true if any part of the entity is visible
     */
    private boolean isModelInSight(Player player) {
        // Quick sanity checks
        if (skeleton.getModeledEntity() == null || !skeleton.getModeledEntity().isHiddenByBlocks()) return true;

        // Get the entity's hitbox
        OrientedBoundingBox hitbox = skeleton.getModeledEntity().getHitboxComponent().getObbHitbox();
        if (hitbox == null) return true;

        // First try the center point (most efficient check)
        Vector3d center = hitbox.getCenter();
        if (isPointVisible(player, new Vector(center.x, center.y, center.z))) {
            return true;
        }

        // If center isn't visible, check key points of the bounding box
        Vector3d[] corners = hitbox.getCorners();

        // Check every other corner, prioritizing top to bottom
        // OBB corner layout:
        // 0: top front right, 1: top back right (top corners)
        // 4: top front left, 5: top back left (top corners)
        // 2: bottom front right, 3: bottom back right (bottom corners)
        // 6: bottom front left, 7: bottom back left (bottom corners)

        // Check top corners first (0, 4) - one from each side, skipping every other one
        if (isPointVisible(player, new Vector(corners[0].x, corners[0].y, corners[0].z))) {
            return true;
        }
        if (isPointVisible(player, new Vector(corners[4].x, corners[4].y, corners[4].z))) {
            return true;
        }

        // Then check bottom corners (2, 6) - one from each side, maintaining top-to-bottom order
        if (isPointVisible(player, new Vector(corners[2].x, corners[2].y, corners[2].z))) {
            return true;
        }
        return isPointVisible(player, new Vector(corners[6].x, corners[6].y, corners[6].z));

        // No points were visible
    }

    /** Only blocks that hide what is behind them count. Any number of leaves, plants or glass panes can be in between. */
    private boolean isPointVisible(Player player, Vector point) {
        Location eye = player.getEyeLocation();
        Vector toPoint = point.clone().subtract(eye.toVector());
        double distance = toPoint.length();
        if (distance < 1.0E-4) return true;
        return eye.getWorld().rayTraceBlocks(eye, toPoint.normalize(), distance, FluidCollisionMode.NEVER, true,
                block -> block.getType().isOccluding()) == null;
    }

    private void displayTo(Player player) {
        boolean isBedrock = BedrockChecker.isBedrock(player);
        if (isBedrock && !DefaultConfig.sendCustomModelsToBedrockClients && skeleton.getModeledEntity().getUnderlyingEntity() != null)
            player.showEntity(MetadataHandler.PLUGIN, skeleton.getModeledEntity().getUnderlyingEntity());
        // Read before the packets are sent. A respawn in between shows the model once more.
        shownAt.put(player.getUniqueId(), clientResets.getOrDefault(player.getUniqueId(), 0));
        viewers.add(player.getUniqueId());
        skeleton.getBones().forEach(bone -> bone.displayTo(player));
        if (skeleton.getModeledEntity() instanceof PropEntity propEntity)
            propEntity.showFakePropBlocksToPlayer(player);
    }

    private void hideFrom(UUID uuid) {
        boolean isBedrock = BedrockChecker.isBedrock(Bukkit.getPlayer(uuid));
        Player player = Bukkit.getPlayer(uuid);
        if (player == null || !player.isValid()) return;
        if (isBedrock && !DefaultConfig.sendCustomModelsToBedrockClients && skeleton.getModeledEntity().getUnderlyingEntity() != null)
            player.hideEntity(MetadataHandler.PLUGIN, skeleton.getModeledEntity().getUnderlyingEntity());
        viewers.remove(uuid);
        skeleton.getBones().forEach(bone -> bone.hideFrom(uuid));
        if (skeleton.getModeledEntity() instanceof PropEntity propEntity)
            propEntity.showRealBlocksToPlayer(player);
    }

    public void sendPackets(Bone bone) {
        if (viewers.isEmpty()) return;
        bone.sendUpdatePacket();
    }
}
