package io.github.xiaolinwqiang.cc_blueprint.game;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import dan200.computercraft.shared.computer.core.ServerContext;
import dan200.computercraft.shared.config.ConfigSpec;
import io.github.xiaolinwqiang.cc_blueprint.core.Archive;
import io.github.xiaolinwqiang.cc_blueprint.core.DiskStore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;

/** Runs synchronously on the server. Nothing looks up a destination by a supplied source ID. */
public final class Computers {
    private static AbstractComputerBlockEntity actual(ServerLevel level, Slot slot, BlockPos pos) throws IOException {
        check(pos != null && level.hasChunkAt(pos), "error.computer.unloaded", pos);
        var state = level.getBlockState(pos);
        check(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(slot.type()) &&
            state.getValue(BlockStateProperties.HORIZONTAL_FACING).getName().equals(slot.facing()),
            "error.computer.mismatch", pos);
        check(level.getBlockEntity(pos) instanceof AbstractComputerBlockEntity, "error.computer.missing", pos);
        return (AbstractComputerBlockEntity) level.getBlockEntity(pos);
    }

    public static BlockPos local(Slot slot) {
        var a = slot.address();
        return new BlockPos(a.x(), a.y(), a.z());
    }

    public static Map<Slot, Image> capture(ServerLevel level, Map<Slot, BlockPos> positions) throws IOException {
        Map<Slot,Image> result = new LinkedHashMap<>();
        check(!positions.isEmpty() && positions.size() <= MAX_COMPUTERS, "error.computer.count");
        var base = ServerContext.get(level.getServer()).storageDir();
        Path parent = base.resolve("computer");
        for (var path : List.of(base, parent)) {
            check(Files.notExists(path, LinkOption.NOFOLLOW_LINKS) || Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS),
                "error.computer.storage");
        }
        for (int pass = 0; pass < 2; pass++) {
            Budget budget = new Budget();
            for (var entry : positions.entrySet()) {
                var computer = actual(level, entry.getKey(), entry.getValue());
                var runtime = computer.getServerComputer();
                int id = computer.getComputerID();
                check(runtime == null || runtime.getID() == id, "error.computer.id_changed");
                String label = runtime == null ? computer.getLabel() : runtime.getLabel();
                boolean on = runtime == null
                    ? computer.saveWithoutMetadata(level.registryAccess()).getBoolean("On") : runtime.isOn();
                var image = id < 0 ? new Image(label, on, Set.of(), Map.of())
                    : DiskStore.read(parent.resolve(Integer.toString(id)), label, on, budget);
                if (pass == 0) result.put(entry.getKey(), image);
                else check(result.get(entry.getKey()).same(image), "error.computer.changed");
            }
        }
        return result;
    }

    public static void preflight(Archive archive) throws IOException {
        for (var e : archive.images().entrySet()) {
            check(e.getValue().cost() <= ConfigSpec.computerSpaceLimit.get(),
                "error.computer.capacity", e.getKey().address());
        }
    }

    /** Only accept freshly placed, unnumbered block entities observed by a placement adapter. */
    public static AbstractComputerBlockEntity blank(ServerLevel level, Slot slot, BlockPos pos) throws IOException {
        var computer = actual(level, slot, pos);
        check(computer.getComputerID() < 0 && computer.getServerComputer() == null && computer.getLabel() == null
            && !computer.saveWithoutMetadata(level.registryAccess()).getBoolean("On"),
            "error.computer.in_use", pos);
        return computer;
    }

    private record Pending(AbstractComputerBlockEntity computer, int id, Path path, Image image) {}

    public static Component install(ServerLevel level, Archive archive, Map<Slot, AbstractComputerBlockEntity> targets,
                                 boolean restorePower) throws IOException {
        check(level.getServer().isSameThread(), "error.computer.thread");
        check(targets.keySet().equals(archive.images().keySet()) && new HashSet<>(targets.values()).size() == targets.size(),
            "error.computer.incomplete");
        preflight(archive);
        var context = ServerContext.get(level.getServer());
        Path base = DiskStore.directory(context.storageDir());
        Path parent = DiskStore.directory(base.resolve("computer"));
        var reserved = new HashSet<Integer>();
        for (var active : context.registry().getComputers()) reserved.add(active.getID());
        List<Pending> batch = new ArrayList<>();
        for (var entry : targets.entrySet()) {
            var machine = entry.getValue();
            check(machine == blank(level, entry.getKey(), machine.getBlockPos()), "error.computer.replaced");
            int id = ComputerCraftAPI.createUniqueNumberedSaveDir(level.getServer(), "computer");
            Path path = parent.resolve(Integer.toString(id));
            check(id >= 0 && reserved.add(id) && Files.notExists(path, LinkOption.NOFOLLOW_LINKS),
                "error.computer.id_conflict");
            batch.add(new Pending(machine, id, path, archive.images().get(entry.getKey())));
        }

        // No server tick or boot request between allocation, disk verification and attachment.
        int written = 0;
        try {
            for (var p : batch) {
                DiskStore.install(p.path, p.image);
                written++;
            }
            for (var entry : targets.entrySet()) {
                var be = entry.getValue();
                check(be == blank(level, entry.getKey(), be.getBlockPos()), "error.computer.changed_target");
            }
        } catch (IOException | RuntimeException failure) {
            for (int i = 0; i < written; i++) {
                var p = batch.get(i);
                try { DiskStore.rollback(p.path, p.image); }
                catch (IOException cleanup) { failure.addSuppressed(cleanup); }
            }
            throw failure;
        }
        // From here disks may be visible to CC. Never delete a disk once handed to the world.
        for (var p : batch) {
            p.computer.setComputerID(p.id);
            p.computer.setLabel(p.image.label());
            p.computer.setChanged();
        }
        for (var p : batch) {
            check(p.computer.getComputerID() == p.id && Objects.equals(p.computer.getLabel(), p.image.label()),
                "error.computer.verification");
        }
        if (restorePower) {
            for (var p : batch) if (p.image.wasOn()) p.computer.createServerComputer().turnOn();
        }
        return Messages.text("install.complete", batch.size(), archive.onCount(),
            restorePower ? archive.onCount() : 0);
    }

    private Computers() {}
}
