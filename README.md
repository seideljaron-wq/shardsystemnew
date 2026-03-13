# ShardSystem

A custom shard currency plugin for Paper/Spigot 1.20+ servers.

## Features

- 💎 Custom **Shards** currency stored via Minecraft's Scoreboard system
- 🛒 GUI-based **Shard Shop** with confirmation dialogs
- 🔑 **Shard Admin** system with UUID-based persistence
- 🔄 Full **TAB Plugin** scoreboard compatibility
- 💾 All shop items persist across server restarts

## Requirements

- Java 17+
- Paper or Spigot 1.20+
- Maven (to build from source)

## Building from Source

```bash
git clone https://github.com/YOUR_USERNAME/ShardSystem.git
cd ShardSystem
mvn clean package
```

The compiled `.jar` will be in `target/ShardSystem-1.0.0.jar`.

## Installation

1. Drop `ShardSystem-1.0.0.jar` into your server's `plugins/` folder.
2. Restart your server.
3. The plugin will generate `plugins/ShardSystem/config.yml` automatically.

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/shard-admin add <player>` | Add a Shard Admin | `shards.admin` / OP |
| `/shard-admin remove <player>` | Remove a Shard Admin | `shards.admin` / OP |
| `/shard-give <player> <amount>` | Give shards to a player | `shards.give` / Shard Admin |
| `/shardshop` | Open the Shard Shop | Everyone |
| `/shardshop sell <price>` | Add held item to shop | `shards.shop.manage` / Shard Admin |
| `/shardshop delete` | Remove an item from the shop | `shards.shop.manage` / Shard Admin |

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `shards.admin` | OP | Manage shard admins |
| `shards.give` | OP | Give shards to players |
| `shards.shop.manage` | OP | Add/remove shop items |

## Config

```yaml
# plugins/ShardSystem/config.yml

admins:
  - "uuid-here"

shop:
  items:
    10:
      item: ...  # serialized ItemStack
      price: 50
```

## TAB Plugin Compatibility

ShardSystem uses the **main scoreboard** (`Bukkit.getScoreboardManager().getMainScoreboard()`), which is the same scoreboard TAB reads from. The objective `shards` (type: DUMMY) will be available for TAB's placeholder system automatically.

## Messages

All messages use Adventure Component colors:
- ✔ **Green** = Success
- ✗ **Red** = Error / Denied
- 💜 **Light Purple** = Shard amounts
- ⚠ **Yellow** = Warnings / Usage hints

## License

MIT License — feel free to fork and modify!
