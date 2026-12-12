# Custom Commands

A Fabric mod that lets you create your own commands from inside the game. Use `/customcommand` to define a new command, and every player on the server can use it right away — no restart required.

Since 1.2 you can also **name commands in Chinese** and run **natural-language commands** straight from chat: type `!give me 10 diamonds` (`!给我10个钻石`) or `!summon an ender dragon` (`!召唤1只末影龙`) and it works.

---

## Features

- Create, edit, delete and rename custom commands in-game — command names support **Chinese characters**
- Changes take effect immediately — no server restart or `/reload`
- **Natural-language chat commands**: say `!给我10个钻石`, `!召唤末影龙`, `!设置时间白天` in chat (prefix-triggered, OP-only by default)
- Built-in Chinese dictionary covering 2000+ items, blocks and entities from the official language files
- Parameter placeholders for player name, UUID, coordinates, dimension and arguments
- Chain multiple commands in one custom command with `;`
- Per-command permission level and per-player cooldown
- Enable / disable a command without deleting it
- Export / import configuration to share or migrate between servers
- Config persists in `config/customcommands.json`

## Supported versions

| Minecraft | File | Java |
|---|---|---|
| 1.20.1 | custom-commands-1.3.0-mc1.20.1.jar | 17+ |
| 1.20.2 | custom-commands-1.3.0-mc1.20.2.jar | 17+ |
| 1.20.4 | custom-commands-1.3.0-mc1.20.4.jar | 17+ |
| 1.20.6 | custom-commands-1.3.0-mc1.20.6.jar | 21+ |

Each build targets exactly one Minecraft version and cannot be mixed.

## Installation

1. Install **Fabric Loader** 0.16.0 or newer for your Minecraft version
2. Install the matching **Fabric API**
3. Put the matching jar into your `mods` folder

## Commands

Management commands require permission level 2 (enable cheats in singleplayer).

| Command | Description |
|---|---|
| `/customcommand create <name> <command>` | Create a new command |
| `/customcommand edit <name> <command>` | Change the content |
| `/customcommand delete <name>` | Delete a command |
| `/customcommand rename <old> <new>` | Rename a command |
| `/customcommand permission <name> <0-4>` | Set required permission |
| `/customcommand cooldown <name> <seconds>` | Set cooldown (0-86400) |
| `/customcommand enable <name>` | Enable |
| `/customcommand disable <name>` | Disable |
| `/customcommand export` | Export to `config/customcommands-export.json` |
| `/customcommand import <file>` | Import from the config folder |
| `/customcommand list` | List all commands |
| `/customcommand info <name>` | Show details |
| `/customcommand natural ...` | Natural-language: toggle / prefix / permission |
| `/customcommand help` | Show help |

Names must be 1-32 characters using **Chinese characters, letters, digits, underscores and hyphens**.

New commands default to permission level 0 (available to everyone), but they execute at permission level 2 internally — so regular players can safely use teleport or give commands that an admin predefined.

## Chinese command names

```
/customcommand create 钻石 give {player} diamond
```

Then `/钻石` gives you a diamond. Chinese names support rename, cooldown, permission and disable like any other command.

## Built-in Chinese vanilla commands

Since 1.3 the mod ships a set of **ready-to-use Chinese commands** — no configuration, no `/customcommand create` needed. They are translated into the matching vanilla command automatically and use the vanilla permission level (OP 2).

| Chinese command | Vanilla equivalent | Example |
|---|---|---|
| `/给 <target> <item> [count]` | `give` | `/给 @s 钻石 10` |
| `/召唤 <entity> [count]` | `summon` | `/召唤 末影龙` |
| `/传送 <x> <y> <z>` | `tp` | `/传送 0 64 0` |
| `/时间 <value>` | `time set` | `/时间 白天` |
| `/天气 <value>` | `weather` | `/天气 下雨` |
| `/游戏模式 <mode> [target]` | `gamemode` | `/游戏模式 创造` |
| `/杀死 <entity>` | `kill` | `/杀死 僵尸` |
| `/清空 [target]` | `clear` | `/清空` |
| `/难度 <value>` | `difficulty` | `/难度 困难` |
| `/效果 <target> <effect> <seconds> [level]` | `effect give` | `/效果 @s 隐身 60` |
| `/附魔 <target> <enchantment> <level>` | `enchant` | `/附魔 @s 锋利 5` |
| `/经验 <amount> [target]` | `xp add` | `/经验 100` |
| `/种子` | `seed` | `/种子` |

Items, entities, effects and enchantments accept Chinese names (2000+ entries) or plain English ids.

## Natural-language commands

Enable as OP:

```
/customcommand natural enable
```

Then type in chat (default prefix `!`):

