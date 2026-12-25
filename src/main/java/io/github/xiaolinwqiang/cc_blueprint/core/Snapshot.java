package io.github.xiaolinwqiang.cc_blueprint.core;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/** Data contract only. File contents are opaque, including empty files and non-Lua data. */
public final class Snapshot {
    public static final int MAX_COMPUTERS = 256, MAX_ENTRIES = 8192, MAX_BYTES = 16 * 1024 * 1024;
    static final Pattern DEVICE = Pattern.compile(
        "(?i)(?:con|prn|aux|nul|com[1-9¹²³]|lpt[1-9¹²³])(?:\\..*)?");
    public enum Kind { CREATE, SABLE }
    public record Address(int sub, int x, int y, int z) {}
    public record Slot(Address address, String type, String facing) {}
    public record Image(String label, boolean wasOn, Set<String> directories, Map<String, byte[]> files) {
        public Image {
            directories = Collections.unmodifiableSet(new TreeSet<>(directories));
            files = Collections.unmodifiableMap(new TreeMap<>(files));
        }

        public long cost() {
            return directories.size() * 500L + files.values().stream().mapToLong(b -> Math.max(500, b.length)).sum();
        }

        public boolean same(Image other) {
            return Objects.equals(label, other.label) && wasOn == other.wasOn
                && directories.equals(other.directories) && files.size() == other.files.size()
                && files.entrySet().stream().allMatch(e -> Arrays.equals(e.getValue(), other.files.get(e.getKey())));
        }

        public void validate() throws IOException {
            check(label == null || label.length() <= 128, "error.disk.label_length");
            Set<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (var dir : directories) validateEntry(dir, unique);
            for (var file : files.keySet()) validateEntry(file, unique);
        }

        private void validateEntry(String path, Set<String> unique) throws IOException {
            validatePath(path);
            check(unique.add(path), "error.disk.name_collision");
            int slash = path.lastIndexOf('/');
            check(slash < 0 || directories.contains(path.substring(0, slash)), "error.disk.missing_parent");
        }
    }

    public static final class Budget {
        private long bytes;
        private int entries;

        public void consume(long size) throws IOException {
            check(++entries <= MAX_ENTRIES && size >= 0 && size <= MAX_BYTES - bytes,
                "error.disk.limit");
            bytes += size;
        }
    }

    public static void validatePath(String path) throws IOException {
        String[] parts = path.split("/", -1);
        check(path.length() <= 1024 && parts.length <= 32, "error.disk.path_length");
        for (String p : parts) {
            check(!p.isEmpty() && !p.endsWith(".") && !p.endsWith(" ") && !DEVICE.matcher(p).matches()
                && p.chars().noneMatch(c -> c < 32 || "\\:*?\"<>|".indexOf(c) >= 0),
                "error.disk.path");
        }
    }

    /** A safe error key and its arguments, independent of both Minecraft and the server locale. */
    public static final class Problem extends IOException {
        private final Object[] arguments;

        public Problem(String key, Object... arguments) {
            super(key);
            this.arguments = arguments.clone();
        }

        public String key() { return getMessage(); }
        public Object[] arguments() { return arguments.clone(); }
    }

    public static void check(boolean condition, String key, Object... args) throws IOException {
        if (!condition) throw new Problem(key, args);
    }

    private Snapshot() {}
}
