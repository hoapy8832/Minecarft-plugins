package org.bukkit.plugin.java;

import java.util.logging.Logger;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

public abstract class JavaPlugin implements Plugin {
    public void onEnable() {
    }

    public Server getServer() {
        return null;
    }

    public Logger getLogger() {
        return Logger.getLogger(getClass().getName());
    }
}
