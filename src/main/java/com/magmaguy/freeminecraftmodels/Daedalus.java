package com.magmaguy.freeminecraftmodels;

import com.magmaguy.freeminecraftmodels.config.DefaultConfig;
import com.magmaguy.freeminecraftmodels.config.ModelsFolder;
import com.magmaguy.freeminecraftmodels.config.OutputFolder;
import com.magmaguy.freeminecraftmodels.customentity.DynamicEntity;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntitiesClock;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntity;
import com.magmaguy.freeminecraftmodels.customentity.ModeledEntityEvents;
import com.magmaguy.freeminecraftmodels.customentity.PropEntity;
import com.magmaguy.freeminecraftmodels.customentity.VFXEntity;
import com.magmaguy.freeminecraftmodels.customentity.core.OBBHitDetection;
import com.magmaguy.freeminecraftmodels.customentity.core.Onlookers;
import com.magmaguy.freeminecraftmodels.customentity.core.components.InteractionComponent;
import com.magmaguy.freeminecraftmodels.dataconverter.FileModelConverter;
import com.magmaguy.freeminecraftmodels.listeners.EntityTeleportEvent;
import com.magmaguy.freeminecraftmodels.props.AnimatedProps;
import com.magmaguy.freeminecraftmodels.props.BlockProps;
import com.magmaguy.freeminecraftmodels.props.PropCommand;
import com.magmaguy.freeminecraftmodels.props.PropEditor;
import com.magmaguy.freeminecraftmodels.thirdparty.BedrockChecker;
import com.magmaguy.freeminecraftmodels.utils.DataMappings;
import de.erethon.bedrock.chat.MessageUtil;
import de.erethon.bedrock.plugin.EPlugin;
import de.erethon.bedrock.plugin.EPluginSettings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.Random;

public final class Daedalus extends EPlugin implements CommandExecutor {

    public static Daedalus plugin;

    public Daedalus() {
        settings = EPluginSettings.builder().build();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        plugin = this;
    }

    private final MountRenderer mounts = new MountRenderer();
    private final PropEditor propEditor = new PropEditor();

    @Override
    public void onEnable() {
        super.onEnable();
        MetadataHandler.PLUGIN = this;
        //Initialize plugin configuration files
        DefaultConfig.initializeConfig();
        OutputFolder.initializeConfig();
        ModelsFolder.initializeConfig();
        Bukkit.getPluginManager().registerEvents(mounts, this);
        Bukkit.getScheduler().runTaskTimer(this, mounts, 1, 1);
        BedrockChecker.update();
        Bukkit.getPluginManager().registerEvents(new BedrockChecker(), this);
        Bukkit.getPluginManager().registerEvents(new ModeledEntityEvents(), this);
        Bukkit.getPluginManager().registerEvents(new OBBHitDetection(), this);
        Bukkit.getPluginManager().registerEvents(new PropEntity.PropEntityEvents(), this);
        Bukkit.getPluginManager().registerEvents(new EntityTeleportEvent(), this);
        Bukkit.getPluginManager().registerEvents(new DynamicEntity.ModeledEntityEvents(), this);
        Bukkit.getPluginManager().registerEvents(new InteractionComponent.InteractionComponentEvents(), this);
        OutputFolder.zipResourcePack();

        Onlookers.update();
        Bukkit.getScheduler().runTaskTimer(this, Onlookers::update, 1, 1);
        ModeledEntitiesClock.start();
        PropEntity.onStartup();
        OBBHitDetection.startProjectileDetection();
        getCommand("daedalus").setExecutor(this);
        getCommand("prop").setExecutor(new PropCommand(propEditor));
        Bukkit.getPluginManager().registerEvents(propEditor, this);
        Bukkit.getScheduler().runTaskTimer(this, propEditor, 1, 1);
        Bukkit.getPluginManager().registerEvents(new AnimatedProps(), this);
        Bukkit.getPluginManager().registerEvents(new BlockProps(), this);
        // Generate Data Mappings, needs a Level to work with
        CraftWorld craftWorld = (CraftWorld) Bukkit.getWorlds().get(0);
        DataMappings.generateMappings(craftWorld.getHandle());
        AnimatedProps.restart();
    }

    /** Reads all models again and writes the resource pack. Players only see the changes once they have the new pack. */
    public void reloadModels() {
        OutputFolder.initializeConfig();
        FileModelConverter.shutdown();
        ModelsFolder.initializeConfig();
        OutputFolder.zipResourcePack();
        AnimatedProps.restart();
    }