```
!给我10个钻石          →  give @s diamond 10
!给我一组钻石块        →  give @s diamond_block 64
!召唤1只末影龙         →  summon ender_dragon ~ ~ ~
!召唤三只僵尸          →  summon 3 zombies
!设置时间白天          →  time set day
!下雨                 →  weather rain
!晴天                 →  weather clear
!我要创造             →  gamemode creative @s
!清空背包             →  clear @s
!传送到 0 64 0        →  tp @s 0 64 0
!杀死所有苦力怕        →  kill @e[type=creeper]
!给我隐身             →  effect give @s invisibility 60 0 true
!难度困难             →  difficulty hard
```

Natural-language commands are **OP-only by default** (permission level 2, configurable), and matching messages are not broadcast to public chat.

### Managing natural-language commands

```
/customcommand natural enable            turn on
/customcommand natural disable           turn off
/customcommand natural status            show status
/customcommand natural prefix <text>     set prefix (empty = pure natural-language mode)
/customcommand natural permission <0-4>  set required permission
```

### Supported actions

| Keywords | Vanilla command | Example |
|---|---|---|
| 给 / 给予 / 我要 / 来点 | `give` | 给我10个钻石 |
| 召唤 / 生成 / 刷 | `summon` | 召唤1只末影龙 |
| 传送 / 传送到 | `tp` | 传送到 0 64 0 |
| 清空 | `clear` | 清空背包 |
| 杀死 / 干掉 | `kill` | 杀死所有僵尸 |
| 时间 | `time set` | 设置时间白天 |
| 下雨 / 晴天 / 雷暴 | `weather` | 下雨 |
| 创造 / 生存 / 冒险 / 旁观 | `gamemode` | 我要创造 |
| 和平 / 简单 / 普通 / 困难 | `difficulty` | 难度困难 |
| 隐身 / 加速 / 治疗 / 效果 | `effect` | 给我隐身 |

Quantities support both Arabic and Chinese numerals (一, 二, 三 … 十, 二十, 一百零八); measure words (个/只/颗/组…) are ignored; `一组` = 64, `半组` = 32.

> Pure natural-language mode (`natural prefix ""`) tries to parse every chat message — only matching ones execute and get suppressed, the rest pass through. Higher risk of false positives; enable deliberately.

## Placeholders

| Placeholder | Meaning |
|---|---|
| `{args}` | All arguments |
| `{0}` `{1}` … | Individual arguments |
| `{argcount}` | Number of arguments |
| `{player}` | Executor name |
| `{uuid}` | Executor UUID |
| `{x}` `{y}` `{z}` | Executor position |
| `{dimension}` | Executor dimension |

## Chaining multiple commands

Separate commands with a semicolon `;` — they run in order:

```
/customcommand create kit give {player} bread;give {player} apple;say Kit granted
```

## Examples

Greet the player who runs it:

```
/customcommand create hello say Hello, {player}!
```

Show the given text above the hotbar:

```
/customcommand create msg title {player} actionbar {args}
```

Teleport to spawn, limited to once per 60 seconds per player:

```
/customcommand create spawn tp {player} 0 64 0
/customcommand cooldown spawn 60
```

## Permissions and cooldowns

- `permission 0` — everyone; `1` and above require the matching OP level
- `cooldown N` — a player can only trigger the command once every N seconds; the console and command blocks are not limited
- `disable` only turns the command off temporarily; the definition is kept and `enable` restores it
- Natural-language usage permission is controlled separately via `/customcommand natural permission` (default 2)

## Configuration

Custom commands are stored in:

```
config/customcommands.json
```

Natural-language settings are stored in:

```
config/customcommands-natural.json
```

```json
{
  "enabled": false,
  "prefix": "!",
  "permission": 2
}
```

- Changes apply immediately, no `/reload` or restart required
- Back up `customcommands.json` to back up every custom command
- Migrating between servers: `/customcommand export` then `/customcommand import <file>`
- Importing skips names that already exist, so it never overwrites your current setup

## Building from source

```bash
# Builds for 1.20.1 by default
./gradlew build
```

The output jar lands in `build/libs/`.

To target another version, edit `gradle.properties`:

```properties
minecraft_version=1.20.6
fabric_command_api_version=2.2.24+80f8cf51b0
fabric_message_api_version=6.0.11+a7dc0e41b0
```

| Minecraft | `fabric_command_api_version` | `fabric_message_api_version` |
|---|---|---|
| 1.20.1 | `2.2.14+1802ada577` | `5.1.10+1802ada577` |
| 1.20.2 | `2.2.16+b1792f7da0` | `6.0.2+e3d2bf3fa0` |
| 1.20.4 | `2.2.21+78d798af4f` | `6.0.6+78d798af4f` |
| 1.20.6 | `2.2.24+80f8cf51b0` | `6.0.11+a7dc0e41b0` |

