package dev.shardsystem.listeners;

import dev.shardsystem.ShardSystem;
import dev.shardsystem.gui.ShopGUI;
import dev.shardsystem.managers.ShopManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GUIClickListener implements Listener {

    private final ShardSystem plugin;

    public GUIClickListener(ShardSystem plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Component titleComponent = event.getView().title();
        String title = PlainTextComponentSerializer.plainText().serialize(titleComponent);

        if (title.equals(ShopGUI.SHOP_TITLE)) {
            event.setCancelled(true);
            handleShopClick(player, event.getRawSlot(), event.getCurrentItem());
        } else if (title.equals(ShopGUI.CONFIRM_TITLE_PREFIX)) {
            event.setCancelled(true);
            handleConfirmClick(player, event.getRawSlot(), event.getInventory());
        } else if (title.equals(ShopGUI.DELETE_TITLE)) {
            event.setCancelled(true);
            handleDeleteClick(player, event.getRawSlot(), event.getCurrentItem());
        }
    }

    // ── Shop main view ───────────────────────────────────────────────────────

    private void handleShopClick(Player player, int slot, ItemStack clicked) {
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        ShopManager.ShopItem shopItem = plugin.getShopManager().getShopItems().get(slot);
        if (shopItem == null) return;

        // Remember which shop slot the player is buying from
        player.setMetadata("shard_confirm_slot",
                new org.bukkit.metadata.FixedMetadataValue(plugin, slot));

        ShopGUI gui = new ShopGUI(plugin);
        player.openInventory(gui.buildConfirmGUI(shopItem.getItem(), shopItem.getPrice()));
    }

    // ── Confirmation view ────────────────────────────────────────────────────

    private void handleConfirmClick(Player player, int slot, Inventory inv) {
        ItemStack clicked = inv.getItem(slot);
        if (clicked == null) return;

        if (clicked.getType() == Material.GREEN_STAINED_GLASS_PANE) {
            // ── Confirm ──
            if (!player.hasMetadata("shard_confirm_slot")) {
                player.closeInventory();
                return;
            }

            int shopSlot = (int) player.getMetadata("shard_confirm_slot").get(0).value();
            player.removeMetadata("shard_confirm_slot", plugin);

            ShopManager.ShopItem shopItem = plugin.getShopManager().getShopItems().get(shopSlot);
            if (shopItem == null) {
                player.closeInventory();
                return;
            }

            // Balance check
            if (!plugin.getShardManager().hasShards(player, shopItem.getPrice())) {
                player.sendMessage(Component.text("✗ You don't have enough shards.", NamedTextColor.RED));
                player.closeInventory();
                return;
            }

            // Deduct shards
            plugin.getShardManager().removeShards(player, shopItem.getPrice());
            int remaining = plugin.getShardManager().getShards(player);

            // Give item WITHOUT the price lore
            ItemStack giveItem = stripPriceLore(shopItem.getItem().clone());
            player.getInventory().addItem(giveItem);

            // Chat message
            player.sendMessage(
                Component.text("✔ Purchase successful! ", NamedTextColor.GREEN)
                    .append(Component.text("You spent ", NamedTextColor.GRAY))
                    .append(Component.text(shopItem.getPrice() + " Shards", NamedTextColor.LIGHT_PURPLE))
                    .append(Component.text(". Balance: ", NamedTextColor.GRAY))
                    .append(Component.text(remaining + " Shards", NamedTextColor.LIGHT_PURPLE))
                    .append(Component.text(".", NamedTextColor.GRAY))
            );

            // Discord log
            String itemName = getItemDisplayName(giveItem);
            plugin.getDiscordLogger().logPurchase(
                    player.getName(), itemName, shopItem.getPrice(), remaining);

            player.closeInventory();

        } else if (clicked.getType() == Material.RED_STAINED_GLASS_PANE) {
            // ── Cancel ── go back to shop
            player.removeMetadata("shard_confirm_slot", plugin);
            ShopGUI gui = new ShopGUI(plugin);
            player.openInventory(gui.buildShopGUI());
        }
    }

    // ── Delete view ──────────────────────────────────────────────────────────

    private void handleDeleteClick(Player player, int slot, ItemStack clicked) {
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;

        String itemName = getItemDisplayName(clicked);

        if (plugin.getShopManager().removeItemAtSlot(slot)) {
            player.sendMessage(Component.text("✔ Item removed from the shard shop.", NamedTextColor.GREEN));

            // Discord log
            plugin.getDiscordLogger().logItemRemoved(player.getName(), itemName);

            // Refresh delete GUI
            ShopGUI gui = new ShopGUI(plugin);
            player.openInventory(gui.buildDeleteGUI());
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Returns a clone of the item with any "Price: X Shards" lore line removed.
     * The original stored in the shop is NOT affected.
     */
    private ItemStack stripPriceLore(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null || meta.lore() == null) return item;

        List<Component> cleaned = new ArrayList<>();
        for (Component line : meta.lore()) {
            String plain = PlainTextComponentSerializer.plainText().serialize(line);
            if (!plain.startsWith("Price:")) {
                cleaned.add(line);
            }
        }
        meta.lore(cleaned);
        item.setItemMeta(meta);
        return item;
    }

    /** Gets a human-readable display name for an item (custom name or material name). */
    private String getItemDisplayName(ItemStack item) {
        if (item == null) return "Unknown";
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }
        // Fallback: "DIAMOND_SWORD" → "Diamond Sword"
        String raw = item.getType().name().replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : raw.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                  .append(word.substring(1).toLowerCase())
                  .append(" ");
            }
        }
        return sb.toString().trim();
    }
}
