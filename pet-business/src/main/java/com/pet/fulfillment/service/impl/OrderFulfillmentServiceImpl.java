package com.pet.fulfillment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.KeeperAttendanceService;
import com.pet.common.AfterCommit;
import com.pet.common.BookingUnit;
import com.pet.common.BusinessException;
import com.pet.common.OrderStatus;
import com.pet.customer.dto.ChatMessageDTO;
import com.pet.customer.entity.ChatMessage;
import com.pet.customer.service.ChatEventBroadcaster;
import com.pet.customer.service.ChatService;
import com.pet.customer.service.MerchantCustomerServiceService;
import com.pet.pet.dto.CareRecordRequestDTO;
import com.pet.fulfillment.dto.DailyStatusDTO;
import com.pet.fulfillment.dto.SendOrderMessageRequestDTO;
import com.pet.fulfillment.service.OrderFulfillmentService;
import com.pet.fulfillment.vo.OrderFulfillmentOverviewVO;
import com.pet.operation.entity.FileRecord;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.FileRecordService;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.impl.MinIoService;
import com.pet.mq.MessageSender;
import com.pet.order.dto.OrderDTO;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.dto.CareRecordDTO;
import com.pet.pet.entity.CareRecord;
import com.pet.pet.mapper.CareRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 订单履行服务实现，提供宠物寄养/照看服务履行阶段的护理记录管理、
 * 订单参与者聊天通讯以及每日上传状态跟踪。
 * <p>权限控制：宠物主、照看者、商家和管理员均可查看订单履行信息；
 * 但仅照看者、商家和管理员可创建护理记录（照看者需在岗）。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderFulfillmentServiceImpl implements OrderFulfillmentService {

    private static final DateTimeFormatter DATETIME_WITH_SPACE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderMapper orderMapper;
    private final KeeperMapper keeperMapper;
    private final MerchantMapper merchantMapper;
    private final CareRecordMapper careRecordMapper;
    private final ChatService chatService;
    private final ChatEventBroadcaster chatEventBroadcaster;
    private final MinIoService minIoService;
    private final FileRecordService fileRecordService;
    private final NotificationService notificationService;
    private final KeeperAttendanceService keeperAttendanceService;
    private final MessageSender messageSender;
    private final MerchantCustomerServiceService support;

    /**
     * 获取订单履行概览，聚合订单信息、用户角色、护理时间线和每日上传状态。
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @return 订单履行概览视图对象
     */
    @Override
    public OrderFulfillmentOverviewVO getOverview(Long userId, boolean admin, Long orderId) {
        OrderAccess access = requireAccess(userId, admin, orderId);
        PetOrder entity = access.order();

        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setId_wsh(entity.getId_wsh());
        orderDTO.setOrder_no_wsh(entity.getOrder_no_wsh());
        orderDTO.setOwner_id_wsh(entity.getOwner_id_wsh());
        orderDTO.setPet_id_wsh(entity.getPet_id_wsh());
        orderDTO.setKeeper_id_wsh(entity.getKeeper_id_wsh());
        orderDTO.setMerchant_id_wsh(entity.getMerchant_id_wsh());
        orderDTO.setService_id_wsh(entity.getService_id_wsh());
        orderDTO.setStart_date_wsh(entity.getStart_date_wsh());
        orderDTO.setEnd_date_wsh(entity.getEnd_date_wsh());
        orderDTO.setBilling_unit_wsh(entity.getBilling_unit_wsh());
        orderDTO.setQuantity_wsh(entity.getQuantity_wsh());
        orderDTO.setUnit_price_wsh(entity.getUnit_price_wsh());
        orderDTO.setDuration_minutes_wsh(entity.getDuration_minutes_wsh());
        orderDTO.setTotal_amount_wsh(entity.getTotal_amount_wsh());
        orderDTO.setDiscount_wsh(entity.getDiscount_wsh());
        orderDTO.setFinal_amount_wsh(entity.getFinal_amount_wsh());
        orderDTO.setStatus_wsh(entity.getStatus_wsh());
        orderDTO.setRemark_wsh(entity.getRemark_wsh());
        orderDTO.setCreated_at_wsh(entity.getCreated_at_wsh());

        OrderFulfillmentOverviewVO vo = new OrderFulfillmentOverviewVO();
        vo.setOrder_wsh(orderDTO);
        vo.setRole_wsh(access.roleName());
        vo.setOwner_user_id_wsh(entity.getOwner_id_wsh());
        vo.setKeeper_user_id_wsh(access.keeperUserId());
        vo.setMerchant_user_id_wsh(access.merchantUserId());
        vo.setTimeline_wsh(listTimeline(userId, admin, orderId).stream()
                .map(CareRecordDTO::from)
                .collect(Collectors.toList()));
        vo.setDaily_status_wsh(getDailyUploadStatus(userId, admin, orderId));
        return vo;
    }

    /**
     * 获取订单护理记录时间线。
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @return 护理记录列表，按记录时间和创建时间倒序
     */
    @Override
    public List<CareRecord> listTimeline(Long userId, boolean admin, Long orderId) {
        requireAccess(userId, admin, orderId);
        return timeline(orderId);
    }

    private List<CareRecord> timeline(Long orderId) {
        return careRecordMapper.selectList(
                new LambdaQueryWrapper<CareRecord>()
                        .eq(CareRecord::getOrder_id_wsh, orderId)
                        .orderByDesc(CareRecord::getRecord_time_wsh)
                        .orderByDesc(CareRecord::getCreated_at_wsh)).stream()
                .filter(r -> !isBlank(r.getContent_wsh()) || hasPhotos(r.getImages_wsh())).toList();
    }

    /**
     * 获取每日护理记录上传状态。
     * <p>遍历服务期间的每一天，检查是否有对应的护理记录上传，
     * 返回已上传天集合、缺失天集合和完整度标识。</p>
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @return 每日上传状态DTO
     */
    @Override
    public DailyStatusDTO getDailyUploadStatus(Long userId, boolean admin, Long orderId) {
        OrderAccess access = requireAccess(userId, admin, orderId);
        List<CareRecord> records = timeline(orderId);
        Set<LocalDate> uploadedDays = new java.util.TreeSet<>();
        for (CareRecord record : records) {
            if (record.getRecord_time_wsh() != null) {
                uploadedDays.add(record.getRecord_time_wsh().toLocalDate());
            }
        }

        List<String> requiredDays = new ArrayList<>();
        List<String> missingDays = new ArrayList<>();
        LocalDate cursor = access.order().getStart_date_wsh();
        LocalDate lastDay = lastServiceDay(access.order());
        // 按服务期逐日核对，含最后服务日（离店日当天仍需上传日报）
        while (cursor != null && lastDay != null && !cursor.isAfter(lastDay)) {
            requiredDays.add(cursor.toString());
            if (!uploadedDays.contains(cursor)) {
                missingDays.add(cursor.toString());
            }
            cursor = cursor.plusDays(1);
        }

        DailyStatusDTO status = new DailyStatusDTO();
        status.setRequired_days_wsh(requiredDays);
        status.setUploaded_days_wsh(uploadedDays.stream().map(LocalDate::toString).toList());
        status.setMissing_days_wsh(missingDays);
        status.setComplete_wsh(missingDays.isEmpty());
        status.setRecord_count_wsh(records.size());
        return status;
    }

    /**
     * 服务期的最后一天（含）。
     * <p>
     * 只有 session/hour 的 end_date 是排他边界（= start+1），需回退一天；
     * night 的 end_date 是离店日（D+N），当天仍有交接，原样即最后服务日。
     * <p>
     * 提前接走已完成时，不要求上传未来日期的记录：最后一天收敛到接走确认日。
     * 超期未接走（订单仍为 received/in_progress 且未确认接走）时，最后一天放宽到今天，
     * 保证滞留期间仍能上传照护动态。
     */
    private LocalDate lastServiceDay(PetOrder order) {
        LocalDate end = order.getEnd_date_wsh();
        if (end == null) {
            return null;
        }
        String mode = BookingUnit.bookingMode(BookingUnit.normalize(order.getBilling_unit_wsh()));
        boolean slotUnit = BookingUnit.MODE_SLOT.equals(mode);
        LocalDate last = slotUnit ? end.minusDays(1) : end;
        LocalDateTime confirmedAt = order.getCheckout_confirmed_at_wsh();
        if (confirmedAt != null) {
            LocalDate confirmedDate = confirmedAt.toLocalDate();
            if (last.isAfter(confirmedDate)) {
                last = confirmedDate;
            }
        } else if (stillServing(order)) {
            // 超期未接走：订单仍在服务中，今天（及之前的超期日）仍需可记录照护动态
            LocalDate today = LocalDate.now();
            if (today.isAfter(last)) {
                last = today;
            }
        }
        return last;
    }

    /** 订单是否仍处于可记录照护动态的服务阶段（已接收宠物或服务中）。 */
    private boolean stillServing(PetOrder order) {
        String status = order.getStatus_wsh();
        return OrderStatus.RECEIVED.equals(status) || OrderStatus.IN_PROGRESS.equals(status);
    }

    /**
     * 服务期的第一天（含）。
     * <p>
     * 取订单开始日、实际接收宠物日（received_at）与实际开始服务日（started_at）中最早的一天：
     * 系统允许看护者提前接收宠物并提前开始服务（startService 不校验日期），
     * 提前接手期间记录的照护动态不能因为早于订单开始日而被拒绝。三者皆空时返回 null。
     */
    private LocalDate firstServiceDay(PetOrder order) {
        LocalDate first = order.getStart_date_wsh();
        LocalDateTime receivedAt = order.getReceived_at_wsh();
        if (receivedAt != null) {
            first = earlier(first, receivedAt.toLocalDate());
        }
        LocalDateTime startedAt = order.getStarted_at_wsh();
        if (startedAt != null) {
            first = earlier(first, startedAt.toLocalDate());
        }
        return first;
    }

    /** 取两个日期中较早的一个，null 视为无约束。 */
    private static LocalDate earlier(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        return b.isBefore(a) ? b : a;
    }

    /**
     * 校验照护记录日期落在服务期内。
     * <p>窗口为 [firstServiceDay, lastServiceDay]；任一边界缺失时不做限制。
     * 越界抛 BusinessException(400)，文案带上可记录的日期区间便于前端直接展示。
     */
    private void assertRecordDateWithinService(OrderAccess access, LocalDate happenedDate) {
        LocalDate firstDay = firstServiceDay(access.order());
        LocalDate lastDay = lastServiceDay(access.order());
        if (firstDay == null || lastDay == null) {
            return;
        }
        if (happenedDate.isBefore(firstDay) || happenedDate.isAfter(lastDay)) {
            throw new BusinessException(400,
                    String.format("照护记录时间需在服务期内（%s 至 %s）", firstDay, lastDay));
        }
    }

    /**
     * 创建护理时间线记录。
     * <p>校验写入权限（仅照看者/商家/管理员），检查记录日期在服务期间内，
     * 并校验照看者当前在岗状态。创建后发送站内通知给宠物主。</p>
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param request 创建护理记录请求
     * @return 创建的护理记录实体
     * @throws BusinessException 如果权限不足、日期越界或内容为空
     */
    @Transactional
    @Override
    public CareRecord createTimelineRecord(Long userId, boolean admin, Long orderId, CareRecordRequestDTO request) {
        OrderAccess access = requireWritableCareAccess(userId, admin, orderId);
        if (request == null) {
            throw new BusinessException(400, "照护记录不能为空");
        }
        CareRecord record = buildCareRecord(access, request.getType_wsh(), request.getContent_wsh(),
                request.getImages_wsh(), request.getRecord_time_wsh());
        careRecordMapper.insert(record);
        notifyOwnerViaMq(record);
        return record;
    }

    /**
     * 创建护理时间线记录（含文件上传）。
     * <p>上传图片到 MinIO 存储，将返回的URL拼接后创建记录。
     * 仅支持图片类型文件上传。</p>
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param type 记录类型
     * @param content 记录文本内容
     * @param recordTime 记录时间字符串
     * @param files 上传的图片文件列表
     * @return 创建的护理记录实体
     * @throws BusinessException 如果图片为空或格式不正确
     */
    @Transactional
    @Override
    public CareRecord createTimelineRecordWithFiles(Long userId, boolean admin, Long orderId,
                                                    String type, String content, String recordTime,
                                                    List<MultipartFile> files) {
        OrderAccess access = requireWritableCareAccess(userId, admin, orderId);
        if (isBlank(content)) throw new BusinessException(400, "请填写照护说明");
        LocalDateTime happenedAt = parseDateTime(recordTime);
        // 先校验记录日期再上传文件：日期不合法时不往 MinIO 写孤儿图片
        assertRecordDateWithinService(access, (happenedAt != null ? happenedAt : LocalDateTime.now()).toLocalDate());
        List<String> urls = uploadFiles(userId, orderId, "care-records", files);
        if (urls.isEmpty()) throw new BusinessException(400, "请至少上传一张照片");
        CareRecord record = buildCareRecord(access, type, content, String.join(",", urls), happenedAt);
        careRecordMapper.insert(record);
        notifyOwnerViaMq(record);
        return record;
    }

    /**
     * 获取订单聊天会话列表（支持基于游标的分页）。
     * <p>自动解析消息收发双方的用户ID。</p>
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param otherUserId 对方用户ID（为空则自动推断）
     * @param beforeId 游标ID
     * @param size 返回条数上限
     * @return 聊天消息DTO列表
     */
    @Override
    public List<ChatMessageDTO> listConversation(Long userId, boolean admin, Long orderId, Long otherUserId,
                                                 Long beforeId, Integer size) {
        var pair = resolveConversation(userId, admin, orderId, otherUserId);
        return chatService.getConversation(pair.actor(), pair.other(), orderId, beforeId, size);
    }

    /**
     * 【发送订单聊天消息】以文本或已有附件URL发送一条订单消息
     *
     * 业务作用：校验订单访问权限后组装 ChatMessage，落库并给接收方发站内通知，同时通过 SSE 广播消息。
     * 业务规则：request 不能为空；发送者由 resolveChatActorUserId 决定（管理员可代发）；接收者必须是订单参与方且不能是自己；内容与附件URL不能同时为空。
     * 异常情况：request 为空抛 BusinessException(400)；无订单访问权限抛 403；订单不存在抛 404；收发双方非法抛 400。
     * 注意事项：@Transactional 标注但通知与广播在同一事务内执行，广播失败会连带回滚；本方法只接受已有 file_url_wsh，不处理文件上传，上传走 sendMessageWithFile。
     */
    @Transactional
    @Override
    public ChatMessageDTO sendMessage(Long userId, boolean admin, Long orderId, SendOrderMessageRequestDTO request) {
        if (request == null) {
            throw new BusinessException(400, "消息不能为空");
        }
        var pair = resolveConversation(userId, admin, orderId, request.getTo_user_id_wsh());
        ChatMessage message = buildMessage(pair.actor(), pair.other(), orderId, request.getContent_wsh(),
                request.getType_wsh(), request.getFile_url_wsh());
        ChatMessageDTO saved = chatService.sendMessage(message);
        notifyUser(pair.other(), pair.actor(), "新订单消息", defaultText(request.getContent_wsh(), "收到附件"), orderId);
        chatEventBroadcaster.broadcastMessage(saved);
        return saved;
    }

    /**
     * 发送订单聊天消息（含文件上传）。
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param toUserId 接收方用户ID
     * @param content 消息内容
     * @param type 消息类型
     * @param file 上传的图片文件
     * @return 发送后的聊天消息DTO
     */
    /**
     * 发送订单聊天消息（含文件上传）。
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param toUserId 接收方用户ID
     * @param content 消息内容
     * @param type 消息类型
     * @param file 上传的图片文件
     * @return 发送后的聊天消息DTO
     */
    @Transactional
    @Override
    public ChatMessageDTO sendMessageWithFile(Long userId, boolean admin, Long orderId,
                                              Long toUserId, String content, String type, MultipartFile file) {
        var pair = resolveConversation(userId, admin, orderId, toUserId);
        List<String> urls = uploadFiles(pair.actor(), orderId, "order-chat", file == null ? List.of() : List.of(file));
        String fileUrl = urls.isEmpty() ? null : urls.get(0);
        ChatMessage message = buildMessage(pair.actor(), pair.other(), orderId, content,
                defaultText(type, "image"), fileUrl);
        ChatMessageDTO saved = chatService.sendMessage(message);
        notifyUser(pair.other(), pair.actor(), "新订单消息", defaultText(content, "收到照片"), orderId);
        chatEventBroadcaster.broadcastMessage(saved);
        return saved;
    }

    /**
     * 将订单聊天会话中对方发来的消息全部标记为已读。
     *
     * @param userId 当前用户ID
     * @param admin 是否为管理员
     * @param orderId 订单ID
     * @param otherUserId 对方用户ID
     */
    @Transactional
    @Override
    public void markConversationAsRead(Long userId, boolean admin, Long orderId, Long otherUserId) {
        var pair = resolveConversation(userId, admin, orderId, otherUserId);
        chatService.markConversationAsRead(pair.actor(), pair.other(), orderId);
    }


    private boolean hasPhotos(String images) {
        return !isBlank(images) && java.util.Arrays.stream(images.split(","))
                .anyMatch(url -> url.trim().matches("(?:https?://|/)[^\\s]+"));
    }

    private CareRecord requireRecord(Long id) {
        CareRecord record = careRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(404, "照护记录不存在");
        return record;
    }

    @Override
    public CareRecord getRecord(Long userId, boolean admin, Long id) {
        CareRecord record = requireRecord(id);
        requireAccess(userId, admin, record.getOrder_id_wsh());
        return record;
    }

    @Transactional
    @Override
    public CareRecord updateRecord(Long userId, boolean admin, Long id, CareRecordRequestDTO request) {
        CareRecord old = requireRecord(id);
        OrderAccess access = requireWritableCareAccess(userId, admin, old.getOrder_id_wsh());
        CareRecord record = buildCareRecord(access,
                request.getType_wsh() == null ? old.getType_wsh() : request.getType_wsh(),
                request.getContent_wsh() == null ? old.getContent_wsh() : request.getContent_wsh(),
                request.getImages_wsh() == null ? old.getImages_wsh() : request.getImages_wsh(),
                request.getRecord_time_wsh() == null ? old.getRecord_time_wsh() : request.getRecord_time_wsh());
        record.setId_wsh(id);
        record.setCreated_at_wsh(old.getCreated_at_wsh());
        careRecordMapper.updateById(record);
        return record;
    }

    @Transactional
    @Override
    public void deleteRecord(Long userId, boolean admin, Long id) {
        requireWritableCareAccess(userId, admin, requireRecord(id).getOrder_id_wsh());
        careRecordMapper.deleteById(id);
    }

    // 所有写入入口都从订单获取宠物、照护师与可记录日期。
    private CareRecord buildCareRecord(OrderAccess access, String type, String content,
                                       String images, LocalDateTime recordTime) {
        if (isBlank(content) || !hasPhotos(images)) {
            throw new BusinessException(400, "请填写照护说明并上传至少一张照片");
        }
        LocalDateTime happenedAt = recordTime != null ? recordTime : LocalDateTime.now();
        assertRecordDateWithinService(access, happenedAt.toLocalDate());

        CareRecord record = new CareRecord();
        record.setOrder_id_wsh(access.order().getId_wsh());
        record.setPet_id_wsh(access.order().getPet_id_wsh());
        record.setKeeper_id_wsh(access.order().getKeeper_id_wsh());
        record.setType_wsh(defaultText(type, "note"));
        record.setContent_wsh(content);
        record.setImages_wsh(images);
        record.setRecord_time_wsh(happenedAt);
        return record;
    }

    /**
     * 【组装聊天消息实体】校验收发双方并构造 ChatMessage
     *
     * 业务作用：对发送者、接收者、消息内容做完整性校验，然后组装待落库的 ChatMessage。
     * 业务规则：发送者不能为空；接收者不能为空；不能发给自己；内容与附件URL不能同时为空。
     * 异常情况：上述任一校验失败均抛 BusinessException(400)。
     * 注意事项：type 的兜底值是英文常量 text/image，前端展示时需按该枚举值映射。
     */
    private ChatMessage buildMessage(Long fromUserId, Long toUserId, Long orderId,
                                     String content, String type, String fileUrl) {
        if (fromUserId == null) {
            throw new BusinessException(400, "发送方不能为空");
        }
        if (toUserId == null) {
            throw new BusinessException(400, "接收方不能为空");
        }
        if (fromUserId.equals(toUserId)) {
            throw new BusinessException(400, "不能给自己发送消息");
        }
        if (isBlank(content) && isBlank(fileUrl)) {
            throw new BusinessException(400, "消息内容或附件不能为空");
        }
        ChatMessage message = new ChatMessage();
        message.setFrom_user_id_wsh(fromUserId);
        message.setTo_user_id_wsh(toUserId);
        message.setOrder_id_wsh(orderId);
        message.setContent_wsh(content);
        message.setType_wsh(defaultText(type, fileUrl == null ? "text" : "image"));
        message.setFile_url_wsh(fileUrl);
        return message;
    }

    /**
     * 【上传图片并登记文件记录】把 MultipartFile 存入 MinIO 并写 file_record
     *
     * 业务作用：逐个校验文件为图片类型，上传到 MinIO 指定目录，登记 file_record 表并返回可访问 URL 列表。
     * 业务规则：files 为空直接返回空列表；单个文件为 null 或空文件跳过；Content-Type 必须以 image/ 开头。
     * 异常情况：非图片类型抛 BusinessException(400)；MinIO 上传或数据库写入异常向上抛出，由调用方事务回滚。
     * 注意事项：Content-Type 由客户端提供，仅做前缀判断，未校验真实文件内容；空文件被静默跳过，调用方需自行判断返回列表是否为空。
     */
    private List<String> uploadFiles(Long userId, Long orderId, String directory, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<String> urls = new ArrayList<>();
        String objectDirectory = directory + "/" + orderId;
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String contentType = file.getContentType();
            // 只接受 image 前缀的图片文件
            if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
                throw new BusinessException(400, "上传的文件必须是图片");
            }
            String objectName = minIoService.uploadFile(file, objectDirectory);
            FileRecord record = new FileRecord();
            record.setOriginal_name_wsh(file.getOriginalFilename());
            record.setObject_name_wsh(objectName);
            record.setSize_wsh(file.getSize());
            record.setContent_type_wsh(file.getContentType());
            record.setUser_id_wsh(userId);
            fileRecordService.create(record);
            urls.add(minIoService.getFileUrl(objectName));
        }
        return urls;
    }

    /**
     * 【校验护理记录写权限】在可读权限基础上要求照看者/商家/管理员且在岗
     *
     * 业务作用：复用 requireAccess 的可读校验，再限制只有照看者、商家或管理员可写护理记录，非管理员还要求该订单照看者当前在岗。
     * 业务规则：宠物主虽可读但不可写；管理员跳过在岗校验；非管理员必须通过订单对应照看者的在岗检查。
     * 异常情况：无订单访问权限抛 403；无写权限抛 BusinessException(403)；订单不存在抛 404；照看者不在岗时由 requireKeeperOnDuty 抛业务异常。
     * 注意事项：在岗校验用的是订单上的 keeper_id_wsh，若订单未指派照看者，需依赖 requireKeeperOnDuty 对 null 的处理逻辑。
     */
    private OrderAccess requireWritableCareAccess(Long userId, boolean admin, Long orderId) {
        OrderAccess access = requireAccess(userId, admin, orderId, true);
        String status = access.order().getStatus_wsh();
        if (!OrderStatus.RECEIVED.equals(status) && !OrderStatus.IN_PROGRESS.equals(status)) {
            throw new BusinessException(400, "仅已接单或服务中的订单可维护照护动态");
        }
        if (!access.admin() && !access.keeperUser() && !access.merchantUser()) {
            throw new BusinessException(403, "仅看护者、商家或管理员可以上传照护记录");
        }
        // 非管理员还要求订单照看者当前在岗
        if (!access.admin()) {
            keeperAttendanceService.requireKeeperOnDuty(
                    access.order().getKeeper_id_wsh(),
                    access.order().getMerchant_id_wsh());
        }
        return access;
    }

    /**
     * 【加载订单并校验读权限】构造 OrderAccess 权限上下文
     *
     * 业务作用：按订单ID加载订单、关联照看者与商家，计算当前用户是宠物主/照看者/商家/管理员，无任何角色时拒绝访问。
     * 业务规则：orderId 不能为空；订单必须存在；owner 比对 owner_id_wsh，keeperUser/merchantUser 比对对应实体的 user_id_wsh；admin 恒可读。
     * 异常情况：orderId 为空抛 BusinessException(400)；订单不存在抛 BusinessException(404)；无任何角色抛 BusinessException(403)。
     * 注意事项：每次调用都重新查库，批量接口（如 getOverview 内再调 listTimeline）会重复查询同一订单。
     */
    private OrderAccess requireAccess(Long userId, boolean admin, Long orderId) {
        return requireAccess(userId, admin, orderId, false);
    }

    private OrderAccess requireAccess(Long userId, boolean admin, Long orderId, boolean forUpdate) {
        return loadAccess(userId, admin, orderId, forUpdate).requireReadable();
    }

    private OrderAccess loadAccess(Long userId, boolean admin, Long orderId, boolean forUpdate) {
        if (orderId == null) {
            throw new BusinessException(400, "订单ID不能为空");
        }
        PetOrder order = forUpdate ? orderMapper.selectByIdForUpdate(orderId) : orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        Keeper keeper = order.getKeeper_id_wsh() == null ? null : keeperMapper.selectById(order.getKeeper_id_wsh());
        Merchant merchant = order.getMerchant_id_wsh() == null ? null : merchantMapper.selectById(order.getMerchant_id_wsh());
        boolean owner = order.getOwner_id_wsh() != null && order.getOwner_id_wsh().equals(userId);
        boolean keeperUser = keeper != null && keeper.getUser_id_wsh() != null && keeper.getUser_id_wsh().equals(userId);
        boolean merchantUser = merchant != null && merchant.getUser_id_wsh() != null && merchant.getUser_id_wsh().equals(userId);
        return new OrderAccess(order, keeper, merchant, admin, owner, keeperUser, merchantUser);
    }

    private record Conversation(Long actor, Long other) {}

    private Conversation resolveConversation(Long userId, boolean admin, Long orderId, Long otherId) {
        OrderAccess access = loadAccess(userId, admin, orderId, false);
        // 客服只能与本单主人对话，不授予订单详情或履约权限。
        if (otherId != null && (access.owner() || otherId.equals(access.order().getOwner_id_wsh()))) {
            Long agentId = access.owner() ? otherId : userId;
            if (agentId != null && !access.isParticipantUser(agentId)
                    && support.getApprovedCsUserIds(access.order().getMerchant_id_wsh()).contains(agentId)) {
                return new Conversation(userId, otherId);
            }
        }
        Long actor = resolveChatActorUserId(access.requireReadable(), userId);
        return new Conversation(actor, resolveOtherUserId(access, actor, otherId));
    }

    /**
     * 【解析聊天发送者】确定本次消息实际以谁的身份发出
     *
     * 业务作用：普通用户直接返回自身ID；管理员若本身是订单参与方则用自身ID，否则代理为订单宠物主身份发言。
     * 业务规则：非管理员原样返回 currentUserId；管理员优先用自身ID（需为参与方），否则退化为订单 owner_id_wsh。
     * 异常情况：管理员且订单无 owner_id_wsh 时抛 BusinessException(400)。
     * 注意事项：管理员代发消息在 chat_message 中记录的 from_user_id_wsh 是宠物主，前端需据此区分真实操作者。
     */
    private Long resolveChatActorUserId(OrderAccess access, Long currentUserId) {
        if (!access.admin()) {
            return currentUserId;
        }
        Long ownerId = access.order().getOwner_id_wsh();
        // 管理员本人是参与方时按本人身份发言
        if (currentUserId != null && access.isParticipantUser(currentUserId)) {
            return currentUserId;
        }
        if (ownerId != null) {
            return ownerId;
        }
        throw new BusinessException(400, "无法确定订单聊天的发送方");
    }

    /**
     * 【解析聊天接收方】确定消息或会话的对方用户
     *
     * 业务作用：显式传入对方ID时校验其为订单参与方；未传时按当前用户角色推断默认对话对象。
     * 业务规则：显式ID必须是订单参与方且不能等于自己；宠物主默认对向照看者，无照看者则对向商家；照看者/商家/管理员默认对向宠物主。
     * 异常情况：对方非参与方抛 BusinessException(403)；对方等于自己抛 BusinessException(400)；无法推断接收方抛 BusinessException(400)。
     * 注意事项：宠物主优先对向照看者而非商家，订单同时有照看者与商家时商家不在默认会话链路上。
     */
    private Long resolveOtherUserId(OrderAccess access, Long currentUserId, Long requestedUserId) {
        if (requestedUserId != null) {
            if (!access.isParticipantUser(requestedUserId)) {
                throw new BusinessException(403, "接收方不是该订单的参与方");
            }
            if (currentUserId != null && currentUserId.equals(requestedUserId)) {
                throw new BusinessException(400, "不能给自己发送消息");
            }
            return requestedUserId;
        }
        // 宠物主优先找照看者，其次商家
        if (access.owner()) {
            if (access.keeperUserId() != null) {
                return access.keeperUserId();
            }
            if (access.merchantUserId() != null) {
                return access.merchantUserId();
            }
        }
        // 其余角色统一回复宠物主
        if (access.keeperUser() || access.merchantUser() || access.admin()) {
            return access.order().getOwner_id_wsh();
        }
        if (currentUserId != null && !currentUserId.equals(access.order().getOwner_id_wsh())) {
            return access.order().getOwner_id_wsh();
        }
        throw new BusinessException(400, "无法确定订单聊天的接收方");
    }

    /**
     * 【照护动态通知宠物主（MQ）】
     *
     * 业务作用：照护动态写入事务提交后，投递 MQ 消息，由消费者异步创建站内通知并推送 SSE。
     * 业务规则：仅在事务提交后发送，避免通知先于记录落库或事务回滚后误发。
     */
    private void notifyOwnerViaMq(CareRecord record) {
        Long recordId = record.getId_wsh();
        if (recordId == null) {
            return;
        }
        AfterCommit.run(() -> messageSender.sendCareRecordNotification(recordId));
    }

    /**
     * 【创建站内通知】按统一模板写入一条订单履行通知
     *
     * 业务作用：构造 Notification 并交给 notificationService 落库，通知类型固定为 order_fulfillment。
     * 业务规则：userId 为空时直接返回，不创建通知。
     * 异常情况：无显式抛出，通知写入异常向上传播。
     * 注意事项：本方法未捕获异常，通知失败会导致外层业务（如发送消息）整体回滚；TicketServiceImpl 中的同类方法则是 catch 后仅记日志，两处策略不一致。
     */
    private void notifyUser(Long userId, Long senderId, String title, String content, Long orderId) {
        if (userId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser_id_wsh(userId);
        notification.setSender_id_wsh(senderId);
        notification.setTitle_wsh(title);
        notification.setContent_wsh(content);
        notification.setType_wsh("order_fulfillment");
        notification.setRelated_id_wsh(orderId);
        notificationService.create(notification);
    }


    /**
     * 【解析时间字符串】兼容 ISO 与空格分隔两种格式
     *
     * 业务作用：把前端传入的时间字符串解析为 LocalDateTime。
     * 业务规则：含 T 时按 ISO-8601 解析，否则按 yyyy-MM-dd HH:mm:ss 解析。
     * 异常情况：格式不匹配时抛 BusinessException(400)，文案提示期望格式。
     * 注意事项：不支持仅日期（yyyy-MM-dd）格式。
     */
    private LocalDateTime parseDateTime(String value) {
        if (isBlank(value)) {
            return null;
        }
        String text = value.trim();
        try {
            return text.contains("T")
                    ? LocalDateTime.parse(text)
                    : LocalDateTime.parse(text, DATETIME_WITH_SPACE);
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "记录时间格式不正确，应为年-月-日 时:分:秒（如 2026-01-01 12:00:00）");
        }
    }

    /**
     * 【空值兜底】为空时返回默认文案，否则返回去空格后的值
     *
     * 业务作用：统一处理可选字符串字段的缺省值。
     * 业务规则：null 或全空白视为空。
     * 注意事项：返回值会去掉首尾空格，原值中的空白不会被保留。
     */
    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    /**
     * 【空串判断】判断字符串是否为 null 或全空白
     *
     * 业务作用：本类内部统一的空值判断工具。
     * 业务规则：null 或 trim 后为空即视为空。
     * 注意事项：未使用 Spring 的 StringUtils，行为与 StringUtils.isBlank 等价。
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 【权限上下文】记录订单、照看者、商家及各角色判定结果
     *
     * 业务作用：作为内部值对象在权限校验后向业务方法传递订单与角色信息，并提供角色判定辅助方法。
     * 业务规则：requireReadable 校验四者任一；isParticipantUser 比对订单 owner、照看者 user_id、商家 user_id。
     * 注意事项：record 内部方法（canRead 等）无访问修饰符，仅本类可见；keeper/merchant 可能为 null，读取其 user_id 前已做判空。
     */
    private record OrderAccess(PetOrder order, Keeper keeper, Merchant merchant,
                               boolean admin, boolean owner, boolean keeperUser, boolean merchantUser) {
        OrderAccess requireReadable() {
            if (!admin && !owner && !keeperUser && !merchantUser) {
                throw new BusinessException(403, "无权访问该订单");
            }
            return this;
        }

        Long keeperUserId() {
            return keeper != null ? keeper.getUser_id_wsh() : null;
        }

        Long merchantUserId() {
            return merchant != null ? merchant.getUser_id_wsh() : null;
        }

        boolean isParticipantUser(Long userId) {
            if (userId == null) {
                return false;
            }
            if (order.getOwner_id_wsh() != null && order.getOwner_id_wsh().equals(userId)) {
                return true;
            }
            if (keeperUserId() != null && keeperUserId().equals(userId)) {
                return true;
            }
            return merchantUserId() != null && merchantUserId().equals(userId);
        }

        String roleName() {
            if (admin) return "admin";
            if (owner) return "owner";
            if (keeperUser) return "keeper";
            if (merchantUser) return "merchant";
            return "unknown";
        }
    }
}
