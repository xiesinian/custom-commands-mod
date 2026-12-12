package dev.customcommands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * 内置的中文原版命令：把中文命令直接翻译成对应的原版命令并执行。
 *
 * <p>这些命令在启动时自动注册，无需先用 /customcommand 创建；权限与原版一致（OP 等级 2）。
 * 参数支持中文物品 / 生物 / 效果 / 附魔名（查词典），查不到时按原样透传，因此英文 id 同样可用。
 */
public final class ChineseVanillaCommands {

    private static final int PERMISSION = 2;

    private ChineseVanillaCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // /给 <目标> <物品> [数量]  ->  give
        register(dispatcher, "给",
                Commands.argument("目标", StringArgumentType.word())
                        .then(Commands.argument("物品", StringArgumentType.word())
                                .executes(context -> run(context,
                                        "give " + word(context, "目标") + " " + item(context) + " 1"))
                                .then(Commands.argument("数量", IntegerArgumentType.integer(1, 6400))
                                        .executes(context -> run(context,
                                                "give " + word(context, "目标") + " " + item(context) + " "
                                                        + IntegerArgumentType.getInteger(context, "数量"))))));

        // /召唤 <生物> [数量]  ->  summon
        register(dispatcher, "召唤",
                Commands.argument("生物", StringArgumentType.word())
                        .executes(context -> summon(context, 1))
                        .then(Commands.argument("数量", IntegerArgumentType.integer(1, 64))
                                .executes(context -> summon(context, IntegerArgumentType.getInteger(context, "数量")))));

