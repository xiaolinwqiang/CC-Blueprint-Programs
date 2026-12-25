package io.github.xiaolinwqiang.cc_blueprint.core;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;

/** Only reads a CC local directory, never the Lua virtual filesystem or any mounted peripherals. */
public final class DiskStore {
    public static Path directory(Path dir) throws IOException {
        if (Files.notExists(dir, NOFOLLOW_LINKS)) Files.createDirectory(dir);
        check(Files.isDirectory(dir, NOFOLLOW_LINKS), "error.disk.directory");
        return dir;
    }

    public static Image read(Path root, String label, boolean on, Budget budget) throws IOException {
        var dirs = new TreeSet<String>();
        var files = new TreeMap<String, byte[]>();
        if (!Files.notExists(root, NOFOLLOW_LINKS)) {
            check(Files.isDirectory(root, NOFOLLOW_LINKS), "error.disk.local_root");
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                private String name(Path p) throws IOException {
                    String path = root.relativize(p).toString().replace(p.getFileSystem().getSeparator(), "/");
                    validatePath(path);
                    return path;
                }
                @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    if (!root.equals(dir)) {
                        budget.consume(0);
                        dirs.add(name(dir));
                    }
                    return FileVisitResult.CONTINUE;
                }
                @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    check(attrs.isRegularFile(), "error.disk.special_file");
                    String path = name(file);
                    budget.consume(attrs.size());
                    try (var in = Files.newInputStream(file, READ, NOFOLLOW_LINKS)) {
                        byte[] bytes = in.readNBytes((int) attrs.size() + 1);
                        check(bytes.length == attrs.size(), "error.disk.changed");
                        files.put(path, bytes);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        var image = new Image(label, on, dirs, files);
        image.validate();
        return image;
    }

    /** New, exclusively owned directory. No replace, even for an empty pre-existing disk. */
    public static void install(Path root, Image image) throws IOException {
        image.validate();
        Files.createDirectory(root);
        try {
            for (String dir : image.directories()) Files.createDirectory(root.resolve(dir));
            for (var file : image.files().entrySet()) {
                Files.write(root.resolve(file.getKey()), file.getValue(), CREATE_NEW, WRITE, NOFOLLOW_LINKS);
            }
            check(image.same(read(root, image.label(), image.wasOn(), new Budget())), "error.disk.readback");
        } catch (IOException | RuntimeException error) {
            try { rollback(root, image); } catch (IOException cleanup) { error.addSuppressed(cleanup); }
            throw error;
        }
    }

    /** Only undo files that still match this transaction. Never recursively delete a disk. */
    public static void rollback(Path root, Image image) throws IOException {
        if (!Files.isDirectory(root, NOFOLLOW_LINKS)) return;
        for (String dir : image.directories()) {
            Path path = root.resolve(dir);
            if (Files.exists(path, NOFOLLOW_LINKS) && !Files.isDirectory(path, NOFOLLOW_LINKS)) return;
        }
        for (var e : image.files().entrySet()) {
            Path path = root.resolve(e.getKey());
            if (!Files.isRegularFile(path, NOFOLLOW_LINKS)) continue;
            boolean match;
            try (var in = Files.newInputStream(path, READ, NOFOLLOW_LINKS)) {
                match = Arrays.equals(e.getValue(), in.readNBytes(e.getValue().length + 1));
            }
            if (match) Files.delete(path);
        }
        for (String dir : new TreeSet<>(image.directories()).descendingSet()) removeEmpty(root.resolve(dir));
        removeEmpty(root);
    }

    private static void removeEmpty(Path dir) throws IOException {
        try { Files.deleteIfExists(dir); } catch (DirectoryNotEmptyException keepPlayerEdits) { /* preserve */ }
    }

    private DiskStore() {}
}
