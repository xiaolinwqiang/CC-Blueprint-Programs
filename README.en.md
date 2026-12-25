<p align="center">
  <img src="docs/assets/terminal.svg" width="156" alt="Computer with a rolled blueprint">
</p>

<h1 align="center">CC Blueprint Programs</h1>

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/xiaolinwqiang/CC-Blueprint-Programs/build.yml?branch=main&amp;label=CI" alt="Build and test"></a>
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="https://img.shields.io/badge/NeoForge-1.21.1-305e83" alt="NeoForge for Minecraft 1.21.1"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-42714b" alt="MIT"></a>
</p>

**CC Blueprint Programs** saves CC:Tweaked computer files alongside your build in a single `.nbt` file. It works with Create schematics, the Schematicannon and Sable Photomancy.

Ordinary schematics can copy a computer block but leave its programs in the original world. Export with `/ccbp` to include the local disk, label and power state. Each placed computer gets a separate disk, matched by position even when two labels are identical.

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="docs/assets/download.en.svg" width="144" alt="Get the mod"></a>
  <a href="https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt"><img src="docs/assets/example.en.svg" width="144" alt="Sample"></a>
  <a href="docs/usage.en.md"><img src="docs/assets/guide.en.svg" width="144" alt="User guide"></a>
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/issues"><img src="docs/assets/issues.en.svg" width="144" alt="Issues"></a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="#try-the-two-computer-example">Quick start</a> · <a href="CONTRIBUTING.md">Contributing</a>
</p>

## Installation

Put the [pre-release JAR](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases/download/v0.1.0-alpha.1/cc-blueprint-programs-0.1.0-alpha.1.jar) and dependencies in the instance’s `mods/` folder. The table lists tested versions. **For the sample, install the base setup, Create and this mod.** Both integrations can coexist. Use matching server and client setups for multiplayer.

| Use | Required components |
| --- | --- |
| Base setup | Minecraft Java 1.21.1, Java 21, NeoForge 21.1.248, [CC:Tweaked 1.120.2](https://modrinth.com/mod/gu7yAYhd/version/1ewzHZYg) |
| Static builds, Schematicannon and the example below | [Create 6.0.10](https://modrinth.com/mod/LNytGWDc/version/UjX6dr61) |
| Moving structures | [Sable 2.0.6](https://modrinth.com/mod/T9PomCSv/version/fg9dTRz9), [Sable Photomancy 1.0.1](https://modrinth.com/mod/hNGBYvQN/version/hwxjOCxE), [LDLib2 2.2.38.a](https://modrinth.com/mod/B1CBVXHX/version/GxTKOEhs) |

## Try the two-computer example

Start a creative world with open ground. Commands require the single-player owner or a level 4 operator in game. Save [lab.nbt](https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt) in the world’s `cc_blueprints/` folder. Create the folder if needed. On a server, ask the administrator to put the file in the server world.

```mcfunction
/ccbp inspect lab
```

Expect **2 computers, 4 files and 1 computer on at export**. Inspection checks file integrity. It cannot determine whether a program is safe to run. Review the [sample script](examples/startup.lua), face north (negative Z) with clear space ahead and run both commands without moving.

```mcfunction
/ccbp place lab ~1 ~ ~-8
/ccbp place lab ~-8 ~ ~-8 restore
```

On the right, both computers stay off. On the left, `restore` starts only the computer that was on at export. Right-click a **computer below a monitor** to start it. Both computers are labelled `Motor`. The same startup script reads each disk’s `role.txt` and displays `SORTER` on the left or `PUMP` on the right. The script displays roles and IDs without controlling machinery.

## Moving a build

- **Back up the world and pause writes.** Exports include entire local disks. Check hidden files, settings, logs, passwords and other block data before sharing. Use `restore` only for trusted blueprints. Programs restart from their startup scripts.
- Only standard and advanced computer blocks are supported. Turtles and command computers prevent export. Supply external disks separately. To add missing programs, export again from the source world.
- The destination assigns new IDs. Fixed IDs, channels and pairing records inside files stay unchanged. Isolate networks and pair each copy again. Large blueprints may stall the server. Failed placements can leave blocks behind.

[Export and transfer](docs/usage.en.md#export-and-transfer) · [Schematicannon](docs/usage.en.md#printing-with-the-create-schematicannon) · [Troubleshooting](docs/usage.en.md#limits-and-troubleshooting) · [Lua guidelines](docs/usage.en.md#lua-guidelines) · [Implementation (Chinese)](docs/implementation.zh-CN.md)

Developed by [xiaolinwqiang](https://github.com/xiaolinwqiang) under the [MIT License](LICENSE). See [third-party notices](NOTICE).
