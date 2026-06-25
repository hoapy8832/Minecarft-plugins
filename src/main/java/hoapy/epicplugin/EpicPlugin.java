package hoapy.epicplugin;

import hoapy.epicplugin.feature.soularmor.SoulArmorHandler;
import org.bukkit.plugin.java.JavaPlugin;

public final class EpicPlugin extends JavaPlugin {

    private static EpicPlugin instance;

    public static EpicPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        getServer().getPluginManager().registerEvents(new SoulArmorHandler(), this);
        getLogger().info("EpicPlugin enabled.");
    }

    @Override
    public void onDisable() {
        instance = null;
    }
}
