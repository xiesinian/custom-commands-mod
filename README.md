# Custom Commands

一个可以自己创建命令的 Fabric 模组（全局通用）。

你可以在游戏里用 `/customcommand` 直接造新命令，造好后全服玩家都能用，重启也不丢失。

1.2 起支持**中文命令名**和**口语化执行**：在聊天框输入 `!给我10个钻石`、`!召唤1只末影龙` 就能直接生效。

## 支持的版本

| Minecraft | 下载文件 | Java |
|---|---|---|
| 1.20.1 | `dist/custom-commands-1.3.0-mc1.20.1.jar` | 17+ |
| 1.20.2 | `dist/custom-commands-1.3.0-mc1.20.2.jar` | 17+ |
| 1.20.4 | `dist/custom-commands-1.3.0-mc1.20.4.jar` | 17+ |
| 1.20.6 | `dist/custom-commands-1.3.0-mc1.20.6.jar` | 21+ |

每个版本是独立构建的 jar，不能混用。

## 安装

1. 安装对应版本的 **Fabric Loader**（≥ 0.16.0）
2. 安装对应版本的 **Fabric API**
3. 把对应版本的 jar 放进 `mods` 文件夹

## 创建命令

管理命令需要 **OP 权限等级 2**（单人游戏需开启作弊）。

```text
/customcommand create <名称> <命令内容>    创建
/customcommand edit <名称> <命令内容>      修改内容
/customcommand delete <名称>               删除
/customcommand rename <旧名称> <新名称>    重命名
/customcommand permission <名称> <0-4>     设置使用权限
/customcommand cooldown <名称> <秒>        设置冷却（0-86400）
/customcommand enable <名称>               启用
/customcommand disable <名称>              禁用
/customcommand export                      导出到 config/customcommands-export.json
/customcommand import <文件名>             从 config 目录导入
/customcommand list                        列出全部命令
/customcommand info <名称>                 查看详情
/customcommand natural ...                 口语化命令开关 / 前缀 / 权限
/customcommand help                        显示帮助
```

名称限制：1-32 位，可用**中文、字母、数字、下划线和连字符**。

新建的命令默认**权限 0**（所有人可用），但命令内部以**权限等级 2** 执行，所以普通玩家也能使用管理员预先定义好的传送、给予类命令。

## 中文命令

命令名支持中文，直接创建即可：

```text
/customcommand create 钻石 give {player} diamond
```

之后输入 `/钻石` 就会获得钻石。中文名称同样支持重命名、冷却、权限、禁用等所有管理功能。

## 中文原版命令（开箱即用）

1.3 起模组内置了一批中文命令，**不需要任何配置、也不需要用 `/customcommand` 创建**，装上就能用。它们会自动翻译成对应的原版命令，权限与原版一致（OP 等级 2）。

| 中文命令 | 对应原版命令 | 示例 |
|---|---|---|
| `/给 <目标> <物品> [数量]` | `give` | `/给 @s 钻石 10`、`/给 @a 苹果` |
| `/召唤 <生物> [数量]` | `summon` | `/召唤 末影龙`、`/召唤 僵尸 3` |
| `/传送 <x> <y> <z>` | `tp` | `/传送 0 64 0` |
| `/时间 <值>` | `time set` | `/时间 白天`、`/时间 夜晚`、`/时间 1000` |
| `/天气 <值>` | `weather` | `/天气 下雨`、`/天气 晴天`、`/天气 雷暴` |
| `/游戏模式 <模式> [目标]` | `gamemode` | `/游戏模式 创造`、`/游戏模式 生存 Steve` |
| `/杀死 <生物>` | `kill` | `/杀死 僵尸` |
| `/清空 [目标]` | `clear` | `/清空`、`/清空 Steve` |
| `/难度 <值>` | `difficulty` | `/难度 困难` |
| `/效果 <目标> <效果> <秒> [等级]` | `effect give` | `/效果 @s 隐身 60`、`/效果 @s 速度 30 2` |
| `/附魔 <目标> <附魔> <等级>` | `enchant` | `/附魔 @s 锋利 5` |
| `/经验 <数量> [目标]` | `xp add` | `/经验 100`、`/经验 30 Steve` |
| `/种子` | `seed` | `/种子` |