        // /传送 <x> <y> <z>  ->  tp
        register(dispatcher, "传送",
                Commands.argument("x", DoubleArgumentType.doubleArg())
                        .then(Commands.argument("y", DoubleArgumentType.doubleArg())
                                .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                        .executes(context -> run(context, "tp @s "
                                                + number(context, "x") + " "
                                                + number(context, "y") + " "
                                                + number(context, "z"))))));

        // /时间 <值>  ->  time set
        register(dispatcher, "时间",
                Commands.argument("值", StringArgumentType.word())
                        .executes(context -> run(context,
                                "time set " + NaturalLanguageParser.timeValueOrRaw(word(context, "值")))));

        // /天气 <值>  ->  weather
        register(dispatcher, "天气",
                Commands.argument("值", StringArgumentType.word())
                        .executes(context -> run(context,
                                "weather " + NaturalLanguageParser.weatherValueOrRaw(word(context, "值")))));

        // /游戏模式 <模式> [目标]  ->  gamemode
        register(dispatcher, "游戏模式",
                Commands.argument("模式", StringArgumentType.word())
                        .executes(context -> run(context,
                                "gamemode " + NaturalLanguageParser.gamemodeValueOrRaw(word(context, "模式")) + " @s"))
                        .then(Commands.argument("目标", StringArgumentType.word())
                                .executes(context -> run(context,
                                        "gamemode " + NaturalLanguageParser.gamemodeValueOrRaw(word(context, "模式"))
                                                + " " + word(context, "目标")))));

        // /杀死 <生物>  ->  kill
        register(dispatcher, "杀死",
                Commands.argument("生物", StringArgumentType.word())
                        .executes(context -> run(context,
                                "kill @e[type=" + NaturalLanguageParser.entityIdOrRaw(word(context, "生物")) + "]")));

        // /清空 [目标]  ->  clear
        registerDefault(dispatcher, "清空", "clear @s",
                Commands.argument("目标", StringArgumentType.word())
                        .executes(context -> run(context, "clear " + word(context, "目标"))));

        // /难度 <值>  ->  difficulty
        register(dispatcher, "难度",
                Commands.argument("值", StringArgumentType.word())
                        .executes(context -> run(context,
                                "difficulty " + NaturalLanguageParser.difficultyValueOrRaw(word(context, "值")))));

        // /效果 <目标> <效果> <秒> [等级]  ->  effect give
        register(dispatcher, "效果",
                Commands.argument("目标", StringArgumentType.word())
                        .then(Commands.argument("效果", StringArgumentType.word())
                                .then(Commands.argument("秒", IntegerArgumentType.integer(1, 1000000))
                                        .executes(context -> effect(context, 0))
                                        .then(Commands.argument("等级", IntegerArgumentType.integer(0, 255))
                                                .executes(context -> effect(context,
                                                        IntegerArgumentType.getInteger(context, "等级")))))));

        // /附魔 <目标> <附魔> <等级>  ->  enchant
        register(dispatcher, "附魔",
                Commands.argument("目标", StringArgumentType.word())
                        .then(Commands.argument("附魔", StringArgumentType.word())
                                .then(Commands.argument("等级", IntegerArgumentType.integer(1, 255))
                                        .executes(context -> run(context,
                                                "enchant " + word(context, "目标") + " "
                                                        + NaturalLanguageParser.enchantmentIdOrRaw(word(context, "附魔"))
                                                        + " " + IntegerArgumentType.getInteger(context, "等级"))))));

        // /经验 <数量> [目标]  ->  xp add
        register(dispatcher, "经验",
                Commands.argument("数量", IntegerArgumentType.integer(1, 100000))
                        .executes(context -> run(context,
                                "xp add @s " + IntegerArgumentType.getInteger(context, "数量")))
                        .then(Commands.argument("目标", StringArgumentType.word())
                                .executes(context -> run(context,
                                        "xp add " + word(context, "目标") + " "
                                                + IntegerArgumentType.getInteger(context, "数量")))));

        // /种子  ->  seed
        registerSimple(dispatcher, "种子", "seed");
    }

    // ---- 辅助 ----

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name,
                                 ArgumentBuilder<CommandSourceStack, ?> arguments) {
        if (dispatcher.getRoot().getChild(name) != null) {
            CustomCommandsMod.LOGGER.warn("中文命令 /{} 已被占用，跳过注册", name);
            return;
        }
        dispatcher.register(Commands.literal(name)
                .requires(source -> source.hasPermission(PERMISSION))
                .then(arguments));
    }

    private static void registerDefault(CommandDispatcher<CommandSourceStack> dispatcher, String name,
                                       String defaultCommand, ArgumentBuilder<CommandSourceStack, ?> optional) {
        if (dispatcher.getRoot().getChild(name) != null) {
            CustomCommandsMod.LOGGER.warn("中文命令 /{} 已被占用，跳过注册", name);
            return;
        }
        dispatcher.register(Commands.literal(name)
                .requires(source -> source.hasPermission(PERMISSION))
                .executes(context -> run(context, defaultCommand))
                .then(optional));
    }

    private static void registerSimple(CommandDispatcher<CommandSourceStack> dispatcher, String name, String command) {
        if (dispatcher.getRoot().getChild(name) != null) {
            CustomCommandsMod.LOGGER.warn("中文命令 /{} 已被占用，跳过注册", name);
            return;
        }
        dispatcher.register(Commands.literal(name)
                .requires(source -> source.hasPermission(PERMISSION))
                .executes(context -> run(context, command)));
    }

    private static int run(CommandContext<CommandSourceStack> context, String command) {
        CommandSourceStack source = context.getSource();
        // 1.20.1 返回 int、1.20.4+ 返回 void，因此不接收返回值
        source.getServer().getCommands().performPrefixedCommand(source, command);
        return 1;
    }

    private static int summon(CommandContext<CommandSourceStack> context, int count) {
        String id = NaturalLanguageParser.entityIdOrRaw(word(context, "生物"));
        CommandSourceStack source = context.getSource();
        for (int i = 0; i < count; i++) {
            source.getServer().getCommands().performPrefixedCommand(source, "summon " + id + " ~ ~ ~");
        }
        return 1;
    }

    private static int effect(CommandContext<CommandSourceStack> context, int amplifier) {
        return run(context, "effect give " + word(context, "目标") + " "
                + NaturalLanguageParser.effectIdOrRaw(word(context, "效果")) + " "
                + IntegerArgumentType.getInteger(context, "秒") + " " + amplifier + " true");
    }

    private static String item(CommandContext<CommandSourceStack> context) {
        return NaturalLanguageParser.itemIdOrRaw(word(context, "物品"));
    }

    private static String word(CommandContext<CommandSourceStack> context, String name) {
        return StringArgumentType.getString(context, name);
    }

    private static String number(CommandContext<CommandSourceStack> context, String name) {
        double value = DoubleArgumentType.getDouble(context, name);
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
