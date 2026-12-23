package org.maboroshi.yapper.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.maboroshi.yapper.Yapper;
import org.maboroshi.yapper.config.ChannelTemplate;
import org.maboroshi.yapper.config.MessageConfig;

public class ChannelCommand {
    private final Yapper plugin;

    public ChannelCommand(Yapper plugin) {
        this.plugin = plugin;
    }

    public void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("channels")
                        .requires(src -> src.getSender().hasPermission("yapper.command.channel.list"))
                        .executes(ctx -> {
                            onChannelList(ctx.getSource());
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("channel")
                        .then(Commands.literal("list")
                                .requires(src -> src.getSender().hasPermission("yapper.command.channel.list"))
                                .executes(ctx -> {
                                    onChannelList(ctx.getSource());
                                    return Command.SINGLE_SUCCESS;
                                }))
                        .then(Commands.literal("hide")
                                .requires(src -> src.getSender().hasPermission("yapper.command.channel.hide"))
                                .then(Commands.argument("channelId", StringArgumentType.word())
                                        .suggests(this::suggestChannels)
                                        .executes(ctx -> {
                                            onChannelHide(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "channelId"));
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.literal("show")
                                .requires(src -> src.getSender().hasPermission("yapper.command.channel.show"))
                                .then(Commands.argument("channelId", StringArgumentType.word())
                                        .suggests(this::suggestChannels)
                                        .executes(ctx -> {
                                            onChannelShow(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "channelId"));
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.literal("info")
                                .requires(src -> src.getSender().hasPermission("yapper.command.channel.info"))
                                .executes(ctx -> {
                                    onChannelInfo(ctx.getSource(), null);
                                    return Command.SINGLE_SUCCESS;
                                })
                                .then(Commands.argument("channelId", StringArgumentType.word())
                                        .suggests(this::suggestChannels)
                                        .executes(ctx -> {
                                            onChannelInfo(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "channelId"));
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.argument("channelId", StringArgumentType.word())
                                .requires(src -> src.getSender().hasPermission("yapper.command.channel.use"))
                                .suggests(this::suggestChannels)
                                .executes(ctx -> {
                                    onChannelAction(
                                            ctx.getSource(), StringArgumentType.getString(ctx, "channelId"), null);
                                    return Command.SINGLE_SUCCESS;
                                })
                                .then(Commands.argument("message", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            onChannelAction(
                                                    ctx.getSource(),
                                                    StringArgumentType.getString(ctx, "channelId"),
                                                    StringArgumentType.getString(ctx, "message"));
                                            return Command.SINGLE_SUCCESS;
                                        }))));
    }

    private CompletableFuture<Suggestions> suggestChannels(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        CommandSender sender = context.getSource().getSender();
        String remaining = builder.getRemainingLowerCase();

        for (String channelId : plugin.getConfigManager().getChannels().keySet()) {
            if (channelId.toLowerCase().startsWith(remaining)
                    && sender.hasPermission("yapper.channel." + channelId + ".view")) {
                builder.suggest(channelId);
            }
        }

        return builder.buildFuture();
    }

    public void onChannelList(CommandSourceStack source) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        sender.sendRichMessage(msgConfig.channels.listHeader, Placeholder.parsed("prefix", msgConfig.prefix));

        Map<String, ChannelTemplate> channels = plugin.getConfigManager().getChannels();
        for (Map.Entry<String, ChannelTemplate> entry : channels.entrySet()) {
            String channelId = entry.getKey();
            ChannelTemplate template = entry.getValue();

            if (sender.hasPermission("yapper.channel." + channelId + ".view")) {
                sender.sendRichMessage(
                        msgConfig.channels.listItem,
                        Placeholder.parsed("prefix", msgConfig.prefix),
                        Placeholder.parsed("channel", template.name),
                        Placeholder.parsed("channel_id", channelId));
            }
        }
    }

    public void onChannelHide(CommandSourceStack source, String channelId) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(msgConfig.commands.playerOnly, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        ChannelTemplate channel = plugin.getConfigManager().getChannel(channelId);

        if (channel == null) {
            sender.sendRichMessage(
                    msgConfig.channels.notFound,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (!player.hasPermission("yapper.channel." + channelId + ".view")) {
            player.sendRichMessage(
                    msgConfig.channels.noPermissionView,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel", channel.name),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (!plugin.getSessionManager().isChannelHidden(player.getUniqueId(), channelId)) {
            plugin.getSessionManager().toggleChannelHide(player, channelId);
        }

        player.sendRichMessage(
                msgConfig.channels.hideSuccess,
                Placeholder.parsed("prefix", msgConfig.prefix),
                Placeholder.parsed("channel", channel.name),
                Placeholder.parsed("channel_id", channelId));
    }

    public void onChannelShow(CommandSourceStack source, String channelId) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(msgConfig.commands.playerOnly, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        ChannelTemplate channel = plugin.getConfigManager().getChannel(channelId);

        if (channel == null) {
            player.sendRichMessage(
                    msgConfig.channels.notFound,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (!player.hasPermission("yapper.channel." + channelId + ".view")) {
            player.sendRichMessage(
                    msgConfig.channels.noPermissionView,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel", channel.name),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (plugin.getSessionManager().isChannelHidden(player.getUniqueId(), channelId)) {
            plugin.getSessionManager().toggleChannelHide(player, channelId);
        }

        player.sendRichMessage(
                msgConfig.channels.showSuccess,
                Placeholder.parsed("prefix", msgConfig.prefix),
                Placeholder.parsed("channel", channel.name),
                Placeholder.parsed("channel_id", channelId));
    }

    public void onChannelInfo(CommandSourceStack source, String channelId) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        String targetId = channelId;
        if (targetId == null || targetId.isEmpty()) {
            if (sender instanceof Player player) {
                targetId = plugin.getSessionManager().getCurrentMessageChannel(player);
            } else {
                targetId = "global";
            }
        }

        ChannelTemplate channel = plugin.getConfigManager().getChannel(targetId);
        if (channel == null) {
            sender.sendRichMessage(
                    msgConfig.channels.notFound,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel_id", targetId));
            return;
        }

        String radiusText = channel.radius > 0
                ? msgConfig.channels.radiusBlocks.replace("<radius>", String.valueOf(channel.radius))
                : msgConfig.channels.radiusInfinite;

        String visibilityStatus = msgConfig.channels.statusVisible;
        if (sender instanceof Player player
                && plugin.getSessionManager().isChannelHidden(player.getUniqueId(), targetId)) {
            visibilityStatus = msgConfig.channels.statusHidden;
        }

        TagResolver basePlaceholders = TagResolver.resolver(
                Placeholder.parsed("prefix", msgConfig.prefix),
                Placeholder.parsed("channel", channel.name),
                Placeholder.parsed("channel_id", targetId),
                Placeholder.parsed("radius", radiusText),
                Placeholder.parsed("status", visibilityStatus));

        sender.sendRichMessage(msgConfig.channels.infoHeader, basePlaceholders);
        sender.sendRichMessage(msgConfig.channels.infoRadius, basePlaceholders);
        sender.sendRichMessage(msgConfig.channels.infoStatus, basePlaceholders);
    }

    public void onChannelAction(CommandSourceStack source, String channelId, String rawMessage) {
        CommandSender sender = source.getSender();
        MessageConfig msgConfig = plugin.getConfigManager().getMessageConfig();

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(msgConfig.commands.playerOnly, Placeholder.parsed("prefix", msgConfig.prefix));
            return;
        }

        ChannelTemplate channel = plugin.getConfigManager().getChannel(channelId);

        if (channel == null) {
            player.sendRichMessage(
                    msgConfig.channels.notFound,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (!player.hasPermission("yapper.channel." + channelId + ".send")) {
            player.sendRichMessage(
                    msgConfig.channels.noPermissionSend,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel", channel.name),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        if (rawMessage == null || rawMessage.isBlank()) {
            plugin.getSessionManager().setPlayerChannel(player, channelId);
            player.sendRichMessage(
                    msgConfig.channels.switchChannel,
                    Placeholder.parsed("prefix", msgConfig.prefix),
                    Placeholder.parsed("channel", channel.name),
                    Placeholder.parsed("channel_id", channelId));
            return;
        }

        plugin.getSessionManager().setTempChannelOverride(player, channelId);
        player.chat(rawMessage);
    }
}