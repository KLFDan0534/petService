package com.pet.customer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.customer.entity.MerchantCustomerService;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Set;

/**
 * 商家客服申请数据访问接口，提供 MerchantCustomerService 实体的基础 CRUD 操作。
 * 映射表 merchant_customer_service_wsh。
 */
@Mapper
public interface MerchantCustomerServiceMapper extends BaseMapper<MerchantCustomerService> {

    // 权限检查、客服分配和消息推送使用同一范围，排除历史自聘记录及已撤销的角色。
    String ACTIVE_STAFF = """
            FROM merchant_customer_service_wsh mcs
            JOIN merchant_wsh mw ON mw.id_wsh = mcs.merchant_id_wsh AND mw.deleted_wsh = 0
            JOIN user_role_wsh ur ON ur.user_id_wsh = mcs.user_id_wsh AND ur.deleted_wsh = 0
            JOIN role_wsh r ON r.id_wsh = ur.role_id_wsh AND r.deleted_wsh = 0
            WHERE mcs.status_wsh = 'approved' AND mcs.deleted_wsh = 0
              AND r.code_wsh = 'CUSTOMER_SERVICE' AND mcs.user_id_wsh <> mw.user_id_wsh
            """;

    @Select("SELECT DISTINCT mcs.merchant_id_wsh " + ACTIVE_STAFF + " AND mcs.user_id_wsh = #{userId}")
    Set<Long> selectApprovedMerchantIds(@Param("userId") Long userId);

    @Select("SELECT DISTINCT mcs.user_id_wsh " + ACTIVE_STAFF + " AND mcs.merchant_id_wsh = #{merchantId}")
    Set<Long> selectApprovedCsUserIds(@Param("merchantId") Long merchantId);
}
