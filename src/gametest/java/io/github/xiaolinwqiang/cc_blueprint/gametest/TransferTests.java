package io.github.xiaolinwqiang.cc_blueprint.gametest;

import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import dan200.computercraft.shared.computer.core.ServerContext;
import io.github.xiaolinwqiang.cc_blueprint.compat.CreateBridge;
import io.github.xiaolinwqiang.cc_blueprint.compat.PhotomancyBridge;
import io.github.xiaolinwqiang.cc_blueprint.core.BlueprintIndex;
import io.github.xiaolinwqiang.cc_blueprint.core.Snapshot;
import io.github.xiaolinwqiang.cc_blueprint.game.BlueprintFiles;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.foundation.utility.CreatePaths;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import io.github.xiaolinwqiang.cc_blueprint.core.Archive;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.locks.LockSupport;

@GameTestHolder("cc_blueprint")
@PrefixGameTestTemplate(false)
public final class TransferTests {
    @GameTest(template = "blank", templateNamespace = "cc_blueprint")
    public static void fileAndPlacementConflicts(GameTestHelper helper) throws IOException {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1,1,1));
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_normal"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var original = (AbstractComputerBlockEntity)level.getBlockEntity(pos);
        original.setLabel("Keep");
        int id = original.createServerComputer().getID();
        var name = "conflict_" + java.util.UUID.randomUUID();
        var tag = CreateBridge.export(level, pos, pos);
        BlueprintFiles.save(level.getServer(), name, tag);
        try {
            BlueprintFiles.save(level.getServer(), name, tag);
            helper.fail("overwrote existing file");
        } catch (IOException expected) {
            helper.assertTrue(expected instanceof Snapshot.Problem problem && problem.key().equals("error.file.exists"), "unexpected file error");
        }
        var snapshot = BlueprintFiles.read(level.getServer(), name);
        try {
            CreateBridge.place(level, snapshot, pos, true);
            helper.fail("replaced existing computer");
        } catch (IOException expected) {
            helper.assertTrue(level.getBlockEntity(pos) == original && original.getComputerID() == id
                && "Keep".equals(original.getLabel()), "original machine modified");
        }
        helper.succeed();
    }

    @GameTest(template = "blank", templateNamespace = "cc_blueprint", timeoutTicks = 1200)
    public static void bootPermission(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(1,1,1));
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_normal"));
        for (int i = 0; i < 2; i++) level.setBlockAndUpdate(origin.east(i), block.defaultBlockState());
        var first = (AbstractComputerBlockEntity)level.getBlockEntity(origin);
        var source = first.createServerComputer();
        var onlyFiles = origin.south(2);
        var resume = origin.south(4);
        var root = ServerContext.get(level.getServer()).storageDir().resolve("computer");
        source.turnOn();
        // The standalone GameTest server runs ticks without a real-time limit.
        // Let CC's worker make progress between polls, even on a busy CI runner.
        helper.startSequence().thenWaitUntil(() -> {
            awaitComputer(helper, source.isOn(), "source computer did not power on");
        }).thenExecute(() -> {
            try {
                var tag = CreateBridge.export(level, origin, origin.east());
                var snapshot = Archive.unpack(tag);
                helper.assertTrue(snapshot.onCount() == 1, "source power");
                var images = new java.util.LinkedHashMap<Snapshot.Slot, Snapshot.Image>();
                var command = "local f=fs.open('booted','w') f.write('ready') f.close()";
                for (var entry : snapshot.images().entrySet()) {
                    images.put(entry.getKey(), new Snapshot.Image(null, entry.getValue().wasOn(), java.util.Set.of(),
                        java.util.Map.of("startup.lua", command.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
                }
                var payload = Archive.pack(Snapshot.Kind.CREATE, snapshot.structure(), images);
                CreateBridge.place(level, Archive.unpack(payload.copy()), onlyFiles, false);
                CreateBridge.place(level, Archive.unpack(payload.copy()), resume, true);
            } catch (IOException error) { helper.fail(error.getMessage()); }
        }).thenWaitUntil(() -> {
            for (var at : java.util.List.of(resume.east(), onlyFiles, onlyFiles.east())) {
                var target = (AbstractComputerBlockEntity)level.getBlockEntity(at);
                var marker = root.resolve(target.getComputerID() + "/booted");
                if (Files.exists(marker) || (target.getServerComputer() != null && target.getServerComputer().isOn())) {
                    helper.fail("unexpected startup at " + at);
                }
            }
            var target = (AbstractComputerBlockEntity)level.getBlockEntity(resume);
            var marker = root.resolve(target.getComputerID() + "/booted");
            try {
                awaitComputer(helper, Files.exists(marker) && Files.readString(marker).equals("ready"),
                    "restored computer has not finished startup at " + resume);
            } catch (IOException e) { helper.fail("could not read startup marker at " + resume); }
        }).thenSucceed();
    }

    private static void awaitComputer(GameTestHelper helper, boolean ready, String message) {
        if (!ready) LockSupport.parkNanos(5_000_000L);
        helper.assertTrue(ready, message);
    }

    @GameTest(template = "blank", templateNamespace = "cc_blueprint")
    public static void physicalRoundTrip(GameTestHelper helper) throws Exception {
        var root = TagParser.parseTag("""
            {version:1,origin:{x:0d,y:0d,z:0d},global_extra_data:{},
             canonical_bound:{minX:0d,minY:0d,minZ:0d,maxX:1d,maxY:1d,maxZ:1d},
             sub_levels:[{id:0,extra_data:{},entities:[],blocks_origin:{x:0,y:0,z:0},
               relative_pose:{position:{x:0d,y:0d,z:0d},rotation_point:{x:0d,y:0d,z:0d},
                              orientation:{x:0d,y:0d,z:0d,w:1d}},
               anchor_bounds:{minX:0d,minY:0d,minZ:0d,maxX:1d,maxY:1d,maxZ:1d},
               local_bounds:{min_x:0,min_y:0,min_z:0,max_x:0,max_y:0,max_z:0},
               block_palette:[{Name:"computercraft:computer_normal",Properties:{state:"on",facing:"north"}}],
               blocks:[{palette_id:0,block_entity_data_id:0,local_pos:{x:0,y:0,z:0}}],
               block_entities:[{id:"computercraft:computer_normal",ComputerId:901,On:1b}]}]}
            """);
        root.getList("sub_levels", Tag.TAG_COMPOUND).getCompound(0).putUUID("source_uuid", java.util.UUID.randomUUID());
        var slot = BlueprintIndex.sanitize(Snapshot.Kind.SABLE, root.copy()).getFirst();
        var image = new Snapshot.Image("Physical", false, java.util.Set.of(), java.util.Map.of("raw", new byte[]{1,2}));
        var archive = Archive.unpack(Archive.pack(Snapshot.Kind.SABLE, root, java.util.Map.of(slot, image)));
        var at = helper.absolutePos(new BlockPos(2,2,2)).above(70);
        PhotomancyBridge.place(helper.getLevel(), archive, at, false);
        helper.runAfterDelay(4, () -> {
            try {
                var saved = Archive.unpack(PhotomancyBridge.export(helper.getLevel(), at.offset(-5,-5,-5), at.offset(5,5,5)));
                helper.assertTrue(saved.images().size() == 1 && saved.images().values().iterator().next().same(image), "physical disk mismatch");
                helper.succeed();
            } catch (IOException e) { helper.fail(e.getMessage()); }
        });
    }

    @GameTest(template = "blank", templateNamespace = "cc_blueprint", timeoutTicks = 200)
    public static void cannon(GameTestHelper helper) throws Exception {
        print(helper, false);
    }

    @GameTest(template = "blank", templateNamespace = "cc_blueprint", timeoutTicks = 200)
    public static void occupiedInFlight(GameTestHelper helper) throws Exception {
        print(helper, true);
    }

    private static void print(GameTestHelper helper, boolean conflict) throws Exception {
        var level = helper.getLevel();
        var at = helper.absolutePos(new BlockPos(1, 1, 1));
        var target = at.south(4);
        var source = at.east(3);
        level.setBlockAndUpdate(source, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_advanced")).defaultBlockState());
        var machine = (AbstractComputerBlockEntity)level.getBlockEntity(source);
        machine.setLabel("Printed");
        int id = machine.createServerComputer().getID();
        var root = ServerContext.get(level.getServer()).storageDir().resolve("computer");
        Files.createDirectories(root.resolve(String.valueOf(id)));
        Files.writeString(root.resolve(id + "/program"), "printed bytes");
        level.setBlockAndUpdate(source.east(), machine.getBlockState());
        ((AbstractComputerBlockEntity)level.getBlockEntity(source.east())).setLabel("Second");
        var tag = CreateBridge.export(level, source, source.east());
        level.setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:schematicannon")).defaultBlockState());
        level.setBlockAndUpdate(at.east(), Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity)level.getBlockEntity(at.east());
        var unused = new ItemStack(machine.getBlockState().getBlock(), 2);
        var named = unused.copy();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keep"));
        chest.setItem(0, named);
        chest.setItem(1, unused);
        var cannon = (SchematicannonBlockEntity)level.getBlockEntity(at);
        var dir = Files.createDirectories(CreatePaths.UPLOADED_SCHEMATICS_DIR.resolve("ccbp_test"));
        String filename = conflict ? "conflict.nbt" : "print.nbt";
        NbtIo.writeCompressed(tag, dir.resolve(filename));
        var ticket = SchematicItem.create(level, filename, "ccbp_test");
        ticket.set(AllDataComponents.SCHEMATIC_ANCHOR, target);
        ticket.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
        ticket.set(AllDataComponents.SCHEMATIC_ROTATION, Rotation.CLOCKWISE_90);
        cannon.inventory.setStackInSlot(0, ticket);
        var reply = io.github.xiaolinwqiang.cc_blueprint.compat.TestOwner.watch(level, at, Archive.unpack(tag));
        cannon.remainingFuel = 5;
        cannon.state = SchematicannonBlockEntity.State.RUNNING;
        helper.runAfterDelay(5, () -> {
            if ("ready".equals(cannon.statusMsg)) cannon.state = SchematicannonBlockEntity.State.RUNNING;
        });
        if (conflict) {
            helper.onEachTick(() -> {
                if (cannon.flyingBlocks.stream().anyMatch(shot -> target.equals(shot.target)) && level.isEmptyBlock(target)) {
                    level.setBlockAndUpdate(target, machine.getBlockState());
                    ((AbstractComputerBlockEntity)level.getBlockEntity(target)).setLabel("Unrelated");
                }
            });
            helper.succeedWhen(() -> {
                helper.assertTrue(reply.contains("cc_blueprint.error.cannon.impact") && cannon.flyingBlocks.isEmpty(), "collision not detected " + reply);
                var other = (AbstractComputerBlockEntity)level.getBlockEntity(target);
                helper.assertTrue(other != null && "Unrelated".equals(other.getLabel()) && other.getComputerID() < 0, "took over player computer");
            });
            return;
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(level.getBlockEntity(target) instanceof AbstractComputerBlockEntity,
                "missing computer, " + cannon.state + " / " + cannon.statusMsg + " / " + cannon.blocksPlaced + " " + reply);
            var be = (AbstractComputerBlockEntity)level.getBlockEntity(target);
            helper.assertTrue(be.getComputerID() >= 0 && "Printed".equals(be.getLabel()), "cannon did not deliver label " + reply);
            helper.assertTrue(chest.getItem(0).has(DataComponents.CUSTOM_NAME) && chest.getItem(1).isEmpty(), "consumed wrong item");
            var second = (AbstractComputerBlockEntity)level.getBlockEntity(target.south());
            helper.assertTrue(second != null && "Second".equals(second.getLabel()), "rotated position");
            try {
                helper.assertTrue(Files.readString(root.resolve(be.getComputerID() + "/program")).equals("printed bytes"), "cannon bytes");
            } catch (IOException error) { helper.fail(error.getMessage()); }
        });
    }

    @GameTest(template = "blank", templateNamespace = "cc_blueprint")
    public static void twoCopies(GameTestHelper helper) throws IOException {
        var level = helper.getLevel();
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("computercraft:computer_advanced"));
        var start = helper.absolutePos(new BlockPos(1, 1, 1));
        var root = ServerContext.get(level.getServer()).storageDir().resolve("computer");
        for (int i = 0; i < 2; i++) {
            var at = start.offset(i,0,0);
            level.setBlockAndUpdate(at, block.defaultBlockState());
            var source = (AbstractComputerBlockEntity) level.getBlockEntity(at);
            source.setLabel("Motor");
            int id = source.createServerComputer().getID();
            var dir = Files.createDirectories(root.resolve(Integer.toString(id)));
            Files.writeString(dir.resolve("data"), "machine-" + i);
        }
        var tag = CreateBridge.export(level, start, start.east());
        var seen = new java.util.HashSet<Integer>();
        for (int row = 0; row < 3; row++) {
            var origin = start.south(row * 2);
            if (row > 0) CreateBridge.place(level, Archive.unpack(tag.copy()), origin, false);
            for (int i = 0; i < 2; i++) {
                var be = (AbstractComputerBlockEntity) level.getBlockEntity(origin.east(i));
                helper.assertTrue(be != null && "Motor".equals(be.getLabel()), "lost label");
                int id = be.getComputerID();
                helper.assertTrue(id >= 0 && seen.add(id), "reused computer ID");
                helper.assertTrue(Files.readString(root.resolve(id + "/data")).equals("machine-" + i), "wrong disk");
            }
        }
        helper.succeed();
    }
}
