package com.magmaguy.freeminecraftmodels.thirdparty;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;

import java.util.function.Predicate;

/**
 * Knows without asking the plugin manager whether there are players on Bedrock. The plugin manager is locked while it disables
 * a plugin, and that plugin may be waiting for a model that a thread of the clock is just showing to somebody.
 */
public class BedrockChecker implements Listener {

    private static volatile Predicate<Player> check = player -> false;

    public static boolean isBedrock(Player player) {
        return check.test(player);
    }

    /** Only on the main thread, once the server has started and whenever a plugin comes or goes. */
    public static void update() {
        update(null);
    }

    private static void update(Plugin leaving) {
        if (isThere("floodgate", leaving)) check = player -> Floodgate.isBedrock(player);
        else if (isThere("Geyser-Spigot", leaving)) check = player -> Geyser.isBedrock(player);
        else check = player -> false;
    }

    private static boolean isThere(String name, Plugin leaving) {
        return (leaving == null || !leaving.getName().equals(name)) && Bukkit.getPluginManager().isPluginEnabled(name);
    }

    @EventHandler
    public void onEnable(PluginEnableEvent event) {
        update();
    }

    /** Called while the plugin still works. */
    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        update(event.getPlugin());
    }
}
