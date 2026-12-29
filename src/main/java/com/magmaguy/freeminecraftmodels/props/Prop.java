package com.magmaguy.freeminecraftmodels.props;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;
import org.joml.Intersectionf;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * A model that stands in the world as decoration. It is an ordinary item display which the world saves, so nothing has to
 * run for it, and it moves with the ground when the map is updated.
 */
final class Prop {

    static final float MIN_SCALE = 0.05f, MAX_SCALE = 20;

    private static final NamespacedKey MODEL = new NamespacedKey("daedalus", "prop_model");
    /** The model is not one of Blockbench, but built of blocks. */
    private static final NamespacedKey BLOCKS = new NamespacedKey("daedalus", "prop_blocks");
    private static final NamespacedKey VIEWER = new NamespacedKey("daedalus", "prop_viewer");
    private static final NamespacedKey ANIMATION = new NamespacedKey("daedalus", "prop_animation");
    /** How far up to look for a block with light, if the prop stands in the ground. */
    private static final int LIGHT_SEARCH = 8;
    private static final double SELECT_DISTANCE = 48;

    final ItemDisplay display;
    final String model;
    final boolean blocks;
    final Vector position;
    final Quaternionf rotation;
    float scale;

    private Prop(ItemDisplay display, String model) {
        this.display = display;
        this.model = model;
        this.blocks = isBlocks(display);
        Location location = display.getLocation();
        Transformation transformation = display.getTransformation();
        // Something else, like WorldEdit, may have turned the display itself.
        Quaternionf turned = new Quaternionf().rotationYXZ((float) Math.toRadians(-location.getYaw()), (float) Math.toRadians(location.getPitch()), 0);
        position = location.toVector().add(Vector.fromJOML(turned.transform(transformation.getTranslation())));
        rotation = turned.mul(transformation.getLeftRotation());
        scale = transformation.getScale().x;
    }

    static Prop spawn(String model, boolean blocks, Location location, Quaternionf rotation, float scale, Consumer<ItemDisplay> setup) {
        Location upright = location.clone();
        upright.setYaw(0);
        upright.setPitch(0);
        Prop prop = new Prop(location.getWorld().spawn(upright, ItemDisplay.class, display -> {
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.getPersistentDataContainer().set(MODEL, PersistentDataType.STRING, model);
            if (blocks) display.getPersistentDataContainer().set(BLOCKS, PersistentDataType.BYTE, (byte) 1);
            setup.accept(display);
        }), model);
        prop.rotation.set(rotation);
        prop.scale = scale;
        prop.update();
        return prop;
    }

    static boolean isBlocks(ItemDisplay display) {
        return display.getPersistentDataContainer().has(BLOCKS);
    }

    static void showOnlyTo(ItemDisplay display, UUID viewer) {
        display.setVisibleByDefault(false);
        display.getPersistentDataContainer().set(VIEWER, PersistentDataType.STRING, viewer.toString());
    }

    /** The only one who sees it, or null for everybody. */
    @Nullable UUID viewer() {
        String viewer = display.getPersistentDataContainer().get(VIEWER, PersistentDataType.STRING);
        return viewer == null ? null : UUID.fromString(viewer);
    }

    /** Marks it for whoever edits it, and lets it glide between two steps. */
    void setEdited(boolean edited) {
        display.setGlowing(edited);
        display.setInterpolationDuration(edited ? 2 : 0);
        display.setTeleportDuration(edited ? 2 : 0);
        if (blocks) BlockProps.show(this);
    }

    /** The animation it plays, or null if it stands still. */
    @Nullable String animation() {
        return display.getPersistentDataContainer().get(ANIMATION, PersistentDataType.STRING);
    }

    void animate(@Nullable String animation) {
        if (animation == null) display.getPersistentDataContainer().remove(ANIMATION);
        else display.getPersistentDataContainer().set(ANIMATION, PersistentDataType.STRING, animation);
        AnimatedProps.show(this);
    }

    /** The display itself is empty while an animated model takes its place. */
    void showItem(boolean shown) {
        if (display.getItemStack().isEmpty() != shown) return;
        ItemStack item = shown ? new ItemStack(Material.PAPER) : ItemStack.empty();
        if (shown) item.editMeta(meta -> meta.setItemModel(PropModel.itemKey(model)));
        display.setItemStack(item);
    }

    static @Nullable Prop of(Entity entity) {
        if (!(entity instanceof ItemDisplay display)) return null;
        String model = display.getPersistentDataContainer().get(MODEL, PersistentDataType.STRING);
        return model == null ? null : new Prop(display, model);
    }

