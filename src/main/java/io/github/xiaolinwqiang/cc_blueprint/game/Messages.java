package io.github.xiaolinwqiang.cc_blueprint.game;

import io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.Address;
import io.github.xiaolinwqiang.cc_blueprint.core.Snapshot.Problem;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/** Keep keys and arguments intact until the receiving client chooses its language. */
public final class Messages {
    private static final Map<String, String> ENGLISH = loadFallbacks();

    private static Map<String, String> loadFallbacks() {
        var strings = new HashMap<String, String>();
        try (var in = Messages.class.getResourceAsStream("/assets/cc_blueprint/lang/en_us.json")) {
            if (in != null) Language.loadFromJson(in, strings::put);
        } catch (IOException e) {
            // The client can still translate the key from its resource packs.
            return Map.of();
        }
        return Map.copyOf(strings);
    }

    public static Component text(String key, Object... args) {
        String fullKey = "cc_blueprint." + key;
        Object[] formatted = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            formatted[i] = switch (args[i]) {
                case Component component -> component;
                case BlockPos pos -> pos.toShortString();
                case Address a -> {
                    String coords = a.x() + ", " + a.y() + ", " + a.z();
                    yield a.sub() < 0 ? coords : text("position.sublevel", a.sub(), coords);
                }
                case null -> "?";
                default -> args[i].toString();
            };
        }
        return Component.translatableWithFallback(fullKey, ENGLISH.get(fullKey), formatted);
    }

    /** Only our structured errors may supply message arguments. Raw exceptions can contain private paths. */
    public static Component failure(Throwable error) {
        if (error instanceof UncheckedIOException wrapped) error = wrapped.getCause();
        if (error instanceof Problem problem) return text(problem.key(), problem.arguments());
        return error instanceof IOException ? text("error.io") : text("error.unexpected");
    }

    private Messages() {}
}
