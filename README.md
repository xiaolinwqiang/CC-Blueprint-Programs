<p align="center">
  <img src="docs/assets/terminal.svg" width="156" alt="电脑与蓝图纸卷">
</p>

<h1 align="center">CC 程序蓝图</h1>

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/xiaolinwqiang/CC-Blueprint-Programs/build.yml?branch=main&amp;label=CI" alt="构建与测试"></a>
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="https://img.shields.io/badge/NeoForge-1.21.1-305e83" alt="NeoForge for Minecraft 1.21.1"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-42714b" alt="MIT"></a>
</p>

**CC Blueprint Programs** 可以把 CC:Tweaked 电脑里的程序和建筑一起保存到一份 `.nbt` 蓝图中。支持机械动力（Create）静态建筑、蓝图大炮和 Sable Photomancy 物理结构。

用普通蓝图跨存档搬迁时，电脑方块能复制过去，程序却留在了原存档里。用 `/ccbp` 导出时，模组会把本机文件、标签和开关状态写进蓝图。放置时按位置还原，即使两台电脑同名，也各有一块独立的硬盘。

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="docs/assets/download.svg" width="144" alt="下载模组"></a>
  <a href="https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt"><img src="docs/assets/example.svg" width="144" alt="示例蓝图"></a>
  <a href="docs/usage.zh-CN.md"><img src="docs/assets/guide.svg" width="144" alt="使用指南"></a>
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/issues"><img src="docs/assets/issues.svg" width="144" alt="问题反馈"></a>
</p>

<p align="center">
  <a href="README.en.md">English</a> · <a href="#试放两台同名电脑">快速上手</a> · <a href="CONTRIBUTING.md">构建与贡献</a>
</p>

## 安装

将 [预发行版 JAR](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases/download/v0.1.0-alpha.1/cc-blueprint-programs-0.1.0-alpha.1.jar) 和所需依赖放进游戏实例的 `mods/`。下表列出已测试的版本。**试用示例只需基础环境、Create 和本模组**。两种蓝图方案可同时安装，多人游戏建议服务端和客户端保持一致。

| 用途 | 需要安装 |
| --- | --- |
| 基础环境 | Minecraft Java 1.21.1、Java 21、NeoForge 21.1.248、[CC:Tweaked 1.120.2](https://modrinth.com/mod/gu7yAYhd/version/1ewzHZYg) |
| 静态建筑、蓝图大炮和示例 | [Create 6.0.10](https://modrinth.com/mod/LNytGWDc/version/UjX6dr61) |
| 可移动的物理结构 | [Sable 2.0.6](https://modrinth.com/mod/T9PomCSv/version/fg9dTRz9)、[Sable Photomancy 1.0.1](https://modrinth.com/mod/hNGBYvQN/version/hwxjOCxE)、[LDLib2 2.2.38.a](https://modrinth.com/mod/B1CBVXHX/version/GxTKOEhs) |

## 试放两台同名电脑

在新的创造模式存档里找一块平地。命令限单人存档所有者或 4 级管理员玩家使用。将 [lab.nbt](https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt) 放入存档目录下的 `cc_blueprints/`，没有就新建。多人服由管理员放到服务端世界目录下。

```mcfunction
/ccbp inspect lab
```

应显示 **2 台电脑、4 个文件、导出时 1 台开机**。`inspect` 只校验文件，无法判断程序是否可信。检查[示例脚本](examples/startup.lua)后，面向北方（Z 负方向），确认前方有空地，站在原地逐行执行。

```mcfunction
/ccbp place lab ~1 ~ ~-8
/ccbp place lab ~-8 ~ ~-8 restore
```

右前方的两台电脑默认关机。左前方使用了 `restore`，只有导出时开着的左机启动。右键点击监视器**下方的电脑**即可开机。两台电脑都叫 `Motor`，同一份启动脚本从各自的 `role.txt` 读出不同岗位，左屏显示 `SORTER`（分拣），右屏显示 `PUMP`（水泵）。示例只显示岗位和编号，不控制机器。

## 迁移自己的建筑

- **导出前备份存档并暂停写入。** 蓝图包含完整的本机硬盘。分享前检查隐藏文件、设置、日志、密码和其他方块数据。仅对可信蓝图使用 `restore`，开机后会重新运行启动脚本。
- 仅迁移普通电脑和高级电脑的本机盘。结构里有海龟或命令电脑时会拒绝导出。外接盘需另行准备。旧图缺少程序时，需要从源存档重新导出。
- 新编号由目标存档分配。脚本里写死的编号、频道和配对记录保持原值，复制多套设备后应隔离网络并重新配对。大型蓝图可能使服务器短暂停顿，放置失败可能残留方块。

[导出与跨存档复制](docs/usage.zh-CN.md#导出与跨存档复制) · [蓝图大炮](docs/usage.zh-CN.md#用机械动力蓝图大炮打印) · [限制与排查](docs/usage.zh-CN.md#限制与排查) · [Lua 编写建议](docs/usage.zh-CN.md#lua-程序编写建议) · [实现说明](docs/implementation.zh-CN.md)

由 [xiaolinwqiang](https://github.com/xiaolinwqiang) 开发，按 [MIT 许可证](LICENSE) 发布。另见[第三方声明](NOTICE)。
