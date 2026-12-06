package net.revon.revonmc;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RevonMC extends JavaPlugin {

    /** Per-feature settings files (plugins/RevonMC/<name>.yml). */
    private static final List<String> FILES = List.of(
            "ta", "spawn", "antispam", "antiop", "anticmd", "discord", "webhook", "joinquit", "custom-commands");

    private final Map<String, ConfigFile> files = new LinkedHashMap<>();
    private DataManager data;
    private AntiSpamListener antiSpam;
    private SpawnCommands spawn;
    private AntiOpManager antiOp;
    private AntiCmdManager antiCmd;
    private WebhookSender webhook;
    private CustomCommandManager customCommands;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true); // add settings introduced by a new version
        saveConfig();
        getConfig().options().copyDefaults(false);
        for (String name : FILES) {
            // custom-commands.yml is user content: never re-add the example commands
            files.put(name, new ConfigFile(this, name + ".yml", !name.equals("custom-commands")));
        }
        this.data = new DataManager(this);
        this.webhook = new WebhookSender(this);
        this.antiSpam = new AntiSpamListener(this);
        this.spawn = new SpawnCommands(this);
        this.antiOp = new AntiOpManager(this);
        this.antiCmd = new AntiCmdManager(this);
        VanishManager vanish = new VanishManager(this);
        HomeCommands homes = new HomeCommands(this);
        UtilityCommands utility = new UtilityCommands(this);

        register("ta", new TitleCommand(this));
        register("offpl", new PluginToggleCommand(this, true));
        register("onpl", new PluginToggleCommand(this, false));
        register("setspwan", spawn);
        register("spwan", spawn);
        register("antispam", new AntiSpamCommand(this));
        register("revon", new RevonCommand(this));
        register("vanish", vanish);
        register("antiop", antiOp);
        register("anticmd", antiCmd);
        register("discord", new DiscordCommand(this));

        for (String name : List.of("fly", "heal", "feed", "gm", "clearchat", "broadcast", "ping", "rules", "tpall")) {
            register(name, utility);
        }
        for (String name : List.of("sethome", "home", "delhome", "homes")) {
            register(name, homes);
        }

        getServer().getPluginManager().registerEvents(new PluginsListener(this), this);
        getServer().getPluginManager().registerEvents(antiSpam, this);
        getServer().getPluginManager().registerEvents(spawn, this);
        getServer().getPluginManager().registerEvents(vanish, this);
        getServer().getPluginManager().registerEvents(antiOp, this);
        getServer().getPluginManager().registerEvents(antiCmd, this);
        getServer().getPluginManager().registerEvents(new JoinQuitListener(this, vanish), this);
        getServer().getPluginManager().registerEvents(new CommandLogListener(this), this);

        this.customCommands = new CustomCommandManager(this);
        customCommands.load();

        getLogger().info("RevonMC enabled.");
    }

    @Override
    public void onDisable() {
        if (spawn != null) {
            spawn.cancelAll();
        }
        if (customCommands != null) {
            customCommands.unload();
        }
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }

    public DataManager data() {
        return data;
    }

    public AntiOpManager antiOp() {
        return antiOp;
    }

    public WebhookSender webhook() {
        return webhook;
    }

    public ConfigFile file(String name) {
        return files.get(name);
    }

    /** Settings of a feature file ("ta", "spawn", "antiop", "webhook" ...), or config.yml for anything else. */
    public FileConfiguration cfg(String name) {
        ConfigFile file = files.get(name);
        return file != null ? file.get() : getConfig();
    }

    public void reloadAll() {
        reloadConfig();
        for (ConfigFile file : files.values()) {
            file.reload();
        }
        data.load();
        antiSpam.reload();
        antiOp.reload();
        antiCmd.reload();
        customCommands.load();
    }

    /** Runs the kick command from the console on the next tick. */
    public void dispatchKick(String player, String template, String reason) {
        String command = template.replace("{player}", player).replace("%name%", player).replace("{reason}", reason);
        getServer().getScheduler().runTask(this,
                () -> getServer().dispatchCommand(getServer().getConsoleSender(), command));
    }

    /** Raw message text from "messages.<path>" (config.yml first, then the feature files). */
    public String raw(String path, String... replacements) {
        String text = getConfig().getString("messages." + path);
        if (text == null) {
            for (ConfigFile file : files.values()) {
                text = file.get().getString("messages." + path);
                if (text != null) {
                    break;
                }
            }
        }
        if (text == null) {
            text = "";
        }
        ConfigurationSection prefixes = getConfig().getConfigurationSection("prefixes");
        if (prefixes != null) {
            for (String key : prefixes.getKeys(false)) {
                text = text.replace("{p_" + key + "}", prefixes.getString(key, ""));
            }
        }
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return text;
    }

    public Component msg(String path, String... replacements) {
        return Text.color(raw(path, replacements));
    }

    public void send(CommandSender to, String path, String... replacements) {
        String text = raw(path, replacements);
        if (text.isEmpty()) {
            return;
        }
        to.sendMessage(Text.color(text));
    }
}
