package dev.shardsystem.managers;

import dev.shardsystem.ShardSystem;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ShopManager {

    private final ShardSystem plugin;
    // slot -> ShopItem
    private final Map<Integer, ShopItem> shopItems = new LinkedHashMap<>();

    public ShopManager(ShardSystem plugin) {
        this.plugin = plugin;
        loadShopItems();
    }

    public static class ShopItem {
        private final ItemStack item;
        private final int price;

        public ShopItem(ItemStack item, int price) {
            this.item = item;
            this.price = price;
        }

        public ItemStack getItem() { return item; }
        public int getPrice() { return price; }
    }

    private void loadShopItems() {
        shopItems.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("shop.items");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                ItemStack item = section.getItemStack(key + ".item");
                int price = section.getInt(key + ".price");
                if (item != null) {
                    shopItems.put(slot, new ShopItem(item, price));
                }
            } catch (NumberFormatException ignored) {}
        }
    }

    public void saveShopItems() {
        // Clear old items
        plugin.getConfig().set("shop.items", null);
        for (Map.Entry<Integer, ShopItem> entry : shopItems.entrySet()) {
            String path = "shop.items." + entry.getKey();
            plugin.getConfig().set(path + ".item", entry.getValue().getItem());
            plugin.getConfig().set(path + ".price", entry.getValue().getPrice());
        }
        plugin.saveConfig();
    }

    public Map<Integer, ShopItem> getShopItems() {
        return shopItems;
    }

    public int addItem(ItemStack item, int price) {
        // Find a free content slot (slots 10-16 in a 27-slot GUI, avoiding borders)
        int[] contentSlots = {10, 11, 12, 13, 14, 15, 16};
        for (int slot : contentSlots) {
            if (!shopItems.containsKey(slot)) {
                shopItems.put(slot, new ShopItem(item, price));
                saveShopItems();
                return slot;
            }
        }
        // Fallback: find any non-border slot
        for (int i = 0; i < 27; i++) {
            if (!isBorderSlot(i) && !shopItems.containsKey(i)) {
                shopItems.put(i, new ShopItem(item, price));
                saveShopItems();
                return i;
            }
        }
        return -1; // Shop is full
    }

    public boolean removeItemAtSlot(int slot) {
        if (shopItems.containsKey(slot)) {
            shopItems.remove(slot);
            saveShopItems();
            return true;
        }
        return false;
    }

    public boolean isBorderSlot(int slot) {
        // 3-row (27-slot) inventory borders: row 0 (0-8), row 2 (18-26), col 0 (0,9,18), col 8 (8,17,26)
        int row = slot / 9;
        int col = slot % 9;
        return row == 0 || row == 2 || col == 0 || col == 8;
    }
}
