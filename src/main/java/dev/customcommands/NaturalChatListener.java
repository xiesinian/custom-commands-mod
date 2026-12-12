package dev.customcommands;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * 注册聊天监听：以配置前缀开头的消息会被当作口语命令解析并执行，且不广播到公屏。
 *
 * <p>整个处理逻辑写在 {@link ServerMessageEvents#ALLOW_CHAT_MESSAGE} 的 lambda 里，
 * 不显式声明消息参数的具体类型（由 fabric 接口推断），以兼容 1.20.1–1.20.6
 * 聊天系统在 1.20.5 的重构。
 */
public final class NaturalChatListener {

    private static final int EXECUTION_PERMISSION = 2;

    private NaturalChatListener() {
    }

    public static void register(NaturalConfig config) {
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (!config.enabled()) {
                return true;
            }
            String content;
            try {
                content = message.decoratedContent().getString();
            } catch (Throwable ignored) {
                return true;
            }

            String prefix = config.prefix();
            if (!prefix.isEmpty()) {
                if (!content.startsWith(prefix)) {
                    return true;
                }
                content = content.substring(prefix.length());
            }
            if (content.trim().isEmpty()) {
                return true;
            }

            // 权限校验
            if (!sender.createCommandSourceStack().hasPermission(config.permission())) {
                sender.displayClientMessage(
                        Component.literal("§c你没有权限使用口语命令（需要权限等级 " + config.permission() + "）"), false);
                return false;
            }

            NaturalLanguageParser.ParseResult result = NaturalLanguageParser.parse(content);
            if (!result.success) {
                sender.displayClientMessage(Component.literal("§c" + result.reason), false);
                return false;
            }

            MinecraftServer server = sender.getServer();
            if (server == null) {
                return false;
            }
            CommandSourceStack executionSource = sender.createCommandSourceStack()
                    .withPermission(EXECUTION_PERMISSION);

            for (String single : result.command.split(";")) {
                String command = single.trim();
                if (command.isEmpty()) {
                    continue;
                }
                if (command.startsWith("/")) {
                    command = command.substring(1).trim();
                }
                server.getCommands().performPrefixedCommand(executionSource, command);
            }
            if (result.feedback != null && !result.feedback.isEmpty()) {
                sender.displayClientMessage(Component.literal("§a" + result.feedback), false);
            }
            return false;
        });
    }
}