## License

MIT

<!-- ===================== 中文部分（如不需要可整段删除） ===================== -->

---

# 中文说明

一个可以在游戏里自己创建命令的 Fabric 模组。用 `/customcommand` 定义新命令，全服玩家立刻就能使用，不需要重启服务器。

1.2 起支持**中文命令名**和**口语化执行**：在聊天框输入 `!给我10个钻石`、`!召唤1只末影龙` 就能直接生效。

## 功能

- 在游戏内创建、修改、删除、重命名自定义命令——命令名支持**中文**
- 改动立即生效，无需重启或 `/reload`
- **口语化聊天命令**：直接在聊天框说 `!给我10个钻石`、`!召唤末影龙`、`!设置时间白天`（前缀触发，默认仅 OP 可用）
- 内置中文词库，覆盖官方语言文件中的 2000+ 物品、方块和生物
- 支持玩家名、UUID、坐标、维度、参数等占位符
- 一条自定义命令里可用 `;` 串联多条原版命令
- 每条命令可单独设置使用权限和玩家冷却
- 可临时启用 / 禁用，不必删除重建
- 支持导出 / 导入配置，方便分享或换服迁移
- 配置持久化在 `config/customcommands.json`

## 支持版本

| Minecraft | 文件 | Java |
|---|---|---|
| 1.20.1 | custom-commands-1.3.0-mc1.20.1.jar | 17+ |
| 1.20.2 | custom-commands-1.3.0-mc1.20.2.jar | 17+ |
| 1.20.4 | custom-commands-1.3.0-mc1.20.4.jar | 17+ |
| 1.20.6 | custom-commands-1.3.0-mc1.20.6.jar | 21+ |

每个版本是独立构建的 jar，不能混用。

## 安装

1. 安装对应版本的 **Fabric Loader**（0.16.0 或更高）
2. 安装对应版本的 **Fabric API**
3. 把对应版本的 jar 放进 `mods` 文件夹

## 命令一览

管理命令需要 OP 权限等级 2（单人游戏需开启作弊）。

| 命令 | 作用 |
|---|---|
| `/customcommand create <名称> <命令>` | 创建命令 |
| `/customcommand edit <名称> <命令>` | 修改内容 |
| `/customcommand delete <名称>` | 删除 |
| `/customcommand rename <旧> <新>` | 重命名 |
| `/customcommand permission <名称> <0-4>` | 设置使用权限 |
| `/customcommand cooldown <名称> <秒>` | 设置冷却（0-86400） |
| `/customcommand enable <名称>` | 启用 |
| `/customcommand disable <名称>` | 禁用 |
| `/customcommand export` | 导出到 `config/customcommands-export.json` |
| `/customcommand import <文件名>` | 从 config 目录导入 |
| `/customcommand list` | 列出全部命令 |
| `/customcommand info <名称>` | 查看详情 |
| `/customcommand natural ...` | 口语化命令开关 / 前缀 / 权限 |
| `/customcommand help` | 显示帮助 |

名称限 1-32 位，可用**中文、字母、数字、下划线和连字符**。

新建命令默认权限 0（所有人可用），但内部以权限等级 2 执行，所以普通玩家也能安全使用管理员预先定义好的传送、给予类命令。

## 中文命令

命令名支持中文，直接创建即可：

```
/customcommand create 钻石 give {player} diamond
```

之后输入 `/钻石` 就会获得钻石。中文名称同样支持重命名、冷却、权限、禁用等所有管理功能。

## 中文原版命令（开箱即用）

1.3 起内置一批中文命令，**无需配置、无需 `/customcommand` 创建**，会自动翻译成对应原版命令，权限与原版一致（OP 2 级）。

| 中文命令 | 对应原版命令 | 示例 |
|---|---|---|
| `/给 <目标> <物品> [数量]` | `give` | `/给 @s 钻石 10` |
| `/召唤 <生物> [数量]` | `summon` | `/召唤 末影龙` |
| `/传送 <x> <y> <z>` | `tp` | `/传送 0 64 0` |
| `/时间 <值>` | `time set` | `/时间 白天` |
| `/天气 <值>` | `weather` | `/天气 下雨` |
| `/游戏模式 <模式> [目标]` | `gamemode` | `/游戏模式 创造` |
| `/杀死 <生物>` | `kill` | `/杀死 僵尸` |
| `/清空 [目标]` | `clear` | `/清空` |
| `/难度 <值>` | `difficulty` | `/难度 困难` |
| `/效果 <目标> <效果> <秒> [等级]` | `effect give` | `/效果 @s 隐身 60` |
| `/附魔 <目标> <附魔> <等级>` | `enchant` | `/附魔 @s 锋利 5` |
| `/经验 <数量> [目标]` | `xp add` | `/经验 100` |
| `/种子` | `seed` | `/种子` |

