package io.github.xiaolinwqiang.cc_blueprint.compat;

import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import io.github.xiaolinwqiang.cc_blueprint.core.*;
import io.github.xiaolinwqiang.cc_blueprint.game.*;
import java.io.UncheckedIOException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.IOException;
import java.util.*;
import java.util.function.Predicate;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.*;

/** A temporary capability for a single, explicitly authorised, in-memory cannon job. */
public final class CannonJobs {
    private static final Map<SchematicannonBlockEntity, CannonJobs> JOBS = new IdentityHashMap<>();
    private static final Map<LaunchedItem, CannonJobs> FLIGHTS = new IdentityHashMap<>();
    private static final ThreadLocal<CannonJobs> LOADING = new ThreadLocal<>();

    private final SchematicannonBlockEntity cannon;
    private final ServerLevel level;
    interface Owner {
        boolean authorized();
        void send(Component text);
    }
    private final Owner owner;
    private final ItemStack ticket;
    private final Archive archive;
    private final boolean power;
    private final Map<BlockPos, Slot> targets = new HashMap<>();
    private final Map<Slot, AbstractComputerBlockEntity> landed = new LinkedHashMap<>();
    private Archive oriented;
    private boolean verified;
    private boolean finished;

    private CannonJobs(SchematicannonBlockEntity cannon, ServerLevel level, Owner owner, Archive archive, boolean power) {
        this.cannon = cannon;
        this.archive = archive;
        this.power = power;
        this.level = level;
        this.owner = owner;
        ticket = cannon.inventory.getStackInSlot(0).copy();
    }

    public static Component watch(ServerPlayer player, BlockPos at, Archive archive, boolean power) throws IOException {
        var players = player.serverLevel().getServer().getPlayerList();
        var id = player.getUUID();
        return start(player.serverLevel(), at, archive, power, new Owner() {
            @Override public boolean authorized() {
                return players.getPlayer(id) == player && BlueprintCommands.authorized(player);
            }
            @Override public void send(Component text) {
                if (players.getPlayer(id) == player) player.sendSystemMessage(text);
            }
        });
    }

    static Component start(ServerLevel level, BlockPos at, Archive archive, boolean power, Owner owner) throws IOException {
        check(owner.authorized(), "error.cannon.permission");
        check(archive.kind() == Kind.CREATE, "error.cannon.kind");
        var block = level.getBlockEntity(at);
        check(block instanceof SchematicannonBlockEntity, "error.cannon.required");
        var cannon = (SchematicannonBlockEntity) block;
        check(!JOBS.containsKey(cannon) && JOBS.size() < 4, "error.cannon.busy");
        check(!cannon.printer.isLoaded() && cannon.flyingBlocks.isEmpty()
            && cannon.state == SchematicannonBlockEntity.State.STOPPED, "error.cannon.active");
        Computers.preflight(archive);
        var job = new CannonJobs(cannon, level, owner, archive, power);
        check(job.ticket.getItem() instanceof SchematicItem, "error.cannon.ticket");
        JOBS.put(cannon, job);
        return Messages.text("cannon.linked", power ? Messages.text("cannon.restore") : Messages.text("cannon.off"));
    }

    public static Component cancel(ServerPlayer player, BlockPos at) throws IOException {
        var job = JOBS.get(player.serverLevel().getBlockEntity(at));
        check(job != null, "error.cannon.no_job");
        job.remove();
        return Messages.text("cannon.cancelled");
    }

    private boolean valid() {
        return owner.authorized() && !cannon.isRemoved()
            && level.hasChunkAt(cannon.getBlockPos()) && level.getBlockEntity(cannon.getBlockPos()) == cannon;
    }

    public static void sweep() {
        for (var job : List.copyOf(JOBS.values())) {
            if (!job.valid()) job.stop(Messages.text("error.cannon.unavailable"));
        }
    }

    public static void clear() {
        JOBS.clear();
        FLIGHTS.clear();
        LOADING.remove();
    }

    private void remove() {
        JOBS.remove(cannon);
        FLIGHTS.values().removeIf(v -> v == this);
    }

    private void notifyOwner(Component text) {
        owner.send(Messages.text("notice", text));
    }

    private void stop(Component why) {
        remove();
        notifyOwner(Messages.text("cannon.stopped", why));
    }

    private static CannonJobs jobFor(Object self) {
        if (!(self instanceof SchematicannonBlockEntity cannon) || !(cannon.getLevel() instanceof ServerLevel)) return null;
        return JOBS.get(cannon);
    }

