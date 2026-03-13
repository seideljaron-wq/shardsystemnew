package dev.shardsystem;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Registers %shards_amount% for PlaceholderAPI.
 *
 * TAB scoreboard config usage:
 *   ' &#844ad8&l⭐ &fShards: &#844ad8%shards_amount%'
 */
public class ShardsExpansion extends PlaceholderExpansion {

    private final ShardSystem plugin;

    public ShardsExpansion(ShardSystem plugin) {
        this.plugin = plugin;
    }

    /** Identifier = "shards" → placeholders are %shards_<something>% */
    @Override
    public @NotNull String getIdentifier() {
        return "shards";
    }

    @Override
    public @NotNull String getAuthor() {
        return "ShardSystem";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    /** Keep registered even when PlaceholderAPI reloads */
    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "0";

        // %shards_amount% → plain integer, e.g. "150"
        if (params.equalsIgnoreCase("amount")) {
            return String.valueOf(plugin.getShardManager().getShards(player));
        }

        return null; // Unknown placeholder
    }
}
