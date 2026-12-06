package net.revon.revonmc;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** AntiCmd: anyone who is not whitelisted and types a protected command is kicked. Commands live in anticmd.yml. */
public final class AntiCmdManager extends ProtectionBase {

    private final Set<String> commands = new HashSet<>();

    public AntiCmdManager(RevonMC plugin) {
        super(plugin, "anticmd");
        reload();
    }

    /** "//cut" -> "/cut", "/kill" -> "kill" (the label as it appears after the first slash). */
    private static String norm(String input) {
        String text = input.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("/")) {
            text = text.substring(1);
        }
        return text;
    }

    @Override
    protected void onReload(FileConfiguration c) {
        commands.clear();
        for (String raw : c.getStringList("commands")) {
            String normalized = norm(raw);
            if (!normalized.isEmpty()) {
                commands.add(normalized);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!enabled || commands.isEmpty()) {
            return;
        }
        String message = event.getMessage();
        if (message.length() < 2) {
            return;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        int end = lower.indexOf(' ');
        String label = end == -1 ? lower.substring(1) : lower.substring(1, end);
        int colon = label.indexOf(':');
        if (colon >= 0) {
            label = label.substring(colon + 1);
        }
        if (!commands.contains(label)) {
            return;
        }
        Player player = event.getPlayer();
        if (isWhitelisted(player)) {
            return;
        }
        event.setCancelled(true);
        String shown = "/" + label;
        String reason = plugin.cfg(key).getString("reason", "AntiCmd: {command}").replace("{command}", shown);
        punish(player, reason, shown);
    }

    @Override
    protected boolean extra(CommandSender sender, String[] args) {
        String sub = args[0].toLowerCase(Locale.ROOT);
        List<String> list = new ArrayList<>(plugin.cfg(key).getStringList("commands"));

        if (sub.equals("list")) {
            String joined = list.isEmpty() ? Text.smallCaps("none") : String.join(", ", list);
            plugin.send(sender, "anticmd-cmd-list", "{commands}", joined);
            return true;
        }
        if (!sub.equals("add") && !sub.equals("remove")) {
            return false;
        }
        if (args.length < 2) {
            return false;
        }
        String normalized = norm(args[1]);
        if (normalized.isEmpty()) {
            plugin.send(sender, "anticmd-cmd-invalid");
            return true;
        }
        String stored = (args[1].startsWith("/") ? args[1] : "/" + args[1]).toLowerCase(Locale.ROOT);

        if (sub.equals("add")) {
            if (commands.contains(normalized)) {
                plugin.send(sender, "anticmd-cmd-exists", "{command}", stored);
                return true;
            }
            list.add(stored);
            commands.add(normalized);
        } else {
            if (!commands.contains(normalized)) {
                plugin.send(sender, "anticmd-cmd-missing", "{command}", stored);
                return true;
            }
            list.removeIf(entry -> norm(entry).equals(normalized));
            commands.remove(normalized);
        }
        plugin.cfg(key).set("commands", list);
        plugin.file(key).save();
        plugin.send(sender, sub.equals("add") ? "anticmd-cmd-added" : "anticmd-cmd-removed", "{command}", stored);
        return true;
    }

    @Override
    protected List<String> topLevel() {
        return List.of("on", "off", "status", "whitelist", "add", "remove", "list");
    }

    @Override
    protected void extraTab(String[] args, List<String> options) {
        if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            options.addAll(plugin.cfg(key).getStringList("commands"));
        }
    }
}