    /** The prop someone looks at, or the nearest one within reach. */
    static @Nullable Prop find(Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();
        Prop best = null;
        double distance = Double.POSITIVE_INFINITY;
        for (Entity entity : player.getWorld().getNearbyEntities(eye, SELECT_DISTANCE, SELECT_DISTANCE, SELECT_DISTANCE, ItemDisplay.class::isInstance)) {
            Prop prop = of(entity);
            // Content shows the others for a while and takes them away by itself.
            if (prop == null || !entity.isPersistent()) continue;
            double hit = prop.hit(eye.toVector(), direction);
            // Not looking at it only counts if it is close, and less than any that is looked at.
            if (Double.isNaN(hit)) {
                double away = prop.position.distance(player.getLocation().toVector());
                if (away > 4) continue;
                hit = 1000 + away;
            }
            if (hit < distance) {
                distance = hit;
                best = prop;
            }
        }
        return best;
    }

    /** How far away the view meets the prop, or NaN. */
    private double hit(Vector eye, Vector direction) {
        Matrix4f toProp = new Matrix4f().rotate(rotation).scale(scale).invert();
        Vector3f from = toProp.transformPosition(eye.clone().subtract(position).toVector3f());
        Vector3f along = toProp.transformDirection(direction.toVector3f());
        Vector2f result = new Vector2f();
        // Thin things are hard to aim at.
        Vector3f min = corner(false).sub(0.05f, 0.05f, 0.05f), max = corner(true).add(0.05f, 0.05f, 0.05f);
        if (!Intersectionf.intersectRayAab(from, along, min, max, result)) return Double.NaN;
        // The direction is scaled as well, so this is in blocks of the world.
        return Math.max(0, result.x);
    }

    /** The lowest or highest corner. The display already turns items around, so the model does not look north but south. */
    private Vector3f corner(boolean highest) {
        PropBlocks.Shape built = blocks ? Props.blocks(model) : null;
        if (built != null) {
            float half = (float) built.width() / 2;
            return highest ? new Vector3f(half, (float) built.height(), half) : new Vector3f(-half, 0, -half);
        }
        PropModel shape = blocks ? null : PropModel.get(model);
        if (shape == null) return highest ? new Vector3f(0.5f, 0.5f, 0.5f) : new Vector3f(-0.5f, -0.5f, -0.5f);
        Vector3fc min = shape.min(), max = shape.max();
        return highest ? new Vector3f(-min.x(), max.y(), -min.z()) : new Vector3f(-max.x(), min.y(), -max.z());
    }

    /** Shows the position, rotation and scale in the world. */
    void update() {
        World world = display.getWorld();
        double y = position.getY();
        // The client takes the light from the block a display is in, so a prop that is sunk into the ground would be black.
        for (int up = 0; up <= LIGHT_SEARCH; up++) {
            int block = position.getBlockY() + up;
            if (world.getBlockAt(position.getBlockX(), block, position.getBlockZ()).getType().isOccluding()) continue;
            if (up > 0) y = block + 0.1;
            break;
        }
        float sunk = (float) (position.getY() - y);
        display.teleport(new Location(world, position.getX(), y, position.getZ(), 0, 0));
        display.setTransformation(new Transformation(new Vector3f(0, sunk, 0), new Quaternionf(rotation), new Vector3f(scale), new Quaternionf()));

        Vector3f low = corner(false).mul(scale), high = corner(true).mul(scale);
        float side = 0, bottom = Float.POSITIVE_INFINITY, top = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < 8; i++) {
            Vector3f point = rotation.transform(new Vector3f((i & 1) == 0 ? low.x : high.x, (i & 2) == 0 ? low.y : high.y, (i & 4) == 0 ? low.z : high.z));
            side = Math.max(side, Math.max(Math.abs(point.x), Math.abs(point.z)));
            bottom = Math.min(bottom, point.y + sunk);
            top = Math.max(top, point.y + sunk);
        }
        // With a size, the client skips the prop while it is out of view. The box starts at the display, so it does not fit below.
        // The rotation of single cubes is not part of the corners.
        boolean fits = bottom > -0.25f;
        display.setDisplayWidth(fits ? side * 2.5f : 0);
        display.setDisplayHeight(fits ? top * 1.25f + 0.25f : 0);
        display.setViewRange(Math.clamp(Math.max(side * 2, top - bottom) / 3, 1f, 2f));
        if (blocks) BlockProps.show(this);
        else AnimatedProps.show(this);
    }
}
