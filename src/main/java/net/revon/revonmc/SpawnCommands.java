package net.revon.revonmc;

import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SpawnCommands implements CommandExecutor, TabCompleter, Listener {

    private final RevonMC plugin;
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();

    public SpawnCommands(RevonMC plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "players-only");
            return true;
        }
        if (command.getName().equalsIgnoreCase("setspwan")) {
            if (!player.hasPermission("revon.spawn.set")) {
                plugin.send(player, "no-permission");
                return true;
            }
            handleSet(player);
        } else {
            if (!player.hasPermission("revon.spawn.use")) {
                plugin.send(player, "no-permission");
                return true;
            }
            handleSpawn(player);
        }
        return true;
    }

    private void handleSet(Player player) {
        Location loc = player.getLocation();
        if (!isSafe(loc)) {
            plugin.send(player, "spawn-unsafe");
            return;
        }
        plugin.data().setSpawn(loc);
        plugin.send(player, "spawn-set");
    }

    private void handleSpawn(Player player) {
        UUID uuid = player.getUniqueId();
        if (tasks.containsKey(uuid)) {
            plugin.send(player, "spawn-busy");
            return;
        }
        Location dest = plugin.data().getSpawn();
        if (dest == null) {
            plugin.send(player, "spawn-missing");
            return;
        }
        if (!isSafe(dest)) {
            plugin.send(player, "spawn-unsafe");
            return;
        }

        FileConfiguration cfg = plugin.cfg("spawn");
        final int delay = Math.max(1, cfg.getInt("delay-seconds", 5));
        final String soundName = cfg.getString("sound.name", "entity.experience_orb.pickup");
        final float volume = (float) cfg.getDouble("sound.volume", 0.6);
        final float basePitch = (float) cfg.getDouble("sound.base-pitch", 0.6);
        final float pitchStep = (float) cfg.getDouble("sound.pitch-step", 0.3);

        BukkitRunnable runnable = new BukkitRunnable() {
            int remaining = delay;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    stop(uuid);
                    return;
                }
                if (remaining <= 0) {
                    stop(uuid);
                    teleport(player);
                    return;
                }
                plugin.send(player, "spawn-countdown", "{seconds}", String.valueOf(remaining));
                float pitch = Math.min(2.0f, Math.max(0.5f, basePitch + pitchStep * (delay - remaining)));
                Sound sound = Text.sound(soundName, volume, pitch);
                if (sound != null) {
                    player.playSound(sound);
                }
                remaining--;
            }
        };
        tasks.put(uuid, runnable.runTaskTimer(plugin, 0L, 20L));
    }

    private void teleport(Player player) {
        Location dest = plugin.data().getSpawn();
        if (dest == null) {
            plugin.send(player, "spawn-missing");
            return;
        }
        if (!isSafe(dest)) {
            plugin.send(player, "spawn-unsafe");
            return;
        }
        player.teleportAsync(dest, PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(success -> {
            if (Boolean.TRUE.equals(success)) {
                plugin.send(player, "spawn-done");
            } else {
                plugin.send(player, "spawn-failed");
            }
        });
    }

    /** The location must be inside the world height and have a block somewhere below it (not the void). */
    static boolean isSafe(Location loc) {
        World world = loc.getWorld();
        if (world == null || Bukkit.getWorld(world.getUID()) == null) {
            return false;
        }
        double y = loc.getY();
        int min = world.getMinHeight();
        if (y < min || y >= world.getMaxHeight()) {
            return false;
        }
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        for (int by = loc.getBlockY(); by >= min; by--) {
            if (!world.getBlockAt(x, by, z).getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    private void stop(UUID uuid) {
        BukkitTask task = tasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    public void cancelAll() {
        for (BukkitTask task : tasks.values()) {
            task.cancel();
        }
        tasks.clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer().getUniqueId());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
