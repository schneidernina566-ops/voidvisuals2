package dev.voidvisuals.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

class PresetIoTest {
    @Test
    void roundTrip() {
        JsonObject f = new JsonObject();
        JsonObject one = new JsonObject();
        one.addProperty("enabled", true);
        f.add("kill_effect", one);
        String text = PresetIo.export(f);
        JsonObject back = PresetIo.parse(text);
        assertNotNull(back);
        assertTrue(back.getAsJsonObject("kill_effect").get("enabled").getAsBoolean());
    }

    @Test
    void rejectsGarbageAndForeignJson() {
        assertNull(PresetIo.parse(null));
        assertNull(PresetIo.parse(""));
        assertNull(PresetIo.parse("hallo"));
        assertNull(PresetIo.parse("[1,2]"));
        assertNull(PresetIo.parse("{\"mod\":\"other\",\"version\":1,\"features\":{}}"));
        assertNull(PresetIo.parse("{\"mod\":\"voidvisuals\",\"version\":\"x\",\"features\":{}}"));
    }

    @Test
    void rejectsNewerVersionAndMissingFeatures() {
        assertNull(PresetIo.parse("{\"mod\":\"voidvisuals\",\"version\":" + (PresetIo.VERSION + 1) + ",\"features\":{}}"));
        assertNull(PresetIo.parse("{\"mod\":\"voidvisuals\",\"version\":1}"));
        assertEquals(0, PresetIo.parse("{\"mod\":\"voidvisuals\",\"version\":1,\"features\":{}}").size());
    }

    @Test
    void rejectsHugeInput() {
        assertNull(PresetIo.parse("x".repeat(PresetIo.MAX_CHARS + 1)));
    }
}
