package com.thoxay;

import org.bukkit.plugin.java.JavaPlugin;

public class BuilderBotPlugin extends JavaPlugin {

    private BlueprintManager blueprintManager;
    private BotManager botManager;

    @Override
    public void onEnable() {
        this.blueprintManager = new BlueprintManager();
        this.botManager = new BotManager(this, blueprintManager);

        getServer().getPluginManager().registerEvents(botManager, this);

        BotCommand cmd = new BotCommand(botManager);
        if (getCommand("bot") != null) {
            getCommand("bot").setExecutor(cmd);
            getCommand("bot").setTabCompleter(cmd);
        }

        botManager.startTickLoop();
        getLogger().info("BuilderBot 2.0.0 da khoi dong voi 10 ban ve tu dong!");
    }

    @Override
    public void onDisable() {
        if (botManager != null) {
            botManager.removeAllBots();
        }
    }
}
