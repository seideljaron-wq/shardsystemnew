package dev.shardsystem.managers;

import dev.shardsystem.ShardSystem;
import org.bukkit.Bukkit;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Sends embed log messages to a Discord webhook asynchronously.
 */
public class DiscordLogger {

    private final ShardSystem plugin;

    // Embed colors (decimal)
    private static final int COLOR_GREEN  = 0x57F287; // purchase / give
    private static final int COLOR_RED    = 0xED4245; // remove / delete
    private static final int COLOR_BLUE   = 0x5865F2; // admin change
    private static final int COLOR_YELLOW = 0xFEE75C; // shop manage

    public DiscordLogger(ShardSystem plugin) {
        this.plugin = plugin;
    }

    // ── Public log methods ──────────────────────────────────────────────────

    public void logShardsGiven(String giverName, String targetName, int amount, int newBalance) {
        sendEmbed(
            COLOR_GREEN,
            "💎 Shards Given",
            String.format("**%s** gave **%d Shards** to **%s**", giverName, amount, targetName),
            new Field("New Balance", targetName + " now has **" + newBalance + " Shards**", false)
        );
    }

    public void logPurchase(String playerName, String itemName, int price, int remainingBalance) {
        sendEmbed(
            COLOR_GREEN,
            "🛒 Shop Purchase",
            String.format("**%s** bought **%s** for **%d Shards**", playerName, itemName, price),
            new Field("Remaining Balance", remainingBalance + " Shards", false)
        );
    }

    public void logItemAdded(String adminName, String itemName, int price) {
        sendEmbed(
            COLOR_YELLOW,
            "➕ Shop Item Added",
            String.format("**%s** added **%s** to the shop", adminName, itemName),
            new Field("Price", price + " Shards", true)
        );
    }

    public void logItemRemoved(String adminName, String itemName) {
        sendEmbed(
            COLOR_RED,
            "➖ Shop Item Removed",
            String.format("**%s** removed **%s** from the shop", adminName, itemName),
            null
        );
    }

    public void logAdminAdded(String executorName, String targetName) {
        sendEmbed(
            COLOR_BLUE,
            "🔑 Shard Admin Added",
            String.format("**%s** was granted **Shard Admin** by **%s**", targetName, executorName),
            null
        );
    }

    public void logAdminRemoved(String executorName, String targetName) {
        sendEmbed(
            COLOR_RED,
            "🔒 Shard Admin Removed",
            String.format("**%s**'s Shard Admin status was revoked by **%s**", targetName, executorName),
            null
        );
    }

    // ── Internal helpers ────────────────────────────────────────────────────

    private record Field(String name, String value, boolean inline) {}

    private void sendEmbed(int color, String title, String description, Field field) {
        String webhookUrl = plugin.getConfig().getString("discord-webhook-url", "");
        if (webhookUrl.isEmpty() || webhookUrl.equals("YOUR_WEBHOOK_URL_HERE")) return;

        // Build JSON manually to avoid extra dependencies
        StringBuilder fieldJson = new StringBuilder();
        if (field != null) {
            fieldJson.append(",\"fields\":[{")
                .append("\"name\":\"").append(escape(field.name())).append("\",")
                .append("\"value\":\"").append(escape(field.value())).append("\",")
                .append("\"inline\":").append(field.inline())
                .append("}]");
        }

        String timestamp = Instant.now().toString();
        String json = "{\"embeds\":[{"
            + "\"title\":\"" + escape(title) + "\","
            + "\"description\":\"" + escape(description) + "\","
            + "\"color\":" + color + ","
            + "\"timestamp\":\"" + timestamp + "\","
            + "\"footer\":{\"text\":\"ShardSystem\"}"
            + fieldJson
            + "}]}";

        final String finalUrl = webhookUrl;
        final String finalJson = json;

        // Run async so we never block the main thread
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                URL url = new URL(finalUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "ShardSystem-Plugin");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(finalJson.getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code != 200 && code != 204) {
                    plugin.getLogger().warning("[Discord] Webhook returned HTTP " + code);
                }
                conn.disconnect();
            } catch (Exception e) {
                plugin.getLogger().warning("[Discord] Failed to send webhook: " + e.getMessage());
            }
        });
    }

    /** Escape special JSON characters */
    private String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
