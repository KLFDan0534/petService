package com.pet.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.customer.dto.ChatAgentAssignDTO;
import com.pet.customer.dto.ChatMessageDTO;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.entity.ChatMessage;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.service.ChatEventBroadcaster;
import com.pet.customer.service.ChatService;
import com.pet.customer.service.MerchantCustomerServiceService;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 【业务模块】即时通讯管理（实现）
 * 业务作用：基于 MyBatis-Plus 提供即时通讯的持久化与查询能力。
 * 支持消息内容校验、类型规范化、已读标记以及基于游标的分页拉取。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {
    /** 消息内容最大长度（字符数） */
    private static final int MAX_CONTENT_LENGTH = 2000;
    /** 允许的消息类型集合 */
    private static final Set<String> ALLOWED_TYPES = Set.of("text", "image", "video", "file");

    private final ChatMessageMapper chatMessageMapper;
    private final UserMapper userMapper;
    private final MerchantMapper merchantMapper;
    private final MerchantCustomerServiceService merchantCustomerServiceService;
    private final ChatEventBroadcaster chatEventBroadcaster;
    private final NotificationService notificationService;

    @Override
    public List<CsConversationDTO> conversations(Long userId, boolean admin) {
        return chatMessageMapper.selectConversations(userId, admin);
    }

    /**
     * 获取历史会话记录（实现）
     *
     * 业务作用：获取两个用户之间的历史会话记录，支持游标分页。
     * 业务规则：双方ID不可为空；orderId为空时查非订单维度的通用聊天；受 MAX_PAGE_SIZE 约束。
     * 异常情况：双方用户ID为空抛 BusinessException(400)。
     * 注意事项：limit 受 MAX_PAGE_SIZE 约束。
     */
    @Override
    public List<ChatMessageDTO> getConversation(Long userId1, Long userId2, Long orderId, Long beforeId, Integer size) {
        if (userId1 == null || userId2 == null) {
            throw new BusinessException(400, "会话双方用户不能为空");
        }
        int pageSize = normalizeSize(size);
        // 双方互为收发方，任一方向都算同一会话
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
                .and(w -> w.eq(ChatMessage::getFrom_user_id_wsh, userId1)
                        .eq(ChatMessage::getTo_user_id_wsh, userId2)
                        .or()
                        .eq(ChatMessage::getFrom_user_id_wsh, userId2)
                        .eq(ChatMessage::getTo_user_id_wsh, userId1));
        // 按订单维度隔离会话，无订单时取通用会话
        if (orderId != null) {
            wrapper.eq(ChatMessage::getOrder_id_wsh, orderId);
        } else {
            wrapper.isNull(ChatMessage::getOrder_id_wsh);
        }
        // 游标分页，只取比游标更早的消息
        if (beforeId != null) {
            wrapper.lt(ChatMessage::getId_wsh, beforeId);
        }

        // 先倒序取最新一页，再翻回正序返回
        List<ChatMessage> descending = chatMessageMapper.selectList(
                wrapper.orderByDesc(ChatMessage::getId_wsh).last("LIMIT " + pageSize));
        return descending.stream()
                .sorted((left, right) -> Long.compare(nullSafeId(left), nullSafeId(right)))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * 查询未读消息（实现）
     *
     * 业务作用：查询指定用户所有未读消息。
     * 业务规则：用户ID不可为空。
     * 异常情况：用户ID为空抛 BusinessException(400)。
     * 注意事项：不改变已读状态。
     */
    @Override
    public List<ChatMessageDTO> getUnreadMessages(Long userId) {
        if (userId == null) {
            throw new BusinessException(400, "用户不能为空");
        }
        return toDTOList(chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getTo_user_id_wsh, userId)
                        .eq(ChatMessage::getRead_wsh, 0)
                        .orderByDesc(ChatMessage::getCreated_at_wsh)
                        .last("LIMIT " + MAX_PAGE_SIZE)));
    }

    /**
     * 统计未读消息总数（实现）
     *
     * 业务作用：统计指定用户的未读消息总数。
     * 业务规则：用户ID为空时返回0。
     */
    @Override
    public long countUnreadMessages(Long userId) {
        if (userId == null) {
            return 0;
        }
        Long count = chatMessageMapper.selectCount(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getTo_user_id_wsh, userId)
                        .eq(ChatMessage::getRead_wsh, 0));
        return count == null ? 0 : count;
    }

    /**
     * 发送消息（实现）
     *
     * 业务作用：发送一条聊天消息，校验合法性并进行规范化处理。
     * 业务规则：发送方和接收方不可相同；内容或附件不可同时为空；内容长度 ≤ 2000字符；类型仅支持 text/image/video/file。
     * 异常情况：参数不合法时抛 BusinessException(400)。
     * 注意事项：@Transactional 保证事务一致性。
     */
    @Transactional
    @Override
    public ChatMessageDTO sendMessage(ChatMessage message) {
        if (message == null) {
            throw new BusinessException(400, "消息不能为空");
        }
        if (message.getFrom_user_id_wsh() == null) {
            throw new BusinessException(400, "发送方不能为空");
        }
        if (message.getTo_user_id_wsh() == null) {
            throw new BusinessException(400, "接收方不能为空");
        }
        if (message.getFrom_user_id_wsh().equals(message.getTo_user_id_wsh())) {
            throw new BusinessException(400, "不能给自己发送消息");
        }
        String content = trimToNull(message.getContent_wsh());
        String fileUrl = trimToNull(message.getFile_url_wsh());
        // 文字内容与附件不能同时为空
        if (content == null && fileUrl == null) {
            throw new BusinessException(400, "消息内容或附件不能为空");
        }
        // 内容超长直接拒绝，避免撑爆存储
        if (content != null && content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(400, "消息内容过长");
        }

        message.setContent_wsh(content);
        message.setFile_url_wsh(fileUrl);
        message.setType_wsh(normalizeType(message.getType_wsh(), fileUrl));
        message.setRead_wsh(0);
        chatMessageMapper.insert(message);
        if (message.getOrder_id_wsh() == null) {
            notifyChatReceiver(message);
        }
        return toDTO(message);
    }

    /**
     * 普通私聊（无订单）落库后给接收方发一条站内通知，订单消息由履行服务自行通知。
     */
    private void notifyChatReceiver(ChatMessage message) {
        User sender = userMapper.selectById(message.getFrom_user_id_wsh());
        String senderName = sender == null ? "用户"
                : (sender.getNickname_wsh() != null && !sender.getNickname_wsh().isBlank()
                        ? sender.getNickname_wsh() : sender.getUsername_wsh());
        String preview = message.getContent_wsh() == null || message.getContent_wsh().isBlank()
                ? "[图片]" : message.getContent_wsh();
        if (preview.length() > 60) {
            preview = preview.substring(0, 60) + "…";
        }
        Notification notification = new Notification();
        notification.setUser_id_wsh(message.getTo_user_id_wsh());
        notification.setSender_id_wsh(message.getFrom_user_id_wsh());
        notification.setTitle_wsh("新聊天消息");
        notification.setContent_wsh(senderName + "：" + preview);
        notification.setType_wsh("chat");
        notification.setRelated_id_wsh(message.getFrom_user_id_wsh());
        notification.setIs_read_wsh(0);
        notificationService.create(notification);
    }

    /**
     * 标记单条消息已读（实现）
     *
     * 业务作用：将指定消息标记为已读。
     * 业务规则：仅接收方可标记已读，仅当前未读的消息会被更新。
     * 注意事项：入参为空时静默跳过。
     */
    @Transactional
    @Override
    public void markAsRead(Long messageId, Long userId) {
        if (messageId == null || userId == null) {
            return;
        }
        ChatMessage update = new ChatMessage();
        update.setRead_wsh(1);
        chatMessageMapper.update(
                update,
                new LambdaUpdateWrapper<ChatMessage>()
                        .eq(ChatMessage::getId_wsh, messageId)
                        .eq(ChatMessage::getTo_user_id_wsh, userId)
                        .eq(ChatMessage::getRead_wsh, 0));
    }

    /**
     * 标记会话已读（实现）
     *
     * 业务作用：将两个用户之间指定订单维度的全部未读消息标记为已读。
     * 业务规则：orderId为空时标记非订单维度的会话。
     * 注意事项：@Transactional 保证事务一致性；入参为空时静默跳过。
     */
    @Transactional
    @Override
    public void markConversationAsRead(Long currentUserId, Long otherUserId, Long orderId) {
        if (currentUserId == null || otherUserId == null) {
            return;
        }
        LambdaUpdateWrapper<ChatMessage> wrapper = new LambdaUpdateWrapper<ChatMessage>()
                .eq(ChatMessage::getFrom_user_id_wsh, otherUserId)
                .eq(ChatMessage::getTo_user_id_wsh, currentUserId)
                .eq(ChatMessage::getRead_wsh, 0);
        if (orderId != null) {
            wrapper.eq(ChatMessage::getOrder_id_wsh, orderId);
        } else {
            wrapper.isNull(ChatMessage::getOrder_id_wsh);
        }
        ChatMessage update = new ChatMessage();
        update.setRead_wsh(1);
        chatMessageMapper.update(update, wrapper);
    }

    /**
     * 联系商家客服：优先随机在线客服，没有在线客服时随机任一已授权客服。
     */
    @Override
    public ChatAgentAssignDTO contactMerchantCs(Long userId, Long merchantId) {
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (merchantId == null) {
            throw new BusinessException(400, "请先选择要咨询的商家");
        }
        Merchant merchant = merchantMapper.selectById(merchantId);
        if (merchant == null) {
            throw new BusinessException(404, "商家不存在");
        }
        if (merchant.getStatus_wsh() == null
                || !Integer.valueOf(StatusCode.MERCHANT_APPROVED.getValue()).equals(merchant.getStatus_wsh())) {
            throw new BusinessException(400, "该商家暂不可咨询");
        }
        Set<Long> approvedIds = merchantCustomerServiceService.getApprovedCsUserIds(merchantId);
        List<Long> candidates = approvedIds == null ? List.of() : approvedIds.stream()
                .filter(id -> id != null && !id.equals(userId))
                .sorted()
                .collect(Collectors.toList());
        if (candidates.isEmpty()) {
            throw new BusinessException(400, "该商家暂无客服");
        }
        List<Long> online = candidates.stream()
                .filter(chatEventBroadcaster::isOnline)
                .collect(Collectors.toList());
        List<Long> pool = online.isEmpty() ? candidates : online;
        Long agentId = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        User agent = userMapper.selectById(agentId);
        if (agent == null) {
            throw new BusinessException(400, "该商家暂无客服");
        }

        ChatAgentAssignDTO dto = new ChatAgentAssignDTO();
        dto.setUser_id_wsh(agentId);
        dto.setName_wsh(agent.getNickname_wsh() != null ? agent.getNickname_wsh() : agent.getUsername_wsh());
        dto.setAvatar_wsh(agent.getAvatar_wsh());
        dto.setMerchant_name_wsh(merchant.getName_wsh());
        return dto;
    }

    /**
     * 消息实体转DTO
     *
     * 业务作用：将消息实体转换为DTO。
     * 业务规则：入参为null时返回null。
     */
    private ChatMessageDTO toDTO(ChatMessage msg) {
        if (msg == null) {
            return null;
        }
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setId_wsh(msg.getId_wsh());
        dto.setFrom_user_id_wsh(msg.getFrom_user_id_wsh());
        dto.setTo_user_id_wsh(msg.getTo_user_id_wsh());
        dto.setOrder_id_wsh(msg.getOrder_id_wsh());
        dto.setContent_wsh(msg.getContent_wsh());
        dto.setType_wsh(msg.getType_wsh());
        dto.setFile_url_wsh(msg.getFile_url_wsh());
        dto.setRead_wsh(msg.getRead_wsh());
        dto.setCreated_at_wsh(msg.getCreated_at_wsh());
        return dto;
    }

    /**
     * 业务作用：批量把聊天消息实体转换为 DTO。
     * 数据处理：入参为 null 时返回空列表，否则流式逐条转换。
     * 业务规则：保证不返回 null。
     * 注意事项：与 toDTO 不同，这里对 null 列表做了兜底。
     */
    private List<ChatMessageDTO> toDTOList(List<ChatMessage> list) {
        if (list == null) {
            return List.of();
        }
        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }

    /**
     * 业务作用：把请求的分页条数收敛到合法区间。
     * 业务规则：分页条数上限由 MAX_PAGE_SIZE 决定。
     * 注意事项：返回值为 int，直接拼进 SQL 的 LIMIT 子句，因此必须保证是受控整数。
     */
    private int normalizeSize(Integer size) {
        if (size == null || size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    /**
     * 业务作用：把消息类型规范化为受支持的小写取值。
     * 业务规则：仅允许 text / image / video / file。
     * 异常情况：类型不在白名单内抛 BusinessException(400)「unsupported message type」。
     * 注意事项：类型为空但有附件时默认按 image 处理，不会按附件扩展名推断。
     */
    private String normalizeType(String type, String fileUrl) {
        String normalized = trimToNull(type);
        if (normalized == null) {
            return fileUrl == null ? "text" : "image";
        }
        normalized = normalized.toLowerCase();
        if (!ALLOWED_TYPES.contains(normalized)) {
            throw new BusinessException(400, "不支持的消息类型");
        }
        return normalized;
    }

    /**
     * 业务作用：把字符串 trim 后，空串统一转成 null。
     * 注意事项：该方法只判空串不判 isBlank，全空白字符会被 trim 成空串后转 null。
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 业务作用：取出消息 ID，null 时返回 0 用于排序比较。
     * 数据处理：id 为 null 返回 0L，否则返回原值。
     * 注意事项：数据库自增主键不会为 null，兜底仅防御性处理。
     */
    private long nullSafeId(ChatMessage message) {
        return message.getId_wsh() == null ? 0L : message.getId_wsh();
    }
}
