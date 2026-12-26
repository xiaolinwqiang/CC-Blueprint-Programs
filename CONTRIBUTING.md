# CC 程序蓝图 · 开发与贡献指南

[返回项目首页](README.md) · [English](CONTRIBUTING.en.md) · [使用指南](docs/usage.zh-CN.md) · [构建与测试记录](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/actions/workflows/build.yml)

## 兼容性与边界

[安装说明](README.md#安装)列出了实测组合，加载器的版本约束见 [neoforge.mods.toml](src/main/resources/META-INF/neoforge.mods.toml)。Create 和 Sable Photomancy 的适配器按安装情况加载。

- 支持普通电脑和高级电脑的本机可写盘，按蓝图中的位置匹配。目标存档分配新编号，模组不会改写 Lua 程序。见 [Lua 程序编写建议](docs/usage.zh-CN.md#lua-程序编写建议)。
- Create 直接放置不支持旋转。原生蓝图加农炮支持旋转和镜像。Photomancy 按子结构和局部位置匹配。
- 选区、文件和容量限制见[限制与排查](docs/usage.zh-CN.md#限制与排查)。文件验证、写入与失败处理见[实现说明](docs/implementation.zh-CN.md)。

## 从源码构建

使用 JDK 21 和仓库中的 Gradle Wrapper。首次构建需要网络。请从新克隆的源码目录执行以下命令，Windows 下将 `./gradlew` 换成 `.\gradlew.bat`。

```sh
python scripts/fetch_mods.py
./gradlew build
./gradlew runGameTestServer -PgameTest
./gradlew runClient -Pclient
```

- 依赖脚本使用 Python 3.9+ 标准库，从 Modrinth 获取两个适配器和测试运行所需的 5 个固定版本，验证 SHA-256 后放入 `libs/`。遇到同名不同内容的文件会停止。构建不会把这些模组打进 JAR。
- 已有对应模组时可省略第一步。设置环境变量 `CCBP_MODS` 指向其目录，或在未跟踪的 `local.properties` 中写入 `ccbpMods=D:/path/to/mods`。优先级依次是环境变量、本地配置、`libs/`。
- 成品在 `build/libs/`。日常客户端使用 `run/`，独立测试服务器使用 `build/game-test/`，请勿把日常存档放入测试目录。CI 执行构建和独立服务器测试。
- 单元测试覆盖完整磁盘往返、空目录、空标签与无标签、冲突、回滚、损坏附件、路径限制、中英文反馈和错误信息脱敏。测试会解包公开的 [lab.nbt](examples/lab.nbt)，校验两台电脑的位置、标签、开机记录、岗位文件与启动脚本。另一个用例为 Create 和 Sable 各生成 24 台同名电脑，为每台写入不同的数据，核对往返后文件和开机记录是否仍在原位。
- [GameTest](src/gametest/java/io/github/xiaolinwqiang/cc_blueprint/gametest/TransferTests.java) 检查放置冲突、复制两次、开机权限、物理结构往返、旋转打印及在途落点变化。大炮测试替代玩家授权入口，实际打印、扣料和落地由 Create 执行。

## 搭建双电脑示例

直接试放可使用 [README 中的示例蓝图](README.md#试放两台同名电脑)。以下步骤用于从头搭建等效的控制台。

1. 在独立的创造存档中放两台高级电脑。每台正上方各放一组独立的 2 × 2 高级监视器，组间留空。在两台电脑上分别执行 `label set Motor`。
2. 把 [startup.lua](examples/startup.lua) 放到两台电脑的本机根目录。左侧 `role.txt` 第一行写 `SORTER`，右侧写 `PUMP`。脚本读取标签、当前编号和岗位，在监视器上显示进度条。
3. 重启左机，关掉右机，按[导出指南](docs/usage.zh-CN.md#导出与跨存档复制)选择两个对角并导出。用 `inspect` 核对电脑数和开机数。
4. 在两处空地分别放置，一处不加参数，另一处加 `restore`。检查第二份只有左机启动。手动打开右机后应显示 `PUMP`。修改一台副本的文件，核对其余副本与源机均未改变。不要把屏幕上的旧画面当作当前开机状态。

## 反馈与贡献

请提供 Minecraft、NeoForge、CC:Tweaked、蓝图模组和本模组的版本，注明静态直放、蓝图加农炮或 Photomancy，并写清复现步骤、实际反馈和期望结果。尽量用两台测试电脑和无隐私的示例文本复现。不要上传真实存档、密钥、服务器地址或整块私人磁盘。

新增反馈请同步更新 `zh_cn.json` 和 `en_us.json`，使用编号占位符。修改映射、磁盘或启动行为时，请加入针对失败路径的测试。提交前运行构建和 GameTest。
