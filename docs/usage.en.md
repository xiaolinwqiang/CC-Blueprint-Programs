# CC Blueprint Programs user guide

[Project home](../README.en.md) · [简体中文](usage.zh-CN.md) · [Two-computer sample](https://raw.githubusercontent.com/xiaolinwqiang/CC-Blueprint-Programs/main/examples/lab.nbt)

Run these commands in game as the single-player owner or a level 4 operator. Use `/ccbp` for the commands enabled in the current installation. Back up existing worlds and test placements in a separate world first.

## Export and transfer

Replace the example coordinates below with the corners of your build and your destination. If you downloaded `lab.nbt`, start at step 2 or follow the [quick start](../README.en.md#try-the-two-computer-example).

### 1. Export a build

Specify two opposite blocks of the selection, including both endpoints. The first command displays a warning. It does not create a file or scan the disk for private content.

```mcfunction
/ccbp export create lab 0 64 0 6 68 1
```

Pause programs that write to disk. Check hidden files, `.settings`, logs, databases, backups, passwords, tokens and other block data. For public builds, use a clean copy containing only public files and example settings. Once reviewed, confirm the export.

```mcfunction
/ccbp export create lab 0 64 0 6 68 1 confirm
```

The result is `cc_blueprints/lab.nbt` inside the source world. Names accept 1–64 ASCII letters, digits, underscores or hyphens. Omit the extension in commands. Existing files are never overwritten. Pick another name if the sample already exists.

### 2. Copy and inspect

Copy the file into the destination world’s `cc_blueprints/` directory. In single player, this is normally inside `saves/<world folder>/`. A multiplayer server administrator needs access to the server’s world folder. Repeated placements in the same world use the existing file.

```mcfunction
/ccbp inspect lab
```

Inspection verifies the file without placing blocks or running programs. The sample should report Create, 2 computers, 1 on at export, 4 files and 2,868 bytes. The digest can detect corruption. It cannot establish that the code is trustworthy.

### 3. Place on open ground

Direct placement requires creative mode. Create uses the minimum corner of the selection as the origin. Direct placement currently has no rotation option. Make sure the entire destination is empty and loaded.

```mcfunction
/ccbp place lab 10 64 0
/ccbp place lab -10 64 0 restore
```

Each command creates a separate copy. Use the second command only with trusted programs. The destination world assigns new IDs. For `lab.nbt`, compare the three panels below.

| Panel | Left computer | Right computer | Power state |
| --- | --- | --- | --- |
| Original in the middle | SORTER | PUMP | Left on at export |
| Default copy on the right | SORTER | PUMP | Both off |
| Restored copy on the left | SORTER | PUMP | Only the left computer starts |

Both computers are named `Motor`. Each runs the [sample script](../examples/startup.lua) and reads its own `role.txt`. Right-click a computer to start it. The sample script binds Q to clear the monitor and shut down. Other programs may leave a stale image on a monitor after shutdown.

`restore` requests startup after the batch has been verified, only for computers that were on at export. Memory, coroutines and unsaved work are lost. Check device bindings and isolate outputs before startup.

## Printing with the Create Schematicannon

1. Keep the approved file in the destination world’s `cc_blueprints/`. Put the same Create file in the client’s `schematics/`, then use the Schematic Table and position the schematic. Rotation and mirroring are supported.
2. Stop the cannon and wait for flying blocks to land before inserting the schematic. Supply blank computer items and materials. Run `/ccbp watch lab 90 72 98` with the **cannon’s coordinates**. Append `restore` only for trusted programs.
3. Start the cannon, replenish materials as needed and wait for all computers to land. Replacing the schematic, disconnecting, unloading the cannon’s chunk or restarting the server interrupts the job. Jobs do not resume automatically.
4. `/ccbp cancel 90 72 98` cancels program installation. Stop the cannon separately. Blocks already placed and materials consumed are not rolled back.

## Sable physical structures

Photomancy exports **entire structures** intersecting the selection. Review computers on the same structure outside the selected area too. Replace these example coordinates as needed.

```mcfunction
/ccbp export sable platform 0 80 0 12 86 8
/ccbp export sable platform 0 80 0 12 86 8 confirm
/ccbp inspect platform
/ccbp place platform 32 90 32
```

The mod verifies computers by substructure and local position. Staged survival construction is not supported for this path.

## Limits and troubleshooting

| Symptom | What to check |
| --- | --- |
| Missing commands | Check player permission and server mods with `/ccbp`. Direct placement requires creative mode. |
| Missing file or disk attachment | Verify the world folder, filename and extension. An older schematic may lack an attachment, or an intermediate tool may have removed it. Re-export from a world with the original disks. |
| Blank monitors or missing devices | Start the computer and check startup files, ROM, floppies, peripherals and pairing. Only the writable local disk of a standard or advanced computer block is transferred. |
| Multiple factories respond | Copies may share channels and pairing tables. Separate networks and pair each installation again. Changing a label does not change channels. |
| Files changed during export | Pause writes. The exporter reads each disk twice. Even matching reads cannot guarantee that multiple applications saved at the same instant. |
| Placement failed | Check space, loaded chunks, CC disk quotas and free storage. Check for leftover blocks. Restore a backup after a serious failure. |
| Server stalls or upload fails | Disk operations run on the server thread. Start small. Create uploads and individual CC disks have separate limits. |

A selection can span up to 512 blocks per axis and 1,048,576 blocks in total. Each structure or physical substructure can contain at most 524,288 block records. Each blueprint supports up to 256 computers, 8,192 files and directories combined, 16 MiB of expanded disk data and a 32 MiB compressed file.

A build needs at least one standard or advanced computer. Turtles and command computers cause the entire structure to be rejected. Adjust the selection or remove them from a copy before exporting.

There is no GUI, claim integration or transactional crash recovery. Tests cover the native cannon and small physical builds. Other printers, large physical structures and performance in large modpacks remain unverified.

## Lua guidelines

- Read the current ID with `os.getComputerID()`. Give roles stable names such as `line.left`. Keep templates, deployment bindings and runtime state separate.
- Ask the player to confirm wireless pairing and provide a way to unpair. Check wired networks and wireless channels after copying.
- Wait for required nodes to register after startup. Stop outputs on timeout or conflicting controllers. The mod does not rewrite programs or schedule boot order.

## Building and testing

Use JDK 21, Python 3.9+ and the included Gradle Wrapper. On Windows, replace `./gradlew` with `.\gradlew.bat`.

```sh
python scripts/fetch_mods.py
./gradlew build
./gradlew runGameTestServer -PgameTest
./gradlew runClient -Pclient
```

The script verifies the pinned dependencies and writes them to `libs/`. To use an existing dependency folder, set `CCBP_MODS`. The JAR is in `build/libs/`. Keep personal worlds out of the test server directory. See [contribution notes](../CONTRIBUTING.md) for the test coverage and instructions for building the example.
