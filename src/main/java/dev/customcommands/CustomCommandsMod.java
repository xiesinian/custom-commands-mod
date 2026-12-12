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
        Path configDir = FabricLoader.getInstance().getConfigDir();
        CustomCommandStore store;
        try {
            store = CustomCommandStore.load(configDir.resolve("customcommands.json"));
        } catch (IOException e) {
            throw new IllegalStateException("无法读取自定义命令配置: " + configDir.resolve("customcommands.json"), e);
        }

        NaturalConfig naturalConfig = NaturalConfig.load(configDir.resolve("customcommands-natural.json"));

        CustomCommandManager manager = new CustomCommandManager(store, naturalConfig);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            ChineseVanillaCommands.register(dispatcher);
            manager.registerManagementCommand(dispatcher);
            manager.registerCustomCommands(dispatcher);
        });

        NaturalChatListener.register(naturalConfig);

        LOGGER.info("已加载 {} 个自定义命令；口语化命令 {}", store.size(),
                naturalConfig.enabled() ? "已启用" : "未启用（/customcommand natural enable 开启）");
    }
}
