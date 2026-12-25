package io.github.xiaolinwqiang.cc_blueprint.compat;

import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import io.github.xiaolinwqiang.cc_blueprint.core.*;
import io.github.xiaolinwqiang.cc_blueprint.game.Computers;
import dev.rew1nd.sableschematicapi.api.blueprint.*;
import dev.rew1nd.sableschematicapi.blueprint.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.*;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;

public final class PhotomancyBridge implements SableBlueprintEvent {
    // Photomancy callbacks are synchronous. Observe only the operation started by our command.
    private static final ThreadLocal<PhotomancyBridge> ACTIVE = new ThreadLocal<>();
    private BlueprintSaveSession saved;
    private BlueprintPlaceSession placed;
    private boolean ambiguous;

    private PhotomancyBridge() {}

    public static void register() {
        SableBlueprintEventRegistry.register(new PhotomancyBridge());
    }

    @Override public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath("cc_blueprint", "session");
    }

    @Override public void onSaveAfterBlocks(BlueprintSaveSession session, CompoundTag unused) {
        var current = ACTIVE.get();
        if (current == null) return;
        current.ambiguous |= current.saved != null;
        current.saved = session;
    }

    @Override public void onPlaceAfterBlockEntities(BlueprintPlaceSession session, CompoundTag unused) {
        var current = ACTIVE.get();
        if (current == null) return;
        current.ambiguous |= current.placed != null;
        current.placed = session;
    }

    public static CompoundTag export(ServerLevel level, BlockPos from, BlockPos to) throws IOException {
        check(ACTIVE.get() == null, "error.sable.nested");
        var op = new PhotomancyBridge();
        SableBlueprint result;
        ACTIVE.set(op);
        try {
            result = SableBlueprintExporter.export(level, Vec3.atCenterOf(from), Vec3.atCenterOf(to));
        } finally { ACTIVE.remove(); }
        check(result != null && !result.isEmpty() && op.saved != null && op.saved.level() == level && !op.ambiguous,
            "error.sable.selection");
        var root = result.save();
        var sources = new HashMap<BlueprintBlockRef, BlockPos>();
        for (var block : op.saved.savedBlocks().blockEntities()) {
            if (block.blockEntity() instanceof AbstractComputerBlockEntity) {
                check(sources.put(block.ref(), block.storagePos()) == null, "error.sable.duplicate");
            }
        }
        var positions = new LinkedHashMap<Slot,BlockPos>();
        for (var slot : BlueprintIndex.sanitize(Kind.SABLE, root)) {
            var ref = new BlueprintBlockRef(slot.address().sub(), Computers.local(slot));
            var pos = sources.remove(ref);
            check(pos != null, "error.sable.missing", slot.address());
            positions.put(slot, pos);
        }
        check(sources.isEmpty(), "error.sable.source");
        return Archive.pack(Kind.SABLE, root, Computers.capture(level, positions));
    }

    public static Component place(ServerLevel level, Archive archive, BlockPos origin, boolean power) throws IOException {
        check(archive.kind() == Kind.SABLE && ACTIVE.get() == null, "error.sable.kind");
        Computers.preflight(archive);
        var decoded = SableBlueprint.loadWithDiagnostics(archive.structure());
        check(decoded.diagnostics().isEmpty() && decoded.blueprint() != null, "error.sable.decode");
        var op = new PhotomancyBridge();
        SableBlueprintPlacer.Result result;
        ACTIVE.set(op);
        try {
            result = SableBlueprintPlacer.place(level, decoded.blueprint(), Vec3.atCenterOf(origin));
        } finally { ACTIVE.remove(); }
        check(op.placed != null && op.placed.level() == level && !op.ambiguous && result.diagnostics().isEmpty()
            && result.placedSubLevels() == decoded.blueprint().subLevels().size(),
            "error.sable.partial");
        var placed = new HashMap<BlueprintBlockRef, BlueprintPlacedBlock>();
        for (var block : op.placed.placedBlocks().blockEntities()) {
            if (block.blockEntity() instanceof AbstractComputerBlockEntity) {
                check(placed.put(block.ref(), block) == null, "error.sable.overlap");
            }
        }
        var targets = new LinkedHashMap<Slot, AbstractComputerBlockEntity>();
        for (var slot : archive.images().keySet()) {
            var ref = new BlueprintBlockRef(slot.address().sub(), Computers.local(slot));
            var block = placed.remove(ref);
            var pos = op.placed.mapBlock(ref);
            check(block != null && block.storagePos().equals(pos)
                && block.placedSubLevelUuid().equals(result.subLevelUuidMap().get(block.sourceSubLevelUuid())),
                "error.sable.unverified", slot.address());
            var machine = Computers.blank(level, slot, pos);
            check(machine == block.blockEntity(), "error.sable.replaced", slot.address());
            targets.put(slot, machine);
        }
        check(placed.isEmpty(), "error.sable.extra");
        return Computers.install(level, archive, targets, power);
    }
}
