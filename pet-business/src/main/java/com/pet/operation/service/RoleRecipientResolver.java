package com.pet.operation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.common.StatusCode;
import com.pet.system.entity.Role;
import com.pet.system.entity.User;
import com.pet.system.entity.UserRole;
import com.pet.system.mapper.RoleMapper;
import com.pet.system.mapper.UserMapper;
import com.pet.system.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 按角色编码查询站内通知接收人。
 * <p>
 * 用于「通知全部管理员 / 客服」这类需要按角色广播的场景：只返回未逻辑删除且未禁用的账号。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleRecipientResolver {

    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final UserMapper userMapper;

    /**
     * 查询拥有指定角色编码的有效用户 ID。
     *
     * @param roleCode 角色编码，如 ADMIN、CUSTOMER_SERVICE
     * @return 去重后的用户 ID 列表；角色不存在或没有用户时返回空列表
     */
    public List<Long> findActiveUserIdsByRole(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>()
                .eq(Role::getCode_wsh, roleCode)
                .last("LIMIT 1"));
        if (role == null) {
            return List.of();
        }
        List<Long> userIds = userRoleMapper.selectList(new LambdaQueryWrapper<UserRole>()
                        .eq(UserRole::getRole_id_wsh, role.getId_wsh()))
                .stream()
                .map(UserRole::getUser_id_wsh)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return List.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .filter(user -> user.getStatus_wsh() == null
                        || !Objects.equals(user.getStatus_wsh(), StatusCode.USER_BANNED.getValue()))
                .map(User::getId_wsh)
                .filter(Objects::nonNull)
                .toList();
    }
}