    /** Match the NBT actually parsed by the printer, not a filename or a nearby build. */
    public static void loading(Object self, ItemStack stack, Runnable load) {
        var job = jobFor(self);
        if (job == null) { load.run(); return; }
        if (job.verified || !job.valid() || !ItemStack.isSameItemSameComponents(job.ticket, stack)) {
            job.stop(Messages.text("error.cannon.changed"));
            job.cannon.state = SchematicannonBlockEntity.State.STOPPED;
            return;
        }
        LOADING.set(job);
        try {
            load.run();
            if (!job.verified || job.cannon.printer.isErrored() || !job.cannon.printer.isLoaded()) {
                throw new Problem("error.cannon.unverified");
            }
            job.bindTargets();
        } catch (IOException | RuntimeException failure) {
            job.cannon.state = SchematicannonBlockEntity.State.STOPPED;
            job.stop(failure instanceof IOException || failure instanceof UncheckedIOException
                ? Messages.failure(failure) : Messages.text("error.cannon.load"));
        } finally { LOADING.remove(); }
    }

    public static CompoundTag beforeTemplateLoad(CompoundTag tag) {
        var job = LOADING.get();
        if (job == null) return tag;
        try {
            var loaded = Archive.unpack(tag);
            check(!job.verified && loaded.kind() == Kind.CREATE && loaded.digest().equals(job.archive.digest()),
                "error.cannon.mismatch");
            job.verified = true;
            return loaded.structure();
        } catch (IOException invalid) {
            throw new UncheckedIOException(invalid);
        }
    }

    private void bindTargets() throws IOException {
        var settings = SchematicItem.getSettings(ticket, true);
        BlockPos anchor = cannon.printer.getAnchor();
        var transformed = new LinkedHashMap<Slot,Image>();
        for (var entry : archive.images().entrySet()) {
            Slot original = entry.getKey();
            BlockPos pos = anchor.offset(StructureTemplate.calculateRelativePosition(settings, Computers.local(original)));
            Direction before = Direction.byName(original.facing());
            Direction facing = settings.getRotation().rotate(settings.getMirror().mirror(Objects.requireNonNull(before)));
            Slot slot = new Slot(original.address(), original.type(), facing.getName());
            check(level.hasChunkAt(pos) && level.isEmptyBlock(pos) && level.getBlockEntity(pos) == null,
                "error.cannon.occupied", pos);
            for (var other : JOBS.values()) {
                check(other.level != level || !other.targets.containsKey(pos), "error.cannon.reserved", pos);
            }
            targets.put(pos, slot);
            transformed.put(slot, entry.getValue());
        }
        oriented = new Archive(Kind.CREATE, archive.structure(), transformed, archive.digest());
    }

    public static Predicate<ItemStack> filter(Object self, Predicate<ItemStack> original) {
        if (jobFor(self) == null) return original;
        return original.and(stack -> !BlueprintIndex.TYPES.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
            || stack.getComponentsPatch().isEmpty());
    }

    public static void launched(Object self) {
        var job = jobFor(self);
        if (job == null || !job.verified || job.finished) return;
        FLIGHTS.put(job.cannon.flyingBlocks.getLast(), job);
    }

    public static void place(Object shot, Level level, Runnable place) {
        if (!(level instanceof ServerLevel)) { place.run(); return; }
        var job = FLIGHTS.remove(shot);
        if (job == null) { place.run(); return; }
        var item = (LaunchedItem.ForBlockState) shot;
        BlockPos pos = item.target;
        var slot = job.targets.get(pos);
        if (level != job.level || !level.hasChunkAt(pos) || level.getBlockEntity(pos) instanceof AbstractComputerBlockEntity
            || (slot != null && (!level.isEmptyBlock(pos) || level.getBlockEntity(pos) != null))) {
            job.stop(Messages.text("error.cannon.impact", pos));
            return;
        }
        if (slot == null) { place.run(); return; }
        // Identity, label and power must never be inherited from item components or template NBT.
        if (!item.stack.getComponentsPatch().isEmpty() || job.landed.containsKey(slot)) {
            job.stop(Messages.text("error.cannon.custom", pos));
            return;
        }
        item.data = null;
        place.run();
        try {
            job.landed.put(slot, Computers.blank(job.level, slot, pos));
        } catch (IOException mismatch) {
            job.stop(Messages.failure(mismatch));
        }
    }

    public static void finished(Object self) {
        var job = jobFor(self);
        if (job != null) job.finished = true;
    }

    public static void afterTick(Object self) {
        var job = jobFor(self);
        if (job == null) return;
        if (!job.finished) {
            if (job.verified && !job.cannon.printer.isLoaded()
                || !ItemStack.isSameItemSameComponents(job.ticket, job.cannon.inventory.getStackInSlot(0))) {
                job.stop(Messages.text("error.cannon.reset"));
            }
            return;
        }
        if (!job.cannon.flyingBlocks.isEmpty()) return;
        job.remove();
        try {
            check(job.valid() && job.oriented != null, "error.cannon.expired");
            for (var entry : job.targets.entrySet()) {
                check(job.landed.containsKey(entry.getValue()), "error.cannon.missing", entry.getKey());
            }
            job.notifyOwner(Computers.install(job.level, job.oriented, job.landed, job.power));
        } catch (IOException | RuntimeException ex) {
            job.notifyOwner(Messages.text("cannon.aborted", Messages.failure(ex)));
        }
    }
}
