package io.github.xiaolinwqiang.cc_blueprint.compat;

import com.simibubi.create.content.schematics.SchematicAndQuillItem;
import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import io.github.xiaolinwqiang.cc_blueprint.core.*;
import io.github.xiaolinwqiang.cc_blueprint.game.Computers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;

public final class CreateBridge {
    public static CompoundTag export(ServerLevel level, BlockPos a, BlockPos b) throws IOException {
        var box = BoundingBox.fromCorners(a, b);
        var min = new BlockPos(box.minX(), box.minY(), box.minZ());
        var size = new BlockPos(box.getXSpan(), box.getYSpan(), box.getZSpan());
        check(level.hasChunksAt(min, BlockPos.max(a, b)), "error.create.unloaded");
        // Same in-memory template and glue clipping as Create's SchematicExport.
        // Do not write an intermediate raw .nbt containing source IDs.
        var template = new StructureTemplate();
        template.fillFromWorld(level, min, size, true, Blocks.AIR);
        var root = template.save(new CompoundTag());
        SchematicAndQuillItem.replaceStructureVoidWithAir(root);
        SchematicAndQuillItem.clampGlueBoxes(level, new AABB(Vec3.atLowerCornerOf(min),
            Vec3.atLowerCornerOf(min.offset(size))), root);
        var positions = new LinkedHashMap<Slot,BlockPos>();
        for (var slot : BlueprintIndex.sanitize(Kind.CREATE, root)) {
            positions.put(slot, min.offset(Computers.local(slot)));
        }
        return Archive.pack(Kind.CREATE, root, Computers.capture(level, positions));
    }

    /** Privileged, trusted local structure import. Does not consume items or emulate a cannon. */
    public static Component place(ServerLevel level, Archive archive, BlockPos origin, boolean power) throws IOException {
        check(archive.kind() == Kind.CREATE, "error.create.kind");
        Computers.preflight(archive);
        var template = new StructureTemplate();
        template.load(level.holderLookup(Registries.BLOCK), archive.structure());
        var size = template.getSize();
        check(size.getX() > 0 && size.getY() > 0 && size.getZ() > 0
            && size.getX() <= 512 && size.getY() <= 512 && size.getZ() <= 512, "error.create.size");
        for (var tag : archive.structure().getList("blocks", 10)) {
            var p = ((CompoundTag) tag).getList("pos", 3);
            int x = p.getInt(0), y = p.getInt(1), z = p.getInt(2);
            check(x >= 0 && x < size.getX() && y >= 0 && y < size.getY() && z >= 0 && z < size.getZ(),
                "error.create.bounds");
            var at = origin.offset(x, y, z);
            check(level.isInWorldBounds(at) && level.getWorldBorder().isWithinBounds(at) && level.hasChunkAt(at)
                && level.isEmptyBlock(at) && level.getBlockEntity(at) == null, "error.create.occupied", at);
        }
        check(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2),
            "error.create.partial");
        var targets = new LinkedHashMap<Slot, AbstractComputerBlockEntity>();
        for (var slot : archive.images().keySet()) {
            var pos = origin.offset(Computers.local(slot));
            targets.put(slot, Computers.blank(level, slot, pos));
        }
        return Computers.install(level, archive, targets, power);
    }

    private CreateBridge() {}
}
