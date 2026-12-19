package com.pet.ai.agent;

import com.pet.ai.dto.AgentChatRequestDTO;
import com.pet.ai.dto.AgentChatResponseDTO;
import com.pet.ai.entity.AiChatHistory;
import com.pet.ai.service.AiChatHistoryService;
import com.pet.boarding.service.ServiceItemService;
import com.pet.common.BusinessException;
import com.pet.order.service.OrderService;
import com.pet.pet.dto.PetDTO;
import com.pet.pet.service.PetService;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentServiceImplTest {

    /** 解析出来的一条 SSE 事件：事件名 + 载荷（Spring 在真正写出时才把载荷对象序列化成 JSON）。 */
    record SseEvent(String name, Object payload) {
    }

    /** 按脚本依次返回响应的假流式模型，用来验证 AiServices 自动跑完工具调用循环并以 SSE 推送。 */
    static class ScriptedStreamingChatModel implements StreamingChatModel {
        private final Deque<ChatResponse> responses = new ArrayDeque<>();
        final List<ChatRequest> requests = new ArrayList<>();

        void enqueue(ChatResponse response) {
            responses.add(response);
        }

        @Override
        public void doChat(ChatRequest request, StreamingChatResponseHandler handler) {
            requests.add(request);
            ChatResponse response = responses.poll();
            if (response == null) {
                handler.onError(new IllegalStateException("脚本没有预置第 " + requests.size() + " 轮响应"));
                return;
            }
            AiMessage aiMessage = response.aiMessage();
            // 只要这一轮带了正文（包括“先说一句话再调工具”的情况），就先逐字回调模拟流式增量
            String text = aiMessage.text();
            if (text != null) {
                for (int i = 0; i < text.length(); i++) {
                    handler.onPartialResponse(text.substring(i, i + 1));
                }
            }
            // 完整响应交给 AiServices：带工具调用请求就执行工具并再问模型，否则这就是最终回答
            handler.onCompleteResponse(response);
        }
    }

    private ChatResponse textResponse(String text) {
        return ChatResponse.builder().aiMessage(AiMessage.from(text)).build();
    }

    /** 取一条聊天消息的文本正文，用于断言上下文里带了/没带哪句话。 */
    private String textOf(ChatMessage msg) {
        if (msg instanceof UserMessage userMessage) {
            return userMessage.singleText();
        }
        if (msg instanceof AiMessage aiMessage) {
            return aiMessage.text();
        }
        if (msg instanceof SystemMessage systemMessage) {
            return systemMessage.text();
        }
        return "";
    }

    private int callSeq = 0;

    private ToolExecutionRequest toolCall(String name, String arguments) {
        return ToolExecutionRequest.builder()
                .id("call-" + (++callSeq)).name(name).arguments(arguments).build();
    }

    private ChatResponse toolCallResponse(String name, String arguments) {
        return ChatResponse.builder().aiMessage(AiMessage.from(List.of(toolCall(name, arguments)))).build();
    }

    /**
     * 内存版存储：继承真实的 AiChatHistoryService 并覆盖 Agent 记忆用到的四个方法，替代数据库读写；
     * 只落用户问题和模型回答，并按会话记录归属，供会话管理用例（403、清空）使用。
     */
    static class FakeStore extends AiChatHistoryService {
        private final Map<String, List<ChatMessage>> messages = new HashMap<>();
        private final Map<String, Long> owners = new HashMap<>();

        FakeStore() {
            super(null);
        }

        @Override
        public List<ChatMessage> listChatMessages(String sessionId) {
            return new ArrayList<>(messages.getOrDefault(sessionId, List.of()));
        }

        @Override
        public void saveChatMessage(Long userId, String sessionId, ChatMessage chatMessage) {
            if (chatMessage instanceof AiMessage aiMessage && aiMessage.text() != null) {
                owners.putIfAbsent(sessionId, userId);
                messages.computeIfAbsent(sessionId, k -> new ArrayList<>()).add(AiMessage.from(aiMessage.text()));
            } else if (chatMessage instanceof UserMessage userMessage) {
                owners.putIfAbsent(sessionId, userId);
                messages.computeIfAbsent(sessionId, k -> new ArrayList<>()).add(UserMessage.from(userMessage.singleText()));
            }
        }

        @Override
        public AiChatHistory findFirstBySession(String sessionId) {
            Long owner = owners.get(sessionId);
            if (owner == null) {
                return null;
            }
            AiChatHistory record = new AiChatHistory();
            record.setUser_id_wsh(owner);
            return record;
        }

        @Override
        public void clearSession(Long userId, String sessionId) {
            messages.remove(sessionId);
        }
    }

    /**
     * 还原 SseEmitter 在未绑定处理器时缓存的待发送数据（earlySendAttempts）。
     * <p>Spring 的事件构建器会把它拆成若干块塞进同一个有序集合：文本块（event:xxx / data:）和载荷对象交替出现，
     * 载荷对象在真正写出时才由消息转换器序列化成 JSON，所以这里直接拿原始对象断言。</p>
     */
    @SuppressWarnings("unchecked")
    private List<SseEvent> events(SseEmitter emitter) {
        Set<Object> attempts = (Set<Object>) ReflectionTestUtils.getField(emitter, "earlySendAttempts");
        List<SseEvent> events = new ArrayList<>();
        if (attempts == null) {
            return events;
        }
        String currentName = null;
        for (Object attempt : attempts) {
            // 先赋给 Object 再判断：直接内联会被泛型推断坑成别的重载
            Object data = ReflectionTestUtils.invokeMethod(attempt, "getData");
            if (data instanceof String text) {
                for (String line : text.split("\n")) {
                    if (line.startsWith("event:")) {
                        currentName = line.substring(6).trim();
                    }
                }
            } else {
                events.add(new SseEvent(currentName, data));
                currentName = null;
            }
        }
        return events;
    }

    @Test
    void aiServicesAutomaticallyExecutesAnnotatedToolAndStreamsSseEvents() {
        PetService petService = mock(PetService.class);
        ServiceItemService serviceItemService = mock(ServiceItemService.class);
        OrderService orderService = mock(OrderService.class);

        PetDTO pet = new PetDTO();
        pet.setId_wsh(3L);
        pet.setName_wsh("咪咪");
        pet.setType_wsh("猫");
        when(petService.getPetsByOwner(1L)).thenReturn(List.of(pet));

        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(toolCallResponse("listMyPets", "{}"));
        model.enqueue(textResponse("你的宠物是咪咪"));

        AgentServiceImpl service = new AgentServiceImpl(
                model, new FakeStore(),
                new AgentTools(petService, serviceItemService, orderService), mock(AgentBookingService.class));
        AgentChatRequestDTO request = new AgentChatRequestDTO();
        request.setMessage_wsh("我有哪些宠物？");

        SseEmitter emitter = service.chat(1L, request);
        List<SseEvent> events = events(emitter);
        List<String> names = events.stream().map(SseEvent::name).toList();

        // 事件顺序：meta → tool(listMyPets) → delta(逐字) → ... → done
        assertEquals("meta", names.get(0));
        assertEquals("tool", names.get(1));
        assertEquals("done", names.get(names.size() - 1));
        assertFalse(names.contains("error"));

        Map<?, ?> meta = (Map<?, ?>) events.get(0).payload();
        String sessionId = String.valueOf(meta.get("session_id_wsh"));
        assertFalse(sessionId.isBlank());

        Map<?, ?> tool = (Map<?, ?>) events.get(1).payload();
        assertEquals("listMyPets", tool.get("name"));

        StringBuilder streamed = new StringBuilder();
        for (SseEvent event : events) {
            if ("delta".equals(event.name())) {
                streamed.append(((Map<?, ?>) event.payload()).get("text"));
            }
        }
        assertEquals("你的宠物是咪咪", streamed.toString());

        AgentChatResponseDTO done = (AgentChatResponseDTO) events.get(events.size() - 1).payload();
        assertEquals("你的宠物是咪咪", done.getReply_wsh());
        assertEquals(sessionId, done.getSession_id_wsh());

        verify(petService).getPetsByOwner(1L);
        // 第一次请求模型返回工具调用，第二次请求模型时已带上工具执行结果
        assertEquals(2, model.requests.size());
        boolean hasToolResult = model.requests.get(1).messages().stream()
                .filter(ToolExecutionResultMessage.class::isInstance)
                .map(ToolExecutionResultMessage.class::cast)
                .anyMatch(msg -> msg.text().contains("咪咪"));
        assertTrue(hasToolResult);
    }

    @Test
    void modelCanCallToolsMultipleTimesInOneTurn() {
        PetService petService = mock(PetService.class);
        ServiceItemService serviceItemService = mock(ServiceItemService.class);
        OrderService orderService = mock(OrderService.class);

        PetDTO pet = new PetDTO();
        pet.setId_wsh(3L);
        pet.setName_wsh("咪咪");
        pet.setType_wsh("猫");
        when(petService.getPetsByOwner(1L)).thenReturn(List.of(pet));
        when(orderService.listByOwner(1L)).thenReturn(List.of());

        // 同一轮对话：模型先要查宠物，拿到结果后再要查订单，最后才给回答
        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(toolCallResponse("listMyPets", "{}"));
        model.enqueue(toolCallResponse("listMyOrders", "{}"));
        model.enqueue(textResponse("你的宠物是咪咪，目前没有订单"));

        AgentServiceImpl service = new AgentServiceImpl(
                model, new FakeStore(),
                new AgentTools(petService, serviceItemService, orderService), mock(AgentBookingService.class));
        AgentChatRequestDTO request = new AgentChatRequestDTO();
        request.setMessage_wsh("我有哪些宠物？最近有订单吗？");

        SseEmitter emitter = service.chat(1L, request);
        List<SseEvent> events = events(emitter);

        // 前端会收到两次 tool 事件，顺序与模型调用顺序一致
        List<String> toolNames = events.stream()
                .filter(e -> "tool".equals(e.name()))
                .map(e -> String.valueOf(((Map<?, ?>) e.payload()).get("name")))
                .toList();
        assertEquals(List.of("listMyPets", "listMyOrders"), toolNames);

        SseEvent last = events.get(events.size() - 1);
        assertEquals("done", last.name());
        assertEquals("你的宠物是咪咪，目前没有订单",
                ((AgentChatResponseDTO) last.payload()).getReply_wsh());

        verify(petService).getPetsByOwner(1L);
        verify(orderService).listByOwner(1L);
        // 模型一共被问了 3 次：工具① → 工具② → 最终回答
        assertEquals(3, model.requests.size());
        // 最后一次请求的上下文里同时带着两次工具的执行结果
        long toolResults = model.requests.get(2).messages().stream()
                .filter(ToolExecutionResultMessage.class::isInstance)
                .count();
        assertEquals(2, toolResults);
    }

    @Test
    void textBeforeToolCallStillContinuesLoop() {
        PetService petService = mock(PetService.class);
        PetDTO pet = new PetDTO();
        pet.setId_wsh(3L);
        pet.setName_wsh("咪咪");
        pet.setType_wsh("猫");
        when(petService.getPetsByOwner(1L)).thenReturn(List.of(pet));

        // 第一轮：模型既说了话（"我先帮你查一下。"）又带了工具调用请求 → 不能就此结束，仍要执行工具再问模型
        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(ChatResponse.builder()
                .aiMessage(AiMessage.from("我先帮你查一下。", List.of(toolCall("listMyPets", "{}"))))
                .build());
        model.enqueue(textResponse("你的宠物是咪咪"));

        AgentServiceImpl service = new AgentServiceImpl(model, new FakeStore(),
                new AgentTools(petService, mock(ServiceItemService.class), mock(OrderService.class)), mock(AgentBookingService.class));
        AgentChatRequestDTO request = new AgentChatRequestDTO();
        request.setMessage_wsh("我有哪些宠物？");

        List<SseEvent> events = events(service.chat(1L, request));

        StringBuilder streamed = new StringBuilder();
        for (SseEvent event : events) {
            if ("delta".equals(event.name())) {
                streamed.append(((Map<?, ?>) event.payload()).get("text"));
            }
        }
        // 两轮的文字拼在同一个气泡里，中间还夹着一次 tool 进度事件
        assertEquals("我先帮你查一下。你的宠物是咪咪", streamed.toString());
        assertTrue(events.stream().anyMatch(e -> "tool".equals(e.name())));
        SseEvent last = events.get(events.size() - 1);
        assertEquals("done", last.name());
        assertEquals("你的宠物是咪咪", ((AgentChatResponseDTO) last.payload()).getReply_wsh());
        // 模型被问了两次，而不是第一句话后直接结束
        assertEquals(2, model.requests.size());
        verify(petService).getPetsByOwner(1L);
    }

    @Test
    void sameSessionIdReusesMemoryForNextTurn() {
        PetService petService = mock(PetService.class);
        when(petService.getPetsByOwner(1L)).thenReturn(List.of());

        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(textResponse("第一轮回答"));
        model.enqueue(textResponse("第二轮回答"));

        FakeStore store = new FakeStore();
        AgentServiceImpl service = new AgentServiceImpl(
                model, store,
                new AgentTools(petService, mock(ServiceItemService.class), mock(OrderService.class)), mock(AgentBookingService.class));

        AgentChatRequestDTO first = new AgentChatRequestDTO();
        first.setMessage_wsh("第一轮问题");
        List<SseEvent> firstEvents = events(service.chat(1L, first));
        String sessionId = String.valueOf(((Map<?, ?>) firstEvents.get(0).payload()).get("session_id_wsh"));

        AgentChatRequestDTO second = new AgentChatRequestDTO();
        second.setMessage_wsh("第二轮问题");
        second.setSession_id_wsh(sessionId);
        List<SseEvent> secondEvents = events(service.chat(1L, second));

        SseEvent last = secondEvents.get(secondEvents.size() - 1);
        assertEquals("done", last.name());
        AgentChatResponseDTO done = (AgentChatResponseDTO) last.payload();
        assertEquals("第二轮回答", done.getReply_wsh());
        assertEquals(sessionId, done.getSession_id_wsh());
        // 第二轮发给模型的上下文应包含上一轮的问与答（至少 4 条消息）
        assertTrue(model.requests.get(1).messages().size() >= 4);
    }

    @Test
    void memoryWindowKeepsOnlyLatestMessages() {
        PetService petService = mock(PetService.class);
        when(petService.getPetsByOwner(1L)).thenReturn(List.of());

        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        for (int i = 0; i < 15; i++) {
            model.enqueue(textResponse("回答-" + i));
        }

        AgentServiceImpl service = new AgentServiceImpl(
                model, new FakeStore(),
                new AgentTools(petService, mock(ServiceItemService.class), mock(OrderService.class)), mock(AgentBookingService.class));

        String sessionId = null;
        for (int i = 0; i < 15; i++) {
            AgentChatRequestDTO turn = new AgentChatRequestDTO();
            turn.setMessage_wsh("问题-" + i);
            if (sessionId != null) {
                turn.setSession_id_wsh(sessionId);
            }
            List<SseEvent> turnEvents = events(service.chat(1L, turn));
            sessionId = String.valueOf(((Map<?, ?>) turnEvents.get(0).payload()).get("session_id_wsh"));
        }
        // 15 轮 × 2 条消息共 30 条，窗口上限 20 条，最后一次发给模型的上下文 = 1 条系统提示词 + 20 条窗口内历史
        assertEquals(21, model.requests.get(14).messages().size());
        // 窗口内只剩最近 10 轮问答（问题-5 起），更早的已被裁掉
        List<String> contextTexts = model.requests.get(14).messages().stream()
                .map(this::textOf)
                .toList();
        assertTrue(contextTexts.stream().anyMatch(t -> t.contains("问题-5")));
        assertFalse(contextTexts.stream().anyMatch(t -> t.contains("问题-4")));
    }

    @Test
    void otherUserCannotReadOrClearSession() {
        PetService petService = mock(PetService.class);
        when(petService.getPetsByOwner(1L)).thenReturn(List.of());

        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(textResponse("回答"));

        FakeStore store = new FakeStore();
        AgentServiceImpl service = new AgentServiceImpl(
                model, store,
                new AgentTools(petService, mock(ServiceItemService.class), mock(OrderService.class)), mock(AgentBookingService.class));

        AgentChatRequestDTO first = new AgentChatRequestDTO();
        first.setMessage_wsh("我的会话");
        List<SseEvent> firstEvents = events(service.chat(1L, first));
        String sessionId = String.valueOf(((Map<?, ?>) firstEvents.get(0).payload()).get("session_id_wsh"));

        // 会话属于用户 1，用户 2 读取 → 403
        AgentChatRequestDTO other = new AgentChatRequestDTO();
        other.setMessage_wsh("偷看");
        other.setSession_id_wsh(sessionId);
        BusinessException readError = assertThrows(BusinessException.class,
                () -> service.chat(2L, other));
        assertEquals(403, readError.getCode());

        // 用户 2 清除 → 403
        BusinessException clearError = assertThrows(BusinessException.class,
                () -> service.clearSession(2L, sessionId));
        assertEquals(403, clearError.getCode());
    }

    @Test
    void clearSessionRemovesHistory() {
        PetService petService = mock(PetService.class);
        when(petService.getPetsByOwner(1L)).thenReturn(List.of());

        ScriptedStreamingChatModel model = new ScriptedStreamingChatModel();
        model.enqueue(textResponse("第一轮回答"));
        model.enqueue(textResponse("第二轮回答"));

        FakeStore store = new FakeStore();
        AgentServiceImpl service = new AgentServiceImpl(
                model, store,
                new AgentTools(petService, mock(ServiceItemService.class), mock(OrderService.class)), mock(AgentBookingService.class));

        AgentChatRequestDTO first = new AgentChatRequestDTO();
        first.setMessage_wsh("第一轮问题");
        List<SseEvent> firstEvents = events(service.chat(1L, first));
        String sessionId = String.valueOf(((Map<?, ?>) firstEvents.get(0).payload()).get("session_id_wsh"));

        service.clearSession(1L, sessionId);

        AgentChatRequestDTO second = new AgentChatRequestDTO();
        second.setMessage_wsh("第二轮问题");
        second.setSession_id_wsh(sessionId);
        List<SseEvent> secondEvents = events(service.chat(1L, second));
        // 清空后历史被重置：发给模型的上下文只剩系统消息 + 当前这一条用户消息
        assertEquals(2, model.requests.get(1).messages().size());
        assertEquals("done", secondEvents.get(secondEvents.size() - 1).name());
    }

    @Test
    void onlyLastPreviewIsSentToBrowserAndNoConfirmationTokenGoesToModel() {
        var model = new ScriptedStreamingChatModel();
        var booking = mock(AgentBookingService.class);
        var first = new AgentBookingService.Preview(java.util.UUID.randomUUID(), "小白", "店", "寄养",
                new com.pet.order.dto.OrderQuoteDTO(), List.of(), null);
        var last = new AgentBookingService.Preview(java.util.UUID.randomUUID(), "小白", "店", "寄养",
                new com.pet.order.dto.OrderQuoteDTO(), List.of(), null);
        when(booking.preview(1L, 2L, 3L, java.time.LocalDateTime.parse("2027-01-02T14:00"), 1, null))
                .thenReturn(first, last);
        String args = "{\"petId\":2,\"serviceId\":3,\"start\":\"2027-01-02T14:00\",\"quantity\":1}";
        model.enqueue(toolCallResponse("previewOrder", args));
        model.enqueue(toolCallResponse("previewOrder", args));
        model.enqueue(textResponse("请核对"));
        var service = new AgentServiceImpl(model, new FakeStore(),
                new AgentTools(mock(PetService.class), mock(ServiceItemService.class), mock(OrderService.class)), booking);
        var request = new AgentChatRequestDTO();
        request.setMessage_wsh("查询寄养");
        var frames = events(service.chat(1L, request));
        assertEquals(List.of(last), frames.stream().filter(e -> "booking".equals(e.name())).map(SseEvent::payload).toList());
        assertEquals("done", frames.get(frames.size() - 1).name());
        assertFalse(model.requests.toString().contains(first.token_wsh().toString()));
        assertFalse(model.requests.toString().contains(last.token_wsh().toString()));
        request.setMessage_wsh("密码 123456");
        assertThrows(BusinessException.class, () -> service.chat(1L, request));
        assertEquals(3, model.requests.size());
    }
}
