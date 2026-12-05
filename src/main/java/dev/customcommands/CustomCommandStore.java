package dev.customcommands;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CustomCommandStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Definition>>() { }.getType();

    private final Path path;
    private final Map<String, Definition> commands = new LinkedHashMap<>();

    private CustomCommandStore(Path path) {
        this.path = path.toAbsolutePath();
    }

    public static CustomCommandStore load(Path path) throws IOException {
        CustomCommandStore store = new CustomCommandStore(path);
        if (Files.notExists(store.path)) {
            return store;
        }
        for (Definition definition : readDefinitions(store.path)) {
            store.commands.put(definition.name, definition);
        }
        return store;
    }

    /**
     * 读取命令定义列表，并为旧版本配置补齐缺失字段，保证向后兼容。
     */
    public static List<Definition> readDefinitions(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (root == null || root.isJsonNull()) {
                return List.of();
            }
            JsonArray array = root.getAsJsonArray();
            List<Definition> definitions = new ArrayList<>();
            for (JsonElement element : array) {
                JsonObject object = element.getAsJsonObject();
                if (!object.has("enabled")) {
                    object.addProperty("enabled", true);
                }
                if (!object.has("cooldownSeconds")) {
                    object.addProperty("cooldownSeconds", 0);
                }
                Definition definition = GSON.fromJson(object, Definition.class);
                validate(definition);
                definitions.add(definition);
            }
            return definitions;
        } catch (JsonParseException | IllegalStateException e) {
            throw new IOException("自定义命令配置不是有效的 JSON", e);
        }
    }

    private static void validate(Definition definition) throws IOException {
        if (definition == null || definition.name == null || definition.command == null
                || definition.name.isBlank() || definition.command.isBlank()
                || definition.permission < 0 || definition.permission > 4
                || definition.cooldownSeconds < 0) {
            throw new IOException("配置文件包含无效的自定义命令");
        }
    }

    public void save() throws IOException {
        Files.createDirectories(path.getParent());
        Path temporaryPath = path.resolveSibling(path.getFileName() + ".tmp");
        writeDefinitions(temporaryPath, new ArrayList<>(commands.values()));
        try {
            Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void exportTo(Path target) throws IOException {
        writeDefinitions(target, new ArrayList<>(commands.values()));
    }

    public static void writeDefinitions(Path target, List<Definition> definitions) throws IOException {
        Files.createDirectories(target.getParent());
        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            GSON.toJson(definitions, LIST_TYPE, writer);
        }
    }

    public Path directory() {
        return path.getParent();
    }

    public Definition get(String name) {
        return commands.get(name);
    }

    public void put(Definition definition) {
        commands.put(definition.name, definition);
    }

    public Definition remove(String name) {
        return commands.remove(name);
    }

    public List<String> names() {
        return List.copyOf(commands.keySet());
    }

    public List<Definition> all() {
        return List.copyOf(commands.values());
    }

    public int size() {
        return commands.size();
    }

    public static final class Definition {
        private String name;
        private String command;
        private int permission;
        private boolean enabled = true;
        private int cooldownSeconds;

        private Definition() {
        }

        public Definition(String name, String command, int permission) {
            this(name, command, permission, true, 0);
        }

        public Definition(String name, String command, int permission, boolean enabled, int cooldownSeconds) {
            this.name = name;
            this.command = command;
            this.permission = permission;
            this.enabled = enabled;
            this.cooldownSeconds = cooldownSeconds;
        }

        public String name() {
            return name;
        }

        public String command() {
            return command;
        }

        public int permission() {
            return permission;
        }

        public boolean enabled() {
            return enabled;
        }

        public int cooldownSeconds() {
            return cooldownSeconds;
        }
    }
}
