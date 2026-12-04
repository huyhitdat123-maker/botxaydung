package com.thoxay;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class BuilderBotPlugin extends JavaPlugin {

    private BotManager botManager;

    @Override
    public void onEnable() {
        BlueprintManager blueprintManager = new BlueprintManager();
        this.botManager = new BotManager(this, blueprintManager);

        getServer().getPluginManager().registerEvents(this.botManager, this);

        BotCommand botCommand = new BotCommand(this.botManager);
        PluginCommand botCmd = getCommand("bot");
        if (botCmd != null) {
            botCmd.setExecutor(botCommand);
            botCmd.setTabCompleter(botCommand);
        }

        ClearStructureCommand clearCommand = new ClearStructureCommand(this.botManager);
        PluginCommand clearCmd = getCommand("xoacongtrinh");
        if (clearCmd != null) {
            clearCmd.setExecutor(clearCommand);
            clearCmd.setTabCompleter(clearCommand);
        }

        this.botManager.startTickLoop();
        getLogger().info("ThoXayNPC da khoi dong thanh cong!");
    }

    @Override
    public void onDisable() {
        if (this.botManager != null) {
            this.botManager.removeAllBots();
        }
    }
}
