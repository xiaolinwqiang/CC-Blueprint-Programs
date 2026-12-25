package io.github.xiaolinwqiang.cc_blueprint.core;

import net.minecraft.nbt.*;
import java.io.*;
import java.security.*;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.BlueprintIndex.*;
import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;
import static net.minecraft.nbt.Tag.*;

/** Versioned attachment. Digests bind a snapshot to a structure, they do not prove authorship. */
public record Archive(Kind kind, CompoundTag structure, Map<Slot, Image> images, String digest) {
    public static CompoundTag pack(Kind kind, CompoundTag root, Map<Slot, Image> images) throws IOException {
        var target = container(kind, root);
        check(!target.contains(KEY), "error.archive.exists");
        var slots = sanitize(kind, root);
        check(images.keySet().equals(Set.copyOf(slots)), "error.archive.selection");
        var attachment = new CompoundTag();
        attachment.putInt("schemaVersion", 1);
        attachment.putString("kind", kind.name());
        attachment.putString("structureDigest", hash(root));
        var records = new ListTag();
        var blobs = new CompoundTag();
        Budget budget = new Budget();
        for (var slot : slots) {
            var image = images.get(slot);
            image.validate();
            var r = new CompoundTag();
            Address a = slot.address();
            r.putIntArray("at", new int[]{a.sub(), a.x(), a.y(), a.z()});
            r.putString("type", slot.type());
            r.putString("facing", slot.facing());
            r.putBoolean("hasLabel", image.label() != null);
            if (image.label() != null) r.putString("label", image.label());
            r.putBoolean("wasOn", image.wasOn());
            var dirs = new ListTag();
            for (var dir : image.directories()) {
                budget.consume(0);
                dirs.add(StringTag.valueOf(dir));
            }
            r.put("directories", dirs);
            var files = new ListTag();
            for (var e : image.files().entrySet()) {
                byte[] data = e.getValue();
                budget.consume(data.length);
                String key = sha(data);
                if (!blobs.contains(key)) blobs.putByteArray(key, data);
                var entry = new CompoundTag();
                entry.putString("path", e.getKey());
                entry.putInt("length", data.length);
                entry.putString("sha256", key);
                files.add(entry);
            }
            r.put("files", files);
            records.add(r);
        }
        attachment.put("computers", records);
        attachment.put("blobs", blobs);
        attachment.putString("packageDigest", hash(attachment));
        target.put(KEY, attachment);
        return root;
    }

    /** Consumes a freshly read tag. The returned structure has no attachment or original computer identity. */
    public static Archive unpack(CompoundTag root) throws IOException {
        Kind kind = root.contains("sub_levels") ? Kind.SABLE : Kind.CREATE;
        var target = container(kind, root);
        check(target.contains(KEY, TAG_COMPOUND), "error.archive.missing");
        var attachment = target.getCompound(KEY);
        target.remove(KEY);
        check(integer(attachment, "schemaVersion") == 1 && kind.name().equals(attachment.getString("kind")),
            "error.archive.version");
        String digest = attachment.getString("packageDigest");
        attachment.remove("packageDigest");
        check(hash(attachment).equals(digest), "error.archive.checksum");
        check(hash(root).equals(attachment.getString("structureDigest")), "error.archive.structure");
        var slots = new HashSet<>(sanitize(kind, root));
        var records = list(attachment, "computers", TAG_COMPOUND);
        check(records.size() == slots.size() && attachment.contains("blobs", TAG_COMPOUND), "error.archive.incomplete");
        var blobs = attachment.getCompound("blobs");
        var used = new HashSet<String>();
        var images = new LinkedHashMap<Slot, Image>();
        Budget budget = new Budget();
        for (Tag t : records) {
            var r = (CompoundTag) t;
            int[] p = r.getIntArray("at");
            check(p.length == 4, "error.archive.position");
            var slot = new Slot(new Address(p[0], p[1], p[2], p[3]), r.getString("type"), r.getString("facing"));
            check(slots.remove(slot), "error.archive.slot");
            boolean label = flag(r, "hasLabel");
            check(label ? r.contains("label", TAG_STRING) : !r.contains("label"), "error.archive.label");
            var dirs = new TreeSet<String>();
            for (Tag dir : list(r, "directories", TAG_STRING)) {
                budget.consume(0);
                check(dirs.add(dir.getAsString()), "error.archive.directory");
            }
            var files = new TreeMap<String, byte[]>();
            for (Tag f : list(r, "files", TAG_COMPOUND)) {
                var file = (CompoundTag) f;
                String key = file.getString("sha256");
                check(blobs.contains(key, TAG_BYTE_ARRAY), "error.archive.missing_data");
                byte[] bytes = blobs.getByteArray(key);
                budget.consume(bytes.length);
                check(bytes.length == integer(file, "length") && (!used.add(key) || sha(bytes).equals(key)), "error.archive.file_checksum");
                check(files.put(file.getString("path"), bytes) == null, "error.archive.duplicate");
            }
            Image image = new Image(label ? r.getString("label") : null, flag(r, "wasOn"), dirs, files);
            image.validate();
            images.put(slot, image);
        }
        check(used.equals(blobs.getAllKeys()), "error.archive.unused");
        return new Archive(kind, root, Collections.unmodifiableMap(images), digest);
    }

    public long onCount() { return images.values().stream().filter(Image::wasOn).count(); }

    private static boolean flag(CompoundTag tag, String name) throws IOException {
        check(tag.contains(name, TAG_BYTE) && (tag.getByte(name) == 0 || tag.getByte(name) == 1), "error.archive.flag", name);
        return tag.getBoolean(name);
    }

    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static String sha(byte[] data) { return HexFormat.of().formatHex(sha256().digest(data)); }

    // NBT compound order is not part of its semantics. Keep list order and primitive type IDs.
    static String hash(Tag tag) throws IOException {
        var digest = sha256();
        try (var out = new DataOutputStream(new BufferedOutputStream(
                new DigestOutputStream(OutputStream.nullOutputStream(), digest)))) {
            canonical(out, tag);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void canonical(DataOutputStream out, Tag tag) throws IOException {
        out.writeByte(tag.getId());
        if (tag instanceof CompoundTag compound) {
            out.writeInt(compound.size());
            for (String key : new TreeSet<>(compound.getAllKeys())) {
                out.writeUTF(key);
                canonical(out, compound.get(key));
            }
        } else if (tag instanceof ListTag list) {
            out.writeInt(list.size());
            for (Tag child : list) canonical(out, child);
        } else tag.write(out);
    }
}
