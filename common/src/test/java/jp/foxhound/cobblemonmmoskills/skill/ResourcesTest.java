package jp.foxhound.cobblemonmmoskills.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Lang files and the mixin config, checked against the source code. */
class ResourcesTest {
    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();
    private static final Path LANG = ROOT.resolve("common/src/main/resources/assets/cobblemonmmoskills/lang");
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?[sd]");

    private static Map<String, String> english;
    private static Map<String, String> japanese;

    @BeforeAll
    static void load() throws IOException {
        McBootstrap.init();
        english = readLang("en_us.json");
        japanese = readLang("ja_jp.json");
    }

    private static Map<String, String> readLang(String file) throws IOException {
        String text = Files.readString(LANG.resolve(file), StandardCharsets.UTF_8);
        assertTrue(!text.startsWith("﻿"), file + " must not start with a BOM");
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        Map<String, String> map = new TreeMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            map.put(entry.getKey(), entry.getValue().getAsString());
        }
        return map;
    }

    @Test
    void englishAndJapaneseHaveTheSameKeys() {
        Set<String> onlyEnglish = new TreeSet<>(english.keySet());
        onlyEnglish.removeAll(japanese.keySet());
        Set<String> onlyJapanese = new TreeSet<>(japanese.keySet());
        onlyJapanese.removeAll(english.keySet());
        assertTrue(onlyEnglish.isEmpty(), "missing in ja_jp: " + onlyEnglish);
        assertTrue(onlyJapanese.isEmpty(), "missing in en_us: " + onlyJapanese);
    }

    @Test
    void translationsUseTheSamePlaceholders() {
        List<String> mismatched = new ArrayList<>();
        for (Map.Entry<String, String> entry : english.entrySet()) {
            String ja = japanese.get(entry.getKey());
            if (ja != null && placeholders(entry.getValue()) != placeholders(ja)) {
                mismatched.add(entry.getKey());
            }
        }
        assertTrue(mismatched.isEmpty(), "placeholder count differs: " + mismatched);
    }

    private static int placeholders(String text) {
        Matcher matcher = PLACEHOLDER.matcher(text.replace("%%", ""));
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    @Test
    void everyKeyTheCodeUsesExists() throws IOException {
        Set<String> used = new TreeSet<>();
        Pattern guiCall = Pattern.compile("\\bt\\(\"([a-z0-9_.]+[a-z0-9_])\"");
        Pattern messageCall = Pattern.compile("Messages\\.of\\(\\s*\"([a-z0-9_.]+[a-z0-9_])\"");
        Pattern literal = Pattern.compile("\"((?:message|gui|skill)\\.cobblemonmmoskills\\.[a-z0-9_.]+[a-z0-9_])\"");
        Pattern valueKind = Pattern.compile("\\bv\\(\"([a-z]+)\"");

        for (Path source : sources()) {
            String text = Files.readString(source, StandardCharsets.UTF_8);
            String path = source.toString().replace('\\', '/');
            if (path.contains("/gui/")) {
                Matcher matcher = guiCall.matcher(text);
                while (matcher.find()) {
                    String key = matcher.group(1);
                    used.add("gui.cobblemonmmoskills." + (key.startsWith("gui.") ? key.substring(4) : key));
                }
            }
            Matcher messages = messageCall.matcher(text);
            while (messages.find()) {
                used.add("message.cobblemonmmoskills." + messages.group(1));
            }
            Matcher literals = literal.matcher(text);
            while (literals.find()) {
                used.add(literals.group(1));
            }
            if (path.endsWith("PerkCatalog.java")) {
                Matcher kinds = valueKind.matcher(text);
                while (kinds.find()) {
                    used.add("gui.cobblemonmmoskills.perk.value." + kinds.group(1));
                }
            }
        }

        for (SkillType skill : SkillType.values()) {
            used.add(skill.translationKey());
            used.add("gui.cobblemonmmoskills.overview." + skill.name().toLowerCase());
        }
        for (PassiveType passive : PassiveType.values()) {
            if (PerkCatalog.isNew(passive)) {
                used.add("gui.cobblemonmmoskills.perk." + passive.name().toLowerCase() + ".desc");
            }
        }
        for (AbilityType ability : AbilityType.values()) {
            if (PerkCatalog.hasCatalogDescription(ability)) {
                used.add("gui.cobblemonmmoskills.perk." + ability.name().toLowerCase() + ".desc");
            }
        }
        for (String direction : new String[] {"north", "south", "east", "west", "up", "down"}) {
            used.add("message.cobblemonmmoskills.direction." + direction);
        }

        Set<String> missing = new TreeSet<>(used);
        missing.removeAll(english.keySet());
        assertTrue(missing.isEmpty(), "keys used in code but missing from en_us: " + missing);
        assertTrue(used.size() > 300, "the key scan found suspiciously few keys: " + used.size());
    }

    private static List<Path> sources() throws IOException {
        List<Path> files = new ArrayList<>();
        for (String dir : new String[] {"common/src/main/java", "common/src/main/kotlin", "fabric/src/main/java", "neoforge/src/main/java"}) {
            Path base = ROOT.resolve(dir);
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(base)) {
                walk.filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".kt")).forEach(files::add);
            }
        }
        return files;
    }

    @Test
    void everyPerkHasADescription() {
        java.util.List<SkillPerk> perks = new ArrayList<>(java.util.List.of(PassiveType.values()));
        perks.addAll(java.util.List.of(AbilityType.values()));
        for (SkillPerk perk : perks) {
            String key = PerkCatalog.descriptionKey(perk);
            assertTrue(english.containsKey(key) && japanese.containsKey(key), perk + " has no description: " + key);
        }
    }

    @Test
    void everySkillSaysHowToActivateItsAbility() {
        for (SkillType skill : SkillType.values()) {
            String key = "gui.cobblemonmmoskills.activation." + skill.name().toLowerCase();
            assertTrue(english.containsKey(key) && japanese.containsKey(key), "missing activation text: " + key);
        }
    }

    @Test
    void everyMixinInTheConfigExists() throws IOException {
        Path config = ROOT.resolve("common/src/main/resources/cobblemonmmoskills.mixins.json");
        String text = Files.readString(config, StandardCharsets.UTF_8).replace("﻿", "");
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        String pkg = json.get("package").getAsString().replace('.', '/');
        JsonArray mixins = json.getAsJsonArray("mixins");
        for (JsonElement mixin : mixins) {
            Path file = ROOT.resolve("common/src/main/java").resolve(pkg).resolve(mixin.getAsString() + ".java");
            assertTrue(Files.exists(file), "mixin listed but missing: " + mixin.getAsString());
        }

        try (Stream<Path> walk = Files.list(ROOT.resolve("common/src/main/java").resolve(pkg))) {
            List<String> unlisted = walk.map(p -> p.getFileName().toString().replace(".java", ""))
                .filter(name -> mixins.asList().stream().noneMatch(e -> e.getAsString().equals(name)))
                .toList();
            assertEquals(List.of(), unlisted, "mixin classes not in the config");
        }
    }
}
