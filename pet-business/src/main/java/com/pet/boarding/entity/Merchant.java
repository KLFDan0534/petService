package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商家（Merchant）实体，映射 merchant_wsh 表。
 * <p>
 * 存储宠物寄养商家的基本信息、地理位置、审核状态、店铺营业模式与实时营业状态。
 * 商家是整个寄养服务平台的核心主体，旗下管理看护者（Keeper）和服务项目（ServiceItem）。
 * <p>
 * <b>状态流转：</b>
 * <ul>
 *   <li>MERCHANT_PENDING（待审核）→ MERCHANT_APPROVED（已通过）/ MERCHANT_REJECTED（已驳回）</li>
 *   <li>店铺营业模式：AUTO（按时间自动开关）| MANUAL_OPEN（手动开门）| MANUAL_CLOSED（手动关店）</li>
 *   <li>店铺状态：由 {@code com.pet.boarding.service.impl.MerchantServiceImpl#resolveStoreStatus} 实时计算</li>
 * </ul>
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("merchant_wsh")
@Schema(description = "商家实体")
public class Merchant {
    /**
     * 主键：商家记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 用户ID：商家主体关联的系统账号，用于登录与商家角色鉴权。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端在入驻时关联，客户端不可传入；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 商家名称：对外展示的店名。
     * 约束：HARD（DB varchar(100) NOT NULL，无默认值）；由客户端入驻/更新请求提交并经 Service 写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 联系电话：商家手机号，数据库只存字符串不做格式校验。
     * 约束：SOFT（DB varchar(20) 可空、无 CHECK）；客户端可提交并原样入库，未发现值域校验。
     */
    @TableField(value = "phone_wsh")
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 商家地址：门店文字地址，用于展示与地理编码输入。
     * 约束：FREE（DB varchar(255) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @TableField(value = "address_wsh")
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 纬度：门店地理坐标，用于附近商家检索与考勤围栏。
     * 约束：SOFT（DB decimal(10,6) 可空、无 CHECK）；客户端提交后原样入库，未发现值域校验。
     */
    @TableField(value = "latitude_wsh")
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 经度：门店地理坐标，用于附近商家检索与考勤围栏。
     * 约束：SOFT（DB decimal(10,6) 可空、无 CHECK）；客户端提交后原样入库，未发现值域校验。
     */
    @TableField(value = "longitude_wsh")
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 商家描述：门店介绍长文本，自由输入。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 营业执照URL：商家资质图片地址。
     * 约束：SOFT（DB varchar(500) 可空、无 CHECK）；客户端提交后原样入库，超长 1406。
     */
    @TableField(value = "business_license_wsh")
    @Schema(description = "营业执照URL")
    private String business_license_wsh;

    /**
     * 入驻审核状态：商家准入状态。
     * 约束：LOGICAL（DB tinyint DEFAULT '0'、无 CHECK；Service 写入白名单）。
     * 合法值：0-待审核、1-通过、2-拒绝（来源：StatusCode.MERCHANT_*）；
     * 非法值处理：Service 白名单校验抛 400；数据库可存任意整数，直连改库写非法值使商家不可服务。
     *
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 营业模式：决定店铺营业状态的计算方式。
     * 约束：LOGICAL（DB tinyint DEFAULT '0'、无 CHECK）。
     * 合法值：0-自动（按营业时间）、1-手动开店、2-手动关店
     * （来源：MerchantStoreConstants.MODE_*）；非法值处理：数据库可存任意整数，
     * 业务判断依赖 Service 常量比较，非法值行为 UNKNOWN。由商家在设置中写入。
     */
    @TableField(value = "store_mode_wsh")
    @Schema(description = "店铺模式")
    private Integer store_mode_wsh;

    /**
     * 实时营业状态：店铺当前是否营业，自动模式下由营业时间计算得出。
     * 约束：LOGICAL（DB tinyint DEFAULT '0'、无 CHECK）。
     * 合法值：0-关店、1-营业（来源：MerchantStoreConstants.STATUS_*）；
     * 非法值处理：数据库可存任意整数，非 1 时该商家不可被下单（保守失败）。
     * 由 MerchantServiceImpl.resolveStoreStatus 计算写入，客户端不应直接指定。
     */
    @TableField(value = "store_status_wsh")
    @Schema(description = "店铺状态")
    private Integer store_status_wsh;

    /**
     * 是否接受未来预约：0-关闭 1-开启，默认开启。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '1'，无 CHECK）；数据库可存任意整数，
     * 业务判断依赖 Service 对 1 的判断；由商家配置写入。
     */
    @TableField(value = "future_booking_enabled_wsh")
    @Schema(description = "是否接受未来预约: 0-关闭 1-开启(默认开启)")
    private Integer future_booking_enabled_wsh;

    /**
     * 是否要求寄养员打卡后才能接单：1-要求（默认）0-不要求。
     */
    @TableField(value = "attendance_required_wsh")
    @Schema(description = "是否要求打卡后才能接单: 0-关闭 1-开启(默认开启)")
    private Integer attendance_required_wsh;

    @TableField(value = "default_max_pets_wsh", updateStrategy = FieldStrategy.NEVER)
    @Schema(description = "寄养员提交申请时使用的每人接待上限")
    private Integer default_max_pets_wsh;

    public int defaultMaxPets() {
        return default_max_pets_wsh != null && default_max_pets_wsh > 0 ? default_max_pets_wsh : 10;
    }

    /**
     * 逻辑删除标志：0-未删除 1-已删除。
     * 约束：AUTO（@TableLogic + 全局 logic-delete-field 配置，DB tinyint DEFAULT 0）；
     * 删除时由 MyBatis-Plus 自动置 1，业务层不应手工写，@JsonIgnore 不对外输出。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间：商家记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：商家记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;

    /**
     * 距离：附近商家查询时计算出的距离（米），不落库。
     * 约束：FREE（{@code @TableField(exist=false)} 非持久化字段，无 DB 强制）；
     * 来源 UNKNOWN：已查 Merchant.java 与 MerchantServiceImpl.java，实体字段无赋值点
     * （同名设置只发生在 DTO）；客户端不可直接写入实体，具体取值以业务代码为准，待确认。
     */
    @TableField(exist = false)
    @Schema(description = "距离(米)")
    private Double distance_wsh;
}
