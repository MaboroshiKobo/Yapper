package org.maboroshi.yapper.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.maboroshi.yapper.Yapper;
import org.maboroshi.yapper.config.MessageConfig;

public class AdminCommand {
    private final Yapper plugin;

    public AdminCommand(Yapper plugin) {
        this.plugin = plugin;
    }

    public void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.executes(ctx -> {
                    if (!ctx.getSource().getSender().hasPermission("yapper.command")) {
                        return Command.SINGLE_SUCCESS;
                    }
                    onAbout(ctx.getSource());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("about")
                        .requires(src -> src.getSender().hasPermission("yapper.command"))
                        .executes(ctx -> {
                            onAbout(ctx.getSource());
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("version")
                        .requires(src -> src.getSender().hasPermission("yapper.command"))
                        .executes(ctx -> {
                            onAbout(ctx.getSource());
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("reload")
                        .requires(src -> src.getSender().hasPermission("yapper.command.reload"))
                        .executes(ctx -> {
                            onReload(ctx.getSource());
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    public void onAbout(CommandSourceStack source) {
        CommandSender commandSender = source.getSender();
        MessageConfig messageConfig = plugin.getConfigManager().getMessageConfig();

        String version = plugin.getPluginMeta().getVersion();
        String authors = String.join(", ", plugin.getPluginMeta().getAuthors());

        commandSender.sendRichMessage(
                messageConfig.commands.about,
                Placeholder.parsed("prefix", messageConfig.prefix),
                Placeholder.parsed("version", version),
                Placeholder.parsed("authors", authors));
    }

    public void onReload(CommandSourceStack source) {
        CommandSender commandSender = source.getSender();
        MessageConfig messageConfig = plugin.getConfigManager().getMessageConfig();

        if (plugin.reload()) {
            commandSender.sendRichMessage(
                    messageConfig.commands.reloadSuccess, Placeholder.parsed("prefix", messageConfig.prefix));
        } else {
            commandSender.sendRichMessage(
                    messageConfig.commands.reloadFail,
                    Placeholder.parsed("prefix", messageConfig.prefix),
                    Placeholder.parsed("error", "Check console for structural validation errors."));
        }
    }
}