物品、生物、效果、附魔支持中文名（2000+ 词条）或英文 id。

## 口语化执行

由 OP 先开启：

```
/customcommand natural enable
```

然后在聊天框输入（默认前缀 `!`）：

```
!给我10个钻石          →  give @s diamond 10
!给我一组钻石块        →  give @s diamond_block 64
!召唤1只末影龙         →  summon ender_dragon ~ ~ ~
!召唤三只僵尸          →  召唤 3 只僵尸
!设置时间白天          →  time set day
!下雨                 →  weather rain
!晴天                 →  weather clear
!我要创造             →  gamemode creative @s
!清空背包             →  clear @s
!传送到 0 64 0        →  tp @s 0 64 0
!杀死所有苦力怕        →  kill @e[type=creeper]
!给我隐身             →  effect give @s invisibility 60 0 true
!难度困难             →  difficulty hard
```

口语命令默认**仅 OP（权限等级 2）可用**，匹配前缀的消息不会广播到公屏。

### 管理口语化命令

```
/customcommand natural enable          开启
/customcommand natural disable         关闭
/customcommand natural status          查看状态
/customcommand natural prefix <字符>    设置前缀（设为空即纯口语模式）
/customcommand natural permission <0-4>  设置使用所需权限
```

### 支持的动作

| 口语关键词 | 原版命令 | 示例 |
|---|---|---|
| 给 / 给予 / 我要 / 来点 | `give` | 给我10个钻石、给我一组苹果 |
| 召唤 / 生成 / 刷 | `summon` | 召唤1只末影龙、刷三只僵尸 |
| 传送 / 传送到 | `tp` | 传送到 0 64 0 |
| 清空 | `clear` | 清空背包 |
| 杀死 / 干掉 | `kill` | 杀死所有僵尸 |
| 时间 | `time set` | 设置时间白天、时间1000 |
| 下雨 / 晴天 / 雷暴 | `weather` | 下雨、晴天 |
| 创造 / 生存 / 冒险 / 旁观 | `gamemode` | 我要创造 |
| 和平 / 简单 / 普通 / 困难 | `difficulty` | 难度困难 |
| 隐身 / 加速 / 治疗 / 效果 | `effect` | 给我隐身、加速10秒 |

数量支持阿拉伯数字和中文数字（一、二、三……十、二十、一百零八），量词（个/只/颗/组等）会自动忽略；`一组`=64、`半组`=32。

> 纯口语模式（`natural prefix ""`）会让所有聊天都尝试解析，匹配成功才执行并取消广播，匹配失败当正常聊天——误触风险较高，按需开启。

## 参数占位符

| 占位符 | 含义 |
|---|---|
| `{args}` | 全部参数 |
| `{0}` `{1}` … | 第 1、2 …… 个参数 |
| `{argcount}` | 参数个数 |
| `{player}` | 执行者名称 |
| `{uuid}` | 执行者 UUID |
| `{x}` `{y}` `{z}` | 执行者坐标 |
| `{dimension}` | 执行者所在维度 |

## 多命令串联

用分号 `;` 分隔，按顺序执行：

```
/customcommand create kit give {player} bread;give {player} apple;say 已发放新手礼包
```

## 示例

```
/customcommand create hello say 你好，{player}！
/customcommand create msg title {player} actionbar {args}
/customcommand create spawn tp {player} 0 64 0
/customcommand cooldown spawn 60
```

## 权限与冷却

- `permission 0`：所有人可用；`1` 起需要对应 OP 等级
- `cooldown N`：同一玩家每 N 秒只能触发一次；控制台和命令方块不受限制
- `disable` 只是临时关闭，配置仍保留，随时 `enable` 恢复
- 口语化命令的使用权限由 `/customcommand natural permission` 单独控制，默认 2

## 配置文件

自定义命令：

```
config/customcommands.json
```

口语化配置：

```
config/customcommands-natural.json
```

```json
{
  "enabled": false,
  "prefix": "!",
  "permission": 2
}
```

- 修改后立即生效，无需重启
- 备份 `customcommands.json` 即可备份全部自定义命令
- 换服迁移：先 `/customcommand export`，再 `/customcommand import <文件名>`
- 导入时同名命令会自动跳过，不会覆盖现有配置

## 从源码构建

```bash
# 默认构建 1.20.1
./gradlew build
```

产物在 `build/libs/`。切换版本改 `gradle.properties`，对应版本号见英文版表格。

## 许可证

MIT
