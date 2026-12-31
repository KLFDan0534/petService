package com.pet.operation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.pet.common.PageRequestDTO;
import com.pet.common.PageResult;
import com.pet.common.Result;
import com.pet.operation.dto.NotificationDTO;
import com.pet.operation.dto.UnreadCountResponseDTO;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.security.JwtAuthenticationToken;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "403", description = "无权限访问"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
})
@RequestMapping("/api/notifications")
@Tag(name = "【用户端】通知管理", description = "用户通知管理")
@Slf4j
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserMapper userMapper;

    /**
     * 获取当前用户的通知列表
     * @param token 当前用户认证信息
     * @return 通知列表
* @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取我的通知列表")
    public Result<List<NotificationDTO>> list(@AuthenticationPrincipal JwtAuthenticationToken token) {
        log.info("list() 被调用");
        List<Notification> list = notificationService.listByUser(token.getUserId());
        return Result.success(groupForDisplay(list));
    }

    /**
     * 同来源通知聚合：同一类型 + 同一关联业务 + 同一标题视为同一条会话（如某订单里的多条消息、
     * 某客服会话的多条转人工提醒），只保留最新一条展示，并附带该组总条数 / 未读条数 / 全部ID。
     * 入参列表已按创建时间倒序，所以每组第一次出现的就是最新一条。
     */
    private List<NotificationDTO> groupForDisplay(List<Notification> list) {
        Map<String, NotificationDTO> groups = new java.util.LinkedHashMap<>();
        for (Notification n : list) {
            NotificationDTO dto = toDTO(n);
            boolean unread = n.getIs_read_wsh() == null || n.getIs_read_wsh() == 0;
            dto.setGroup_count_wsh(1);
            dto.setGroup_unread_wsh(unread ? 1 : 0);
            List<Long> ids = new java.util.ArrayList<>();
            ids.add(n.getId_wsh());
            dto.setGroup_ids_wsh(ids);
            if (n.getRelated_id_wsh() == null) {
                groups.put("single:" + n.getId_wsh(), dto);
                continue;
            }
            // 同一会话里同一发送人的多条通知聚成一组；发送人为空的通知仍按会话聚合
            String key = n.getType_wsh() + "|" + n.getRelated_id_wsh() + "|" + n.getTitle_wsh()
                    + "|" + (n.getSender_id_wsh() == null ? "" : n.getSender_id_wsh());
            NotificationDTO existing = groups.get(key);
            if (existing == null) {
                groups.put(key, dto);
            } else {
                existing.setGroup_count_wsh(existing.getGroup_count_wsh() + 1);
                existing.setGroup_unread_wsh(existing.getGroup_unread_wsh() + (unread ? 1 : 0));
                existing.getGroup_ids_wsh().add(n.getId_wsh());
            }
        }
        return new java.util.ArrayList<>(groups.values());
    }

    /**
     * 获取未读通知数量
     * @param token 当前用户认证信息
     * @return 包含未读数量的Map
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取未读通知数量")
    public Result<UnreadCountResponseDTO> unreadCount(@AuthenticationPrincipal JwtAuthenticationToken token) {
        log.info("unreadCount() 被调用");
        // TODO 需要调用SSE而不是轮询了
        long count = notificationService.countUnread(token.getUserId());
        return Result.success(new UnreadCountResponseDTO(count));
    }

    /**
     * 标记通知为已读
     * @param token 当前用户认证信息
     * @param id 通知ID
     * @return 无返回值
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "标记通知已读")
    public Result<Void> markAsRead(@AuthenticationPrincipal JwtAuthenticationToken token,
                                   @Parameter(description = "通知ID") @PathVariable Long id) {
        log.info("markAsRead() 被调用");
        notificationService.markAsRead(id,token.getUserId());
        return Result.success();
    }

    /**
     * 批量标记通知已读（聚合列表点击整组时调用）
     * @param token 当前用户认证信息
     * @param ids 通知ID列表
     * @return 无返回值
     */
    @PostMapping("/read-batch")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "批量标记通知已读")
    public Result<Void> markBatchAsRead(@AuthenticationPrincipal JwtAuthenticationToken token,
                                        @RequestBody List<Long> ids) {
        notificationService.markBatchAsRead(ids, token.getUserId());
        return Result.success();
    }

    /**
     * 标记所有通知为已读
     * @param token 当前用户认证信息
     * @return 无返回值
     * @author: wsh
     * @date: 2026/6/24 11:05
     **/
    @PostMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "标记所有通知已读")
    public Result<Void> markAllAsRead(@AuthenticationPrincipal JwtAuthenticationToken token) {
        log.info("markAllAsRead() 被调用");
        notificationService.markAllAsRead(token.getUserId());
        return Result.success();
    }

    /**
     * 管理员分页查看全部通知列表
     * @param pageParam 分页参数
     * @param type_wsh 通知类型，精确匹配（可选）
     * @param is_read_wsh 是否已读（0-未读 1-已读），精确匹配（可选）
     * @return 分页通知DTO列表，含目标用户昵称/用户名
     * @author: wsh
     * @date: 2026/8/22
     **/
    @GetMapping("/admin-list")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "管理员通知列表", description = "管理员分页查看全部通知，支持按类型、已读状态筛选")
    public Result<PageResult<NotificationDTO>> adminList(PageRequestDTO pageParam,
            @Parameter(description = "通知类型，精确匹配") @RequestParam(required = false) String type_wsh,
            @Parameter(description = "是否已读（0-未读 1-已读）") @RequestParam(required = false) Integer is_read_wsh) {
        log.info("调用 adminList()");
        var page = notificationService.pageAll(pageParam, type_wsh, is_read_wsh);
        List<NotificationDTO> dtoList = page.getRecords().stream().map(this::toDTO).collect(Collectors.toList());
        fillUserName(dtoList);
        return Result.success(new PageResult<>(page, dtoList));
    }

    /**
     * 批量填充目标用户昵称/用户名
     */
    private void fillUserName(List<NotificationDTO> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }
        List<Long> userIds = dtoList.stream()
                .map(NotificationDTO::getUser_id_wsh)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, String> nameMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(
                        User::getId_wsh,
                        u -> (u.getNickname_wsh() != null && !u.getNickname_wsh().isBlank())
                                ? u.getNickname_wsh() : u.getUsername_wsh(),
                        (a, b) -> a));
        for (NotificationDTO dto : dtoList) {
            if (dto.getUser_id_wsh() != null) {
                dto.setUser_name_wsh(nameMap.get(dto.getUser_id_wsh()));
            }
        }
    }

    /**
     * 业务作用：把通知实体转换为对外 DTO。
     * 异常情况：入参为 null 时会空指针，调用方均保证非空。
     * 注意事项：user_name_wsh 不在本方法填充，管理员列表由 fillUserName 单独补齐。
     */
    private NotificationDTO toDTO(Notification entity) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId_wsh(entity.getId_wsh());
        dto.setUser_id_wsh(entity.getUser_id_wsh());
        dto.setSender_id_wsh(entity.getSender_id_wsh());
        dto.setTitle_wsh(entity.getTitle_wsh());
        dto.setContent_wsh(entity.getContent_wsh());
        dto.setType_wsh(entity.getType_wsh());
        dto.setIs_read_wsh(entity.getIs_read_wsh());
        dto.setRelated_id_wsh(entity.getRelated_id_wsh());
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }
}