    @Override
    public void onDisable() {
        // First, so that no other thread holds a model anymore. All plugins after this one and the worlds wait for us
        ModeledEntitiesClock.shutdown();
        mounts.shutdown();
        propEditor.shutdown();
        BlockProps.shutdown();
        FileModelConverter.shutdown();
        ModeledEntity.shutdown();
        OBBHitDetection.shutdown();
        Bukkit.getServer().getScheduler().cancelTasks(MetadataHandler.PLUGIN);
        HandlerList.unregisterAll(MetadataHandler.PLUGIN);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Player player = (Player) sender;
        if (args[0].equalsIgnoreCase("spawn")) {
            int amount = args.length > 2 ? Integer.parseInt(args[2]) : 1;
            Random rand = new Random();
            for (int i = 0; i < amount; i++) {
                Location spawnLocation = player.getTargetBlockExact(32).getLocation().add(0.5, 1, 0.5);
                spawnLocation.setPitch(0);
                spawnLocation.setYaw(player.getLocation().getYaw());
                if (amount > 1) {
                    spawnLocation.setX(spawnLocation.getX() + rand.nextDouble(-i, i + 1));
                    spawnLocation.setZ(spawnLocation.getZ() + rand.nextDouble(-i, i + 1));
                }
                String modelId = args.length > 1 ? args[1] : "default_model";
                String scaleInput = args.length > 3 ? args[3] : "1.0";
                String animationInput = args.length > 4 ? args[4] : null;
                double scale = Double.parseDouble(scaleInput);
                try {
                ModeledEntity modeledEntity = new ModeledEntity(modelId, spawnLocation);
                    modeledEntity.spawn();
                    modeledEntity.setScaleModifier(scale);
                    if (animationInput != null) {
                        if (modeledEntity.hasAnimation(animationInput)) {
                            modeledEntity.playAnimation(animationInput, false, false);
                            Daedalus.log("Playing animation " + animationInput + " on model " + modelId);
                        } else {
                            MessageUtil.sendMessage(player, "Model " + modelId + " has no animation named " + animationInput);
                        }
                    }
                } catch (Exception e) {
                    MessageUtil.sendMessage(player, "Error spawning model: " + e.getMessage());
                    e.printStackTrace();
                    return true;
                }
            }
            MessageUtil.sendMessage(player, "You have spawned a new model.");
            return true;
        }
        if (args[0].equalsIgnoreCase("spawnprop")) {
            Location spawnLocation = player.getTargetBlockExact(32).getLocation().add(0.5, 1, 0.5);
            spawnLocation.setPitch(0);
            spawnLocation.setYaw(player.getLocation().getYaw());
            String modelId = args.length > 1 ? args[1] : "default_model";
            try {
                PropEntity propEntity = PropEntity.spawnPropEntity(modelId, spawnLocation);
                propEntity.spawn();
                MessageUtil.sendMessage(player, "You have spawned a prop entity.");
            } catch (Exception e) {
                MessageUtil.sendMessage(player, "Error spawning prop: " + e.getMessage());
                e.printStackTrace();
                return true;
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("mountskill")) {
            String modelId = args.length > 1 ? args[1] : "default_model";
            String animationInput = args.length > 2 ? args[2] : null;
            LivingEntity mountTarget = (LivingEntity) player.getTargetEntity(32);
            if (mountTarget == null) {
                mountTarget = player;
            }
            try {
                VFXEntity VFXEntity = com.magmaguy.freeminecraftmodels.customentity.VFXEntity.createMounted(modelId, mountTarget);

                if (VFXEntity == null) {
                    MessageUtil.sendMessage(player, "Failed to spawn skill entity - model not found.");
                    return true;
                }

                MessageUtil.sendMessage(player, "You have mounted skill entity '" + modelId + "' on yourself.");

                // Play animation if specified
                if (animationInput != null) {
                    if (VFXEntity.hasAnimation(animationInput)) {
                        VFXEntity.playAnimation(animationInput, false, true);
                        Daedalus.log("Playing animation " + animationInput + " on mounted skill entity " + modelId);
                    } else {
                        MessageUtil.sendMessage(player, "Model " + modelId + " has no animation named " + animationInput);
                    }
                }
            } catch (Exception e) {
                MessageUtil.sendMessage(player, "Error mounting skill entity: " + e.getMessage());
                e.printStackTrace();
                return true;
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            MessageUtil.sendMessage(player, "Daedalus status");
            MessageUtil.sendMessage(player, " ");
            MessageUtil.sendMessage(player, "Loaded Models: " + FileModelConverter.getConvertedFileModels().size());
            MessageUtil.sendMessage(player, "Active Models: " + ModeledEntity.getLoadedModeledEntities().size());
            MessageUtil.sendMessage(player, "Tick threads: " + ModeledEntitiesClock.THREAD_COUNT);
            MessageUtil.sendMessage(player, "Pending models: " + ModeledEntitiesClock.ticker.getPendingCount());
            MessageUtil.sendMessage(player, "Average models per thread: " + ModeledEntitiesClock.ticker.getAveragePartitionSize());
            return true;
        }
        if (args[0].equalsIgnoreCase("list")) {
            MessageUtil.sendMessage(player, "Daedalus loaded models:");
            if (FileModelConverter.getConvertedFileModels().isEmpty()) {
                MessageUtil.sendMessage(player, "No models loaded.");
            }
            for (String modelId : FileModelConverter.getConvertedFileModels().keySet()) {
                FileModelConverter fileModelConverter = FileModelConverter.getConvertedFileModels().get(modelId);
                if (fileModelConverter != null) {
                    MessageUtil.sendMessage(player, " - " + modelId + " (" + fileModelConverter.getModelName() + ")");
                } else {
                    MessageUtil.sendMessage(player, " - " + modelId + " (unknown file)");
                }
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            DefaultConfig.initializeConfig();
            reloadModels();
            MessageUtil.sendMessage(player, "Configuration files reloaded.");
            return true;
        }
        return false;
    }

    public static  Daedalus getPlugin() {
        return plugin;
    }

    public static void log(String message) {
        plugin.getLogger().info(message);
    }

}
