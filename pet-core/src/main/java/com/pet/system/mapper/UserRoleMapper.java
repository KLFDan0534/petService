package com.pet.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.system.entity.UserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {
    /**
     * 业务作用：统计用户是否已经拥有指定角色的有效（未逻辑删除）关联
     * 调用场景：授予角色前判读不能重复授予
     * 业务规则：仅统计deleted_wsh=0的有效记录；返回值>0表示用户已经拥有该角色
     */
    @Select("SELECT COUNT(*) FROM user_role_wsh WHERE user_id_wsh = #{userId} AND role_id_wsh = #{roleId} AND deleted_wsh = 0")
    Long countActiveUserRole(Long userId, Long roleId);

    /**
     * 业务作用：将逻辑删除的用户-角色关联记录恢复为有效状态
     * 业务规则：不限制deleted_wsh状态（可恢复已删除的记录）；返回值为0表示没有旧记录可恢复，调用方需insert新记录
     */
    @Update("UPDATE user_role_wsh SET deleted_wsh = 0 WHERE user_id_wsh = #{userId} AND role_id_wsh = #{roleId}")
    int restoreUserRole(Long userId, Long roleId);

    /**
     * 业务作用：批量逻辑删除用户的所有角色关联（可排除一个角色不删）
     * 数据处理：
     * userId + excludedRoleId(可为null简化排除逻辑) → UPDATE SET deleted_wsh=1 → WHERE userId + deleted=0 + (excludedRoleId为null则全部删除 / 否则排除该roleId)
     * 业务规则：excludedRoleId为null时删除用户所有有效角色关联；排除的角色不会被标记删除
     * 注意事项：使用逻辑删除而非物理删除，可通过restoreUserRole恢复
     */
    @Update("UPDATE user_role_wsh SET deleted_wsh = 1 " +
            "WHERE user_id_wsh = #{userId} AND deleted_wsh = 0 " +
            "AND (#{excludedRoleId} IS NULL OR role_id_wsh <> #{excludedRoleId})")
    int deleteUserRolesExcept(@Param("userId") Long userId, @Param("excludedRoleId") Long excludedRoleId);
}