物品、生物、效果、附魔都可以直接写中文（内置 2000+ 词条），也可以写英文 id（如 `/给 @s diamond 10`）。目标支持 `@s`、`@a`、`@p` 和玩家名。

## 口语化执行

1.2 起可以用中文口语直接触发原版命令，需要先由 OP 开启：

```text
/customcommand natural enable
```

然后在聊天框输入（默认前缀 `!`）：

```text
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

```text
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

命令内容里可以使用占位符，执行时按调用者信息替换：

| 占位符 | 含义 |
|---|---|
| `{args}` | 命令后面的全部参数 |
| `{0}` `{1}` … | 第 1、2 …… 个参数 |
| `{argcount}` | 参数个数 |
| `{player}` | 执行者名称 |
| `{uuid}` | 执行者 UUID |
| `{x}` `{y}` `{z}` | 执行者坐标 |
| `{dimension}` | 执行者所在维度 |

## 多命令串联

用分号 `;` 分隔多条命令，会按顺序依次执行：

```text
/customcommand create kit give {player} bread;give {player} apple;say 已发放新手礼包
```

## 示例

打个招呼：

```text
/customcommand create hello say 你好，{player}！
```

之后输入 `/hello` 即可。

带参数的私聊：

```text
/customcommand create msg title {player} actionbar {args}
```

输入 `/msg 欢迎回来`，屏幕物品栏上方会显示"欢迎回来"。

限时传送点（带 60 秒冷却）：

```text
/customcommand create spawn tp {player} 0 64 0
/customcommand cooldown spawn 60
```

## 权限与冷却

- `permission 0`：所有人可用；`1` 起需要对应 OP 等级。
- `cooldown N`：同一玩家 N 秒内只能触发一次；控制台和命令方块不受限制。
- `disable` 只是临时关闭，配置仍然保留，随时 `enable` 恢复。
- 口语化命令的使用权限单独由 `/customcommand natural permission` 控制，默认 2。

## 配置文件

自定义命令保存在：

```text
config/customcommands.json
```

口语化功能的配置保存在：

```text
config/customcommands-natural.json
```

```json
{
  "enabled": false,
  "prefix": "!",
  "permission": 2
}
```

- 修改命令配置后**立即生效**，无需 `/reload` 或重启
- 备份 `customcommands.json` 即可备份全部自定义命令
- 旧版本配置会自动兼容，缺失字段自动补默认值

导出/导入用于分享或换服迁移：

```text
/customcommand export
/customcommand import customcommands-export.json
```

导入时如果遇到同名命令会自动跳过，不会覆盖现有配置。

## 从源码构建

```bash
# 默认构建 1.20.1
./gradlew build
```

产物在 `build/libs/`。

切换目标版本请改 `gradle.properties`：

```properties
minecraft_version=1.20.6
fabric_command_api_version=2.2.24+80f8cf51b0
fabric_message_api_version=6.0.11+a7dc0e41b0
```

各版本对应的模块版本：

| Minecraft | `fabric_command_api_version` | `fabric_message_api_version` |
|---|---|---|
| 1.20.1 | `2.2.14+1802ada577` | `5.1.10+1802ada577` |
| 1.20.2 | `2.2.16+b1792f7da0` | `6.0.2+e3d2bf3fa0` |
| 1.20.4 | `2.2.21+78d798af4f` | `6.0.6+78d798af4f` |
| 1.20.6 | `2.2.24+80f8cf51b0` | `6.0.11+a7dc0e41b0` |

## 许可证

MIT
