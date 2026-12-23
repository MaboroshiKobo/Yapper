package org.maboroshi.yapper.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.maboroshi.yapper.Yapper;
import org.maboroshi.yapper.config.MessageConfig;

public class PrivateMessageCommand {
    private final Yapper plugin;

    public PrivateMessageCommand(Yapper plugin) {
        this.plugin = plugin;
    }

    public void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("whisper")
                        .requires(src -> src.getSender().hasPermission("yapper.command.whisper"))
                        .then(Commands.argument("recipient", StringArgumentType.word())
                                .suggests(this::suggestPlayers)
                                .then(Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            onWhisper(
                                                    ctx.getSource(),
                                                    StringArgumentType.getString(ctx, "recipient"),
                                                    StringArgumentType.getString(ctx, "message"));
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                .then(Commands.literal("reply")
                        .requires(src -> src.getSender().hasPermission("yapper.command.reply"))
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    onReply(ctx.getSource(), StringArgumentType.getString(ctx, "message"));
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    private CompletableFuture<Suggestions> suggestPlayers(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        CommandSender sender = context.getSource().getSender();
        String remaining = builder.getRemainingLowerCase();

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (sender instanceof Player player && !player.canSee(onlinePlayer)) {
                continue;
            }
            if (onlinePlayer.getName().toLowerCase().startsWith(remaining)) {
                builder.suggest(onlinePlayer.getName());
            }
        }
        return builder.buildFuture();
    }

    public void onWhisper(CommandSourceStack source, String recipientName, String rawMessage) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(msgConfig.commands.playerOnly, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        Player recipient = Bukkit.getPlayer(recipientName);
        if (recipient == null || !recipient.isOnline() || !player.canSee(recipient)) {
            sender.sendRichMessage(
                    msgConfig.privateMessages.playerNotFound, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        plugin.getPrivateMessageManager().sendPrivateMessage(player, recipient, rawMessage);
    }

    public void onReply(CommandSourceStack source, String rawMessage) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(msgConfig.commands.playerOnly, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        plugin.getPrivateMessageManager().reply(player, rawMessage);
    }
}