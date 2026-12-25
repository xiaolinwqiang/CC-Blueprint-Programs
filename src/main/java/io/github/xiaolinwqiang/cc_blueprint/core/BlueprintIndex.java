package io.github.xiaolinwqiang.cc_blueprint.core;

import net.minecraft.nbt.*;
import java.io.IOException;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;
import static net.minecraft.nbt.Tag.*;

/** The two supported on-disk geometries. Only a copy of the structure is ever sanitised. */
public final class BlueprintIndex {
    public static final Set<String> TYPES = Set.of("computercraft:computer_normal", "computercraft:computer_advanced");
    public static final String KEY = "cc_blueprint:programs";

    public static CompoundTag container(Kind kind, CompoundTag root) throws IOException {
        if (kind == Kind.CREATE) return root;
        check(root.contains("global_extra_data", TAG_COMPOUND), "error.structure.global");
        return root.getCompound("global_extra_data");
    }

    public static List<Slot> sanitize(Kind kind, CompoundTag root) throws IOException {
        var result = new ArrayList<Slot>();
        if (kind == Kind.CREATE) {
            check(!root.contains("palettes"), "error.structure.palettes");
            scan(root, -1, result);
        } else {
            check(root.getInt("version") == 1, "error.structure.version");
            Set<Integer> ids = new HashSet<>();
            for (Tag t : list(root, "sub_levels", TAG_COMPOUND)) {
                CompoundTag sub = (CompoundTag) t;
                int id = integer(sub, "id");
                check(id >= 0 && ids.add(id), "error.structure.sub_id");
                scan(sub, id, result);
            }
        }
        check(!result.isEmpty(), "error.structure.no_computers");
        return List.copyOf(result);
    }

    private static void scan(CompoundTag root, int sub, List<Slot> out) throws IOException {
        boolean create = sub == -1;
        var palette = list(root, create ? "palette" : "block_palette", TAG_COMPOUND);
        var blocks = list(root, "blocks", TAG_COMPOUND);
        var entities = create ? null : list(root, "block_entities", TAG_COMPOUND);
        var positions = new HashSet<Address>();
        var used = new HashSet<Integer>();
        check(blocks.size() <= 524288, "error.structure.size");
        for (Tag t : blocks) {
            var block = (CompoundTag) t;
            int index = integer(block, create ? "state" : "palette_id");
            check(index >= 0 && index < palette.size(), "error.structure.palette_index");
            CompoundTag state = palette.getCompound(index);
            String type = state.getString("Name");
            Address pos;
            if (create) {
                ListTag p = list(block, "pos", TAG_INT);
                check(p.size() == 3, "error.structure.position");
                pos = new Address(sub, p.getInt(0), p.getInt(1), p.getInt(2));
            } else {
                var p = block.getCompound("local_pos");
                pos = new Address(sub, integer(p, "x"), integer(p, "y"), integer(p, "z"));
            }
            check(positions.add(pos), "error.structure.overlap");
            int data = -1;
            if (!create && block.contains("block_entity_data_id")) {
                data = integer(block, "block_entity_data_id");
                check(data >= 0 && data < entities.size() && used.add(data), "error.structure.entity");
            }
            if (!TYPES.contains(type)) {
                check(!type.startsWith("computercraft:computer_") && !type.startsWith("computercraft:turtle_"),
                    "error.structure.unsupported");
                continue;
            }
            check(out.size() < MAX_COMPUTERS, "error.structure.limit");
            var properties = state.getCompound("Properties");
            String facing = properties.getString("facing");
            check(Set.of("north","south","west","east").contains(facing), "error.structure.facing");
            out.add(new Slot(pos, type, facing));
            properties.putString("state", "off");
            // Rebuild from scratch. No old ComputerId, On, components, Label or custom capacity.
            CompoundTag clean = new CompoundTag();
            clean.putString("id", type);
            if (create) block.put("nbt", clean);
            else if (data >= 0) entities.set(data, clean);
        }
    }

    static int integer(CompoundTag tag, String name) throws IOException {
        check(tag.contains(name, TAG_INT), "error.structure.integer", name);
        return tag.getInt(name);
    }

    static ListTag list(CompoundTag parent, String key, int type) throws IOException {
        check(parent.get(key) instanceof ListTag, "error.structure.list", key);
        var list = (ListTag) parent.get(key);
        check(list.isEmpty() || list.getElementType() == type, "error.structure.list_type", key);
        return list;
    }

    private BlueprintIndex() {}
}
