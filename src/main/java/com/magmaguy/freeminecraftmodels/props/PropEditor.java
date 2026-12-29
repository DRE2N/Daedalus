package com.magmaguy.freeminecraftmodels.props;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lets someone move, turn and scale a prop with the keys they walk with. A new prop is carried along where they look.
 * With the other tools they stand still, so that the keys belong to the prop.
 */
public final class PropEditor implements Listener, Runnable {

    private enum Tool {
        CARRY("Carry", "Look where it should go  •  Wheel: turn"),
        MOVE("Move", "WASD, Space, Shift: move  •  Wheel: up and down  •  Ctrl: large steps"),
        ROTATE("Rotate", "A D: turn  •  W S: tilt  •  Space, Shift: roll  •  Ctrl: 45°"),
        SCALE("Scale", "W S or wheel: larger, smaller  •  Ctrl: large steps");

        private final String label, keys;

        Tool(String label, String keys) {
            this.label = label;
            this.keys = keys;
        }

        private Tool next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private static final NamespacedKey SPEED = new NamespacedKey("daedalus", "prop_edit_speed");
    private static final NamespacedKey NO_JUMP = new NamespacedKey("daedalus", "prop_edit");
    private static final double REACH = 24, CARRY_DISTANCE = 6;
    /** Positions are on a grid as fine as a pixel of a block. */
    private static final int GRID = 16;
    /** Ticks until a held key repeats, so that a short press is always exactly one step. */
    private static final int REPEAT_DELAY = 6;
    private static final int LARGE_STEP_TICKS = 5;
    /** The client still sends clicks for a moment after the one that ends the edit. */
    private static final int CLICK_GRACE_TICKS = 10;

    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Integer> justFinished = new HashMap<>();

    void place(Player player, PropModel model, @Nullable String animation) {
        Prop prop = placed(player, model.id(), false);
        if (animation != null) prop.animate(animation);
        start(player, prop, true, Tool.CARRY);
        model.problems().forEach(problem -> PropCommand.tell(player, problem, NamedTextColor.RED));
    }

    /** Something built of blocks. */
    void place(Player player, String blocks) {
        start(player, placed(player, blocks, true), true, Tool.CARRY);
    }

    private Prop placed(Player player, String model, boolean blocks) {
        finish(player);
        // The front looks at whoever places it.
        double yaw = Math.round((player.getYaw() + 180) / 15) * 15;
        return Prop.spawn(model, blocks, target(player), new Quaternionf().rotationY((float) Math.toRadians(-yaw)), 1, display -> { });
    }

    void copy(Player player, Prop original) {
        finish(player);
        if (original.blocks ? Props.blocks(original.model) == null : PropModel.get(original.model) == null) {
            PropCommand.tell(player, original.model + " does not exist anymore.", NamedTextColor.RED);
            return;
        }
        Prop prop = Prop.spawn(original.model, original.blocks, target(player), original.rotation, original.scale, display -> { });
        if (original.animation() != null) prop.animate(original.animation());
        start(player, prop, true, Tool.CARRY);
    }

    void edit(Player player, Prop prop) {
        if (edited(player) != null) return;
        start(player, prop, false, Tool.MOVE);
    }

    private void start(Player player, Prop prop, boolean isNew, Tool tool) {
        Session session = new Session(player, prop, isNew);
        sessions.put(player.getUniqueId(), session);
        prop.setEdited(true);
        session.use(tool);
    }

    @Nullable Prop edited(Player player) {
        Session session = sessions.get(player.getUniqueId());
        return session == null ? null : session.prop;
    }

    boolean isEditedByOther(Player player, Prop prop) {
        return sessions.values().stream().anyMatch(session -> session.player != player && session.prop.display.equals(prop.display));
    }

    /** Ends the edit of a prop that is about to be removed. */
    void forget(Prop prop) {
        for (Session session : List.copyOf(sessions.values())) {
            if (session.prop.display.equals(prop.display)) finish(session.player);
        }
    }

    boolean cancel(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return false;
        session.undo();
        finish(player);
        PropCommand.tell(player, session.isNew ? "Placed nothing." : "The prop is as it was before.", NamedTextColor.YELLOW);
        return true;
    }

    private void finish(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session == null) return;
        session.close();
        justFinished.put(player.getUniqueId(), Bukkit.getCurrentTick());
    }

