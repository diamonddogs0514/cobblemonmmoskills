package jp.foxhound.cobblemonmmoskills.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import jp.foxhound.cobblemonmmoskills.skill.SkillType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SkillConfigTest {
    @TempDir
    Path directory;

    @AfterEach
    void enableEverything() {
        SkillConfig.setDisabled(Set.of());
    }

    private Path file() {
        return directory.resolve("cobblemonmmoskills.json");
    }

    @Test
    void theFirstStartWritesAFileWithEverySkillOn() throws IOException {
        SkillConfig.init(directory);
        assertEquals(List.of(SkillType.values()), SkillConfig.enabledSkills());
        JsonObject skills = JsonParser.parseString(Files.readString(file())).getAsJsonObject().getAsJsonObject("skills");
        assertEquals(SkillType.values().length, skills.size());
        assertTrue(skills.get("mining").getAsBoolean());
    }

    @Test
    void falseTurnsASkillOffAndMissingSkillsAreAddedAsOn() throws IOException {
        Files.writeString(file(), "{\"skills\": {\"mining\": false, \"cooking\": true}, \"note\": \"mine\"}");
        SkillConfig.init(directory);
        assertFalse(SkillConfig.isEnabled(SkillType.MINING));
        assertEquals(SkillType.values().length - 1, SkillConfig.enabledSkills().size());
        JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        assertFalse(root.getAsJsonObject("skills").get("mining").getAsBoolean());
        assertTrue(root.getAsJsonObject("skills").get("riding").getAsBoolean());
        assertEquals("mine", root.get("note").getAsString());
    }

    @Test
    void aBrokenFileIsKeptAndChangesNothing() throws IOException {
        SkillConfig.init(directory);
        SkillConfig.setDisabled(Set.of(SkillType.FISHING));
        for (String broken : new String[] {"", "{\"skills\": {\"mining\": false", "[]", "{\"skills\": 3}",
            "{\"skills\": {\"mining\": \"off\"}}", "{\"skills\": {\"axes\": false, \"mining\": null}}"}) {
            Files.writeString(file(), broken);
            assertFalse(SkillConfig.reload(), broken);
            assertEquals(broken, Files.readString(file()));
            assertFalse(SkillConfig.isEnabled(SkillType.FISHING), broken);
            assertTrue(SkillConfig.isEnabled(SkillType.MINING), broken);
            assertTrue(SkillConfig.isEnabled(SkillType.AXES), broken);
        }
    }
}
