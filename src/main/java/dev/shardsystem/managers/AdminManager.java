package dev.shardsystem.managers;

import dev.shardsystem.ShardSystem;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdminManager {

    private final ShardSystem plugin;
    private final List<UUID> admins = new ArrayList<>();

    public AdminManager(ShardSystem plugin) {
        this.plugin = plugin;
        loadAdmins();
    }

    private void loadAdmins() {
        admins.clear();
        List<String> uuidStrings = plugin.getConfig().getStringList("admins");
        for (String uuidStr : uuidStrings) {
            try {
                admins.add(UUID.fromString(uuidStr));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Invalid UUID in admins list: " + uuidStr);
            }
        }
    }

    public boolean isAdmin(UUID uuid) {
        return admins.contains(uuid);
    }

    public void addAdmin(UUID uuid) {
        if (!admins.contains(uuid)) {
            admins.add(uuid);
            saveAdmins();
        }
    }

    public boolean removeAdmin(UUID uuid) {
        boolean removed = admins.remove(uuid);
        if (removed) saveAdmins();
        return removed;
    }

    private void saveAdmins() {
        List<String> uuidStrings = new ArrayList<>();
        for (UUID uuid : admins) {
            uuidStrings.add(uuid.toString());
        }
        plugin.getConfig().set("admins", uuidStrings);
        plugin.saveConfig();
    }
}
