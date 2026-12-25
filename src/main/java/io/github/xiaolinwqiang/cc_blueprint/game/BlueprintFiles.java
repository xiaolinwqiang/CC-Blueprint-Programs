package io.github.xiaolinwqiang.cc_blueprint.game;

import io.github.xiaolinwqiang.cc_blueprint.core.Archive;
import io.github.xiaolinwqiang.cc_blueprint.core.DiskStore;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.*;
import java.nio.file.*;
import java.util.zip.GZIPInputStream;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;

/** Only local, server-managed files. A command never accepts a directory or arbitrary path. */
public final class BlueprintFiles {
    private static final long MAX_COMPRESSED = 32L << 20;
    private static Path path(MinecraftServer server, String name) throws IOException {
        check(name.matches("[A-Za-z0-9_-]{1,64}"), "error.file.name");
        validatePath(name);
        return DiskStore.directory(server.getWorldPath(LevelResource.ROOT).resolve("cc_blueprints")).resolve(name + ".nbt");
    }

    public static Archive read(MinecraftServer server, String name) throws IOException {
        return Archive.unpack(load(path(server, name)));
    }

    private static CompoundTag load(Path path) throws IOException {
        check(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && Files.size(path) <= MAX_COMPRESSED,
            "error.file.invalid");
        try (var input = new DataInputStream(new BufferedInputStream(new GZIPInputStream(
                Files.newInputStream(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS))))) {
            return NbtIo.read(input, NbtAccounter.create(128L << 20));
        }
    }

    public static Component save(MinecraftServer server, String name, CompoundTag data) throws IOException {
        Path file = path(server, name);
        check(Files.notExists(file, LinkOption.NOFOLLOW_LINKS), "error.file.exists");
        Path tmp = Files.createTempFile(file.getParent(), ".saving-", ".tmp");
        try {
            NbtIo.writeCompressed(data, tmp);
            var verified = Archive.unpack(load(tmp));
            Files.move(tmp, file);
            return Messages.text("file.saved", "cc_blueprints/" + file.getFileName(), summary(verified));
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    public static Component summary(Archive archive) {
        int count = 0;
        long bytes = 0;
        for (var disk : archive.images().values()) {
            count += disk.files().size();
            for (byte[] data : disk.files().values()) bytes += data.length;
        }
        return Messages.text("file.summary", archive.kind() == Kind.CREATE ? "Create" : "Sable Photomancy",
            archive.images().size(), archive.onCount(), count, bytes, archive.digest().substring(0, 16));
    }

    private BlueprintFiles() {}
}
