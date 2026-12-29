package com.magmaguy.freeminecraftmodels.props;

import com.magmaguy.freeminecraftmodels.Daedalus;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Collection;
import java.util.TreeSet;

/** What other plugins can do with props. */
public final class Props {

    private static @Nullable PropBlocks blocks;

    private Props() {
    }

    /** Lets the team also place what another plugin has built of blocks. Call it again when any of it has changed. */
    public static void setBlocks(@Nullable PropBlocks source) {
        blocks = source;
        BlockProps.restart();
    }

    static @Nullable PropBlocks.Shape blocks(String id) {
        return blocks == null ? null : blocks.get(id);
    }

    /** Everything that can be placed, whatever it is made of. */
    static Collection<String> ids() {
        TreeSet<String> ids = new TreeSet<>(PropModel.ids());
        if (blocks != null) ids.addAll(blocks.ids());
        return ids;
    }

    /**
     * Shows a model that the world does not save and that the prop commands leave alone.
     *
     * @param location its yaw is where the front looks
     * @param viewer the only one who sees it, or null for everybody
     * @param animated whether it plays its usual animation, if it has one
     * @return remove this to end it
     */
    public static ItemDisplay show(PropModel model, Location location, float scale, boolean animated, @Nullable Player viewer) {
        Quaternionf rotation = new Quaternionf().rotationY((float) Math.toRadians(-location.getYaw()));
        Prop prop = Prop.spawn(model.id(), false, location, rotation, scale, display -> {
            display.setPersistent(false);
            if (viewer != null) Prop.showOnlyTo(display, viewer.getUniqueId());
        });
        if (viewer != null) viewer.showEntity(Daedalus.getPlugin(), prop.display);
        if (animated && model.usualAnimation() != null) prop.animate(model.usualAnimation());
        return prop.display;
    }
}
