package io.github.xiaolinwqiang.cc_blueprint.core;

import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.BlueprintIndex.*;
import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;
import static org.junit.jupiter.api.Assertions.*;

class ArchiveTest {
    @TempDir Path dir;

    private static CompoundTag template() throws Exception {
        return TagParser.parseTag("""
            {size:[2,1,1],palette:[{Name:"computercraft:computer_advanced",Properties:{state:on,facing:east}}],
             blocks:[{pos:[0,0,0],state:0,nbt:{ComputerId:1,On:1b,Label:Same,Capacity:1145}},
                     {pos:[1,0,0],state:0,nbt:{ComputerId:2,On:0b,Label:Same}}]}
            """);
    }

    private static CompoundTag packed() throws Exception {
        var root = template();
        var slots = sanitize(Kind.CREATE, root.copy());
        var a = new Image("Same", true, Set.of("empty", "lib"), Map.of(
            "lib/raw", new byte[]{0, -1}, ".settings", new byte[0]));
        var b = new Image("Same", false, Set.of(), Map.of("音乐", new byte[]{0, -1}));
        return Archive.pack(Kind.CREATE, root, Map.of(slots.get(0), a, slots.get(1), b));
    }

    @Test void publicExampleMatchesTheDocumentedDisks() throws Exception {
        var root = NbtIo.readCompressed(Path.of("examples/lab.nbt"), NbtAccounter.create(1 << 20));
        var lab = Archive.unpack(root);
        assertEquals(Kind.CREATE, lab.kind());
        assertEquals(2, lab.images().size());
        var script = Files.readAllBytes(Path.of("examples/startup.lua"));
        for (int x : new int[] {2, 4}) {
            var slot = new Slot(new Address(-1, x, 1, 1), "computercraft:computer_advanced", "south");
            var disk = lab.images().get(slot);
            assertNotNull(disk);
            assertEquals("Motor", disk.label());
            assertEquals(x == 2, disk.wasOn());
            assertTrue(disk.directories().isEmpty());
            assertEquals(Set.of("role.txt", "startup.lua"), disk.files().keySet());
            assertArrayEquals(script, disk.files().get("startup.lua"));
            assertEquals(x == 2 ? "SORTER" : "PUMP",
                new String(disk.files().get("role.txt"), java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    @Test void fullRoundTripAndIndependentCopies() throws Exception {
        var input = packed();
        assertEquals(2, input.getCompound(KEY).getCompound("blobs").size());
        var file = dir.resolve("test.nbt");
        NbtIo.writeCompressed(input, file);
        var out = Archive.unpack(NbtIo.readCompressed(file, NbtAccounter.create(1 << 20)));
        assertEquals(1, out.onCount());
        assertEquals(2, out.images().size());
        assertFalse(out.structure().contains(KEY));
        for (var tag : out.structure().getList("blocks", Tag.TAG_COMPOUND)) {
            assertEquals(Set.of("id"), ((CompoundTag) tag).getCompound("nbt").getAllKeys());
        }
        var images = new ArrayList<>(out.images().values());
        assertEquals("Same", images.getFirst().label());
        assertEquals("Same", images.getLast().label());
        assertTrue(images.getFirst().wasOn());
        assertFalse(images.getLast().wasOn());
        assertTrue(images.getFirst().files().containsKey(".settings"));
        assertEquals(2000, images.getFirst().cost());
        Path one = dir.resolve("1"), two = dir.resolve("2");
        DiskStore.install(one, images.getFirst());
        DiskStore.install(two, images.getFirst());
        assertTrue(Files.isDirectory(one.resolve("empty")));
        Files.writeString(one.resolve("lib/raw"), "later edit");
        assertThrows(IOException.class, () -> DiskStore.install(one, images.getLast()));
        DiskStore.rollback(one, images.getFirst());
        assertEquals("later edit", Files.readString(one.resolve("lib/raw")));
        assertArrayEquals(new byte[]{0, -1}, Files.readAllBytes(two.resolve("lib/raw")));
        DiskStore.rollback(two, images.getFirst());
        assertFalse(Files.exists(two));
    }

    @Test void absentLabelAndEmptyLabelRemainDistinct() throws Exception {
        var root = template();
        var slots = sanitize(Kind.CREATE, root.copy());
        var result = Archive.unpack(Archive.pack(Kind.CREATE, root, Map.of(
            slots.get(0), new Image(null, false, Set.of(), Map.of()),
            slots.get(1), new Image("", false, Set.of(), Map.of()))));
        assertNull(result.images().get(slots.get(0)).label());
        assertEquals("", result.images().get(slots.get(1)).label());
    }

    @Test void rejectDamagedAndOrdinarySchematics() throws Exception {
        var a = packed();
        a.putString("other", "changed");
        assertThrows(IOException.class, () -> Archive.unpack(a));
        var b = packed();
        b.getCompound(KEY).getList("computers", Tag.TAG_COMPOUND).getCompound(0).remove("wasOn");
        assertThrows(IOException.class, () -> Archive.unpack(b));
        var c = packed();
        var payload = c.getCompound(KEY);
        payload.getList("computers", Tag.TAG_COMPOUND).getCompound(1).putIntArray("at", new int[]{-1,0,0,0});
        payload.remove("packageDigest");
        payload.putString("packageDigest", Archive.hash(payload));
        assertThrows(IOException.class, () -> Archive.unpack(c));
        assertThrows(IOException.class, () -> Archive.unpack(template()));
    }

    @Test void rejectUnsafeDisksAndExpandedSize() throws Exception {
        for (String name : List.of("", "../file", "c:/file", "/root", "sub//x", "sub\\x", "CON", "x.", ".", "a:b")) {
            assertThrows(IOException.class, () -> validatePath(name));
        }
        assertThrows(IOException.class, () -> new Image(null, false, Set.of(), Map.of(
            "Foo", new byte[0], "foo", new byte[0])).validate());
        assertThrows(IOException.class, () -> new Image(null, false, Set.of(), Map.of("missing/foo", new byte[0])).validate());
        Budget budget = new Budget();
        budget.consume(MAX_BYTES);
        assertThrows(IOException.class, () -> budget.consume(1));
    }

    private static CompoundTag repeatedPositions(Kind kind) throws Exception {
        if (kind == Kind.CREATE) {
            var root = TagParser.parseTag("{size:[6,1,4]}");
            root.put("palette", template().get("palette"));
            var blocks = new ListTag();
            for (int i = 0; i < 24; i++) {
                blocks.add(TagParser.parseTag("{pos:[%d,0,%d],state:0,nbt:{ComputerId:%d,Label:Same}}"
                    .formatted(i % 6, i / 6, i)));
            }
            root.put("blocks", blocks);
            return root;
        }
        // Several independent substructures use the same local coordinates.
        var root = TagParser.parseTag("{version:1,global_extra_data:{}}");
        var levels = new ListTag();
        for (int i = 0; i < 24; i++) {
            levels.add(TagParser.parseTag("""
                {id:%d,block_palette:[{Name:"computercraft:computer_advanced",Properties:{state:on,facing:east}}],
                 blocks:[{palette_id:0,block_entity_data_id:0,local_pos:{x:0,y:0,z:0}}],
                 block_entities:[{id:"computercraft:computer_advanced",ComputerId:%d,Label:Same,On:1b}]}
                """.formatted(i, i)));
        }
        root.put("sub_levels", levels);
        return root;
    }

    @Test void sameLabelDisksStayDistinctInBothFormats() throws Exception {
        for (Kind kind : Kind.values()) {
            var root = repeatedPositions(kind);
            var slots = sanitize(kind, root.copy());
            assertEquals(24, slots.size());
            var data = new LinkedHashMap<Slot, Image>();
            for (int i = 0; i < slots.size(); i++) {
                data.put(slots.get(i), new Image("Same", i % 2 == 0, Set.of(), Map.of("binary", new byte[]{(byte) i})));
            }
            var outFile = dir.resolve(kind + ".nbt");
            NbtIo.writeCompressed(Archive.pack(kind, root, data), outFile);
            var restored = Archive.unpack(NbtIo.readCompressed(outFile, NbtAccounter.create(128L << 20)));
            assertEquals(12, restored.onCount());
            assertEquals(data.keySet(), restored.images().keySet());
            data.forEach((slot, image) -> assertTrue(image.same(restored.images().get(slot))));
            assertFalse(restored.structure().toString().contains("ComputerId:"));
        }
    }
}
