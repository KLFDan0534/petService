package com.pet.ai.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 校验发给 Deepgram 的 Settings 结构：音频格式、函数清单、每个函数都等用户说完再执行。 */
class VoiceSettingsTest {

    @Test
    void settingsExposeOnlyUiFunctionsAndDeferUntilEndOfTurn() throws Exception {
        JsonNode root = new ObjectMapper().readTree(VoiceSettings.json());

        assertEquals("Settings", root.path("type").asText());
        assertEquals(16000, root.path("audio").path("input").path("sample_rate").asInt());
        assertEquals(24000, root.path("audio").path("output").path("sample_rate").asInt());

        JsonNode think = root.path("agent").path("think");
        assertTrue(think.path("prompt").asText().contains("支付"), "提示词必须包含支付禁令");

        Set<String> names = new HashSet<>();
        for (JsonNode fn : think.path("functions")) {
            names.add(fn.path("name").asText());
            assertTrue(fn.path("defer_until_eot").asBoolean(), "函数要等用户说完再执行：" + fn.path("name").asText());
            assertEquals("object", fn.path("parameters").path("type").asText());
        }
        assertEquals(VoiceSettings.UI_FUNCTIONS, names);
    }
}
