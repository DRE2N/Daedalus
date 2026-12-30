package com.magmaguy.freeminecraftmodels.config;

import com.magmaguy.freeminecraftmodels.Daedalus;
import com.magmaguy.freeminecraftmodels.MetadataHandler;
import org.bukkit.configuration.file.FileConfiguration;

public class DefaultConfig {

    public static int maxModelViewDistance = 96;
    public static int calmUpdateInterval = 1;
    public static int distantUpdateInterval = 1;
    public static int distantUpdateDistance = 32;
    public static int maxInteractionAndAttackDistanceForLivingEntities = 64;
    public static int maxInteractionAndAttackDistanceForProps = 64;
    public static boolean sendCustomModelsToBedrockClients = false;
    public static String additionalOutputDirectory = "";

    public static void initializeConfig() {
        MetadataHandler.PLUGIN.saveDefaultConfig();
        FileConfiguration config = MetadataHandler.PLUGIN.getConfig();

        maxModelViewDistance = config.getInt("maxModelViewDistance", 96);
        calmUpdateInterval = Math.clamp(config.getInt("calmUpdateInterval", 1), 1, 10);
        distantUpdateInterval = Math.clamp(config.getInt("distantUpdateInterval", 1), 1, 10);
        distantUpdateDistance = config.getInt("distantUpdateDistance", 32);
        maxInteractionAndAttackDistanceForLivingEntities = config.getInt("maxInteractionAndAttackDistanceForLivingEntities", 64);
        maxInteractionAndAttackDistanceForProps = config.getInt("maxInteractionAndAttackDistanceForProps", 64);
        sendCustomModelsToBedrockClients = config.getBoolean("sendCustomModelsToBedrockClients", false);
        additionalOutputDirectory = config.getString("additionalOutputDirectory", "");

        Daedalus.log("Configuration loaded successfully.");
        if (!additionalOutputDirectory.isEmpty()) {
            Daedalus.log("Additional output directory: " + additionalOutputDirectory);
        }
    }
}
