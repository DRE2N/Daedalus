package com.magmaguy.freeminecraftmodels.customentity;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.MetadataHandler;
import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.customentity.core.Bone;
import com.magmaguy.freeminecraftmodels.customentity.core.RegisterModelEntity;
import com.magmaguy.freeminecraftmodels.customentity.core.Skeleton;
import com.magmaguy.freeminecraftmodels.customentity.core.components.AnimationComponent;
import com.magmaguy.freeminecraftmodels.customentity.core.components.DamageableComponent;
import com.magmaguy.freeminecraftmodels.customentity.core.components.HitboxComponent;
import com.magmaguy.freeminecraftmodels.customentity.core.components.InteractionComponent;
import com.magmaguy.freeminecraftmodels.dataconverter.BoneBlueprint;
import com.magmaguy.freeminecraftmodels.dataconverter.FileModelConverter;
import com.magmaguy.freeminecraftmodels.dataconverter.SkeletonBlueprint;
import com.magmaguy.freeminecraftmodels.packets.PacketBatch;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ModeledEntity {

    /** Models are added by the main thread and also removed by the threads of the clock. */
    static final Set<ModeledEntity> loadedModeledEntities = ConcurrentHashMap.newKeySet();
    private final String entityID;
    private final String name = "default";
    private volatile Location spawnLocation = null;
    private final List<TextDisplay> nametags = new ArrayList<>();
    private final Location lastSeenLocation;
    protected int tickCounter = 0;
    /**
     * Whether the entity is currently dying.
     * This is set to true when the entity is in the process of getting removed with a death animation.
     */

    private volatile boolean isDying = false;
    private SkeletonBlueprint skeletonBlueprint = null;
    private Skeleton skeleton;
    private volatile boolean markForRemoval = false;
    private volatile boolean isRemoved = false;
    private volatile double scaleModifier = 1.0;
    private volatile boolean tickedByOwner = false;
    private volatile boolean intangible = false;
    private volatile boolean upsideDown = false;
    private volatile Quaternionfc rotation = null;
    // Collision detection properties

    protected volatile Entity underlyingEntity = null;
    private Component displayName = null;

    private final InteractionComponent interactionComponent = new InteractionComponent(this);
    private final HitboxComponent hitboxComponent = new HitboxComponent(this);
    private final DamageableComponent damageableComponent = new DamageableComponent(this);
    private final AnimationComponent animationComponent = new AnimationComponent(this);

    public ModeledEntity(String entityID, Location spawnLocation) {
        this.entityID = entityID;
        this.spawnLocation = spawnLocation;
        this.lastSeenLocation = spawnLocation;

        FileModelConverter fileModelConverter = FileModelConverter.getConvertedFileModels().get(entityID);
        if (fileModelConverter == null) {
            Daedalus.log("Failed to initialize ModeledEntity: FileModelConverter not found for entityID: " + entityID);
            return;
        }

        skeletonBlueprint = fileModelConverter.getSkeletonBlueprint();
        if (skeletonBlueprint == null) {
            Daedalus.log("Failed to initialize ModeledEntity: SkeletonBlueprint not found for entityID: " + entityID);
            return;
        }

        skeleton = new Skeleton(skeletonBlueprint, this);

        animationComponent.initializeAnimationManager(fileModelConverter);

        loadedModeledEntities.add(this);
        ModeledEntitiesClock.register(this); // Adds to the queue of pending entities to be ticked
    }

    public void setUnderlyingEntity(Entity underlyingEntity) {
        this.underlyingEntity = underlyingEntity;
        if (!(underlyingEntity instanceof PlayerDisguiseEntity))
            RegisterModelEntity.registerModelEntity(underlyingEntity, getSkeletonBlueprint().getModelName());
        hitboxComponent.setCustomHitboxOnUnderlyingEntity();
    }

    private static boolean isNameTag(ArmorStand armorStand) {
        return armorStand.getPersistentDataContainer().has(BoneBlueprint.nameTagKey, PersistentDataType.BYTE);
    }

    public static void shutdown() {
        // Create a copy of the collection to avoid ConcurrentModificationException
        HashSet<ModeledEntity> entitiesToRemove = new HashSet<>(loadedModeledEntities);

        // Iterate over the copy
        for (ModeledEntity entity : entitiesToRemove) {
            entity.shutdownRemove();
        }

        // Clear the original collection
        loadedModeledEntities.clear();
    }

    public void setDisplayName(Component displayName) {
        this.displayName = displayName;
        getSkeleton().getNametags().forEach(nametag -> nametag.getBoneTransforms().setTextDisplayText(displayName));
    }

    public void setDisplayNameVisible(boolean visible) {
        getSkeleton().getNametags().forEach(nametag -> nametag.getBoneTransforms().setTextDisplayVisible(visible));
    }

    /**
     * Gets the set of UUIDs of all viewers (players who can see the entity)
     *
     * @return
     */
    public HashSet<UUID> getViewers() {
        return skeleton.getSkeletonWatchers().getViewers();
    }

    public Location getSpawnLocation() {
        return spawnLocation.clone();
    }

    protected void displayInitializer() {
        skeleton.generateDisplays();
    }

    public void setMarkForRemoval(boolean markForRemoval) {
        this.markForRemoval = markForRemoval;
    }

    public void spawn(Entity entity) {
        setUnderlyingEntity(entity);
        this.spawnLocation = entity.getLocation();
        displayInitializer();
    }

    public void spawn(Location location) {
        this.spawnLocation = location;
        displayInitializer();
    }

    public void spawn() {
        spawn(lastSeenLocation);
    }

    protected void shutdownRemove() {
        remove();
    }

    /**
     * The clock moves every model by itself. Whoever needs the animation to keep step with the game, such as a boss
     * whose hits belong to a certain frame, takes over and calls {@link #tick()} once per server tick.
     */
    public void setTickedByOwner(boolean tickedByOwner) {
        this.tickedByOwner = tickedByOwner;
    }

    public boolean isTickedByOwner() {
        return tickedByOwner;
    }

    /** Nobody can click, hit or shoot it. For things that are only there to be seen. */
    public void setIntangible(boolean intangible) {
        this.intangible = intangible;
    }

    public boolean isIntangible() {
        return intangible;
    }

    /** Its feet stay where they are and the rest of it hangs down from there, like a reflection in the ground. */
    public void setUpsideDown(boolean upsideDown) {
        this.upsideDown = upsideDown;
    }

    public boolean isUpsideDown() {
        return upsideDown;
    }

    /** Turns the whole model freely, in place of the yaw of its location. */
    private volatile Quaternionf lean;

    /** Tilts the whole model around its feet on top of everything else, or not any more with null. */
    public void setLean(Quaternionfc lean) {
        this.lean = lean == null ? null : new Quaternionf(lean);
    }

    public Quaternionfc getLean() {
        return lean;
    }

    public void setRotation(Quaternionfc rotation) {
        this.rotation = new Quaternionf(rotation);
    }

    /** The rotation set for the whole model, or null if it follows the yaw of its location. */
    public Quaternionfc getRotation() {
        return rotation;
    }

    /** Whether a player may see it at all. Asked by the threads of the clock. */
    public boolean isShownTo(Player player) {
        return true;
    }

    /** How far away players can see it, in blocks. */
    public int getViewDistance() {
        return DefaultConfig.maxModelViewDistance;
    }

    /** Whether players only get to see it while no blocks are in between. */
    public boolean isHiddenByBlocks() {
        return true;
    }

    /**
     * Takes parts off the model, together with everything that hangs on them. Animations go on without them and the
     * hitbox stays. Only counts for this model, so another one for the same entity is complete again.
     *
     * @param bones gets the names from Blockbench, for example {@code "helmet"::equals} or {@code name -> name.startsWith("shard_")}
     */
    public void hideBones(Predicate<String> bones) {
        skeleton.setBonesHidden(bones, true);
    }

    /** Puts hidden parts back. They stay away for as long as a bone they hang on is hidden. */
    public void showBones(Predicate<String> bones) {
        skeleton.setBonesHidden(bones, false);
    }

    /**
     * Leaves nothing of the model but these bones and what hangs on them, even if they hang on something that is gone. They
     * stay where they belong. Hidden bones stay hidden.
     *
     * @param bones gets the names from Blockbench
     */
    public void showOnly(Predicate<String> bones) {
        skeleton.showOnly(bones);
    }

    /**
     * Shows an item in place of the cubes of some bones, such as the weapon somebody holds. Its grip sits on the pivot of the
     * bone, the blade points up, and its flat sides look to the left and right of the model. Build the bone like that too,
     * then the item fits into every animation and the cubes remain for those without one. Call it after {@link #spawn}.
     *
     * @param bones gets the names from Blockbench. They need cubes of their own
     * @param item  null for the cubes
     * @param size  1 is as large as in the hand of a player, if the model itself has that size
     */
    public void showItem(Predicate<String> bones, ItemStack item, double size) {
        skeleton.showItem(bones, item == null || item.isEmpty() ? null : CraftItemStack.asNMSCopy(item), (float) size);
    }

    /** Whether the client leaves bones out whose middle is not on the screen. Too early for bones of several blocks. */
    public boolean isCulled() {
        return true;
    }

    /** Removes the model and leaves the entity it belongs to alone. */
    public void removeModel() {
        underlyingEntity = null;
        remove();
    }

    void clockTick() {
        if (!tickedByOwner) tick();
        else if (!isRemoved && getLocation() != null) skeleton.watch();
    }

    public void tick() {
        //cehck if the entity exists, basically
        if (markForRemoval) {
            remove();
            return;
        }
        if (isRemoved || getLocation() == null) return;
        PacketBatch.together(() -> getSkeleton().tick());
        hitboxComponent.tick(tickCounter);
        animationComponent.tick();
        tickCounter++;
    }

    public void removeWithDeathAnimation() {
        isDying = true;
        // The death animation removes it when it is over
        if (!animationComponent.playDeathAnimation()) remove();
    }

    public void removeWithMinimizedAnimation() {
        if (animationComponent.isScalingDown()) return;
        isDying = true;
        animationComponent.removeWithMinimizedAnimation();
    }

    public void remove() {
        synchronized (this) {
            // The end of a death animation and the main thread can get here at once
            if (isRemoved) return;
            isRemoved = true;
        }

        // Clear callbacks when removing
        interactionComponent.clearCallbacks();
        skeleton.remove();
        loadedModeledEntities.remove(this);
        if (underlyingEntity != null &&
                (!(this instanceof PropEntity) ||
                        this instanceof PropEntity propEntity && !propEntity.isPersistent()))
                removeUnderlyingEntity();
    }

    /** A model can end on a thread of the clock, but entities belong to the main one. */
    private void removeUnderlyingEntity() {
        if (!underlyingEntity.isValid()) return;
        if (Bukkit.isPrimaryThread()) underlyingEntity.remove();
        else Bukkit.getScheduler().runTask(MetadataHandler.PLUGIN, underlyingEntity::remove);
    }

    /**
     * Returns the name tag locations. Useful if you want to add more text above or below them.
     *
     * @return
     */
    public List<Bone> getNametagBones() {
        return skeleton.getNametags();
    }

    public World getWorld() {
        // Read once, as the main thread can take the entity away in between
        Entity underlyingEntity = this.underlyingEntity;
        if (underlyingEntity == null && spawnLocation == null) return null;
        if (underlyingEntity != null) return underlyingEntity.getWorld();
        return spawnLocation.getWorld();
    }

    public Location getLocation() {
        Entity underlyingEntity = this.underlyingEntity;
        if (underlyingEntity != null) return underlyingEntity.getLocation();
        if (spawnLocation != null) return spawnLocation.clone();
        return null;
    }

    public boolean isChunkLoaded() {
        return getWorld().isChunkLoaded(getLocation().getBlockX() >> 4, getLocation().getBlockZ() >> 4);
    }

    public void showUnderlyingEntity(Player player) {
        if (underlyingEntity == null || !underlyingEntity.isValid()) return;
        player.showEntity(MetadataHandler.PLUGIN, underlyingEntity);
        underlyingEntity.setGlowing(true);
    }

    public void hideUnderlyingEntity(Player player) {
        if (underlyingEntity == null || !underlyingEntity.isValid()) return;
        player.hideEntity(MetadataHandler.PLUGIN, underlyingEntity);
        underlyingEntity.setGlowing(false);
    }

    /**
     * Teleports the entity represented by this {@code ModeledEntity} to the specified location.
     * Optionally teleports the underlying entity if one is associated with this {@code ModeledEntity}.
     * If another plugin has already teleported the underlying entity, do not teleport the underlying entity.
     * If another plugin did not manage the underlying entity, teleport it.
     * This primarily pushes teleport packets to clients.
     *
     * @param location the target {@link Location} to which the entity should be teleported
     * @param teleportUnderlyingEntity a boolean indicating whether the underlying entity, if present,
     *                                 should also be teleported to the specified location
     */
    public void teleport(Location location, boolean teleportUnderlyingEntity) {
        if (teleportUnderlyingEntity && underlyingEntity != null) {
            underlyingEntity.teleport(location);
        }
        skeleton.teleport();
    }


    //DamageableComponent
    /**
     * Inflicts damage on the entity based on the specified amount.
     * This method delegates the damage operation to the {@code damageableComponent}
     * associated with the current entity.
     *
     * @param amount the amount*/
    public void damage(double amount){
        damageableComponent.damage(amount);
    }

    /**
     * Inflicts damage on this entity by a specified amount and logs the source of the damage.
     * Delegates the damage application and handling to the associated damageable component.
     *
     * @param damager the entity causing the damage
     * @param amount the*/
    public void damage(Entity damager, double amount){
        damageableComponent.damage(damager, amount);
    }

    /**
     * Applies damage to this entity as inflicted by the specified damager.
     * Delegates the damage logic to the {@code damageableComponent} associated with this entity.
     */
    public void damage(Entity damager){
        damageableComponent.damage(damager);
    }

    /**
     * Applies damage to the current entity based on the attributes of the provided projectile.
     *
     * This method evaluates the projectile's properties, such as speed, damage, and any potential
     * enchantments, to*/
    public boolean damage(Projectile projectile){
        return damageableComponent.damage(projectile);
    }

    /**
     * Performs an attack on the specified living entity target.
     * This method delegates the attack logic to the `damageableComponent` associated with the current entity.
     * Use this method to simulate attacks against other living entities in the game.
     *
     * @param target the {@link LivingEntity} that the current entity is attacking
     */
    public void attack(LivingEntity target) {
        damageableComponent.attack(target);
    }

    /**
     * Attacks the specified target entity with a specified amount of damage.
     * This method delegates to the damageable component of the entity to apply the damage to the target.
     *
     * @param target The target entity to be attacked.
     * @param damage The amount of damage to deal to the target.
     */
    public void attack(LivingEntity target, double damage) {
        damageableComponent.attack(target, damage);
    }

    /**
     * Sets a callback to be invoked when the entity is left-clicked by a player.
     *
     * @param callback the {@link ModeledEntityLeftClickCallback} to execute when a left-click interaction occurs
     * @return the current {@code ModeledEntity} instance, allowing for method chaining
     */
    //InteractionComponent
    public ModeledEntity setLeftClickCallback(ModeledEntityLeftClickCallback callback) {
        interactionComponent.setLeftClickCallback(callback);
        return this;
    }

    /**
     * Sets a callback that is triggered when the entity is right-clicked by a player.
     *
     * @param callback the {@link ModeledEntityRightClickCallback} to execute when the entity is right-clicked
     * @return the current {@link ModeledEntity} instance, allowing for method chaining
     */
    public ModeledEntity setRightClickCallback(ModeledEntityRightClickCallback callback) {
        interactionComponent.setRightClickCallback(callback);
        return this;
    }

    /**
     * Sets the callback to be triggered when a player contacts the hitbox of this entity.
     * This allows for the execution of custom behavior when a hitbox interaction event occurs.
     *
     * @param callback the callback function to handle hitbox contact events. The callback should
     *                 implement {@link ModeledEntityHitboxContactCallback}, which provides the player
     *                 involved in the contact and the current entity.
     * @return the current instance of {@code ModeledEntity} for method chaining.
     */
    public ModeledEntity setHitboxContactCallback(ModeledEntityHitboxContactCallback callback) {
        interactionComponent.setHitboxContactCallback(callback);
        return this;
    }

    //AnimationComponent
    /**
     * Plays an animation as set by the string name.
     *
     * @param animationName  Name of the animation - case-sensitive
     * @param blendAnimation If the animation should blend. If set to false, the animation passed will stop other animations.
     *                       If set to true, the animation will be mixed with any currently ongoing animations
     * @return Whether the animation successfully started playing.
     */
    public boolean playAnimation(String animationName, boolean blendAnimation, boolean loop) {
        return animationComponent.playAnimation(animationName, blendAnimation, loop);
    }

    /**
     * Stops all currently running animations.
     *
     * This method invokes the stopCurrentAnimations operation
     * on the animationComponent, ensuring that any ongoing animations
     * tied to the current state are terminated immediately.
     *
     * It is typically used when there is a need to halt animations
     * due to state changes or to free up resources.
     */
    public void stopCurrentAnimations() {
        animationComponent.stopCurrentAnimations();
    }

    /**
     * Checks if the specified animation exists in the animation component.
     *
     * @param animationName the name of the animation to check
     * @return true if the animation exists, false otherwise
     */
    public boolean hasAnimation(String animationName) {
        return animationComponent.hasAnimation(animationName);
    }

    public boolean isDying() {
        return isDying;
    }

    public boolean isRemoved() {
        return isRemoved;
    }

    public String getEntityID() {
        return entityID;
    }

    public String getName() {
        return name;
    }

    public Skeleton getSkeleton() {
        return skeleton;
    }

    public SkeletonBlueprint getSkeletonBlueprint() {
        return skeletonBlueprint;
    }

    public Location getLastSeenLocation() {
        return lastSeenLocation.clone();
    }

    public double getScaleModifier() {
        return scaleModifier;
    }

    public void setScaleModifier(double scaleModifier) {
        this.scaleModifier = scaleModifier;
        //skeleton.getBoneTransforms().setScale(scaleModifier);
    }

    public boolean isScalingDown() {
        return animationComponent.isScalingDown();
    }

    public void setSpawnLocation(Location spawnLocation) {
        this.spawnLocation = spawnLocation;
        if (underlyingEntity != null) {
            underlyingEntity.teleport(spawnLocation);
        }
    }

    public void setNametagLocation(Location location) {
        for (TextDisplay nametag : nametags) {
            nametag.teleport(location);
        }
    }

    public List<TextDisplay> getNametags() {
        return nametags;
    }

    public AnimationComponent getAnimationComponent() {
        return animationComponent;
    }

    public InteractionComponent getInteractionComponent() {
        return interactionComponent;
    }

    public HitboxComponent getHitboxComponent() {
        return hitboxComponent;
    }

    public DamageableComponent getDamageableComponent() {
        return damageableComponent;
    }

    /**
     * @return a copy that belongs to the caller. Changing it does not load or unload a model.
     */
    public static HashSet<ModeledEntity> getLoadedModeledEntities() {
        return new HashSet<>(loadedModeledEntities);
    }

    /** Goes through all loaded models without a copy. Some may come or go meanwhile. */
    public static void forEachLoaded(Consumer<ModeledEntity> action) {
        loadedModeledEntities.forEach(action);
    }

    public Entity getUnderlyingEntity() {
        return underlyingEntity;
    }
}