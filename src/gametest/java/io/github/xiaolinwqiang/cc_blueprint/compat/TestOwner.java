package io.github.xiaolinwqiang.cc_blueprint.compat;

import io.github.xiaolinwqiang.cc_blueprint.core.Archive;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Avoid logging a mock player into Sable without a modded client handshake. */
public final class TestOwner {
    public static List<String> watch(ServerLevel level, BlockPos pos, Archive archive) throws IOException {
        var result = new ArrayList<String>();
        CannonJobs.start(level, pos, archive, false, new CannonJobs.Owner() {
            public boolean authorized() { return true; }
            public void send(Component text) { collectKeys(text, result); }
        });
        return result;
    }

    private static void collectKeys(Component text, List<String> keys) {
        if (text.getContents() instanceof TranslatableContents translated) {
            keys.add(translated.getKey());
            for (var arg : translated.getArgs()) if (arg instanceof Component nested) collectKeys(nested, keys);
        }
    }
}