    public void shutdown() {
        List.copyOf(sessions.values()).forEach(session -> finish(session.player));
    }

    @Override
    public void run() {
        for (Session session : List.copyOf(sessions.values())) {
            if (!session.prop.display.isValid()) finish(session.player);
            else session.tick();
        }
    }

    private static Location target(Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();
        RayTraceResult hit = player.getWorld().rayTraceBlocks(eye, direction, REACH, FluidCollisionMode.NEVER, true);
        Vector point = hit == null ? eye.toVector().add(direction.multiply(CARRY_DISTANCE)) : hit.getHitPosition();
        point.setX(onGrid(point.getX())).setY(onGrid(point.getY())).setZ(onGrid(point.getZ()));
        // On a wall or ceiling the point would be inside of the block, where it is dark.
        if (hit != null && hit.getHitBlockFace() != null && hit.getHitBlockFace() != BlockFace.UP) {
            point.add(hit.getHitBlockFace().getDirection().multiply(1.0 / GRID));
        }
        return point.toLocation(player.getWorld());
    }

    private static double onGrid(double value) {
        return (double) Math.round(value * GRID) / GRID;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInput(PlayerInputEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null) session.press(event.getPlayer().getCurrentInput(), event.getInput());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session == null) return;
        event.setCancelled(true);
        session.use(session.tool.next());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWheel(PlayerItemHeldEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        // From the last slot, the wheel goes on to the first one.
        if (session != null) session.wheel(4 - (event.getNewSlot() - event.getPreviousSlot() + 13) % 9);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent event) {
        if (swallow(event.getPlayer(), event) && event.getAction().isLeftClick()) finish(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && swallow(player, event)) finish(player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreak(BlockBreakEvent event) {
        swallow(event.getPlayer(), event);
    }

    /** @return whether the player edits a prop */
    private boolean swallow(Player player, Cancellable event) {
        boolean editing = sessions.containsKey(player.getUniqueId());
        Integer finished = justFinished.get(player.getUniqueId());
        if (editing || finished != null && Bukkit.getCurrentTick() - finished < CLICK_GRACE_TICKS) event.setCancelled(true);
        return editing;
    }

    /** Pressing space twice. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onFly(PlayerToggleFlightEvent event) {
        Session session = sessions.get(event.getPlayer().getUniqueId());
        if (session != null && session.tool != Tool.CARRY) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        finish(event.getPlayer());
        justFinished.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        finish(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        finish(event.getPlayer());
    }

    /** If the server stopped without warning during an edit, the player would be unable to move. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        release(event.getPlayer());
    }

    private static void hold(Player player) {
        var data = player.getPersistentDataContainer();
        if (data.has(SPEED)) return;
        data.set(SPEED, PersistentDataType.STRING, player.getWalkSpeed() + ";" + player.getFlySpeed());
        // The speed of the attribute alone would change the field of view.
        player.setWalkSpeed(0);
        player.setFlySpeed(0);
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) jump.addTransientModifier(new AttributeModifier(NO_JUMP, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    private static void release(Player player) {
        var data = player.getPersistentDataContainer();
        String speed = data.get(SPEED, PersistentDataType.STRING);
        if (speed == null) return;
        data.remove(SPEED);
        player.setWalkSpeed(Float.parseFloat(speed.split(";")[0]));
        player.setFlySpeed(Float.parseFloat(speed.split(";")[1]));
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) jump.removeModifier(NO_JUMP);
    }

    private static final class Session {
        private final Player player;
        private final Prop prop;
        private final boolean isNew;
        private final Vector position;
        private final Quaternionf rotation;
        private final float scale;
        private final int slot;
        private Tool tool;
        private int heldSince, ticks;

        private Session(Player player, Prop prop, boolean isNew) {
            this.player = player;
            this.prop = prop;
            this.isNew = isNew;
            position = prop.position.clone();
            rotation = new Quaternionf(prop.rotation);
            scale = prop.scale;
            slot = player.getInventory().getHeldItemSlot();
        }

        private void use(Tool next) {
            tool = next;
            heldSince = Bukkit.getCurrentTick();
            if (tool == Tool.CARRY) release(player);
            else hold(player);
            show();
        }

        private void undo() {
            if (isNew) {
                prop.display.remove();
                return;
            }
            prop.position.copy(position);
            prop.rotation.set(rotation);
            prop.scale = scale;
            prop.update();
        }

        private void close() {
            release(player);
            player.getInventory().setHeldItemSlot(slot);
            player.sendActionBar(Component.empty());
            if (!prop.display.isValid()) return;
            prop.setEdited(false);
        }

        private void tick() {
            if (++ticks % 20 == 0) show();
            if (tool == Tool.CARRY) {
                Vector target = target(player).toVector();
                if (target.equals(prop.position)) return;
                prop.position.copy(target);
                prop.update();
                return;
            }
            int held = Bukkit.getCurrentTick() - heldSince;
            Input input = player.getCurrentInput();
            int every = input.isSprint() ? LARGE_STEP_TICKS : tool == Tool.MOVE ? 1 : 2;
            if (held > REPEAT_DELAY && held % every == 0) step(axes(input), input.isSprint());
        }

        /** Right, up and forward, each from -1 to 1. */
        private static int[] axes(Input input) {
            return new int[]{axis(input.isRight(), input.isLeft()), axis(input.isJump(), input.isSneak()), axis(input.isForward(), input.isBackward())};
        }

        private static int axis(boolean more, boolean less) {
            return (more ? 1 : 0) - (less ? 1 : 0);
        }

        private void press(Input before, Input now) {
            if (tool == Tool.CARRY) return;
            int[] old = axes(before), pressed = axes(now);
            for (int i = 0; i < 3; i++) if (pressed[i] == old[i]) pressed[i] = 0;
            if (pressed[0] == 0 && pressed[1] == 0 && pressed[2] == 0) return;
            heldSince = Bukkit.getCurrentTick();
            step(pressed, now.isSprint());
        }

        private void step(int[] axes, boolean large) {
            if (axes[0] == 0 && axes[1] == 0 && axes[2] == 0) return;
            // Along the grid of the world, in the direction closest to where the player looks.
            Vector forward = player.getFacing().getDirection();
            Vector right = new Vector(-forward.getZ(), 0, forward.getX());
            switch (tool) {
                case MOVE -> {
                    double distance = large ? 0.5 : 1.0 / GRID;
                    prop.position.add(right.multiply(axes[0] * distance)).add(forward.multiply(axes[2] * distance)).add(new Vector(0, axes[1] * distance, 0));
                }
                case ROTATE -> {
                    int degrees = large ? 45 : 5;
                    turn(new Vector(0, 1, 0), axes[0] * degrees);
                    turn(right, -axes[2] * degrees);
                    turn(forward, axes[1] * degrees);
                }
                case SCALE -> scale(Math.clamp(axes[0] + axes[1] + axes[2], -1, 1), large);
                case CARRY -> {
                    return;
                }
            }
            changed();
        }

        private void wheel(int notches) {
            boolean large = player.getCurrentInput().isSprint();
            switch (tool) {
                case CARRY -> turn(new Vector(0, 1, 0), notches * (large ? 45 : 15));
                case MOVE -> prop.position.add(new Vector(0, notches * (large ? 0.5 : 1.0 / GRID), 0));
                case ROTATE -> turn(new Vector(0, 1, 0), notches * (large ? 45 : 5));
                case SCALE -> scale(notches, large);
            }
            changed();
        }

        private void turn(Vector axis, int degrees) {
            if (degrees == 0) return;
            prop.rotation.premul(new Quaternionf().rotationAxis((float) Math.toRadians(degrees), axis.toVector3f())).normalize();
        }

        private void scale(int steps, boolean large) {
            prop.scale = Math.clamp((float) (prop.scale * Math.pow(large ? 1.25 : 1.05, steps)), Prop.MIN_SCALE, Prop.MAX_SCALE);
        }

        private void changed() {
            prop.update();
            show();
        }

        private void show() {
            String size = tool == Tool.SCALE ? " " + Math.round(prop.scale * 100) + "%" : "";
            player.sendActionBar(Component.text(tool.label + size, NamedTextColor.GOLD).append(Component.text(
                    "  |  " + tool.keys + "  |  F: " + tool.next().label + "  •  Left click: done", NamedTextColor.GRAY)));
        }
    }
}
