package com.magmaguy.freeminecraftmodels.customentity.core;

import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * Handles hit detection for modeled entities using Oriented Bounding Boxes.
 * This system can detect hits even when the model is rotated.
 */
public class OBBHitDetection implements Listener {

    public static boolean applyDamage = false;

    /** Only arrows do harm to a model. The value is whether it was already stuck in a block the last time. */
    private static final Map<Arrow, Boolean> activeProjectiles = new HashMap<>();
    private static BukkitTask projectileDetectionTask = null;

    /*@EventHandler(priority = EventPriority.LOWEST)
    public void EntityDamageByEntityEvent(EntityDamageByEntityEvent event) {
        // Check if either the entity being damaged or the damager is a model entity
        boolean entityIsModel = RegisterModelEntity.isModelEntity(event.getEntity());
        boolean damagerIsModel = RegisterModelEntity.isModelEntity(event.getDamager());

        // If neither is a model entity, ignore this event
        if (!entityIsModel && !damagerIsModel) return;

        // If applyDamage flag is set, allow the damage and reset the flag
        if (applyDamage) {
            applyDamage = false;
            return;
        }

        // If the damager is a model entity (attacking something), cancel it
        // This prevents ModeledEntities from damaging things without proper handling
        if (damagerIsModel) {
            event.setCancelled(true);
            return;
        }

        // If we get here, the entity being damaged is a model entity, but the damager is not
        // This means external damage (like AoE, environment, other mobs) is being applied
        // We should allow this damage to go through
        // The event will NOT be cancelled, allowing the damage to apply normally
    }*/

    @EventHandler(priority = EventPriority.HIGHEST)
    public void blockBreakEvent(BlockBreakEvent event) {
        // Get the block location and calculate distance to player
        double blockDistance = event.getPlayer().getEyeLocation().distance(
                event.getBlock().getLocation().add(0.5, 0.5, 0.5)); // Center of block

        // Check for hit entity
        Optional<ModeledEntity> hitEntityOpt = OrientedBoundingBox.raytraceFromPlayer(event.getPlayer());

        // If no entity was hit, allow the block break
        if (hitEntityOpt.isEmpty()) return;

        // Get the hit entity and calculate its distance
        ModeledEntity hitEntity = hitEntityOpt.get();
        double entityDistance = event.getPlayer().getEyeLocation().distance(hitEntity.getLocation());

        // Only cancel if the entity is closer than or at the same distance as the block
        if (entityDistance <= blockDistance) {
            event.setCancelled(true);
        }
    }

    public static void startProjectileDetection() {
        projectileDetectionTask = new BukkitRunnable() {
            @Override
            public void run() {
                processPendingAttacks();

                checkProjectiles();
            }
        }.runTaskTimer(MetadataHandler.PLUGIN, 0L, 1L);
    }

    /** A model that an arrow could hit in this tick. */
    private record Target(ModeledEntity entity, Location location, double reach) {

        private boolean isNear(Location point) {
            return location.distanceSquared(point) <= reach * reach;
        }
    }

