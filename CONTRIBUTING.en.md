# CC Blueprint Programs · Developer and Contributor Guide

[Project home](README.en.md) · [简体中文](CONTRIBUTING.md) · [User guide](docs/usage.en.md) · [Build and test history](https://github.com/xiaolinwqiang/CC-Blueprint-Programs/actions/workflows/build.yml)

## Compatibility and Scope

[Installation](README.en.md#installation) lists tested versions. See [neoforge.mods.toml](src/main/resources/META-INF/neoforge.mods.toml) for the version constraints. The Create and Sable Photomancy adapters load when their respective mods are present.

- Standard and advanced computers keep their local writable disks. Placement matches machines by position and assigns new IDs in the destination world. Programs are copied as written. See the [Lua guidelines](docs/usage.en.md#lua-guidelines).
- Direct Create placement does not support rotation. The native Schematicannon supports rotation and mirroring. Photomancy uses substructure IDs and local positions.
- See [limits and troubleshooting](docs/usage.en.md#limits-and-troubleshooting) for size limits and [implementation notes (Chinese)](docs/implementation.zh-CN.md) for validation, disk writes and recovery.

## Building from Source

Use JDK 21, Python 3.9+ and the included Gradle Wrapper. On Windows, replace `./gradlew` with `.\gradlew.bat`.

```sh
python scripts/fetch_mods.py
./gradlew build
./gradlew runGameTestServer -PgameTest
./gradlew runClient -Pclient
```

The script verifies the pinned dependencies and writes them to `libs/`. To use an existing dependency folder, set `CCBP_MODS`. The JAR is in `build/libs/`. Keep personal worlds out of the test server directory.

The first download requires network access. To reuse local dependencies, you can also put `ccbpMods=D:/path/to/mods` in an untracked `local.properties` file. The environment variable takes priority, then the local file, then `libs/`. The development client uses `run/` and the test server uses `build/game-test/`.

Unit tests cover disk transfers, invalid archives, conflicts, rollback and the two-computer sample. [GameTest](src/gametest/java/io/github/xiaolinwqiang/cc_blueprint/gametest/TransferTests.java) covers in-game placement, permissions, physical structures and rotated Schematicannon prints.

## Recreating the Sample

Use the [sample schematic](README.en.md#try-the-two-computer-example) for a quick check. To build a matching setup from scratch, follow these steps.

1. Place two advanced computers in a creative world. Give each a separate 2 × 2 advanced monitor immediately above it. Leave space between the displays. Run `label set Motor` on both computers.
2. Copy [startup.lua](examples/startup.lua) to the root of each local disk. Put `SORTER` in the left computer’s `role.txt` and `PUMP` in the right one.
3. Start the left computer and turn the right one off. [Export the structure](docs/usage.en.md#export-and-transfer) and use `inspect` to check the recorded state.
4. Place two copies in empty areas, one with default settings and one with `restore`. Only the left computer of the restored copy should start. Turn on the right one and check for `PUMP`. Edit one disk and verify the other copies and the original are unaffected.

## Feedback and Contributions

Include the Minecraft, NeoForge, CC:Tweaked, schematic mod and CC Blueprint Programs versions. State which placement method you used, what you did, what you expected and what happened. Reproduce the issue with sample files. Keep private worlds, disks, server addresses and credentials out of reports.

Update both `zh_cn.json` and `en_us.json` when adding messages. Use numbered placeholders. Include failure cases for changes to mapping, storage or startup. Run the build and GameTest before submitting.
