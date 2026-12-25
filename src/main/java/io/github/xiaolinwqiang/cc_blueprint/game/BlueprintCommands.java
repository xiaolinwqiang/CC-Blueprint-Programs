package io.github.xiaolinwqiang.cc_blueprint.game;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.xiaolinwqiang.cc_blueprint.compat.*;
import io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.Kind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import static io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.check;
import static net.minecraft.commands.Commands.*;

public final class BlueprintCommands {
    public static boolean authorized(ServerPlayer player) {
        var server = player.getServer();
        return server != null && (player.hasPermissions(4) || server.isSingleplayerOwner(player.getGameProfile()));
    }

    public static void register(RegisterCommandsEvent event) {
        var root = literal("ccbp").requires(s -> s.getEntity() instanceof ServerPlayer p && authorized(p));
        root.executes(c -> run(c, BlueprintCommands::help));
        root.then(literal("help").executes(c -> run(c, BlueprintCommands::help)));
        root.then(literal("inspect").then(argument("name", StringArgumentType.word()).executes(c ->
            run(c, () -> BlueprintFiles.summary(BlueprintFiles.read(c.getSource().getServer(), name(c)))))));
        var export = literal("export");
        if (ModList.get().isLoaded("create")) {
            export.then(export(Kind.CREATE));
            root.then(destination("watch", true));
            root.then(literal("cancel").then(argument("pos", BlockPosArgument.blockPos()).executes(c ->
                run(c, () -> CannonJobs.cancel(c.getSource().getPlayerOrException(), BlockPosArgument.getLoadedBlockPos(c, "pos"))))));
        }
        if (ModList.get().isLoaded("sable_schematic_api")) export.then(export(Kind.SABLE));
        if (!export.getArguments().isEmpty()) root.then(export);
        root.then(destination("place", false));
        event.getDispatcher().register(root);
    }

    private static Component help() {
        var help = Component.literal("CC Blueprint Programs").withStyle(net.minecraft.ChatFormatting.AQUA, net.minecraft.ChatFormatting.BOLD);
        var body = Component.empty().append(help);
        boolean create = ModList.get().isLoaded("create");
        boolean sable = ModList.get().isLoaded("sable_schematic_api");
        if (create) body.append("\n").append(Messages.text("help.export", "create"));
        if (sable) body.append("\n").append(Messages.text("help.export", "sable"));
        body.append("\n").append(Messages.text("help.inspect"));
        if (create || sable) body.append("\n").append(Messages.text("help.place"));
        else body.append("\n").append(Messages.text("help.adapter"));
        if (create) body.append("\n").append(Messages.text("help.cannon"));
        return body.append("\n").append(Messages.text("help.safety"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> export(Kind kind) {
        var to = argument("to", BlockPosArgument.blockPos());
        to.executes(c -> run(c, () -> {
            var warning = Messages.text("export.warning");
            return kind == Kind.SABLE ? Messages.text("export.sable_warning", warning) : warning;
        }));
        to.then(literal("confirm").executes(c -> run(c, () -> {
            var from = BlockPosArgument.getLoadedBlockPos(c, "from");
            var end = BlockPosArgument.getLoadedBlockPos(c, "to");
            long x = Math.abs(end.getX() - from.getX()) + 1L;
            long y = Math.abs(end.getY() - from.getY()) + 1L;
            long z = Math.abs(end.getZ() - from.getZ()) + 1L;
            check(x <= 512 && y <= 512 && z <= 512 && x*y*z <= 1048576, "error.command.size");
            var level = c.getSource().getLevel();
            var result = kind == Kind.CREATE ? CreateBridge.export(level, from, end)
                : PhotomancyBridge.export(level, from, end);
            return BlueprintFiles.save(level.getServer(), name(c), result);
        })));
        return literal(kind == Kind.CREATE ? "create" : "sable")
            .then(argument("name", StringArgumentType.word()).then(argument("from", BlockPosArgument.blockPos()).then(to)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> destination(String cmd, boolean watch) {
        var pos = argument("pos", BlockPosArgument.blockPos());
        pos.executes(c -> run(c, () -> transfer(c, watch, false)));
        pos.then(literal("restore").executes(c -> run(c, () -> transfer(c, watch, true))));
        return literal(cmd).then(argument("name", StringArgumentType.word()).then(pos));
    }

    private static Component transfer(CommandContext<CommandSourceStack> c, boolean watch, boolean power) throws Exception {
        var level = c.getSource().getLevel();
        var pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
        var archive = BlueprintFiles.read(level.getServer(), name(c));
        if (watch) return CannonJobs.watch(c.getSource().getPlayerOrException(), pos, archive, power);
        check(c.getSource().getPlayerOrException().isCreative(), "error.command.creative");
        if (archive.kind() == Kind.SABLE) {
            check(ModList.get().isLoaded("sable_schematic_api"), "error.command.photomancy");
            return PhotomancyBridge.place(level, archive, pos, power);
        }
        check(ModList.get().isLoaded("create"), "error.command.create");
        return CreateBridge.place(level, archive, pos, power);
    }

    private static String name(CommandContext<CommandSourceStack> c) {
        return StringArgumentType.getString(c, "name");
    }

    @FunctionalInterface private interface Action { Component execute() throws Exception; }

    private static int run(CommandContext<CommandSourceStack> c, Action action) {
        try {
            check(authorized(c.getSource().getPlayerOrException()), "error.command.permission");
            Component report = action.execute();
            c.getSource().sendSuccess(() -> report, false);
            return 1;
        } catch (Exception failure) {
            // Do not broadcast private disk paths, NBT payloads or server directory names.
            c.getSource().sendFailure(Messages.text("notice", Messages.failure(failure)));
            return 0;
        }
    }

    private BlueprintCommands() {}
}
