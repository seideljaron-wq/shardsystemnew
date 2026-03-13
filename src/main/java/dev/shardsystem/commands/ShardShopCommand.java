package dev.shardsystem.commands;

import dev.shardsystem.ShardSystem;
import dev.shardsystem.gui.ShopGUI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ShardShopCommand implements CommandExecutor {

    private final ShardSystem plugin;

    public ShardShopCommand(ShardSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("✗ This command can only be used by players.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            player.openInventory(new ShopGUI(plugin).buildShopGUI());
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "sell"   -> handleSell(player, args);
            case "delete" -> handleDelete(player);
            default       -> player.sendMessage(
                    Component.text("Usage: /shardshop [sell <price>|delete]", NamedTextColor.YELLOW));
        }
        return true;
    }

    // ── Add item ─────────────────────────────────────────────────────────────

    private void handleSell(Player player, String[] args) {
        if (!isShopAdmin(player)) {
            player.sendMessage(Component.text("✗ You don't have permission to add items to the shop.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Component.text("Usage: /shardshop sell <price>", NamedTextColor.YELLOW));
            return;
        }

        int price;
        try {
            price = Integer.parseInt(args[1]);
            if (price <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage(Component.text("✗ Price must be a positive integer.", NamedTextColor.RED));
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            player.sendMessage(Component.text("✗ You must be holding an item to add it to the shop.", NamedTextColor.RED));
            return;
        }

        ItemStack shopItem = hand.clone();
        shopItem.setAmount(1);

        // Add price lore to the SHOP version of the item (display in GUI only)
        ItemMeta meta = shopItem.getItemMeta();
        if (meta != null) {
            List<Component> lore = new ArrayList<>();
            if (meta.lore() != null) lore.addAll(meta.lore());
            // Remove any stale price lore before adding fresh one
            lore.removeIf(line -> PlainTextComponentSerializer.plainText()
                    .serialize(line).startsWith("Price:"));
            lore.add(Component.text("Price: ", NamedTextColor.GRAY)
                    .append(Component.text(price + " Shards", NamedTextColor.LIGHT_PURPLE)));
            meta.lore(lore);
            shopItem.setItemMeta(meta);
        }

        int slot = plugin.getShopManager().addItem(shopItem, price);
        if (slot == -1) {
            player.sendMessage(Component.text("✗ The shard shop is full! Remove items first.", NamedTextColor.RED));
            return;
        }

        String itemName = getItemDisplayName(shopItem);
        player.sendMessage(
            Component.text("✔ Item added to the shard shop ", NamedTextColor.GREEN)
                .append(Component.text("(Price: ", NamedTextColor.GRAY))
                .append(Component.text(price + " Shards", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text(").", NamedTextColor.GRAY))
        );

        // Discord log
        plugin.getDiscordLogger().logItemAdded(player.getName(), itemName, price);
    }

    // ── Remove item ──────────────────────────────────────────────────────────

    private void handleDelete(Player player) {
        if (!isShopAdmin(player)) {
            player.sendMessage(Component.text("✗ You don't have permission to remove items from the shop.", NamedTextColor.RED));
            return;
        }
        if (plugin.getShopManager().getShopItems().isEmpty()) {
            player.sendMessage(Component.text("⚠ The shard shop has no items to remove.", NamedTextColor.YELLOW));
            return;
        }
        player.openInventory(new ShopGUI(plugin).buildDeleteGUI());
        player.sendMessage(Component.text("Click an item to remove it from the shop.", NamedTextColor.YELLOW));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private boolean isShopAdmin(Player player) {
        return player.isOp()
                || player.hasPermission("shards.shop.manage")
                || plugin.getAdminManager().isAdmin(player.getUniqueId());
    }

    private String getItemDisplayName(ItemStack item) {
        if (item == null) return "Unknown";
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }
        String raw = item.getType().name().replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : raw.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                  .append(word.substring(1).toLowerCase()).append(" ");
            }
        }
        return sb.toString().trim();
    }
}
