package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.customentity.PropEntity;
import com.magmaguy.freeminecraftmodels.packets.PacketBatch;
import com.magmaguy.freeminecraftmodels.thirdparty.BedrockChecker;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.util.Vector;
import org.joml.Vector3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class SkeletonWatchers implements Listener {
    /**
     * A number for the last time the client of a player has dropped all of its entities, for everybody who is online.
     * Written on the main thread, read by the clock.
     */
    private static final Map<UUID, Integer> clientResets = new ConcurrentHashMap<>();
    /** No number comes twice, so that a model also notices somebody who left and came back in the meantime. */
    private static final AtomicInteger resets = new AtomicInteger();
    /** The count at the time the model was shown to a viewer. */
    private final Map<UUID, Integer> shownAt = new ConcurrentHashMap<>();
    private final Skeleton skeleton;
    private final Set<UUID> viewers = new CopyOnWriteArraySet<>();

    public HashSet<UUID> getViewers() {
        return new HashSet<>(viewers);
    }

    /**
     * Held while somebody gets to see the model or loses it, until the packets for it are sent. Otherwise a thread could
     * bring back what another one has just removed. Always taken before the one of a bone.
     * <p>
     * The main thread may hold any lock of the server while it waits for this one, for example that of the plugin manager.
     * So whoever holds it must not call anything that waits for the main thread or for such a lock, see {@link #onMain}.
     */
    private final ReentrantLock lock = new ReentrantLock();
    /** Nobody waits longer than that for a model. A mistake then costs a warning and not the server. */
    static final long PATIENCE_MILLIS = 1000;
    private volatile boolean closed = false;
    private volatile Runnable lastChange;
    private final int resetTimer = 20 * 60;
    private int counter = ThreadLocalRandom.current().nextInt(20 * 60);

    public SkeletonWatchers(Skeleton skeleton) {
        this.skeleton = skeleton;
        tick();
    }
    private boolean updateWatchers = true;

    /** @return how far away the closest player was at the last check, in blocks */
    double getNearest() {
        return nearest;
    }

    public boolean hasObservers() {
        return !viewers.isEmpty();
    }

    private int watcherUpdateCounter = 0;
    private static final int UPDATE_INTERVAL = 4;
    /** Nobody gets from beyond {@link #APPROACH} to a model in that time. */
    private static final int LONELY_INTERVAL = 10;
    /** Blocks beyond the view distance in which somebody may come closer. */
    private static final int APPROACH = 32;
    private static final int EDGE = 8;
    private volatile int interval = UPDATE_INTERVAL;
    private volatile int ticks = 0;
    private volatile double nearest = 0;
    /** For everybody within the view distance. */
    private final Map<UUID, Sight> sights = new ConcurrentHashMap<>();

    public void tick() {
        ticks++;
        watcherUpdateCounter++;
        if (watcherUpdateCounter >= interval) {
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
            exclusively(() -> getViewers().forEach(viewer -> {
                hideFrom(viewer);
                Player p = Onlookers.player(viewer);
                if (p != null) {
                    displayTo(p);
                }
            }));
        }
    }

    private static final int MIN_VIEW_DISTANCE = 10;

    /** The client removes all entities when its player respawns, so every model has to be sent to it again. */
    public static void onClientReset(UUID player) {
        clientResets.put(player, resets.incrementAndGet());
    }

    /** Or the numbers of everybody who was ever online would stay. */
    public static void onQuit(UUID player) {
        clientResets.remove(player);
    }

    private boolean hasForgotten(UUID viewer) {
        return !clientResets.getOrDefault(viewer, 0).equals(shownAt.get(viewer));
    }

    /**
     * Does nothing anymore once the model is removed.
     *
     * @return false if another thread does not let go of the model, so that nothing was changed
     */
    public boolean exclusively(Runnable change) {
        if (!acquire()) return false;
        try {
            PacketBatch.together(() -> {
                try {
                    if (!closed) change.run();
                } finally {
                    try {
                        finish();
                    } finally {
                        PacketBatch.flush();
                    }
                }
            });
        } finally {
            lock.unlock();
        }
        // Somebody may have given up between finish() and unlock()
        if (lastChange != null && !closed && !lock.isHeldByCurrentThread()) exclusively(() -> { });
        return true;
    }

    private boolean acquire() {
        try {
            if (lock.tryLock(PATIENCE_MILLIS, TimeUnit.MILLISECONDS)) return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (lock.tryLock()) return true;
        }
        System.err.println("Daedalus: " + Thread.currentThread().getName() + " gave up on a model, as another thread does not let go of it: " + lock);
        return false;
    }

    /** The last change. Nobody gets to see the model after it. If another thread is busy with the model for too long, that one does it. */
    void close(Runnable change) {
        lastChange = change;
        exclusively(() -> { });
    }

    private void finish() {
        if (closed || lastChange == null || lock.getHoldCount() > 1) return;
        closed = true;
        lastChange.run();
    }

    /**
     * For what only the main thread may do or what waits for it, such as reading blocks. The threads of the clock leave it to
     * the next tick, as they must not wait while they hold the model.
     */
    private void onMain(UUID viewer, boolean shown, Runnable action) {
        if (Bukkit.isPrimaryThread()) {
            action.run();
            return;
        }
        try {
            Bukkit.getScheduler().runTask(MetadataHandler.PLUGIN, () -> {
                if (viewers.contains(viewer) == shown) action.run();
            });
        } catch (IllegalPluginAccessException ignored) {
            // The server stops
        }
    }

    private void updateWatcherList() {
        Location location = skeleton.getCurrentLocation();
        if (location == null) return;

        ModeledEntity model = skeleton.getModeledEntity();
        double viewDistance = model.getViewDistance();
        double nearest = Double.MAX_VALUE;
        int now = ticks;
        // Looking for walls takes a while, so nobody has to wait for that
        Map<UUID, Player> watching = new HashMap<>();
        Set<UUID> around = new HashSet<>();
        for (Onlookers.Onlooker onlooker : Onlookers.in(location.getWorld())) {
            double distance = Math.sqrt(onlooker.distanceSquared(location));
            if (distance >= viewDistance + APPROACH || !model.isShownTo(onlooker.player())) continue;
            nearest = Math.min(nearest, distance);
            // Whoever walks along the edge keeps it, instead of getting all bones again and again
            if (distance >= viewDistance + (viewers.contains(onlooker.id()) ? EDGE : 0) && distance >= MIN_VIEW_DISTANCE) continue;
            around.add(onlooker.id());
            Sight sight = sights.computeIfAbsent(onlooker.id(), ignored -> new Sight());
            if (distance < MIN_VIEW_DISTANCE || !model.isHiddenByBlocks()) sight.seen(now);
            else if (!isModelInSight(sight, onlooker, location, distance, now)) continue;
            watching.put(onlooker.id(), onlooker.player());
        }
        sights.keySet().retainAll(around);
        this.nearest = nearest;
        interval = nearest == Double.MAX_VALUE ? LONELY_INTERVAL : UPDATE_INTERVAL;
        if (isUpToDate(watching.keySet())) return;

        exclusively(() -> {
            watching.forEach((id, player) -> {
                if (!viewers.contains(id) || hasForgotten(id)) displayTo(player);
            });
            for (UUID viewer : viewers) {
                if (!watching.containsKey(viewer)) hideFrom(viewer);
            }
        });
    }

    private boolean isUpToDate(Set<UUID> watching) {
        return watching.equals(viewers) && watching.stream().noneMatch(this::hasForgotten);
    }

    /** Looks at the middle of the hitbox and at every other corner of it, first at the upper ones. */
    private boolean isModelInSight(Sight sight, Onlookers.Onlooker onlooker, Location location, double distance, int now) {
        OrientedBoundingBox hitbox = skeleton.getModeledEntity().getHitboxComponent().getObbHitbox();
        if (hitbox == null) return true;
        // The same as long as none of them moves
        double place = onlooker.x() + 31 * (onlooker.eyeY() + 31 * (onlooker.z() + 31 * (location.getX() + 31 * (location.getY() + 31 * location.getZ()))));
        Vector eye = new Vector(onlooker.x(), onlooker.eyeY(), onlooker.z());
        return sight.check(now, distance, place, point -> {
            Vector3d target = switch (point) {
                case 0 -> hitbox.getCenter();
                case 1 -> hitbox.getCorners()[0];
                case 2 -> hitbox.getCorners()[4];
                case 3 -> hitbox.getCorners()[2];
                default -> hitbox.getCorners()[6];
            };
            return isPointVisible(location.getWorld(), eye, new Vector(target.x, target.y, target.z));
        });
    }

    /** Only blocks that hide what is behind them count. Any number of leaves, plants or glass panes can be in between. */
    private boolean isPointVisible(World world, Vector eye, Vector point) {
        Vector toPoint = point.subtract(eye);
        double distance = toPoint.length();
        if (distance < 1.0E-4) return true;
        return world.rayTraceBlocks(eye.toLocation(world), toPoint.normalize(), distance, FluidCollisionMode.NEVER, true,
                block -> block.getType().isOccluding()) == null;
    }

    private void displayTo(Player player) {
        boolean isBedrock = BedrockChecker.isBedrock(player);
        Entity entity = skeleton.getModeledEntity().getUnderlyingEntity();
        if (isBedrock && !DefaultConfig.sendCustomModelsToBedrockClients && entity != null)
            onMain(player.getUniqueId(), true, () -> player.showEntity(MetadataHandler.PLUGIN, entity));
        // Read before the packets are sent. A respawn in between shows the model once more.
        shownAt.put(player.getUniqueId(), clientResets.getOrDefault(player.getUniqueId(), 0));
        viewers.add(player.getUniqueId());
        skeleton.getBones().forEach(bone -> bone.displayTo(player));
        if (skeleton.getModeledEntity() instanceof PropEntity propEntity)
            onMain(player.getUniqueId(), true, () -> propEntity.showFakePropBlocksToPlayer(player));
    }

    private void hideFrom(UUID uuid) {
        viewers.remove(uuid);
        shownAt.remove(uuid);
        // Asked once and not of the server: this also runs on the threads of the clock, and somebody who leaves in between
        // would be there for one bone and gone for the next
        Player player = Onlookers.player(uuid);
        if (player == null) {
            skeleton.getBones().forEach(bone -> bone.forget(uuid));
            return;
        }
        skeleton.getBones().forEach(bone -> bone.hideFrom(player));
        if (!player.isValid()) return;
        Entity entity = skeleton.getModeledEntity().getUnderlyingEntity();
        if (BedrockChecker.isBedrock(player) && !DefaultConfig.sendCustomModelsToBedrockClients && entity != null)
            onMain(uuid, false, () -> player.hideEntity(MetadataHandler.PLUGIN, entity));
        if (skeleton.getModeledEntity() instanceof PropEntity propEntity)
            onMain(uuid, false, () -> propEntity.showRealBlocksToPlayer(player));
    }

    public void sendPackets(Bone bone) {
        if (viewers.isEmpty()) return;
        bone.sendUpdatePacket();
    }
}
