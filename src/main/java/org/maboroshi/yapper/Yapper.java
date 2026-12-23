package org.maboroshi.yapper;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import github.scarsz.discordsrv.DiscordSRV;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.maboroshi.yapper.command.AdminCommand;
import org.maboroshi.yapper.command.ChannelCommand;
import org.maboroshi.yapper.command.PrivateMessageCommand;
import org.maboroshi.yapper.config.ConfigManager;
import org.maboroshi.yapper.hook.DiscordSRVHook;
import org.maboroshi.yapper.listener.ChatListener;
import org.maboroshi.yapper.listener.InventoryListener;
import org.maboroshi.yapper.manager.ChatLogger;
import org.maboroshi.yapper.manager.PrivateMessageManager;
import org.maboroshi.yapper.manager.SessionManager;
import org.maboroshi.yapper.util.FormatUtils;
import org.maboroshi.yapper.util.Keys;
import org.maboroshi.yapper.util.Log;

public final class Yapper extends JavaPlugin {
    private static Yapper plugin;

    private ConfigManager configManager;
    private FormatUtils formatUtils;
    private SessionManager sessionManager;
    private PrivateMessageManager privateMessageManager;
    private ChatLogger chatLogger;
    private ChatListener chatListener;

    @Override
    public void onEnable() {
        plugin = this;
        Keys.init(this);
        this.configManager = new ConfigManager(getDataFolder());
        this.formatUtils = new FormatUtils();
        this.sessionManager = new SessionManager();
        this.privateMessageManager = new PrivateMessageManager(this);
        this.chatLogger = new ChatLogger(this);

        Log.init(
                getComponentLogger(),
                () -> configManager != null
                        && configManager.getMainConfig() != null
                        && configManager.getMainConfig().debug);

        configManager.loadConfig();
        configManager.loadMessages();

        this.chatListener = new ChatListener(this);
        getServer().getPluginManager().registerEvents(chatListener, this);
        getServer().getPluginManager().registerEvents(new InventoryListener(), this);

        AdminCommand adminCommand = new AdminCommand(this);
        ChannelCommand channelCommand = new ChannelCommand(this);
        PrivateMessageCommand privateMessageCommand = new PrivateMessageCommand(this);

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("yapper");
            adminCommand.attachTo(root);
            channelCommand.attachTo(root);
            privateMessageCommand.attachTo(root);

            event.registrar().register(root.build(), "Yapper main command");
        });

        if (Bukkit.getPluginManager().isPluginEnabled("DiscordSRV")) {
            DiscordSRV.api.subscribe(new DiscordSRVHook(this));
        }

        @SuppressWarnings("unused")
        Metrics metrics = new Metrics(this, 32126);

        Log.info("Yapper has been enabled!");
    }

    public boolean reload() {
        configManager.loadConfig();
        configManager.loadMessages();
        for (Player player : Bukkit.getOnlinePlayers()) {
            sessionManager.loadSession(player);
            player.updateCommands();
        }
        return true;
    }

    @Override
    public void onDisable() {
        if (this.chatLogger != null) {
            this.chatLogger.shutdown();
        }
        Log.info("Yapper has been disabled!");
        plugin = null;
    }

    public static Yapper getPlugin() {
        return plugin;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public FormatUtils getFormatUtils() {
        return formatUtils;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public PrivateMessageManager getPrivateMessageManager() {
        return privateMessageManager;
    }

    public ChatLogger getChatLogger() {
        return chatLogger;
    }

    public ChatListener getChatListener() {
        return chatListener;
    }
}