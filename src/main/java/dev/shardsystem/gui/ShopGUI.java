package dev.shardsystem.gui;

import dev.shardsystem.ShardSystem;
import dev.shardsystem.managers.ShopManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGUI {

    public static final String SHOP_TITLE = "✦ Shard Shop ✦";
    public static final String CONFIRM_TITLE_PREFIX = "✦ Confirm Purchase ✦";
    public static final String DELETE_TITLE = "✦ Delete Item ✦";

    private final ShardSystem plugin;

    public ShopGUI(ShardSystem plugin) {
        this.plugin = plugin;
    }

    public Inventory buildShopGUI() {
        Inventory inv = Bukkit.createInventory(null, 27,
                Component.text(SHOP_TITLE, NamedTextColor.GOLD, TextDecoration.BOLD));

        // Fill borders with gray glass panes (no name)
        ItemStack border = createBorderPane();
        for (int i = 0; i < 27; i++) {
            if (plugin.getShopManager().isBorderSlot(i)) {
                inv.setItem(i, border);
            }
        }

        // Place shop items
        for (Map.Entry<Integer, ShopManager.ShopItem> entry : plugin.getShopManager().getShopItems().entrySet()) {
            ItemStack displayItem = addPriceLore(entry.getValue().getItem().clone(), entry.getValue().getPrice());
            inv.setItem(entry.getKey(), displayItem);
        }

        return inv;
    }

    public Inventory buildDeleteGUI() {
        Inventory inv = Bukkit.createInventory(null, 27,
                Component.text(DELETE_TITLE, NamedTextColor.RED, TextDecoration.BOLD));

        ItemStack border = createBorderPane();
        for (int i = 0; i < 27; i++) {
            if (plugin.getShopManager().isBorderSlot(i)) {
                inv.setItem(i, border);
            }
        }

        for (Map.Entry<Integer, ShopManager.ShopItem> entry : plugin.getShopManager().getShopItems().entrySet()) {
            ItemStack displayItem = addPriceLore(entry.getValue().getItem().clone(), entry.getValue().getPrice());
            inv.setItem(entry.getKey(), displayItem);
        }

        return inv;
    }

    public Inventory buildConfirmGUI(ItemStack shopItem, int price) {
        Inventory inv = Bukkit.createInventory(null, 27,
                Component.text(CONFIRM_TITLE_PREFIX, NamedTextColor.GOLD, TextDecoration.BOLD));

        // Fill with red glass (cancel) on left side, green glass (confirm) on right side
        ItemStack cancelPane = createColoredPane(Material.RED_STAINED_GLASS_PANE,
                Component.text("✗ Cancel", NamedTextColor.RED));
        ItemStack confirmPane = createColoredPane(Material.GREEN_STAINED_GLASS_PANE,
                Component.text("✔ Confirm Purchase", NamedTextColor.GREEN));

        // Left columns (0-3): red cancel panes
        int[] redSlots = {0, 1, 2, 9, 10, 11, 18, 19, 20};
        for (int slot : redSlots) {
            inv.setItem(slot, cancelPane);
        }

        // Right columns (5-8): green confirm panes
        int[] greenSlots = {6, 7, 8, 15, 16, 17, 24, 25, 26};
        for (int slot : greenSlots) {
            inv.setItem(slot, confirmPane);
        }

        // Center item at slot 13
        ItemStack centerItem = addPriceLore(shopItem.clone(), price);
        inv.setItem(13, centerItem);

        return inv;
    }

    private ItemStack addPriceLore(ItemStack item, int price) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        List<Component> lore = new ArrayList<>();
        if (meta.lore() != null) {
            lore.addAll(meta.lore());
        }
        // Remove any existing price lore to avoid duplicates
        lore.removeIf(line -> {
            String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(line);
            return plain.startsWith("Price:");
        });
        lore.add(Component.text("Price: ", NamedTextColor.GRAY)
                .append(Component.text(price + " Shards", NamedTextColor.LIGHT_PURPLE)));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createBorderPane() {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.empty());
        pane.setItemMeta(meta);
        return pane;
    }

    private ItemStack createColoredPane(Material material, Component name) {
        ItemStack pane = new ItemStack(material);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        pane.setItemMeta(meta);
        return pane;
    }
}
