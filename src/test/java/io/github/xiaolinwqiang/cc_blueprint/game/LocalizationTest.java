package io.github.xiaolinwqiang.cc_blueprint.game;

import io.github.xiaolinwqiang.cc_blueprint.core.Snapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class LocalizationTest {
    private static final Pattern SLOT = Pattern.compile("%([1-9][0-9]*)\\$s");

    private static Map<String, String> translations(String locale) throws IOException {
        var result = new TreeMap<String, String>();
        try (var in = LocalizationTest.class.getResourceAsStream("/assets/cc_blueprint/lang/" + locale + ".json")) {
            assertNotNull(in, locale);
            Language.loadFromJson(in, result::put);
        }
        return result;
    }

    private static List<Integer> parameters(String value) {
        assertFalse(value.isBlank());
        assertFalse(SLOT.matcher(value).replaceAll("").contains("%"), value);
        return SLOT.matcher(value).results().map(m -> Integer.parseInt(m.group(1))).sorted().toList();
    }

    @Test void sameKeysAndNumberedParameters() throws IOException {
        var english = translations("en_us");
        var chinese = translations("zh_cn");
        assertTrue(english.containsKey("fml.menu.mods.info.description.cc_blueprint"));
        assertEquals(english.keySet(), chinese.keySet());
        english.forEach((key, line) -> {
            var expected = parameters(line);
            assertEquals(expected, parameters(chinese.get(key)), key);
            for (int i = 0; i < expected.size(); i++) assertEquals(i + 1, expected.get(i), key);
        });
    }

    private static Language language(Map<String, String> strings) {
        return new Language() {
            public String getOrDefault(String key, String fallback) { return strings.getOrDefault(key, fallback); }
            public boolean has(String key) { return strings.containsKey(key); }
            public boolean isDefaultRightToLeft() { return false; }
            public FormattedCharSequence getVisualOrder(FormattedText text) { return FormattedCharSequence.EMPTY; }
        };
    }

    @Test void everyMessageRendersInBothLanguagesAndFallsBackToEnglish() throws IOException {
        var en = translations("en_us");
        var zh = translations("zh_cn");
        var original = Language.getInstance();
        try {
            for (var active : List.of(en, zh, Map.<String, String>of())) {
                Language.inject(language(active));
                var expected = active.isEmpty() ? en : active;
                expected.forEach((key, line) -> {
                    if (!key.startsWith("cc_blueprint.")) return;
                    var args = new Object[parameters(line).size()];
                    for (int i = 0; i < args.length; i++) args[i] = "arg-" + (i + 1);
                    var component = Messages.text(key.substring("cc_blueprint.".length()), args);
                    assertEquals(String.format(Locale.ROOT, line, args), component.getString(), key);
                });
            }
        } finally { Language.inject(original); }
    }

    @Test void sameMessageChangesWithClientLocaleAndDoesNotLeakExceptionDetails() throws IOException {
        var original = Language.getInstance();
        try {
            var collision = Messages.text("notice", Messages.text("cannon.stopped",
                Messages.text("error.cannon.impact", new BlockPos(-24, 83, 16))));
            var problem = new Snapshot.Problem("error.sable.missing", new Snapshot.Address(4, -1, 2, 3));
            var physical = Messages.failure(new UncheckedIOException(problem));
            var summary = Messages.text("file.saved", "cc_blueprints/factory.nbt",
                Messages.text("file.summary", "Create", 16, 12, 18, 61643, "0123abcd"));
            var hidden = Messages.failure(new IOException("private-folder/token.txt"));
            assertInstanceOf(TranslatableContents.class, collision.getContents());
            for (String locale : List.of("en_us", "zh_cn")) {
                Language.inject(language(translations(locale)));
                boolean zh = locale.equals("zh_cn");
                assertTrue(collision.getString().contains(zh ? "落点" : "landing position"));
                assertTrue(collision.getString().contains("-24, 83, 16"));
                assertTrue(physical.getString().contains(zh ? "子结构 4" : "sublevel 4"));
                assertTrue(physical.getString().contains("-1, 2, 3"));
                assertTrue(summary.getString().contains("cc_blueprints/factory.nbt"));
                assertTrue(summary.getString().contains(zh ? "导出时开机 12 台" : "Powered on at export 12"));
                assertTrue(summary.getString().contains("0123abcd"));
                assertFalse(hidden.getString().contains("private-folder"));
            }
        } finally { Language.inject(original); }
    }
}
