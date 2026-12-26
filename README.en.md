<p align="center">
  <img src="docs/assets/terminal.svg" height="112" alt="Computer with a rolled blueprint">
</p>

<h1 align="center">CC Blueprint Programs</h1>

<p align="center">
  <a href="#installation"><img src="https://img.shields.io/badge/MC_1.21.1-NeoForge-305e83" alt="Minecraft 1.21.1 · NeoForge"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-5a586c" alt="MIT"></a>
</p>

**CC Blueprint Programs** saves a build and its CC:Tweaked programs in one schematic. Export with `/ccbp` and place the schematic in another world. Each computer keeps its own files, even when two share a label.

<p align="center">
  <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases"><img src="docs/assets/download.en.svg" width="126" alt="Download"></a>
  <a href="#try-the-two-computer-example"><img src="docs/assets/example.en.svg" width="126" alt="Try sample"></a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="#installation">Install</a> · <a href="docs/usage.en.md">User guide</a> · <a href="https://github.com/xiaolinwqiang/CC-Blueprint-Programs/issues">Issues</a>
</p>

## Installation

Use Minecraft 1.21.1, Java 21 and NeoForge. Download the mod JAR from [Releases](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/releases) and put it in your instance’s `mods/` folder with CC:Tweaked and the schematic mods you need.

| Component | Tested versions |
| --- | --- |
| NeoForge | 21.1.248 |
| CC:Tweaked | [1.120.2](https://modrinth.com/mod/gu7yAYhd/version/1ewzHZYg) |
| Create | [6.0.10](https://modrinth.com/mod/LNytGWDc/version/UjX6dr61) |
| Sable moving structures | [Sable 2.0.6](https://modrinth.com/mod/T9PomCSv/version/fg9dTRz9), [Sable Photomancy 1.0.1](https://modrinth.com/mod/hNGBYvQN/version/hwxjOCxE), [LDLib2 2.2.38.a](https://modrinth.com/mod/B1CBVXHX/version/GxTKOEhs) |

**For the example**, install this mod, CC:Tweaked and Create. Use Create for static builds and the Schematicannon, or the three mods in the last row for moving structures. Both setups can coexist. In multiplayer, use matching mods on the server and clients.

## Try the two-computer example

Both computers in the sample are labelled `Motor`. After startup, expect **SORTER** on the left monitor and **PUMP** on the right.

1. Start a creative world. Save [lab.nbt](https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt) in the world’s `cc_blueprints/` folder, creating it if needed. On a server, ask the administrator to place the file in the server world directory.
2. Inspect the schematic as the single-player owner or a level 4 operator in game. Expect **2 computers, 4 files and 1 computer powered on at export**.

   ```mcfunction
   /ccbp inspect lab
   ```

3. Read the [sample script](examples/startup.lua). Stand on level ground facing north (negative Z) with open space ahead and to your right, then place the schematic.

   ```mcfunction
   /ccbp place lab ~1 ~ ~-8
   ```

4. **Both computers start powered off.** Right-click each computer below its monitor. The same startup script reads `role.txt` from each disk and displays a different role and ID. The example does not control machinery.

> `inspect` checks file integrity. It cannot tell whether a program is safe to run. Only [restore power](docs/usage.en.md#compare-power-states) for trusted schematics, as this runs their startup scripts again.

[Moving a build](#moving-a-build) · [Schematicannon](docs/usage.en.md#printing-with-the-create-schematicannon) · [Sable structures](docs/usage.en.md#sable-physical-structures) · [Troubleshooting](docs/usage.en.md#limits-and-troubleshooting)

## Moving a build

An ordinary schematic can copy a computer block while leaving its programs in the source world. Exporting with `/ccbp` includes local files, labels and power states in a single `.nbt` file. Placement matches each computer by its position in the structure.

| Operation | Details |
| --- | --- |
| Select devices | Include at least one standard or advanced computer. Turtles and command computers prevent export. Supply external disks separately. |
| Export | Back up the world and pause writes. Follow the [export guide](docs/usage.en.md#export-and-transfer) to select opposite corners. If an old schematic lacks programs, export it again from the source world. |
| Copy | Move a copy of the schematic into the destination world’s `cc_blueprints/` folder. It contains entire local disks. Check hidden files, settings, logs, passwords and other block data before sharing. |
| Place | Inspect the schematic and check the destination is clear. The world assigns new IDs. |
| Pair | Hard-coded IDs, channels and pairing records keep their old values. Isolate networks and pair each copy separately. |

Large schematics can briefly stall the server. Check the site for leftover blocks after a failed placement.

[Developer and contributor guide](CONTRIBUTING.en.md)

## License and Credits

This project is licensed under the [MIT License](LICENSE). See [NOTICE](NOTICE) for copyright and third-party credits.

- Author: xiaolinwqiang.
- AI-assisted development.
- Built on [NeoForge](https://neoforged.net/) and [CC:Tweaked](https://modrinth.com/mod/gu7yAYhd), with support for [Create](https://github.com/Creators-of-Create/Create) and [Sable Photomancy](https://modrinth.com/mod/hNGBYvQN).
- Thanks to the CC:Tweaked, Create, [Sable](https://modrinth.com/mod/T9PomCSv), Sable Photomancy and [LDLib2](https://modrinth.com/mod/B1CBVXHX) developers and communities.
