package com.magmaguy.freeminecraftmodels.props;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.magmaguy.freeminecraftmodels.Daedalus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows the props that are built of blocks. The world only saves one empty display for each, and the blocks are put
 * around it whenever it is loaded, so a prop always looks like the latest version of what was built.
 */
public final class BlockProps implements Listener {

    private static final Map<UUID, List<BlockDisplay>> shown = new HashMap<>();

    static void restart() {
        shutdown();
        for (World world : Bukkit.getWorlds()) {
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class)) {
                Prop prop = Prop.of(display);
                if (prop != null && prop.blocks) show(prop);
            }
        }
    }

    public static void shutdown() {
        shown.values().forEach(blocks -> blocks.forEach(Entity::remove));
        shown.clear();
    }

    static void show(Prop prop) {
        UUID id = prop.display.getUniqueId();
        PropBlocks.Shape shape = Props.blocks(prop.model);
        List<BlockDisplay> blocks = shown.get(id);
        if (blocks != null && (shape == null || blocks.size() != shape.parts().size() || !blocks.stream().allMatch(Entity::isValid))) {
            blocks.forEach(Entity::remove);
            shown.remove(id);
            blocks = null;
        }
        if (shape == null) return;
        Location location = prop.display.getLocation();
        if (blocks == null) {
            blocks = new ArrayList<>();
            for (PropBlocks.Part part : shape.parts()) {
                blocks.add(location.getWorld().spawn(location, BlockDisplay.class, block -> {
                    block.setPersistent(false);
                    block.setBlock(part.block());
                    copy(prop, block, part.place());
                }));
            }
            shown.put(id, blocks);
            return;
        }
        for (int i = 0; i < blocks.size(); i++) {
            blocks.get(i).teleport(location);
            copy(prop, blocks.get(i), shape.parts().get(i).place());
        }
    }

    private static void copy(Prop prop, BlockDisplay block, Transformation place) {
        ItemDisplay display = prop.display;
        Transformation whole = display.getTransformation();
        Vector3f corner = prop.rotation.transform(new Vector3f(place.getTranslation()).mul(prop.scale)).add(whole.getTranslation());
        block.setTransformation(new Transformation(corner, new Quaternionf(prop.rotation).mul(place.getLeftRotation()),
                new Vector3f(place.getScale()).mul(prop.scale), place.getRightRotation()));
        block.setViewRange(display.getViewRange());
        block.setGlowing(display.isGlowing());
        block.setInterpolationDuration(display.getInterpolationDuration());
        block.setTeleportDuration(display.getTeleportDuration());
    }

    /** Nothing can be spawned while the chunk is still being loaded. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdd(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof ItemDisplay display) || !Prop.isBlocks(display)) return;
        Bukkit.getScheduler().runTask(Daedalus.getPlugin(), () -> {
            if (display.isValid()) show(Prop.of(display));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveFromWorldEvent event) {
        List<BlockDisplay> blocks = shown.remove(event.getEntity().getUniqueId());
        if (blocks == null || !Daedalus.getPlugin().isEnabled()) return;
        Bukkit.getScheduler().runTask(Daedalus.getPlugin(), () -> blocks.forEach(Entity::remove));
    }
}