    private static void checkProjectiles() {
        // The same for all arrows, and only needed if one of them is still in the air
        Map<World, List<Target>> targets = null;
        Iterator<Map.Entry<Arrow, Boolean>> iter = activeProjectiles.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<Arrow, Boolean> entry = iter.next();
            Arrow arrow = entry.getKey();
            if (!arrow.isValid()) {
                iter.remove();
                continue;
            }
            // It can get stuck inside of a model, so it counts once more in there. After that it only lies around, but the
            // block can break and let it fall
            boolean stuck = arrow.isInBlock();
            if (entry.setValue(stuck) && stuck) continue;

            if (targets == null) targets = findTargets();
            Location point = arrow.getLocation();
            for (Target target : targets.getOrDefault(point.getWorld(), List.of())) {
                if (!target.isNear(point) || target.entity.isRemoved()) continue;
                // update the OBB to the entity's current position/orientation
                if (!target.entity.getHitboxComponent().getObbHitbox().update(target.location).containsPoint(point)) continue;
                // hit! deal damage and stop scanning this projectile
                if (target.entity.damage(arrow)) {
                    // remove it from our set so we don't double‐hit
                    iter.remove();
                    arrow.remove();
                }
                break;
            }
        }
    }

    private static Map<World, List<Target>> findTargets() {
        Map<World, List<Target>> targets = new HashMap<>();
        ModeledEntity.forEachLoaded(entity -> {
            if (entity.isIntangible()) return;
            Location location = entity.getLocation();
            if (location == null || location.getWorld() == null) return;
            targets.computeIfAbsent(location.getWorld(), ignored -> new ArrayList<>())
                    .add(new Target(entity, location, entity.getHitboxComponent().getObbHitbox().getReach()));
        });
        return targets;
    }

    public static void shutdown() {
        activeProjectiles.clear();
        if (projectileDetectionTask != null) projectileDetectionTask.cancel();
    }

    // Add these fields to your class
    private static final Map<UUID, Integer> swingDelay = new HashMap<>();
    private static final Map<UUID, Integer> timeout = new HashMap<>();
    /** The tick in which the client of a player last hit somebody on its own. */
    private static final Map<UUID, Integer> struck = new HashMap<>();

    /** A body that is still falling over does not catch the blow for those behind it. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAttackOfDead(PrePlayerAttackEntityEvent event) {
        if (event.getAttacked() instanceof LivingEntity target && target.isDead()) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        if (!applyDamage) struck.put(event.getPlayer().getUniqueId(), Bukkit.getCurrentTick());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        struck.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void playerAnimation(PlayerAnimationEvent event) {
        // Only process arm swings (attacks)
        if (!event.getAnimationType().equals(PlayerAnimationType.ARM_SWING)) {
            return;
        }

        UUID playerId = event.getPlayer().getUniqueId();

        // This swing already hit. A second hit would only take the charge away from the next one.
        Integer hitAt = struck.get(playerId);
        if (hitAt != null && Bukkit.getCurrentTick() - hitAt <= 1) return;

        // Set swing delay - we'll check in 2 ticks if this was actually a left click
        swingDelay.put(playerId, 2);
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        // Set timeout to indicate a right-click occurred
        timeout.put(playerId, 4);
    }

    @EventHandler
    public void EntityInteractEvent(PlayerInteractEvent event) {
        // Only process right-click actions (both air and block)
        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
                event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        UUID playerId = event.getPlayer().getUniqueId();

        // Set timeout to indicate a right-click occurred
        timeout.put(playerId, 4);

        // Check for hit entity using raytrace
        Optional<ModeledEntity> hitEntity = OrientedBoundingBox.raytraceFromPlayer(event.getPlayer());

        // If no entity was hit, allow normal processing
        if (hitEntity.isEmpty()) {
            return;
        }

        // Nothing happens to the blocks behind the entity. Shields, bows and the like still have to go up against it.
        event.setUseInteractedBlock(Event.Result.DENY);
        if (event.getItem() == null || event.getItem().getMaxItemUseDuration(event.getPlayer()) <= 0) {
            event.setUseItemInHand(Event.Result.DENY);
        }

        // Trigger the right-click event on the modeled entity
        hitEntity.get().getInteractionComponent().callRightClickEvent(event.getPlayer());
    }

    // Add this method to be called every tick (you'll need a scheduler)
    public static void processPendingAttacks() {
        Iterator<Map.Entry<UUID, Integer>> swingIter = swingDelay.entrySet().iterator();
        while (swingIter.hasNext()) {
            Map.Entry<UUID, Integer> entry = swingIter.next();
            UUID playerId = entry.getKey();
            int delay = entry.getValue() - 1;

            if (delay <= 0) {
                // Check if timeout is 0 (no right-click occurred)
                if (timeout.getOrDefault(playerId, 0) == 0) {
                    // This was a genuine left click - execute the attack
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null) {
                        executeLeftClickAttack(player);
                    }
                }
                swingIter.remove();
            } else {
                entry.setValue(delay);
            }
        }

        // Decrement timeouts
        Iterator<Map.Entry<UUID, Integer>> timeoutIter = timeout.entrySet().iterator();
        while (timeoutIter.hasNext()) {
            Map.Entry<UUID, Integer> entry = timeoutIter.next();
            int time = entry.getValue() - 1;
            if (time <= 0) {
                timeoutIter.remove();
            } else {
                entry.setValue(time);
            }
        }
    }

    private static void executeLeftClickAttack(Player player) {
        // Check for hit entity
        Optional<ModeledEntity> hitEntity = OrientedBoundingBox.raytraceFromPlayer(player);

        // If no entity was hit, allow normal processing
        if (hitEntity.isEmpty()) {
            return;
        }

        // Process the hit
        hitEntity.get().getInteractionComponent().callLeftClickEvent(player);
        hitEntity.get().damage(player);
    }

    @EventHandler
    public void onProjectileCreate(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Arrow arrow) activeProjectiles.put(arrow, false);
    }

}