package dev.customcommands;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CommandTemplate {
    private static final Pattern PLACEHOLDER = Pattern.compile(
            "\\{(args|argcount|player|uuid|x|y|z|dimension|\\d+)}");

    private CommandTemplate() {
    }

    static String expand(String template, String arguments, CommandSourceStack source) {
        String trimmedArguments = arguments.trim();
        List<String> tokens = trimmedArguments.isEmpty()
                ? List.of()
                : List.of(trimmedArguments.split("\\s+"));
        Vec3 position = source.getPosition();

        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer result = new StringBuffer();
        boolean consumesArguments = false;
        while (matcher.find()) {
            String key = matcher.group(1);
            if (key.equals("args") || key.chars().allMatch(Character::isDigit)) {
                consumesArguments = true;
            }

            String value = switch (key) {
                case "args" -> trimmedArguments;
                case "argcount" -> Integer.toString(tokens.size());
                case "player" -> source.getTextName();
                case "uuid" -> source.getEntity() == null ? "" : source.getEntity().getStringUUID();
                case "x" -> Double.toString(position.x);
                case "y" -> Double.toString(position.y);
                case "z" -> Double.toString(position.z);
                case "dimension" -> source.getLevel().dimension().location().toString();
                default -> indexedArgument(key, tokens);
            };
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);

        String command = result.toString();
        if (!trimmedArguments.isEmpty() && !consumesArguments) {
            command += " " + trimmedArguments;
        }
        return command.trim();
    }

    private static String indexedArgument(String key, List<String> tokens) {
        try {
            int index = Integer.parseInt(key);
            return index >= 0 && index < tokens.size() ? tokens.get(index) : "";
        } catch (NumberFormatException e) {
            return "";
        }
    }
}
