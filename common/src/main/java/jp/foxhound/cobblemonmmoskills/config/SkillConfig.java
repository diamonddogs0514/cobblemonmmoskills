package jp.foxhound.cobblemonmmoskills.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import jp.foxhound.cobblemonmmoskills.Cobblemonmmoskills;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;

/**
 * config/cobblemonmmoskills.json: which skills the server uses. Only the server's file counts; clients are told what to
 * show. A disabled skill gives no XP and no effects and is hidden, but its saved levels and unlocks are kept.
 */
public final class SkillConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String SKILLS = "skills";

    private static volatile Set<SkillType> disabled = Set.of();
    private static Path file;

    private SkillConfig() {
    }

    /** Called once by each loader with its config folder. */
    public static void init(Path configDirectory) {
        file = configDirectory.resolve(Cobblemonmmoskills.MOD_ID + ".json");
        reload();
    }

    public static Path file() {
        return file;
    }

    public static boolean isEnabled(SkillType skill) {
        return !disabled.contains(skill);
    }

    public static List<SkillType> enabledSkills() {
        return Arrays.stream(SkillType.values()).filter(SkillConfig::isEnabled).toList();
    }

    public static void setDisabled(Collection<SkillType> skills) {
        disabled = Set.copyOf(skills);
    }

    /**
     * Reads the file again, adding skills it does not list yet. A file that cannot be read is left alone and the
     * settings in use stay.
     *
     * @return false when the file could not be read
     */
    public static boolean reload() {
        try {
            JsonObject root = Files.exists(file) ? JsonParser.parseString(Files.readString(file)).getAsJsonObject() : new JsonObject();
            boolean changed = !root.has(SKILLS);
            if (changed) {
                root.add(SKILLS, new JsonObject());
            }
            JsonObject skills = root.getAsJsonObject(SKILLS);
            Set<SkillType> off = EnumSet.noneOf(SkillType.class);
            for (SkillType skill : SkillType.values()) {
                String key = key(skill);
                JsonElement value = skills.get(key);
                if (value == null) {
                    skills.addProperty(key, true);
                    changed = true;
                } else if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                    throw new JsonParseException("\"" + key + "\" must be true or false, not " + value);
                } else if (!value.getAsBoolean()) {
                    off.add(skill);
                }
            }
            for (String key : skills.keySet()) {
                if (Arrays.stream(SkillType.values()).noneMatch(skill -> key(skill).equals(key))) {
                    Cobblemonmmoskills.LOGGER.warn("Unknown skill \"{}\" in {}", key, file);
                }
            }
            setDisabled(off);
            if (changed) {
                write(root);
            }
            return true;
        } catch (IOException | JsonParseException | IllegalStateException | ClassCastException error) {
            Cobblemonmmoskills.LOGGER.error("Could not read {}; keeping the current settings", file, error);
            return false;
        }
    }

    /** The settings are already in use, so a read-only config folder is no reason to refuse them. */
    private static void write(JsonObject root) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root) + "\n");
        } catch (IOException error) {
            Cobblemonmmoskills.LOGGER.warn("Could not write {}", file, error);
        }
    }

    private static String key(SkillType skill) {
        return skill.name().toLowerCase(Locale.ROOT);
    }
}
