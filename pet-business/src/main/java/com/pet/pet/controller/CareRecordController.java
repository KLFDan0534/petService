package com.pet.pet.controller;

import com.pet.common.BusinessException;
import com.pet.common.Result;
import com.pet.fulfillment.service.OrderFulfillmentService;
import com.pet.pet.dto.CareRecordCreateRequestDTO;
import com.pet.pet.dto.CareRecordDTO;
import com.pet.pet.dto.CareRecordRequestDTO;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/care-records")
@Tag(name = "【用户端】护理记录管理", description = "宠物护理记录管理（看护者/商家/管理员使用）")
@RequiredArgsConstructor
public class CareRecordController {

    private final OrderFulfillmentService fulfillment;

    @GetMapping("/order/{orderId}")
    @Operation(summary = "根据订单获取护理记录", description = "根据订单ID获取护理记录列表")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "资源不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("isAuthenticated()")
    public Result<List<CareRecordDTO>> listByOrder(@PathVariable @Parameter(description = "订单ID") Long orderId,
                                                   @AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(fulfillment.listTimeline(token.getUserId(), JwtAuthenticationToken.isAdmin(token), orderId)
                .stream().map(CareRecordDTO::from).toList());
    }

    /**
     * 业务作用：按 ID 获取单条护理记录。
     * 业务规则：需登录；可读权限由服务层校验。
     * 异常情况：记录不存在抛 404；无权限抛 403。
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取护理记录详情", description = "根据ID获取护理记录详情")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "资源不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("isAuthenticated()")
    public Result<CareRecordDTO> getById(@PathVariable @Parameter(description = "护理记录ID") Long id,
                                         @AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(CareRecordDTO.from(fulfillment.getRecord(token.getUserId(), JwtAuthenticationToken.isAdmin(token), id)));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传护理记录图片并创建", description = "上传护理记录图片并创建护理记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("hasAnyRole('KEEPER','MERCHANT','ADMIN')")
    public Result<CareRecordDTO> upload(@AuthenticationPrincipal JwtAuthenticationToken token,
                                        @RequestParam(value = "order_id_wsh", required = false) Long orderIdWsh,
                                        @RequestParam(value = "orderId", required = false) Long orderId,
                                        @RequestParam(value = "type_wsh", required = false) String typeWsh,
                                        @RequestParam(value = "type", required = false) String type,
                                        @RequestParam(value = "content_wsh", required = false) String contentWsh,
                                        @RequestParam(value = "content", required = false) String content,
                                        @RequestParam(value = "record_time_wsh", required = false) String recordTimeWsh,
                                        @RequestParam(value = "recordTime", required = false) String recordTime,
                                        @RequestParam(value = "files", required = false) MultipartFile[] files,
                                        @RequestParam(value = "file", required = false) MultipartFile file) {
        Long resolvedOrderId = orderIdWsh != null ? orderIdWsh : orderId;
        // 订单号为空无法归档图片，直接拒绝
        if (resolvedOrderId == null) {
            throw new BusinessException(400, "order id cannot be empty");
        }

        return Result.success(CareRecordDTO.from(fulfillment.createTimelineRecordWithFiles(
                token.getUserId(), JwtAuthenticationToken.isAdmin(token), resolvedOrderId,
                defaultText(firstNonBlank(typeWsh, type), "photo"), firstNonBlank(contentWsh, content),
                firstNonBlank(recordTimeWsh, recordTime), mergeFiles(files, file))));
    }

    /**
     * 业务作用：以 JSON 方式创建一条护理记录。
     * 业务规则：需 KEEPER/MERCHANT/ADMIN 角色；管理员标记由 isAdmin() 决定。
     * 异常情况：参数校验失败返回 400；无权限返回 403。
     */
    @PostMapping
    @Operation(summary = "创建护理记录", description = "创建新的护理记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("hasAnyRole('KEEPER','MERCHANT','ADMIN')")
    public Result<CareRecordDTO> create(@AuthenticationPrincipal JwtAuthenticationToken token,
                                        @Valid @RequestBody CareRecordCreateRequestDTO request) {
        return Result.success(CareRecordDTO.from(fulfillment.createTimelineRecord(
                token.getUserId(), JwtAuthenticationToken.isAdmin(token), request.getOrder_id_wsh(), request)));
    }

    /**
     * 业务作用：修改已有护理记录的内容。
     * 业务规则：需 KEEPER/MERCHANT/ADMIN 角色；可写权限由服务层校验。
     * 异常情况：记录不存在抛 404；无权限抛 403；参数非法抛 400。
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新护理记录", description = "更新护理记录信息")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "资源不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("hasAnyRole('KEEPER','MERCHANT','ADMIN')")
    public Result<CareRecordDTO> update(@PathVariable @Parameter(description = "护理记录ID") Long id,
                                        @AuthenticationPrincipal JwtAuthenticationToken token,
                                        @Valid @RequestBody CareRecordRequestDTO request) {
        return Result.success(CareRecordDTO.from(fulfillment.updateRecord(
                token.getUserId(), JwtAuthenticationToken.isAdmin(token), id, request)));
    }

    /**
     * 业务作用：删除指定护理记录。
     * 业务规则：需 KEEPER/MERCHANT/ADMIN 角色；可写权限由服务层校验。
     * 异常情况：记录不存在抛 404；无权限抛 403。
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除护理记录", description = "删除护理记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "操作成功"),
            @ApiResponse(responseCode = "401", description = "未登录"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "资源不存在"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误")
    })
    @PreAuthorize("hasAnyRole('KEEPER','MERCHANT','ADMIN')")
    public Result<Void> delete(@PathVariable @Parameter(description = "护理记录ID") Long id,
                               @AuthenticationPrincipal JwtAuthenticationToken token) {
        fulfillment.deleteRecord(token.getUserId(), JwtAuthenticationToken.isAdmin(token), id);
        return Result.success();
    }

    /**
     * 业务作用：把 files 数组参数与单个 file 参数合并成一个非空文件列表。
     * 业务规则：null 或空文件会被过滤掉。
     * 注意事项：兼容 files 与 file 两种字段名，是为了兼容不同前端的上传写法。
     */
    private List<MultipartFile> mergeFiles(MultipartFile[] files, MultipartFile file) {
        List<MultipartFile> merged = new ArrayList<>();
        if (files != null) {
            Arrays.stream(files)
                    .filter(item -> item != null && !item.isEmpty())
                    .forEach(merged::add);
        }
        if (file != null && !file.isEmpty()) {
            merged.add(file);
        }
        return merged;
    }

    /**
     * 业务作用：在带 _wsh 后缀与不带后缀的两个参数中取有效值，兼容新旧字段命名。
     * 数据处理：first 非空白则返回 first，否则返回 second（second 空白时返回 null）。
     * 注意事项：不做 trim，返回原值。
     */
    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null && !second.isBlank() ? second : null;
    }

    /**
     * 业务作用：值为空时返回默认值。
     * 数据处理：null 或空白返回 fallback，否则返回原值。
     */
    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

}
