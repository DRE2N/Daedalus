package com.magmaguy.freeminecraftmodels.customentity.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where all players are. The main thread writes it down once per tick, so that the threads of the clock neither go through
 * the player lists of worlds while they change nor ask for the same positions for every model.
 */
public final class Onlookers {

    private static volatile Map<World, List<Onlooker>> byWorld = Map.of();
    private static volatile Map<UUID, Player> byId = Map.of();

    record Onlooker(Player player, UUID id, double x, double y, double z, double eyeY) {

        double distanceSquared(Location location) {
            double x = this.x - location.getX(), y = this.y - location.getY(), z = this.z - location.getZ();
            return x * x + y * y + z * z;
        }
    }

    private Onlookers() {
    }

    /** Only on the main thread. */
    public static void update() {
        Map<World, List<Onlooker>> next = new HashMap<>();
        Map<UUID, Player> players = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location location = player.getLocation();
            next.computeIfAbsent(location.getWorld(), ignored -> new ArrayList<>())
                    .add(new Onlooker(player, player.getUniqueId(), location.getX(), location.getY(), location.getZ(), location.getY() + player.getEyeHeight()));
            players.put(player.getUniqueId(), player);
        }
        byWorld = next;
        byId = players;
    }

    /** Who was online at the last tick, or null. The server's own list of players is not made for other threads. */
    static Player player(UUID id) {
        return byId.get(id);
    }

    static List<Onlooker> in(World world) {
        return byWorld.getOrDefault(world, List.of());
    }
}
