# Custom Commands

一个可以自己创建命令的 Fabric 模组（全局通用）。

你可以在游戏里用 `/customcommand` 直接造新命令，造好后全服玩家都能用，重启也不丢失。

## 支持的版本

| Minecraft | 下载文件 | Java |
|---|---|---|
| 1.20.1 | `dist/custom-commands-1.1.0-mc1.20.1.jar` | 17+ |
| 1.20.2 | `dist/custom-commands-1.1.0-mc1.20.2.jar` | 17+ |
| 1.20.4 | `dist/custom-commands-1.1.0-mc1.20.4.jar` | 17+ |
| 1.20.6 | `dist/custom-commands-1.1.0-mc1.20.6.jar` | 21+ |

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
/customcommand help                        显示帮助
```

名称限制：1-32 位，只能用**小写字母、数字、下划线和连字符**。

新建的命令默认**权限 0**（所有人可用），但命令内部以**权限等级 2** 执行，所以普通玩家也能使用管理员预先定义好的传送、给予类命令。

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

## 配置文件

所有命令保存在：

```text
config/customcommands.json
```

- 修改后**立即生效**，无需 `/reload` 或重启
- 备份这个文件即可备份全部自定义命令
- 升级到 1.1.0 时旧配置会自动兼容，缺失字段自动补默认值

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
```

各版本对应的命令模块版本：

| Minecraft | `fabric_command_api_version` |
|---|---|
| 1.20.1 | `2.2.14+1802ada577` |
| 1.20.2 | `2.2.16+b1792f7da0` |
| 1.20.4 | `2.2.21+78d798af4f` |
| 1.20.6 | `2.2.24+80f8cf51b0` |

## 许可证

MIT
