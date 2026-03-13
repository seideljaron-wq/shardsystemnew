package dev.shardsystem.commands;

import dev.shardsystem.ShardSystem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShardGiveCommand implements CommandExecutor {

    private final ShardSystem plugin;

    public ShardGiveCommand(ShardSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean isConsole   = !(sender instanceof Player);
        boolean isOp        = !isConsole && ((Player) sender).isOp();
        boolean hasPerm     = !isConsole && sender.hasPermission("shards.give");
        boolean isShardAdmin = !isConsole && plugin.getAdminManager().isAdmin(((Player) sender).getUniqueId());

        if (!isConsole && !isOp && !hasPerm && !isShardAdmin) {
            sender.sendMessage(Component.text("✗ You don't have permission to give shards.", NamedTextColor.RED));
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage(Component.text("Usage: /shard-give <player> <amount>", NamedTextColor.YELLOW));
            return true;
        }

        String targetName = args[0];
        int amount;
        try {
            amount = Integer.parseInt(args[1]);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("✗ Amount must be a positive integer.", NamedTextColor.RED));
            return true;
        }

        // Resolve target (online first, then offline)
        Player onlineTarget = Bukkit.getPlayerExact(targetName);
        OfflinePlayer recipient = onlineTarget;

        if (recipient == null) {
            @SuppressWarnings("deprecation")
            OfflinePlayer op = Bukkit.getOfflinePlayer(targetName);
            if (op.hasPlayedBefore()) recipient = op;
        }

        if (recipient == null) {
            sender.sendMessage(Component.text("✗ Player '" + targetName + "' not found.", NamedTextColor.RED));
            return true;
        }

        String recipientName = recipient.getName() != null ? recipient.getName() : targetName;
        String giverName     = isConsole ? "Console" : sender.getName();

        plugin.getShardManager().addShards(recipient, amount);
        int newBalance = plugin.getShardManager().getShards(recipient);

        // Feedback to sender
        sender.sendMessage(
            Component.text("✔ Given ", NamedTextColor.GREEN)
                .append(Component.text(amount + " Shards", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text(" to ", NamedTextColor.GREEN))
                .append(Component.text(recipientName, NamedTextColor.AQUA))
                .append(Component.text(". New balance: ", NamedTextColor.GRAY))
                .append(Component.text(newBalance + " Shards", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text(".", NamedTextColor.GRAY))
        );

        // Notify online player
        if (onlineTarget != null) {
            onlineTarget.sendMessage(
                Component.text("✔ You received ", NamedTextColor.GREEN)
                    .append(Component.text(String.valueOf(amount), NamedTextColor.LIGHT_PURPLE))
                    .append(Component.text(" Shards", NamedTextColor.GREEN))
                    .append(Component.text("!", NamedTextColor.GREEN))
            );
        }

        // Discord log
        plugin.getDiscordLogger().logShardsGiven(giverName, recipientName, amount, newBalance);

        return true;
    }
}
