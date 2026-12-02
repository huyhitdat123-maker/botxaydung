package com.thoxay;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ThoXayPlugin extends JavaPlugin {

    private final Map<UUID, BuilderSession> activeSessions = new HashMap<>();

    @Override
    public void onEnable() {
        ThoXayCommand commandHandler = new ThoXayCommand(this);
        if (getCommand("thoxay") != null) {
            getCommand("thoxay").setExecutor(commandHandler);
            getCommand("thoxay").setTabCompleter(commandHandler);
        }
        getLogger().info("ThoXayNPC da kich hoat thanh cong!");
    }

    @Override
    public void onDisable() {
        for (BuilderSession session : activeSessions.values()) {
            session.cancel(false);
        }
        activeSessions.clear();
    }

    public Map<UUID, BuilderSession> getActiveSessions() {
        return activeSessions;
    }
}
