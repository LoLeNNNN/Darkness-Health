package org.src;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DarknessHealth extends JavaPlugin {
    private final Set<UUID> damagedPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Integer> lastLight = new ConcurrentHashMap<>();
    private BukkitTask task;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        task = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    checkPlayerInDarkness(player);
                }
            }
        }.runTaskTimer(this, 0L, 10L);
        getServer().getLogger().info("[DarknessHealth] Enabled DarknessHealth");
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.cancel();
        }
        getServer().getLogger().info("[DarknessHealth] Disabled DarknessHealth");
    }

    private boolean isWorldEnabled(String worldName) {
        if (getConfig().isList("config.enabled_worlds")) {
            for (Object o : getConfig().getList("config.enabled_worlds")) {
                if (worldName.equalsIgnoreCase(String.valueOf(o))) {
                    return true;
                }
            }
            return false;
        }
        boolean overworld = "world".equals(worldName) && getConfig().getBoolean("config.EnabledWorlds.OVERWORLD", false);
        boolean nether = "world_nether".equals(worldName) && getConfig().getBoolean("config.EnabledWorlds.WORLD_NETHER", false);
        boolean end = "world_the_end".equals(worldName) && getConfig().getBoolean("config.EnabledWorlds.WORLD_THE_END", false);
        return overworld || nether || end;
    }

    private void checkPlayerInDarkness(Player player) {
        UUID playerID = player.getUniqueId();
        if (!getConfig().getBoolean("config.enabled", true)) {
            if (damagedPlayers.contains(playerID)) {
                damagedPlayers.remove(playerID);
                player.setHealthScale(20);
            }
            return;
        }

        if (!(player.getGameMode() == GameMode.ADVENTURE || player.getGameMode() == GameMode.SURVIVAL)) {
            return;
        }

        Location loc = player.getLocation().clone().subtract(0, 1, 0);
        Block b = loc.getBlock();
        if (!isWorldEnabled(b.getWorld().getName())) {
            if (damagedPlayers.contains(playerID)) {
                damagedPlayers.remove(playerID);
                lastLight.remove(playerID);
                player.setHealthScale(20);
            }
            return;
        }

        int light = b.getLightLevel();
        Integer prev = lastLight.getOrDefault(playerID, -1);
        if (light >= 10) {
            damagedPlayers.remove(playerID);
            lastLight.put(playerID, light);
            player.setHealthScale(20);
            return;
        }

        if (light > 0) {
            damagedPlayers.add(playerID);
            int scale = Math.max(1, Math.min(20, light * 2));
            player.setHealthScale(scale);
            if (prev != -1 && light < prev) {
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
            }
            lastLight.put(playerID, light);
            return;
        }

        damagedPlayers.add(playerID);
        lastLight.put(playerID, 0);
        if (getConfig().getBoolean("config.deathindarkness", false)) {
            player.damage(50);
        } else {
            player.setHealthScale(2);
        }
    }
}
