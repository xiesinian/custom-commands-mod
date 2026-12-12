package dev.customcommands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.RootCommandNode;
import dev.customcommands.CustomCommandStore.Definition;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class CustomCommandManager {
    private static final Pattern COMMAND_NAME = Pattern.compile("[\\p{L}\\p{N}_-]{1,32}");
    private static final int MANAGE_PERMISSION = 2;
    private static final int EXECUTION_PERMISSION = 2;
    private static final int MAX_CHAIN_DEPTH = 8;
    private static final String EXPORT_FILE = "customcommands-export.json";
    private static final Component HELP = Component.literal("""
            §6Custom Commands 1.2 使用帮助
            §e/customcommand create <名称> <命令> §7- 创建命令（名称支持中文）
            §e/customcommand edit <名称> <命令> §7- 修改命令内容
            §e/customcommand delete <名称> §7- 删除命令
            §e/customcommand rename <旧名称> <新名称> §7- 重命名
            §e/customcommand permission <名称> <0-4> §7- 设置使用权限
            §e/customcommand cooldown <名称> <秒> §7- 设置冷却时间
            §e/customcommand enable/disable <名称> §7- 启用 / 禁用
            §e/customcommand export §7- 导出全部命令
            §e/customcommand import <文件名> §7- 导入命令
            §e/customcommand list §7- 列出命令
            §e/customcommand info <名称> §7- 查看命令详情
            §e/customcommand natural ... §7- 口语化命令开关 / 前缀 / 权限
            §7名称可用 1-32 位中文、字母、数字、下划线和连字符。
            §7多条命令用分号 ; 串联，会按顺序依次执行。
            §7口语化：聊天输入 !给我钻石 / !召唤末影龙 / !设置时间白天。
            §7占位符：{args} 全部参数，{0}/{1} 单个参数，{player} 玩家名，
            §7{uuid} UUID，{x}/{y}/{z} 坐标，{dimension} 维度，{argcount} 参数数。
            §7示例：/customcommand create kit give {player} bread;say 已发放""");

    private static final String NAME_RULE = "1-32 位中文、字母、数字、下划线和连字符";

    private final CustomCommandStore store;
    private final NaturalConfig naturalConfig;
    private final ThreadLocal<Integer> commandDepth = ThreadLocal.withInitial(() -> 0);
    private final Map<String, Long> cooldowns = new HashMap<>();

    public CustomCommandManager(CustomCommandStore store, NaturalConfig naturalConfig) {
        this.store = store;
        this.naturalConfig = naturalConfig;
    }

    public void registerManagementCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        if (dispatcher.getRoot().getChild("customcommand") != null) {
            CustomCommandsMod.LOGGER.warn("命令 /customcommand 已被其他模组注册");
            return;
        }

        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("customcommand")
                .executes(context -> showHelp(context.getSource()));
        root.then(Commands.literal("help")
                .executes(context -> showHelp(context.getSource())));
        root.then(Commands.literal("create")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("command", StringArgumentType.greedyString())
                                .executes(this::createCommand))));
        root.then(Commands.literal("edit")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument()
                        .then(Commands.argument("command", StringArgumentType.greedyString())
                                .executes(this::editCommand))));
        root.then(Commands.literal("delete")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument().executes(this::deleteCommand)));
        root.then(Commands.literal("rename")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument()
                        .then(Commands.argument("newName", StringArgumentType.word())
                                .executes(this::renameCommand))));
        root.then(Commands.literal("permission")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument()
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                                .executes(this::setPermission))));
        root.then(Commands.literal("cooldown")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument()
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 86400))
                                .executes(this::setCooldown))));
        root.then(Commands.literal("enable")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument().executes(context -> setEnabled(context, true))));
        root.then(Commands.literal("disable")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(existingNameArgument().executes(context -> setEnabled(context, false))));
        root.then(Commands.literal("export")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .executes(this::exportCommands));
        root.then(Commands.literal("import")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .then(Commands.argument("file", StringArgumentType.word())
                        .executes(this::importCommands)));
        root.then(Commands.literal("list").executes(this::listCommands));
        root.then(Commands.literal("info")
                .then(existingNameArgument().executes(this::showInfo)));

        LiteralArgumentBuilder<CommandSourceStack> natural = Commands.literal("natural")
                .requires(source -> source.hasPermission(MANAGE_PERMISSION))
                .executes(this::naturalStatus);
        natural.then(Commands.literal("enable").executes(this::naturalEnable));
        natural.then(Commands.literal("disable").executes(this::naturalDisable));
        natural.then(Commands.literal("status").executes(this::naturalStatus));
        natural.then(Commands.literal("prefix")
                .then(Commands.argument("prefix", StringArgumentType.greedyString())
                        .executes(this::setNaturalPrefix)));
        natural.then(Commands.literal("permission")
                .then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                        .executes(this::setNaturalPermission)));
        root.then(natural);

        dispatcher.register(root);
    }

    public void registerCustomCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (Definition definition : store.all()) {
            registerCustomCommand(dispatcher, definition);
        }
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> existingNameArgument() {
        return Commands.argument("name", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(store.names(), builder));
    }

    private int createCommand(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        String command = normalizeCommand(StringArgumentType.getString(context, "command"));

        if (!COMMAND_NAME.matcher(name).matches()) {
            source.sendFailure(Component.literal("命令名称无效：只能使用 " + NAME_RULE));
            return 0;
        }
        if (command.isEmpty()) {
            source.sendFailure(Component.literal("命令内容不能为空"));
            return 0;
        }
        if (store.get(name) != null) {
            source.sendFailure(Component.literal("自定义命令 /" + name + " 已存在"));
            return 0;
        }

        MinecraftServer server = source.getServer();
        if (server.getCommands().getDispatcher().getRoot().getChild(name) != null) {
            source.sendFailure(Component.literal("无法覆盖已有命令 /" + name));
            return 0;
        }

        Definition definition = new Definition(name, command, 0);
        store.put(definition);
        if (!save(source)) {
            store.remove(name);
            return 0;
        }

        registerCustomCommand(server.getCommands().getDispatcher(), definition);
        syncCommandTree(server);
        source.sendSuccess(() -> Component.literal("已创建 /" + name + "，使用权限为 0"), true);
        return 1;
    }

    private int editCommand(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition previous = store.get(name);
        if (previous == null) {
            return unknownCommand(source, name);
        }

        String command = normalizeCommand(StringArgumentType.getString(context, "command"));
        if (command.isEmpty()) {
            source.sendFailure(Component.literal("命令内容不能为空"));
            return 0;
        }

        store.put(new Definition(name, command, previous.permission(), previous.enabled(),
                previous.cooldownSeconds()));
        if (!save(source)) {
            store.put(previous);
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已更新 /" + name), true);
        return 1;
    }

    private int deleteCommand(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition previous = store.remove(name);
        if (previous == null) {
            return unknownCommand(source, name);
        }
        if (!save(source)) {
            store.put(previous);
            return 0;
        }

        MinecraftServer server = source.getServer();
        removeRootCommand(server.getCommands().getDispatcher().getRoot(), name);
        syncCommandTree(server);
        source.sendSuccess(() -> Component.literal("已删除 /" + name), true);
        return 1;
    }

    private int renameCommand(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String oldName = normalizeName(StringArgumentType.getString(context, "name"));
        String newName = normalizeName(StringArgumentType.getString(context, "newName"));
        Definition previous = store.get(oldName);
        if (previous == null) {
            return unknownCommand(source, oldName);
        }
        if (!COMMAND_NAME.matcher(newName).matches()) {
            source.sendFailure(Component.literal("新名称无效：只能使用 " + NAME_RULE));
            return 0;
        }
        if (store.get(newName) != null) {
            source.sendFailure(Component.literal("自定义命令 /" + newName + " 已存在"));
            return 0;
        }

        MinecraftServer server = source.getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        if (dispatcher.getRoot().getChild(newName) != null) {
            source.sendFailure(Component.literal("无法覆盖已有命令 /" + newName));
            return 0;
        }

        store.remove(oldName);
        Definition renamed = new Definition(newName, previous.command(), previous.permission(),
                previous.enabled(), previous.cooldownSeconds());
        store.put(renamed);
        if (!save(source)) {
            store.remove(newName);
            store.put(previous);
            return 0;
        }

        removeRootCommand(dispatcher.getRoot(), oldName);
        registerCustomCommand(dispatcher, renamed);
        syncCommandTree(server);
        source.sendSuccess(() -> Component.literal("已将 /" + oldName + " 重命名为 /" + newName), true);
        return 1;
    }

    private int setPermission(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition previous = store.get(name);
        if (previous == null) {
            return unknownCommand(source, name);
        }

        int permission = IntegerArgumentType.getInteger(context, "level");
        store.put(new Definition(name, previous.command(), permission, previous.enabled(),
                previous.cooldownSeconds()));
        if (!save(source)) {
            store.put(previous);
            return 0;
        }

        syncCommandTree(source.getServer());
        source.sendSuccess(() -> Component.literal("已将 /" + name + " 的使用权限设为 " + permission), true);
        return 1;
    }

    private int setCooldown(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition previous = store.get(name);
        if (previous == null) {
            return unknownCommand(source, name);
        }

        int seconds = IntegerArgumentType.getInteger(context, "seconds");
        store.put(new Definition(name, previous.command(), previous.permission(), previous.enabled(),
                seconds));
        if (!save(source)) {
            store.put(previous);
            return 0;
        }

        source.sendSuccess(() -> Component.literal("已将 /" + name + " 的冷却设为 " + seconds + " 秒"), true);
        return 1;
    }

    private int setEnabled(CommandContext<CommandSourceStack> context, boolean enabled) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition previous = store.get(name);
        if (previous == null) {
            return unknownCommand(source, name);
        }

        store.put(new Definition(name, previous.command(), previous.permission(), enabled,
                previous.cooldownSeconds()));
        if (!save(source)) {
            store.put(previous);
            return 0;
        }

        syncCommandTree(source.getServer());
        source.sendSuccess(() -> Component.literal((enabled ? "已启用 /" : "已禁用 /") + name), true);
        return 1;
    }

    private int exportCommands(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Path target = store.directory().resolve(EXPORT_FILE);
        try {
            store.exportTo(target);
        } catch (IOException e) {
            CustomCommandsMod.LOGGER.error("导出自定义命令失败", e);
            source.sendFailure(Component.literal("导出失败，请查看服务端日志"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已导出 " + store.size() + " 条命令到 " + target), true);
        return 1;
    }

    private int importCommands(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String file = StringArgumentType.getString(context, "file");
        if (file.contains("/") || file.contains("\\") || file.contains("..")) {
            source.sendFailure(Component.literal("文件名不能包含路径，只需填 config 目录下的文件名"));
            return 0;
        }

        Path importPath = store.directory().resolve(file);
        if (Files.notExists(importPath)) {
            source.sendFailure(Component.literal("找不到文件：" + importPath));
            return 0;
        }

        List<Definition> definitions;
        try {
            definitions = CustomCommandStore.readDefinitions(importPath);
        } catch (IOException e) {
            CustomCommandsMod.LOGGER.error("导入自定义命令失败", e);
            source.sendFailure(Component.literal("导入失败：" + e.getMessage()));
            return 0;
        }

        MinecraftServer server = source.getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        int imported = 0;
        int skipped = 0;
        for (Definition definition : definitions) {
            if (store.get(definition.name()) != null
                    || dispatcher.getRoot().getChild(definition.name()) != null) {
                skipped++;
                continue;
            }
            store.put(definition);
            registerCustomCommand(dispatcher, definition);
            imported++;
        }
        if (!save(source)) {
            return 0;
        }

        syncCommandTree(server);
        int finalImported = imported;
        int finalSkipped = skipped;
        source.sendSuccess(() -> Component.literal(
                "导入完成：新增 " + finalImported + " 条，跳过同名 " + finalSkipped + " 条"), true);
        return imported;
    }

    private int listCommands(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (store.size() == 0) {
            source.sendSuccess(() -> Component.literal("暂无自定义命令"), false);
            return 0;
        }

        String names = String.join(", ", store.names());
        source.sendSuccess(() -> Component.literal("自定义命令（" + store.size() + "）：" + names), false);
        return store.size();
    }

    private int showInfo(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = normalizeName(StringArgumentType.getString(context, "name"));
        Definition definition = store.get(name);
        if (definition == null) {
            return unknownCommand(source, name);
        }

        source.sendSuccess(() -> Component.literal("/" + name
                + "（权限 " + definition.permission()
                + "，" + (definition.enabled() ? "已启用" : "已禁用")
                + "，冷却 " + definition.cooldownSeconds() + " 秒）\n/"
                + definition.command()), false);
        return 1;
    }

    private int showHelp(CommandSourceStack source) {
        source.sendSuccess(() -> HELP, false);
        return 1;
    }

    private void registerCustomCommand(CommandDispatcher<CommandSourceStack> dispatcher,
                                       Definition definition) {
        String name = definition.name();
        if (dispatcher.getRoot().getChild(name) != null) {
            CustomCommandsMod.LOGGER.warn("跳过与现有命令冲突的自定义命令 /{}", name);
            return;
        }

        dispatcher.register(Commands.literal(name)
                .requires(source -> {
                    Definition current = store.get(name);
                    return current != null && current.enabled()
                            && source.hasPermission(current.permission());
                })
                .executes(context -> executeCustomCommand(context, name, ""))
                .then(Commands.argument("args", StringArgumentType.greedyString())
                        .executes(context -> executeCustomCommand(context, name,
                                StringArgumentType.getString(context, "args")))));
    }

    private int executeCustomCommand(CommandContext<CommandSourceStack> context, String name,
                                     String arguments) {
        CommandSourceStack source = context.getSource();
        Definition definition = store.get(name);
        if (definition == null) {
            return unknownCommand(source, name);
        }
        if (!definition.enabled()) {
            source.sendFailure(Component.literal("命令 /" + name + " 已被禁用"));
            return 0;
        }
        if (!checkCooldown(source, definition)) {
            return 0;
        }

        int depth = commandDepth.get();
        if (depth >= MAX_CHAIN_DEPTH) {
            source.sendFailure(Component.literal("自定义命令嵌套调用过深，请检查是否存在循环"));
            return 0;
        }

        commandDepth.set(depth + 1);
        try {
            String command = CommandTemplate.expand(definition.command(), arguments, source);
            CommandSourceStack executionSource = source.hasPermission(EXECUTION_PERMISSION)
                    ? source
                    : source.withPermission(EXECUTION_PERMISSION);

            int executed = 0;
            for (String single : command.split(";")) {
                String trimmed = single.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (trimmed.startsWith("/")) {
                    trimmed = trimmed.substring(1).trim();
                }
                // 1.20.1 返回 int，1.20.4+ 返回 void，因此不接收返回值
                source.getServer().getCommands().performPrefixedCommand(executionSource, trimmed);
                executed++;
            }
            return executed;
        } catch (RuntimeException e) {
            CustomCommandsMod.LOGGER.error("执行自定义命令 /{} 时出错", name, e);
            source.sendFailure(Component.literal("执行 /" + name + " 失败，请检查命令内容和参数"));
            return 0;
        } finally {
            if (depth == 0) {
                commandDepth.remove();
            } else {
                commandDepth.set(depth);
            }
        }
    }

    /**
     * 检查并记录玩家冷却。控制台与命令方块不记冷却。
     */
    private boolean checkCooldown(CommandSourceStack source, Definition definition) {
        int cooldown = definition.cooldownSeconds();
        if (cooldown <= 0 || source.getEntity() == null) {
            return true;
        }

        String key = source.getEntity().getStringUUID() + ":" + definition.name();
        long now = System.currentTimeMillis();
        Long last = cooldowns.get(key);
        if (last != null) {
            long remaining = cooldown * 1000L - (now - last);
            if (remaining > 0) {
                long secondsLeft = remaining / 1000 + 1;
                source.sendFailure(Component.literal("命令冷却中，还需等待 " + secondsLeft + " 秒"));
                return false;
            }
        }
        cooldowns.put(key, now);
        return true;
    }

    private boolean save(CommandSourceStack source) {
        try {
            store.save();
            return true;
        } catch (IOException e) {
            CustomCommandsMod.LOGGER.error("保存自定义命令失败", e);
            source.sendFailure(Component.literal("保存失败，请查看服务端日志"));
            return false;
        }
    }

    private int unknownCommand(CommandSourceStack source, String name) {
        source.sendFailure(Component.literal("找不到自定义命令 /" + name));
        return 0;
    }

    private static void removeRootCommand(RootCommandNode<CommandSourceStack> root, String name) {
        removeNodeMapEntry(root, "children", name);
        removeNodeMapEntry(root, "literals", name);
        removeNodeMapEntry(root, "arguments", name);
    }

    private static void removeNodeMapEntry(Object target, String fieldName, String key) {
        try {
            Field field = target.getClass().getSuperclass().getDeclaredField(fieldName);
            field.setAccessible(true);
            Map<?, ?> nodes = (Map<?, ?>) field.get(target);
            nodes.remove(key);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法从命令树中移除 " + key, e);
        }
    }

    private static void syncCommandTree(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getCommands().sendCommands(player);
        }
    }

    private static String normalizeName(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static String normalizeCommand(String command) {
        String normalized = command.trim();
        return normalized.startsWith("/") ? normalized.substring(1).trim() : normalized;
    }

    private int naturalEnable(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        naturalConfig.setEnabled(true);
        return saveNatural(source, "已启用口语化命令");
    }

    private int naturalDisable(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        naturalConfig.setEnabled(false);
        return saveNatural(source, "已关闭口语化命令");
    }

    private int naturalStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String prefixDisplay = naturalConfig.prefix().isEmpty()
                ? "（空 = 纯口语模式）" : naturalConfig.prefix();
        source.sendSuccess(() -> Component.literal(String.format(
                "口语化命令：%s；前缀：%s；所需权限：%d",
                naturalConfig.enabled() ? "启用" : "关闭",
                prefixDisplay,
                naturalConfig.permission())), false);
        return 1;
    }

    private int setNaturalPrefix(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String prefix = StringArgumentType.getString(context, "prefix");
        naturalConfig.setPrefix(prefix);
        String message = prefix.isEmpty()
                ? "前缀已清空，进入纯口语模式（所有聊天都会尝试解析，请注意误触）"
                : "口语命令前缀已设为：" + prefix;
        return saveNatural(source, message);
    }

    private int setNaturalPermission(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        int level = IntegerArgumentType.getInteger(context, "level");
        naturalConfig.setPermission(level);
        return saveNatural(source, "口语命令所需权限已设为 " + level);
    }

    private int saveNatural(CommandSourceStack source, String message) {
        try {
            naturalConfig.save();
        } catch (IOException e) {
            source.sendFailure(Component.literal("保存口语配置失败：" + e.getMessage()));
            CustomCommandsMod.LOGGER.error("保存口语配置失败", e);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(message), true);
        return 1;
    }
}
