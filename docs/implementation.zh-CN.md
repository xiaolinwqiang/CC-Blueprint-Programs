# 蓝图中的电脑如何匹配硬盘

[示例蓝图](../examples/lab.nbt) 中的两台电脑都叫 `Motor`，但各自的 `role.txt` 内容不同。标签重复，原编号也可能已被目标存档占用。模组用**蓝图中的位置**区分电脑，再检查本次放置生成的方块实体。CC:Tweaked 在目标存档中分配新编号。

```mermaid
flowchart LR
    A[Create 模板局部坐标] --> C[位置清单与本机盘快照]
    B[Photomancy 子结构编号与局部坐标] --> C
    C --> D[单文件 NBT]
    D --> E[校验结构和附件]
    E --> F[静态放置或大炮实际落点]
    E --> G[物理子结构放置映射]
    F --> H[收齐并核对新电脑]
    G --> H
    H --> I[分配新编号并写入独立硬盘]
    I --> J[回读文件与标签，按授权请求开机]
```

## 1. 导出一份完整快照

[Computers](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/game/Computers.java) 从服务端实际方块读取标签、开关和存储编号。模组遍历本机可写盘，保留空目录、空文件、隐藏文件、二进制数据和无标签状态。连续读取两遍，发现变化就中止导出。即使两次读到的内容相同，也无法保证各个程序在同一时刻保存数据。导出前应暂停写入。

[Archive](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/core/Archive.java) 把附件写进 Create 根标签或 Photomancy 的 `global_extra_data`，键名为 `cc_blueprint:programs`。每个位置有独立目录表、文件表、`hasLabel`、`label` 和 `wasOn`。相同文件在包内按 SHA-256 去重。结构和附件分别校验，目标电脑各有独立的可写副本。

[BlueprintIndex](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/core/BlueprintIndex.java) 从放置副本中移除原电脑编号、开机意图和物品组件。原开关记录留在附件里，防止程序在文件尚未还原时启动。源电脑保持原样。

## 2. 不同放置方式如何定位电脑

| 路径 | 定位和检查方式 |
| --- | --- |
| [Create 静态结构](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/compat/CreateBridge.java) | 用结构模板和 Create 的胶水裁剪逻辑导出。创造直放以最小角为原点，逐格检查落点已加载且为空，放完后回查对应的电脑。直放暂不做旋转。 |
| [Create 原生蓝图大炮](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/compat/CannonJobs.java) | 关联一台大炮，核对打印器实际读取的附件和批准的包摘要。根据锚点、旋转和镜像计算预期位置。跟踪发射对象直到落地，跳过带自定义组件的电脑物品。发射结束、在途方块落定且电脑齐备后才安装。 |
| [Sable Photomancy](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/compat/PhotomancyBridge.java) | 导出时从保存会话取得物理网格里的源电脑。放置后通过子结构编号和局部坐标核对新 UUID、实际存储坐标和方块实体。物理结构移动不会改变蓝图内的位置引用。 |

两种蓝图共用同一套磁盘读写逻辑。各适配器负责定位接收文件的电脑。

## 3. 整批核对后再请求开机

安装前检查电脑类型、朝向、空机身份、磁盘容量和编号冲突。[DiskStore](../src/main/java/io/github/xiaolinwqiang/cc_blueprint/core/DiskStore.java) 只向新目录写入，回读校验文件后才把编号和标签写入电脑。写盘期间失败时，只尝试撤销本批写入且内容未变化的文件。已经交给 CC 的盘不会被自动删除。

**默认保持关机。** 命令末尾加 `restore` 才会请求启动导出时开着的电脑。启动由 CC 执行，内存和执行现场不会恢复。模组不分析 Lua、不改写固定编号或频道，也不推断设备职责和启动顺序。
