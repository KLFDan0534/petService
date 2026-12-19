package com.pet.operation.controller;

import com.pet.common.BusinessException;
import com.pet.common.PageResult;
import com.pet.common.Result;
import com.pet.operation.dto.FavoriteCardDTO;
import com.pet.operation.dto.FavoriteDTO;
import com.pet.operation.dto.FavoriteTargetTypeDTO;
import com.pet.operation.dto.FavoriteToggleRequestDTO;
import com.pet.operation.entity.Favorite;
import com.pet.operation.service.FavoriteService;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
@Tag(name = "【用户端】收藏管理", description = "用户收藏管理（收藏/取消收藏/查询）")
@Slf4j
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    /**
     * 业务作用：返回当前用户的收藏记录，可按目标类型筛选。
     * 业务规则：需登录；targetType 为空表示不筛选。
     * 异常情况：目标类型不受支持时由服务层抛 400。
     * 注意事项：同时兼容新旧两套参数名，属于历史兼容逻辑。
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取收藏列表", description = "获取当前用户的收藏记录")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "401", description = "未登录"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<FavoriteDTO>> list(@AuthenticationPrincipal JwtAuthenticationToken token,
                                          @RequestParam(value = "target_type_wsh", required = false) String target_type_wsh,
                                          @RequestParam(value = "targetType", required = false) String legacyTargetType) {
        log.info("调用 list()");
        String targetType = firstNonBlank(target_type_wsh, legacyTargetType);
        List<Favorite> list = favoriteService.listByUser(token.getUserId(), targetType);
        return Result.success(list.stream().map(this::toDTO).collect(Collectors.toList()));
    }

    /**
     * 业务作用：分页返回收藏卡片，卡片含目标摘要信息。
     * 业务规则：需登录；page 默认 1、size 默认 10，实际边界由服务层收敛。
     * 异常情况：目标类型不受支持时由服务层抛 400。
     * 注意事项：与 list 接口的区别在于返回卡片摘要而非原始收藏记录。
     */
    @GetMapping("/page")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "分页获取收藏列表", description = "获取分页的收藏卡片列表")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "401", description = "未登录"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<PageResult<FavoriteCardDTO>> page(@AuthenticationPrincipal JwtAuthenticationToken token,
                                                    @RequestParam(value = "target_type_wsh", required = false) String target_type_wsh,
                                                    @RequestParam(value = "targetType", required = false) String legacyTargetType,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        log.info("调用 page()");
        String targetType = firstNonBlank(target_type_wsh, legacyTargetType);
        return Result.success(favoriteService.pageByUser(token.getUserId(), targetType, page, size));
    }

    /**
     * 业务作用：返回系统支持的收藏目标类型及其展示名称。
     * 业务规则：需登录。
     * 注意事项：类型来源是 FavoriteTargetType 常量，新增收藏对象时需同步维护。
     */
    @GetMapping("/types")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "获取收藏类型列表", description = "返回支持的收藏目标类型")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "401", description = "未登录"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<List<FavoriteTargetTypeDTO>> types() {
        log.info("调用 types()");
        return Result.success(favoriteService.listTargetTypes());
    }

    /**
     * 业务作用：已收藏则取消收藏，未收藏则新增收藏。
     * 业务规则：需登录；请求体经 @Valid 校验；类型必须受支持。
     * 异常情况：类型不受支持抛 400；参数校验失败返回 400。
     * 注意事项：服务层对软删除记录做了恢复处理以规避唯一索引冲突，前端无需感知。
     */
    @PostMapping("/toggle")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "切换收藏状态", description = "切换目标的收藏状态")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "401", description = "未登录"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Void> toggle(@AuthenticationPrincipal JwtAuthenticationToken token,
                               @Valid @RequestBody FavoriteToggleRequestDTO body) {
        log.info("调用 toggle()");
        favoriteService.toggle(token.getUserId(), body.getTarget_id_wsh(), body.getTarget_type_wsh());
        return Result.success();
    }

    /**
     * 业务作用：判断当前用户是否收藏了指定目标。
     * 业务规则：需登录；目标 ID 必填，缺失直接抛 400。
     * 异常情况：targetId 为空抛 BusinessException(400, "target_id_wsh is required")；类型不受支持由服务层抛 400。
     * 注意事项：目标类型允许为空，此时服务层会做归一化处理。
     */
    @GetMapping("/check")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "检查收藏状态", description = "检查当前用户是否已收藏目标")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "操作成功"),
        @ApiResponse(responseCode = "400", description = "请求参数错误"),
        @ApiResponse(responseCode = "401", description = "未登录"),
        @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    public Result<Boolean> check(@AuthenticationPrincipal JwtAuthenticationToken token,
                                 @RequestParam(value = "target_id_wsh", required = false) Long target_id_wsh,
                                 @RequestParam(value = "targetId", required = false) Long legacyTargetId,
                                 @RequestParam(value = "target_type_wsh", required = false) String target_type_wsh,
                                 @RequestParam(value = "targetType", required = false) String legacyTargetType) {
        log.info("调用 check()");
        Long targetId = target_id_wsh != null ? target_id_wsh : legacyTargetId;
        String targetType = firstNonBlank(target_type_wsh, legacyTargetType);
        if (targetId == null) {
            throw new BusinessException(400, "target_id_wsh is required");
        }
        return Result.success(favoriteService.isFavorited(token.getUserId(), targetId, targetType));
    }

    /**
     * 业务作用：优先返回 primary，为空时返回 fallback。
     * 数据处理：primary 非 null 且非空白即返回 primary，否则返回 fallback。
     * 业务规则：空白字符串视为未提供。
     * 注意事项：两个参数都为空时返回 null，由调用方或服务层决定默认行为。
     */
    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback;
    }

    /**
     * 业务作用：把 Favorite 实体字段拷贝到 FavoriteDTO。
     * 异常情况：entity 为 null 时抛 NullPointerException。
     * 注意事项：未使用 BeanUtils，字段需手工同步。
     */
    private FavoriteDTO toDTO(Favorite entity) {
        FavoriteDTO dto = new FavoriteDTO();
        dto.setId_wsh(entity.getId_wsh());
        dto.setUser_id_wsh(entity.getUser_id_wsh());
        dto.setTarget_id_wsh(entity.getTarget_id_wsh());
        dto.setTarget_type_wsh(entity.getTarget_type_wsh());
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }
}
