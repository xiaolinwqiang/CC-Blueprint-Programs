<p align="center">
  <img src="docs/assets/terminal.svg" height="112" alt="电脑与蓝图纸卷">
</p>

<h1 align="center">CC 程序蓝图</h1>

<p align="center">
  <a href="#安装"><img src="https://img.shields.io/badge/MC_1.21.1-NeoForge-305e83" alt="Minecraft 1.21.1 · NeoForge"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-5a586c" alt="MIT"></a>
</p>

**CC Blueprint Programs** 用 `/ccbp` 把 CC:Tweaked 电脑的程序和建筑一起导出。在新存档放置蓝图后，即使两台电脑同名，也能各自读到原来的文件。

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="docs/assets/download.svg" width="126" alt="下载模组"></a>
  <a href="#试放两台同名电脑"><img src="docs/assets/example.svg" width="126" alt="试放示例"></a>
</p>

<p align="center">
  <a href="README.en.md">English</a> · <a href="#安装">安装</a> · <a href="docs/usage.zh-CN.md">使用指南</a> · <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/issues">问题反馈</a>
</p>

## 安装

使用 Minecraft 1.21.1 和 Java 21，按下表安装 NeoForge。从[发布页](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases)下载模组 JAR，与 CC:Tweaked 和所选蓝图模组一起放入实例的 `mods/`。

| 组件 | 实测版本 |
| --- | --- |
| NeoForge | 21.1.248 |
| CC:Tweaked | [1.120.2](https://modrinth.com/mod/gu7yAYhd/version/1ewzHZYg) |
| 机械动力（Create） | [6.0.10](https://modrinth.com/mod/LNytGWDc/version/UjX6dr61) |
| Sable 物理结构 | [Sable 2.0.6](https://modrinth.com/mod/T9PomCSv/version/fg9dTRz9)、[Sable Photomancy 1.0.1](https://modrinth.com/mod/hNGBYvQN/version/hwxjOCxE)、[LDLib2 2.2.38.a](https://modrinth.com/mod/B1CBVXHX/version/GxTKOEhs) |

**运行示例**只需本模组、CC:Tweaked 和 Create。静态建筑与蓝图加农炮用 Create，移动结构用表中最后一行的三个模组。两种方案可共存，多人游戏建议两端配置一致。

## 试放两台同名电脑

示例中的两台电脑都叫 `Motor`。开机后，左屏应显示 **SORTER（分拣）**，右屏应显示 **PUMP（水泵）**。

1. 新建创造模式存档，把 [lab.nbt](https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt) 放入存档的 `cc_blueprints/` 目录，没有就新建。多人游戏由管理员把文件放入服务端世界目录。
2. 以单人存档所有者或 4 级管理员玩家的身份检查蓝图。结果应显示 **2 台电脑、4 个文件、导出时 1 台开机**。

   ```mcfunction
   /ccbp inspect lab
   ```

3. 阅读[示例脚本](examples/startup.lua)，在平地上面向北方（Z 负方向），确认右前方有空地，再放置蓝图。

   ```mcfunction
   /ccbp place lab ~1 ~ ~-8
   ```

4. **两台电脑默认关机。** 分别右键点击监视器下方的电脑开机。同一份启动脚本会读取各自硬盘里的 `role.txt`，显示不同的岗位和编号。示例不控制机器。

> `inspect` 检查蓝图的完整性，无法判断程序是否可信。仅对可信蓝图使用[恢复开机](docs/usage.zh-CN.md#对比开机状态)功能，它会重新运行启动脚本。

[迁移自己的建筑](#迁移自己的建筑) · [蓝图加农炮](docs/usage.zh-CN.md#用机械动力蓝图加农炮打印) · [Sable 物理结构](docs/usage.zh-CN.md#导出-sable-物理结构) · [限制与排查](docs/usage.zh-CN.md#限制与排查)

## 迁移自己的建筑

普通蓝图可以复制电脑方块，程序却可能留在源存档里。用 `/ccbp` 导出时，电脑的本机文件、标签和开关状态会随建筑写入同一份 `.nbt` 文件。放置时按电脑在结构中的位置还原。

| 操作 | 说明 |
| --- | --- |
| 选区 | 选区内至少要有一台普通电脑或高级电脑。海龟或命令电脑会阻止导出，外接盘需另行准备。 |
| 导出 | 备份存档并暂停写入，再按[导出指南](docs/usage.zh-CN.md#导出与跨存档复制)选取建筑的两个对角。缺少程序的旧图需要从源存档重新导出。 |
| 复制 | 把蓝图复制到目标存档的 `cc_blueprints/` 目录。蓝图包含整个本机盘，分享前请检查隐藏文件、设置、日志、密码和其他方块数据。 |
| 放置 | 在目标存档中检查蓝图，确认落点有空地再放置。目标存档会为电脑分配新编号。 |
| 配对 | 脚本中的固定编号、频道和配对记录仍是原值。复制多套设备时请隔离网络，逐套配对。 |

大型蓝图可能使服务器短暂停顿。放置失败后请检查现场是否残留方块。

[开发与贡献指南](CONTRIBUTING.md)

## 许可与致谢

本项目采用 [MIT 许可证](LICENSE)。版权与第三方依赖说明见 [NOTICE](NOTICE)。

- 作者：xiaolinwqiang
- AI 辅助开发
- 基于 [NeoForge](https://neoforged.net/) 和 [CC:Tweaked](https://modrinth.com/mod/gu7yAYhd) 构建，支持 [Create](https://github.com/Creators-of-Create/Create) 和 [Sable Photomancy](https://modrinth.com/mod/hNGBYvQN)。
- 感谢 CC:Tweaked、Create、[Sable](https://modrinth.com/mod/T9PomCSv)、Sable Photomancy 与 [LDLib2](https://modrinth.com/mod/B1CBVXHX) 的开发者和社区。
