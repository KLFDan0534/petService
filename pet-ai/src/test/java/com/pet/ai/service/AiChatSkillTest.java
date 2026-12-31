package com.pet.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.ai.config.AiProperties;
import com.pet.ai.dto.AiChatRequestDTO;
import com.pet.ai.service.impl.AiChatServiceImpl;
import com.pet.ai.service.impl.FileCustomerSkillService;
import com.pet.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** 通过客服 Service 正常入口验证两次 HTTP 请求、模型输出校验与历史保存。 */
class AiChatSkillTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private AiChatHistoryService history;
    private AiChatService service;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() throws Exception {
        var skills = new FileCustomerSkillService(new PathMatchingResourcePatternResolver()
                .getResources("classpath*:skills/*/SKILL.md"));
        var props = new AiProperties();
        props.setApiKey("test-key");
        props.setModel("test-model");
        props.setEndpoint("https://model.test/v1");
        props.setMaxTokens(1000);
        props.setTemperature(0.2);
        history = mock(AiChatHistoryService.class);
        service = new AiChatServiceImpl(skills, mapper, props, history);
        var rest = (RestTemplate) ReflectionTestUtils.getField(service, "restTemplate");
        server = MockRestServiceServer.bindTo(rest).build();
    }

    @Test
    void selectsSkillUsingHistoryAndAnswersWithOnlySelectedInstructions() throws Exception {
        var previous = new AiChatRequestDTO.ChatTurn();
        previous.setRole("user");
        previous.setContent("取消订单怎么退款？");
        var request = request("多久到账？");
        request.setHistory_wsh(List.of(previous));
        server.expect(requestTo("https://model.test/v1/chat/completions"))
                .andExpect(http -> {
                    JsonNode messages = payload(http).path("messages");
                    assertTrue(messages.path(0).path("content").asText().contains("refund —"));
                    assertFalse(messages.path(0).path("content").asText().contains("退款资格"));
                    assertEquals("取消订单怎么退款？", messages.path(1).path("content").asText());
                    assertEquals("多久到账？", messages.path(2).path("content").asText());
                }).andRespond(withSuccess(modelReply("{\"skill_wsh\":\"refund\"}"), MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://model.test/v1/chat/completions"))
                .andExpect(http -> {
                    JsonNode messages = payload(http).path("messages");
                    String system = messages.path(0).path("content").asText();
                    assertTrue(system.contains("退款资格"));
                    assertTrue(system.contains("处理步骤"));
                    assertFalse(system.contains("宠物日常护理指南"));
                    assertEquals("取消订单怎么退款？", messages.path(1).path("content").asText());
                }).andRespond(withSuccess(modelReply("{\"reply_wsh\":\"以客服审核结果为准。\",\"need_human_wsh\":true}"), MediaType.APPLICATION_JSON));

        var response = service.chat(request, 7L);

        assertEquals("以客服审核结果为准。\n如需进一步协助，请联系管理员。", response.getReply_wsh());
        assertTrue(response.isNeed_human_wsh());
        assertEquals(List.of("退款与取消规则"), response.getSources_wsh());
        verify(history).saveSimple(7L, "session", "user", "多久到账？");
        verify(history).save(7L, "session", "assistant", response.getReply_wsh(), response.getSources_wsh(), true);
        server.verify();
    }

    @Test
    void returnsAnswerWithoutHandoffAndCreatesSession() throws Exception {
        expectReply("{\"skill_wsh\":\"care\"}");
        expectReply("{\"reply_wsh\":\"请提供充足饮水。\",\"need_human_wsh\":false}");
        var request = request("日常饮水怎么安排？");
        request.setSession_id_wsh(null);

        var response = service.chat(request, 7L);

        assertFalse(response.isNeed_human_wsh());
        assertEquals(32, response.getSession_id_wsh().length());
        verify(history).save(7L, response.getSession_id_wsh(), "assistant", response.getReply_wsh(),
                List.of("宠物日常护理指南"), false);
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"skill_wsh\":\"human\"}", "{\"skill_wsh\":\"../refund\"}",
            "{\"skill_wsh\":\"unknown\"}", "{}", "null", "invalid json"})
    void handlesHumanOrInvalidSelectionAndSavesReply(String selection) throws Exception {
        expectReply(selection);

        var response = service.chat(request("需要帮助"), 7L);

        assertTrue(response.isNeed_human_wsh());
        assertTrue(response.getReply_wsh().contains("管理员"));
        assertTrue(response.getSources_wsh().isEmpty());
        verify(history).save(7L, "session", "assistant", response.getReply_wsh(), List.of(), true);
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "invalid json", "{\"reply_wsh\":\"\",\"need_human_wsh\":false}",
            "{\"reply_wsh\":\"回答\",\"need_human_wsh\":\"false\"}"})
    void invalidAnswerReturnsSavedHandoff(String answer) throws Exception {
        expectReply("{\"skill_wsh\":\"refund\"}");
        expectReply(answer);

        var response = service.chat(request("退款怎么处理？"), 7L);

        assertTrue(response.isNeed_human_wsh());
        verify(history).save(7L, "session", "assistant", response.getReply_wsh(), response.getSources_wsh(), true);
        server.verify();
    }

    @Test
    void modelFailureReturnsSavedHandoff() {
        server.expect(requestTo("https://model.test/v1/chat/completions")).andRespond(withServerError());

        var response = service.chat(request("退款怎么处理？"), 7L);

        assertTrue(response.isNeed_human_wsh());
        verify(history).save(7L, "session", "assistant", response.getReply_wsh(), List.of(), true);
        server.verify();
    }

    @Test
    void validatesBeforeCallingModel() {
        assertThrows(BusinessException.class, () -> service.chat(request(" "), 7L));
        assertThrows(BusinessException.class, () -> service.chat(request("字".repeat(501)), 7L));
        verifyNoInteractions(history);
        server.verify();
    }

    private AiChatRequestDTO request(String message) {
        var request = new AiChatRequestDTO();
        request.setMessage_wsh(message);
        request.setSession_id_wsh("session");
        return request;
    }

    private JsonNode payload(org.springframework.http.client.ClientHttpRequest request) throws java.io.IOException {
        return mapper.readTree(((MockClientHttpRequest) request).getBodyAsString());
    }

    private String modelReply(String content) throws Exception {
        return mapper.writeValueAsString(Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
    }

    private void expectReply(String content) throws Exception {
        server.expect(requestTo("https://model.test/v1/chat/completions"))
                .andRespond(withSuccess(modelReply(content), MediaType.APPLICATION_JSON));
    }
}
