package com.pet.boarding.controller;

import com.pet.boarding.dto.AddressCreateRequestDTO;
import com.pet.boarding.dto.AddressDTO;
import com.pet.boarding.dto.AddressUpdateRequestDTO;
import com.pet.boarding.service.AddressService;
import com.pet.common.Result;
import com.pet.security.JwtAuthenticationToken;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@ApiResponses({
    @ApiResponse(responseCode = "200", description = "操作成功"),
    @ApiResponse(responseCode = "400", description = "请求参数错误"),
    @ApiResponse(responseCode = "403", description = "权限不足"),
    @ApiResponse(responseCode = "500", description = "服务器内部错误")
})
@RequestMapping("/api/addresses")
@Tag(name = "【用户端】联系方式", description = "管理本人预约联系人和联系电话")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    @Operation(summary = "列出本人的联系人，默认联系人排在首位")
    public Result<List<AddressDTO>> list(@AuthenticationPrincipal JwtAuthenticationToken token) {
        return Result.success(addressService.listByUser(token.getUserId()).stream().map(addressService::toDTO).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取联系人详情")
    public Result<AddressDTO> get(@AuthenticationPrincipal JwtAuthenticationToken token,
                                  @Parameter(description = "联系人ID") @PathVariable Long id) {
        return Result.success(addressService.toDTO(addressService.getById(token.getUserId(), id)));
    }

    @PostMapping
    @Operation(summary = "新增联系人，首位联系人自动设为默认")
    public Result<AddressDTO> create(@AuthenticationPrincipal JwtAuthenticationToken token,
                                     @Valid @RequestBody AddressCreateRequestDTO dto) {
        return Result.success(addressService.toDTO(addressService.create(token.getUserId(), dto)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑联系人和联系电话")
    public Result<AddressDTO> update(@AuthenticationPrincipal JwtAuthenticationToken token,
                                     @Parameter(description = "联系人ID") @PathVariable Long id,
                                     @Valid @RequestBody AddressUpdateRequestDTO dto) {
        return Result.success(addressService.toDTO(addressService.update(token.getUserId(), id, dto)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除联系人，删除默认项后由剩余列表首位接替")
    public Result<Void> delete(@AuthenticationPrincipal JwtAuthenticationToken token,
                               @Parameter(description = "联系人ID") @PathVariable Long id) {
        addressService.delete(token.getUserId(), id);
        return Result.success();
    }

    @PostMapping("/{id}/default")
    @Operation(summary = "设置默认联系人")
    public Result<Void> setDefault(@AuthenticationPrincipal JwtAuthenticationToken token,
                                   @Parameter(description = "联系人ID") @PathVariable Long id) {
        addressService.setDefault(token.getUserId(), id);
        return Result.success();
    }
}
