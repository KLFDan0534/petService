package com.pet.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.pet.common.AfterCommit;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.common.BusinessException;
import com.pet.customer.dto.ChatMessageDTO;
import com.pet.customer.dto.ComplaintCreateRequestDTO;
import com.pet.customer.dto.ComplaintDTO;
import com.pet.customer.dto.ComplaintEvidenceDTO;
import com.pet.customer.dto.ComplaintEvidenceSummaryDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.ComplaintMessageDTO;
import com.pet.customer.dto.ComplaintTargetsDTO;
import com.pet.customer.entity.ChatMessage;
import com.pet.customer.entity.Ticket;
import com.pet.customer.entity.TicketMessage;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.mapper.TicketMapper;
import com.pet.customer.mapper.TicketMessageMapper;
import com.pet.customer.service.ComplaintService;
import com.pet.mq.MessageSender;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.FileRecordService;
import com.pet.operation.service.RoleRecipientResolver;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.dto.CareRecordDTO;
import com.pet.pet.entity.CareRecord;
import com.pet.pet.entity.Pet;
import com.pet.pet.mapper.CareRecordMapper;
import com.pet.pet.mapper.PetMapper;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    private static final int EVIDENCE_CARE_LIMIT = 20;

    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_PROCESSING = "processing";
    private static final String STATUS_RESOLVED = "resolved";
    private static final String STATUS_REJECTED = "rejected";

    private final TicketMapper ticketMapper;
    private final TicketMessageMapper ticketMessageMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final OrderMapper orderMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final CareRecordMapper careRecordMapper;
    private final MerchantMapper merchantMapper;
    private final KeeperMapper keeperMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final PetMapper petMapper;
    private final MessageSender messageSender;
    private final RoleRecipientResolver recipients;
    private final FileRecordService files;

    @Override
    public List<ComplaintDTO> listByOwner(Long ownerId) {
        log.info("调用 listByOwner()");
        List<Ticket> list = ticketMapper.selectList(
                IssueQueries.ofKind("complaint")
                        .eq(Ticket::getUser_id_wsh, ownerId)
                        .orderByDesc(Ticket::getCreated_at_wsh));
        return toDTOList(list);
    }

    @Override
    public IPage<ComplaintDTO> listPageForStaff(TicketListRequestDTO pageParam, boolean admin) {
        requireAdmin(admin);
        return IssueQueries.page(ticketMapper, "complaint", pageParam).convert(this::toDTO);
    }

    @Override
    public ComplaintEvidenceDTO getEvidenceForStaff(Long id, boolean admin) {
        requireAdmin(admin);
        return buildEvidence(requireComplaint(id));
    }

    @Override
    public ComplaintTargetsDTO getTargets(Long ownerId) {
        log.info("调用 getTargets(), ownerId={}", ownerId);
        ComplaintTargetsDTO result = new ComplaintTargetsDTO();
        List<PetOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<PetOrder>()
                        .eq(PetOrder::getOwner_id_wsh, ownerId)
                        .orderByDesc(PetOrder::getCreated_at_wsh)
                        .last("LIMIT 50"));
        // 商家名称缓存
        Set<Long> merchantIds = orders.stream()
                .map(PetOrder::getMerchant_id_wsh)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Merchant> merchantMap = merchantIds.isEmpty() ? Map.of()
                : merchantMapper.selectBatchIds(merchantIds).stream()
                .collect(Collectors.toMap(Merchant::getId_wsh, m -> m, (a, b) -> a));

        // 寄养师名称缓存（订单标签与寄养师目标共用）
        Set<Long> keeperIds = orders.stream()
                .map(PetOrder::getKeeper_id_wsh)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Keeper> keeperMap = keeperIds.isEmpty() ? Map.of()
                : keeperMapper.selectBatchIds(keeperIds).stream()
                .collect(Collectors.toMap(Keeper::getId_wsh, k -> k, (a, b) -> a));

        // 服务名称缓存：让前端订单标签显示服务名而不是纯订单号
        Set<Long> serviceIds = orders.stream()
                .map(PetOrder::getService_id_wsh)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, ServiceItem> serviceMap = serviceIds.isEmpty() ? Map.of()
                : serviceItemMapper.selectBatchIds(serviceIds).stream()
                .collect(Collectors.toMap(ServiceItem::getId_wsh, s -> s, (a, b) -> a));

        // 宠物名称缓存
        Set<Long> petIds = orders.stream()
                .map(PetOrder::getPet_id_wsh)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Pet> petMap = petIds.isEmpty() ? Map.of()
                : petMapper.selectBatchIds(petIds).stream()
                .collect(Collectors.toMap(Pet::getId_wsh, p -> p, (a, b) -> a));

        // 1) 订单目标
        List<ComplaintTargetsDTO.OrderTarget> orderTargets = new ArrayList<>();
        for (PetOrder o : orders) {
            ComplaintTargetsDTO.OrderTarget t = new ComplaintTargetsDTO.OrderTarget();
            t.setId_wsh(o.getId_wsh());
            t.setOrder_no_wsh(o.getOrder_no_wsh());
            t.setStatus_wsh(o.getStatus_wsh());
            t.setMerchant_id_wsh(o.getMerchant_id_wsh());
            Merchant m = o.getMerchant_id_wsh() != null ? merchantMap.get(o.getMerchant_id_wsh()) : null;
            t.setMerchant_name_wsh(m != null ? m.getName_wsh() : null);
            t.setKeeper_id_wsh(o.getKeeper_id_wsh());
            Keeper k = o.getKeeper_id_wsh() != null ? keeperMap.get(o.getKeeper_id_wsh()) : null;
            t.setKeeper_name_wsh(k != null ? k.getName_wsh() : null);
            ServiceItem s = o.getService_id_wsh() != null ? serviceMap.get(o.getService_id_wsh()) : null;
            t.setService_name_wsh(s != null ? s.getName_wsh() : null);
            Pet p = o.getPet_id_wsh() != null ? petMap.get(o.getPet_id_wsh()) : null;
            t.setPet_name_wsh(p != null ? p.getName_wsh() : null);
            t.setStart_date_wsh(o.getStart_date_wsh());
            t.setEnd_date_wsh(o.getEnd_date_wsh());
            t.setCreated_at_wsh(o.getCreated_at_wsh());
            orderTargets.add(t);
        }
        result.setOrders_wsh(orderTargets);
        return result;
    }

    @Transactional
    @Override
    public ComplaintDTO create(ComplaintCreateRequestDTO request, Long ownerId) {
        if (request == null || request.getOrder_id_wsh() == null) {
            throw new BusinessException(400, "请选择本人订单");
        }
        // 同一笔订单串行核对当前寄养员和未结投诉。
        PetOrder order = orderMapper.selectByIdForUpdate(request.getOrder_id_wsh());
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (ownerId == null || !ownerId.equals(order.getOwner_id_wsh())) {
            throw new BusinessException(403, "无权对非本人订单发起投诉");
        }
        String type = request.getTarget_type_wsh();
        boolean keeper = "keeper".equals(type);
        if (!keeper && !"service".equals(type)) {
            throw new BusinessException(400, "请选择本次服务或寄养员");
        }
        Long target = keeper ? order.getKeeper_id_wsh() : order.getService_id_wsh();
        if (target == null || ((keeper || request.getTarget_id_wsh() != null) && !target.equals(request.getTarget_id_wsh()))) {
            throw new BusinessException(400, "投诉对象与订单不符，请重新选择");
        }
        String content = request.getContent_wsh();
        if (content == null || content.isBlank() || content.length() > 2000) {
            throw new BusinessException(400, "请填写不超过2000字的投诉说明");
        }
        String images = request.getImages_wsh();
        if (images == null || images.isBlank()) {
            throw new BusinessException(400, "请上传照片证据");
        }
        files.requireComplaintImages(ownerId, images);
        if (ticketMapper.selectCount(IssueQueries.ofKind("complaint")
                .eq(Ticket::getUser_id_wsh, ownerId)
                .gt(Ticket::getCreated_at_wsh, LocalDateTime.now().minusMinutes(10))) >= 3) {
            throw new BusinessException(429, "投诉提交过于频繁，请稍后再试");
        }
        if (ticketMapper.selectCount(IssueQueries.ofKind("complaint")
                .eq(Ticket::getUser_id_wsh, ownerId)
                .eq(Ticket::getOrder_id_wsh, order.getId_wsh())
                .eq(Ticket::getTarget_type_wsh, type)
                .eq(Ticket::getTarget_id_wsh, target)
                .in(Ticket::getStatus_wsh, STATUS_PENDING, STATUS_PROCESSING)) > 0) {
            throw new BusinessException(400, "该订单的同一对象已有投诉正在处理，请勿重复提交");
        }

        Ticket complaint = new Ticket();
        complaint.setKind_wsh("complaint");
        complaint.setTitle_wsh(keeper ? "寄养员投诉" : "服务投诉");
        complaint.setContent_wsh(content.strip());
        complaint.setOrder_id_wsh(order.getId_wsh());
        complaint.setMerchant_id_wsh(order.getMerchant_id_wsh());
        complaint.setTarget_id_wsh(target);
        complaint.setTarget_type_wsh(type);
        complaint.setImages_wsh(images);
        complaint.setUser_id_wsh(ownerId);
        complaint.setStatus_wsh(STATUS_PENDING);
        ticketMapper.insert(complaint);
        for (Long adminId : recipients.findActiveUserIdsByRole("ADMIN")) {
            notifyUser(adminId, complaint, "新投诉待处理", "请在投诉管理中查看并审核。");
        }
        return toDTO(complaint);
    }

    private void notifyUser(Long userId, Ticket complaint, String title, String content) {
        Notification note = new Notification();
        note.setUser_id_wsh(userId);
        note.setType_wsh("complaint");
        note.setRelated_id_wsh(complaint.publicId());
        note.setTitle_wsh(title);
        note.setContent_wsh(content);
        notificationService.create(note);
    }

    @Transactional
    @Override
    public ComplaintDTO processForStaff(Long id, String result, String status, boolean admin) {
        requireAdmin(admin);
        if (result == null || result.isBlank()) {
            throw new BusinessException(400, "请填写处理意见");
        }
        return processLoaded(requireComplaint(id), result, status);
    }

    @Transactional
    @Override
    public ComplaintDTO accept(Long id, boolean admin) {
        requireAdmin(admin);
        Ticket complaint = requireComplaint(id);
        int affected = ticketMapper.casUpdateStatus(
                complaint.getId_wsh(), STATUS_PENDING, STATUS_PROCESSING, "投诉已受理，正在处理中");
        if (affected == 0) {
            throw new BusinessException(400, "仅待处理的投诉可受理");
        }
        complaint.setStatus_wsh(STATUS_PROCESSING);
        complaint.setResult_wsh("投诉已受理，正在处理中");
        notifyUser(complaint.getUser_id_wsh(), complaint,
                "投诉受理通知",
                "您的投诉「" + complaint.getTitle_wsh() + "」已被受理，正在处理中。");
        return toDTO(complaint);
    }

    @Override
    public List<ComplaintMessageDTO> listMessages(Long id, Long userId, boolean admin) {
        Ticket complaint = requireComplaint(id);
        if (userId == null || !userId.equals(complaint.getUser_id_wsh())) {
            requireAdmin(admin);
        }
        return IssueQueries.messages(ticketMessageMapper, complaint.getId_wsh()).stream()
                .map(message -> toMessageDTO(message, id)).toList();
    }

    private ComplaintMessageDTO toMessageDTO(TicketMessage message, Long complaintId) {
        ComplaintMessageDTO dto = new ComplaintMessageDTO();
        dto.setId_wsh(message.getLegacy_complaint_message_id_wsh() == null
                ? message.getId_wsh() : message.getLegacy_complaint_message_id_wsh());
        dto.setComplaint_id_wsh(complaintId);
        dto.setFrom_user_id_wsh(message.getUser_id_wsh());
        if (message.getUser_id_wsh() != null) {
            User sender = userMapper.selectById(message.getUser_id_wsh());
            dto.setFrom_user_name_wsh(sender != null
                    ? (sender.getNickname_wsh() != null ? sender.getNickname_wsh() : sender.getUsername_wsh())
                    : null);
        }
        dto.setTo_user_id_wsh(message.getTo_user_id_wsh());
        dto.setContent_wsh(message.getContent_wsh());
        dto.setFile_url_wsh(message.getFile_url_wsh());
        dto.setIs_read_wsh(message.getIs_read_wsh());
        dto.setCreated_at_wsh(message.getCreated_at_wsh());
        return dto;
    }

    private Ticket requireComplaint(Long id) {
        Ticket complaint = ticketMapper.selectComplaintById(id);
        if (complaint == null) {
            throw new BusinessException(404, "投诉不存在");
        }
        return complaint;
    }

    private void requireAdmin(boolean admin) {
        if (!admin) {
            throw new BusinessException(403, "仅平台管理员可审核投诉");
        }
    }

    private ComplaintDTO processLoaded(Ticket complaint, String result, String status) {
        String current = complaint.getStatus_wsh();
        String targetResult = result == null ? null : result.trim();

        // 1) 幂等：已经是目标状态且结论一致 → 不写库、不发通知、直接返回当前数据
        if (status.equals(current) && Objects.equals(targetResult, trimResult(complaint.getResult_wsh()))) {
            log.info("投诉 {} 已是 {} 且结论一致，按幂等直接返回", complaint.publicId(), status);
            return toDTO(complaint);
        }
        // 2) 终态不允许再变：resolved ↔ rejected 互转、终态覆盖结论一律拒绝
        if (STATUS_RESOLVED.equals(current) || STATUS_REJECTED.equals(current)) {
            throw new BusinessException(400, "该投诉已处理完成，不能再次处理");
        }
        // 3) 只有非终态（pending / processing）才允许进入终态
        if (!STATUS_PENDING.equals(current) && !STATUS_PROCESSING.equals(current)) {
            throw new BusinessException(400, "当前状态不允许该操作");
        }
        // 4) 条件更新（CAS）：WHERE id=? AND status=<读到的前态>，并发下只有一个能改成功
        int affected = ticketMapper.casUpdateStatus(
                complaint.getId_wsh(), current, status, targetResult);
        if (affected == 0) {
            // 别人先改了：如果改成了同样的结果，按幂等返回；否则要求刷新
            Ticket latest = requireComplaint(complaint.publicId());
            if (status.equals(latest.getStatus_wsh())
                    && Objects.equals(targetResult, trimResult(latest.getResult_wsh()))) {
                log.info("投诉 {} 并发处理结果一致，按幂等返回", complaint.publicId());
                return toDTO(latest);
            }
            throw new BusinessException(400, "该投诉状态已变化，请刷新后重试");
        }
        complaint.setStatus_wsh(status);
        complaint.setResult_wsh(targetResult);

        // 5) 用户通知的唯一投递路径是 MQ（ComplaintProcessListener），此处不再同步发通知，
        //    否则一次处理会产生两条内容重复、语言不一致的站内通知。
        Long complaintId = complaint.publicId();
        AfterCommit.run(() -> {
            try {
                messageSender.sendComplaintProcess(complaintId);
            } catch (Exception e) {
                log.warn("发送投诉处理消息失败: complaintId={}", complaintId, e);
            }
        });
        return toDTO(complaint);
    }

    private String trimResult(String value) {
        return value == null ? null : value.trim();
    }

    private ComplaintEvidenceDTO buildEvidence(Ticket complaint) {
        ComplaintDTO complaintDTO = toDTO(complaint);
        ComplaintEvidenceDTO evidence = new ComplaintEvidenceDTO();
        evidence.setComplaint_wsh(complaintDTO);
        evidence.setSummary_wsh(complaintDTO.getEvidence_summary_wsh());
        Long orderId = evidence.getSummary_wsh() == null ? null : complaint.getOrder_id_wsh();
        evidence.setChat_messages_wsh(listEvidenceChatMessages(orderId, complaint.getUser_id_wsh()));
        evidence.setCare_records_wsh(listEvidenceCareRecords(orderId));
        return evidence;
    }

    private List<ComplaintDTO> toDTOList(List<Ticket> list) {
        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }

    private ComplaintDTO toDTO(Ticket entity) {
        if (entity == null) {
            return null;
        }
        ComplaintDTO dto = new ComplaintDTO();
        dto.setId_wsh(entity.publicId());
        dto.setOrder_id_wsh(entity.getOrder_id_wsh());
        dto.setMerchant_id_wsh(entity.getMerchant_id_wsh());
        dto.setOwner_id_wsh(entity.getUser_id_wsh());
        if (entity.getUser_id_wsh() != null) {
            User owner = userMapper.selectById(entity.getUser_id_wsh());
            dto.setOwner_name_wsh(owner != null
                    ? (owner.getNickname_wsh() != null ? owner.getNickname_wsh() : owner.getUsername_wsh())
                    : null);
        }
        dto.setTarget_id_wsh(entity.getTarget_id_wsh());
        dto.setTarget_type_wsh(entity.getTarget_type_wsh());
        dto.setTitle_wsh(entity.getTitle_wsh());
        dto.setContent_wsh(entity.getContent_wsh());
        dto.setImages_wsh(entity.getImages_wsh());
        dto.setStatus_wsh(entity.getStatus_wsh());
        dto.setResult_wsh(entity.getResult_wsh());
        dto.setEvidence_summary_wsh(buildEvidenceSummary(entity));
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }

    private ComplaintEvidenceSummaryDTO buildEvidenceSummary(Ticket complaint) {
        Long orderId = complaint.getOrder_id_wsh();
        if (orderId == null) {
            return null;
        }
        PetOrder order = orderMapper.selectById(orderId);
        if (order == null || complaint.getUser_id_wsh() == null || !complaint.getUser_id_wsh().equals(order.getOwner_id_wsh())) {
            return null;
        }
        ComplaintEvidenceSummaryDTO summary = new ComplaintEvidenceSummaryDTO();
        summary.setOrder_id_wsh(orderId);
        summary.setOrder_no_wsh(order.getOrder_no_wsh());
        summary.setOrder_status_wsh(order.getStatus_wsh());
        summary.setChat_message_count_wsh(countChatMessages(orderId, complaint.getUser_id_wsh()));
        summary.setCare_record_count_wsh(countCareRecords(orderId));
        summary.setLatest_chat_time_wsh(latestChatTime(orderId, complaint.getUser_id_wsh()));
        summary.setLatest_care_record_time_wsh(latestCareRecordTime(orderId));
        return summary;
    }

    private LambdaQueryWrapper<ChatMessage> ownerConversation(Long orderId, Long ownerId) {
        return new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getOrder_id_wsh, orderId)
                .and(q -> q.eq(ChatMessage::getFrom_user_id_wsh, ownerId)
                        .or().eq(ChatMessage::getTo_user_id_wsh, ownerId));
    }

    private long countChatMessages(Long orderId, Long ownerId) {
        Long count = chatMessageMapper.selectCount(ownerConversation(orderId, ownerId));
        return count == null ? 0L : count;
    }

    private long countCareRecords(Long orderId) {
        Long count = careRecordMapper.selectCount(new LambdaQueryWrapper<CareRecord>()
                .eq(CareRecord::getOrder_id_wsh, orderId));
        return count == null ? 0L : count;
    }

    private java.time.LocalDateTime latestChatTime(Long orderId, Long ownerId) {
        ChatMessage message = chatMessageMapper.selectOne(ownerConversation(orderId, ownerId)
                .orderByDesc(ChatMessage::getCreated_at_wsh)
                .last("LIMIT 1"));
        return message == null ? null : message.getCreated_at_wsh();
    }

    private java.time.LocalDateTime latestCareRecordTime(Long orderId) {
        CareRecord record = careRecordMapper.selectOne(new LambdaQueryWrapper<CareRecord>()
                .eq(CareRecord::getOrder_id_wsh, orderId)
                .orderByDesc(CareRecord::getRecord_time_wsh)
                .orderByDesc(CareRecord::getCreated_at_wsh)
                .last("LIMIT 1"));
        if (record == null) {
            return null;
        }
        return record.getRecord_time_wsh() != null ? record.getRecord_time_wsh() : record.getCreated_at_wsh();
    }

    private List<ChatMessageDTO> listEvidenceChatMessages(Long orderId, Long ownerId) {
        if (orderId == null) {
            return List.of();
        }
        return chatMessageMapper.selectList(ownerConversation(orderId, ownerId)
                        .orderByAsc(ChatMessage::getId_wsh))
                .stream()
                .map(this::toChatDTO)
                .collect(Collectors.toList());
    }

    private List<CareRecordDTO> listEvidenceCareRecords(Long orderId) {
        if (orderId == null) {
            return List.of();
        }
        return careRecordMapper.selectList(new LambdaQueryWrapper<CareRecord>()
                        .eq(CareRecord::getOrder_id_wsh, orderId)
                        .orderByDesc(CareRecord::getRecord_time_wsh)
                        .orderByDesc(CareRecord::getCreated_at_wsh)
                        .last("LIMIT " + EVIDENCE_CARE_LIMIT))
                .stream()
                .map(this::toCareDTO)
                .collect(Collectors.toList());
    }

    private ChatMessageDTO toChatDTO(ChatMessage message) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setId_wsh(message.getId_wsh());
        dto.setFrom_user_id_wsh(message.getFrom_user_id_wsh());
        dto.setTo_user_id_wsh(message.getTo_user_id_wsh());
        dto.setOrder_id_wsh(message.getOrder_id_wsh());
        dto.setContent_wsh(message.getContent_wsh());
        dto.setType_wsh(message.getType_wsh());
        dto.setFile_url_wsh(message.getFile_url_wsh());
        dto.setRead_wsh(message.getRead_wsh());
        dto.setCreated_at_wsh(message.getCreated_at_wsh());
        return dto;
    }

    private CareRecordDTO toCareDTO(CareRecord record) {
        CareRecordDTO dto = new CareRecordDTO();
        dto.setId_wsh(record.getId_wsh());
        dto.setOrder_id_wsh(record.getOrder_id_wsh());
        dto.setPet_id_wsh(record.getPet_id_wsh());
        dto.setKeeper_id_wsh(record.getKeeper_id_wsh());
        dto.setType_wsh(record.getType_wsh());
        dto.setContent_wsh(record.getContent_wsh());
        dto.setImages_wsh(record.getImages_wsh());
        dto.setRecord_time_wsh(record.getRecord_time_wsh());
        dto.setCreated_at_wsh(record.getCreated_at_wsh());
        return dto;
    }
}
