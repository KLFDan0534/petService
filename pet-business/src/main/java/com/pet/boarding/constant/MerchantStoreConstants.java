package com.pet.boarding.constant;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 【商户门店营业模式/状态常量定义】
 *
 * 定义位置：pet-business/src/main/java/com/pet/boarding/constant/MerchantStoreConstants.java。
 * 实现形式：final class + public static final int（非 enum）。
 * DB 存储：merchant_wsh.store_mode_wsh / store_status_wsh 均为 TINYINT DEFAULT 0
 * （pet-admin/src/main/resources/db/schema.sql:94-95）；全项目数据库无 CHECK 约束，
 * 非法值可入库，合法性依赖 Java 层常量判断与 Service 前置态逻辑。
 * 合法状态全集：门店模式 0/1/2（自动 / 手动开店 / 手动停业）；门店状态 0/1（关店 / 营业）。
 * 前后端对照：statusMaps.js 的 MerchantStoreMode(0/1/2) 与 MerchantStoreStatus(0/1) 与后端一致。
 */
@Schema(description = "商户门店常量")
public final class MerchantStoreConstants {

    /**
     * 【私有构造方法】禁止实例化常量类
     *
     * 业务作用：把类声明为 final 且构造私有，保证只能通过类名访问 MODE_* 与 STATUS_* 常量。
     * 业务规则：
     * MODE_AUTO=0 表示自动模式，MODE_MANUAL_OPEN=1 手动营业，MODE_MANUAL_CLOSED=2 手动停业；STATUS_CLOSED=0 关店，STATUS_OPEN=1 营业。
     * 注意事项：构造方法为空实现，若被反射实例化不会报错；新增状态码需同步更新引用处的判断逻辑。
     */
    private MerchantStoreConstants() {}

    /**
     * 值：0。业务含义：自动模式（按配置/营业时段自动决定开关店）。
     * 触发角色/前置态/后继态：以业务代码为准（门店营业模式配置，非订单状态流转）。
     */
    public static final int MODE_AUTO = 0;
    /**
     * 值：1。业务含义：手动营业（商家强制开店）。
     * 触发角色/前置态/后继态：以业务代码为准（门店营业模式配置，非订单状态流转）。
     */
    public static final int MODE_MANUAL_OPEN = 1;
    /**
     * 值：2。业务含义：手动停业（商家强制关店）。
     * 触发角色/前置态/后继态：以业务代码为准（门店营业模式配置，非订单状态流转）。
     */
    public static final int MODE_MANUAL_CLOSED = 2;

    /**
     * 值：0。业务含义：关店。审核驳回、商家停业时置入（MerchantServiceImpl.java:181、325、376）；
     * 门店非营业态时不可被判定为可服务。
     * 触发角色：商家 / 系统（审核驳回、停业）；前置状态：STATUS_OPEN；后继状态：STATUS_OPEN。
     */
    public static final int STATUS_CLOSED = 0;
    /**
     * 值：1。业务含义：营业。可服务判定要求 store_status==1（MerchantServiceImpl.java:374、
     * OrderServiceImpl.java:2324-2325）。
     * 触发角色：商家 / 系统；前置状态：STATUS_CLOSED；后继状态：STATUS_CLOSED。
     */
    public static final int STATUS_OPEN = 1;
}
