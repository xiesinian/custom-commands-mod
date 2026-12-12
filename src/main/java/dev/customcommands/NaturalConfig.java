package dev.customcommands;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 口语化命令的运行配置，独立持久化在 config/customcommands-natural.json。
 */
public final class NaturalConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;
    private boolean enabled = false;
    private String prefix = "!";
    private int permission = 2;

    private NaturalConfig() {
        this.path = null;
    }

    private NaturalConfig(Path path) {
        this.path = path.toAbsolutePath();
    }

    public static NaturalConfig load(Path path) {
        NaturalConfig config = new NaturalConfig(path);
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                NaturalConfig loaded = GSON.fromJson(reader, NaturalConfig.class);
                if (loaded != null) {
                    config.enabled = loaded.enabled;
                    config.prefix = loaded.prefix == null ? "!" : loaded.prefix;
                    config.permission = clampPermission(loaded.permission);
                }
            } catch (Exception e) {
                CustomCommandsMod.LOGGER.warn("读取口语配置失败，使用默认值: " + path, e);
            }
        }
        return config;
    }

    public synchronized void save() throws IOException {
        if (path == null) {
            throw new IllegalStateException("配置没有绑定文件路径");
        }
        Files.createDirectories(path.getParent());
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(this, writer);
        }
        try {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String prefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix == null ? "" : prefix;
    }

    public int permission() {
        return permission;
    }

    public void setPermission(int permission) {
        this.permission = clampPermission(permission);
    }

    private static int clampPermission(int value) {
        if (value < 0) return 0;
        if (value > 4) return 4;
        return value;
    }
}
