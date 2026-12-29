package com.magmaguy.freeminecraftmodels.props;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Plays the animations of props. The display that the world saves stays, but shows nothing while its model moves in its
 * place, with one display for each bone. Those only exist for the players around.
 */
public final class AnimatedProps implements Listener {

    private static final Map<UUID, Animated> running = new HashMap<>();

    /** Also starts the ones around the spawn, which are there before the plugin. */
    public static void restart() {
        List.copyOf(running.keySet()).forEach(AnimatedProps::stop);
        for (World world : Bukkit.getWorlds()) {
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class)) load(display);
        }
    }

    private static void load(ItemDisplay display) {
        Prop prop = Prop.of(display);
        if (prop == null || prop.blocks) return;
        // Left over if the server stopped without warning while somebody edited it.
        if (display.isGlowing() && display.isPersistent()) display.setGlowing(false);
        if (prop.animation() != null) show(prop);
    }

    /** Brings what players see in line with the prop. */
    static void show(Prop prop) {
        UUID id = prop.display.getUniqueId();
        String animation = prop.animation();
        PropModel model = PropModel.get(prop.model);
        if (animation == null || model == null || !model.animations().contains(animation)) {
            stop(id);
            prop.showItem(true);
            return;
        }
        Animated current = running.get(id);
        if (current != null && !current.animation.equals(animation)) {
            stop(id);
            current = null;
        }
        Location location = prop.position.toLocation(prop.display.getWorld());
        if (current != null) {
            current.place(location, prop);
            return;
        }
        prop.showItem(false);
        Animated started = new Animated(prop.model, animation, location, prop.viewer());
        started.place(location, prop);
        started.spawn();
        started.getAnimationComponent().getAnimationManager().loop(animation);
        running.put(id, started);
    }

    private static void stop(UUID id) {
        Animated animated = running.remove(id);
        if (animated != null) animated.remove();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof ItemDisplay display) load(display);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveFromWorldEvent event) {
        stop(event.getEntity().getUniqueId());
    }

    private static final class Animated extends ModeledEntity {

        private static final int VIEW_DISTANCE = 96;
        private final String animation;
        private final @Nullable UUID viewer;

        private Animated(String model, String animation, Location location, @Nullable UUID viewer) {
            super(model, location);
            this.animation = animation;
            this.viewer = viewer;
            setIntangible(true);
        }

        private void place(Location location, Prop prop) {
            setSpawnLocation(location);
            setRotation(prop.rotation);
            setScaleModifier(prop.scale);
        }

        @Override
        public void spawn() {
            spawn(getSpawnLocation());
        }

        @Override
        public boolean isShownTo(Player player) {
            return viewer == null || viewer.equals(player.getUniqueId());
        }

        @Override
        public int getViewDistance() {
            return VIEW_DISTANCE;
        }

        @Override
        public boolean isHiddenByBlocks() {
            return false;
        }
    }
}
