package com.magmaguy.freeminecraftmodels;

import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

/**
 * Unlike a normal DynamicEntity the carrier must remain tracked by the client.
 * Hiding its entity ID also removes the rider's passenger and steering packets.
 */
final class MountRenderer implements Listener, Runnable {
    private static final NamespacedKey STEED = new NamespacedKey("hecate", "steed");
    private static final NamespacedKey OWNER = new NamespacedKey("hecate", "mastery_mount");
    private final HashMap<UUID, Rig> active = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void mount(EntityMountEvent event) {
        Entity horse = event.getMount();
        if (!(event.getEntity() instanceof Player rider)) return;
        var data = horse.getPersistentDataContainer();
        if (!rider.getUniqueId().toString().equals(data.get(OWNER, PersistentDataType.STRING))) return;
        String id = data.get(STEED, PersistentDataType.STRING);
        if (!"WYRM".equals(id) && !"STRIDER".equals(id) && !"RAY".equals(id) && !"GEODE".equals(id)) return;
        active.computeIfAbsent(horse.getUniqueId(), ignored -> new Rig(horse, rider, id));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void detach(EntityDismountEvent event) {
        Rig rig = active.get(event.getDismounted().getUniqueId());
        if (rig != null && rig.driver.equals(event.getEntity())) {
            active.remove(rig.horse.getUniqueId());
            rig.close();
        }
    }

    @Override public void run() {
        active.values().removeIf(rig -> {
            if (rig.horse.isValid() && rig.horse.equals(rig.driver.getVehicle()) && rig.last.getWorld() == rig.horse.getWorld()) {
                rig.tick();
                return false;
            }
            rig.close();
            return true;
        });
    }

    void shutdown() {
        active.values().forEach(Rig::close);
        active.clear();
    }

    private static final class Rig {
        final Entity horse;
        final Player driver;
        final Vector3f anchor = new Vector3f();
        final Quaternionf heading = new Quaternionf();
        boolean posed;
        final boolean wyrm, bird, ray;
        final ArrayList<ItemDisplay> parts = new ArrayList<>();
        Location last;
        float phase;

        Rig(Entity horse, Player driver, String id) {
            this.driver = driver;
            this.horse = horse;
            wyrm = id.equals("WYRM");
            bird = id.equals("STRIDER");
            ray = id.equals("RAY");
            last = horse.getLocation();
            String key = ("mount/" + id + "_" + horse.getPersistentDataContainer().getOrDefault(
                    new NamespacedKey("hecate", "steed_coat"), PersistentDataType.STRING, "CHESTNUT")).toLowerCase(Locale.ROOT);
            add(key + "_body");
            for (int i = 0; i < (bird || ray ? 2 : 4); i++) add(key + "_limb");
            if (horse instanceof LivingEntity living) living.setInvisible(true);
        }

        void add(String key) {
            var stack = new ItemStack(Material.PAPER);
            stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("erethon", key)));
            var origin = last.clone();
            origin.setYaw(0);
            origin.setPitch(0);
            parts.add(horse.getWorld().spawn(origin, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setInvulnerable(true);
                display.setGravity(false);
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                display.setItemStack(stack);
                display.setViewRange(1.25f);
            }));
        }

        void tick() {
            Location pos = horse.getLocation();
            pos.setPitch(0);
            float speed = (float) Math.min(1, Math.hypot(pos.getX()-last.getX(), pos.getZ()-last.getZ()));
            boolean air = !horse.isOnGround();
            // The local client predicts its own passenger tree. Attach to the driver so
            // the creature's second seat and the real passenger order remain untouched.
            var rider = ((CraftEntity) driver).getHandle();
            var vehicle = ((CraftEntity) horse).getHandle();
            for (var part : parts) {
                if (!driver.equals(part.getVehicle())) {
                    ((CraftEntity) part).getHandle().startRiding(rider, true, false);
                }
            }
            last = pos;
            phase += wyrm || ray ? .14f + speed * .35f : speed * 1.55f;
            int age = horse.getTicksLived();
            if (posed && (age & 1) != 0) return;
            if (posed) {
                for (var display : parts) {
                    if (display.getInterpolationDuration() == 0) display.setInterpolationDuration(2);
                }
            }
            posed = true;

            // Passenger look packets snap independently of display interpolation.
            // Keep entity yaw fixed and turn the whole pose on one interpolation clock.
            heading.rotationY((float) Math.toRadians(-pos.getYaw()));
            var part = ((CraftEntity) parts.getFirst()).getHandle();
            var offset = vehicle.getPassengerRidingPosition(rider).subtract(vehicle.position())
                    .subtract(rider.getVehicleAttachmentPoint(vehicle))
                    .add(rider.getPassengerRidingPosition(part).subtract(rider.position()))
                    .subtract(part.getVehicleAttachmentPoint(rider));
            anchor.set((float) offset.x, (float) offset.y, (float) offset.z).negate();
            float bob = wyrm ? .065f * (float) Math.sin(phase)
                    : .016f * (float) Math.sin(age * .12) + speed * .055f * Math.abs((float) Math.sin(phase));
            if (ray) {
                pose(0, 0, .245f + bob, 0, 0, 0);
                for (int i=0; i<2; i++) {
                    int side = i == 0 ? 1 : -1;
                    ItemDisplay fin = parts.get(i+1);
                    fin.setInterpolationDelay(0);
                    fin.setTransformation(new Transformation(translation(-side*.62f,.32f+bob,0),
                            new Quaternionf(heading).rotateZ(side*(.4f*(float)Math.sin(phase)-.13f)),
                            new Vector3f(side*1.35f,1,1), new Quaternionf()));
                }
                return;
            }
            pose(0, 0, (wyrm ? 1.65f : .91f) + bob, 0, air ? .12f : 0, 0);
            for (int i = 0; i < parts.size()-1; i++) {
                int side = i % 2 == 0 ? 1 : -1;
                int end = i < 2 ? 1 : -1;
                float stride = air ? -.65f : side * end * (float) Math.sin(phase) * Math.min(.88f, speed*2);
                if (wyrm) {
                    pose(i+1, side*.37f, 1.57f+bob, end*.4f, .15f,
                            -side*(1.02f + .29f*(float)Math.sin(phase+end)));
                } else {
                    pose(i+1, side*(bird ? .23f : .4f), (bird ? .81f : .625f)+bob,
                            bird ? -.08f : end*.43f, stride, 0);
                }
            }
        }

        Vector3f translation(float x, float y, float z) {
            return new Vector3f(x, y, z).rotate(heading).add(anchor);
        }

        void pose(int index, float x, float y, float z, float pitch, float yaw) {
            ItemDisplay display = parts.get(index);
            display.setInterpolationDelay(0);
            display.setTransformation(new Transformation(translation(x,y,z),
                    new Quaternionf(heading), new Vector3f(1), new Quaternionf().rotateY(yaw).rotateX(pitch)));
        }

        void close() {
            parts.forEach(ItemDisplay::remove);
            if (horse.isValid() && horse instanceof LivingEntity living) living.setInvisible(false);
        }
    }
}
