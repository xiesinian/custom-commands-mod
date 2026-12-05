package dev.customcommands;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

public final class CustomCommandsMod implements ModInitializer {
    public static final String MOD_ID = "customcommands";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve("customcommands.json");
        CustomCommandStore store;
        try {
            store = CustomCommandStore.load(configPath);
        } catch (IOException e) {
            throw new IllegalStateException("无法读取自定义命令配置: " + configPath, e);
        }

        CustomCommandManager manager = new CustomCommandManager(store);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            manager.registerManagementCommand(dispatcher);
            manager.registerCustomCommands(dispatcher);
        });

        LOGGER.info("已加载 {} 个自定义命令", store.size());
    }
}
